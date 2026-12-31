package com.lanchonete.caixa.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.lanchonete.caixa.model.CaixaRepository
import com.lanchonete.caixa.model.CartLineItem
import com.lanchonete.caixa.model.CurrencyUtils
import com.lanchonete.caixa.model.ItemCategory
import com.lanchonete.caixa.model.MenuItem
import com.lanchonete.caixa.model.SalesSummary
import com.lanchonete.caixa.model.SelectedAddon
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.UUID

enum class SalesPeriod(val label: String) {
    HOJE("Hoje"),
    ONTEM("Ontem"),
    TUDO("Tudo")
}

private val PT_BR_LOCALE: Locale = Locale.forLanguageTag("pt-BR")

@OptIn(ExperimentalCoroutinesApi::class)
class CaixaViewModel(
    private val repository: CaixaRepository
) : ViewModel() {

    val allMenuItems: StateFlow<List<MenuItem>> = repository.observeAllMenuItems()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    val activeLanches: StateFlow<List<MenuItem>> = allMenuItems
        .map { items ->
            items
                .filter { it.category == ItemCategory.LANCHE && it.isActive }
                .sortedWith(compareBy<MenuItem>({ it.sortOrder }, { it.code.toIntOrNull() ?: Int.MAX_VALUE }, { it.code }, { it.name }))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    val activeAddons: StateFlow<List<MenuItem>> = allMenuItems
        .map { items ->
            items
                .filter { it.category == ItemCategory.ADICIONAL && it.isActive }
                .sortedWith(compareBy<MenuItem>({ it.sortOrder }, { it.name }))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _cartItems = MutableStateFlow<List<CartLineItem>>(emptyList())
    val cartItems: StateFlow<List<CartLineItem>> = _cartItems.asStateFlow()

    val cartTotalCents: StateFlow<Long> = _cartItems
        .map { items -> items.sumOf { it.lineTotalCents } }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = 0L
        )

    val cartLanchesCount: StateFlow<Int> = _cartItems
        .map { items -> items.sumOf { it.quantity } }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = 0
        )

    private val _selectedPeriod = MutableStateFlow(SalesPeriod.HOJE)
    val selectedPeriod: StateFlow<SalesPeriod> = _selectedPeriod.asStateFlow()

    private val _periodVersion = MutableStateFlow(0)

    val salesSummary: StateFlow<SalesSummary> = _selectedPeriod
        .flatMapLatest { period ->
            _periodVersion.flatMapLatest {
                val (startMillis, endMillis) = periodRangeMillis(period)
                repository.observeOrdersInRange(startMillis, endMillis)
            }
        }
        .map { orders -> CurrencyUtils.summarizeOrders(orders) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptySalesSummary()
        )

    private val _userMessage = MutableStateFlow<String?>(null)
    val userMessage: StateFlow<String?> = _userMessage.asStateFlow()

    private val _isSavingSale = MutableStateFlow(false)
    val isSavingSale: StateFlow<Boolean> = _isSavingSale.asStateFlow()

    init {
        viewModelScope.launch {
            runCatching { repository.ensureSeeded() }
                .onFailure {
                    _userMessage.value = "Erro ao carregar cardápio inicial."
                }
        }
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun clearSearchQuery() {
        _searchQuery.value = ""
    }

    fun consumeUserMessage() {
        _userMessage.value = null
    }

    fun addLanche(item: MenuItem) {
        val newLine = CartLineItem(
            lineId = UUID.randomUUID().toString(),
            menuItemId = item.id,
            code = item.code,
            name = item.name,
            basePriceCents = item.priceCents,
            quantity = 1,
            addons = emptyList()
        )
        _cartItems.update { current -> current + newLine }
    }

    fun incrementLineQuantity(lineId: String) {
        _cartItems.update { current ->
            current.map { line ->
                if (line.lineId == lineId) line.copy(quantity = line.quantity + 1) else line
            }
        }
    }

    fun decrementLineQuantity(lineId: String) {
        _cartItems.update { current ->
            current.mapNotNull { line ->
                if (line.lineId != lineId) {
                    line
                } else {
                    val nextQty = line.quantity - 1
                    if (nextQty <= 0) null else line.copy(quantity = nextQty)
                }
            }
        }
    }

    fun removeLine(lineId: String) {
        _cartItems.update { current -> current.filterNot { it.lineId == lineId } }
    }

    fun addAddonToLine(lineId: String, addon: MenuItem) {
        _cartItems.update { current ->
            current.map { line ->
                if (line.lineId != lineId) {
                    line
                } else {
                    val existing = line.addons.find { it.menuItemId == addon.id }
                    val updatedAddons = if (existing != null) {
                        line.addons.map {
                            if (it.menuItemId == addon.id) it.copy(quantity = it.quantity + 1) else it
                        }
                    } else {
                        line.addons + SelectedAddon(
                            menuItemId = addon.id,
                            name = addon.name,
                            unitPriceCents = addon.priceCents,
                            quantity = 1
                        )
                    }
                    line.copy(addons = updatedAddons)
                }
            }
        }
    }

    fun decrementAddonFromLine(lineId: String, addonMenuItemId: Long) {
        _cartItems.update { current ->
            current.map { line ->
                if (line.lineId != lineId) {
                    line
                } else {
                    val updatedAddons = line.addons.mapNotNull { addon ->
                        if (addon.menuItemId != addonMenuItemId) {
                            addon
                        } else {
                            val nextQty = addon.quantity - 1
                            if (nextQty <= 0) null else addon.copy(quantity = nextQty)
                        }
                    }
                    line.copy(addons = updatedAddons)
                }
            }
        }
    }

    fun removeAddonFromLine(lineId: String, addonMenuItemId: Long) {
        _cartItems.update { current ->
            current.map { line ->
                if (line.lineId != lineId) {
                    line
                } else {
                    line.copy(addons = line.addons.filterNot { it.menuItemId == addonMenuItemId })
                }
            }
        }
    }

    fun clearCart() {
        if (_cartItems.value.isNotEmpty()) {
            _cartItems.value = emptyList()
            _userMessage.value = "Pedido limpo"
        }
    }

    fun finalizeSale(paymentMethod: String, onSuccess: () -> Unit = {}) {
        val snapshot = _cartItems.value
        if (snapshot.isEmpty() || _isSavingSale.value) return
        val totalCents = snapshot.sumOf { it.lineTotalCents }

        viewModelScope.launch {
            _isSavingSale.value = true
            try {
                repository.recordSale(snapshot, paymentMethod)
                _cartItems.value = emptyList()
                _searchQuery.value = ""
                _userMessage.value = "Venda registrada — ${CurrencyUtils.formatBrl(totalCents)}"
                onSuccess()
            } catch (_: Exception) {
                _userMessage.value = "Não foi possível registrar a venda. Tente novamente."
            } finally {
                _isSavingSale.value = false
            }
        }
    }

    fun selectPeriod(period: SalesPeriod) {
        _selectedPeriod.value = period
        _periodVersion.update { it + 1 }
    }

    fun deleteOrder(orderId: Long) {
        viewModelScope.launch {
            runCatching { repository.deleteOrder(orderId) }
                .onSuccess {
                    _userMessage.value = "Venda estornada"
                }
                .onFailure {
                    _userMessage.value = "Erro ao excluir venda."
                }
        }
    }

    fun clearCurrentPeriodOrders() {
        val period = _selectedPeriod.value
        val (startMillis, endMillis) = periodRangeMillis(period)
        viewModelScope.launch {
            runCatching { repository.clearOrdersInRange(startMillis, endMillis) }
                .onSuccess {
                    _userMessage.value = "Vendas (${period.label}) zeradas"
                }
                .onFailure {
                    _userMessage.value = "Erro ao zerar vendas do período."
                }
        }
    }

    fun buildShareReportText(): String {
        val summary = salesSummary.value
        val period = _selectedPeriod.value
        val dateFormat = SimpleDateFormat("dd/MM/yyyy", PT_BR_LOCALE)
        val periodDetail = when (period) {
            SalesPeriod.HOJE -> "Hoje (${dateFormat.format(Calendar.getInstance().time)})"
            SalesPeriod.ONTEM -> {
                val cal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -1) }
                "Ontem (${dateFormat.format(cal.time)})"
            }
            SalesPeriod.TUDO -> "Todo o histórico"
        }

        return buildString {
            appendLine("*Caixa Lanchonete — Relatório de Vendas*")
            appendLine("Período: $periodDetail")
            appendLine()
            appendLine("*Resumo Geral*")
            appendLine("• Faturamento: ${CurrencyUtils.formatBrl(summary.totalRevenueCents)}")
            appendLine("• Pedidos: ${summary.totalOrdersCount}")
            appendLine("• Lanches vendidos: ${summary.totalLanchesSold}")
            appendLine("• Adicionais vendidos: ${summary.totalAddonsSold}")
            appendLine()
            appendLine("*Contagem por Lanche Vendido*")
            if (summary.lanchesBreakdown.isEmpty()) {
                appendLine("• Nenhum lanche vendido")
            } else {
                summary.lanchesBreakdown.forEach { item ->
                    val codeLabel = if (item.code.isNotBlank()) "[${item.code}] " else ""
                    appendLine("• ${item.totalQuantitySold}x ${codeLabel}${item.name} — ${CurrencyUtils.formatBrl(item.totalRevenueCents)}")
                }
            }
            appendLine()
            appendLine("*Contagem por Adicional Vendido*")
            if (summary.addonsBreakdown.isEmpty()) {
                appendLine("• Nenhum adicional vendido")
            } else {
                summary.addonsBreakdown.forEach { item ->
                    appendLine("• ${item.totalQuantitySold}x ${item.name} — ${CurrencyUtils.formatBrl(item.totalRevenueCents)}")
                }
            }
        }.trimEnd()
    }

    fun saveMenuItem(item: MenuItem) {
        val isNew = item.id == 0L
        viewModelScope.launch {
            runCatching { repository.upsertMenuItem(item) }
                .onSuccess {
                    _userMessage.value = if (isNew) {
                        "\"${item.name}\" adicionado ao cardápio"
                    } else {
                        "\"${item.name}\" atualizado"
                    }
                }
                .onFailure {
                    _userMessage.value = "Erro ao salvar item do cardápio."
                }
        }
    }

    fun toggleMenuItemActive(item: MenuItem) {
        val updated = item.copy(isActive = !item.isActive)
        viewModelScope.launch {
            runCatching { repository.upsertMenuItem(updated) }
                .onSuccess {
                    _userMessage.value = if (updated.isActive) {
                        "\"${updated.name}\" ativado no Caixa"
                    } else {
                        "\"${updated.name}\" desativado"
                    }
                }
                .onFailure {
                    _userMessage.value = "Erro ao atualizar status do item."
                }
        }
    }

    fun deleteMenuItem(id: Long) {
        viewModelScope.launch {
            runCatching { repository.deleteMenuItem(id) }
                .onSuccess {
                    _userMessage.value = "Item removido do cardápio"
                }
                .onFailure {
                    _userMessage.value = "Erro ao remover item."
                }
        }
    }

    fun restoreDefaultMenu() {
        viewModelScope.launch {
            runCatching { repository.restoreDefaultMenu() }
                .onSuccess {
                    _userMessage.value = "Cardápio padrão restaurado"
                }
                .onFailure {
                    _userMessage.value = "Erro ao restaurar cardápio padrão."
                }
        }
    }

    private fun periodRangeMillis(period: SalesPeriod): Pair<Long, Long> {
        return when (period) {
            SalesPeriod.HOJE -> {
                val cal = Calendar.getInstance()
                val start = startOfDayMillis(cal)
                val end = endOfDayMillis(cal)
                start to end
            }
            SalesPeriod.ONTEM -> {
                val cal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -1) }
                val start = startOfDayMillis(cal)
                val end = endOfDayMillis(cal)
                start to end
            }
            SalesPeriod.TUDO -> 0L to Long.MAX_VALUE
        }
    }

    private fun startOfDayMillis(base: Calendar): Long {
        return (base.clone() as Calendar).apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    private fun endOfDayMillis(base: Calendar): Long {
        return (base.clone() as Calendar).apply {
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 59)
            set(Calendar.MILLISECOND, 999)
        }.timeInMillis
    }

    private fun emptySalesSummary() = SalesSummary(
        totalRevenueCents = 0L,
        totalOrdersCount = 0,
        totalLanchesSold = 0,
        totalAddonsSold = 0,
        lanchesBreakdown = emptyList(),
        addonsBreakdown = emptyList(),
        orders = emptyList()
    )

    companion object {
        fun factory(repository: CaixaRepository): ViewModelProvider.Factory {
            return object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    if (modelClass.isAssignableFrom(CaixaViewModel::class.java)) {
                        return CaixaViewModel(repository) as T
                    }
                    throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
                }
            }
        }
    }
}
