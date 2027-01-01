package com.lanchonete.caixa.data

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation
import com.lanchonete.caixa.model.CurrencyUtils
import com.lanchonete.caixa.model.ItemCategory
import com.lanchonete.caixa.model.MenuItem
import com.lanchonete.caixa.model.SaleOrderLine
import com.lanchonete.caixa.model.SaleOrderWithLines
import com.lanchonete.caixa.model.SalePayment

@Entity(tableName = "menu_items")
data class MenuItemEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val code: String,
    val name: String,
    val description: String,
    val priceCents: Long,
    val category: String,
    val isActive: Boolean,
    val sortOrder: Int
)

@Entity(
    tableName = "sale_orders",
    indices = [Index(value = ["createdAtMillis"])]
)
data class SaleOrderEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val createdAtMillis: Long,
    val totalCents: Long,
    val paymentMethod: String,
    val isPaid: Boolean = true,
    val isAdvancePayment: Boolean = false,
    val paidAmountCents: Long = 0L,
    val customerName: String = ""
)

@Entity(
    tableName = "sale_order_lines",
    foreignKeys = [
        ForeignKey(
            entity = SaleOrderEntity::class,
            parentColumns = ["id"],
            childColumns = ["orderId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["orderId"])]
)
data class SaleOrderLineEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val orderId: Long,
    val menuItemId: Long,
    val code: String,
    val name: String,
    val category: String,
    val unitPriceCents: Long,
    val quantity: Int,
    val parentLineKey: String,
    val isAddon: Boolean
)

@Entity(
    tableName = "sale_order_payments",
    foreignKeys = [
        ForeignKey(
            entity = SaleOrderEntity::class,
            parentColumns = ["id"],
            childColumns = ["orderId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["orderId"])]
)
data class SaleOrderPaymentEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val orderId: Long,
    val amountCents: Long,
    val paymentMethod: String,
    val note: String,
    val paidAtMillis: Long,
    val paidUnitKeys: String = ""
)

@Entity(tableName = "app_meta")
data class AppMetaEntity(
    @PrimaryKey
    val key: String,
    val value: String
)

data class OrderWithLinesRelation(
    @Embedded val order: SaleOrderEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "orderId"
    )
    val lines: List<SaleOrderLineEntity>,
    @Relation(
        parentColumn = "id",
        entityColumn = "orderId"
    )
    val payments: List<SaleOrderPaymentEntity>
)

private fun parseCategory(value: String): ItemCategory {
    return when (value) {
        ItemCategory.BEBIDA.name -> ItemCategory.BEBIDA
        ItemCategory.ADICIONAL.name -> ItemCategory.ADICIONAL
        else -> ItemCategory.LANCHE
    }
}

fun MenuItemEntity.toDomain(): MenuItem = MenuItem(
    id = id,
    code = code,
    name = name,
    description = description,
    priceCents = priceCents,
    category = parseCategory(category),
    isActive = isActive,
    sortOrder = sortOrder
)

fun MenuItem.toEntity(): MenuItemEntity = MenuItemEntity(
    id = id,
    code = code,
    name = name,
    description = description,
    priceCents = priceCents,
    category = category.name,
    isActive = isActive,
    sortOrder = sortOrder
)

fun SaleOrderLineEntity.toDomain(): SaleOrderLine = SaleOrderLine(
    id = id,
    orderId = orderId,
    menuItemId = menuItemId,
    code = code,
    name = name,
    category = parseCategory(category),
    unitPriceCents = unitPriceCents,
    quantity = quantity,
    parentLineKey = parentLineKey,
    isAddon = isAddon
)

fun SaleOrderPaymentEntity.toDomain(): SalePayment = SalePayment(
    id = id,
    orderId = orderId,
    amountCents = amountCents,
    paymentMethod = paymentMethod,
    note = note,
    paidAtMillis = paidAtMillis,
    paidUnitKeys = CurrencyUtils.decodeUnitKeys(paidUnitKeys)
)

fun OrderWithLinesRelation.toDomain(): SaleOrderWithLines = SaleOrderWithLines(
    orderId = order.id,
    createdAtMillis = order.createdAtMillis,
    totalCents = order.totalCents,
    paymentMethod = order.paymentMethod,
    lines = lines.sortedBy { it.id }.map { it.toDomain() },
    isPaid = order.isPaid,
    isAdvancePayment = order.isAdvancePayment,
    paidAmountCents = if (order.isPaid) order.totalCents else order.paidAmountCents.coerceIn(0L, order.totalCents),
    payments = payments
        .sortedWith(compareBy<SaleOrderPaymentEntity> { it.paidAtMillis }.thenBy { it.id })
        .map { it.toDomain() },
    customerName = order.customerName
)
