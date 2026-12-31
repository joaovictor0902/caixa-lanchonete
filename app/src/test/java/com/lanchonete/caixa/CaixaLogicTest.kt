package com.lanchonete.caixa

import com.lanchonete.caixa.data.InitialMenuSeed
import com.lanchonete.caixa.model.CartLineItem
import com.lanchonete.caixa.model.CurrencyUtils
import com.lanchonete.caixa.model.ItemCategory
import com.lanchonete.caixa.model.SaleOrderLine
import com.lanchonete.caixa.model.SaleOrderWithLines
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
}
