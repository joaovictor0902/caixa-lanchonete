package com.lanchonete.caixa.data

import androidx.room.withTransaction
import com.lanchonete.caixa.model.CaixaRepository
import com.lanchonete.caixa.model.CartLineItem
import com.lanchonete.caixa.model.ItemCategory
import com.lanchonete.caixa.model.MenuItem
import com.lanchonete.caixa.model.SaleOrderWithLines
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class CaixaRepositoryImpl(private val db: AppDatabase) : CaixaRepository {

    private val dao: CaixaDao = db.caixaDao()

    override fun observeAllMenuItems(): Flow<List<MenuItem>> {
        return dao.observeAllMenuItems().map { entities ->
            entities.map { it.toDomain() }
        }
    }

    override fun observeOrdersInRange(
        startMillis: Long,
        endMillis: Long
    ): Flow<List<SaleOrderWithLines>> {
        return dao.observeOrdersInRange(startMillis, endMillis).map { orders ->
            orders.map { it.toDomain() }
        }
    }

    override suspend fun ensureSeeded() {
        db.withTransaction {
            val alreadySeeded = dao.getMetaValue(META_INITIAL_SEED_DONE) == META_VALUE_DONE
            if (!alreadySeeded) {
                // Avoid overwriting if items already exist for any reason before the flag was saved.
                if (dao.countMenuItems() == 0) {
                    dao.insertMenuItems(InitialMenuSeed.defaultItems().map { it.toEntity() })
                    dao.putMeta(AppMetaEntity(key = META_SEED_V1_2_DONE, value = META_VALUE_DONE))
                }
                dao.putMeta(AppMetaEntity(key = META_INITIAL_SEED_DONE, value = META_VALUE_DONE))
            }

            val v12Done = dao.getMetaValue(META_SEED_V1_2_DONE) == META_VALUE_DONE
            if (!v12Done) {
                val existingKeys = dao.getAllMenuItemsOnce()
                    .map { it.category to it.name.trim().lowercase() }
                    .toSet()
                val missing = InitialMenuSeed.v12ExpansionItems()
                    .filter { (it.category.name to it.name.trim().lowercase()) !in existingKeys }
                if (missing.isNotEmpty()) {
                    dao.insertMenuItems(missing.map { it.toEntity() })
                }
                dao.putMeta(AppMetaEntity(key = META_SEED_V1_2_DONE, value = META_VALUE_DONE))
            }
        }
    }

    override suspend fun upsertMenuItem(item: MenuItem): Long {
        return dao.upsertMenuItem(item.toEntity())
    }

    override suspend fun deleteMenuItem(id: Long) {
        dao.deleteMenuItemById(id)
    }

    override suspend fun restoreDefaultMenu() {
        db.withTransaction {
            dao.deleteAllMenuItems()
            dao.insertMenuItems(InitialMenuSeed.defaultItems().map { it.toEntity() })
            dao.putMeta(AppMetaEntity(key = META_INITIAL_SEED_DONE, value = META_VALUE_DONE))
            dao.putMeta(AppMetaEntity(key = META_SEED_V1_2_DONE, value = META_VALUE_DONE))
        }
    }

    override suspend fun recordSale(
        cartItems: List<CartLineItem>,
        paymentMethod: String,
        isPaid: Boolean,
        isAdvancePayment: Boolean
    ): Long {
        require(cartItems.isNotEmpty()) { "O pedido não pode estar vazio." }
        require(cartItems.all { it.quantity > 0 }) { "Quantidade de item inválida." }
        require(cartItems.all { line -> line.addons.all { it.quantity > 0 } }) {
            "Quantidade de adicional inválida."
        }

        val normalizedPayment = if (!isPaid) {
            paymentMethod.trim().ifEmpty { "A pagar" }
        } else {
            paymentMethod.trim().ifEmpty { "Dinheiro" }
        }
        val normalizedAdvance = isPaid && isAdvancePayment

        return db.withTransaction {
            val totalCents = cartItems.sumOf { it.lineTotalCents }
            val orderId = dao.insertOrder(
                SaleOrderEntity(
                    createdAtMillis = System.currentTimeMillis(),
                    totalCents = totalCents,
                    paymentMethod = normalizedPayment,
                    isPaid = isPaid,
                    isAdvancePayment = normalizedAdvance
                )
            )

            val lines = buildList {
                cartItems.forEach { item ->
                    add(
                        SaleOrderLineEntity(
                            orderId = orderId,
                            menuItemId = item.menuItemId,
                            code = item.code,
                            name = item.name,
                            category = item.category.name,
                            unitPriceCents = item.basePriceCents,
                            quantity = item.quantity,
                            parentLineKey = item.lineId,
                            isAddon = false
                        )
                    )
                    item.addons.forEach { addon ->
                        add(
                            SaleOrderLineEntity(
                                orderId = orderId,
                                menuItemId = addon.menuItemId,
                                code = "",
                                name = addon.name,
                                category = ItemCategory.ADICIONAL.name,
                                unitPriceCents = addon.unitPriceCents,
                                quantity = addon.quantity * item.quantity,
                                parentLineKey = item.lineId,
                                isAddon = true
                            )
                        )
                    }
                }
            }

            dao.insertOrderLines(lines)
            orderId
        }
    }

    override suspend fun markOrderPaid(orderId: Long, paymentMethod: String) {
        val normalizedPayment = paymentMethod.trim().ifEmpty { "Dinheiro" }
        dao.updateOrderPaidStatus(
            orderId = orderId,
            isPaid = true,
            paymentMethod = normalizedPayment
        )
    }

    override suspend fun deleteOrder(orderId: Long) {
        dao.deleteOrderById(orderId)
    }

    override suspend fun clearOrdersInRange(startMillis: Long, endMillis: Long) {
        dao.clearOrdersInRange(startMillis, endMillis)
    }

    private companion object {
        const val META_INITIAL_SEED_DONE = "initial_seed_done"
        const val META_SEED_V1_2_DONE = "seed_v1_2_done"
        const val META_VALUE_DONE = "1"
    }
}
