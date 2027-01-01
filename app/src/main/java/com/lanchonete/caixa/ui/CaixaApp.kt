package com.lanchonete.caixa.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PointOfSale
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.RestaurantMenu
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarDefaults
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lanchonete.caixa.ui.theme.CaixaColors

private enum class AppDestination(
    val label: String,
    val icon: ImageVector
) {
    CAIXA("Caixa", Icons.Rounded.PointOfSale),
    VENDAS("Vendas", Icons.Rounded.ReceiptLong),
    CARDAPIO("Cardápio", Icons.Rounded.RestaurantMenu)
}

@Composable
fun CaixaApp(viewModel: CaixaViewModel) {
    var currentTab by rememberSaveable { mutableStateOf(AppDestination.CAIXA) }
    val cartLanchesCount by viewModel.cartLanchesCount.collectAsStateWithLifecycle()
    val userMessage by viewModel.userMessage.collectAsStateWithLifecycle()
    val updateState by viewModel.updateUiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner, viewModel) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.onResumeCheckPendingInstall()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    LaunchedEffect(userMessage) {
        val message = userMessage ?: return@LaunchedEffect
        snackbarHostState.currentSnackbarData?.dismiss()
        snackbarHostState.showSnackbar(
            message = message,
            duration = SnackbarDuration.Short
        )
        viewModel.consumeUserMessage()
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = {
            SnackbarHost(hostState = snackbarHostState) { data ->
                Snackbar(
                    snackbarData = data,
                    containerColor = CaixaColors.SnackbarDark,
                    contentColor = Color.White,
                    shape = RoundedCornerShape(12.dp)
                )
            }
        },
        bottomBar = {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 8.dp
            ) {
                Box {
                    HorizontalDivider(color = CaixaColors.OutlineWarm, thickness = 1.dp)
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 0.dp,
                        windowInsets = NavigationBarDefaults.windowInsets
                    ) {
                        AppDestination.entries.forEach { destination ->
                            val selected = currentTab == destination
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentTab = destination },
                                icon = {
                                    if (destination == AppDestination.CAIXA && cartLanchesCount > 0) {
                                        BadgedBox(
                                            badge = {
                                                Badge(
                                                    containerColor = CaixaColors.BrandRed,
                                                    contentColor = Color.White
                                                ) {
                                                    Text(
                                                        text = if (cartLanchesCount > 99) "99+" else cartLanchesCount.toString(),
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                }
                                            }
                                        ) {
                                            Icon(
                                                imageVector = destination.icon,
                                                contentDescription = destination.label
                                            )
                                        }
                                    } else {
                                        Icon(
                                            imageVector = destination.icon,
                                            contentDescription = destination.label
                                        )
                                    }
                                },
                                label = {
                                    Text(
                                        text = destination.label,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = CaixaColors.BrandRed,
                                    selectedTextColor = CaixaColors.BrandRed,
                                    indicatorColor = CaixaColors.BrandRedSoft,
                                    unselectedIconColor = CaixaColors.InkSecondary,
                                    unselectedTextColor = CaixaColors.InkSecondary
                                )
                            )
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
        ) {
            when (currentTab) {
                AppDestination.CAIXA -> PosScreen(
                    viewModel = viewModel,
                    onEditOrderSaved = { currentTab = AppDestination.VENDAS }
                )
                AppDestination.VENDAS -> SalesReportScreen(
                    viewModel = viewModel,
                    onNavigateToCaixa = { currentTab = AppDestination.CAIXA }
                )
                AppDestination.CARDAPIO -> MenuManageScreen(viewModel = viewModel)
            }
        }
    }

    AppUpdateDialog(
        updateState = updateState,
        onConfirmDownload = viewModel::confirmAndDownloadUpdate,
        onDismissPrompt = viewModel::dismissUpdatePrompt,
        onOpenUnknownSources = viewModel::openUnknownSourcesAndKeepPending,
        onRetryPendingInstall = viewModel::triggerInstallPendingApk,
        onDismissError = viewModel::dismissUpdateError
    )
}

@Composable
private fun AppUpdateDialog(
    updateState: UpdateUiState,
    onConfirmDownload: () -> Unit,
    onDismissPrompt: () -> Unit,
    onOpenUnknownSources: () -> Unit,
    onRetryPendingInstall: () -> Unit,
    onDismissError: () -> Unit
) {
    when (updateState) {
        UpdateUiState.Idle,
        UpdateUiState.Checking -> Unit

        is UpdateUiState.Available -> {
            if (!updateState.dismissed) {
                val info = updateState.info
                AlertDialog(
                    onDismissRequest = onDismissPrompt,
                    title = {
                        Text(
                            text = "Nova atualização disponível (v${info.versionName})",
                            fontWeight = FontWeight.ExtraBold
                        )
                    },
                    text = {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 280.dp)
                                .verticalScroll(rememberScrollState())
                        ) {
                            if (info.changelog.isNotBlank()) {
                                Text(
                                    text = info.changelog,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = CaixaColors.InkPrimary
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                            }
                            Text(
                                text = "Suas vendas e preços salvos serão mantidos.",
                                style = MaterialTheme.typography.bodySmall,
                                color = CaixaColors.CashGreenDark,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    },
                    confirmButton = {
                        Button(
                            onClick = onConfirmDownload,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CaixaColors.CashGreen,
                                contentColor = Color.White
                            )
                        ) {
                            Text(
                                text = "Atualizar agora",
                                fontWeight = FontWeight.Bold
                            )
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = onDismissPrompt) {
                            Text("Depois")
                        }
                    }
                )
            }
        }

        is UpdateUiState.Downloading -> {
            val info = updateState.info
            val progress = updateState.progressPercent.coerceIn(0, 100)
            AlertDialog(
                onDismissRequest = {},
                properties = DialogProperties(
                    dismissOnBackPress = false,
                    dismissOnClickOutside = false
                ),
                title = {
                    Text(
                        text = "Baixando atualização",
                        fontWeight = FontWeight.ExtraBold
                    )
                },
                text = {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "Baixando versão ${info.versionName}... $progress%",
                            style = MaterialTheme.typography.bodyMedium,
                            color = CaixaColors.InkPrimary
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        LinearProgressIndicator(
                            progress = { progress / 100f },
                            modifier = Modifier.fillMaxWidth(),
                            color = CaixaColors.CashGreen,
                            trackColor = CaixaColors.CashGreenSoft
                        )
                    }
                },
                confirmButton = {}
            )
        }

        is UpdateUiState.AwaitingPermission -> {
            AlertDialog(
                onDismissRequest = onDismissError,
                title = {
                    Text(
                        text = "Permissão necessária",
                        fontWeight = FontWeight.ExtraBold
                    )
                },
                text = {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "Para atualizar o Wilson Lanches, permita 'Instalar apps desconhecidos' para este app e volte aqui.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = CaixaColors.InkPrimary
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        OutlinedButton(
                            onClick = onRetryPendingInstall,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(
                                text = "Já permiti, instalar",
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                },
                confirmButton = {
                    Button(
                        onClick = onOpenUnknownSources,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CaixaColors.CashGreen,
                            contentColor = Color.White
                        )
                    ) {
                        Text(
                            text = "Permitir e Instalar",
                            fontWeight = FontWeight.Bold
                        )
                    }
                },
                dismissButton = {
                    TextButton(onClick = onDismissError) {
                        Text("Cancelar")
                    }
                }
            )
        }

        is UpdateUiState.Error -> {
            val info = updateState.info
            AlertDialog(
                onDismissRequest = onDismissError,
                title = {
                    Text(
                        text = "Erro na atualização",
                        fontWeight = FontWeight.ExtraBold
                    )
                },
                text = {
                    Text(
                        text = updateState.message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = CaixaColors.InkPrimary
                    )
                },
                confirmButton = {
                    if (info != null) {
                        Button(
                            onClick = onConfirmDownload,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CaixaColors.BrandRed,
                                contentColor = Color.White
                            )
                        ) {
                            Text(
                                text = "Tentar novamente",
                                fontWeight = FontWeight.Bold
                            )
                        }
                    } else {
                        Button(
                            onClick = onDismissError,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CaixaColors.BrandRed,
                                contentColor = Color.White
                            )
                        ) {
                            Text(
                                text = "Fechar",
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                },
                dismissButton = {
                    if (info != null) {
                        TextButton(onClick = onDismissError) {
                            Text("Fechar")
                        }
                    }
                }
            )
        }
    }
}
