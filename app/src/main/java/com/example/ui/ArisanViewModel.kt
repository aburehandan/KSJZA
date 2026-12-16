package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.ArisanFrequency
import com.example.data.model.ArisanGroup
import com.example.data.model.ArisanMember
import com.example.data.model.KasTransaction
import com.example.data.model.KasTransactionType
import com.example.data.model.MemberPayment
import com.example.data.model.PaymentPeriod
import com.example.data.model.UiState
import com.example.data.repository.ArisanRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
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

data class ArisanWorkspaceData(
    val arisan: ArisanGroup,
    val members: List<ArisanMember>,
    val periods: List<PaymentPeriod>,
    val payments: List<MemberPayment>,
    val kasTransactions: List<KasTransaction>,
    // Uang Arisan (strictly separated from Uang Kas)
    val totalArisanIn: Long,
    // Uang Kas (iuran kas anggota + pemasukan kas manual - pengeluaran kas)
    val kasFromMembers: Long,
    val kasManualIncome: Long,
    val totalKasIn: Long,
    val totalKasOut: Long,
    val availableKasBalance: Long,
    val activePeriod: PaymentPeriod?,
    val paidMemberIdsByPeriod: Map<String, Set<String>>,
    val kasPaidMemberIdsByPeriod: Map<String, Set<String>>,
)

@OptIn(ExperimentalCoroutinesApi::class)
class ArisanViewModel(
    private val repository: ArisanRepository,
) : ViewModel() {

    private val _selectedArisanId = MutableStateFlow<String?>(null)
    val selectedArisanId: StateFlow<String?> = _selectedArisanId.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val events = _events.asSharedFlow()

    val arisansState: StateFlow<UiState<List<ArisanGroup>>> =
        wrapFlowAsUiState(repository.observeArisans(), "Gagal memuat daftar grup")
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
                            repository.observeMembers(active.id),
                            repository.observePeriods(active.id),
                            repository.observePayments(active.id),
                            repository.observeKasTransactions(active.id),
                        ) { members, periods, payments, kasTransactions ->
                            val totalArisanIn = payments.filter { it.paid }.sumOf { it.amount }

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
                                .filter { !it.completed }
                                .minByOrNull { it.periodNumber }
                                ?: periods.maxByOrNull { it.periodNumber }

                            UiState.Success(
                                ArisanWorkspaceData(
                                    arisan = active,
                                    members = members,
                                    periods = periods,
                                    payments = payments,
                                    kasTransactions = kasTransactions,
                                    totalArisanIn = totalArisanIn,
                                    kasFromMembers = kasFromMembers,
                                    kasManualIncome = kasManualIncome,
                                    totalKasIn = totalKasIn,
                                    totalKasOut = totalKasOut,
                                    availableKasBalance = availableKasBalance,
                                    activePeriod = activePeriod,
                                    paidMemberIdsByPeriod = paidMap,
                                    kasPaidMemberIdsByPeriod = kasPaidMap,
                                )
                            ) as UiState<ArisanWorkspaceData?>
                        }.catch { error ->
                            if (error is CancellationException) throw error
                            emit(UiState.Error(error.localizedMessage ?: "Gagal memuat data kegiatan"))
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
                if (error is CancellationException) throw error
                emit(UiState.Error(error.localizedMessage ?: fallbackError))
            }

    fun selectArisan(arisanId: String) {
        _selectedArisanId.value = arisanId
    }

    fun createArisan(
        name: String,
        description: String,
        contributionAmount: Long,
        kasAmount: Long,
        frequency: ArisanFrequency,
        firstEventLocation: String,
        onDone: () -> Unit = {},
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.createArisan(
                name = name,
                description = description,
                contributionAmount = contributionAmount,
                kasAmount = kasAmount,
                frequency = frequency,
                firstEventLocation = firstEventLocation,
            )
            _isBusy.value = false
            result.onSuccess { newId ->
                _selectedArisanId.value = newId
                _events.tryEmit("Grup \"$name\" berhasil dibuat.")
                onDone()
            }.onFailure { e ->
                _events.tryEmit(e.localizedMessage ?: "Gagal membuat grup.")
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
                _events.tryEmit("Pengaturan grup diperbarui.")
                onDone()
            }.onFailure { e ->
                _events.tryEmit(e.localizedMessage ?: "Gagal memperbarui grup.")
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
                _events.tryEmit("Grup dihapus.")
                onDone()
            }.onFailure { e ->
                _events.tryEmit(e.localizedMessage ?: "Gagal menghapus grup.")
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
        eventLocation: String,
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
                title = title,
                eventLocation = eventLocation,
                dueDateMillis = dueDateMillis,
                contributionAmount = contributionAmount,
                kasAmount = kasAmount,
            )
            _isBusy.value = false
            result.onSuccess {
                _events.tryEmit("Jadwal $title berhasil ditambahkan.")
                onDone()
            }.onFailure { e ->
                _events.tryEmit(e.localizedMessage ?: "Gagal membuat jadwal pertemuan.")
            }
        }
    }

    fun updatePeriod(
        periodId: String,
        title: String,
        eventLocation: String,
        dueDateMillis: Long,
        contributionAmount: Long,
        kasAmount: Long,
        completed: Boolean,
        onDone: () -> Unit = {},
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.updatePeriod(
                periodId = periodId,
                title = title,
                eventLocation = eventLocation,
                dueDateMillis = dueDateMillis,
                contributionAmount = contributionAmount,
                kasAmount = kasAmount,
                completed = completed,
            )
            _isBusy.value = false
            result.onSuccess {
                _events.tryEmit("Jadwal & tempat acara diperbarui.")
                onDone()
            }.onFailure { e ->
                _events.tryEmit(e.localizedMessage ?: "Gagal memperbarui jadwal.")
            }
        }
    }

    fun deletePeriod(arisanId: String, period: PaymentPeriod) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.deletePeriod(arisanId, period.id)
            _isBusy.value = false
            result.onSuccess {
                _events.tryEmit("Jadwal \"${period.title}\" dihapus.")
            }.onFailure { e ->
                _events.tryEmit(e.localizedMessage ?: "Gagal menghapus jadwal.")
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

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
