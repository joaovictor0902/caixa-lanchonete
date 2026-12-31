package com.lanchonete.caixa.data

import com.lanchonete.caixa.model.ItemCategory
import com.lanchonete.caixa.model.MenuItem

object InitialMenuSeed {

    fun defaultItems(): List<MenuItem> {
        val lanches = listOf(
            MenuItem(
                code = "01",
                name = "Cachorro Quente Simples",
                description = "Salsicha, hambúrguer, alface e tomate",
                priceCents = 2000L,
                category = ItemCategory.LANCHE,
                isActive = true,
                sortOrder = 1
            ),
            MenuItem(
                code = "02",
                name = "Misto Quente",
                description = "Presunto, mussarela, alface e tomate",
                priceCents = 2000L,
                category = ItemCategory.LANCHE,
                isActive = true,
                sortOrder = 2
            ),
            MenuItem(
                code = "03",
                name = "Cachorro Quente",
                description = "Carne moída, salsicha e batata palha",
                priceCents = 2000L,
                category = ItemCategory.LANCHE,
                isActive = true,
                sortOrder = 3
            ),
            MenuItem(
                code = "04",
                name = "Cachorro Quente c/ Frango",
                description = "Frango c/ catupiry, bacon, batata palha, alface e tomate",
                priceCents = 2200L,
                category = ItemCategory.LANCHE,
                isActive = true,
                sortOrder = 4
            ),
            MenuItem(
                code = "05",
                name = "Cachorro Quente c/ Bacon",
                description = "Carne moída, bacon, batata palha, alface e tomate",
                priceCents = 2200L,
                category = ItemCategory.LANCHE,
                isActive = true,
                sortOrder = 5
            ),
            MenuItem(
                code = "06",
                name = "Moda da Casa",
                description = "Carne moída, bacon, salsicha, batata palha, alface e tomate",
                priceCents = 2400L,
                category = ItemCategory.LANCHE,
                isActive = true,
                sortOrder = 6
            ),
            MenuItem(
                code = "07",
                name = "Prensado",
                description = "Salsicha, hambúrguer, presunto, mussarela, bacon, alface e tomate",
                priceCents = 2500L,
                category = ItemCategory.LANCHE,
                isActive = true,
                sortOrder = 7
            ),
            MenuItem(
                code = "08",
                name = "Cachorro Quente Especial",
                description = "Salsicha, hambúrguer, presunto, mussarela, alface, tomate e frango c/ catupiry",
                priceCents = 2500L,
                category = ItemCategory.LANCHE,
                isActive = true,
                sortOrder = 8
            ),
            MenuItem(
                code = "09",
                name = "X Burguer",
                description = "Hambúrguer, presunto, mussarela, alface e tomate",
                priceCents = 2200L,
                category = ItemCategory.LANCHE,
                isActive = true,
                sortOrder = 9
            ),
            MenuItem(
                code = "10",
                name = "X Vegetariano",
                description = "Ovo, batata palha, catupiry, mussarela, milho, alface e tomate",
                priceCents = 2200L,
                category = ItemCategory.LANCHE,
                isActive = true,
                sortOrder = 10
            ),
            MenuItem(
                code = "11",
                name = "X Egg",
                description = "Hambúrguer, presunto, mussarela, ovo, alface e tomate",
                priceCents = 2300L,
                category = ItemCategory.LANCHE,
                isActive = true,
                sortOrder = 11
            ),
            MenuItem(
                code = "12",
                name = "X Salada",
                description = "Hambúrguer, presunto, mussarela, milho, alface e tomate",
                priceCents = 2300L,
                category = ItemCategory.LANCHE,
                isActive = true,
                sortOrder = 12
            ),
            MenuItem(
                code = "13",
                name = "X Calabresa",
                description = "Hambúrguer, presunto, mussarela, calabresa, alface e tomate",
                priceCents = 2800L,
                category = ItemCategory.LANCHE,
                isActive = true,
                sortOrder = 13
            ),
            MenuItem(
                code = "14",
                name = "X Frango",
                description = "Frango c/ catupiry, presunto, mussarela, alface e tomate",
                priceCents = 2800L,
                category = ItemCategory.LANCHE,
                isActive = true,
                sortOrder = 14
            ),
            MenuItem(
                code = "15",
                name = "X Bacon",
                description = "Hambúrguer, bacon, presunto, mussarela, alface e tomate",
                priceCents = 2800L,
                category = ItemCategory.LANCHE,
                isActive = true,
                sortOrder = 15
            ),
            MenuItem(
                code = "16",
                name = "X Tudo",
                description = "Hambúrguer, salsicha, bacon, calabresa, presunto, mussarela, ovo, frango c/ catupiry, alface e tomate",
                priceCents = 3500L,
                category = ItemCategory.LANCHE,
                isActive = true,
                sortOrder = 16
            ),
            MenuItem(
                code = "17",
                name = "X Frango Recheado",
                description = "Frango c/ catupiry, bacon, milho, mussarela, alface e tomate",
                priceCents = 3500L,
                category = ItemCategory.LANCHE,
                isActive = true,
                sortOrder = 17
            ),
            MenuItem(
                code = "18",
                name = "X Mignon",
                description = "Filé mignon, mussarela, alface e tomate",
                priceCents = 0L,
                category = ItemCategory.LANCHE,
                isActive = false,
                sortOrder = 18
            ),
            MenuItem(
                code = "19",
                name = "X Mignon c/ Ovo",
                description = "Filé mignon, ovo, presunto, mussarela, alface e tomate",
                priceCents = 0L,
                category = ItemCategory.LANCHE,
                isActive = false,
                sortOrder = 19
            ),
            MenuItem(
                code = "20",
                name = "X Mignon c/ Calabresa e Bacon",
                description = "Filé mignon, calabresa, bacon, presunto, mussarela, alface e tomate",
                priceCents = 0L,
                category = ItemCategory.LANCHE,
                isActive = false,
                sortOrder = 20
            ),
            MenuItem(
                code = "21",
                name = "X Mignon c/ Bacon",
                description = "Filé mignon, bacon, presunto, mussarela, alface e tomate",
                priceCents = 0L,
                category = ItemCategory.LANCHE,
                isActive = false,
                sortOrder = 21
            ),
            MenuItem(
                code = "22",
                name = "X Mignon c/ Frango e Milho",
                description = "Filé mignon, frango, milho, presunto, mussarela, alface e tomate",
                priceCents = 0L,
                category = ItemCategory.LANCHE,
                isActive = false,
                sortOrder = 22
            ),
            MenuItem(
                code = "23",
                name = "X Mignon c/ Frango e Catupiry",
                description = "Filé mignon, frango c/ catupiry, presunto, mussarela, alface e tomate",
                priceCents = 0L,
                category = ItemCategory.LANCHE,
                isActive = false,
                sortOrder = 23
            ),
            MenuItem(
                code = "24",
                name = "X Mignon c/ Frango, Milho e Batata",
                description = "Filé mignon, frango, milho, batata, presunto, mussarela, alface e tomate",
                priceCents = 0L,
                category = ItemCategory.LANCHE,
                isActive = false,
                sortOrder = 24
            ),
            MenuItem(
                code = "25",
                name = "X Burguer Recheado I",
                description = "Filé mignon acebolado, mussarela, alface e tomate",
                priceCents = 0L,
                category = ItemCategory.LANCHE,
                isActive = false,
                sortOrder = 25
            ),
            MenuItem(
                code = "26",
                name = "X Burguer Recheado II",
                description = "Frango, bacon, mussarela, alface e tomate",
                priceCents = 3800L,
                category = ItemCategory.LANCHE,
                isActive = true,
                sortOrder = 26
            ),
            MenuItem(
                code = "27",
                name = "X Burguer Recheado III",
                description = "Ovo, bacon, mussarela, alface e tomate",
                priceCents = 3800L,
                category = ItemCategory.LANCHE,
                isActive = true,
                sortOrder = 27
            ),
            MenuItem(
                code = "28",
                name = "X Burguer Recheado IV",
                description = "Calabresa acebolada, mussarela, alface e tomate",
                priceCents = 3800L,
                category = ItemCategory.LANCHE,
                isActive = true,
                sortOrder = 28
            )
        )

        val addonNames = listOf(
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

        val adicionais = addonNames.mapIndexed { index, name ->
            MenuItem(
                code = "",
                name = name,
                description = "Adicional opcional",
                priceCents = 500L,
                category = ItemCategory.ADICIONAL,
                isActive = true,
                sortOrder = 101 + index
            )
        }

        val expansion = v12ExpansionItems()
        val lanchesDoces = expansion.filter { it.category == ItemCategory.LANCHE }
        val bebidas = expansion.filter { it.category == ItemCategory.BEBIDA }

        return lanches + lanchesDoces + bebidas + adicionais
    }

    fun v12ExpansionItems(): List<MenuItem> {
        val lanchesDoces = listOf(
            MenuItem(
                code = "29",
                name = "Chocolate Preto",
                description = "Mussarela, chocolate, leite condensado e cereja",
                priceCents = 0L,
                category = ItemCategory.LANCHE,
                isActive = false,
                sortOrder = 29
            ),
            MenuItem(
                code = "30",
                name = "Chocolate Branco",
                description = "Mussarela, chocolate branco, leite condensado e cereja",
                priceCents = 0L,
                category = ItemCategory.LANCHE,
                isActive = false,
                sortOrder = 30
            ),
            MenuItem(
                code = "31",
                name = "Sensação",
                description = "Mussarela, chocolate, leite condensado e morango",
                priceCents = 0L,
                category = ItemCategory.LANCHE,
                isActive = false,
                sortOrder = 31
            ),
            MenuItem(
                code = "32",
                name = "Prestígio",
                description = "Mussarela, chocolate, leite condensado e coco ralado",
                priceCents = 0L,
                category = ItemCategory.LANCHE,
                isActive = false,
                sortOrder = 32
            )
        )

        val refrigerantesEAguasAtivos = listOf(
            MenuItem(code = "B01", name = "Coca 2L", description = "Refrigerante 2 litros", priceCents = 1600L, category = ItemCategory.BEBIDA, isActive = true, sortOrder = 201),
            MenuItem(code = "B02", name = "Coca 1L", description = "Refrigerante 1 litro", priceCents = 1000L, category = ItemCategory.BEBIDA, isActive = true, sortOrder = 202),
            MenuItem(code = "B03", name = "Coca 600ml", description = "Refrigerante 600ml", priceCents = 800L, category = ItemCategory.BEBIDA, isActive = true, sortOrder = 203),
            MenuItem(code = "B04", name = "Coca 290ml", description = "Refrigerante 290ml", priceCents = 400L, category = ItemCategory.BEBIDA, isActive = true, sortOrder = 204),
            MenuItem(code = "B05", name = "Coca Lata", description = "Refrigerante lata", priceCents = 600L, category = ItemCategory.BEBIDA, isActive = true, sortOrder = 205),
            MenuItem(code = "B06", name = "Guaraná Antarctica Lata", description = "Refrigerante lata", priceCents = 600L, category = ItemCategory.BEBIDA, isActive = true, sortOrder = 206),
            MenuItem(code = "B07", name = "Garoto 2L", description = "Refrigerante 2 litros", priceCents = 1000L, category = ItemCategory.BEBIDA, isActive = true, sortOrder = 207),
            MenuItem(code = "B08", name = "Tubaína 600ml", description = "Refrigerante 600ml", priceCents = 600L, category = ItemCategory.BEBIDA, isActive = true, sortOrder = 208),
            MenuItem(code = "B09", name = "Água Mineral", description = "Sem gás", priceCents = 300L, category = ItemCategory.BEBIDA, isActive = true, sortOrder = 209),
            MenuItem(code = "B10", name = "Água c/ Gás", description = "Com gás", priceCents = 300L, category = ItemCategory.BEBIDA, isActive = true, sortOrder = 210),
            MenuItem(code = "B11", name = "Fanta Lata", description = "Refrigerante lata", priceCents = 600L, category = ItemCategory.BEBIDA, isActive = true, sortOrder = 211),
            MenuItem(code = "B12", name = "Sprite Lata", description = "Refrigerante lata", priceCents = 600L, category = ItemCategory.BEBIDA, isActive = true, sortOrder = 212),
            MenuItem(code = "B13", name = "Schweppes Lata", description = "Refrigerante lata", priceCents = 600L, category = ItemCategory.BEBIDA, isActive = true, sortOrder = 213)
        )

        val refrigerantesInativos = listOf(
            MenuItem(code = "B14", name = "Pepsi Twist 2L", description = "Refrigerante 2 litros", priceCents = 0L, category = ItemCategory.BEBIDA, isActive = false, sortOrder = 214),
            MenuItem(code = "B15", name = "Pepsi Twist Lata", description = "Refrigerante lata", priceCents = 0L, category = ItemCategory.BEBIDA, isActive = false, sortOrder = 215),
            MenuItem(code = "B16", name = "Guaraná Antarctica 2L", description = "Refrigerante 2 litros", priceCents = 0L, category = ItemCategory.BEBIDA, isActive = false, sortOrder = 216),
            MenuItem(code = "B17", name = "Soda Lata", description = "Refrigerante lata", priceCents = 0L, category = ItemCategory.BEBIDA, isActive = false, sortOrder = 217),
            MenuItem(code = "B18", name = "Água Tônica Lata", description = "Refrigerante lata", priceCents = 0L, category = ItemCategory.BEBIDA, isActive = false, sortOrder = 218),
            MenuItem(code = "B19", name = "Kuat Lata", description = "Refrigerante lata", priceCents = 0L, category = ItemCategory.BEBIDA, isActive = false, sortOrder = 219)
        )

        val juiceFlavors = listOf(
            "Abacaxi",
            "Abacaxi c/ Hortelã",
            "Acerola",
            "Caju",
            "Laranja",
            "Maracujá",
            "Morango"
        )

        val sucosAgua500 = juiceFlavors.mapIndexed { index, flavor ->
            val code = "S${(index + 1).toString().padStart(2, '0')}"
            MenuItem(
                code = code,
                name = "Suco de $flavor (Água 500ml)",
                description = "Suco c/ água • 500ml",
                priceCents = 1000L,
                category = ItemCategory.BEBIDA,
                isActive = true,
                sortOrder = 220 + index
            )
        }

        val sucosLeite500 = juiceFlavors.mapIndexed { index, flavor ->
            val code = "S${(index + 8).toString().padStart(2, '0')}"
            MenuItem(
                code = code,
                name = "Suco de $flavor (Leite 500ml)",
                description = "Suco c/ leite • 500ml",
                priceCents = 1500L,
                category = ItemCategory.BEBIDA,
                isActive = true,
                sortOrder = 227 + index
            )
        }

        val sucosAgua700 = juiceFlavors.mapIndexed { index, flavor ->
            val code = "S${(index + 15).toString().padStart(2, '0')}"
            MenuItem(
                code = code,
                name = "Suco de $flavor (Água 700ml)",
                description = "Suco c/ água • 700ml",
                priceCents = 0L,
                category = ItemCategory.BEBIDA,
                isActive = false,
                sortOrder = 234 + index
            )
        }

        return lanchesDoces + refrigerantesEAguasAtivos + refrigerantesInativos + sucosAgua500 + sucosLeite500 + sucosAgua700
    }
}
