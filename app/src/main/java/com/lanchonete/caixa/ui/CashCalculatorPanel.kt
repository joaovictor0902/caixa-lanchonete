package com.lanchonete.caixa.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lanchonete.caixa.model.CurrencyUtils
import com.lanchonete.caixa.ui.theme.CaixaColors

@Composable
fun CashCalculatorPanel(
    expression: String,
    onExpressionChange: (String) -> Unit,
    amountDueCents: Long?,
    modifier: Modifier = Modifier,
    changeLabel: String = "Troco a devolver:",
    missingContextLabel: String = "completar a venda",
    showZeroChangeWhenEmpty: Boolean = false
) {
    val eval = remember(expression) {
        CurrencyUtils.evaluateCashExpressionToCents(expression)
    }
    val canExact = amountDueCents != null && amountDueCents > 0L

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = CaixaColors.AppBackground,
        border = BorderStroke(1.dp, CaixaColors.OutlineStrong),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Visor da expressão e soma parcial
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = CaixaColors.CardSurface,
                border = BorderStroke(
                    1.dp,
                    if (eval != null && !eval.isValid) CaixaColors.DangerRed else CaixaColors.OutlineWarm
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Payments,
                                contentDescription = null,
                                tint = CaixaColors.CashGreenDark,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = "Calculadora — Dinheiro entregue",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = CaixaColors.InkSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (expression.isNotEmpty()) {
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Limpar",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = CaixaColors.DangerRed,
                                modifier = Modifier
                                    .clickable { onExpressionChange("") }
                                    .padding(horizontal = 4.dp, vertical = 2.dp)
                            )
                        }
                    }

                    Text(
                        text = expression.ifBlank { "Toque nos valores (ex: 50 + 10 + 2)" },
                        style = if (expression.isBlank()) {
                            MaterialTheme.typography.bodyMedium
                        } else {
                            MaterialTheme.typography.titleMedium
                        },
                        fontWeight = if (expression.isBlank()) FontWeight.Normal else FontWeight.ExtraBold,
                        color = if (expression.isBlank()) CaixaColors.InkSecondary else CaixaColors.InkPrimary,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )

                    if (eval != null && eval.isValid) {
                        val countTag = if (eval.termsCents.size > 1) " (${eval.termsCents.size} valores)" else ""
                        Text(
                            text = "Soma$countTag = ${CurrencyUtils.formatBrl(eval.totalCents)}",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = CaixaColors.CashGreenDark
                        )
                    }
                }
            }

            // Grade 2x4 de cédulas rápidas e valor exato
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    listOf(2, 5, 10, 20).forEach { bill ->
                        QuickBillChip(
                            label = "+$bill",
                            onClick = { onExpressionChange(CurrencyUtils.appendCashBill(expression, bill)) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    listOf(50, 100, 200).forEach { bill ->
                        QuickBillChip(
                            label = "+$bill",
                            onClick = { onExpressionChange(CurrencyUtils.appendCashBill(expression, bill)) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Surface(
                        onClick = {
                            onExpressionChange(
                                CurrencyUtils.applyCashCalculatorKey(expression, "EXATO", amountDueCents)
                            )
                        },
                        enabled = canExact,
                        shape = RoundedCornerShape(8.dp),
                        color = if (canExact) CaixaColors.SurfaceWarm else CaixaColors.CardSurface,
                        border = BorderStroke(
                            1.dp,
                            CaixaColors.BrandOrange.copy(alpha = if (canExact) 0.6f else 0.25f)
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(33.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "Exato",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (canExact) CaixaColors.BrandOrange else CaixaColors.InkSecondary.copy(alpha = 0.5f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // Teclado numérico da calculadora
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    listOf("7", "8", "9").forEach { digit ->
                        CalcKeyButton(
                            label = digit,
                            onClick = {
                                onExpressionChange(
                                    CurrencyUtils.applyCashCalculatorKey(expression, digit, amountDueCents)
                                )
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    CalcKeyButton(
                        label = "⌫",
                        containerColor = CaixaColors.SurfaceWarm,
                        contentColor = CaixaColors.InkPrimary,
                        onClick = {
                            onExpressionChange(
                                CurrencyUtils.applyCashCalculatorKey(expression, "⌫", amountDueCents)
                            )
                        },
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    listOf("4", "5", "6").forEach { digit ->
                        CalcKeyButton(
                            label = digit,
                            onClick = {
                                onExpressionChange(
                                    CurrencyUtils.applyCashCalculatorKey(expression, digit, amountDueCents)
                                )
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    CalcKeyButton(
                        label = "C",
                        containerColor = CaixaColors.DangerSoft,
                        contentColor = CaixaColors.DangerRed,
                        borderColor = CaixaColors.DangerRed.copy(alpha = 0.35f),
                        onClick = {
                            onExpressionChange(
                                CurrencyUtils.applyCashCalculatorKey(expression, "C", amountDueCents)
                            )
                        },
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    listOf("1", "2", "3", ",").forEach { key ->
                        CalcKeyButton(
                            label = key,
                            onClick = {
                                onExpressionChange(
                                    CurrencyUtils.applyCashCalculatorKey(expression, key, amountDueCents)
                                )
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        CalcKeyButton(
                            label = "0",
                            onClick = {
                                onExpressionChange(
                                    CurrencyUtils.applyCashCalculatorKey(expression, "0", amountDueCents)
                                )
                            },
                            modifier = Modifier.weight(1f)
                        )
                        CalcKeyButton(
                            label = "00",
                            onClick = {
                                onExpressionChange(
                                    CurrencyUtils.applyCashCalculatorKey(expression, "00", amountDueCents)
                                )
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    CalcKeyButton(
                        label = "+ Somar",
                        containerColor = CaixaColors.BrandOrange,
                        contentColor = Color.White,
                        borderColor = CaixaColors.BrandOrange,
                        onClick = {
                            onExpressionChange(
                                CurrencyUtils.applyCashCalculatorKey(expression, "+", amountDueCents)
                            )
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Banner de resultado / troco / falta
            when {
                eval != null && !eval.isValid -> {
                    Surface(
                        color = CaixaColors.DangerSoft,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.WarningAmber,
                                contentDescription = null,
                                tint = CaixaColors.DangerRed,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Expressão inválida (ex: 50 + 10 + 2).",
                                style = MaterialTheme.typography.bodySmall,
                                color = CaixaColors.DangerRed,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
                eval != null && eval.isValid && amountDueCents != null && eval.totalCents < amountDueCents -> {
                    val missingCents = amountDueCents - eval.totalCents
                    Surface(
                        color = CaixaColors.DangerSoft,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.WarningAmber,
                                contentDescription = null,
                                tint = CaixaColors.DangerRed,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Entregue: ${CurrencyUtils.formatBrl(eval.totalCents)} • Faltam ${CurrencyUtils.formatBrl(missingCents)} para $missingContextLabel.",
                                style = MaterialTheme.typography.bodySmall,
                                color = CaixaColors.DangerRed,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
                eval != null && eval.isValid && amountDueCents != null && eval.totalCents >= amountDueCents -> {
                    val changeCents = eval.totalCents - amountDueCents
                    val countSuffix = if (eval.termsCents.size > 1) " (${eval.termsCents.size} valores)" else ""
                    Surface(
                        color = CaixaColors.CashGreenSoft,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, CaixaColors.CashGreen.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Total entregue$countSuffix:",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = CaixaColors.CashGreenDark,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = CurrencyUtils.formatBrl(eval.totalCents),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = CaixaColors.CashGreenDark,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = changeLabel,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = CaixaColors.CashGreenDark,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = CurrencyUtils.formatBrl(changeCents),
                                    fontSize = 19.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = CaixaColors.CashGreenDark
                                )
                            }
                        }
                    }
                }
                eval != null && eval.isValid && amountDueCents == null -> {
                    Surface(
                        color = CaixaColors.SurfaceWarm,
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
                                text = "Total entregue:",
                                style = MaterialTheme.typography.bodySmall,
                                color = CaixaColors.InkPrimary,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = CurrencyUtils.formatBrl(eval.totalCents),
                                style = MaterialTheme.typography.titleSmall,
                                color = CaixaColors.InkPrimary,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }
                eval == null && showZeroChangeWhenEmpty && amountDueCents != null -> {
                    Surface(
                        color = CaixaColors.CashGreenSoft,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, CaixaColors.CashGreen.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = changeLabel,
                                style = MaterialTheme.typography.titleSmall,
                                color = CaixaColors.CashGreenDark,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = CurrencyUtils.formatBrl(0L),
                                fontSize = 19.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = CaixaColors.CashGreenDark
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickBillChip(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(8.dp),
        color = CaixaColors.CashGreenSoft,
        border = BorderStroke(1.dp, CaixaColors.CashGreen.copy(alpha = 0.45f)),
        modifier = modifier.height(33.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.ExtraBold,
                color = CaixaColors.CashGreenDark,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun CalcKeyButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = CaixaColors.CardSurface,
    contentColor: Color = CaixaColors.InkPrimary,
    borderColor: Color = CaixaColors.OutlineWarm
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(9.dp),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier.height(39.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.ExtraBold,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
