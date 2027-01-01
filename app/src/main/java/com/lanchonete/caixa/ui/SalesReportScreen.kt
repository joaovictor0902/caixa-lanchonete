package com.lanchonete.caixa.ui

import android.content.ActivityNotFoundException
import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lanchonete.caixa.model.CurrencyUtils
import com.lanchonete.caixa.model.ProductSalesCount
import com.lanchonete.caixa.model.SaleOrderWithLines
import com.lanchonete.caixa.ui.theme.CaixaColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val REPORT_LOCALE = Locale.forLanguageTag("pt-BR")

private fun formatReportCentsPlain(cents: Long): String {
    val reais = cents / 100
    val rem = cents % 100
    return if (rem == 0L) "$reais,00" else String.format(REPORT_LOCALE, "%d,%02d", reais, rem)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SalesReportScreen(
    viewModel: CaixaViewModel,
    onNavigateToCaixa: () -> Unit = {}
) {
    val selectedPeriod by viewModel.selectedPeriod.collectAsStateWithLifecycle()
    val summary by viewModel.salesSummary.collectAsStateWithLifecycle()
    val context = LocalContext.current

    var clearStep by remember { mutableIntStateOf(0) }
    var orderToDelete by remember { mutableStateOf<SaleOrderWithLines?>(null) }
    var orderToMarkPaid by remember { mutableStateOf<SaleOrderWithLines?>(null) }
    var cashPayoffOrder by remember { mutableStateOf<SaleOrderWithLines?>(null) }
    var orderToRename by remember { mutableStateOf<SaleOrderWithLines?>(null) }
    var orderPendingEditConfirm by remember { mutableStateOf<SaleOrderWithLines?>(null) }
    var partialPayOrderId by remember { mutableStateOf<Long?>(null) }
    var expandedOrderIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var showProductCounts by remember { mutableStateOf(false) }

    val livePartialOrder = remember(summary.orders, partialPayOrderId) {
        partialPayOrderId?.let { id -> summary.orders.find { it.orderId == id } }
    }

    LaunchedEffect(partialPayOrderId, livePartialOrder?.isPaid) {
        if (partialPayOrderId != null && (livePartialOrder == null || livePartialOrder.isPaid)) {
            partialPayOrderId = null
        }
    }

    val timeFormatter = remember(selectedPeriod) {
        val pattern = if (selectedPeriod == SalesPeriod.TUDO) "dd/MM HH:mm" else "HH:mm"
        SimpleDateFormat(pattern, REPORT_LOCALE)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Cabeçalho com filtro de período e ações rápidas
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 2.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                Text(
                    text = "Vendas e Contagem",
                    style = MaterialTheme.typography.titleLarge,
                    color = CaixaColors.BrandRed,
                    fontWeight = FontWeight.ExtraBold
                )

                Spacer(modifier = Modifier.height(10.dp))

                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SalesPeriod.entries.forEachIndexed { index, period ->
                        SegmentedButton(
                            selected = selectedPeriod == period,
                            onClick = { viewModel.selectPeriod(period) },
                            shape = SegmentedButtonDefaults.itemShape(
                                index = index,
                                count = SalesPeriod.entries.size
                            ),
                            colors = SegmentedButtonDefaults.colors(
                                activeContainerColor = CaixaColors.BrandRed,
                                activeContentColor = Color.White,
                                inactiveContainerColor = CaixaColors.AppBackground,
                                inactiveContentColor = CaixaColors.InkPrimary
                            )
                        ) {
                            Text(
                                text = period.label,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = {
                            val reportText = viewModel.buildShareReportText()
                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                action = Intent.ACTION_SEND
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, reportText)
                            }
                            try {
                                context.startActivity(
                                    Intent.createChooser(sendIntent, "Compartilhar relatório")
                                )
                            } catch (_: ActivityNotFoundException) {
                                // Nenhum app compatível instalado
                            }
                        },
                        enabled = summary.totalOrdersCount > 0,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CaixaColors.CashGreen,
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Share,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Compartilhar",
                            fontWeight = FontWeight.Bold
                        )
                    }

                    OutlinedButton(
                        onClick = { clearStep = 1 },
                        enabled = summary.totalOrdersCount > 0,
                        border = BorderStroke(
                            1.dp,
                            if (summary.totalOrdersCount > 0) CaixaColors.DangerRed else CaixaColors.OutlineWarm
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(0.75f)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = null,
                            tint = if (summary.totalOrdersCount > 0) CaixaColors.DangerRed else CaixaColors.OutlineStrong,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Zerar",
                            color = if (summary.totalOrdersCount > 0) CaixaColors.DangerRed else CaixaColors.OutlineStrong,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Grade compacta de resumo (2 linhas equilibradas)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SummaryKpiCard(
                            label = "Faturamento",
                            value = CurrencyUtils.formatBrl(summary.totalRevenueCents),
                            accentColor = CaixaColors.CashGreen,
                            containerColor = CaixaColors.CashGreenSoft,
                            modifier = Modifier.weight(1.4f)
                        )
                        SummaryKpiCard(
                            label = "Pedidos",
                            value = summary.totalOrdersCount.toString(),
                            accentColor = CaixaColors.InkPrimary,
                            containerColor = CaixaColors.SurfaceWarm,
                            modifier = Modifier.weight(0.8f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SummaryKpiCard(
                            label = "Lanches",
                            value = "${summary.totalLanchesSold} un.",
                            accentColor = CaixaColors.BrandRed,
                            containerColor = CaixaColors.BrandRedSoft,
                            modifier = Modifier.weight(1f)
                        )
                        SummaryKpiCard(
                            label = "Bebidas",
                            value = "${summary.totalBebidasSold} un.",
                            accentColor = CaixaColors.InkPrimary,
                            containerColor = CaixaColors.CodeBadgeAmber.copy(alpha = 0.25f),
                            modifier = Modifier.weight(1f)
                        )
                        SummaryKpiCard(
                            label = "Adicionais",
                            value = "${summary.totalAddonsSold} un.",
                            accentColor = CaixaColors.BrandOrange,
                            containerColor = CaixaColors.BrandOrangeSoft,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (summary.pendingOrdersCount > 0 || summary.advancePaidOrdersCount > 0 || summary.partiallyPaidOrdersCount > 0) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, CaixaColors.OutlineWarm),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Recebido",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = CaixaColors.CashGreenDark,
                                        fontWeight = FontWeight.Bold
                                    )
                                    val paidOrdersText = if (summary.paidOrdersCount == 1) "1 pedido" else "${summary.paidOrdersCount} pedidos"
                                    val partialNote = if (summary.partiallyPaidOrdersCount > 0) ", inclui parciais" else ""
                                    Text(
                                        text = "${CurrencyUtils.formatBrl(summary.paidRevenueCents)} ($paidOrdersText, ${summary.advancePaidOrdersCount} adiant.$partialNote)",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = CaixaColors.CashGreenDark,
                                        fontWeight = FontWeight.SemiBold,
                                        textAlign = TextAlign.End,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                HorizontalDivider(color = CaixaColors.OutlineWarm)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Falta receber",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (summary.pendingOrdersCount > 0) CaixaColors.BrandOrange else CaixaColors.InkSecondary,
                                        fontWeight = FontWeight.Bold
                                    )
                                    val openOrdersText = if (summary.pendingOrdersCount == 1) "1 em aberto" else "${summary.pendingOrdersCount} em aberto"
                                    val partialOpenNote = if (summary.partiallyPaidOrdersCount > 0) {
                                        val word = if (summary.partiallyPaidOrdersCount == 1) "parcial" else "parciais"
                                        ", ${summary.partiallyPaidOrdersCount} $word"
                                    } else ""
                                    Text(
                                        text = "${CurrencyUtils.formatBrl(summary.pendingRevenueCents)} ($openOrdersText$partialOpenNote)",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (summary.pendingOrdersCount > 0) CaixaColors.WarningAmberInk else CaixaColors.InkSecondary,
                                        fontWeight = FontWeight.SemiBold,
                                        textAlign = TextAlign.End,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (summary.orders.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, CaixaColors.OutlineWarm),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 24.dp, vertical = 32.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ReceiptLong,
                                contentDescription = null,
                                tint = CaixaColors.OutlineStrong,
                                modifier = Modifier.size(52.dp)
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "Nenhuma venda em \"${selectedPeriod.label}\"",
                                style = MaterialTheme.typography.titleMedium,
                                color = CaixaColors.InkPrimary,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "As vendas fechadas no Caixa aparecem aqui automaticamente com a contagem de cada lanche, bebida e adicional.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = CaixaColors.InkSecondary,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            } else {
                // Lista compacta de pedidos logo abaixo do resumo
                item(key = "orders_header") {
                    SectionHeader(
                        title = "Pedidos",
                        trailing = "Toque p/ ver produtos"
                    )
                }

                items(
                    items = summary.orders,
                    key = { "order_${it.orderId}" }
                ) { order ->
                    val isExpanded = order.orderId in expandedOrderIds
                    OrderHistoryCard(
                        order = order,
                        formattedTime = timeFormatter.format(Date(order.createdAtMillis)),
                        isExpanded = isExpanded,
                        onToggleExpand = {
                            expandedOrderIds = if (isExpanded) {
                                expandedOrderIds - order.orderId
                            } else {
                                expandedOrderIds + order.orderId
                            }
                        },
                        onPartialPayClick = { partialPayOrderId = order.orderId },
                        onMarkPaidClick = { orderToMarkPaid = order },
                        onRenameClick = { orderToRename = order },
                        onEditOrderClick = {
                            if (viewModel.hasUnsavedCartForOtherOrder(order.orderId)) {
                                orderPendingEditConfirm = order
                            } else {
                                viewModel.startEditingOrder(order)
                                onNavigateToCaixa()
                            }
                        },
                        onDeleteClick = { orderToDelete = order }
                    )
                }

                // Contagem geral opcional recolhida por padrão
                item(key = "product_counts_toggle") {
                    val totalUnitsSold = summary.totalLanchesSold +
                        summary.totalBebidasSold +
                        summary.totalAddonsSold
                    Spacer(modifier = Modifier.height(4.dp))
                    Surface(
                        onClick = { showProductCounts = !showProductCounts },
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, CaixaColors.OutlineWarm),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "Contagem geral por produto",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = CaixaColors.InkPrimary,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = CaixaColors.SurfaceWarm
                                ) {
                                    Text(
                                        text = "$totalUnitsSold un.",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = CaixaColors.InkSecondary,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Icon(
                                imageVector = if (showProductCounts) {
                                    Icons.Rounded.ExpandLess
                                } else {
                                    Icons.Rounded.ExpandMore
                                },
                                contentDescription = if (showProductCounts) {
                                    "Ocultar contagem geral por produto"
                                } else {
                                    "Mostrar contagem geral por produto"
                                },
                                tint = CaixaColors.InkSecondary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }

                if (showProductCounts) {
                    val hasAnyBreakdown = summary.lanchesBreakdown.isNotEmpty() ||
                        summary.bebidasBreakdown.isNotEmpty() ||
                        summary.addonsBreakdown.isNotEmpty()

                    if (!hasAnyBreakdown) {
                        item(key = "breakdown_empty") {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, CaixaColors.OutlineWarm),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Nenhum produto vendido neste período.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = CaixaColors.InkSecondary,
                                    modifier = Modifier.padding(14.dp)
                                )
                            }
                        }
                    } else {
                        if (summary.lanchesBreakdown.isNotEmpty()) {
                            item(key = "breakdown_header_lanches") {
                                SectionHeader(
                                    title = "Lanches",
                                    trailing = "${summary.totalLanchesSold} un."
                                )
                            }
                            items(
                                items = summary.lanchesBreakdown,
                                key = { "lanche_${it.code}_${it.name}" }
                            ) { product ->
                                ProductBreakdownCard(product = product, isAddon = false)
                            }
                        }

                        if (summary.bebidasBreakdown.isNotEmpty()) {
                            item(key = "breakdown_header_bebidas") {
                                SectionHeader(
                                    title = "Bebidas",
                                    trailing = "${summary.totalBebidasSold} un."
                                )
                            }
                            items(
                                items = summary.bebidasBreakdown,
                                key = { "bebida_${it.code}_${it.name}" }
                            ) { product ->
                                ProductBreakdownCard(product = product, isAddon = false)
                            }
                        }

                        if (summary.addonsBreakdown.isNotEmpty()) {
                            item(key = "breakdown_header_addons") {
                                SectionHeader(
                                    title = "Adicionais",
                                    trailing = "${summary.totalAddonsSold} un."
                                )
                            }
                            items(
                                items = summary.addonsBreakdown,
                                key = { "addon_${it.name}" }
                            ) { product ->
                                ProductBreakdownCard(product = product, isAddon = true)
                            }
                        }
                    }
                }
            }
        }
    }

    // Confirmação dupla para zerar período
    if (clearStep == 1) {
        AlertDialog(
            onDismissRequest = { clearStep = 0 },
            title = { Text("Zerar vendas (${selectedPeriod.label})?") },
            text = {
                Text(
                    "Esta ação vai apagar ${summary.totalOrdersCount} pedido(s) registrados apenas no período \"${selectedPeriod.label}\" (${CurrencyUtils.formatBrl(summary.totalRevenueCents)})."
                )
            },
            confirmButton = {
                Button(
                    onClick = { clearStep = 2 },
                    colors = ButtonDefaults.buttonColors(containerColor = CaixaColors.BrandOrange)
                ) {
                    Text("Continuar", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { clearStep = 0 }) {
                    Text("Cancelar")
                }
            }
        )
    } else if (clearStep == 2) {
        AlertDialog(
            onDismissRequest = { clearStep = 0 },
            title = { Text("Confirmação final") },
            text = {
                Text(
                    "Tem certeza absoluta que deseja apagar todas as vendas do período \"${selectedPeriod.label}\"? Essa ação não pode ser desfeita."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.clearCurrentPeriodOrders()
                        clearStep = 0
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CaixaColors.DangerRed)
                ) {
                    Text("Sim, zerar agora", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { clearStep = 0 }) {
                    Text("Cancelar")
                }
            }
        )
    }

    val pendingOrder = orderToDelete
    if (pendingOrder != null) {
        AlertDialog(
            onDismissRequest = { orderToDelete = null },
            title = { Text("Estornar ${pendingOrder.displayTitle}?") },
            text = {
                Text(
                    "Deseja excluir este pedido no valor de ${CurrencyUtils.formatBrl(pendingOrder.totalCents)}? A contagem e o faturamento serão atualizados imediatamente."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteOrder(pendingOrder.orderId)
                        orderToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CaixaColors.DangerRed)
                ) {
                    Text("Excluir venda", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { orderToDelete = null }) {
                    Text("Cancelar")
                }
            }
        )
    }

    val unpaidOrder = orderToMarkPaid
    if (unpaidOrder != null) {
        AlertDialog(
            onDismissRequest = { orderToMarkPaid = null },
            title = {
                Text(
                    text = "Quitar ${unpaidOrder.displayTitle}",
                    fontWeight = FontWeight.ExtraBold
                )
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (unpaidOrder.isPartiallyPaid) {
                        Text(
                            text = "Total: ${CurrencyUtils.formatBrl(unpaidOrder.totalCents)} • Já pago: ${CurrencyUtils.formatBrl(unpaidOrder.effectivePaidCents)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = CaixaColors.InkSecondary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Text(
                        text = "Valor restante a quitar: ${CurrencyUtils.formatBrl(unpaidOrder.remainingCents)}. Escolha a forma de pagamento:",
                        style = MaterialTheme.typography.bodyMedium,
                        color = CaixaColors.InkPrimary,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    val methods = listOf(
                        "Dinheiro" to Icons.Rounded.Payments,
                        "PIX" to Icons.Rounded.QrCode2,
                        "Cartão" to Icons.Rounded.CreditCard
                    )
                    methods.forEach { (method, icon) ->
                        Button(
                            onClick = {
                                if (method == "Dinheiro") {
                                    cashPayoffOrder = unpaidOrder
                                    orderToMarkPaid = null
                                } else {
                                    viewModel.markOrderAsPaid(unpaidOrder.orderId, method)
                                    orderToMarkPaid = null
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CaixaColors.CashGreen,
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = method,
                                style = MaterialTheme.typography.titleSmall,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { orderToMarkPaid = null }) {
                    Text("Cancelar")
                }
            }
        )
    }

    val targetCashOrder = cashPayoffOrder
    if (targetCashOrder != null) {
        CashPayoffDialog(
            order = targetCashOrder,
            onBack = {
                orderToMarkPaid = targetCashOrder
                cashPayoffOrder = null
            },
            onDismiss = { cashPayoffOrder = null },
            onConfirm = { changeCents ->
                viewModel.markOrderAsPaid(
                    orderId = targetCashOrder.orderId,
                    paymentMethod = "Dinheiro",
                    changeCents = changeCents
                )
                cashPayoffOrder = null
            }
        )
    }

    val renameTarget = orderToRename
    if (renameTarget != null) {
        var draftName by remember(renameTarget.orderId, renameTarget.customerName) {
            mutableStateOf(renameTarget.customerName)
        }
        AlertDialog(
            onDismissRequest = { orderToRename = null },
            title = {
                Text(
                    text = "Nome do Pedido #${renameTarget.orderId}",
                    fontWeight = FontWeight.ExtraBold
                )
            },
            text = {
                OutlinedTextField(
                    value = draftName,
                    onValueChange = { draftName = it.replace('\n', ' ').replace('\r', ' ').take(60) },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Nome do pedido (opcional)") },
                    placeholder = { Text("Ex: família, João, Mesa 2") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    trailingIcon = {
                        if (draftName.isNotEmpty()) {
                            IconButton(onClick = { draftName = "" }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Limpar nome")
                            }
                        }
                    },
                    shape = RoundedCornerShape(12.dp)
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.renameOrder(renameTarget.orderId, draftName)
                        orderToRename = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CaixaColors.CashGreen)
                ) {
                    Text("Salvar", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { orderToRename = null }) {
                    Text("Cancelar")
                }
            }
        )
    }

    val confirmEditOrder = orderPendingEditConfirm
    if (confirmEditOrder != null) {
        AlertDialog(
            onDismissRequest = { orderPendingEditConfirm = null },
            title = {
                Text(
                    text = "Substituir comanda atual?",
                    fontWeight = FontWeight.ExtraBold
                )
            },
            text = {
                Text(
                    text = "Há itens na comanda do Caixa que ainda não foram salvos. Deseja descartá-los para alterar ${confirmEditOrder.displayTitle}?"
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.startEditingOrder(confirmEditOrder)
                        orderPendingEditConfirm = null
                        onNavigateToCaixa()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CaixaColors.BrandRed)
                ) {
                    Text("Sim, alterar pedido", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { orderPendingEditConfirm = null }) {
                    Text("Cancelar")
                }
            }
        )
    }

    if (livePartialOrder != null && !livePartialOrder.isPaid) {
        PartialPaymentSheet(
            order = livePartialOrder,
            onDismiss = { partialPayOrderId = null },
            onRegisterPayment = { amountCents, method, note, onReset ->
                viewModel.addPartialPayment(
                    orderId = livePartialOrder.orderId,
                    amountCents = amountCents,
                    paymentMethod = method,
                    note = note,
                    onSuccess = onReset
                )
            }
        )
    }
}

@Composable
private fun CashPayoffDialog(
    order: SaleOrderWithLines,
    onBack: () -> Unit,
    onDismiss: () -> Unit,
    onConfirm: (changeCents: Long) -> Unit
) {
    val amountDueCents = order.remainingCents
    var cashPaidText by remember(order.orderId, amountDueCents) { mutableStateOf("") }
    val parsedCashCents = remember(cashPaidText) {
        if (cashPaidText.isBlank()) null else CurrencyUtils.parseBrlToCents(cashPaidText)
    }
    val hasInvalidInput = cashPaidText.isNotBlank() && parsedCashCents == null
    val isInsufficient = parsedCashCents != null && parsedCashCents < amountDueCents
    val effectivePaidCents = parsedCashCents ?: amountDueCents
    val changeCents = if (!hasInvalidInput && !isInsufficient) {
        (effectivePaidCents - amountDueCents).coerceAtLeast(0L)
    } else null

    val shortcuts = remember(amountDueCents) {
        val next50 = ((amountDueCents / 5000L) + 1L) * 5000L
        val next100 = ((amountDueCents / 5000L) + 2L) * 5000L
        val higherBills = listOf(1000L, 2000L, 5000L, 10000L, 15000L, 20000L, next50, next100)
            .filter { it > amountDueCents }
            .distinct()
            .sorted()
            .take(2)
        listOf("Exato" to amountDueCents) + higherBills.map { cents ->
            "R$ ${cents / 100}" to cents
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Pagamento em Dinheiro — ${order.displayTitle}",
                fontWeight = FontWeight.ExtraBold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = CaixaColors.SurfaceWarm,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (order.isPartiallyPaid) {
                            Text(
                                text = "Total: ${CurrencyUtils.formatBrl(order.totalCents)} • Já pago: ${CurrencyUtils.formatBrl(order.effectivePaidCents)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = CaixaColors.InkSecondary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Valor a cobrar:",
                                style = MaterialTheme.typography.labelLarge,
                                color = CaixaColors.InkPrimary
                            )
                            Text(
                                text = CurrencyUtils.formatBrl(amountDueCents),
                                style = MaterialTheme.typography.titleMedium,
                                color = CaixaColors.BrandRed,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = cashPaidText,
                    onValueChange = { cashPaidText = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Valor pago em dinheiro (R$)") },
                    placeholder = { Text("Ex: ${formatReportCentsPlain(amountDueCents)}") },
                    singleLine = true,
                    isError = hasInvalidInput || isInsufficient,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Decimal,
                        imeAction = ImeAction.Done
                    ),
                    trailingIcon = {
                        if (cashPaidText.isNotEmpty()) {
                            IconButton(onClick = { cashPaidText = "" }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Limpar valor")
                            }
                        }
                    },
                    shape = RoundedCornerShape(12.dp)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    shortcuts.forEach { (label, cents) ->
                        OutlinedButton(
                            onClick = { cashPaidText = formatReportCentsPlain(cents) },
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(36.dp)
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                when {
                    hasInvalidInput -> {
                        Surface(
                            color = CaixaColors.DangerSoft,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Digite um valor válido (ex: 50,00).",
                                style = MaterialTheme.typography.bodySmall,
                                color = CaixaColors.DangerRed,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                    isInsufficient && parsedCashCents != null -> {
                        Surface(
                            color = CaixaColors.DangerSoft,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Faltam ${CurrencyUtils.formatBrl(amountDueCents - parsedCashCents)} para quitar o pedido.",
                                style = MaterialTheme.typography.bodySmall,
                                color = CaixaColors.DangerRed,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                    changeCents != null -> {
                        Surface(
                            color = CaixaColors.CashGreenSoft,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, CaixaColors.CashGreen.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                if (parsedCashCents != null) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Valor pago em dinheiro:",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = CaixaColors.CashGreenDark,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = CurrencyUtils.formatBrl(parsedCashCents),
                                            style = MaterialTheme.typography.titleSmall,
                                            color = CaixaColors.CashGreenDark,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Troco a devolver:",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = CaixaColors.CashGreenDark,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = CurrencyUtils.formatBrl(changeCents),
                                        fontSize = 20.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = CaixaColors.CashGreenDark
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(changeCents ?: 0L) },
                enabled = !hasInvalidInput && !isInsufficient,
                colors = ButtonDefaults.buttonColors(
                    containerColor = CaixaColors.CashGreen,
                    contentColor = Color.White
                ),
                shape = RoundedCornerShape(10.dp)
            ) {
                Text(
                    text = "Confirmar Pagamento",
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onBack) {
                Text("Voltar")
            }
        }
    )
}

@Composable
private fun SummaryKpiCard(
    label: String,
    value: String,
    accentColor: Color,
    containerColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = containerColor,
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.2f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = CaixaColors.InkSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = value,
                fontSize = 20.sp,
                fontWeight = FontWeight.ExtraBold,
                color = accentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun SectionHeader(title: String, trailing: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold,
            color = CaixaColors.InkPrimary
        )
        Text(
            text = trailing,
            style = MaterialTheme.typography.labelLarge,
            color = CaixaColors.InkSecondary
        )
    }
}

@Composable
private fun ProductBreakdownCard(
    product: ProductSalesCount,
    isAddon: Boolean
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, CaixaColors.OutlineWarm),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (isAddon) CaixaColors.BrandOrange else CaixaColors.BrandRed)
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "${product.totalQuantitySold}x",
                    style = MaterialTheme.typography.titleSmall,
                    color = Color.White,
                    fontWeight = FontWeight.ExtraBold
                )
            }

            Spacer(modifier = Modifier.width(10.dp))

            if (!isAddon && product.code.isNotBlank()) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(CaixaColors.CodeBadgeAmber)
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = product.code,
                        style = MaterialTheme.typography.labelMedium,
                        color = CaixaColors.CodeBadgeText,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
            }

            Text(
                text = product.name,
                style = MaterialTheme.typography.titleSmall,
                color = CaixaColors.InkPrimary,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )

            Spacer(modifier = Modifier.width(8.dp))

            Text(
                text = CurrencyUtils.formatBrl(product.totalRevenueCents),
                style = MaterialTheme.typography.titleSmall,
                color = CaixaColors.CashGreen,
                fontWeight = FontWeight.ExtraBold
            )
        }
    }
}

@Composable
private fun OrderHistoryCard(
    order: SaleOrderWithLines,
    formattedTime: String,
    isExpanded: Boolean,
    onToggleExpand: () -> Unit,
    onPartialPayClick: () -> Unit,
    onMarkPaidClick: () -> Unit,
    onRenameClick: () -> Unit,
    onEditOrderClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    val groupedLines = remember(order.lines) {
        order.lines.groupBy { it.parentLineKey }
    }
    val mainItemsCount = remember(order.lines) {
        order.lines.filterNot { it.isAddon }.sumOf { it.quantity }
    }
    val itemsCountLabel = "$mainItemsCount ${if (mainItemsCount == 1) "item" else "itens"}"

    val statusBadgeText = when {
        order.isPaid && order.isAdvancePayment -> "PAGO ADIANTADO"
        order.isPaid && order.payments.size > 1 -> "PAGO (${order.payments.size}x DIVIDIDO)"
        order.isPaid -> "PAGO • ${order.paymentMethod}"
        order.isPartiallyPaid -> "PARCIAL • FALTA ${CurrencyUtils.formatBrl(order.remainingCents)}"
        else -> "PENDENTE"
    }
    val statusBadgeContainer = if (order.isPaid) CaixaColors.CashGreenSoft else CaixaColors.BrandOrangeSoft
    val statusBadgeContent = if (order.isPaid) CaixaColors.CashGreenDark else CaixaColors.WarningAmberInk

    Surface(
        onClick = onToggleExpand,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (order.isPaid) 1.dp else 1.5.dp,
            color = if (order.isPaid) CaixaColors.OutlineWarm else CaixaColors.BrandOrange
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            // Cabeçalho compacto (sempre visível)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Surface(
                        color = if (!order.isPaid) CaixaColors.BrandRedSoft else CaixaColors.SurfaceWarmStrong,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = order.displayTitle,
                            style = MaterialTheme.typography.titleMedium,
                            color = CaixaColors.InkPrimary,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            color = statusBadgeContainer,
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier.weight(1f, fill = false)
                        ) {
                            Text(
                                text = statusBadgeText,
                                style = MaterialTheme.typography.labelSmall,
                                color = statusBadgeContent,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Schedule,
                                contentDescription = null,
                                tint = CaixaColors.InkSecondary,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = "$formattedTime • $itemsCountLabel",
                                style = MaterialTheme.typography.labelSmall,
                                color = CaixaColors.InkSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = CurrencyUtils.formatBrl(order.totalCents),
                        style = MaterialTheme.typography.titleMedium,
                        color = if (order.isPaid) CaixaColors.CashGreen else CaixaColors.BrandOrange,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1
                    )
                    Icon(
                        imageVector = if (isExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = if (isExpanded) {
                            "Recolher ${order.displayTitle}"
                        } else {
                            "Ver produtos de ${order.displayTitle}"
                        },
                        tint = CaixaColors.InkSecondary,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            // Conteúdo expandido (somente ao tocar no pedido)
            AnimatedVisibility(visible = isExpanded) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    HorizontalDivider(color = CaixaColors.OutlineWarm)
                    Spacer(modifier = Modifier.height(8.dp))

                    // Lista de produtos deste pedido
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        groupedLines.values.forEach { group ->
                            val mainLines = group.filterNot { it.isAddon }
                            val addonLines = group.filter { it.isAddon }

                            mainLines.forEach { line ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    val codePrefix = if (line.code.isNotBlank()) "${line.code} - " else ""
                                    Text(
                                        text = "${line.quantity}x $codePrefix${line.name}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = CaixaColors.InkPrimary,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = CurrencyUtils.formatBrl(line.subtotalCents),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = CaixaColors.InkPrimary,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            addonLines.forEach { addon ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "+ ${addon.quantity}x Adicional ${addon.name}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = CaixaColors.BrandOrange,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = CurrencyUtils.formatBrl(addon.subtotalCents),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = CaixaColors.InkSecondary,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Surface(
                        color = CaixaColors.SurfaceWarm,
                        shape = RoundedCornerShape(999.dp)
                    ) {
                        Text(
                            text = "Forma: ${order.paymentMethod}",
                            style = MaterialTheme.typography.labelSmall,
                            color = CaixaColors.InkPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }

                    if (!order.isPaid && order.isPartiallyPaid) {
                        val progress = if (order.totalCents > 0L) {
                            (order.effectivePaidCents.toFloat() / order.totalCents.toFloat()).coerceIn(0f, 1f)
                        } else 0f
                        Spacer(modifier = Modifier.height(8.dp))
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(7.dp)
                                .clip(RoundedCornerShape(999.dp)),
                            color = CaixaColors.CashGreen,
                            trackColor = CaixaColors.OutlineWarm
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Pago: ${CurrencyUtils.formatBrl(order.effectivePaidCents)} • Falta: ${CurrencyUtils.formatBrl(order.remainingCents)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = CaixaColors.WarningAmberInk,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    if (order.payments.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = CaixaColors.AppBackground,
                            border = BorderStroke(1.dp, CaixaColors.OutlineWarm),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text(
                                    text = "Pagamentos registrados",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CaixaColors.InkSecondary,
                                    fontWeight = FontWeight.Bold
                                )
                                order.payments.forEachIndexed { index, payment ->
                                    val noteLabel = payment.note.ifBlank { "Pagamento ${index + 1}" }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "• $noteLabel (${payment.paymentMethod})",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = CaixaColors.InkPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = CurrencyUtils.formatBrl(payment.amountCents),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = CaixaColors.CashGreenDark,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (!order.isPaid) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = onPartialPayClick,
                                border = BorderStroke(1.dp, CaixaColors.BrandOrange),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(38.dp)
                            ) {
                                Text(
                                    text = "+ Pagar Parcial",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = CaixaColors.BrandOrange,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Button(
                                onClick = onMarkPaidClick,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = CaixaColors.CashGreen,
                                    contentColor = Color.White
                                ),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(38.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "Quitar (${CurrencyUtils.formatBrl(order.remainingCents)})",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = onEditOrderClick,
                        border = BorderStroke(1.2.dp, CaixaColors.BrandRed),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(38.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = null,
                            tint = CaixaColors.BrandRed,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Alterar pedido",
                            style = MaterialTheme.typography.labelMedium,
                            color = CaixaColors.BrandRed,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }

                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(
                            onClick = onRenameClick,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = null,
                                tint = CaixaColors.InkPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (order.customerName.isBlank()) "Adicionar nome" else "Editar nome",
                                style = MaterialTheme.typography.labelMedium,
                                color = CaixaColors.InkPrimary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        TextButton(
                            onClick = onDeleteClick,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = null,
                                tint = CaixaColors.DangerRed,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Estornar pedido",
                                style = MaterialTheme.typography.labelMedium,
                                color = CaixaColors.DangerRed,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

private data class OrderUnitOption(
    val unitKey: String,
    val label: String,
    val shortName: String,
    val amountCents: Long
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PartialPaymentSheet(
    order: SaleOrderWithLines,
    onDismiss: () -> Unit,
    onRegisterPayment: (amountCents: Long, paymentMethod: String, note: String, onSuccess: () -> Unit) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var peopleCount by remember { mutableIntStateOf(2) }
    var amountText by remember { mutableStateOf("") }
    var noteText by remember { mutableStateOf("") }
    var noteAutoFilled by remember { mutableStateOf(false) }
    var selectedMethod by remember { mutableStateOf("PIX") }
    var cashReceivedText by remember { mutableStateOf("") }
    var showItemPicker by remember { mutableStateOf(false) }
    var selectedUnitKeys by remember { mutableStateOf<Set<String>>(emptySet()) }

    val orderUnits = remember(order.lines) {
        val grouped = order.lines.groupBy { it.parentLineKey }
        buildList {
            grouped.forEach { (groupKey, group) ->
                val mainLines = group.filterNot { it.isAddon }
                val addonLines = group.filter { it.isAddon }
                val totalAddonsCents = addonLines.sumOf { it.subtotalCents }
                val totalMainQty = mainLines.sumOf { it.quantity }
                val addonSummary = if (addonLines.isNotEmpty()) {
                    " + " + addonLines.joinToString(", ") { "${it.quantity}x ${it.name}" }
                } else ""

                if (mainLines.isNotEmpty() && totalMainQty > 0) {
                    val baseAddonPerUnit = totalAddonsCents / totalMainQty
                    val addonRemainder = (totalAddonsCents % totalMainQty).toInt()
                    var groupUnitIndex = 0
                    mainLines.forEach { main ->
                        val codePrefix = if (main.code.isNotBlank()) "${main.code} - " else ""
                        for (u in 1..main.quantity) {
                            val unitAddonCents = baseAddonPerUnit + (if (groupUnitIndex < addonRemainder) 1L else 0L)
                            groupUnitIndex += 1
                            val unitSuffix = if (main.quantity > 1) " ($u/${main.quantity})" else ""
                            add(
                                OrderUnitOption(
                                    unitKey = "${groupKey}#${main.id}#$u",
                                    label = "$codePrefix${main.name}$addonSummary$unitSuffix",
                                    shortName = main.name,
                                    amountCents = main.unitPriceCents + unitAddonCents
                                )
                            )
                        }
                    }
                } else {
                    add(
                        OrderUnitOption(
                            unitKey = "${groupKey}#group",
                            label = group.joinToString(", ") { "${it.quantity}x ${it.name}" },
                            shortName = group.firstOrNull()?.name ?: "Item",
                            amountCents = group.sumOf { it.subtotalCents }
                        )
                    )
                }
            }
        }
    }

    val remainingCents = order.remainingCents
    val suggestedShare = CurrencyUtils.nextEqualShareCents(remainingCents, peopleCount)
    val parsedAmountCents = remember(amountText) {
        if (amountText.isBlank()) null else CurrencyUtils.parseBrlToCents(amountText)
    }
    val amountError = when {
        amountText.isBlank() -> null
        parsedAmountCents == null -> "Digite um valor válido (ex: 25,00)."
        parsedAmountCents <= 0L -> "O valor deve ser maior que zero."
        parsedAmountCents > remainingCents ->
            "Valor excede o restante (${CurrencyUtils.formatBrl(remainingCents)})."
        else -> null
    }
    val isAmountValid = parsedAmountCents != null && parsedAmountCents in 1L..remainingCents
    val isCash = selectedMethod == "Dinheiro"
    val parsedCashCents = remember(cashReceivedText) {
        if (cashReceivedText.isBlank()) null else CurrencyUtils.parseBrlToCents(cashReceivedText)
    }
    val hasInvalidCash = isCash && cashReceivedText.isNotBlank() && parsedCashCents == null
    val isCashInsufficient = isCash &&
        parsedAmountCents != null &&
        parsedAmountCents in 1L..remainingCents &&
        parsedCashCents != null &&
        parsedCashCents < parsedAmountCents
    val changeCents = if (
        isCash &&
        parsedAmountCents != null &&
        parsedAmountCents in 1L..remainingCents &&
        parsedCashCents != null &&
        parsedCashCents >= parsedAmountCents
    ) {
        parsedCashCents - parsedAmountCents
    } else null

    val progress = if (order.totalCents > 0L) {
        (order.effectivePaidCents.toFloat() / order.totalCents.toFloat()).coerceIn(0f, 1f)
    } else 0f

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(horizontal = 16.dp)
        ) {
            Text(
                text = "${order.displayTitle} — Pagar Parcial",
                style = MaterialTheme.typography.headlineSmall
            )
            Spacer(modifier = Modifier.height(10.dp))

            // Banner de resumo e progresso
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = CaixaColors.AppBackground,
                border = BorderStroke(1.dp, CaixaColors.OutlineWarm),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Total",
                                style = MaterialTheme.typography.labelSmall,
                                color = CaixaColors.InkSecondary
                            )
                            Text(
                                text = CurrencyUtils.formatBrl(order.totalCents),
                                style = MaterialTheme.typography.titleSmall,
                                color = CaixaColors.InkPrimary,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = "Já Pago",
                                style = MaterialTheme.typography.labelSmall,
                                color = CaixaColors.CashGreenDark
                            )
                            Text(
                                text = CurrencyUtils.formatBrl(order.effectivePaidCents),
                                style = MaterialTheme.typography.titleSmall,
                                color = CaixaColors.CashGreenDark,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                        Column(
                            horizontalAlignment = Alignment.End,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = "Falta Pagar",
                                style = MaterialTheme.typography.labelSmall,
                                color = CaixaColors.BrandOrange
                            )
                            Text(
                                text = CurrencyUtils.formatBrl(remainingCents),
                                style = MaterialTheme.typography.titleSmall,
                                color = CaixaColors.BrandOrange,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }

                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(999.dp)),
                        color = CaixaColors.CashGreen,
                        trackColor = CaixaColors.OutlineWarm
                    )

                    if (order.payments.isNotEmpty()) {
                        HorizontalDivider(color = CaixaColors.OutlineWarm)
                        Text(
                            text = "Pagamentos anteriores",
                            style = MaterialTheme.typography.labelSmall,
                            color = CaixaColors.InkSecondary,
                            fontWeight = FontWeight.Bold
                        )
                        order.payments.forEachIndexed { index, payment ->
                            val noteLabel = payment.note.ifBlank { "Pagamento ${index + 1}" }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "• $noteLabel (${payment.paymentMethod})",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = CaixaColors.InkPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = CurrencyUtils.formatBrl(payment.amountCents),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = CaixaColors.CashGreenDark,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Calculadora de divisão do restante
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = CaixaColors.SurfaceWarm,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Dividir restante entre:",
                            style = MaterialTheme.typography.labelMedium,
                            color = CaixaColors.InkPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Surface(
                                onClick = { if (peopleCount > 2) peopleCount -= 1 },
                                shape = RoundedCornerShape(8.dp),
                                color = Color.White,
                                border = BorderStroke(1.dp, CaixaColors.OutlineStrong),
                                modifier = Modifier.size(30.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.Remove,
                                        contentDescription = "Diminuir pessoas",
                                        tint = if (peopleCount > 2) CaixaColors.InkPrimary else CaixaColors.OutlineStrong,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                            Text(
                                text = "$peopleCount pessoas",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = CaixaColors.InkPrimary
                            )
                            Surface(
                                onClick = { if (peopleCount < 20) peopleCount += 1 },
                                shape = RoundedCornerShape(8.dp),
                                color = CaixaColors.BrandOrange,
                                modifier = Modifier.size(30.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.Add,
                                        contentDescription = "Aumentar pessoas",
                                        tint = Color.White,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            amountText = formatReportCentsPlain(suggestedShare)
                            selectedUnitKeys = emptySet()
                            if (noteAutoFilled) {
                                noteText = ""
                                noteAutoFilled = false
                            }
                        },
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, CaixaColors.BrandOrange),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(36.dp)
                    ) {
                        Text(
                            text = "Usar parte (${CurrencyUtils.formatBrl(suggestedShare)})",
                            style = MaterialTheme.typography.labelMedium,
                            color = CaixaColors.BrandOrange,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Chips rápidos: Escolher itens e Restante
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    onClick = { showItemPicker = !showItemPicker },
                    shape = RoundedCornerShape(10.dp),
                    color = if (showItemPicker || selectedUnitKeys.isNotEmpty()) {
                        CaixaColors.BrandOrangeSoft
                    } else {
                        CaixaColors.AppBackground
                    },
                    border = BorderStroke(
                        1.dp,
                        if (showItemPicker || selectedUnitKeys.isNotEmpty()) {
                            CaixaColors.BrandOrange
                        } else {
                            CaixaColors.OutlineStrong
                        }
                    ),
                    modifier = Modifier.weight(1f)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (selectedUnitKeys.isNotEmpty()) {
                                "Itens (${selectedUnitKeys.size})"
                            } else {
                                "Escolher itens"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = if (showItemPicker || selectedUnitKeys.isNotEmpty()) {
                                CaixaColors.BrandOrange
                            } else {
                                CaixaColors.InkPrimary
                            },
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Icon(
                            imageVector = if (showItemPicker) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = null,
                            tint = if (showItemPicker || selectedUnitKeys.isNotEmpty()) {
                                CaixaColors.BrandOrange
                            } else {
                                CaixaColors.InkSecondary
                            },
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                Surface(
                    onClick = {
                        amountText = formatReportCentsPlain(remainingCents)
                        selectedUnitKeys = emptySet()
                        if (noteAutoFilled) {
                            noteText = ""
                            noteAutoFilled = false
                        }
                    },
                    shape = RoundedCornerShape(10.dp),
                    color = CaixaColors.CashGreenSoft,
                    border = BorderStroke(1.dp, CaixaColors.CashGreen.copy(alpha = 0.5f)),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = "Restante (${CurrencyUtils.formatBrl(remainingCents)})",
                            style = MaterialTheme.typography.labelMedium,
                            color = CaixaColors.CashGreenDark,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            AnimatedVisibility(visible = showItemPicker) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = CaixaColors.AppBackground,
                    border = BorderStroke(1.dp, CaixaColors.OutlineWarm),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp, vertical = 4.dp)
                    ) {
                        orderUnits.forEachIndexed { idx, unit ->
                            if (idx > 0) HorizontalDivider(color = CaixaColors.OutlineWarm)
                            val isChecked = unit.unitKey in selectedUnitKeys
                            val toggleUnit: (Boolean) -> Unit = { checked ->
                                val nextKeys = if (checked) {
                                    selectedUnitKeys + unit.unitKey
                                } else {
                                    selectedUnitKeys - unit.unitKey
                                }
                                selectedUnitKeys = nextKeys
                                val selectedUnits = orderUnits.filter { it.unitKey in nextKeys }
                                val sumCents = selectedUnits.sumOf { it.amountCents }
                                amountText = if (sumCents > 0L) formatReportCentsPlain(sumCents) else ""
                                if (noteText.isBlank() || noteAutoFilled) {
                                    noteText = when {
                                        selectedUnits.isEmpty() -> ""
                                        selectedUnits.size <= 2 ->
                                            selectedUnits.joinToString(", ") { it.shortName }
                                        else -> "${selectedUnits.size} itens"
                                    }
                                    noteAutoFilled = selectedUnits.isNotEmpty()
                                }
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { toggleUnit(!isChecked) }
                                    .padding(vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = isChecked,
                                    onCheckedChange = toggleUnit,
                                    colors = CheckboxDefaults.colors(checkedColor = CaixaColors.BrandOrange),
                                    modifier = Modifier.size(34.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = unit.label,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = CaixaColors.InkPrimary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = CurrencyUtils.formatBrl(unit.amountCents),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = CaixaColors.InkPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            OutlinedTextField(
                value = amountText,
                onValueChange = {
                    amountText = it
                    selectedUnitKeys = emptySet()
                },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Valor a pagar agora (R$)") },
                placeholder = { Text("Ex: ${formatReportCentsPlain(suggestedShare)}") },
                singleLine = true,
                isError = amountError != null,
                supportingText = amountError?.let { msg ->
                    { Text(text = msg, color = CaixaColors.DangerRed) }
                },
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Decimal,
                    imeAction = ImeAction.Next
                ),
                trailingIcon = {
                    if (amountText.isNotEmpty()) {
                        IconButton(onClick = {
                            amountText = ""
                            selectedUnitKeys = emptySet()
                        }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Limpar valor")
                        }
                    }
                },
                shape = RoundedCornerShape(12.dp)
            )

            Spacer(modifier = Modifier.height(8.dp))

            OutlinedTextField(
                value = noteText,
                onValueChange = {
                    noteText = it
                    noteAutoFilled = false
                },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Identificação (opcional)") },
                placeholder = { Text("Ex: Pessoa ${order.payments.size + 1}") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                shape = RoundedCornerShape(12.dp)
            )

            Spacer(modifier = Modifier.height(10.dp))

            val methods = listOf(
                "Dinheiro" to Icons.Rounded.Payments,
                "PIX" to Icons.Rounded.QrCode2,
                "Cartão" to Icons.Rounded.CreditCard
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                methods.forEach { (method, icon) ->
                    val selected = selectedMethod == method
                    Surface(
                        onClick = { selectedMethod = method },
                        shape = RoundedCornerShape(10.dp),
                        color = if (selected) CaixaColors.BrandRed else CaixaColors.AppBackground,
                        border = BorderStroke(
                            width = if (selected) 1.5.dp else 1.dp,
                            color = if (selected) CaixaColors.BrandRed else CaixaColors.OutlineStrong
                        ),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp, vertical = 9.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = if (selected) Color.White else CaixaColors.InkPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = method,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (selected) Color.White else CaixaColors.InkPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            if (isCash) {
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = cashReceivedText,
                    onValueChange = { cashReceivedText = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Recebido em dinheiro (R$) — p/ troco") },
                    placeholder = { Text("Ex: 50,00") },
                    singleLine = true,
                    isError = hasInvalidCash || isCashInsufficient,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Decimal,
                        imeAction = ImeAction.Done
                    ),
                    trailingIcon = {
                        if (cashReceivedText.isNotEmpty()) {
                            IconButton(onClick = { cashReceivedText = "" }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Limpar recebido")
                            }
                        }
                    },
                    shape = RoundedCornerShape(12.dp)
                )
                Spacer(modifier = Modifier.height(6.dp))
                when {
                    hasInvalidCash -> {
                        Text(
                            text = "Digite um valor válido recebido em dinheiro.",
                            style = MaterialTheme.typography.bodySmall,
                            color = CaixaColors.DangerRed,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    isCashInsufficient && parsedCashCents != null && parsedAmountCents != null -> {
                        Text(
                            text = "Faltam ${CurrencyUtils.formatBrl(parsedAmountCents - parsedCashCents)} para este pagamento.",
                            style = MaterialTheme.typography.bodySmall,
                            color = CaixaColors.DangerRed,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    changeCents != null -> {
                        Surface(
                            color = CaixaColors.CashGreenSoft,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Troco a devolver:",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = CaixaColors.CashGreenDark
                                )
                                Text(
                                    text = CurrencyUtils.formatBrl(changeCents),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = CaixaColors.CashGreenDark
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            val isPayingFullRemaining = parsedAmountCents != null && parsedAmountCents == remainingCents
            val primaryLabel = when {
                isPayingFullRemaining && parsedAmountCents != null ->
                    "Quitar Restante — ${CurrencyUtils.formatBrl(parsedAmountCents)}"
                isAmountValid && parsedAmountCents != null ->
                    "Registrar Pagamento — ${CurrencyUtils.formatBrl(parsedAmountCents)}"
                else -> "Registrar Pagamento"
            }

            Button(
                onClick = {
                    val amount = parsedAmountCents ?: return@Button
                    val effectiveNote = noteText.trim()
                        .ifEmpty { "Pessoa ${order.payments.size + 1}" }
                    onRegisterPayment(amount, selectedMethod, effectiveNote) {
                        amountText = ""
                        noteText = ""
                        noteAutoFilled = false
                        cashReceivedText = ""
                        selectedUnitKeys = emptySet()
                        showItemPicker = false
                    }
                },
                enabled = isAmountValid && !hasInvalidCash && !isCashInsufficient,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isPayingFullRemaining) CaixaColors.CashGreen else CaixaColors.BrandOrange,
                    contentColor = Color.White
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                Text(
                    text = primaryLabel,
                    style = MaterialTheme.typography.titleSmall,
                    color = Color.White,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            TextButton(
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Fechar (pagar restante depois)",
                    color = CaixaColors.InkSecondary,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(14.dp))
            Spacer(modifier = Modifier.navigationBarsPadding())
        }
    }
}
