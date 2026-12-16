package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.ArisanFrequency
import com.example.data.model.ArisanGroup
import com.example.data.model.ArisanMember
import com.example.data.model.DrawHistory
import com.example.data.model.KasTransaction
import com.example.data.model.KasTransactionType
import com.example.data.model.MemberPayment
import com.example.data.model.PaymentPeriod
import com.example.data.model.PeriodStatus
import com.example.data.model.UiState
import com.example.data.repository.ArisanRepository
import com.example.ui.util.generateDrawAuditHash
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.security.SecureRandom

sealed interface DrawAnimationState {
    data object Idle : DrawAnimationState
    data class Spinning(
        val highlightedName: String,
        val candidateNames: List<String>,
        val progress: Float,
    ) : DrawAnimationState

    data class Revealed(val drawHistory: DrawHistory) : DrawAnimationState
}

data class ArisanWorkspaceData(
    val arisan: ArisanGroup,
    val members: List<ArisanMember>,
    val periods: List<PaymentPeriod>,
    val payments: List<MemberPayment>,
    val kasTransactions: List<KasTransaction>,
    val draws: List<DrawHistory>,
    // Uang Arisan (strictly separated from Uang Kas)
    val totalArisanIn: Long,
    val totalArisanDisbursed: Long,
    val availableArisanBalance: Long,
    // Uang Kas (iuran kas anggota + pemasukan kas manual - pengeluaran kas)
    val kasFromMembers: Long,
    val kasManualIncome: Long,
    val totalKasIn: Long,
    val totalKasOut: Long,
    val availableKasBalance: Long,
    val activePeriod: PaymentPeriod?,
    val paidMemberIdsByPeriod: Map<String, Set<String>>,
    val kasPaidMemberIdsByPeriod: Map<String, Set<String>>,
    val eligibleForDrawAll: List<ArisanMember>,
    val cycleCompleted: Boolean,
)

@OptIn(ExperimentalCoroutinesApi::class)
class ArisanViewModel(
    private val repository: ArisanRepository,
    private val currentUserId: String,
) : ViewModel() {

    private val _selectedArisanId = MutableStateFlow<String?>(null)
    val selectedArisanId: StateFlow<String?> = _selectedArisanId.asStateFlow()

    private val _drawAnimationState = MutableStateFlow<DrawAnimationState>(DrawAnimationState.Idle)
    val drawAnimationState: StateFlow<DrawAnimationState> = _drawAnimationState.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val events = _events.asSharedFlow()

    val arisansState: StateFlow<UiState<List<ArisanGroup>>> =
        wrapFlowAsUiState(repository.observeArisans(currentUserId), "Gagal memuat daftar arisan")
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading,
            )

    private val activeArisanFlow: Flow<ArisanGroup?> = combine(
        arisansState,
        _selectedArisanId,
    ) { state, selectedId ->
        val list = (state as? UiState.Success)?.data ?: emptyList()
        list.firstOrNull { it.id == selectedId } ?: list.firstOrNull()
    }

    val workspaceState: StateFlow<UiState<ArisanWorkspaceData?>> =
        combine(arisansState, activeArisanFlow) { state, active ->
            Pair(state, active)
        }.flatMapLatest { (state, active) ->
            when (state) {
                is UiState.Loading -> flowOf(UiState.Loading)
                is UiState.Error -> flowOf(UiState.Error(state.message))
                is UiState.Success -> {
                    if (active == null) {
                        flowOf(UiState.Success(null))
                    } else {
                        combine(
                            repository.observeMembers(currentUserId, active.id),
                            repository.observePeriods(currentUserId, active.id),
                            repository.observePayments(currentUserId, active.id),
                            repository.observeKasTransactions(currentUserId, active.id),
                            repository.observeDraws(currentUserId, active.id),
                        ) { members, periods, payments, kasTransactions, draws ->
                            val totalArisanIn = payments.filter { it.paid }.sumOf { it.amount }
                            val totalArisanDisbursed = draws.sumOf { it.prizeAmount }
                            val availableArisanBalance = (totalArisanIn - totalArisanDisbursed).coerceAtLeast(0L)

                            val kasFromMembers = payments.filter { it.kasPaid }.sumOf { it.kasAmount }
                            val kasManualIncome = kasTransactions
                                .filter { it.typeEnum() == KasTransactionType.INCOME }
                                .sumOf { it.amount }
                            val totalKasIn = kasFromMembers + kasManualIncome
                            val totalKasOut = kasTransactions
                                .filter { it.typeEnum() == KasTransactionType.EXPENSE }
                                .sumOf { it.amount }
                            val availableKasBalance = totalKasIn - totalKasOut

                            val paidMap = payments
                                .filter { it.paid }
                                .groupBy { it.periodId }
                                .mapValues { entry -> entry.value.map { it.memberId }.toSet() }

                            val kasPaidMap = payments
                                .filter { it.kasPaid }
                                .groupBy { it.periodId }
                                .mapValues { entry -> entry.value.map { it.memberId }.toSet() }

                            val activePeriod = periods
                                .filter { it.statusEnum() == PeriodStatus.OPEN }
                                .minByOrNull { it.periodNumber }
                                ?: periods.maxByOrNull { it.periodNumber }

                            val activeMembers = members.filter { it.active }
                            val eligible = activeMembers.filter { !it.hasWonInCycle }
                            val cycleCompleted = activeMembers.isNotEmpty() && eligible.isEmpty()

                            UiState.Success(
                                ArisanWorkspaceData(
                                    arisan = active,
                                    members = members,
                                    periods = periods,
                                    payments = payments,
                                    kasTransactions = kasTransactions,
                                    draws = draws,
                                    totalArisanIn = totalArisanIn,
                                    totalArisanDisbursed = totalArisanDisbursed,
                                    availableArisanBalance = availableArisanBalance,
                                    kasFromMembers = kasFromMembers,
                                    kasManualIncome = kasManualIncome,
                                    totalKasIn = totalKasIn,
                                    totalKasOut = totalKasOut,
                                    availableKasBalance = availableKasBalance,
                                    activePeriod = activePeriod,
                                    paidMemberIdsByPeriod = paidMap,
                                    kasPaidMemberIdsByPeriod = kasPaidMap,
                                    eligibleForDrawAll = eligible,
                                    cycleCompleted = cycleCompleted,
                                )
                            ) as UiState<ArisanWorkspaceData?>
                        }.catch { error ->
                            val firestoreError = generateSequence(error) { it.cause }
                                .filterIsInstance<FirebaseFirestoreException>()
                                .firstOrNull()
                            if (firestoreError == null && error is CancellationException) throw error
                            val rootError = firestoreError ?: error
                            emit(UiState.Error(rootError.localizedMessage ?: "Gagal memuat detail arisan"))
                        }
                    }
                }
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading,
        )

    private fun <T> wrapFlowAsUiState(
        flow: Flow<T>,
        fallbackError: String,
    ): Flow<UiState<T>> =
        flow.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                emit(UiState.Error(rootError.localizedMessage ?: fallbackError))
            }

    fun syncUserProfile(user: FirebaseUser) {
        viewModelScope.launch {
            repository.ensureUserProfile(user)
        }
    }

    fun selectArisan(arisanId: String) {
        _selectedArisanId.value = arisanId
        _drawAnimationState.value = DrawAnimationState.Idle
    }

    fun createArisan(
        name: String,
        description: String,
        contributionAmount: Long,
        kasAmount: Long,
        frequency: ArisanFrequency,
        onDone: () -> Unit = {},
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.createArisan(name, description, contributionAmount, kasAmount, frequency)
            _isBusy.value = false
            result.onSuccess { newId ->
                _selectedArisanId.value = newId
                _events.tryEmit("Grup arisan \"$name\" berhasil dibuat.")
                onDone()
            }.onFailure { e ->
                _events.tryEmit(e.localizedMessage ?: "Gagal membuat arisan.")
            }
        }
    }

    fun updateArisan(
        arisanId: String,
        name: String,
        description: String,
        contributionAmount: Long,
        kasAmount: Long,
        frequency: ArisanFrequency,
        onDone: () -> Unit = {},
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.updateArisan(arisanId, name, description, contributionAmount, kasAmount, frequency)
            _isBusy.value = false
            result.onSuccess {
                _events.tryEmit("Pengaturan arisan diperbarui.")
                onDone()
            }.onFailure { e ->
                _events.tryEmit(e.localizedMessage ?: "Gagal memperbarui arisan.")
            }
        }
    }

    fun deleteArisan(arisanId: String, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.deleteArisan(arisanId)
            _isBusy.value = false
            result.onSuccess {
                if (_selectedArisanId.value == arisanId) {
                    _selectedArisanId.value = null
                }
                _events.tryEmit("Grup arisan dihapus.")
                onDone()
            }.onFailure { e ->
                _events.tryEmit(e.localizedMessage ?: "Gagal menghapus arisan.")
            }
        }
    }

    fun addMember(arisanId: String, name: String, phone: String, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.addMember(arisanId, name, phone)
            _isBusy.value = false
            result.onSuccess {
                _events.tryEmit("Anggota \"$name\" ditambahkan.")
                onDone()
            }.onFailure { e ->
                _events.tryEmit(e.localizedMessage ?: "Gagal menambah anggota.")
            }
        }
    }

    fun updateMember(
        arisanId: String,
        memberId: String,
        name: String,
        phone: String,
        active: Boolean,
        onDone: () -> Unit = {},
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.updateMember(arisanId, memberId, name, phone, active)
            _isBusy.value = false
            result.onSuccess {
                _events.tryEmit("Data anggota \"$name\" diperbarui.")
                onDone()
            }.onFailure { e ->
                _events.tryEmit(e.localizedMessage ?: "Gagal memperbarui anggota.")
            }
        }
    }

    fun deleteMember(arisanId: String, member: ArisanMember) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.deleteMember(arisanId, member.id)
            _isBusy.value = false
            result.onSuccess {
                _events.tryEmit("Anggota \"${member.name}\" dihapus.")
            }.onFailure { e ->
                _events.tryEmit(e.localizedMessage ?: "Gagal menghapus anggota.")
            }
        }
    }

    fun createPeriod(
        arisan: ArisanGroup,
        existingPeriods: List<PaymentPeriod>,
        title: String,
        dueDateMillis: Long,
        contributionAmount: Long,
        kasAmount: Long,
        onDone: () -> Unit = {},
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val nextNumber = (existingPeriods.maxOfOrNull { it.periodNumber } ?: 0L) + 1L
            val result = repository.createPeriod(
                arisanId = arisan.id,
                periodNumber = nextNumber,
                cycleNumber = arisan.currentCycle,
                title = title,
                dueDateMillis = dueDateMillis,
                contributionAmount = contributionAmount,
                kasAmount = kasAmount,
            )
            _isBusy.value = false
            result.onSuccess {
                _events.tryEmit("Jadwal $title berhasil ditambahkan.")
                onDone()
            }.onFailure { e ->
                _events.tryEmit(e.localizedMessage ?: "Gagal membuat jadwal putaran.")
            }
        }
    }

    fun toggleArisanPayment(
        arisanId: String,
        period: PaymentPeriod,
        member: ArisanMember,
        currentlyPaid: Boolean,
    ) {
        viewModelScope.launch {
            val result = repository.toggleArisanPayment(
                arisanId = arisanId,
                period = period,
                member = member,
                targetPaid = !currentlyPaid,
            )
            result.onFailure { e ->
                _events.tryEmit(e.localizedMessage ?: "Gagal menyimpan pembayaran arisan.")
            }
        }
    }

    fun toggleKasPayment(
        arisanId: String,
        period: PaymentPeriod,
        member: ArisanMember,
        currentlyKasPaid: Boolean,
    ) {
        viewModelScope.launch {
            val result = repository.toggleKasPayment(
                arisanId = arisanId,
                period = period,
                member = member,
                targetKasPaid = !currentlyKasPaid,
            )
            result.onFailure { e ->
                _events.tryEmit(e.localizedMessage ?: "Gagal menyimpan pembayaran kas.")
            }
        }
    }

    fun addKasTransaction(
        arisanId: String,
        type: KasTransactionType,
        title: String,
        note: String,
        amount: Long,
        onDone: () -> Unit = {},
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.addKasTransaction(
                arisanId = arisanId,
                type = type,
                title = title,
                note = note,
                amount = amount,
                dateMillis = System.currentTimeMillis(),
            )
            _isBusy.value = false
            result.onSuccess {
                _events.tryEmit("${type.label} \"$title\" dicatat.")
                onDone()
            }.onFailure { e ->
                _events.tryEmit(e.localizedMessage ?: "Gagal mencatat transaksi kas.")
            }
        }
    }

    fun deleteKasTransaction(arisanId: String, tx: KasTransaction) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.deleteKasTransaction(arisanId, tx.id)
            _isBusy.value = false
            result.onSuccess {
                _events.tryEmit("Transaksi \"${tx.title}\" dihapus.")
            }.onFailure { e ->
                _events.tryEmit(e.localizedMessage ?: "Gagal menghapus transaksi kas.")
            }
        }
    }

    fun runFairDraw(
        workspace: ArisanWorkspaceData,
        period: PaymentPeriod,
        candidates: List<ArisanMember>,
        prizeAmount: Long,
    ) {
        if (_drawAnimationState.value is DrawAnimationState.Spinning || _isBusy.value) return
        if (candidates.isEmpty()) {
            _events.tryEmit("Tidak ada kandidat yang memenuhi syarat untuk dikocok.")
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            val secureRandom = SecureRandom()
            val winnerIndex = secureRandom.nextInt(candidates.size)
            val winner = candidates[winnerIndex]
            val candidateNames = candidates.map { it.name }

            val steps = 24
            for (step in 1..steps) {
                val progress = step.toFloat() / steps.toFloat()
                val shownName = if (step == steps) {
                    winner.name
                } else {
                    candidates[(step + secureRandom.nextInt(candidates.size)) % candidates.size].name
                }
                _drawAnimationState.value = DrawAnimationState.Spinning(
                    highlightedName = shownName,
                    candidateNames = candidateNames,
                    progress = progress,
                )
                val stepDelay = when {
                    step < 12 -> 55L
                    step < 19 -> 95L
                    else -> 160L
                }
                delay(stepDelay)
            }

            val auditHash = generateDrawAuditHash(
                arisanId = workspace.arisan.id,
                periodId = period.id,
                winnerId = winner.id,
                candidateIds = candidates.map { it.id },
            )

            val result = repository.executeFairDraw(
                arisanId = workspace.arisan.id,
                period = period,
                winner = winner,
                eligibleMembers = candidates,
                prizeAmount = prizeAmount,
                auditHash = auditHash,
            )
            _isBusy.value = false
            result.onSuccess { draw ->
                _drawAnimationState.value = DrawAnimationState.Revealed(draw)
                _events.tryEmit("Selamat! ${draw.winnerName} terpilih sebagai pemenang Putaran #${draw.periodNumber}.")
            }.onFailure { e ->
                _drawAnimationState.value = DrawAnimationState.Idle
                _events.tryEmit(e.localizedMessage ?: "Gagal menyimpan hasil pengundian.")
            }
        }
    }

    fun dismissDrawReveal() {
        _drawAnimationState.value = DrawAnimationState.Idle
    }

    fun startNewCycle(workspace: ArisanWorkspaceData) {
        viewModelScope.launch {
            _isBusy.value = true
            val nextPeriod = (workspace.periods.maxOfOrNull { it.periodNumber } ?: 0L) + 1L
            val result = repository.startNewCycle(
                arisan = workspace.arisan,
                members = workspace.members,
                nextPeriodNumber = nextPeriod,
            )
            _isBusy.value = false
            result.onSuccess {
                _events.tryEmit("Siklus #${workspace.arisan.currentCycle + 1} dimulai! Semua anggota siap diundi kembali.")
            }.onFailure { e ->
                _events.tryEmit(e.localizedMessage ?: "Gagal memulai siklus baru.")
            }
        }
    }

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
