package com.lanchonete.caixa.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.lanchonete.caixa.model.CaixaRepository
import com.lanchonete.caixa.model.CartLineItem
import com.lanchonete.caixa.model.CartLineMerger
import com.lanchonete.caixa.model.CurrencyUtils
import com.lanchonete.caixa.model.DraftPayment
import com.lanchonete.caixa.model.ItemCategory
import com.lanchonete.caixa.model.MenuItem
import com.lanchonete.caixa.model.OrderLineMapper
import com.lanchonete.caixa.model.SaleOrderWithLines
import com.lanchonete.caixa.model.SalesSummary
import com.lanchonete.caixa.model.SelectedAddon
import com.lanchonete.caixa.update.AppUpdateInfo
import com.lanchonete.caixa.update.AppUpdater
import com.lanchonete.caixa.update.InstallOutcome
import kotlinx.coroutines.CancellationException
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
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.UUID

enum class SalesPeriod(val label: String) {
    HOJE("Hoje"),
    ONTEM("Ontem"),
    TUDO("Tudo")
}

sealed interface UpdateUiState {
    data object Idle : UpdateUiState
    data object Checking : UpdateUiState
    data class Available(val info: AppUpdateInfo, val dismissed: Boolean = false) : UpdateUiState
    data class Downloading(val info: AppUpdateInfo, val progressPercent: Int) : UpdateUiState
    data class AwaitingPermission(val info: AppUpdateInfo, val apkFile: File) : UpdateUiState
    data class Error(val message: String, val info: AppUpdateInfo? = null) : UpdateUiState
}

private val PT_BR_LOCALE: Locale = Locale.forLanguageTag("pt-BR")

@OptIn(ExperimentalCoroutinesApi::class)
class CaixaViewModel(
    private val repository: CaixaRepository,
    private val appUpdater: AppUpdater? = null
) : ViewModel() {

    val currentVersionName: String = appUpdater?.currentVersionName ?: "1.9.0"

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

    val activeBebidas: StateFlow<List<MenuItem>> = allMenuItems
        .map { items ->
            items
                .filter { it.category == ItemCategory.BEBIDA && it.isActive }
                .sortedWith(compareBy<MenuItem>({ it.sortOrder }, { it.code }, { it.name }))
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

    val cartOnlyLanchesCount: StateFlow<Int> = _cartItems
        .map { items -> items.filter { it.category == ItemCategory.LANCHE }.sumOf { it.quantity } }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = 0
        )

    val cartBebidasCount: StateFlow<Int> = _cartItems
        .map { items -> items.filter { it.category == ItemCategory.BEBIDA }.sumOf { it.quantity } }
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

    private val _isAdvancePaidDraft = MutableStateFlow(false)
    val isAdvancePaidDraft: StateFlow<Boolean> = _isAdvancePaidDraft.asStateFlow()

    private val _advancePaymentMethodDraft = MutableStateFlow("PIX")
    val advancePaymentMethodDraft: StateFlow<String> = _advancePaymentMethodDraft.asStateFlow()

    private val _orderNameDraft = MutableStateFlow("")
    val orderNameDraft: StateFlow<String> = _orderNameDraft.asStateFlow()

    private val _editingOrder = MutableStateFlow<SaleOrderWithLines?>(null)
    val editingOrder: StateFlow<SaleOrderWithLines?> = _editingOrder.asStateFlow()

    private val _updateUiState = MutableStateFlow<UpdateUiState>(UpdateUiState.Idle)
    val updateUiState: StateFlow<UpdateUiState> = _updateUiState.asStateFlow()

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
        if (appUpdater != null) {
            checkForUpdates(manual = false)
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

    fun setAdvancePaidDraft(isPaid: Boolean) {
        _isAdvancePaidDraft.value = isPaid
    }

    fun setAdvancePaymentMethodDraft(method: String) {
        _advancePaymentMethodDraft.value = method
    }

    fun updateOrderNameDraft(name: String) {
        _orderNameDraft.value = name.replace('\n', ' ').replace('\r', ' ').take(60)
    }

    fun checkForUpdates(manual: Boolean) {
        val updater = appUpdater ?: run {
            if (manual) {
                _userMessage.value = "Verificação de atualização indisponível neste dispositivo."
            }
            return
        }
        val current = _updateUiState.value
        if (current is UpdateUiState.Checking || current is UpdateUiState.Downloading) return
        if (!manual && current is UpdateUiState.AwaitingPermission) return

        viewModelScope.launch {
            if (manual) {
                _updateUiState.value = UpdateUiState.Checking
            }
            try {
                val info = updater.checkForUpdate(ignoreErrors = !manual)
                if (info != null) {
                    _updateUiState.value = UpdateUiState.Available(info = info, dismissed = false)
                } else {
                    _updateUiState.value = UpdateUiState.Idle
                    if (manual) {
                        _userMessage.value = "Você já está na versão mais recente (v$currentVersionName)"
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _updateUiState.value = UpdateUiState.Idle
                if (manual) {
                    _userMessage.value = "Não foi possível verificar atualizações. Confira sua internet."
                }
            }
        }
    }

    fun dismissUpdatePrompt() {
        val current = _updateUiState.value
        if (current is UpdateUiState.Available) {
            _updateUiState.value = current.copy(dismissed = true)
        }
    }

    fun confirmAndDownloadUpdate() {
        val updater = appUpdater ?: return
        val info = when (val current = _updateUiState.value) {
            is UpdateUiState.Available -> current.info
            is UpdateUiState.Error -> current.info
            else -> null
        } ?: return

        viewModelScope.launch {
            _updateUiState.value = UpdateUiState.Downloading(info = info, progressPercent = 0)
            try {
                val apkFile = updater.downloadUpdateApk(info) { progress ->
                    _updateUiState.value = UpdateUiState.Downloading(
                        info = info,
                        progressPercent = progress.coerceIn(0, 100)
                    )
                }
                handleInstall(info, apkFile)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val msg = e.message?.takeIf { it.isNotBlank() }
                    ?: "Não foi possível baixar a atualização. Tente novamente."
                _updateUiState.value = UpdateUiState.Error(message = msg, info = info)
            }
        }
    }

    private fun handleInstall(info: AppUpdateInfo, apkFile: File) {
        val updater = appUpdater ?: return
        when (val outcome = updater.installApk(apkFile)) {
            InstallOutcome.InstallerLaunched -> {
                _updateUiState.value = UpdateUiState.Available(info = info, dismissed = true)
                _userMessage.value = "Abrindo instalador da v${info.versionName}..."
            }
            InstallOutcome.NeedsUnknownSourcesPermission -> {
                _updateUiState.value = UpdateUiState.AwaitingPermission(info = info, apkFile = apkFile)
            }
            is InstallOutcome.Failed -> {
                _updateUiState.value = UpdateUiState.Error(message = outcome.message, info = info)
            }
        }
    }

    fun openUnknownSourcesAndKeepPending() {
        appUpdater?.openUnknownSourcesSettings()
    }

    fun triggerInstallPendingApk() {
        val current = _updateUiState.value
        if (current is UpdateUiState.AwaitingPermission) {
            handleInstall(current.info, current.apkFile)
        }
    }

    fun onResumeCheckPendingInstall() {
        val current = _updateUiState.value
        if (current is UpdateUiState.AwaitingPermission && appUpdater?.canInstallPackages() == true) {
            handleInstall(current.info, current.apkFile)
        }
    }

    fun dismissUpdateError() {
        val current = _updateUiState.value
        _updateUiState.value = when (current) {
            is UpdateUiState.Error -> if (current.info != null) {
                UpdateUiState.Available(info = current.info, dismissed = true)
            } else {
                UpdateUiState.Idle
            }
            is UpdateUiState.AwaitingPermission -> UpdateUiState.Available(info = current.info, dismissed = true)
            else -> current
        }
    }

    fun hasUnsavedCartForOtherOrder(targetOrderId: Long): Boolean {
        return _cartItems.value.isNotEmpty() && _editingOrder.value?.orderId != targetOrderId
    }

    fun startEditingOrder(order: SaleOrderWithLines) {
        _editingOrder.value = order
        _cartItems.value = OrderLineMapper.toCartItems(order.lines)
        _orderNameDraft.value = order.customerName
        _isAdvancePaidDraft.value = order.isPaid && order.isAdvancePayment
        val matchedMethod = listOf("PIX", "Dinheiro", "Cartão").firstOrNull {
            it.equals(order.paymentMethod, ignoreCase = true)
        }
        if (matchedMethod != null) {
            _advancePaymentMethodDraft.value = matchedMethod
        }
        _searchQuery.value = ""
        _userMessage.value = "Editando ${order.displayTitle}"
    }

    fun cancelEditingOrder(silent: Boolean = false) {
        _editingOrder.value = null
        _cartItems.value = emptyList()
        _orderNameDraft.value = ""
        _isAdvancePaidDraft.value = false
        _searchQuery.value = ""
        if (!silent) {
            _userMessage.value = "Edição cancelada"
        }
    }

    fun addLanche(item: MenuItem): String {
        val candidate = CartLineItem(
            lineId = UUID.randomUUID().toString(),
            menuItemId = item.id,
            code = item.code,
            name = item.name,
            basePriceCents = item.priceCents,
            quantity = 1,
            addons = emptyList(),
            category = item.category
        )
        var survivingId = candidate.lineId
        _cartItems.update { current ->
            val (merged, targetId) = CartLineMerger.mergeWithTarget(
                items = current + candidate,
                preferredLineId = candidate.lineId
            )
            survivingId = targetId ?: candidate.lineId
            merged
        }
        return survivingId
    }

    fun incrementLineQuantity(lineId: String) {
        _cartItems.update { current ->
            current.map { line ->
                if (line.lineId == lineId) line.copy(quantity = line.quantity + 1) else line
            }
        }
    }

    fun decrementLineQuantity(lineId: String) {
        var becameEmpty = false
        _cartItems.update { current ->
            val updated = current.mapNotNull { line ->
                if (line.lineId != lineId) {
                    line
                } else {
                    val nextQty = line.quantity - 1
                    if (nextQty <= 0) null else line.copy(quantity = nextQty)
                }
            }
            becameEmpty = updated.isEmpty()
            updated
        }
        if (becameEmpty && _editingOrder.value == null) {
            _isAdvancePaidDraft.value = false
            _orderNameDraft.value = ""
        }
    }

    fun removeOrDecrementMenuItem(menuItemId: Long) {
        val targetLine = _cartItems.value.lastOrNull { it.menuItemId == menuItemId } ?: return
        decrementLineQuantity(targetLine.lineId)
    }

    fun removeLine(lineId: String) {
        var becameEmpty = false
        _cartItems.update { current ->
            val updated = current.filterNot { it.lineId == lineId }
            becameEmpty = updated.isEmpty()
            updated
        }
        if (becameEmpty && _editingOrder.value == null) {
            _isAdvancePaidDraft.value = false
            _orderNameDraft.value = ""
        }
    }

    fun addAddonToLine(
        lineId: String,
        addon: MenuItem,
        splitSingleUnit: Boolean = false
    ): String? {
        var survivingId: String? = null
        _cartItems.update { current ->
            var preferredId: String = lineId
            val expanded = buildList {
                current.forEach { line ->
                    if (line.lineId != lineId) {
                        add(line)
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
                        if (splitSingleUnit && line.quantity > 1) {
                            val newUnitId = UUID.randomUUID().toString()
                            preferredId = newUnitId
                            add(line.copy(quantity = line.quantity - 1))
                            add(
                                line.copy(
                                    lineId = newUnitId,
                                    quantity = 1,
                                    addons = updatedAddons
                                )
                            )
                        } else {
                            add(line.copy(addons = updatedAddons))
                        }
                    }
                }
            }
            val (merged, targetId) = CartLineMerger.mergeWithTarget(expanded, preferredLineId = preferredId)
            survivingId = targetId
            merged
        }
        return survivingId
    }

    fun decrementAddonFromLine(lineId: String, addonMenuItemId: Long): String? {
        var survivingId: String? = null
        _cartItems.update { current ->
            val updated = current.map { line ->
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
            val (merged, targetId) = CartLineMerger.mergeWithTarget(updated, preferredLineId = lineId)
            survivingId = targetId
            merged
        }
        return survivingId
    }

    fun removeAddonFromLine(lineId: String, addonMenuItemId: Long): String? {
        var survivingId: String? = null
        _cartItems.update { current ->
            val updated = current.map { line ->
                if (line.lineId != lineId) {
                    line
                } else {
                    line.copy(addons = line.addons.filterNot { it.menuItemId == addonMenuItemId })
                }
            }
            val (merged, targetId) = CartLineMerger.mergeWithTarget(updated, preferredLineId = lineId)
            survivingId = targetId
            merged
        }
        return survivingId
    }

    fun clearCart() {
        val isEditing = _editingOrder.value != null
        if (!isEditing) {
            _isAdvancePaidDraft.value = false
            _orderNameDraft.value = ""
        }
        if (_cartItems.value.isNotEmpty()) {
            _cartItems.value = emptyList()
            _userMessage.value = if (isEditing) {
                "Itens removidos — escolha os novos itens ou cancele a edição"
            } else {
                "Pedido limpo"
            }
        }
    }

    fun finalizeSale(
        paymentMethod: String,
        isPaid: Boolean = true,
        isAdvancePayment: Boolean = false,
        initialPayments: List<DraftPayment> = emptyList(),
        customerName: String = _orderNameDraft.value,
        onSuccess: () -> Unit = {}
    ) {
        val snapshot = CartLineMerger.merge(_cartItems.value)
        if (snapshot.isEmpty() || _isSavingSale.value) return
        val totalCents = snapshot.sumOf { it.lineTotalCents }
        val cleanCustomerName = customerName.replace('\n', ' ').replace('\r', ' ').trim().take(60)
        val targetEdit = _editingOrder.value

        viewModelScope.launch {
            _isSavingSale.value = true
            try {
                if (targetEdit != null) {
                    val hasSplitPayments = initialPayments.isNotEmpty()
                    val paidCents = if (hasSplitPayments) {
                        initialPayments.sumOf { it.amountCents }.coerceIn(0L, totalCents)
                    } else if (isPaid) {
                        totalCents
                    } else {
                        0L
                    }
                    val finalIsPaid = if (hasSplitPayments) paidCents >= totalCents else isPaid
                    val effectiveAdvance = finalIsPaid && isAdvancePayment
                    val summaryMethod = if (hasSplitPayments) {
                        CurrencyUtils.formatPaymentSummaryLabel(
                            methods = initialPayments.map { it.paymentMethod },
                            isFullyPaid = finalIsPaid
                        )
                    } else {
                        paymentMethod
                    }
                    repository.updateOrder(
                        orderId = targetEdit.orderId,
                        cartItems = snapshot,
                        paymentMethod = summaryMethod,
                        isPaid = finalIsPaid,
                        isAdvancePayment = effectiveAdvance,
                        payments = initialPayments,
                        customerName = cleanCustomerName
                    )
                    val orderLabel = if (cleanCustomerName.isNotEmpty()) {
                        "Pedido #${targetEdit.orderId} ($cleanCustomerName)"
                    } else {
                        "Pedido #${targetEdit.orderId}"
                    }
                    _editingOrder.value = null
                    _cartItems.value = emptyList()
                    _isAdvancePaidDraft.value = false
                    _orderNameDraft.value = ""
                    _searchQuery.value = ""
                    val formattedTotal = CurrencyUtils.formatBrl(totalCents)
                    _userMessage.value = when {
                        hasSplitPayments && !finalIsPaid ->
                            "$orderLabel atualizado (parcial: pago ${CurrencyUtils.formatBrl(paidCents)} • Falta ${CurrencyUtils.formatBrl(totalCents - paidCents)})"
                        !finalIsPaid ->
                            "$orderLabel atualizado como Pendente — $formattedTotal"
                        else ->
                            "$orderLabel atualizado — $formattedTotal"
                    }
                } else if (initialPayments.isNotEmpty()) {
                    val paidCents = initialPayments.sumOf { it.amountCents }.coerceIn(0L, totalCents)
                    val fullyPaid = paidCents >= totalCents
                    val effectiveAdvance = fullyPaid && isAdvancePayment
                    val summaryLabel = CurrencyUtils.formatPaymentSummaryLabel(
                        methods = initialPayments.map { it.paymentMethod },
                        isFullyPaid = fullyPaid
                    )
                    val orderId = repository.recordSale(
                        cartItems = snapshot,
                        paymentMethod = summaryLabel,
                        isPaid = fullyPaid,
                        isAdvancePayment = effectiveAdvance,
                        initialPayments = initialPayments,
                        customerName = cleanCustomerName
                    )
                    val orderLabel = if (cleanCustomerName.isNotEmpty()) {
                        "Pedido #$orderId ($cleanCustomerName)"
                    } else {
                        "Pedido #$orderId"
                    }
                    _cartItems.value = emptyList()
                    _isAdvancePaidDraft.value = false
                    _orderNameDraft.value = ""
                    _searchQuery.value = ""
                    val countLabel = if (initialPayments.size == 1) {
                        "1 pagamento"
                    } else {
                        "${initialPayments.size} pagamentos"
                    }
                    _userMessage.value = if (fullyPaid) {
                        "$orderLabel registrado — ${CurrencyUtils.formatBrl(totalCents)} ($countLabel)"
                    } else {
                        "$orderLabel parcial: pago ${CurrencyUtils.formatBrl(paidCents)} • Falta ${CurrencyUtils.formatBrl(totalCents - paidCents)}"
                    }
                } else {
                    val effectiveAdvance = isPaid && isAdvancePayment
                    val orderId = repository.recordSale(
                        cartItems = snapshot,
                        paymentMethod = paymentMethod,
                        isPaid = isPaid,
                        isAdvancePayment = effectiveAdvance,
                        customerName = cleanCustomerName
                    )
                    val orderLabel = if (cleanCustomerName.isNotEmpty()) {
                        "Pedido #$orderId ($cleanCustomerName)"
                    } else {
                        "Pedido #$orderId"
                    }
                    _cartItems.value = emptyList()
                    _isAdvancePaidDraft.value = false
                    _orderNameDraft.value = ""
                    _searchQuery.value = ""
                    val formattedTotal = CurrencyUtils.formatBrl(totalCents)
                    _userMessage.value = when {
                        !isPaid -> "$orderLabel salvo como Pendente — $formattedTotal"
                        effectiveAdvance -> "$orderLabel (Pago Adiantado) — $formattedTotal"
                        else -> "$orderLabel registrado — $formattedTotal"
                    }
                }
                onSuccess()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _userMessage.value = if (targetEdit != null) {
                    "Não foi possível salvar as alterações do pedido. Tente novamente."
                } else {
                    "Não foi possível registrar a venda. Tente novamente."
                }
            } finally {
                _isSavingSale.value = false
            }
        }
    }

    fun renameOrder(orderId: Long, customerName: String) {
        val clean = customerName.replace('\n', ' ').replace('\r', ' ').trim().take(60)
        viewModelScope.launch {
            runCatching { repository.updateOrderCustomerName(orderId, clean) }
                .onSuccess {
                    _userMessage.value = if (clean.isNotEmpty()) {
                        "Pedido #$orderId ($clean) atualizado"
                    } else {
                        "Nome removido do Pedido #$orderId"
                    }
                }
                .onFailure {
                    _userMessage.value = "Erro ao atualizar o nome do pedido."
                }
        }
    }

    fun addPartialPayment(
        orderId: Long,
        amountCents: Long,
        paymentMethod: String,
        note: String = "",
        paidUnitKeys: Set<String> = emptySet(),
        onSuccess: () -> Unit = {}
    ) {
        if (amountCents <= 0L) return
        viewModelScope.launch {
            runCatching {
                repository.addPartialPayment(
                    orderId = orderId,
                    amountCents = amountCents,
                    paymentMethod = paymentMethod,
                    note = note,
                    paidUnitKeys = paidUnitKeys
                )
            }
                .onSuccess {
                    _userMessage.value = "Pagamento parcial de ${CurrencyUtils.formatBrl(amountCents)} ($paymentMethod) registrado no pedido #$orderId"
                    onSuccess()
                }
                .onFailure {
                    _userMessage.value = "Erro ao registrar pagamento parcial."
                }
        }
    }

    fun markOrderAsPaid(orderId: Long, paymentMethod: String, changeCents: Long? = null) {
        viewModelScope.launch {
            runCatching { repository.markOrderPaid(orderId, paymentMethod) }
                .onSuccess {
                    val trocoSuffix = if (changeCents != null && changeCents > 0L) {
                        " • Troco: ${CurrencyUtils.formatBrl(changeCents)}"
                    } else ""
                    _userMessage.value = "Pedido #$orderId marcado como Pago ($paymentMethod)$trocoSuffix"
                }
                .onFailure {
                    _userMessage.value = "Erro ao marcar pedido como pago."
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
                    if (_editingOrder.value?.orderId == orderId) {
                        cancelEditingOrder(silent = true)
                    }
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
                    if (_editingOrder.value != null) {
                        cancelEditingOrder(silent = true)
                    }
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
            appendLine("*Wilson Lanches — Relatório de Vendas*")
            appendLine("Período: $periodDetail")
            appendLine()
            appendLine("*Resumo Geral*")
            appendLine("• Faturamento: ${CurrencyUtils.formatBrl(summary.totalRevenueCents)}")
            if (summary.pendingOrdersCount > 0 || summary.advancePaidOrdersCount > 0 || summary.partiallyPaidOrdersCount > 0) {
                val partialPaidNote = if (summary.partiallyPaidOrdersCount > 0) ", incl. parciais" else ""
                appendLine("• Recebido: ${CurrencyUtils.formatBrl(summary.paidRevenueCents)} (${summary.paidOrdersCount} pedidos, ${summary.advancePaidOrdersCount} adiant.$partialPaidNote)")
                val partialPendingNote = if (summary.partiallyPaidOrdersCount > 0) {
                    val label = if (summary.partiallyPaidOrdersCount == 1) "parcial" else "parciais"
                    ", ${summary.partiallyPaidOrdersCount} $label"
                } else ""
                appendLine("• Pendente / Parcial: ${CurrencyUtils.formatBrl(summary.pendingRevenueCents)} (${summary.pendingOrdersCount} pedidos$partialPendingNote)")
            }
            appendLine("• Pedidos: ${summary.totalOrdersCount}")
            appendLine("• Lanches vendidos: ${summary.totalLanchesSold}")
            appendLine("• Bebidas vendidas: ${summary.totalBebidasSold}")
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
            appendLine("*Contagem por Bebida Vendida*")
            if (summary.bebidasBreakdown.isEmpty()) {
                appendLine("• Nenhuma bebida vendida")
            } else {
                summary.bebidasBreakdown.forEach { item ->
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
                        "\"${updated.name}\" inativado (aba Inativos)"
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
        paidRevenueCents = 0L,
        pendingRevenueCents = 0L,
        totalOrdersCount = 0,
        paidOrdersCount = 0,
        pendingOrdersCount = 0,
        partiallyPaidOrdersCount = 0,
        advancePaidOrdersCount = 0,
        totalLanchesSold = 0,
        totalAddonsSold = 0,
        lanchesBreakdown = emptyList(),
        addonsBreakdown = emptyList(),
        orders = emptyList()
    )

    companion object {
        fun factory(
            repository: CaixaRepository,
            appUpdater: AppUpdater? = null
        ): ViewModelProvider.Factory {
            return object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    if (modelClass.isAssignableFrom(CaixaViewModel::class.java)) {
                        return CaixaViewModel(repository, appUpdater) as T
                    }
                    throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
                }
            }
        }
    }
}
