package com.lanchonete.caixa

import com.lanchonete.caixa.data.InitialMenuSeed
import com.lanchonete.caixa.model.CartLineItem
import com.lanchonete.caixa.model.CurrencyUtils
import com.lanchonete.caixa.model.ItemCategory
import com.lanchonete.caixa.model.OrderLineMapper
import com.lanchonete.caixa.model.SaleOrderLine
import com.lanchonete.caixa.model.SaleOrderWithLines
import com.lanchonete.caixa.model.SalePayment
import com.lanchonete.caixa.model.SelectedAddon
import com.lanchonete.caixa.update.AppUpdater
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CaixaLogicTest {

    @Test
    fun initialMenuSeed_has32Lanches40BebidasAnd11AddonsWithExactValues() {
        val items = InitialMenuSeed.defaultItems()
        val lanches = items.filter { it.category == ItemCategory.LANCHE }
        val bebidas = items.filter { it.category == ItemCategory.BEBIDA }
        val addons = items.filter { it.category == ItemCategory.ADICIONAL }

        assertEquals(83, items.size)
        assertEquals(32, lanches.size)
        assertEquals(40, bebidas.size)
        assertEquals(11, addons.size)

        val expectedCodes = (1..32).map { it.toString().padStart(2, '0') }
        assertEquals(expectedCodes, lanches.map { it.code })
        assertEquals((1..32).toList(), lanches.map { it.sortOrder })

        val expectedPrices = mapOf(
            "01" to 2000L,
            "02" to 2000L,
            "03" to 2000L,
            "04" to 2200L,
            "05" to 2200L,
            "06" to 2400L,
            "07" to 2500L,
            "08" to 2500L,
            "09" to 2200L,
            "10" to 2200L,
            "11" to 2300L,
            "12" to 2300L,
            "13" to 2800L,
            "14" to 2800L,
            "15" to 2800L,
            "16" to 3500L,
            "17" to 3500L,
            "18" to 0L,
            "19" to 0L,
            "20" to 0L,
            "21" to 0L,
            "22" to 0L,
            "23" to 0L,
            "24" to 0L,
            "25" to 0L,
            "26" to 3800L,
            "27" to 3800L,
            "28" to 3800L,
            "29" to 0L,
            "30" to 0L,
            "31" to 0L,
            "32" to 0L
        )
        val inactiveCodes = ((18..25) + (29..32)).map { it.toString().padStart(2, '0') }.toSet()

        lanches.forEach { lanche ->
            assertEquals("Preço incorreto para ${lanche.code}", expectedPrices[lanche.code], lanche.priceCents)
            if (lanche.code in inactiveCodes) {
                assertFalse("Item ${lanche.code} deve estar inativo", lanche.isActive)
                assertEquals(0L, lanche.priceCents)
            } else {
                assertTrue("Item ${lanche.code} deve estar ativo", lanche.isActive)
                assertTrue(lanche.priceCents > 0L)
            }
        }

        assertEquals(20, lanches.count { it.isActive })
        assertEquals(12, lanches.count { !it.isActive })

        assertEquals(27, bebidas.count { it.isActive })
        assertEquals(13, bebidas.count { !it.isActive })
        assertEquals(1600L, bebidas.first { it.name == "Coca 2L" }.priceCents)
        assertEquals(1000L, bebidas.first { it.name == "Suco de Laranja (Água 500ml)" }.priceCents)
        assertEquals(1500L, bebidas.first { it.name == "Suco de Morango (Leite 500ml)" }.priceCents)
        assertFalse(bebidas.first { it.name == "Pepsi Twist 2L" }.isActive)
        assertFalse(bebidas.first { it.name == "Suco de Abacaxi (Água 700ml)" }.isActive)

        val expectedAddonNames = listOf(
            "Ovo",
            "Bacon",
            "Calabresa",
            "Hambúrguer",
            "Salsicha",
            "Presunto",
            "Mussarela",
            "Batata Palha",
            "Frango",
            "Milho",
            "Catupiry"
        )
        assertEquals(expectedAddonNames, addons.map { it.name })
        assertEquals((101..111).toList(), addons.map { it.sortOrder })
        addons.forEach { addon ->
            assertEquals(500L, addon.priceCents)
            assertTrue(addon.isActive)
            assertEquals("", addon.code)
            assertEquals("Adicional opcional", addon.description)
        }
    }

    @Test
    fun scenario1_xBaconAlone_equals28Reais() {
        val xBacon = CartLineItem(
            lineId = "line-1",
            menuItemId = 15L,
            code = "15",
            name = "X Bacon",
            basePriceCents = 2800L,
            quantity = 1
        )

        assertEquals(0L, xBacon.addonsPerUnitCents)
        assertEquals(2800L, xBacon.unitTotalCents)
        assertEquals(2800L, xBacon.lineTotalCents)
        assertEquals("R$ 28,00", CurrencyUtils.formatBrl(xBacon.lineTotalCents))
    }

    @Test
    fun scenario2_xBaconWithOvoAddon_equals33ReaisAndKeepsPartsSeparate() {
        val xBaconComOvo = CartLineItem(
            lineId = "line-2",
            menuItemId = 15L,
            code = "15",
            name = "X Bacon",
            basePriceCents = 2800L,
            quantity = 1,
            addons = listOf(
                SelectedAddon(
                    menuItemId = 101L,
                    name = "Ovo",
                    unitPriceCents = 500L,
                    quantity = 1
                )
            )
        )

        assertEquals(2800L, xBaconComOvo.basePriceCents)
        assertEquals(500L, xBaconComOvo.addonsPerUnitCents)
        assertEquals(3300L, xBaconComOvo.unitTotalCents)
        assertEquals(3300L, xBaconComOvo.lineTotalCents)
        assertEquals("R$ 33,00", CurrencyUtils.formatBrl(xBaconComOvo.lineTotalCents))
    }

    @Test
    fun scenario3_xBaconXTudoXCalabresa_equals91Reais() {
        val cart = listOf(
            CartLineItem(
                lineId = "l1",
                menuItemId = 15L,
                code = "15",
                name = "X Bacon",
                basePriceCents = 2800L
            ),
            CartLineItem(
                lineId = "l2",
                menuItemId = 16L,
                code = "16",
                name = "X Tudo",
                basePriceCents = 3500L
            ),
            CartLineItem(
                lineId = "l3",
                menuItemId = 13L,
                code = "13",
                name = "X Calabresa",
                basePriceCents = 2800L
            )
        )

        val total = cart.sumOf { it.lineTotalCents }
        assertEquals(9100L, total)
        assertEquals("R$ 91,00", CurrencyUtils.formatBrl(total))
    }

    @Test
    fun cartLineItem_multipleQuantityWithAddons_multipliesCorrectly() {
        val line = CartLineItem(
            lineId = "l-multi",
            menuItemId = 15L,
            code = "15",
            name = "X Bacon",
            basePriceCents = 2800L,
            quantity = 3,
            addons = listOf(
                SelectedAddon(menuItemId = 101L, name = "Ovo", unitPriceCents = 500L, quantity = 2),
                SelectedAddon(menuItemId = 102L, name = "Bacon", unitPriceCents = 500L, quantity = 1)
            )
        )

        // Por unidade: 2800 + (2*500 + 1*500) = 4300; total para 3 unidades = 12900
        assertEquals(1500L, line.addonsPerUnitCents)
        assertEquals(4300L, line.unitTotalCents)
        assertEquals(12900L, line.lineTotalCents)
        assertEquals("R$ 129,00", CurrencyUtils.formatBrl(line.lineTotalCents))
    }

    @Test
    fun scenario4_summarizeOrders_countsAndSortsLanchesAndAddons() {
        val order1 = SaleOrderWithLines(
            orderId = 1L,
            createdAtMillis = 1_000L,
            totalCents = 3800L,
            paymentMethod = "Dinheiro",
            lines = listOf(
                SaleOrderLine(1L, 1L, 15L, "15", "X Bacon", ItemCategory.LANCHE, 2800L, 1, "k1", false),
                SaleOrderLine(2L, 1L, 101L, "", "Ovo", ItemCategory.ADICIONAL, 500L, 2, "k1", true)
            )
        )
        val order2 = SaleOrderWithLines(
            orderId = 2L,
            createdAtMillis = 2_000L,
            totalCents = 6800L,
            paymentMethod = "PIX",
            lines = listOf(
                SaleOrderLine(3L, 2L, 15L, "15", "X Bacon", ItemCategory.LANCHE, 2800L, 1, "k2", false),
                SaleOrderLine(4L, 2L, 101L, "", "Ovo", ItemCategory.ADICIONAL, 500L, 1, "k2", true),
                SaleOrderLine(5L, 2L, 16L, "16", "X Tudo", ItemCategory.LANCHE, 3500L, 1, "k3", false)
            )
        )
        val order3 = SaleOrderWithLines(
            orderId = 3L,
            createdAtMillis = 3_000L,
            totalCents = 2800L,
            paymentMethod = "Cartão",
            lines = listOf(
                SaleOrderLine(6L, 3L, 13L, "13", "X Calabresa", ItemCategory.LANCHE, 2800L, 1, "k4", false)
            )
        )

        val summary = CurrencyUtils.summarizeOrders(listOf(order1, order2, order3))

        assertEquals(3, summary.totalOrdersCount)
        assertEquals(4, summary.totalLanchesSold)
        assertEquals(3, summary.totalAddonsSold)
        assertEquals(13400L, summary.totalRevenueCents)

        assertEquals(3, summary.lanchesBreakdown.size)
        // Ordem esperada: X Bacon (2 un, 5600), X Tudo (1 un, 3500), X Calabresa (1 un, 2800)
        assertEquals("15", summary.lanchesBreakdown[0].code)
        assertEquals("X Bacon", summary.lanchesBreakdown[0].name)
        assertEquals(2, summary.lanchesBreakdown[0].totalQuantitySold)
        assertEquals(5600L, summary.lanchesBreakdown[0].totalRevenueCents)
        assertFalse(summary.lanchesBreakdown[0].isAddon)

        assertEquals("16", summary.lanchesBreakdown[1].code)
        assertEquals("X Tudo", summary.lanchesBreakdown[1].name)
        assertEquals(1, summary.lanchesBreakdown[1].totalQuantitySold)
        assertEquals(3500L, summary.lanchesBreakdown[1].totalRevenueCents)

        assertEquals("13", summary.lanchesBreakdown[2].code)
        assertEquals("X Calabresa", summary.lanchesBreakdown[2].name)
        assertEquals(1, summary.lanchesBreakdown[2].totalQuantitySold)
        assertEquals(2800L, summary.lanchesBreakdown[2].totalRevenueCents)

        assertEquals(1, summary.addonsBreakdown.size)
        assertEquals("Ovo", summary.addonsBreakdown[0].name)
        assertEquals(3, summary.addonsBreakdown[0].totalQuantitySold)
        assertEquals(1500L, summary.addonsBreakdown[0].totalRevenueCents)
        assertTrue(summary.addonsBreakdown[0].isAddon)
    }

    @Test
    fun summarizeOrders_emptyList_returnsZeros() {
        val summary = CurrencyUtils.summarizeOrders(emptyList())
        assertEquals(0L, summary.totalRevenueCents)
        assertEquals(0, summary.totalOrdersCount)
        assertEquals(0, summary.totalLanchesSold)
        assertEquals(0, summary.totalAddonsSold)
        assertTrue(summary.lanchesBreakdown.isEmpty())
        assertTrue(summary.addonsBreakdown.isEmpty())
    }

    @Test
    fun currencyUtils_formatBrl_andParseBrlToCents() {
        assertEquals("R$ 0,00", CurrencyUtils.formatBrl(0L))
        assertEquals("R$ 5,00", CurrencyUtils.formatBrl(500L))
        assertEquals("R$ 28,00", CurrencyUtils.formatBrl(2800L))
        assertEquals("R$ 91,00", CurrencyUtils.formatBrl(9100L))
        assertEquals("R$ 1.200,50", CurrencyUtils.formatBrl(120050L))

        assertEquals(2800L, CurrencyUtils.parseBrlToCents("28"))
        assertEquals(2800L, CurrencyUtils.parseBrlToCents("28,00"))
        assertEquals(2850L, CurrencyUtils.parseBrlToCents("28.50"))
        assertEquals(2800L, CurrencyUtils.parseBrlToCents("R$ 28,00"))
        assertEquals(120050L, CurrencyUtils.parseBrlToCents("1.200,50"))
        assertEquals(0L, CurrencyUtils.parseBrlToCents("0"))

        assertNull(CurrencyUtils.parseBrlToCents(""))
        assertNull(CurrencyUtils.parseBrlToCents("   "))
        assertNull(CurrencyUtils.parseBrlToCents("-10,00"))
        assertNull(CurrencyUtils.parseBrlToCents("abc"))
    }

    @Test
    fun summarizeOrders_mixedPaidAdvanceAndPending_calculatesRevenueAndCounts() {
        val paidNow = SaleOrderWithLines(
            orderId = 10L,
            createdAtMillis = 10_000L,
            totalCents = 3300L,
            paymentMethod = "Dinheiro",
            lines = listOf(
                SaleOrderLine(10L, 10L, 15L, "15", "X Bacon", ItemCategory.LANCHE, 2800L, 1, "p1", false),
                SaleOrderLine(11L, 10L, 101L, "", "Ovo", ItemCategory.ADICIONAL, 500L, 1, "p1", true)
            ),
            isPaid = true,
            isAdvancePayment = false
        )
        val paidAdvance = SaleOrderWithLines(
            orderId = 11L,
            createdAtMillis = 11_000L,
            totalCents = 4500L,
            paymentMethod = "PIX",
            lines = listOf(
                SaleOrderLine(12L, 11L, 16L, "16", "X Tudo", ItemCategory.LANCHE, 3500L, 1, "p2", false),
                SaleOrderLine(13L, 11L, 102L, "", "Bacon", ItemCategory.ADICIONAL, 500L, 2, "p2", true)
            ),
            isPaid = true,
            isAdvancePayment = true
        )
        val pendingOrder = SaleOrderWithLines(
            orderId = 12L,
            createdAtMillis = 12_000L,
            totalCents = 3300L,
            paymentMethod = "A pagar",
            lines = listOf(
                SaleOrderLine(14L, 12L, 13L, "13", "X Calabresa", ItemCategory.LANCHE, 2800L, 1, "p3", false),
                SaleOrderLine(15L, 12L, 101L, "", "Ovo", ItemCategory.ADICIONAL, 500L, 1, "p3", true)
            ),
            isPaid = false,
            isAdvancePayment = false
        )

        val summary = CurrencyUtils.summarizeOrders(listOf(paidNow, paidAdvance, pendingOrder))

        assertEquals(11100L, summary.totalRevenueCents)
        assertEquals(7800L, summary.paidRevenueCents)
        assertEquals(3300L, summary.pendingRevenueCents)
        assertEquals(3, summary.totalOrdersCount)
        assertEquals(2, summary.paidOrdersCount)
        assertEquals(1, summary.pendingOrdersCount)
        assertEquals(1, summary.advancePaidOrdersCount)
        assertEquals(3, summary.totalLanchesSold)
        assertEquals(4, summary.totalAddonsSold)
    }

    @Test
    fun appUpdater_parseVersionJson_validWithEscapesAndBracesInChangelog() {
        val json = """
            {
              "versionCode": 3,
              "versionName": "1.2.0",
              "apkUrl": "https://github.com/joaovictor0902/caixa-lanchonete/releases/download/v1.2.0/app.apk",
              "changelog": "Bot\u00e3o \"Pago\" adicionado}\nLink: https:\/\/exemplo.com\/app"
            }
        """.trimIndent()

        val info = AppUpdater.parseVersionJson(json)
        assertNotNull(info)
        info!!
        assertEquals(3, info.versionCode)
        assertEquals("1.2.0", info.versionName)
        assertEquals(
            "https://github.com/joaovictor0902/caixa-lanchonete/releases/download/v1.2.0/app.apk",
            info.apkUrl
        )
        assertEquals(
            "Botão \"Pago\" adicionado}\nLink: https://exemplo.com/app",
            info.changelog
        )
    }

    @Test
    fun appUpdater_parseVersionJson_missingRequiredFields_returnsNull() {
        val missingVersionCode = """
            {
              "versionName": "1.2.0",
              "apkUrl": "https://example.com/app.apk",
              "changelog": "Notas"
            }
        """.trimIndent()
        val missingVersionName = """
            {
              "versionCode": 3,
              "apkUrl": "https://example.com/app.apk",
              "changelog": "Notas"
            }
        """.trimIndent()
        val missingApkUrl = """
            {
              "versionCode": 3,
              "versionName": "1.2.0",
              "changelog": "Notas"
            }
        """.trimIndent()
        val zeroVersionCode = """
            {
              "versionCode": 0,
              "versionName": "1.2.0",
              "apkUrl": "https://example.com/app.apk"
            }
        """.trimIndent()

        assertNull(AppUpdater.parseVersionJson(missingVersionCode))
        assertNull(AppUpdater.parseVersionJson(missingVersionName))
        assertNull(AppUpdater.parseVersionJson(missingApkUrl))
        assertNull(AppUpdater.parseVersionJson(zeroVersionCode))
    }

    @Test
    fun appUpdater_parseVersionJson_httpOrInvalidApkUrl_returnsNull() {
        val httpUrl = """
            {
              "versionCode": 3,
              "versionName": "1.2.0",
              "apkUrl": "http://example.com/app.apk",
              "changelog": "Inseguro"
            }
        """.trimIndent()
        val ftpUrl = """
            {
              "versionCode": 3,
              "versionName": "1.2.0",
              "apkUrl": "ftp://example.com/app.apk"
            }
        """.trimIndent()
        val invalidUrl = """
            {
              "versionCode": 3,
              "versionName": "1.2.0",
              "apkUrl": "not-a-url"
            }
        """.trimIndent()
        val blankUrl = """
            {
              "versionCode": 3,
              "versionName": "1.2.0",
              "apkUrl": ""
            }
        """.trimIndent()

        assertNull(AppUpdater.parseVersionJson(httpUrl))
        assertNull(AppUpdater.parseVersionJson(ftpUrl))
        assertNull(AppUpdater.parseVersionJson(invalidUrl))
        assertNull(AppUpdater.parseVersionJson(blankUrl))
    }

    @Test
    fun appUpdater_parseVersionJson_malformedJson_returnsNull() {
        assertNull(AppUpdater.parseVersionJson(""))
        assertNull(AppUpdater.parseVersionJson("   "))
        assertNull(AppUpdater.parseVersionJson("{ invalid json"))
        assertNull(
            AppUpdater.parseVersionJson(
                "{\"versionCode\": 3, \"versionName\": \"1.2.0\", \"apkUrl\": \"https://example.com/app.apk\""
            )
        )
        assertNull(AppUpdater.parseVersionJson("[1, 2, 3]"))
        assertNull(
            AppUpdater.parseVersionJson(
                """{"versionCode": abc, "versionName": "1.2.0", "apkUrl": "https://example.com/app.apk"}"""
            )
        )
    }

    @Test
    fun summarizeOrders_withBebidas_separatesCountsAndRevenue() {
        val order = SaleOrderWithLines(
            orderId = 99L,
            createdAtMillis = 50_000L,
            totalCents = 5900L,
            paymentMethod = "PIX",
            lines = listOf(
                SaleOrderLine(1L, 99L, 15L, "15", "X Bacon", ItemCategory.LANCHE, 2800L, 1, "b1", false),
                SaleOrderLine(2L, 99L, 101L, "", "Ovo", ItemCategory.ADICIONAL, 500L, 1, "b1", true),
                SaleOrderLine(3L, 99L, 201L, "B01", "Coca 2L", ItemCategory.BEBIDA, 1600L, 1, "b2", false),
                SaleOrderLine(4L, 99L, 224L, "S05", "Suco de Laranja (Água 500ml)", ItemCategory.BEBIDA, 1000L, 1, "b3", false)
            ),
            isPaid = true,
            isAdvancePayment = false
        )

        val summary = CurrencyUtils.summarizeOrders(listOf(order))
        assertEquals(5900L, summary.totalRevenueCents)
        assertEquals(1, summary.totalLanchesSold)
        assertEquals(2, summary.totalBebidasSold)
        assertEquals(1, summary.totalAddonsSold)
        assertEquals(1, summary.lanchesBreakdown.size)
        assertEquals(2, summary.bebidasBreakdown.size)
        assertEquals("Coca 2L", summary.bebidasBreakdown[0].name)
        assertEquals(1600L, summary.bebidasBreakdown[0].totalRevenueCents)
        assertEquals("Suco de Laranja (Água 500ml)", summary.bebidasBreakdown[1].name)
        assertEquals(1000L, summary.bebidasBreakdown[1].totalRevenueCents)
    }

    @Test
    fun splitIntoEqualShares_exactRemaindersAndEdgeCases() {
        assertEquals(listOf(3000L, 3000L, 3000L), CurrencyUtils.splitIntoEqualShares(9000L, 3))
        assertEquals(listOf(3033L, 3033L, 3034L), CurrencyUtils.splitIntoEqualShares(9100L, 3))
        assertEquals(9100L, CurrencyUtils.splitIntoEqualShares(9100L, 3).sum())
        assertEquals(listOf(3333L, 3334L, 3334L), CurrencyUtils.splitIntoEqualShares(10001L, 3))
        assertEquals(10001L, CurrencyUtils.splitIntoEqualShares(10001L, 3).sum())
        assertEquals(emptyList<Long>(), CurrencyUtils.splitIntoEqualShares(9100L, 0))
        assertEquals(emptyList<Long>(), CurrencyUtils.splitIntoEqualShares(9100L, -2))
        assertEquals(listOf(9100L), CurrencyUtils.splitIntoEqualShares(9100L, 1))
        assertEquals(listOf(0L, 0L, 0L), CurrencyUtils.splitIntoEqualShares(0L, 3))
        assertEquals(listOf(0L, 0L), CurrencyUtils.splitIntoEqualShares(-100L, 2))
    }

    @Test
    fun nextEqualShareCents_sequentialProgressionRecalibrationAndZeroRemaining() {
        val share1 = CurrencyUtils.nextEqualShareCents(remainingCents = 9100L, remainingPeopleCount = 3)
        assertEquals(3033L, share1)
        val remainingAfter1 = 9100L - share1
        assertEquals(6067L, remainingAfter1)

        val share2 = CurrencyUtils.nextEqualShareCents(remainingCents = remainingAfter1, remainingPeopleCount = 2)
        assertEquals(3033L, share2)
        val remainingAfter2 = remainingAfter1 - share2
        assertEquals(3034L, remainingAfter2)

        val share3 = CurrencyUtils.nextEqualShareCents(remainingCents = remainingAfter2, remainingPeopleCount = 1)
        assertEquals(3034L, share3)
        assertEquals(0L, remainingAfter2 - share3)

        // Recalibrates after a custom partial payment
        val customFirstPayment = 2000L
        val remainingAfterCustom = 9100L - customFirstPayment
        assertEquals(3550L, CurrencyUtils.nextEqualShareCents(remainingAfterCustom, 2))
        assertEquals(3550L, CurrencyUtils.nextEqualShareCents(remainingAfterCustom - 3550L, 1))

        // Edge cases
        assertEquals(0L, CurrencyUtils.nextEqualShareCents(remainingCents = 0L, remainingPeopleCount = 3))
        assertEquals(0L, CurrencyUtils.nextEqualShareCents(remainingCents = -50L, remainingPeopleCount = 2))
        assertEquals(1500L, CurrencyUtils.nextEqualShareCents(remainingCents = 1500L, remainingPeopleCount = 0))
    }

    @Test
    fun formatPaymentSummaryLabel_coversEmptyPartialSplitAndSingleCases() {
        assertEquals("Dinheiro", CurrencyUtils.formatPaymentSummaryLabel(emptyList(), isFullyPaid = true))
        assertEquals("A pagar", CurrencyUtils.formatPaymentSummaryLabel(emptyList(), isFullyPaid = false))
        assertEquals("Dinheiro", CurrencyUtils.formatPaymentSummaryLabel(listOf("", "   "), isFullyPaid = true))
        assertEquals("A pagar", CurrencyUtils.formatPaymentSummaryLabel(listOf("", "   "), isFullyPaid = false))

        assertEquals("Parcial (PIX)", CurrencyUtils.formatPaymentSummaryLabel(listOf("PIX"), isFullyPaid = false))
        assertEquals(
            "Parcial (PIX + Dinheiro)",
            CurrencyUtils.formatPaymentSummaryLabel(listOf("PIX", "Dinheiro"), isFullyPaid = false)
        )
        assertEquals(
            "Parcial (PIX)",
            CurrencyUtils.formatPaymentSummaryLabel(listOf("PIX", " PIX "), isFullyPaid = false)
        )

        assertEquals(
            "Dividido (PIX + Cartão)",
            CurrencyUtils.formatPaymentSummaryLabel(listOf("PIX", "Cartão"), isFullyPaid = true)
        )
        assertEquals(
            "Dividido (PIX)",
            CurrencyUtils.formatPaymentSummaryLabel(listOf("PIX", "PIX"), isFullyPaid = true)
        )
        assertEquals("PIX", CurrencyUtils.formatPaymentSummaryLabel(listOf("PIX"), isFullyPaid = true))
    }

    @Test
    fun saleOrderPartialProperties_andSummarizeOrders_withMixedStatuses() {
        val overpaidUnflagged = SaleOrderWithLines(
            orderId = 1L,
            createdAtMillis = 1_000L,
            totalCents = 3000L,
            paymentMethod = "Parcial (PIX)",
            lines = emptyList(),
            isPaid = false,
            paidAmountCents = 4500L
        )
        assertEquals(3000L, overpaidUnflagged.effectivePaidCents)
        assertEquals(0L, overpaidUnflagged.remainingCents)
        assertFalse(overpaidUnflagged.isPartiallyPaid)

        val negativePaid = SaleOrderWithLines(
            orderId = 2L,
            createdAtMillis = 2_000L,
            totalCents = 3000L,
            paymentMethod = "A pagar",
            lines = emptyList(),
            isPaid = false,
            paidAmountCents = -500L
        )
        assertEquals(0L, negativePaid.effectivePaidCents)
        assertEquals(3000L, negativePaid.remainingCents)
        assertFalse(negativePaid.isPartiallyPaid)

        val paidWithStaleZero = SaleOrderWithLines(
            orderId = 3L,
            createdAtMillis = 3_000L,
            totalCents = 3000L,
            paymentMethod = "Dinheiro",
            lines = emptyList(),
            isPaid = true,
            paidAmountCents = 0L
        )
        assertEquals(3000L, paidWithStaleZero.effectivePaidCents)
        assertEquals(0L, paidWithStaleZero.remainingCents)
        assertFalse(paidWithStaleZero.isPartiallyPaid)

        val fullPaid = SaleOrderWithLines(
            orderId = 10L,
            createdAtMillis = 10_000L,
            totalCents = 2800L,
            paymentMethod = "Dinheiro",
            lines = listOf(
                SaleOrderLine(1L, 10L, 15L, "15", "X Bacon", ItemCategory.LANCHE, 2800L, 1, "m1", false)
            ),
            isPaid = true,
            isAdvancePayment = false,
            paidAmountCents = 2800L
        )
        val advancePaid = SaleOrderWithLines(
            orderId = 11L,
            createdAtMillis = 11_000L,
            totalCents = 3500L,
            paymentMethod = "PIX",
            lines = listOf(
                SaleOrderLine(2L, 11L, 16L, "16", "X Tudo", ItemCategory.LANCHE, 3500L, 1, "m2", false)
            ),
            isPaid = true,
            isAdvancePayment = true,
            paidAmountCents = 3500L
        )
        val partiallyPaid = SaleOrderWithLines(
            orderId = 12L,
            createdAtMillis = 12_000L,
            totalCents = 9100L,
            paymentMethod = "Parcial (PIX)",
            lines = listOf(
                SaleOrderLine(3L, 12L, 15L, "15", "X Bacon", ItemCategory.LANCHE, 2800L, 1, "m3", false),
                SaleOrderLine(4L, 12L, 16L, "16", "X Tudo", ItemCategory.LANCHE, 3500L, 1, "m4", false),
                SaleOrderLine(5L, 12L, 13L, "13", "X Calabresa", ItemCategory.LANCHE, 2800L, 1, "m5", false)
            ),
            isPaid = false,
            isAdvancePayment = false,
            paidAmountCents = 3033L,
            payments = listOf(
                SalePayment(id = 1L, orderId = 12L, amountCents = 3033L, paymentMethod = "PIX", note = "Pessoa 1", paidAtMillis = 12_001L)
            )
        )
        assertTrue(partiallyPaid.isPartiallyPaid)
        assertEquals(3033L, partiallyPaid.effectivePaidCents)
        assertEquals(6067L, partiallyPaid.remainingCents)

        val pendingZeroPaid = SaleOrderWithLines(
            orderId = 13L,
            createdAtMillis = 13_000L,
            totalCents = 2200L,
            paymentMethod = "A pagar",
            lines = listOf(
                SaleOrderLine(6L, 13L, 4L, "04", "X Egg", ItemCategory.LANCHE, 2200L, 1, "m6", false)
            ),
            isPaid = false,
            isAdvancePayment = false,
            paidAmountCents = 0L
        )
        assertFalse(pendingZeroPaid.isPartiallyPaid)

        val summary = CurrencyUtils.summarizeOrders(
            listOf(fullPaid, advancePaid, partiallyPaid, pendingZeroPaid)
        )

        assertEquals(17600L, summary.totalRevenueCents)
        assertEquals(9333L, summary.paidRevenueCents)
        assertEquals(8267L, summary.pendingRevenueCents)
        assertEquals(summary.totalRevenueCents, summary.paidRevenueCents + summary.pendingRevenueCents)
        assertEquals(4, summary.totalOrdersCount)
        assertEquals(2, summary.paidOrdersCount)
        assertEquals(2, summary.pendingOrdersCount)
        assertEquals(1, summary.partiallyPaidOrdersCount)
        assertEquals(1, summary.advancePaidOrdersCount)
    }

    @Test
    fun partialPaymentsSimulation_accumulatesCapsOverpaymentAndMarksPaid() {
        var order = SaleOrderWithLines(
            orderId = 42L,
            createdAtMillis = 1_000L,
            totalCents = 9100L,
            paymentMethod = "A pagar",
            lines = emptyList(),
            isPaid = false,
            paidAmountCents = 0L,
            payments = emptyList()
        )

        fun applyPayment(amountCents: Long, method: String, note: String, timestamp: Long) {
            if (order.isPaid || amountCents <= 0L) return
            val remaining = order.remainingCents
            if (remaining <= 0L) return
            val applied = amountCents.coerceAtMost(remaining)
            val updatedPayments = order.payments + SalePayment(
                id = (order.payments.size + 1).toLong(),
                orderId = order.orderId,
                amountCents = applied,
                paymentMethod = method.trim().ifEmpty { "Dinheiro" },
                note = note.trim(),
                paidAtMillis = timestamp
            )
            val newPaid = (order.effectivePaidCents + applied).coerceAtMost(order.totalCents)
            val nowPaid = newPaid >= order.totalCents
            val summaryLabel = CurrencyUtils.formatPaymentSummaryLabel(
                updatedPayments.map { it.paymentMethod },
                isFullyPaid = nowPaid
            )
            order = order.copy(
                paidAmountCents = newPaid,
                isPaid = nowPaid,
                paymentMethod = summaryLabel,
                payments = updatedPayments
            )
        }

        applyPayment(3033L, "PIX", "Pessoa 1", 1_001L)
        assertFalse(order.isPaid)
        assertTrue(order.isPartiallyPaid)
        assertEquals(3033L, order.effectivePaidCents)
        assertEquals(6067L, order.remainingCents)
        assertEquals("Parcial (PIX)", order.paymentMethod)

        applyPayment(3033L, "Dinheiro", "Pessoa 2", 1_002L)
        assertFalse(order.isPaid)
        assertTrue(order.isPartiallyPaid)
        assertEquals(6066L, order.effectivePaidCents)
        assertEquals(3034L, order.remainingCents)
        assertEquals("Parcial (PIX + Dinheiro)", order.paymentMethod)

        // Overpayment attempt should be capped to remainingCents (3034L)
        applyPayment(5000L, "Cartão", "Pessoa 3", 1_003L)
        assertTrue(order.isPaid)
        assertFalse(order.isPartiallyPaid)
        assertEquals(9100L, order.effectivePaidCents)
        assertEquals(0L, order.remainingCents)
        assertEquals(3, order.payments.size)
        assertEquals(3034L, order.payments.last().amountCents)
        assertEquals(9100L, order.payments.sumOf { it.amountCents })
        assertEquals("Dividido (PIX + Dinheiro + Cartão)", order.paymentMethod)

        // Subsequent payment after order is already paid is ignored
        applyPayment(1000L, "Dinheiro", "Extra", 1_004L)
        assertEquals(3, order.payments.size)
        assertEquals(9100L, order.effectivePaidCents)
    }

    @Test
    fun saleOrderDisplayTitle_formatsWithAndWithoutCustomerName() {
        val unnamed = SaleOrderWithLines(
            orderId = 4L,
            createdAtMillis = 4_000L,
            totalCents = 2800L,
            paymentMethod = "PIX",
            lines = emptyList()
        )
        assertEquals("Pedido #4", unnamed.displayTitle)

        val blankName = unnamed.copy(customerName = "   ")
        assertEquals("Pedido #4", blankName.displayTitle)

        val named = unnamed.copy(customerName = "família")
        assertEquals("Pedido #4 (família)", named.displayTitle)

        val trimmed = unnamed.copy(customerName = "  família  ")
        assertEquals("Pedido #4 (família)", trimmed.displayTitle)
    }

    @Test
    fun orderLineMapper_roundTripsMultiQtyAddonsAndDrinksWithExactTotals() {
        val savedLines = listOf(
            SaleOrderLine(1L, 7L, 15L, "15", "X Bacon", ItemCategory.LANCHE, 2800L, 3, "k_bacon", false),
            SaleOrderLine(2L, 7L, 101L, "", "Ovo", ItemCategory.ADICIONAL, 500L, 6, "k_bacon", true),
            SaleOrderLine(3L, 7L, 102L, "", "Bacon", ItemCategory.ADICIONAL, 500L, 3, "k_bacon", true),
            SaleOrderLine(4L, 7L, 201L, "B01", "Coca 2L", ItemCategory.BEBIDA, 1600L, 2, "k_coca", false)
        )

        val cartItems = OrderLineMapper.toCartItems(savedLines)

        assertEquals(2, cartItems.size)
        val baconLine = cartItems[0]
        assertEquals("k_bacon", baconLine.lineId)
        assertEquals(15L, baconLine.menuItemId)
        assertEquals("15", baconLine.code)
        assertEquals(ItemCategory.LANCHE, baconLine.category)
        assertEquals(3, baconLine.quantity)
        assertEquals(2, baconLine.addons.size)
        assertEquals(2, baconLine.addons.first { it.name == "Ovo" }.quantity)
        assertEquals(1, baconLine.addons.first { it.name == "Bacon" }.quantity)
        assertEquals(12900L, baconLine.lineTotalCents)

        val drinkLine = cartItems[1]
        assertEquals("k_coca", drinkLine.lineId)
        assertEquals("B01", drinkLine.code)
        assertEquals(ItemCategory.BEBIDA, drinkLine.category)
        assertEquals(2, drinkLine.quantity)
        assertTrue(drinkLine.addons.isEmpty())
        assertEquals(3200L, drinkLine.lineTotalCents)

        assertEquals(
            savedLines.sumOf { it.subtotalCents },
            cartItems.sumOf { it.lineTotalCents }
        )
    }

    @Test
    fun orderLineMapper_unevenAddonCount_splitsUnitsPreservingExactTotal() {
        val savedLines = listOf(
            SaleOrderLine(10L, 8L, 15L, "15", "X Bacon", ItemCategory.LANCHE, 2800L, 2, "k_uneven", false),
            SaleOrderLine(11L, 8L, 101L, "", "Ovo", ItemCategory.ADICIONAL, 500L, 3, "k_uneven", true)
        )

        val cartItems = OrderLineMapper.toCartItems(savedLines)

        assertEquals(2, cartItems.size)
        assertEquals(1, cartItems[0].quantity)
        assertEquals(2, cartItems[0].addons.single().quantity)
        assertEquals(3800L, cartItems[0].lineTotalCents)

        assertEquals(1, cartItems[1].quantity)
        assertEquals(1, cartItems[1].addons.single().quantity)
        assertEquals(3300L, cartItems[1].lineTotalCents)

        assertEquals(
            savedLines.sumOf { it.subtotalCents },
            cartItems.sumOf { it.lineTotalCents }
        )
    }

    @Test
    fun cashCalculator_evaluateCashExpressionToCents_handlesValidAndInvalidInputs() {
        assertNull(CurrencyUtils.evaluateCashExpressionToCents(""))
        assertNull(CurrencyUtils.evaluateCashExpressionToCents("   "))

        val single = CurrencyUtils.evaluateCashExpressionToCents("50")
        assertNotNull(single)
        assertTrue(single!!.isValid)
        assertEquals(5000L, single.totalCents)
        assertEquals(listOf(5000L), single.termsCents)

        val bills = CurrencyUtils.evaluateCashExpressionToCents("50 + 10 + 2")
        assertNotNull(bills)
        assertTrue(bills!!.isValid)
        assertEquals(6200L, bills.totalCents)
        assertEquals(listOf(5000L, 1000L, 200L), bills.termsCents)

        val decimalsNoSpaces = CurrencyUtils.evaluateCashExpressionToCents("50+10,50+2,25")
        assertNotNull(decimalsNoSpaces)
        assertTrue(decimalsNoSpaces!!.isValid)
        assertEquals(6275L, decimalsNoSpaces.totalCents)
        assertEquals(listOf(5000L, 1050L, 225L), decimalsNoSpaces.termsCents)

        val trailingPlus = CurrencyUtils.evaluateCashExpressionToCents("50 + 10 + ")
        assertNotNull(trailingPlus)
        assertTrue(trailingPlus!!.isValid)
        assertEquals(6000L, trailingPlus.totalCents)
        assertEquals(listOf(5000L, 1000L), trailingPlus.termsCents)

        val trailingComma = CurrencyUtils.evaluateCashExpressionToCents("50 + 12,")
        assertNotNull(trailingComma)
        assertTrue(trailingComma!!.isValid)
        assertEquals(6200L, trailingComma.totalCents)
        assertEquals(listOf(5000L, 1200L), trailingComma.termsCents)

        listOf("+", "50 ++ 10", "50 ++", "+ 50", "50 + abc", "50 - 10", ",").forEach { invalid ->
            val result = CurrencyUtils.evaluateCashExpressionToCents(invalid)
            assertNotNull("Expected non-null invalid result for '$invalid'", result)
            assertFalse("Expected invalid result for '$invalid'", result!!.isValid)
        }
    }

    @Test
    fun cashCalculator_appendCashBill_andApplyCashCalculatorKey() {
        var expr = ""
        expr = CurrencyUtils.appendCashBill(expr, 50)
        assertEquals("50", expr)
        expr = CurrencyUtils.appendCashBill(expr, 10)
        assertEquals("50 + 10", expr)
        expr = CurrencyUtils.appendCashBill(expr, 2)
        assertEquals("50 + 10 + 2", expr)
        assertEquals(6200L, CurrencyUtils.evaluateCashExpressionToCents(expr)?.totalCents)

        // Trailing comma is cleaned before appending a bill
        assertEquals("12 + 5", CurrencyUtils.appendCashBill("12,", 5))
        // Trailing plus does not duplicate '+'
        assertEquals("50 + 20", CurrencyUtils.appendCashBill("50 + ", 20))

        // Keypad sequence: 50 + 10 + 2,50 with extra decimal digit ignored
        var keypad = ""
        listOf("5", "0", "+", "1", "0", "+", "2", ",", "5", "0", "9").forEach { key ->
            keypad = CurrencyUtils.applyCashCalculatorKey(keypad, key, exactAmountCents = 4750L)
        }
        assertEquals("50 + 10 + 2,50", keypad)
        assertEquals(6250L, CurrencyUtils.evaluateCashExpressionToCents(keypad)?.totalCents)

        // Backspace across " + " removes the whole separator
        assertEquals("50", CurrencyUtils.applyCashCalculatorKey("50 + ", "⌫"))
        // Leading comma becomes "0,"
        assertEquals("0,", CurrencyUtils.applyCashCalculatorKey("", ","))
        assertEquals("50 + 0,", CurrencyUtils.applyCashCalculatorKey("50 + ", ","))
        // Exact amount shortcut
        assertEquals("47,50", CurrencyUtils.applyCashCalculatorKey(keypad, "EXATO", exactAmountCents = 4750L))
        // Clear resets expression
        assertEquals("", CurrencyUtils.applyCashCalculatorKey(keypad, "C"))
    }

    @Test
    fun summarizeOrders_pinsPendingAndPartialOrdersAtTopNewestFirst() {
        val olderPending = SaleOrderWithLines(
            orderId = 1L,
            createdAtMillis = 1_000L,
            totalCents = 2800L,
            paymentMethod = "A pagar",
            lines = emptyList(),
            isPaid = false
        )
        val newerPaid = SaleOrderWithLines(
            orderId = 4L,
            createdAtMillis = 4_000L,
            totalCents = 3500L,
            paymentMethod = "PIX",
            lines = emptyList(),
            isPaid = true
        )
        val partialPending = SaleOrderWithLines(
            orderId = 2L,
            createdAtMillis = 2_000L,
            totalCents = 2800L,
            paymentMethod = "Parcial (Dinheiro)",
            lines = emptyList(),
            isPaid = false,
            paidAmountCents = 1000L
        )
        val middlePaid = SaleOrderWithLines(
            orderId = 3L,
            createdAtMillis = 3_000L,
            totalCents = 3000L,
            paymentMethod = "Dinheiro",
            lines = emptyList(),
            isPaid = true
        )

        val summary = CurrencyUtils.summarizeOrders(
            listOf(olderPending, newerPaid, partialPending, middlePaid)
        )

        assertEquals(listOf(2L, 1L, 4L, 3L), summary.orders.map { it.orderId })
        assertEquals(2, summary.pendingOrdersCount)
        assertEquals(1, summary.partiallyPaidOrdersCount)
        assertEquals(2, summary.paidOrdersCount)
    }

    @Test
    fun cartLineMerger_mergesIdenticalProductsAndAddons_andSeparatesAllForPartialPayment() {
        val xTudo1 = CartLineItem(
            lineId = "l1",
            menuItemId = 16L,
            code = "16",
            name = "X Tudo",
            basePriceCents = 3500L,
            quantity = 1,
            addons = emptyList(),
            category = ItemCategory.LANCHE
        )
        val xTudo2 = xTudo1.copy(lineId = "l2")
        val xTudo3 = xTudo1.copy(lineId = "l3")
        val xTudoComOvo1 = xTudo1.copy(
            lineId = "l4",
            addons = listOf(SelectedAddon(101L, "Ovo", 500L, 1))
        )
        val xTudoComOvo2 = xTudo1.copy(
            lineId = "l5",
            addons = listOf(SelectedAddon(101L, "Ovo", 500L, 1))
        )

        val merged = com.lanchonete.caixa.model.CartLineMerger.merge(
            listOf(xTudo1, xTudo2, xTudoComOvo1, xTudo3, xTudoComOvo2)
        )

        assertEquals(2, merged.size)
        assertEquals(3, merged[0].quantity)
        assertEquals("X Tudo", merged[0].name)
        assertTrue(merged[0].addons.isEmpty())
        assertEquals(10500L, merged[0].lineTotalCents)

        assertEquals(2, merged[1].quantity)
        assertEquals("X Tudo", merged[1].name)
        assertEquals(1, merged[1].addons.single().quantity)
        assertEquals(8000L, merged[1].lineTotalCents)

        // When paying partially, every single unit is separated 1-by-1
        val separated = com.lanchonete.caixa.model.CartLineMerger.expandToSeparatedUnits(merged)
        assertEquals(5, separated.size)
        assertEquals("1x 16 - X Tudo (1/3)", separated[0].label)
        assertEquals(3500L, separated[0].amountCents)
        assertEquals("1x 16 - X Tudo (2/3)", separated[1].label)
        assertEquals("1x 16 - X Tudo (3/3)", separated[2].label)
        assertEquals("1x 16 - X Tudo + Ovo (1/2)", separated[3].label)
        assertEquals(4000L, separated[3].amountCents)
        assertEquals("1x 16 - X Tudo + Ovo (2/2)", separated[4].label)
        assertEquals(18500L, separated.sumOf { it.amountCents })
    }

    @Test
    fun orderLineMapper_mergesLegacyDuplicateSavedLines_andSeparatesAllForPartialPayment() {
        val legacySavedLines = listOf(
            SaleOrderLine(1L, 50L, 16L, "16", "X Tudo", ItemCategory.LANCHE, 3500L, 1, "k1", false),
            SaleOrderLine(2L, 50L, 16L, "16", "X Tudo", ItemCategory.LANCHE, 3500L, 1, "k2", false),
            SaleOrderLine(3L, 50L, 16L, "16", "X Tudo", ItemCategory.LANCHE, 3500L, 1, "k3", false),
            SaleOrderLine(4L, 50L, 201L, "B01", "Coca Lata", ItemCategory.BEBIDA, 600L, 2, "k4", false)
        )

        val merged = OrderLineMapper.toCartItems(legacySavedLines)
        assertEquals(2, merged.size)
        assertEquals(3, merged[0].quantity)
        assertEquals("X Tudo", merged[0].name)
        assertEquals(2, merged[1].quantity)
        assertEquals("Coca Lata", merged[1].name)

        val separated = OrderLineMapper.toSeparatedUnits(legacySavedLines)
        assertEquals(5, separated.size)
        assertEquals("1x 16 - X Tudo (1/3)", separated[0].label)
        assertEquals("1x 16 - X Tudo (3/3)", separated[2].label)
        assertEquals("1x B01 - Coca Lata (1/2)", separated[3].label)
        assertEquals("1x B01 - Coca Lata (2/2)", separated[4].label)
        assertEquals(
            legacySavedLines.sumOf { it.subtotalCents },
            separated.sumOf { it.amountCents }
        )
    }

    @Test
    fun partialPayment_paidUnitKeys_roundTripsAndMarksPaidSeparatedUnits() {
        val encoded = CurrencyUtils.encodeUnitKeys(setOf("line-1#1", " line-1#2 ", "", "line-1#1"))
        val decoded = CurrencyUtils.decodeUnitKeys(encoded)
        assertEquals(setOf("line-1#1", "line-1#2"), decoded)
        assertEquals(emptySet<String>(), CurrencyUtils.decodeUnitKeys(""))

        val lines = listOf(
            SaleOrderLine(1L, 77L, 16L, "16", "X Tudo", ItemCategory.LANCHE, 3500L, 3, "line-1", false)
        )
        val separated = OrderLineMapper.toSeparatedUnits(lines)
        assertEquals(listOf("line-1#1", "line-1#2", "line-1#3"), separated.map { it.unitKey })

        val order = SaleOrderWithLines(
            orderId = 77L,
            createdAtMillis = 10_000L,
            totalCents = 10500L,
            paymentMethod = "Parcial (PIX)",
            lines = lines,
            isPaid = false,
            paidAmountCents = 3500L,
            payments = listOf(
                SalePayment(
                    id = 1L,
                    orderId = 77L,
                    amountCents = 3500L,
                    paymentMethod = "PIX",
                    note = "X Tudo",
                    paidAtMillis = 10_100L,
                    paidUnitKeys = setOf("line-1#1")
                )
            )
        )

        assertEquals(setOf("line-1#1"), order.paidUnitKeys)
        assertTrue(separated[0].unitKey in order.paidUnitKeys)
        assertFalse(separated[1].unitKey in order.paidUnitKeys)
        assertFalse(separated[2].unitKey in order.paidUnitKeys)
    }
}
