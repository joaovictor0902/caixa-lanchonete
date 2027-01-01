package com.lanchonete.caixa.model

import kotlinx.coroutines.flow.Flow
import java.math.BigDecimal
import java.text.NumberFormat
import java.util.Locale

enum class ItemCategory {
    LANCHE,
    BEBIDA,
    ADICIONAL
}

data class MenuItem(
    val id: Long = 0L,
    val code: String,
    val name: String,
    val description: String,
    val priceCents: Long,
    val category: ItemCategory,
    val isActive: Boolean = true,
    val sortOrder: Int = 0
)

data class SelectedAddon(
    val menuItemId: Long,
    val name: String,
    val unitPriceCents: Long,
    val quantity: Int = 1
) {
    val subtotalCents: Long
        get() = unitPriceCents * quantity
}

data class CartLineItem(
    val lineId: String,
    val menuItemId: Long,
    val code: String,
    val name: String,
    val basePriceCents: Long,
    val quantity: Int = 1,
    val addons: List<SelectedAddon> = emptyList(),
    val category: ItemCategory = ItemCategory.LANCHE
) {
    val addonsPerUnitCents: Long
        get() = addons.sumOf { it.subtotalCents }

    val unitTotalCents: Long
        get() = basePriceCents + addonsPerUnitCents

    val lineTotalCents: Long
        get() = unitTotalCents * quantity
}

data class SaleOrderLine(
    val id: Long = 0L,
    val orderId: Long = 0L,
    val menuItemId: Long,
    val code: String,
    val name: String,
    val category: ItemCategory,
    val unitPriceCents: Long,
    val quantity: Int,
    val parentLineKey: String,
    val isAddon: Boolean
) {
    val subtotalCents: Long
        get() = unitPriceCents * quantity
}

data class DraftPayment(
    val amountCents: Long,
    val paymentMethod: String,
    val note: String = "",
    val paidUnitKeys: Set<String> = emptySet()
)

data class SalePayment(
    val id: Long = 0L,
    val orderId: Long = 0L,
    val amountCents: Long,
    val paymentMethod: String,
    val note: String = "",
    val paidAtMillis: Long = 0L,
    val paidUnitKeys: Set<String> = emptySet()
)

data class SaleOrderWithLines(
    val orderId: Long,
    val createdAtMillis: Long,
    val totalCents: Long,
    val paymentMethod: String,
    val lines: List<SaleOrderLine>,
    val isPaid: Boolean = true,
    val isAdvancePayment: Boolean = false,
    val paidAmountCents: Long = if (isPaid) totalCents else 0L,
    val payments: List<SalePayment> = emptyList(),
    val customerName: String = ""
) {
    val displayTitle: String
        get() {
            val clean = customerName.trim()
            return if (clean.isNotEmpty()) "Pedido #$orderId ($clean)" else "Pedido #$orderId"
        }

    val effectivePaidCents: Long
        get() = if (isPaid) totalCents else paidAmountCents.coerceIn(0L, totalCents)

    val remainingCents: Long
        get() = (totalCents - effectivePaidCents).coerceAtLeast(0L)

    val isPartiallyPaid: Boolean
        get() = !isPaid && effectivePaidCents in 1L until totalCents

    val paidUnitKeys: Set<String>
        get() = payments.flatMap { it.paidUnitKeys }.toSet()
}

data class ProductSalesCount(
    val name: String,
    val code: String,
    val isAddon: Boolean,
    val totalQuantitySold: Int,
    val totalRevenueCents: Long
)

data class SalesSummary(
    val totalRevenueCents: Long,
    val paidRevenueCents: Long = totalRevenueCents,
    val pendingRevenueCents: Long = 0L,
    val totalOrdersCount: Int,
    val paidOrdersCount: Int = totalOrdersCount,
    val pendingOrdersCount: Int = 0,
    val partiallyPaidOrdersCount: Int = 0,
    val advancePaidOrdersCount: Int = 0,
    val totalLanchesSold: Int,
    val totalBebidasSold: Int = 0,
    val totalAddonsSold: Int,
    val lanchesBreakdown: List<ProductSalesCount>,
    val bebidasBreakdown: List<ProductSalesCount> = emptyList(),
    val addonsBreakdown: List<ProductSalesCount>,
    val orders: List<SaleOrderWithLines>
)

interface CaixaRepository {
    fun observeAllMenuItems(): Flow<List<MenuItem>>
    fun observeOrdersInRange(startMillis: Long, endMillis: Long): Flow<List<SaleOrderWithLines>>
    suspend fun ensureSeeded()
    suspend fun upsertMenuItem(item: MenuItem): Long
    suspend fun deleteMenuItem(id: Long)
    suspend fun restoreDefaultMenu()
    suspend fun recordSale(
        cartItems: List<CartLineItem>,
        paymentMethod: String,
        isPaid: Boolean = true,
        isAdvancePayment: Boolean = false,
        initialPayments: List<DraftPayment> = emptyList(),
        customerName: String = ""
    ): Long
    suspend fun addPartialPayment(
        orderId: Long,
        amountCents: Long,
        paymentMethod: String,
        note: String = "",
        paidUnitKeys: Set<String> = emptySet()
    )
    suspend fun markOrderPaid(orderId: Long, paymentMethod: String)
    suspend fun updateOrderCustomerName(orderId: Long, customerName: String)
    suspend fun updateOrder(
        orderId: Long,
        cartItems: List<CartLineItem>,
        paymentMethod: String,
        isPaid: Boolean = true,
        isAdvancePayment: Boolean = false,
        payments: List<DraftPayment> = emptyList(),
        customerName: String = ""
    )
    suspend fun deleteOrder(orderId: Long)
    suspend fun clearOrdersInRange(startMillis: Long, endMillis: Long)
}

data class CashCalcEvaluation(
    val totalCents: Long,
    val termsCents: List<Long>,
    val isValid: Boolean
)

object CurrencyUtils {
    private val brLocale: Locale = Locale.forLanguageTag("pt-BR")
    private val allowedCharsRegex = Regex("""[0-9.,]+""")
    private val brThousandsOnlyRegex = Regex("""[1-9]\d{0,2}(\.\d{3})+""")

    fun formatBrl(cents: Long): String {
        val formatter = NumberFormat.getCurrencyInstance(brLocale)
        return formatter.format(BigDecimal.valueOf(cents, 2))
            .replace('\u00A0', ' ')
            .replace('\u202F', ' ')
    }

    fun formatCentsPlain(cents: Long): String {
        val safe = cents.coerceAtLeast(0L)
        val reais = safe / 100
        val rem = safe % 100
        return if (rem == 0L) "$reais,00" else String.format(brLocale, "%d,%02d", reais, rem)
    }

    fun encodeUnitKeys(keys: Set<String>): String {
        if (keys.isEmpty()) return ""
        return keys
            .asSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
            .joinToString("\n")
    }

    fun decodeUnitKeys(raw: String): Set<String> {
        if (raw.isBlank()) return emptySet()
        return raw
            .lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .toSet()
    }

    fun evaluateCashExpressionToCents(expression: String): CashCalcEvaluation? {
        if (expression.isBlank()) return null
        var raw = expression
            .replace('\u00A0', ' ')
            .replace('\u202F', ' ')
            .trim()
        if (raw.endsWith("+")) {
            raw = raw.dropLast(1).trimEnd()
            if (raw.isEmpty() || raw.endsWith("+")) {
                return CashCalcEvaluation(0L, emptyList(), isValid = false)
            }
        }
        val segments = raw.split('+')
        val terms = mutableListOf<Long>()
        var sum = 0L
        for (rawSegment in segments) {
            val segment = rawSegment.trim()
            if (segment.isEmpty()) {
                return CashCalcEvaluation(0L, emptyList(), isValid = false)
            }
            val candidate = if (segment.endsWith(",") || segment.endsWith(".")) {
                val prefix = segment.dropLast(1)
                if (prefix.isNotEmpty() && prefix.all { it.isDigit() }) prefix else segment
            } else {
                segment
            }
            val cents = parseBrlToCents(candidate)
                ?: return CashCalcEvaluation(0L, emptyList(), isValid = false)
            sum = try {
                Math.addExact(sum, cents)
            } catch (_: ArithmeticException) {
                return CashCalcEvaluation(0L, emptyList(), isValid = false)
            }
            terms.add(cents)
        }
        return CashCalcEvaluation(totalCents = sum, termsCents = terms, isValid = true)
    }

    fun appendCashBill(expression: String, billReais: Int): String {
        if (billReais <= 0) return expression
        var base = expression.trimEnd()
        if (base.endsWith(",") || base.endsWith(".")) {
            base = base.dropLast(1).trimEnd()
        }
        return when {
            base.isEmpty() -> "$billReais"
            base.endsWith("+") -> "$base $billReais"
            else -> "$base + $billReais"
        }
    }

    fun applyCashCalculatorKey(
        expression: String,
        key: String,
        exactAmountCents: Long? = null
    ): String {
        return when (key) {
            "C" -> ""
            "EXATO" -> if (exactAmountCents != null && exactAmountCents > 0L) {
                formatCentsPlain(exactAmountCents)
            } else {
                expression
            }
            "⌫" -> when {
                expression.isEmpty() -> ""
                expression.endsWith(" + ") -> expression.dropLast(3)
                expression.endsWith(" +") -> expression.dropLast(2)
                else -> expression.dropLast(1)
            }
            "+" -> {
                var base = expression.trimEnd()
                if (base.endsWith(",") || base.endsWith(".")) {
                    base = base.dropLast(1).trimEnd()
                }
                when {
                    base.isEmpty() -> ""
                    base.endsWith("+") -> "$base "
                    else -> "$base + "
                }
            }
            "," -> {
                val currentTerm = expression.substringAfterLast('+').trim()
                if (currentTerm.contains(',') || currentTerm.contains('.')) return expression
                val prefix = if (expression.trimEnd().endsWith("+") && !expression.endsWith(" ")) {
                    "${expression.trimEnd()} "
                } else {
                    expression
                }
                if (currentTerm.isEmpty()) "${prefix}0," else "$prefix,"
            }
            "0", "1", "2", "3", "4", "5", "6", "7", "8", "9", "00" -> {
                val currentTerm = expression.substringAfterLast('+').trim()
                val prefix = if (expression.trimEnd().endsWith("+") && !expression.endsWith(" ")) {
                    "${expression.trimEnd()} "
                } else {
                    expression
                }
                if (currentTerm.contains(',') || currentTerm.contains('.')) {
                    val sepIdx = maxOf(currentTerm.lastIndexOf(','), currentTerm.lastIndexOf('.'))
                    val fracLen = currentTerm.length - sepIdx - 1
                    if (fracLen >= 2) return expression
                    if (fracLen == 1 && key == "00") return "${prefix}0"
                    return "$prefix$key"
                }
                val digitsOnly = currentTerm.filter { it.isDigit() }
                if (digitsOnly.length >= 7) return expression
                if (digitsOnly.length == 6 && key == "00") return "${prefix}0"
                when {
                    currentTerm.isEmpty() -> if (key == "00") "${prefix}0" else "$prefix$key"
                    currentTerm == "0" -> if (key == "0" || key == "00") expression else "${expression.dropLast(1)}$key"
                    else -> "$prefix$key"
                }
            }
            else -> expression
        }
    }

    fun parseBrlToCents(input: String): Long? {
        val cleaned = input
            .replace('\u00A0', ' ')
            .replace('\u202F', ' ')
            .replace("R$", "", ignoreCase = true)
            .replace(" ", "")
            .trim()

        if (cleaned.isEmpty() || cleaned.contains('-')) return null
        if (!allowedCharsRegex.matches(cleaned)) return null

        val lastComma = cleaned.lastIndexOf(',')
        val lastDot = cleaned.lastIndexOf('.')

        val normalized: String = when {
            lastComma >= 0 && lastDot >= 0 -> {
                val decimalSep = if (lastComma > lastDot) ',' else '.'
                val thousandsSep = if (decimalSep == ',') '.' else ','
                if (cleaned.count { it == decimalSep } != 1) return null
                val parts = cleaned.split(decimalSep)
                val integerPart = parts[0]
                val fractionPart = parts[1]
                if (integerPart.isEmpty() || fractionPart.length !in 1..2) return null
                val thousandsGroups = integerPart.split(thousandsSep)
                if (thousandsGroups.any { it.isEmpty() }) return null
                if (thousandsGroups.size > 1) {
                    if (thousandsGroups[0].length !in 1..3) return null
                    if (thousandsGroups.drop(1).any { it.length != 3 }) return null
                }
                "${thousandsGroups.joinToString("")}.$fractionPart"
            }

            lastComma >= 0 -> {
                if (cleaned.count { it == ',' } != 1) return null
                val parts = cleaned.split(',')
                val integerPart = parts[0]
                val fractionPart = parts[1]
                if (fractionPart.length !in 1..2) return null
                "${integerPart.ifEmpty { "0" }}.$fractionPart"
            }

            lastDot >= 0 -> {
                if (brThousandsOnlyRegex.matches(cleaned)) {
                    cleaned.replace(".", "")
                } else {
                    if (cleaned.count { it == '.' } != 1) return null
                    val parts = cleaned.split('.')
                    val integerPart = parts[0]
                    val fractionPart = parts[1]
                    if (fractionPart.length !in 1..2) return null
                    "${integerPart.ifEmpty { "0" }}.$fractionPart"
                }
            }

            else -> cleaned
        }

        return try {
            val cents = BigDecimal(normalized)
                .multiply(BigDecimal(100))
                .longValueExact()
            if (cents < 0L) null else cents
        } catch (_: NumberFormatException) {
            null
        } catch (_: ArithmeticException) {
            null
        }
    }

    fun splitIntoEqualShares(totalCents: Long, peopleCount: Int): List<Long> {
        if (peopleCount <= 0) return emptyList()
        val safeTotal = totalCents.coerceAtLeast(0L)
        val base = safeTotal / peopleCount
        val remainder = (safeTotal % peopleCount).toInt()
        val normalCount = peopleCount - remainder
        return List(peopleCount) { index ->
            if (index < normalCount) base else base + 1L
        }
    }

    fun nextEqualShareCents(remainingCents: Long, remainingPeopleCount: Int): Long {
        val safeRemaining = remainingCents.coerceAtLeast(0L)
        if (safeRemaining == 0L) return 0L
        val people = remainingPeopleCount.coerceAtLeast(1)
        return safeRemaining / people
    }

    fun formatPaymentSummaryLabel(methods: List<String>, isFullyPaid: Boolean): String {
        val cleaned = methods.map { it.trim() }.filter { it.isNotEmpty() }
        val distinct = cleaned.distinct()
        if (distinct.isEmpty()) {
            return if (isFullyPaid) "Dinheiro" else "A pagar"
        }
        if (!isFullyPaid) {
            return "Parcial (${distinct.joinToString(" + ")})"
        }
        return if (cleaned.size <= 1 && distinct.size == 1) {
            distinct.first()
        } else {
            "Dividido (${distinct.joinToString(" + ")})"
        }
    }

    fun summarizeOrders(orders: List<SaleOrderWithLines>): SalesSummary {
        val allLines = orders.flatMap { it.lines }
        val lancheLines = allLines.filter { !it.isAddon && it.category == ItemCategory.LANCHE }
        val bebidaLines = allLines.filter { !it.isAddon && it.category == ItemCategory.BEBIDA }
        val addonLines = allLines.filter { it.isAddon || it.category == ItemCategory.ADICIONAL }

        val lanchesBreakdown = lancheLines
            .groupBy { it.code to it.name }
            .map { (key, lines) ->
                ProductSalesCount(
                    name = key.second,
                    code = key.first,
                    isAddon = false,
                    totalQuantitySold = lines.sumOf { it.quantity },
                    totalRevenueCents = lines.sumOf { it.subtotalCents }
                )
            }
            .sortedWith(
                compareByDescending<ProductSalesCount> { it.totalQuantitySold }
                    .thenByDescending { it.totalRevenueCents }
                    .thenBy { it.code }
            )

        val bebidasBreakdown = bebidaLines
            .groupBy { it.code to it.name }
            .map { (key, lines) ->
                ProductSalesCount(
                    name = key.second,
                    code = key.first,
                    isAddon = false,
                    totalQuantitySold = lines.sumOf { it.quantity },
                    totalRevenueCents = lines.sumOf { it.subtotalCents }
                )
            }
            .sortedWith(
                compareByDescending<ProductSalesCount> { it.totalQuantitySold }
                    .thenByDescending { it.totalRevenueCents }
                    .thenBy { it.code }
            )

        val addonsBreakdown = addonLines
            .groupBy { it.name }
            .map { (name, lines) ->
                ProductSalesCount(
                    name = name,
                    code = lines.minOf { it.code },
                    isAddon = true,
                    totalQuantitySold = lines.sumOf { it.quantity },
                    totalRevenueCents = lines.sumOf { it.subtotalCents }
                )
            }
            .sortedWith(
                compareByDescending<ProductSalesCount> { it.totalQuantitySold }
                    .thenByDescending { it.totalRevenueCents }
                    .thenBy { it.name }
            )

        val paidRevenueCents = orders.sumOf { it.effectivePaidCents }
        val pendingRevenueCents = orders.sumOf { it.remainingCents }
        val paidOrdersCount = orders.count { it.isPaid }
        val pendingOrdersCount = orders.count { !it.isPaid }
        val partiallyPaidOrdersCount = orders.count { it.isPartiallyPaid }
        val advancePaidOrdersCount = orders.count { it.isPaid && it.isAdvancePayment }

        val sortedOrders = orders.sortedWith(
            compareBy<SaleOrderWithLines> { it.isPaid }
                .thenByDescending { it.createdAtMillis }
                .thenByDescending { it.orderId }
        )

        return SalesSummary(
            totalRevenueCents = orders.sumOf { it.totalCents },
            paidRevenueCents = paidRevenueCents,
            pendingRevenueCents = pendingRevenueCents,
            totalOrdersCount = orders.size,
            paidOrdersCount = paidOrdersCount,
            pendingOrdersCount = pendingOrdersCount,
            partiallyPaidOrdersCount = partiallyPaidOrdersCount,
            advancePaidOrdersCount = advancePaidOrdersCount,
            totalLanchesSold = lancheLines.sumOf { it.quantity },
            totalBebidasSold = bebidaLines.sumOf { it.quantity },
            totalAddonsSold = addonLines.sumOf { it.quantity },
            lanchesBreakdown = lanchesBreakdown,
            bebidasBreakdown = bebidasBreakdown,
            addonsBreakdown = addonsBreakdown,
            orders = sortedOrders
        )
    }
}

data class SeparatedOrderUnit(
    val unitKey: String,
    val label: String,
    val shortName: String,
    val amountCents: Long
)

object CartLineMerger {
    private data class AddonSignature(
        val menuItemId: Long,
        val name: String,
        val unitPriceCents: Long,
        val quantity: Int
    )

    private data class LineMergeKey(
        val menuItemId: Long,
        val code: String,
        val name: String,
        val basePriceCents: Long,
        val category: ItemCategory,
        val addons: List<AddonSignature>
    )

    fun normalizeAddons(addons: List<SelectedAddon>): List<SelectedAddon> {
        if (addons.isEmpty()) return emptyList()
        return addons
            .filter { it.quantity > 0 }
            .groupBy { Triple(it.menuItemId, it.name, it.unitPriceCents) }
            .map { (key, group) ->
                SelectedAddon(
                    menuItemId = key.first,
                    name = key.second,
                    unitPriceCents = key.third,
                    quantity = group.sumOf { it.quantity }
                )
            }
            .sortedWith(compareBy<SelectedAddon>({ it.menuItemId }, { it.name }, { it.unitPriceCents }))
    }

    private fun keyFor(line: CartLineItem): LineMergeKey {
        val normalized = normalizeAddons(line.addons)
        return LineMergeKey(
            menuItemId = line.menuItemId,
            code = line.code,
            name = line.name,
            basePriceCents = line.basePriceCents,
            category = line.category,
            addons = normalized.map {
                AddonSignature(
                    menuItemId = it.menuItemId,
                    name = it.name,
                    unitPriceCents = it.unitPriceCents,
                    quantity = it.quantity
                )
            }
        )
    }

    fun merge(items: List<CartLineItem>): List<CartLineItem> =
        mergeWithTarget(items, preferredLineId = null).first

    fun mergeWithTarget(
        items: List<CartLineItem>,
        preferredLineId: String?
    ): Pair<List<CartLineItem>, String?> {
        if (items.isEmpty()) return emptyList<CartLineItem>() to null
        val buckets = LinkedHashMap<LineMergeKey, CartLineItem>()
        var survivingTargetId: String? = null

        items.forEach { rawLine ->
            if (rawLine.quantity <= 0) return@forEach
            val normalizedLine = rawLine.copy(addons = normalizeAddons(rawLine.addons))
            val key = keyFor(normalizedLine)
            val existing = buckets[key]
            if (existing == null) {
                buckets[key] = normalizedLine
                if (rawLine.lineId == preferredLineId) {
                    survivingTargetId = normalizedLine.lineId
                }
            } else {
                val merged = existing.copy(quantity = existing.quantity + normalizedLine.quantity)
                buckets[key] = merged
                if (rawLine.lineId == preferredLineId || existing.lineId == preferredLineId) {
                    survivingTargetId = merged.lineId
                }
            }
        }

        return buckets.values.toList() to survivingTargetId
    }

    fun expandToSeparatedUnits(items: List<CartLineItem>): List<SeparatedOrderUnit> {
        val merged = merge(items)
        return buildList {
            merged.forEach { line ->
                val codePrefix = if (line.code.isNotBlank()) "${line.code} - " else ""
                val addonSummary = if (line.addons.isNotEmpty()) {
                    " + " + line.addons.joinToString(", ") {
                        if (it.quantity > 1) "${it.quantity}x ${it.name}" else it.name
                    }
                } else ""
                for (u in 1..line.quantity) {
                    val unitSuffix = if (line.quantity > 1) " ($u/${line.quantity})" else ""
                    add(
                        SeparatedOrderUnit(
                            unitKey = "${line.lineId}#$u",
                            label = "1x $codePrefix${line.name}$addonSummary$unitSuffix",
                            shortName = line.name,
                            amountCents = line.unitTotalCents
                        )
                    )
                }
            }
        }
    }
}

object OrderLineMapper {
    fun toCartItems(lines: List<SaleOrderLine>): List<CartLineItem> {
        if (lines.isEmpty()) return emptyList()
        val grouped = lines.groupBy { it.parentLineKey }
        var syntheticCounter = 0
        val rawItems = buildList {
            grouped.forEach { (groupKey, groupLines) ->
                val mainLines = groupLines.filterNot { it.isAddon }
                val addonLines = groupLines.filter { it.isAddon }
                if (mainLines.isEmpty()) return@forEach

                val firstMain = mainLines.first()
                val mainQty = firstMain.quantity.coerceAtLeast(1)
                val evenAddons = addonLines.all { it.quantity % mainQty == 0 }

                if (evenAddons) {
                    syntheticCounter += 1
                    add(
                        CartLineItem(
                            lineId = groupKey.ifBlank { "edit_${firstMain.id}_$syntheticCounter" },
                            menuItemId = firstMain.menuItemId,
                            code = firstMain.code,
                            name = firstMain.name,
                            basePriceCents = firstMain.unitPriceCents,
                            quantity = mainQty,
                            addons = addonLines.mapNotNull { addon ->
                                val perUnit = addon.quantity / mainQty
                                if (perUnit <= 0) null
                                else SelectedAddon(
                                    menuItemId = addon.menuItemId,
                                    name = addon.name,
                                    unitPriceCents = addon.unitPriceCents,
                                    quantity = perUnit
                                )
                            },
                            category = firstMain.category
                        )
                    )
                } else {
                    for (u in 0 until mainQty) {
                        syntheticCounter += 1
                        val unitAddons = addonLines.mapNotNull { addon ->
                            val base = addon.quantity / mainQty
                            val rem = addon.quantity % mainQty
                            val unitQty = base + (if (u < rem) 1 else 0)
                            if (unitQty <= 0) null
                            else SelectedAddon(
                                menuItemId = addon.menuItemId,
                                name = addon.name,
                                unitPriceCents = addon.unitPriceCents,
                                quantity = unitQty
                            )
                        }
                        add(
                            CartLineItem(
                                lineId = "${groupKey.ifBlank { "edit_${firstMain.id}" }}_u${u + 1}_$syntheticCounter",
                                menuItemId = firstMain.menuItemId,
                                code = firstMain.code,
                                name = firstMain.name,
                                basePriceCents = firstMain.unitPriceCents,
                                quantity = 1,
                                addons = unitAddons,
                                category = firstMain.category
                            )
                        )
                    }
                }

                mainLines.drop(1).forEach { extra ->
                    syntheticCounter += 1
                    add(
                        CartLineItem(
                            lineId = "${groupKey.ifBlank { "edit" }}_extra_${extra.id}_$syntheticCounter",
                            menuItemId = extra.menuItemId,
                            code = extra.code,
                            name = extra.name,
                            basePriceCents = extra.unitPriceCents,
                            quantity = extra.quantity.coerceAtLeast(1),
                            addons = emptyList(),
                            category = extra.category
                        )
                    )
                }
            }
        }
        return CartLineMerger.merge(rawItems)
    }

    fun toSeparatedUnits(lines: List<SaleOrderLine>): List<SeparatedOrderUnit> {
        return CartLineMerger.expandToSeparatedUnits(toCartItems(lines))
    }
}
