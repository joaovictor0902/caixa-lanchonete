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
        ORDER BY createdAtMillis DESC, id DESC
        """
    )
    fun observeOrdersInRange(startMillis: Long, endMillis: Long): Flow<List<OrderWithLinesRelation>>

    @Insert
    suspend fun insertOrder(order: SaleOrderEntity): Long

    @Insert
    suspend fun insertOrderLines(lines: List<SaleOrderLineEntity>)

    @Query("UPDATE sale_orders SET isPaid = :isPaid, paymentMethod = :paymentMethod WHERE id = :orderId")
    suspend fun updateOrderPaidStatus(orderId: Long, isPaid: Boolean, paymentMethod: String)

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
