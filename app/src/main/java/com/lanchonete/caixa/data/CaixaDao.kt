package com.lanchonete.caixa.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface CaixaDao {

    @Query(
        """
        SELECT * FROM menu_items
        ORDER BY category ASC, sortOrder ASC, code ASC, name ASC
        """
    )
    fun observeAllMenuItems(): Flow<List<MenuItemEntity>>

    @Query("SELECT * FROM menu_items")
    suspend fun getAllMenuItemsOnce(): List<MenuItemEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMenuItem(item: MenuItemEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMenuItems(items: List<MenuItemEntity>)

    @Query("DELETE FROM menu_items WHERE id = :id")
    suspend fun deleteMenuItemById(id: Long)

    @Query("DELETE FROM menu_items")
    suspend fun deleteAllMenuItems()

    @Query("SELECT COUNT(*) FROM menu_items")
    suspend fun countMenuItems(): Int

    @Query("SELECT value FROM app_meta WHERE `key` = :key LIMIT 1")
    suspend fun getMetaValue(key: String): String?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putMeta(meta: AppMetaEntity)

    @Transaction
    @Query(
        """
        SELECT * FROM sale_orders
        WHERE createdAtMillis >= :startMillis AND createdAtMillis <= :endMillis
        ORDER BY isPaid ASC, createdAtMillis DESC, id DESC
        """
    )
    fun observeOrdersInRange(startMillis: Long, endMillis: Long): Flow<List<OrderWithLinesRelation>>

    @Query("SELECT * FROM sale_orders WHERE id = :orderId LIMIT 1")
    suspend fun getOrderById(orderId: Long): SaleOrderEntity?

    @Insert
    suspend fun insertOrder(order: SaleOrderEntity): Long

    @Insert
    suspend fun insertOrderLines(lines: List<SaleOrderLineEntity>)

    @Insert
    suspend fun insertOrderPayment(payment: SaleOrderPaymentEntity): Long

    @Insert
    suspend fun insertOrderPayments(payments: List<SaleOrderPaymentEntity>)

    @Query("SELECT * FROM sale_order_payments WHERE orderId = :orderId ORDER BY paidAtMillis ASC, id ASC")
    suspend fun getPaymentsForOrder(orderId: Long): List<SaleOrderPaymentEntity>

    @Query("UPDATE sale_orders SET isPaid = :isPaid, paymentMethod = :paymentMethod WHERE id = :orderId")
    suspend fun updateOrderPaidStatus(orderId: Long, isPaid: Boolean, paymentMethod: String)

    @Query("UPDATE sale_orders SET isPaid = :isPaid, paidAmountCents = :paidAmountCents, paymentMethod = :paymentMethod WHERE id = :orderId")
    suspend fun updateOrderPaymentProgress(orderId: Long, isPaid: Boolean, paidAmountCents: Long, paymentMethod: String)

    @Query("UPDATE sale_orders SET customerName = :customerName WHERE id = :orderId")
    suspend fun updateOrderCustomerName(orderId: Long, customerName: String)

    @Query(
        """
        UPDATE sale_orders
        SET totalCents = :totalCents,
            paymentMethod = :paymentMethod,
            isPaid = :isPaid,
            isAdvancePayment = :isAdvancePayment,
            paidAmountCents = :paidAmountCents,
            customerName = :customerName
        WHERE id = :orderId
        """
    )
    suspend fun updateOrderHeader(
        orderId: Long,
        totalCents: Long,
        paymentMethod: String,
        isPaid: Boolean,
        isAdvancePayment: Boolean,
        paidAmountCents: Long,
        customerName: String
    )

    @Query("DELETE FROM sale_order_lines WHERE orderId = :orderId")
    suspend fun deleteOrderLinesByOrderId(orderId: Long)

    @Query("DELETE FROM sale_order_payments WHERE orderId = :orderId")
    suspend fun deleteOrderPaymentsByOrderId(orderId: Long)

    @Query("DELETE FROM sale_orders WHERE id = :orderId")
    suspend fun deleteOrderById(orderId: Long)

    @Query(
        """
        DELETE FROM sale_orders
        WHERE createdAtMillis >= :startMillis AND createdAtMillis <= :endMillis
        """
    )
    suspend fun clearOrdersInRange(startMillis: Long, endMillis: Long)
}
