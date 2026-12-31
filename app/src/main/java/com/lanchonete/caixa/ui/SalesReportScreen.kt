package com.lanchonete.caixa.ui

import android.content.ActivityNotFoundException
import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SalesReportScreen(viewModel: CaixaViewModel) {
    val selectedPeriod by viewModel.selectedPeriod.collectAsStateWithLifecycle()
    val summary by viewModel.salesSummary.collectAsStateWithLifecycle()
    val context = LocalContext.current

    var clearStep by remember { mutableIntStateOf(0) }
    var orderToDelete by remember { mutableStateOf<SaleOrderWithLines?>(null) }
    var orderToMarkPaid by remember { mutableStateOf<SaleOrderWithLines?>(null) }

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
                    if (summary.pendingOrdersCount > 0 || summary.advancePaidOrdersCount > 0) {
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
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Recebido",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = CaixaColors.CashGreenDark,
                                        fontWeight = FontWeight.Bold
                                    )
                                    val paidOrdersText = if (summary.paidOrdersCount == 1) "1 pedido" else "${summary.paidOrdersCount} pedidos"
                                    Text(
                                        text = "${CurrencyUtils.formatBrl(summary.paidRevenueCents)} ($paidOrdersText, sendo ${summary.advancePaidOrdersCount} adiant.)",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = CaixaColors.CashGreenDark,
                                        fontWeight = FontWeight.SemiBold,
                                        textAlign = TextAlign.End
                                    )
                                }
                                HorizontalDivider(color = CaixaColors.OutlineWarm)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Pendente",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (summary.pendingOrdersCount > 0) CaixaColors.BrandOrange else CaixaColors.InkSecondary,
                                        fontWeight = FontWeight.Bold
                                    )
                                    val pendingOrdersText = if (summary.pendingOrdersCount == 1) "1 pedido" else "${summary.pendingOrdersCount} pedidos"
                                    Text(
                                        text = "${CurrencyUtils.formatBrl(summary.pendingRevenueCents)} ($pendingOrdersText)",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (summary.pendingOrdersCount > 0) CaixaColors.WarningAmberInk else CaixaColors.InkSecondary,
                                        fontWeight = FontWeight.SemiBold,
                                        textAlign = TextAlign.End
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
                // Contagem por lanche vendido
                item {
                    SectionHeader(
                        title = "Contagem por Lanche Vendido",
                        trailing = "${summary.totalLanchesSold} un."
                    )
                }

                if (summary.lanchesBreakdown.isEmpty()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, CaixaColors.OutlineWarm),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Nenhum lanche vendido neste período.",
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(14.dp)
                            )
                        }
                    }
                } else {
                    items(
                        items = summary.lanchesBreakdown,
                        key = { "lanche_${it.code}_${it.name}" }
                    ) { product ->
                        ProductBreakdownCard(product = product, isAddon = false)
                    }
                }

                // Contagem por bebida vendida
                item {
                    Spacer(modifier = Modifier.height(4.dp))
                    SectionHeader(
                        title = "Contagem por Bebida Vendida",
                        trailing = "${summary.totalBebidasSold} un."
                    )
                }

                if (summary.bebidasBreakdown.isEmpty()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, CaixaColors.OutlineWarm),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Nenhuma bebida vendida neste período.",
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(14.dp)
                            )
                        }
                    }
                } else {
                    items(
                        items = summary.bebidasBreakdown,
                        key = { "bebida_${it.code}_${it.name}" }
                    ) { product ->
                        ProductBreakdownCard(product = product, isAddon = false)
                    }
                }

                // Contagem por adicional vendido
                item {
                    Spacer(modifier = Modifier.height(4.dp))
                    SectionHeader(
                        title = "Contagem por Adicional Vendido",
                        trailing = "${summary.totalAddonsSold} un."
                    )
                }

                if (summary.addonsBreakdown.isEmpty()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, CaixaColors.OutlineWarm),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Nenhum adicional vendido neste período.",
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(14.dp)
                            )
                        }
                    }
                } else {
                    items(
                        items = summary.addonsBreakdown,
                        key = { "addon_${it.name}" }
                    ) { product ->
                        ProductBreakdownCard(product = product, isAddon = true)
                    }
                }

                // Histórico de pedidos
                item {
                    Spacer(modifier = Modifier.height(4.dp))
                    SectionHeader(
                        title = "Histórico de Pedidos",
                        trailing = "${summary.totalOrdersCount} pedido${if (summary.totalOrdersCount == 1) "" else "s"}"
                    )
                }

                items(
                    items = summary.orders,
                    key = { "order_${it.orderId}" }
                ) { order ->
                    OrderHistoryCard(
                        order = order,
                        formattedTime = timeFormatter.format(Date(order.createdAtMillis)),
                        onMarkPaidClick = { orderToMarkPaid = order },
                        onDeleteClick = { orderToDelete = order }
                    )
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
            title = { Text("Estornar venda #${pendingOrder.orderId}?") },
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
                    text = "Marcar pedido #${unpaidOrder.orderId} como Pago",
                    fontWeight = FontWeight.ExtraBold
                )
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Valor: ${CurrencyUtils.formatBrl(unpaidOrder.totalCents)}. Escolha a forma de pagamento:",
                        style = MaterialTheme.typography.bodyMedium,
                        color = CaixaColors.InkPrimary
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
                                viewModel.markOrderAsPaid(unpaidOrder.orderId, method)
                                orderToMarkPaid = null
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
    onMarkPaidClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    val groupedLines = remember(order.lines) {
        order.lines.groupBy { it.parentLineKey }
    }

    val statusBadgeText = when {
        order.isPaid && order.isAdvancePayment -> "PAGO ADIANTADO"
        order.isPaid -> "PAGO"
        else -> "PENDENTE"
    }
    val statusBadgeContainer = if (order.isPaid) CaixaColors.CashGreenSoft else CaixaColors.BrandOrangeSoft
    val statusBadgeContent = if (order.isPaid) CaixaColors.CashGreenDark else CaixaColors.WarningAmberInk

    Surface(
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "#${order.orderId}",
                        style = MaterialTheme.typography.labelLarge,
                        color = CaixaColors.InkPrimary
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Schedule,
                            contentDescription = null,
                            tint = CaixaColors.InkSecondary,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = formattedTime,
                            style = MaterialTheme.typography.labelMedium,
                            color = CaixaColors.InkSecondary
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = CurrencyUtils.formatBrl(order.totalCents),
                        style = MaterialTheme.typography.titleMedium,
                        color = if (order.isPaid) CaixaColors.CashGreen else CaixaColors.BrandOrange,
                        fontWeight = FontWeight.ExtraBold
                    )
                    IconButton(
                        onClick = onDeleteClick,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Estornar pedido #${order.orderId}",
                            tint = CaixaColors.DangerRed,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(5.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        color = statusBadgeContainer,
                        shape = RoundedCornerShape(999.dp)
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
                    Surface(
                        color = CaixaColors.SurfaceWarm,
                        shape = RoundedCornerShape(999.dp)
                    ) {
                        Text(
                            text = order.paymentMethod,
                            style = MaterialTheme.typography.labelSmall,
                            color = CaixaColors.InkPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }

                if (!order.isPaid) {
                    Button(
                        onClick = onMarkPaidClick,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CaixaColors.CashGreen,
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier.height(30.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Marcar como Pago",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            HorizontalDivider(color = CaixaColors.OutlineWarm)
            Spacer(modifier = Modifier.height(6.dp))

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
        }
    }
}
