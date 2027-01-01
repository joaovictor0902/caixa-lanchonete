package com.lanchonete.caixa.data

import androidx.room.withTransaction
import com.lanchonete.caixa.model.CaixaRepository
import com.lanchonete.caixa.model.CartLineItem
import com.lanchonete.caixa.model.CurrencyUtils
import com.lanchonete.caixa.model.DraftPayment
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
        isAdvancePayment: Boolean,
        initialPayments: List<DraftPayment>,
        customerName: String
    ): Long {
        require(cartItems.isNotEmpty()) { "O pedido não pode estar vazio." }
        require(cartItems.all { it.quantity > 0 }) { "Quantidade de item inválida." }
        require(cartItems.all { line -> line.addons.all { it.quantity > 0 } }) {
            "Quantidade de adicional inválida."
        }
        require(initialPayments.all { it.amountCents > 0L }) {
            "O valor de cada pagamento deve ser maior que zero."
        }

        val cleanCustomerName = sanitizeCustomerName(customerName)

        return db.withTransaction {
            val totalCents = cartItems.sumOf { it.lineTotalCents }
            val now = System.currentTimeMillis()
            val orderEntity: SaleOrderEntity = if (initialPayments.isNotEmpty()) {
                val clampedPaid = initialPayments.sumOf { it.amountCents }.coerceIn(0L, totalCents)
                val finalIsPaid = clampedPaid >= totalCents
                val finalAdvance = finalIsPaid && isAdvancePayment
                val summaryMethod = CurrencyUtils.formatPaymentSummaryLabel(
                    initialPayments.map { it.paymentMethod },
                    isFullyPaid = finalIsPaid
                )
                SaleOrderEntity(
                    createdAtMillis = now,
                    totalCents = totalCents,
                    paymentMethod = summaryMethod,
                    isPaid = finalIsPaid,
                    isAdvancePayment = finalAdvance,
                    paidAmountCents = clampedPaid,
                    customerName = cleanCustomerName
                )
            } else {
                val normalizedPayment = if (!isPaid) {
                    paymentMethod.trim().ifEmpty { "A pagar" }
                } else {
                    paymentMethod.trim().ifEmpty { "Dinheiro" }
                }
                val normalizedAdvance = isPaid && isAdvancePayment
                SaleOrderEntity(
                    createdAtMillis = now,
                    totalCents = totalCents,
                    paymentMethod = normalizedPayment,
                    isPaid = isPaid,
                    isAdvancePayment = normalizedAdvance,
                    paidAmountCents = if (isPaid) totalCents else 0L,
                    customerName = cleanCustomerName
                )
            }

            val orderId = dao.insertOrder(orderEntity)

            dao.insertOrderLines(buildOrderLineEntities(orderId, cartItems))

            if (initialPayments.isNotEmpty()) {
                var remainingBudget = totalCents
                val paymentEntities = buildList {
                    initialPayments.forEachIndexed { idx, p ->
                        if (remainingBudget <= 0L) return@forEachIndexed
                        val applied = p.amountCents.coerceAtMost(remainingBudget)
                        remainingBudget -= applied
                        add(
                            SaleOrderPaymentEntity(
                                orderId = orderId,
                                amountCents = applied,
                                paymentMethod = p.paymentMethod.trim().ifEmpty { "Dinheiro" },
                                note = p.note.trim(),
                                paidAtMillis = now + idx,
                                paidUnitKeys = CurrencyUtils.encodeUnitKeys(p.paidUnitKeys)
                            )
                        )
                    }
                }
                if (paymentEntities.isNotEmpty()) {
                    dao.insertOrderPayments(paymentEntities)
                }
            }

            orderId
        }
    }

    override suspend fun updateOrder(
        orderId: Long,
        cartItems: List<CartLineItem>,
        paymentMethod: String,
        isPaid: Boolean,
        isAdvancePayment: Boolean,
        payments: List<DraftPayment>,
        customerName: String
    ) {
        require(cartItems.isNotEmpty()) { "O pedido não pode estar vazio." }
        require(cartItems.all { it.quantity > 0 }) { "Quantidade de item inválida." }
        require(cartItems.all { line -> line.addons.all { it.quantity > 0 } }) {
            "Quantidade de adicional inválida."
        }
        require(payments.all { it.amountCents > 0L }) {
            "O valor de cada pagamento deve ser maior que zero."
        }

        val cleanCustomerName = sanitizeCustomerName(customerName)

        db.withTransaction {
            val existing = dao.getOrderById(orderId)
                ?: throw IllegalArgumentException("Pedido #$orderId não encontrado.")
            val totalCents = cartItems.sumOf { it.lineTotalCents }
            val now = System.currentTimeMillis()

            if (payments.isNotEmpty()) {
                var remainingBudget = totalCents
                val cappedPayments = buildList {
                    payments.forEachIndexed { idx, p ->
                        if (remainingBudget <= 0L) return@forEachIndexed
                        val applied = p.amountCents.coerceAtMost(remainingBudget)
                        remainingBudget -= applied
                        add(
                            SaleOrderPaymentEntity(
                                orderId = existing.id,
                                amountCents = applied,
                                paymentMethod = p.paymentMethod.trim().ifEmpty { "Dinheiro" },
                                note = p.note.trim(),
                                paidAtMillis = now + idx,
                                paidUnitKeys = CurrencyUtils.encodeUnitKeys(p.paidUnitKeys)
                            )
                        )
                    }
                }
                val clampedPaid = cappedPayments.sumOf { it.amountCents }.coerceIn(0L, totalCents)
                val finalIsPaid = clampedPaid >= totalCents
                val finalAdvance = finalIsPaid && isAdvancePayment
                val summaryMethod = CurrencyUtils.formatPaymentSummaryLabel(
                    cappedPayments.map { it.paymentMethod },
                    isFullyPaid = finalIsPaid
                )
                dao.updateOrderHeader(
                    orderId = existing.id,
                    totalCents = totalCents,
                    paymentMethod = summaryMethod,
                    isPaid = finalIsPaid,
                    isAdvancePayment = finalAdvance,
                    paidAmountCents = clampedPaid,
                    customerName = cleanCustomerName
                )
                dao.deleteOrderLinesByOrderId(existing.id)
                dao.insertOrderLines(buildOrderLineEntities(existing.id, cartItems))
                dao.deleteOrderPaymentsByOrderId(existing.id)
                if (cappedPayments.isNotEmpty()) {
                    dao.insertOrderPayments(cappedPayments)
                }
            } else {
                val normalizedPayment = if (!isPaid) {
                    paymentMethod.trim().ifEmpty { "A pagar" }
                } else {
                    paymentMethod.trim().ifEmpty { "Dinheiro" }
                }
                val normalizedAdvance = isPaid && isAdvancePayment
                val finalPaidCents = if (isPaid) totalCents else 0L
                dao.updateOrderHeader(
                    orderId = existing.id,
                    totalCents = totalCents,
                    paymentMethod = normalizedPayment,
                    isPaid = isPaid,
                    isAdvancePayment = normalizedAdvance,
                    paidAmountCents = finalPaidCents,
                    customerName = cleanCustomerName
                )
                dao.deleteOrderLinesByOrderId(existing.id)
                dao.insertOrderLines(buildOrderLineEntities(existing.id, cartItems))
                dao.deleteOrderPaymentsByOrderId(existing.id)
            }
        }
    }

    private fun buildOrderLineEntities(
        orderId: Long,
        cartItems: List<CartLineItem>
    ): List<SaleOrderLineEntity> {
        return buildList {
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
    }

    override suspend fun addPartialPayment(
        orderId: Long,
        amountCents: Long,
        paymentMethod: String,
        note: String,
        paidUnitKeys: Set<String>
    ) {
        require(amountCents > 0L) { "O valor do pagamento parcial deve ser maior que zero." }

        db.withTransaction {
            val order = dao.getOrderById(orderId) ?: return@withTransaction
            if (order.isPaid) return@withTransaction

            val currentPaid = order.paidAmountCents.coerceIn(0L, order.totalCents)
            val remaining = (order.totalCents - currentPaid).coerceAtLeast(0L)
            if (remaining <= 0L) return@withTransaction

            val applied = amountCents.coerceAtMost(remaining)
            val cleanMethod = paymentMethod.trim().ifEmpty { "Dinheiro" }

            dao.insertOrderPayment(
                SaleOrderPaymentEntity(
                    orderId = orderId,
                    amountCents = applied,
                    paymentMethod = cleanMethod,
                    note = note.trim(),
                    paidAtMillis = System.currentTimeMillis(),
                    paidUnitKeys = CurrencyUtils.encodeUnitKeys(paidUnitKeys)
                )
            )

            val allPayments = dao.getPaymentsForOrder(orderId)
            val newPaid = (currentPaid + applied).coerceAtMost(order.totalCents)
            val nowPaid = newPaid >= order.totalCents
            val summaryMethod = CurrencyUtils.formatPaymentSummaryLabel(
                allPayments.map { it.paymentMethod },
                isFullyPaid = nowPaid
            )

            dao.updateOrderPaymentProgress(
                orderId = orderId,
                isPaid = nowPaid,
                paidAmountCents = newPaid,
                paymentMethod = summaryMethod
            )
        }
    }

    override suspend fun markOrderPaid(orderId: Long, paymentMethod: String) {
        db.withTransaction {
            val order = dao.getOrderById(orderId) ?: return@withTransaction
            if (order.isPaid) return@withTransaction

            val cleanMethod = paymentMethod.trim().ifEmpty { "Dinheiro" }
            val existingPayments = dao.getPaymentsForOrder(orderId)
            val currentPaid = order.paidAmountCents.coerceIn(0L, order.totalCents)
            val remaining = (order.totalCents - currentPaid).coerceAtLeast(0L)

            if (existingPayments.isNotEmpty() && remaining > 0L) {
                dao.insertOrderPayment(
                    SaleOrderPaymentEntity(
                        orderId = orderId,
                        amountCents = remaining,
                        paymentMethod = cleanMethod,
                        note = "Restante",
                        paidAtMillis = System.currentTimeMillis()
                    )
                )
                val summaryMethod = CurrencyUtils.formatPaymentSummaryLabel(
                    existingPayments.map { it.paymentMethod } + cleanMethod,
                    isFullyPaid = true
                )
                dao.updateOrderPaymentProgress(
                    orderId = orderId,
                    isPaid = true,
                    paidAmountCents = order.totalCents,
                    paymentMethod = summaryMethod
                )
            } else {
                dao.updateOrderPaymentProgress(
                    orderId = orderId,
                    isPaid = true,
                    paidAmountCents = order.totalCents,
                    paymentMethod = cleanMethod
                )
            }
        }
    }

    override suspend fun updateOrderCustomerName(orderId: Long, customerName: String) {
        dao.updateOrderCustomerName(orderId, sanitizeCustomerName(customerName))
    }

    override suspend fun deleteOrder(orderId: Long) {
        dao.deleteOrderById(orderId)
    }

    override suspend fun clearOrdersInRange(startMillis: Long, endMillis: Long) {
        dao.clearOrdersInRange(startMillis, endMillis)
    }

    private fun sanitizeCustomerName(raw: String): String {
        return raw.replace('\n', ' ').replace('\r', ' ').trim().take(60)
    }

    private companion object {
        const val META_INITIAL_SEED_DONE = "initial_seed_done"
        const val META_SEED_V1_2_DONE = "seed_v1_2_done"
        const val META_VALUE_DONE = "1"
    }
}
