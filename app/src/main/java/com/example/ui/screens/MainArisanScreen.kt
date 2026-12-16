package com.example.ui.screens

import android.content.Context
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.OfflinePin
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.data.model.ArisanGroup
import com.example.data.model.ArisanMember
import com.example.data.model.PaymentPeriod
import com.example.data.model.UiState
import com.example.data.repository.ArisanRepository
import com.example.ui.ArisanViewModel
import com.example.ui.components.ArisanSwitcherSheet
import com.example.ui.components.CreateKasTransactionDialog
import com.example.ui.components.CreateOrEditArisanDialog
import com.example.ui.components.CreateOrEditPeriodDialog
import com.example.ui.components.MemberFormDialog
import com.example.ui.util.buildTransparencyReportText

private enum class ArisanTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
) {
    DASHBOARD("Beranda", Icons.Rounded.Dashboard, Icons.Outlined.Dashboard),
    MEMBERS("Anggota", Icons.Rounded.Groups, Icons.Outlined.Groups),
    SCHEDULE("Jadwal", Icons.Rounded.CalendarMonth, Icons.Outlined.CalendarMonth),
    KAS("Kas", Icons.Rounded.Savings, Icons.Outlined.Savings),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainArisanScreen() {
    val viewModel: ArisanViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                ArisanViewModel(ArisanRepository(app))
            }
        }
    )

    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    val arisansState by viewModel.arisansState.collectAsStateWithLifecycle()
    val workspaceState by viewModel.workspaceState.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()

    var currentTab by remember { mutableStateOf(ArisanTab.DASHBOARD) }
    var showSwitcherSheet by remember { mutableStateOf(false) }
    var showCreateArisanDialog by remember { mutableStateOf(false) }
    var editingArisan by remember { mutableStateOf<ArisanGroup?>(null) }
    var showAddMemberDialog by remember { mutableStateOf(false) }
    var editingMember by remember { mutableStateOf<ArisanMember?>(null) }
    var showCreatePeriodDialog by remember { mutableStateOf(false) }
    var editingPeriod by remember { mutableStateOf<PaymentPeriod?>(null) }
    var showCreateKasTxDialog by remember { mutableStateOf(false) }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    BackHandler(enabled = currentTab != ArisanTab.DASHBOARD) {
        currentTab = ArisanTab.DASHBOARD
    }

    val arisansList = (arisansState as? UiState.Success)?.data.orEmpty()
    val activeWorkspace = (workspaceState as? UiState.Success)?.data

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavigationRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background,
                    ),
                    title = {
                        if (activeWorkspace != null) {
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer,
                                shape = RoundedCornerShape(50),
                                modifier = Modifier
                                    .clickable { showSwitcherSheet = true }
                                    .testTag("arisan_switcher_pill"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = activeWorkspace.arisan.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.widthIn(max = 200.dp),
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Icon(
                                        imageVector = Icons.Rounded.ExpandMore,
                                        contentDescription = "Pilih grup kegiatan",
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        } else {
                            Column {
                                Text(
                                    text = "KSJZA",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = "Kegiatan Sarweh Jamaah Zainal Abidin",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    },
                    actions = {
                        if (activeWorkspace != null) {
                            IconButton(
                                onClick = {
                                    val reportText = buildTransparencyReportText(
                                        arisan = activeWorkspace.arisan,
                                        totalArisanIn = activeWorkspace.totalArisanIn,
                                        totalKasIn = activeWorkspace.totalKasIn,
                                        totalKasOut = activeWorkspace.totalKasOut,
                                        availableKas = activeWorkspace.availableKasBalance,
                                        members = activeWorkspace.members,
                                        activePeriod = activeWorkspace.activePeriod,
                                        periods = activeWorkspace.periods,
                                        paidArisanMemberIdsForActivePeriod = activeWorkspace.activePeriod
                                            ?.let { activeWorkspace.paidMemberIdsByPeriod[it.id] }
                                            .orEmpty(),
                                        paidKasMemberIdsForActivePeriod = activeWorkspace.activePeriod
                                            ?.let { activeWorkspace.kasPaidMemberIdsByPeriod[it.id] }
                                            .orEmpty(),
                                    )
                                    sharePlainText(context, "Laporan KSJZA", reportText)
                                },
                                modifier = Modifier.testTag("share_report_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Share,
                                    contentDescription = "Bagikan laporan kegiatan",
                                )
                            }
                        }

                        IconButton(
                            onClick = { showSwitcherSheet = true },
                            modifier = Modifier.testTag("group_switcher_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.OfflinePin,
                                contentDescription = "Mode offline & daftar grup",
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        }
                    },
                )
            },
            bottomBar = {
                if (!useNavigationRail && activeWorkspace != null) {
                    NavigationBar {
                        ArisanTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label,
                                    )
                                },
                                label = { Text(tab.label, maxLines = 1) },
                                modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}"),
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (useNavigationRail && activeWorkspace != null) {
                    NavigationRail(modifier = Modifier.fillMaxHeight()) {
                        Spacer(modifier = Modifier.height(12.dp))
                        ArisanTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label,
                                    )
                                },
                                label = { Text(tab.label) },
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    when (val state = workspaceState) {
                        is UiState.Loading -> {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    CircularProgressIndicator()
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Text(
                                        text = "Memuat data lokal...",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                        is UiState.Error -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(24.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(
                                        imageVector = Icons.Rounded.ErrorOutline,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(44.dp),
                                    )
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Text("Gagal Memuat Data Lokal", style = MaterialTheme.typography.titleMedium)
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = state.message,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center,
                                    )
                                }
                            }
                        }
                        is UiState.Success -> {
                            val workspace = state.data
                            if (workspace == null) {
                                EmptyArisanWorkspace(
                                    onCreateArisan = { showCreateArisanDialog = true },
                                )
                            } else {
                                when (currentTab) {
                                    ArisanTab.DASHBOARD -> DashboardScreen(
                                        workspace = workspace,
                                        onEditArisan = { editingArisan = workspace.arisan },
                                        onNavigateToMembers = { currentTab = ArisanTab.MEMBERS },
                                        onNavigateToSchedule = { currentTab = ArisanTab.SCHEDULE },
                                        onNavigateToKas = { currentTab = ArisanTab.KAS },
                                        onAddKasTransaction = { showCreateKasTxDialog = true },
                                        onCreatePeriod = { showCreatePeriodDialog = true },
                                        onEditPeriod = { editingPeriod = it },
                                    )
                                    ArisanTab.MEMBERS -> MembersScreen(
                                        workspace = workspace,
                                        onAddMember = { showAddMemberDialog = true },
                                        onEditMember = { editingMember = it },
                                        onDeleteMember = { member ->
                                            viewModel.deleteMember(workspace.arisan.id, member)
                                        },
                                    )
                                    ArisanTab.SCHEDULE -> ScheduleScreen(
                                        workspace = workspace,
                                        onCreatePeriod = { showCreatePeriodDialog = true },
                                        onEditPeriod = { editingPeriod = it },
                                        onDeletePeriod = { period ->
                                            viewModel.deletePeriod(workspace.arisan.id, period)
                                        },
                                        onToggleArisanPayment = { period, member, paid ->
                                            viewModel.toggleArisanPayment(workspace.arisan.id, period, member, paid)
                                        },
                                        onToggleKasPayment = { period, member, kasPaid ->
                                            viewModel.toggleKasPayment(workspace.arisan.id, period, member, kasPaid)
                                        },
                                        onNavigateToMembers = { currentTab = ArisanTab.MEMBERS },
                                    )
                                    ArisanTab.KAS -> KasScreen(
                                        workspace = workspace,
                                        onAddTransaction = { showCreateKasTxDialog = true },
                                        onDeleteTransaction = { tx ->
                                            viewModel.deleteKasTransaction(workspace.arisan.id, tx)
                                        },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showSwitcherSheet) {
        ArisanSwitcherSheet(
            arisans = arisansList,
            selectedArisanId = activeWorkspace?.arisan?.id,
            onSelect = { viewModel.selectArisan(it.id) },
            onCreateNew = { showCreateArisanDialog = true },
            onDelete = { viewModel.deleteArisan(it.id) },
            onDismiss = { showSwitcherSheet = false },
        )
    }

    if (showCreateArisanDialog) {
        CreateOrEditArisanDialog(
            initial = null,
            isBusy = isBusy,
            onDismiss = { showCreateArisanDialog = false },
            onSave = { name, desc, amount, kasAmount, freq, firstLocation ->
                viewModel.createArisan(name, desc, amount, kasAmount, freq, firstLocation) {
                    showCreateArisanDialog = false
                }
            },
        )
    }

    if (editingArisan != null) {
        val target = editingArisan!!
        CreateOrEditArisanDialog(
            initial = target,
            isBusy = isBusy,
            onDismiss = { editingArisan = null },
            onSave = { name, desc, amount, kasAmount, freq, _ ->
                viewModel.updateArisan(target.id, name, desc, amount, kasAmount, freq) {
                    editingArisan = null
                }
            },
        )
    }

    if (showAddMemberDialog && activeWorkspace != null) {
        MemberFormDialog(
            initial = null,
            isBusy = isBusy,
            onDismiss = { showAddMemberDialog = false },
            onSave = { name, phone, _ ->
                viewModel.addMember(activeWorkspace.arisan.id, name, phone) {
                    showAddMemberDialog = false
                }
            },
        )
    }

    if (editingMember != null && activeWorkspace != null) {
        val target = editingMember!!
        MemberFormDialog(
            initial = target,
            isBusy = isBusy,
            onDismiss = { editingMember = null },
            onSave = { name, phone, active ->
                viewModel.updateMember(activeWorkspace.arisan.id, target.id, name, phone, active) {
                    editingMember = null
                }
            },
        )
    }

    if (showCreatePeriodDialog && activeWorkspace != null) {
        val nextNum = (activeWorkspace.periods.maxOfOrNull { it.periodNumber } ?: 0L) + 1L
        CreateOrEditPeriodDialog(
            initial = null,
            nextPeriodNumber = nextNum,
            defaultAmount = activeWorkspace.arisan.contributionAmount,
            defaultKasAmount = activeWorkspace.arisan.kasAmount,
            defaultIntervalDays = activeWorkspace.arisan.frequencyEnum().daysInterval,
            members = activeWorkspace.members,
            isBusy = isBusy,
            onDismiss = { showCreatePeriodDialog = false },
            onSave = { title, eventLocation, dueDateMillis, amount, kasAmount, _ ->
                viewModel.createPeriod(
                    arisan = activeWorkspace.arisan,
                    existingPeriods = activeWorkspace.periods,
                    title = title,
                    eventLocation = eventLocation,
                    dueDateMillis = dueDateMillis,
                    contributionAmount = amount,
                    kasAmount = kasAmount,
                ) {
                    showCreatePeriodDialog = false
                }
            },
        )
    }

    if (editingPeriod != null && activeWorkspace != null) {
        val target = editingPeriod!!
        CreateOrEditPeriodDialog(
            initial = target,
            nextPeriodNumber = target.periodNumber,
            defaultAmount = target.contributionAmount,
            defaultKasAmount = target.kasAmount,
            defaultIntervalDays = activeWorkspace.arisan.frequencyEnum().daysInterval,
            members = activeWorkspace.members,
            isBusy = isBusy,
            onDismiss = { editingPeriod = null },
            onSave = { title, eventLocation, dueDateMillis, amount, kasAmount, completed ->
                viewModel.updatePeriod(
                    periodId = target.id,
                    title = title,
                    eventLocation = eventLocation,
                    dueDateMillis = dueDateMillis,
                    contributionAmount = amount,
                    kasAmount = kasAmount,
                    completed = completed,
                ) {
                    editingPeriod = null
                }
            },
        )
    }

    if (showCreateKasTxDialog && activeWorkspace != null) {
        CreateKasTransactionDialog(
            isBusy = isBusy,
            onDismiss = { showCreateKasTxDialog = false },
            onSave = { type, title, note, amount ->
                viewModel.addKasTransaction(
                    arisanId = activeWorkspace.arisan.id,
                    type = type,
                    title = title,
                    note = note,
                    amount = amount,
                ) {
                    showCreateKasTxDialog = false
                }
            },
        )
    }
}

@Composable
private fun EmptyArisanWorkspace(
    onCreateArisan: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier.widthIn(max = 480.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Card(
                shape = RoundedCornerShape(24.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_arisan_hero_1797343398009),
                    contentDescription = "Mulai kegiatan jamaah KSJZA",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(190.dp)
                        .clip(RoundedCornerShape(24.dp)),
                )
            }

            Spacer(modifier = Modifier.height(22.dp))

            Text(
                text = "Mulai Catatan KSJZA Offline",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Berjalan penuh tanpa koneksi internet. Buat grup baru, catat anggota, atur tempat acara di rumah anggota, serta kelola Uang Arisan & Uang Kas secara terpisah.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(22.dp))
            Button(
                onClick = onCreateArisan,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("create_first_arisan_button"),
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Buat Grup KSJZA", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

private fun sharePlainText(context: Context, subject: String, text: String) {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, subject)
        putExtra(Intent.EXTRA_TEXT, text)
    }
    context.startActivity(Intent.createChooser(intent, "Bagikan melalui"))
}
