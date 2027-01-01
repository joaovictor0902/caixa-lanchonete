package com.lanchonete.caixa.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddCircle
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lanchonete.caixa.model.CartLineItem
import com.lanchonete.caixa.model.CurrencyUtils
import com.lanchonete.caixa.model.DraftPayment
import com.lanchonete.caixa.model.ItemCategory
import com.lanchonete.caixa.model.MenuItem
import com.lanchonete.caixa.model.SaleOrderWithLines
import com.lanchonete.caixa.ui.theme.CaixaColors
import java.text.Normalizer
import java.util.Locale

private val SEARCH_LOCALE = Locale.forLanguageTag("pt-BR")
private val DIACRITICS_REGEX = "\\p{Mn}+".toRegex()

private fun normalizeSearch(input: String): String {
    return Normalizer.normalize(input, Normalizer.Form.NFD)
        .replace(DIACRITICS_REGEX, "")
        .lowercase(SEARCH_LOCALE)
        .trim()
}

private fun filterLanches(lanches: List<MenuItem>, rawQuery: String): List<MenuItem> {
    val query = normalizeSearch(rawQuery)
    if (query.isEmpty()) return lanches

    val strippedQueryNum = query.trimStart('0').ifEmpty { if (query.all { it == '0' }) "0" else "" }
    val isNumericQuery = query.all { it.isDigit() }

    return lanches
        .mapNotNull { item ->
            val normCode = normalizeSearch(item.code)
            val strippedCode = normCode.trimStart('0').ifEmpty { if (normCode.all { it == '0' }) "0" else "" }
            val normName = normalizeSearch(item.name)
            val normDesc = normalizeSearch(item.description)

            val rank = when {
                normCode == query || (isNumericQuery && strippedCode == strippedQueryNum) -> 0
                normCode.startsWith(query) || normCode.contains(query) -> 1
                normName.startsWith(query) -> 2
                normName.contains(query) -> 3
                normDesc.contains(query) -> 4
                else -> return@mapNotNull null
            }
            rank to item
        }
        .sortedWith(compareBy({ it.first }, { it.second.sortOrder }, { it.second.code }))
        .map { it.second }
}

private fun formatCentsPlain(cents: Long): String {
    val reais = cents / 100
    val rem = cents % 100
    return if (rem == 0L) "$reais,00" else String.format(SEARCH_LOCALE, "%d,%02d", reais, rem)
}

@Composable
fun PosScreen(
    viewModel: CaixaViewModel,
    onEditOrderSaved: () -> Unit = {}
) {
    val activeLanches by viewModel.activeLanches.collectAsStateWithLifecycle()
    val activeBebidas by viewModel.activeBebidas.collectAsStateWithLifecycle()
    val activeAddons by viewModel.activeAddons.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val cartItems by viewModel.cartItems.collectAsStateWithLifecycle()
    val cartTotalCents by viewModel.cartTotalCents.collectAsStateWithLifecycle()
    val cartOnlyLanchesCount by viewModel.cartOnlyLanchesCount.collectAsStateWithLifecycle()
    val cartBebidasCount by viewModel.cartBebidasCount.collectAsStateWithLifecycle()
    val isSavingSale by viewModel.isSavingSale.collectAsStateWithLifecycle()
    val isAdvancePaidDraft by viewModel.isAdvancePaidDraft.collectAsStateWithLifecycle()
    val advancePaymentMethodDraft by viewModel.advancePaymentMethodDraft.collectAsStateWithLifecycle()
    val orderNameDraft by viewModel.orderNameDraft.collectAsStateWithLifecycle()
    val editingOrder by viewModel.editingOrder.collectAsStateWithLifecycle()
    val updateState by viewModel.updateUiState.collectAsStateWithLifecycle()

    val focusManager = LocalFocusManager.current
    var selectedCategoryFilter by remember { mutableStateOf(0) } // 0 = Lanches, 1 = Bebidas, 2 = Todos
    var isComandaExpanded by remember { mutableStateOf(false) }
    var targetQuickAddonLineId by remember { mutableStateOf<String?>(null) }
    var addonSheetLineId by remember { mutableStateOf<String?>(null) }
    var lancheIdToRemoveChoice by remember { mutableStateOf<Long?>(null) }
    var showCheckoutSheet by remember { mutableStateOf(false) }
    var checkoutStartInSplitMode by remember { mutableStateOf(false) }
    var showClearConfirm by remember { mutableStateOf(false) }
    var showOrderNameDialog by remember { mutableStateOf(false) }

    LaunchedEffect(editingOrder?.orderId) {
        if (editingOrder != null) {
            isComandaExpanded = true
        }
    }

    val allSellableItems = remember(activeLanches, activeBebidas) {
        activeLanches + activeBebidas
    }

    val baseListForFilter = remember(selectedCategoryFilter, activeLanches, activeBebidas, allSellableItems, searchQuery) {
        if (searchQuery.isNotBlank()) {
            allSellableItems
        } else {
            when (selectedCategoryFilter) {
                1 -> activeBebidas
                2 -> allSellableItems
                else -> activeLanches
            }
        }
    }

    val filteredLanches = remember(baseListForFilter, searchQuery) {
        filterLanches(baseListForFilter, searchQuery)
    }

    val countInCartByMenuId = remember(cartItems) {
        cartItems.groupBy { it.menuItemId }
            .mapValues { entry -> entry.value.sumOf { it.quantity } }
    }

    val totalAddonsInCart = remember(cartItems) {
        cartItems.sumOf { line -> line.addons.sumOf { it.quantity } * line.quantity }
    }

    LaunchedEffect(cartItems.size) {
        if (cartItems.isEmpty()) {
            isComandaExpanded = false
            targetQuickAddonLineId = null
            addonSheetLineId = null
            lancheIdToRemoveChoice = null
        } else {
            val lancheLines = cartItems.filter { it.category == ItemCategory.LANCHE }
            val stillExists = lancheLines.any { it.lineId == targetQuickAddonLineId }
            if (!stillExists) {
                targetQuickAddonLineId = lancheLines.lastOrNull()?.lineId
            }
        }
    }

    val targetQuickLine = remember(cartItems, targetQuickAddonLineId) {
        val lancheLines = cartItems.filter { it.category == ItemCategory.LANCHE }
        lancheLines.find { it.lineId == targetQuickAddonLineId } ?: lancheLines.lastOrNull()
    }

    val addonSheetLine = remember(cartItems, addonSheetLineId) {
        cartItems.find { it.lineId == addonSheetLineId }
    }

    val linesForRemovalChoice = remember(cartItems, lancheIdToRemoveChoice) {
        val targetId = lancheIdToRemoveChoice ?: return@remember emptyList()
        cartItems.filter { it.menuItemId == targetId }
    }

    LaunchedEffect(lancheIdToRemoveChoice, linesForRemovalChoice.isEmpty()) {
        if (lancheIdToRemoveChoice != null && linesForRemovalChoice.isEmpty()) {
            lancheIdToRemoveChoice = null
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Cabeçalho compacto e barra de busca
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 2.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Wilson Lanches",
                        style = MaterialTheme.typography.titleLarge,
                        color = CaixaColors.BrandRed,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    HeaderUpdateBadge(
                        updateState = updateState,
                        currentVersionName = viewModel.currentVersionName,
                        onCheckUpdates = { viewModel.checkForUpdates(manual = true) },
                        onTriggerUpdate = viewModel::confirmAndDownloadUpdate
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = viewModel::updateSearchQuery,
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = {
                        Text(
                            text = "Buscar lanche, bebida ou número (ex: 15, coca)...",
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = "Buscar",
                            tint = CaixaColors.BrandRed
                        )
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = viewModel::clearSearchQuery) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Limpar busca",
                                    tint = CaixaColors.InkSecondary
                                )
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = CaixaColors.BrandRed,
                        unfocusedBorderColor = CaixaColors.OutlineWarm,
                        focusedContainerColor = CaixaColors.AppBackground,
                        unfocusedContainerColor = CaixaColors.AppBackground
                    )
                )

                Spacer(modifier = Modifier.height(6.dp))

                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val chips = listOf(
                        Triple(0, "Lanches (${activeLanches.size})", CaixaColors.BrandRed),
                        Triple(1, "Bebidas (${activeBebidas.size})", CaixaColors.BrandOrange),
                        Triple(2, "Todos (${allSellableItems.size})", CaixaColors.InkPrimary)
                    )
                    items(chips) { (id, label, color) ->
                        val selected = selectedCategoryFilter == id && searchQuery.isBlank()
                        Surface(
                            onClick = {
                                selectedCategoryFilter = id
                                if (searchQuery.isNotBlank()) viewModel.clearSearchQuery()
                            },
                            shape = RoundedCornerShape(999.dp),
                            color = if (selected) color else CaixaColors.AppBackground,
                            border = BorderStroke(
                                width = 1.dp,
                                color = if (selected) color else CaixaColors.OutlineWarm
                            )
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (selected) Color.White else CaixaColors.InkPrimary,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }
        }

        val activeEdit = editingOrder
        if (activeEdit != null) {
            Surface(
                color = CaixaColors.WarningAmberSoft,
                border = BorderStroke(1.dp, CaixaColors.BrandOrange),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Editando ${activeEdit.displayTitle}",
                            style = MaterialTheme.typography.labelLarge,
                            color = CaixaColors.WarningAmberInk,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val prevStatus = when {
                            activeEdit.isPaid -> "Pago (${activeEdit.paymentMethod})"
                            activeEdit.isPartiallyPaid -> "Parcial (Pago ${CurrencyUtils.formatBrl(activeEdit.effectivePaidCents)})"
                            else -> "Pendente"
                        }
                        Text(
                            text = "Anterior: ${CurrencyUtils.formatBrl(activeEdit.totalCents)} • $prevStatus",
                            style = MaterialTheme.typography.labelSmall,
                            color = CaixaColors.WarningAmberInk,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    TextButton(
                        onClick = {
                            viewModel.cancelEditingOrder()
                            isComandaExpanded = false
                        },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "Cancelar",
                            color = CaixaColors.DangerRed,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
        }

        // Lista de produtos ativos (SEM fotos)
        Box(modifier = Modifier.weight(1f)) {
            if (filteredLanches.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = CaixaColors.OutlineStrong,
                        modifier = Modifier.size(48.dp)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = if (searchQuery.isBlank()) {
                            "Nenhum lanche ativo no cardápio"
                        } else {
                            "Nenhum lanche encontrado para \"$searchQuery\""
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = CaixaColors.InkSecondary
                    )
                    if (searchQuery.isNotBlank()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedButton(onClick = viewModel::clearSearchQuery) {
                            Text("Limpar busca")
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(
                        items = filteredLanches,
                        key = { it.id }
                    ) { lanche ->
                        val qtyInCart = countInCartByMenuId[lanche.id] ?: 0
                        LancheCard(
                            item = lanche,
                            quantityInCart = qtyInCart,
                            onClick = {
                                viewModel.addLanche(lanche)
                                targetQuickAddonLineId = null
                            },
                            onIncrement = {
                                viewModel.addLanche(lanche)
                                targetQuickAddonLineId = null
                            },
                            onDecrement = {
                                val matchingLines = cartItems.filter { it.menuItemId == lanche.id }
                                when {
                                    matchingLines.isEmpty() -> Unit
                                    matchingLines.size == 1 -> {
                                        viewModel.decrementLineQuantity(matchingLines.first().lineId)
                                    }
                                    matchingLines.all { it.addons.isEmpty() } -> {
                                        viewModel.decrementLineQuantity(matchingLines.last().lineId)
                                    }
                                    else -> {
                                        lancheIdToRemoveChoice = lanche.id
                                    }
                                }
                            }
                        )
                    }
                }
            }
        }

        // Faixa rápida de adicionais 1-toque (X Bacon + Ovo em 2 toques!)
        AnimatedVisibility(
            visible = cartItems.isNotEmpty() && activeAddons.isNotEmpty() && targetQuickLine != null,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            val line = targetQuickLine
            if (line != null) {
                Surface(
                    color = CaixaColors.SurfaceWarm,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp, bottom = 6.dp)
                    ) {
                        HorizontalDivider(color = CaixaColors.OutlineWarm, thickness = 1.dp)
                        Spacer(modifier = Modifier.height(5.dp))
                        val lineTitle = if (line.code.isNotBlank()) "${line.code} - ${line.name}" else line.name
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Adicional em $lineTitle:",
                                style = MaterialTheme.typography.labelMedium,
                                color = CaixaColors.BrandRedDark,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Surface(
                                onClick = { viewModel.removeLine(line.lineId) },
                                shape = RoundedCornerShape(999.dp),
                                color = CaixaColors.DangerSoft,
                                border = BorderStroke(1.dp, CaixaColors.DangerRed.copy(alpha = 0.35f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = null,
                                        tint = CaixaColors.DangerRed,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = "Remover",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = CaixaColors.DangerRed,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(
                                items = activeAddons,
                                key = { it.id }
                            ) { addon ->
                                val alreadyCount = line.addons.find { it.menuItemId == addon.id }?.quantity ?: 0
                                Surface(
                                    onClick = { viewModel.addAddonToLine(line.lineId, addon) },
                                    shape = RoundedCornerShape(999.dp),
                                    color = if (alreadyCount > 0) CaixaColors.BrandOrange else Color.White,
                                    border = BorderStroke(
                                        width = 1.dp,
                                        color = if (alreadyCount > 0) CaixaColors.BrandOrange else CaixaColors.OutlineStrong
                                    )
                                ) {
                                    Text(
                                        text = buildString {
                                            if (alreadyCount > 0) append("${alreadyCount}x ")
                                            else append("+ ")
                                            append(addon.name)
                                            append(" • ")
                                            append(CurrencyUtils.formatBrl(addon.priceCents))
                                        },
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = if (alreadyCount > 0) Color.White else CaixaColors.InkPrimary,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Painel expansível da comanda + Barra fixa inferior
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 10.dp
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                HorizontalDivider(color = CaixaColors.OutlineWarm, thickness = 1.dp)

                if (cartItems.isNotEmpty()) {
                    // Cabeçalho para expandir/recolher comanda
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { isComandaExpanded = !isComandaExpanded }
                            .background(CaixaColors.AppBackground)
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = if (isComandaExpanded) Icons.Rounded.ExpandMore else Icons.Rounded.ExpandLess,
                                contentDescription = if (isComandaExpanded) "Recolher comanda" else "Expandir comanda",
                                tint = CaixaColors.BrandRed
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            val previewText = if (!isComandaExpanded) {
                                buildOrderPreview(cartItems)
                            } else {
                                "Comanda atual (${cartItems.size} ${if (cartItems.size == 1) "item" else "itens"})"
                            }
                            Column {
                                Text(
                                    text = if (isComandaExpanded) "Comanda detalhada" else "Ver comanda",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = CaixaColors.InkPrimary
                                )
                                Text(
                                    text = previewText,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = CaixaColors.InkSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            val hasOrderName = orderNameDraft.isNotBlank()
                            Surface(
                                onClick = { showOrderNameDialog = true },
                                shape = RoundedCornerShape(999.dp),
                                color = if (hasOrderName) CaixaColors.BrandOrangeSoft else CaixaColors.SurfaceWarmStrong,
                                border = BorderStroke(
                                    width = 1.dp,
                                    color = if (hasOrderName) CaixaColors.BrandOrange else CaixaColors.OutlineStrong
                                )
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Person,
                                        contentDescription = "Nome do pedido",
                                        tint = if (hasOrderName) CaixaColors.BrandOrange else CaixaColors.InkSecondary,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = if (hasOrderName) orderNameDraft.trim() else "+ Nome",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (hasOrderName) CaixaColors.BrandOrange else CaixaColors.InkPrimary,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.heightIn(max = 20.dp)
                                    )
                                }
                            }
                            TextButton(
                                onClick = { showClearConfirm = true },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = "Limpar",
                                    color = CaixaColors.DangerRed,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    AnimatedVisibility(
                        visible = isComandaExpanded,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 260.dp)
                                .background(CaixaColors.AppBackground),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(
                                items = cartItems,
                                key = { it.lineId }
                            ) { line ->
                                CartLineCard(
                                    line = line,
                                    isSelectedForQuickAddon = line.lineId == targetQuickLine?.lineId,
                                    onSelectForQuickAddon = { targetQuickAddonLineId = line.lineId },
                                    onIncrement = { viewModel.incrementLineQuantity(line.lineId) },
                                    onDecrement = { viewModel.decrementLineQuantity(line.lineId) },
                                    onRemove = { viewModel.removeLine(line.lineId) },
                                    onOpenAddonPicker = {
                                        targetQuickAddonLineId = line.lineId
                                        addonSheetLineId = line.lineId
                                    },
                                    onDecrementAddon = { addonId ->
                                        viewModel.decrementAddonFromLine(line.lineId, addonId)
                                    },
                                    onRemoveAddon = { addonId ->
                                        viewModel.removeAddonFromLine(line.lineId, addonId)
                                    }
                                )
                            }
                        }
                    }

                    HorizontalDivider(color = CaixaColors.OutlineWarm, thickness = 1.dp)

                    // Faixa compacta de pagamento adiantado
                    AdvancePaymentDraftStrip(
                        isAdvancePaid = isAdvancePaidDraft,
                        selectedMethod = advancePaymentMethodDraft,
                        onMarkPaid = { viewModel.setAdvancePaidDraft(true) },
                        onUnmarkPaid = { viewModel.setAdvancePaidDraft(false) },
                        onSelectMethod = viewModel::setAdvancePaymentMethodDraft
                    )

                    HorizontalDivider(color = CaixaColors.OutlineWarm, thickness = 1.dp)
                }

                // Barra fixa inferior de total e botões Dividir / Finalizar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    if (cartItems.isEmpty()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ShoppingBag,
                                contentDescription = null,
                                tint = CaixaColors.OutlineStrong,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (editingOrder != null) {
                                    "Adicione ao menos 1 item ou cancele a edição"
                                } else {
                                    "Toque em um lanche para iniciar"
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = CaixaColors.InkSecondary
                            )
                        }
                        Text(
                            text = "R$ 0,00",
                            style = MaterialTheme.typography.titleLarge,
                            color = CaixaColors.InkSecondary,
                            fontWeight = FontWeight.ExtraBold
                        )
                    } else {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clickable { isComandaExpanded = !isComandaExpanded }
                        ) {
                            val parts = buildList {
                                if (cartOnlyLanchesCount > 0) {
                                    add("$cartOnlyLanchesCount ${if (cartOnlyLanchesCount == 1) "lanche" else "lanches"}")
                                }
                                if (cartBebidasCount > 0) {
                                    add("$cartBebidasCount ${if (cartBebidasCount == 1) "bebida" else "bebidas"}")
                                }
                                if (totalAddonsInCart > 0) {
                                    add("$totalAddonsInCart adic.")
                                }
                            }
                            Text(
                                text = parts.joinToString(" • ").ifEmpty { "Comanda atual" },
                                style = MaterialTheme.typography.labelMedium,
                                color = CaixaColors.InkSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = CurrencyUtils.formatBrl(cartTotalCents),
                                fontSize = 21.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = CaixaColors.InkPrimary,
                                lineHeight = 24.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        OutlinedButton(
                            onClick = {
                                checkoutStartInSplitMode = true
                                showCheckoutSheet = true
                            },
                            border = BorderStroke(1.5.dp, CaixaColors.BrandOrange),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = CaixaColors.BrandOrange
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.height(50.dp),
                            contentPadding = PaddingValues(horizontal = 11.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Group,
                                contentDescription = null,
                                tint = CaixaColors.BrandOrange,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Dividir",
                                style = MaterialTheme.typography.titleSmall,
                                color = CaixaColors.BrandOrange,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = {
                                checkoutStartInSplitMode = false
                                showCheckoutSheet = true
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CaixaColors.CashGreen,
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.height(50.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (editingOrder != null) "Salvar" else "Finalizar",
                                style = MaterialTheme.typography.titleSmall,
                                color = Color.White,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }

    // Sheet de seleção de adicionais para uma linha específica
    if (addonSheetLine != null) {
        AddonPickerSheet(
            line = addonSheetLine,
            activeAddons = activeAddons,
            onDismiss = { addonSheetLineId = null },
            onAddAddon = { addon -> viewModel.addAddonToLine(addonSheetLine.lineId, addon) },
            onDecrementAddon = { addonId -> viewModel.decrementAddonFromLine(addonSheetLine.lineId, addonId) }
        )
    }

    // Diálogo para escolher qual lanche remover quando há linhas com adicionais diferentes
    if (lancheIdToRemoveChoice != null && linesForRemovalChoice.isNotEmpty()) {
        RemoveLineChoiceDialog(
            lancheName = linesForRemovalChoice.first().name,
            lines = linesForRemovalChoice,
            onDismiss = { lancheIdToRemoveChoice = null },
            onDecrementLine = { lineId ->
                viewModel.decrementLineQuantity(lineId)
                lancheIdToRemoveChoice = null
            },
            onRemoveWholeLine = { lineId ->
                viewModel.removeLine(lineId)
                lancheIdToRemoveChoice = null
            }
        )
    }

    // Sheet de finalização da venda e cálculo de troco
    if (showCheckoutSheet && cartItems.isNotEmpty()) {
        val activeEditSnapshot = editingOrder
        CheckoutSheet(
            cartItems = cartItems,
            totalCents = cartTotalCents,
            isSaving = isSavingSale,
            initialIsAdvancePaid = isAdvancePaidDraft,
            initialAdvancePaymentMethod = advancePaymentMethodDraft,
            initialStartInSplitMode = checkoutStartInSplitMode,
            orderName = orderNameDraft,
            onOrderNameChange = viewModel::updateOrderNameDraft,
            editingOrder = activeEditSnapshot,
            onDismiss = {
                if (!isSavingSale) {
                    showCheckoutSheet = false
                    checkoutStartInSplitMode = false
                }
            },
            onConfirmSale = { paymentMethod, isPaid, isAdvancePayment ->
                val wasEditing = activeEditSnapshot != null
                viewModel.finalizeSale(
                    paymentMethod = paymentMethod,
                    isPaid = isPaid,
                    isAdvancePayment = isAdvancePayment,
                    customerName = orderNameDraft
                ) {
                    showCheckoutSheet = false
                    checkoutStartInSplitMode = false
                    isComandaExpanded = false
                    if (wasEditing) {
                        onEditOrderSaved()
                    }
                }
            },
            onConfirmSplitSale = { payments, isAdvancePayment ->
                val wasEditing = activeEditSnapshot != null
                viewModel.finalizeSale(
                    paymentMethod = "Dividido",
                    isPaid = false,
                    isAdvancePayment = isAdvancePayment,
                    initialPayments = payments,
                    customerName = orderNameDraft
                ) {
                    showCheckoutSheet = false
                    checkoutStartInSplitMode = false
                    isComandaExpanded = false
                    if (wasEditing) {
                        onEditOrderSaved()
                    }
                }
            }
        )
    }

    if (showOrderNameDialog) {
        var draftText by remember(showOrderNameDialog, orderNameDraft) {
            mutableStateOf(orderNameDraft)
        }
        AlertDialog(
            onDismissRequest = { showOrderNameDialog = false },
            title = {
                Text(
                    text = "Nome do pedido (opcional)",
                    fontWeight = FontWeight.ExtraBold
                )
            },
            text = {
                OutlinedTextField(
                    value = draftText,
                    onValueChange = { draftText = it.replace('\n', ' ').replace('\r', ' ').take(60) },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Identificação do pedido") },
                    placeholder = { Text("Ex: família, João, Mesa 2") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    trailingIcon = {
                        if (draftText.isNotEmpty()) {
                            IconButton(onClick = { draftText = "" }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Limpar nome")
                            }
                        }
                    },
                    shape = RoundedCornerShape(12.dp)
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.updateOrderNameDraft(draftText)
                        showOrderNameDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CaixaColors.CashGreen)
                ) {
                    Text("Salvar", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (orderNameDraft.isNotBlank()) {
                        TextButton(
                            onClick = {
                                viewModel.updateOrderNameDraft("")
                                showOrderNameDialog = false
                            }
                        ) {
                            Text("Limpar nome", color = CaixaColors.DangerRed)
                        }
                    }
                    TextButton(onClick = { showOrderNameDialog = false }) {
                        Text("Cancelar")
                    }
                }
            }
        )
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            title = { Text("Limpar pedido atual?") },
            text = {
                Text("Todos os itens e adicionais desta comanda (${CurrencyUtils.formatBrl(cartTotalCents)}) serão removidos.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.clearCart()
                        showClearConfirm = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CaixaColors.DangerRed)
                ) {
                    Text("Limpar pedido", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirm = false }) {
                    Text("Cancelar")
                }
            }
        )
    }
}

private fun buildOrderPreview(items: List<CartLineItem>): String {
    if (items.isEmpty()) return ""
    val first = items.first()
    val addonSummary = if (first.addons.isNotEmpty()) {
        " + " + first.addons.joinToString(", ") { it.name }
    } else ""
    val base = "${first.code.ifBlank { "" }}${if (first.code.isNotBlank()) " " else ""}${first.name}$addonSummary"
    return if (items.size == 1) base else "$base (+${items.size - 1} ${if (items.size - 1 == 1) "item" else "itens"})"
}

@Composable
private fun HeaderUpdateBadge(
    updateState: UpdateUiState,
    currentVersionName: String,
    onCheckUpdates: () -> Unit,
    onTriggerUpdate: () -> Unit
) {
    when (updateState) {
        is UpdateUiState.Available -> {
            Surface(
                onClick = onTriggerUpdate,
                color = CaixaColors.CashGreen,
                shape = RoundedCornerShape(999.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SystemUpdate,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "Atualizar v${updateState.info.versionName}",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1
                    )
                }
            }
        }

        UpdateUiState.Checking -> {
            Surface(
                color = CaixaColors.SurfaceWarm,
                shape = RoundedCornerShape(999.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(12.dp),
                        strokeWidth = 1.8.dp,
                        color = CaixaColors.BrandRed
                    )
                    Text(
                        text = "Verificando...",
                        style = MaterialTheme.typography.labelMedium,
                        color = CaixaColors.InkSecondary,
                        maxLines = 1
                    )
                }
            }
        }

        else -> {
            Surface(
                onClick = onCheckUpdates,
                color = CaixaColors.SurfaceWarm,
                border = BorderStroke(1.dp, CaixaColors.OutlineWarm),
                shape = RoundedCornerShape(999.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = null,
                        tint = CaixaColors.InkSecondary,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = "v$currentVersionName • Atualizar",
                        style = MaterialTheme.typography.labelMedium,
                        color = CaixaColors.InkSecondary,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun AdvancePaymentDraftStrip(
    isAdvancePaid: Boolean,
    selectedMethod: String,
    onMarkPaid: () -> Unit,
    onUnmarkPaid: () -> Unit,
    onSelectMethod: (String) -> Unit
) {
    if (!isAdvancePaid) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface)
                .padding(horizontal = 12.dp, vertical = 6.dp)
        ) {
            OutlinedButton(
                onClick = onMarkPaid,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, CaixaColors.CashGreen),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(36.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircleOutline,
                    contentDescription = null,
                    tint = CaixaColors.CashGreenDark,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Marcar como Pago (Adiantado)",
                    style = MaterialTheme.typography.labelMedium,
                    color = CaixaColors.CashGreenDark,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    } else {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(CaixaColors.CashGreenSoft)
                .padding(horizontal = 12.dp, vertical = 7.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "✓ PAGO ADIANTADO",
                    style = MaterialTheme.typography.labelMedium,
                    color = CaixaColors.CashGreenDark,
                    fontWeight = FontWeight.ExtraBold
                )
                TextButton(
                    onClick = onUnmarkPaid,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                    modifier = Modifier.height(26.dp)
                ) {
                    Text(
                        text = "Desmarcar",
                        style = MaterialTheme.typography.labelSmall,
                        color = CaixaColors.DangerRed,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf("PIX", "Dinheiro", "Cartão").forEach { method ->
                    val selected = selectedMethod.equals(method, ignoreCase = true)
                    Surface(
                        onClick = { onSelectMethod(method) },
                        shape = RoundedCornerShape(999.dp),
                        color = if (selected) CaixaColors.CashGreen else Color.White,
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (selected) CaixaColors.CashGreenDark else CaixaColors.CashGreen.copy(alpha = 0.45f)
                        ),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(vertical = 5.dp)
                        ) {
                            Text(
                                text = method,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) Color.White else CaixaColors.CashGreenDark,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RemoveLineChoiceDialog(
    lancheName: String,
    lines: List<CartLineItem>,
    onDismiss: () -> Unit,
    onDecrementLine: (String) -> Unit,
    onRemoveWholeLine: (String) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Remover qual $lancheName?",
                fontWeight = FontWeight.ExtraBold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 320.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                lines.forEach { line ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = CaixaColors.AppBackground,
                        border = BorderStroke(1.dp, CaixaColors.OutlineWarm),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (line.quantity > 1) "${line.quantity}x ${line.name}" else line.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = CaixaColors.InkPrimary,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (line.addons.isNotEmpty()) {
                                        "+ " + line.addons.joinToString(", ") { "${it.quantity}x ${it.name}" }
                                    } else {
                                        "Sem adicionais"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (line.addons.isNotEmpty()) CaixaColors.BrandOrange else CaixaColors.InkSecondary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = CurrencyUtils.formatBrl(line.lineTotalCents),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = CaixaColors.CashGreen,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                            if (line.quantity > 1) {
                                IconButton(
                                    onClick = { onRemoveWholeLine(line.lineId) },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = "Remover linha inteira",
                                        tint = CaixaColors.DangerRed,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            Button(
                                onClick = { onDecrementLine(line.lineId) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = CaixaColors.DangerRed,
                                    contentColor = Color.White
                                ),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                modifier = Modifier.height(34.dp)
                            ) {
                                Text(
                                    text = if (line.quantity > 1) "Remover 1" else "Remover",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        }
    )
}

@Composable
private fun LancheCard(
    item: MenuItem,
    quantityInCart: Int,
    onClick: () -> Unit,
    onIncrement: () -> Unit,
    onDecrement: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (quantityInCart > 0) 1.5.dp else 1.dp,
            color = if (quantityInCart > 0) CaixaColors.BrandRed else CaixaColors.OutlineWarm
        ),
        shadowElevation = if (quantityInCart > 0) 2.dp else 1.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Badge âmbar com código (SEM foto)
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(CaixaColors.CodeBadgeAmber),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = item.code.ifBlank { "—" },
                    fontSize = 17.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = CaixaColors.CodeBadgeText
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = item.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = CaixaColors.InkPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (quantityInCart > 0) {
                        Surface(
                            color = CaixaColors.BrandRed,
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Text(
                                text = "${quantityInCart}x",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                if (item.description.isNotBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = item.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = CaixaColors.InkSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.width(10.dp))

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = CurrencyUtils.formatBrl(item.priceCents),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = CaixaColors.CashGreen
                )
                Spacer(modifier = Modifier.height(4.dp))
                if (quantityInCart > 0) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            onClick = onDecrement,
                            shape = CircleShape,
                            color = CaixaColors.DangerSoft,
                            modifier = Modifier.size(30.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Remove,
                                    contentDescription = "Remover ${item.name}",
                                    tint = CaixaColors.DangerRed,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                        }
                        Text(
                            text = quantityInCart.toString(),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = CaixaColors.InkPrimary
                        )
                        Surface(
                            onClick = onIncrement,
                            shape = CircleShape,
                            color = CaixaColors.CashGreenSoft,
                            modifier = Modifier.size(30.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = "Adicionar ${item.name}",
                                    tint = CaixaColors.CashGreenDark,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                        }
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(CaixaColors.CashGreenSoft),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "Adicionar ${item.name}",
                            tint = CaixaColors.CashGreenDark,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CartLineCard(
    line: CartLineItem,
    isSelectedForQuickAddon: Boolean,
    onSelectForQuickAddon: () -> Unit,
    onIncrement: () -> Unit,
    onDecrement: () -> Unit,
    onRemove: () -> Unit,
    onOpenAddonPicker: () -> Unit,
    onDecrementAddon: (Long) -> Unit,
    onRemoveAddon: (Long) -> Unit
) {
    Surface(
        onClick = onSelectForQuickAddon,
        shape = RoundedCornerShape(12.dp),
        color = Color.White,
        border = BorderStroke(
            width = if (isSelectedForQuickAddon) 1.5.dp else 1.dp,
            color = if (isSelectedForQuickAddon) CaixaColors.BrandOrange else CaixaColors.OutlineWarm
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp)
        ) {
            // Linha principal do lanche com valor base separado
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (line.code.isNotBlank()) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(CaixaColors.CodeBadgeAmber)
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = line.code,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = CaixaColors.CodeBadgeText
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = line.name,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = CaixaColors.InkPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (line.quantity > 1) {
                        Text(
                            text = "${line.quantity}x ${CurrencyUtils.formatBrl(line.basePriceCents)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = CaixaColors.InkSecondary
                        )
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = CurrencyUtils.formatBrl(line.basePriceCents * line.quantity),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = CaixaColors.InkPrimary
                )
                IconButton(
                    onClick = onRemove,
                    modifier = Modifier.size(30.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Remover ${line.name}",
                        tint = CaixaColors.DangerRed,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            // Cada adicional listado separadamente abaixo do lanche
            if (line.addons.isNotEmpty()) {
                Spacer(modifier = Modifier.height(4.dp))
                line.addons.forEach { addon ->
                    val totalAddonQty = addon.quantity * line.quantity
                    val totalAddonCents = addon.subtotalCents * line.quantity
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 8.dp, top = 2.dp, bottom = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (line.quantity > 1) {
                                "+ ${totalAddonQty}x Adicional ${addon.name} (${addon.quantity}/lanche)"
                            } else {
                                "+ ${addon.quantity}x Adicional ${addon.name}"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = CaixaColors.BrandOrange,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = CurrencyUtils.formatBrl(totalAddonCents),
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold,
                            color = CaixaColors.InkPrimary
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.Rounded.Remove,
                            contentDescription = "Diminuir ${addon.name}",
                            tint = CaixaColors.InkSecondary,
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(CaixaColors.SurfaceWarm)
                                .clickable { onDecrementAddon(addon.menuItemId) }
                                .padding(3.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Remover ${addon.name}",
                            tint = CaixaColors.DangerRed,
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(CaixaColors.DangerSoft)
                                .clickable { onRemoveAddon(addon.menuItemId) }
                                .padding(3.dp)
                        )
                    }
                }
            }

            // Subtotal da linha quando há adicional ou qtd > 1
            if (line.addons.isNotEmpty() || line.quantity > 1) {
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Subtotal:",
                        style = MaterialTheme.typography.labelMedium,
                        color = CaixaColors.InkSecondary
                    )
                    Text(
                        text = CurrencyUtils.formatBrl(line.lineTotalCents),
                        style = MaterialTheme.typography.labelLarge,
                        color = CaixaColors.CashGreen,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Controles: + Adicional (apenas para lanches) e Stepper de quantidade
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                if (line.category == ItemCategory.LANCHE) {
                    OutlinedButton(
                        onClick = onOpenAddonPicker,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, CaixaColors.BrandOrange),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier.height(34.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AddCircle,
                            contentDescription = null,
                            tint = CaixaColors.BrandOrange,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "+ Adicional",
                            style = MaterialTheme.typography.labelMedium,
                            color = CaixaColors.BrandOrange,
                            fontWeight = FontWeight.Bold
                        )
                    }
                } else {
                    Text(
                        text = "Bebida",
                        style = MaterialTheme.typography.labelMedium,
                        color = CaixaColors.InkSecondary,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                QuantityStepper(
                    quantity = line.quantity,
                    onDecrement = onDecrement,
                    onIncrement = onIncrement
                )
            }
        }
    }
}

@Composable
private fun QuantityStepper(
    quantity: Int,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Surface(
            onClick = onDecrement,
            shape = RoundedCornerShape(8.dp),
            color = CaixaColors.SurfaceWarm,
            modifier = Modifier.size(34.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Rounded.Remove,
                    contentDescription = "Diminuir",
                    tint = CaixaColors.InkPrimary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        Text(
            text = quantity.toString(),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold,
            color = CaixaColors.InkPrimary,
            modifier = Modifier.padding(horizontal = 6.dp)
        )
        Surface(
            onClick = onIncrement,
            shape = RoundedCornerShape(8.dp),
            color = CaixaColors.BrandRed,
            modifier = Modifier.size(34.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = "Aumentar",
                    tint = Color.White,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddonPickerSheet(
    line: CartLineItem,
    activeAddons: List<MenuItem>,
    onDismiss: () -> Unit,
    onAddAddon: (MenuItem) -> Unit,
    onDecrementAddon: (Long) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .padding(horizontal = 16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Adicionais",
                        style = MaterialTheme.typography.titleLarge
                    )
                    val title = if (line.code.isNotBlank()) "${line.code} - ${line.name}" else line.name
                    Text(
                        text = title,
                        style = MaterialTheme.typography.bodyMedium,
                        color = CaixaColors.InkSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Surface(
                    color = CaixaColors.CashGreenSoft,
                    shape = RoundedCornerShape(999.dp)
                ) {
                    Text(
                        text = CurrencyUtils.formatBrl(line.lineTotalCents),
                        style = MaterialTheme.typography.labelLarge,
                        color = CaixaColors.CashGreenDark,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = CaixaColors.OutlineWarm)

            if (activeAddons.isEmpty()) {
                Text(
                    text = "Nenhum adicional ativo no cardápio.",
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(vertical = 24.dp)
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 380.dp),
                    contentPadding = PaddingValues(vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(
                        items = activeAddons,
                        key = { it.id }
                    ) { addon ->
                        val qty = line.addons.find { it.menuItemId == addon.id }?.quantity ?: 0
                        Surface(
                            onClick = { onAddAddon(addon) },
                            shape = RoundedCornerShape(12.dp),
                            color = if (qty > 0) CaixaColors.BrandOrangeSoft else CaixaColors.AppBackground,
                            border = BorderStroke(
                                width = 1.dp,
                                color = if (qty > 0) CaixaColors.BrandOrange else CaixaColors.OutlineWarm
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = addon.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "${CurrencyUtils.formatBrl(addon.priceCents)} cada",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = CaixaColors.CashGreen,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                QuantityStepper(
                                    quantity = qty,
                                    onDecrement = { if (qty > 0) onDecrementAddon(addon.id) },
                                    onIncrement = { onAddAddon(addon) }
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = CaixaColors.CashGreen),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                Text(
                    text = "Pronto",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
            Spacer(modifier = Modifier.navigationBarsPadding())
        }
    }
}

private enum class PaymentOption(
    val label: String,
    val icon: ImageVector
) {
    DINHEIRO("Dinheiro", Icons.Rounded.Payments),
    PIX("PIX", Icons.Rounded.QrCode2),
    CARTAO("Cartão", Icons.Rounded.CreditCard)
}

private enum class CheckoutPaymentStatus(val label: String) {
    PAID_NOW("Pago agora"),
    SPLIT_PARTIAL("Dividir / Parcial"),
    ADVANCE_PAID("Pago adiantado"),
    PENDING("Pendente")
}

private data class SplitBillUnit(
    val unitKey: String,
    val label: String,
    val shortName: String,
    val amountCents: Long
)

private data class SplitDraftEntry(
    val payment: DraftPayment,
    val unitKeys: Set<String>
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CheckoutSheet(
    cartItems: List<CartLineItem>,
    totalCents: Long,
    isSaving: Boolean,
    initialIsAdvancePaid: Boolean,
    initialAdvancePaymentMethod: String,
    initialStartInSplitMode: Boolean = false,
    orderName: String = "",
    onOrderNameChange: (String) -> Unit = {},
    editingOrder: SaleOrderWithLines? = null,
    onDismiss: () -> Unit,
    onConfirmSale: (paymentMethod: String, isPaid: Boolean, isAdvancePayment: Boolean) -> Unit,
    onConfirmSplitSale: (payments: List<DraftPayment>, isAdvancePayment: Boolean) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var paymentStatus by remember {
        mutableStateOf(
            when {
                initialStartInSplitMode -> CheckoutPaymentStatus.SPLIT_PARTIAL
                editingOrder != null && (editingOrder.isPartiallyPaid || editingOrder.payments.size > 1) ->
                    CheckoutPaymentStatus.SPLIT_PARTIAL
                editingOrder != null && !editingOrder.isPaid -> CheckoutPaymentStatus.PENDING
                editingOrder != null && editingOrder.isAdvancePayment -> CheckoutPaymentStatus.ADVANCE_PAID
                editingOrder != null -> CheckoutPaymentStatus.PAID_NOW
                initialIsAdvancePaid -> CheckoutPaymentStatus.ADVANCE_PAID
                else -> CheckoutPaymentStatus.PAID_NOW
            }
        )
    }
    var selectedPayment by remember {
        val methodFromEdit = editingOrder?.let { edit ->
            PaymentOption.entries.find {
                it.label.equals(edit.paymentMethod, ignoreCase = true)
            }
        }
        mutableStateOf(
            when {
                methodFromEdit != null -> methodFromEdit
                initialIsAdvancePaid -> PaymentOption.entries.find {
                    it.label.equals(initialAdvancePaymentMethod, ignoreCase = true)
                } ?: PaymentOption.PIX
                else -> PaymentOption.DINHEIRO
            }
        )
    }
    var receivedText by remember { mutableStateOf("") }

    // Estado para divisão de conta / pagamento parcial
    val splitUnits = remember(cartItems) {
        buildList {
            cartItems.forEach { line ->
                val codePrefix = if (line.code.isNotBlank()) "${line.code} - " else ""
                val addonSummary = if (line.addons.isNotEmpty()) {
                    " + " + line.addons.joinToString(", ") {
                        if (it.quantity > 1) "${it.quantity}x ${it.name}" else it.name
                    }
                } else ""
                for (u in 1..line.quantity) {
                    val unitSuffix = if (line.quantity > 1) " ($u/${line.quantity})" else ""
                    add(
                        SplitBillUnit(
                            unitKey = "${line.lineId}#$u",
                            label = "$codePrefix${line.name}$addonSummary$unitSuffix",
                            shortName = line.name,
                            amountCents = line.unitTotalCents
                        )
                    )
                }
            }
        }
    }
    var splitEntries by remember {
        val initialEntries = editingOrder?.payments?.let { savedPayments ->
            var remainingBudget = totalCents
            buildList {
                savedPayments.forEach { sp ->
                    if (remainingBudget <= 0L || sp.amountCents <= 0L) return@forEach
                    val applied = sp.amountCents.coerceAtMost(remainingBudget)
                    remainingBudget -= applied
                    add(
                        SplitDraftEntry(
                            payment = DraftPayment(
                                amountCents = applied,
                                paymentMethod = sp.paymentMethod,
                                note = sp.note
                            ),
                            unitKeys = emptySet()
                        )
                    )
                }
            }
        } ?: emptyList()
        mutableStateOf(initialEntries)
    }
    var peopleCount by remember { mutableIntStateOf(2) }
    var shareAmountText by remember { mutableStateOf("") }
    var shareNoteText by remember { mutableStateOf("") }
    var shareNoteAutoFilled by remember { mutableStateOf(false) }
    var splitPaymentMethod by remember { mutableStateOf(PaymentOption.PIX) }
    var splitCashReceivedText by remember { mutableStateOf("") }
    var showItemPicker by remember { mutableStateOf(false) }
    var selectedUnitKeys by remember { mutableStateOf<Set<String>>(emptySet()) }

    val paidDraftCents = splitEntries.sumOf { it.payment.amountCents }.coerceIn(0L, totalCents)
    val remainingCents = (totalCents - paidDraftCents).coerceAtLeast(0L)
    val assignedUnitKeys = remember(splitEntries) {
        splitEntries.flatMap { it.unitKeys }.toSet()
    }
    val remainingPeople = (peopleCount - splitEntries.size).coerceAtLeast(1)
    val suggestedShare = CurrencyUtils.nextEqualShareCents(remainingCents, remainingPeople)
    val parsedShareCents = remember(shareAmountText) {
        if (shareAmountText.isBlank()) null else CurrencyUtils.parseBrlToCents(shareAmountText)
    }
    val shareAmountError = when {
        shareAmountText.isBlank() -> null
        parsedShareCents == null -> "Digite um valor válido (ex: 25,00)."
        parsedShareCents <= 0L -> "O valor deve ser maior que zero."
        parsedShareCents > remainingCents ->
            "Valor excede o restante (${CurrencyUtils.formatBrl(remainingCents)})."
        else -> null
    }
    val isShareAmountValid = parsedShareCents != null && parsedShareCents in 1L..remainingCents
    val parsedSplitCashCents = remember(splitCashReceivedText) {
        if (splitCashReceivedText.isBlank()) null else CurrencyUtils.parseBrlToCents(splitCashReceivedText)
    }
    val hasInvalidSplitCash = splitPaymentMethod == PaymentOption.DINHEIRO &&
        splitCashReceivedText.isNotBlank() &&
        parsedSplitCashCents == null
    val isSplitCashInsufficient = splitPaymentMethod == PaymentOption.DINHEIRO &&
        parsedShareCents != null &&
        parsedShareCents in 1L..remainingCents &&
        parsedSplitCashCents != null &&
        parsedSplitCashCents < parsedShareCents
    val splitChangeCents = if (
        splitPaymentMethod == PaymentOption.DINHEIRO &&
        parsedShareCents != null &&
        parsedShareCents in 1L..remainingCents &&
        parsedSplitCashCents != null &&
        parsedSplitCashCents >= parsedShareCents
    ) {
        parsedSplitCashCents - parsedShareCents
    } else null

    val isPending = paymentStatus == CheckoutPaymentStatus.PENDING
    val isSplitMode = paymentStatus == CheckoutPaymentStatus.SPLIT_PARTIAL
    val parsedReceivedCents = remember(receivedText) {
        if (receivedText.isBlank()) null else CurrencyUtils.parseBrlToCents(receivedText)
    }
    val hasInvalidCashInput = !isPending && !isSplitMode &&
        selectedPayment == PaymentOption.DINHEIRO &&
        receivedText.isNotBlank() &&
        parsedReceivedCents == null
    val isCashInsufficient = !isPending && !isSplitMode &&
        selectedPayment == PaymentOption.DINHEIRO &&
        parsedReceivedCents != null &&
        parsedReceivedCents < totalCents
    val changeCents = if (!isPending && !isSplitMode &&
        selectedPayment == PaymentOption.DINHEIRO &&
        parsedReceivedCents != null &&
        parsedReceivedCents >= totalCents
    ) {
        parsedReceivedCents - totalCents
    } else null

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(horizontal = 16.dp)
        ) {
            Text(
                text = when {
                    editingOrder != null -> "Salvar Alterações — ${editingOrder.displayTitle}"
                    isSplitMode -> "Dividir / Pagamento Parcial"
                    else -> "Finalizar Venda"
                },
                style = MaterialTheme.typography.headlineSmall
            )
            Spacer(modifier = Modifier.height(10.dp))

            OutlinedTextField(
                value = orderName,
                onValueChange = { onOrderNameChange(it.replace('\n', ' ').replace('\r', ' ').take(60)) },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Nome do pedido (opcional)") },
                placeholder = { Text("Ex: família, João, Mesa 2") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                trailingIcon = {
                    if (orderName.isNotEmpty()) {
                        IconButton(onClick = { onOrderNameChange("") }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Limpar nome")
                        }
                    }
                },
                shape = RoundedCornerShape(12.dp)
            )
            Spacer(modifier = Modifier.height(10.dp))

            // Resumo detalhado (cada lanche com valor base + adicionais + subtotal)
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = CaixaColors.AppBackground,
                border = BorderStroke(1.dp, CaixaColors.OutlineWarm),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    cartItems.forEachIndexed { index, line ->
                        if (index > 0) {
                            HorizontalDivider(color = CaixaColors.OutlineWarm)
                        }
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                val title = buildString {
                                    if (line.quantity > 1) append("${line.quantity}x ")
                                    if (line.code.isNotBlank()) append("${line.code} - ")
                                    append(line.name)
                                }
                                Text(
                                    text = title,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = CurrencyUtils.formatBrl(line.basePriceCents * line.quantity),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            line.addons.forEach { addon ->
                                val totalAddonQty = addon.quantity * line.quantity
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 10.dp, top = 2.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "+ ${totalAddonQty}x Adicional ${addon.name}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = CaixaColors.BrandOrange,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = CurrencyUtils.formatBrl(addon.subtotalCents * line.quantity),
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Bold,
                                        color = CaixaColors.InkPrimary
                                    )
                                }
                            }
                            if (line.addons.isNotEmpty()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 2.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "Subtotal do item",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = CaixaColors.InkSecondary
                                    )
                                    Text(
                                        text = CurrencyUtils.formatBrl(line.lineTotalCents),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = CaixaColors.CashGreen
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Banner de TOTAL
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = CaixaColors.CashGreenSoft,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "TOTAL",
                        style = MaterialTheme.typography.titleMedium,
                        color = CaixaColors.CashGreenDark,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = CurrencyUtils.formatBrl(totalCents),
                        fontSize = 24.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = CaixaColors.CashGreenDark
                    )
                }
            }

            if (editingOrder != null) {
                val diffCents = totalCents - editingOrder.totalCents
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = CaixaColors.SurfaceWarm,
                    border = BorderStroke(1.dp, CaixaColors.OutlineStrong),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Valor anterior:",
                                style = MaterialTheme.typography.labelMedium,
                                color = CaixaColors.InkSecondary
                            )
                            Text(
                                text = CurrencyUtils.formatBrl(editingOrder.totalCents),
                                style = MaterialTheme.typography.labelLarge,
                                color = CaixaColors.InkPrimary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        if (diffCents > 0L) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Diferença (acréscimo):",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = CaixaColors.BrandOrange,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "+ ${CurrencyUtils.formatBrl(diffCents)}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = CaixaColors.BrandOrange,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                            if (editingOrder.isPaid && paymentStatus != CheckoutPaymentStatus.SPLIT_PARTIAL) {
                                OutlinedButton(
                                    onClick = {
                                        val priorEntries = if (editingOrder.payments.isNotEmpty()) {
                                            editingOrder.payments.map { sp ->
                                                SplitDraftEntry(
                                                    payment = DraftPayment(
                                                        amountCents = sp.amountCents,
                                                        paymentMethod = sp.paymentMethod,
                                                        note = sp.note
                                                    ),
                                                    unitKeys = emptySet()
                                                )
                                            }
                                        } else {
                                            listOf(
                                                SplitDraftEntry(
                                                    payment = DraftPayment(
                                                        amountCents = editingOrder.totalCents,
                                                        paymentMethod = selectedPayment.label,
                                                        note = "Pago anteriormente"
                                                    ),
                                                    unitKeys = emptySet()
                                                )
                                            )
                                        }
                                        splitEntries = priorEntries
                                        paymentStatus = CheckoutPaymentStatus.SPLIT_PARTIAL
                                    },
                                    border = BorderStroke(1.dp, CaixaColors.BrandOrange),
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "Manter ${CurrencyUtils.formatBrl(editingOrder.totalCents)} pagos e deixar ${CurrencyUtils.formatBrl(diffCents)} pendente",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = CaixaColors.BrandOrange,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        } else if (diffCents < 0L) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Diferença (redução):",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = CaixaColors.CashGreenDark,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "- ${CurrencyUtils.formatBrl(-diffCents)}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = CaixaColors.CashGreenDark,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = "Situação do pagamento",
                style = MaterialTheme.typography.titleSmall,
                color = CaixaColors.InkPrimary
            )
            Spacer(modifier = Modifier.height(6.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                val statusRows = listOf(
                    listOf(CheckoutPaymentStatus.PAID_NOW, CheckoutPaymentStatus.SPLIT_PARTIAL),
                    listOf(CheckoutPaymentStatus.ADVANCE_PAID, CheckoutPaymentStatus.PENDING)
                )
                statusRows.forEach { rowStatuses ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowStatuses.forEach { status ->
                            val selected = paymentStatus == status
                            val selectedColor = if (
                                status == CheckoutPaymentStatus.PENDING ||
                                status == CheckoutPaymentStatus.SPLIT_PARTIAL
                            ) {
                                CaixaColors.BrandOrange
                            } else {
                                CaixaColors.CashGreen
                            }
                            Surface(
                                onClick = { paymentStatus = status },
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) selectedColor else CaixaColors.AppBackground,
                                border = BorderStroke(
                                    width = if (selected) 1.5.dp else 1.dp,
                                    color = if (selected) selectedColor else CaixaColors.OutlineStrong
                                ),
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 6.dp, vertical = 10.dp)
                                ) {
                                    Text(
                                        text = status.label,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = if (selected) Color.White else CaixaColors.InkPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            if (isSplitMode) {
                val progress = if (totalCents > 0L) {
                    (paidDraftCents.toFloat() / totalCents.toFloat()).coerceIn(0f, 1f)
                } else 0f

                // Cartão de progresso e pagamentos registrados
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = CaixaColors.AppBackground,
                    border = BorderStroke(1.dp, CaixaColors.OutlineWarm),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(999.dp)),
                            color = if (remainingCents == 0L) CaixaColors.CashGreen else CaixaColors.BrandOrange,
                            trackColor = CaixaColors.OutlineWarm
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Já pago: ${CurrencyUtils.formatBrl(paidDraftCents)}",
                                style = MaterialTheme.typography.labelLarge,
                                color = CaixaColors.CashGreenDark,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = "Falta pagar: ${CurrencyUtils.formatBrl(remainingCents)}",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (remainingCents > 0L) CaixaColors.BrandOrange else CaixaColors.CashGreenDark,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }

                        if (splitEntries.isNotEmpty()) {
                            HorizontalDivider(color = CaixaColors.OutlineWarm)
                            splitEntries.forEachIndexed { index, entry ->
                                val noteLabel = entry.payment.note.ifBlank { "Pessoa ${index + 1}" }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "${index + 1}. $noteLabel • ${entry.payment.paymentMethod}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = CaixaColors.InkPrimary,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = CurrencyUtils.formatBrl(entry.payment.amountCents),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = CaixaColors.CashGreenDark,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                    IconButton(
                                        onClick = {
                                            splitEntries = splitEntries.filterIndexed { i, _ -> i != index }
                                        },
                                        enabled = !isSaving,
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.DeleteOutline,
                                            contentDescription = "Remover pagamento $noteLabel",
                                            tint = CaixaColors.DangerRed,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Seção para registrar a parte da próxima pessoa
                if (remainingCents > 0L) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, CaixaColors.BrandOrange.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Adicionar pagamento (${splitEntries.size + 1}ª parte)",
                                style = MaterialTheme.typography.titleSmall,
                                color = CaixaColors.InkPrimary,
                                fontWeight = FontWeight.ExtraBold
                            )

                            // Calculadora de divisão igual
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = CaixaColors.SurfaceWarm,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column {
                                            Text(
                                                text = "Dividir entre:",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = CaixaColors.InkPrimary,
                                                fontWeight = FontWeight.Bold
                                            )
                                            if (splitEntries.isNotEmpty()) {
                                                val pWord = if (remainingPeople == 1) "pessoa restante" else "pessoas restantes"
                                                Text(
                                                    text = "$remainingPeople $pWord",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = CaixaColors.InkSecondary
                                                )
                                            }
                                        }
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Surface(
                                                onClick = { if (peopleCount > 2) peopleCount -= 1 },
                                                shape = RoundedCornerShape(8.dp),
                                                color = Color.White,
                                                border = BorderStroke(1.dp, CaixaColors.OutlineStrong),
                                                modifier = Modifier.size(30.dp)
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Remove,
                                                        contentDescription = "Diminuir pessoas",
                                                        tint = if (peopleCount > 2) CaixaColors.InkPrimary else CaixaColors.OutlineStrong,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                }
                                            }
                                            Text(
                                                text = "$peopleCount pessoas",
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = CaixaColors.InkPrimary
                                            )
                                            Surface(
                                                onClick = { if (peopleCount < 20) peopleCount += 1 },
                                                shape = RoundedCornerShape(8.dp),
                                                color = CaixaColors.BrandOrange,
                                                modifier = Modifier.size(30.dp)
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Add,
                                                        contentDescription = "Aumentar pessoas",
                                                        tint = Color.White,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    OutlinedButton(
                                        onClick = {
                                            shareAmountText = formatCentsPlain(suggestedShare)
                                            selectedUnitKeys = emptySet()
                                            if (shareNoteAutoFilled) {
                                                shareNoteText = ""
                                                shareNoteAutoFilled = false
                                            }
                                        },
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(1.dp, CaixaColors.BrandOrange),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(36.dp)
                                    ) {
                                        Text(
                                            text = "Usar parte (${CurrencyUtils.formatBrl(suggestedShare)})",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = CaixaColors.BrandOrange,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }

                            // Atalhos: Escolher itens e Restante
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    onClick = { showItemPicker = !showItemPicker },
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (showItemPicker || selectedUnitKeys.isNotEmpty()) {
                                        CaixaColors.BrandOrangeSoft
                                    } else {
                                        CaixaColors.AppBackground
                                    },
                                    border = BorderStroke(
                                        1.dp,
                                        if (showItemPicker || selectedUnitKeys.isNotEmpty()) {
                                            CaixaColors.BrandOrange
                                        } else {
                                            CaixaColors.OutlineStrong
                                        }
                                    ),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 8.dp, vertical = 8.dp),
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = if (selectedUnitKeys.isNotEmpty()) {
                                                "Itens (${selectedUnitKeys.size})"
                                            } else {
                                                "Escolher itens"
                                            },
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (showItemPicker || selectedUnitKeys.isNotEmpty()) {
                                                CaixaColors.BrandOrange
                                            } else {
                                                CaixaColors.InkPrimary
                                            },
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Icon(
                                            imageVector = if (showItemPicker) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                            contentDescription = null,
                                            tint = if (showItemPicker || selectedUnitKeys.isNotEmpty()) {
                                                CaixaColors.BrandOrange
                                            } else {
                                                CaixaColors.InkSecondary
                                            },
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }

                                Surface(
                                    onClick = {
                                        shareAmountText = formatCentsPlain(remainingCents)
                                        selectedUnitKeys = emptySet()
                                        if (shareNoteAutoFilled) {
                                            shareNoteText = ""
                                            shareNoteAutoFilled = false
                                        }
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    color = CaixaColors.CashGreenSoft,
                                    border = BorderStroke(1.dp, CaixaColors.CashGreen.copy(alpha = 0.5f)),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 8.dp, vertical = 8.dp)
                                    ) {
                                        Text(
                                            text = "Restante (${CurrencyUtils.formatBrl(remainingCents)})",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = CaixaColors.CashGreenDark,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }

                            AnimatedVisibility(visible = showItemPicker) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = CaixaColors.AppBackground,
                                    border = BorderStroke(1.dp, CaixaColors.OutlineWarm),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 6.dp, vertical = 4.dp)
                                    ) {
                                        splitUnits.forEachIndexed { idx, unit ->
                                            if (idx > 0) HorizontalDivider(color = CaixaColors.OutlineWarm)
                                            val isAssigned = unit.unitKey in assignedUnitKeys
                                            val isChecked = unit.unitKey in selectedUnitKeys
                                            val toggleUnit: (Boolean) -> Unit = { checked ->
                                                val nextKeys = if (checked) {
                                                    selectedUnitKeys + unit.unitKey
                                                } else {
                                                    selectedUnitKeys - unit.unitKey
                                                }
                                                selectedUnitKeys = nextKeys
                                                val selectedUnits = splitUnits.filter { it.unitKey in nextKeys }
                                                val sumCents = selectedUnits.sumOf { it.amountCents }
                                                shareAmountText = if (sumCents > 0L) formatCentsPlain(sumCents) else ""
                                                if (shareNoteText.isBlank() || shareNoteAutoFilled) {
                                                    shareNoteText = when {
                                                        selectedUnits.isEmpty() -> ""
                                                        selectedUnits.size <= 2 ->
                                                            selectedUnits.joinToString(", ") { it.shortName }
                                                        else -> "${selectedUnits.size} itens"
                                                    }
                                                    shareNoteAutoFilled = selectedUnits.isNotEmpty()
                                                }
                                            }
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clickable(enabled = !isAssigned) { toggleUnit(!isChecked) }
                                                    .padding(vertical = 2.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Checkbox(
                                                    checked = isChecked || isAssigned,
                                                    enabled = !isAssigned,
                                                    onCheckedChange = { if (!isAssigned) toggleUnit(it) },
                                                    colors = CheckboxDefaults.colors(
                                                        checkedColor = CaixaColors.BrandOrange,
                                                        disabledCheckedColor = CaixaColors.CashGreen.copy(alpha = 0.5f)
                                                    ),
                                                    modifier = Modifier.size(34.dp)
                                                )
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text(
                                                    text = unit.label,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = if (isAssigned) CaixaColors.InkSecondary else CaixaColors.InkPrimary,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                if (isAssigned) {
                                                    Surface(
                                                        color = CaixaColors.CashGreenSoft,
                                                        shape = RoundedCornerShape(999.dp)
                                                    ) {
                                                        Text(
                                                            text = "Pago",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = CaixaColors.CashGreenDark,
                                                            fontWeight = FontWeight.Bold,
                                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                                        )
                                                    }
                                                } else {
                                                    Text(
                                                        text = CurrencyUtils.formatBrl(unit.amountCents),
                                                        style = MaterialTheme.typography.labelMedium,
                                                        color = CaixaColors.InkPrimary,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            OutlinedTextField(
                                value = shareAmountText,
                                onValueChange = {
                                    shareAmountText = it
                                    selectedUnitKeys = emptySet()
                                },
                                modifier = Modifier.fillMaxWidth(),
                                label = { Text("Valor desta pessoa (R$)") },
                                placeholder = { Text("Ex: ${formatCentsPlain(suggestedShare)}") },
                                singleLine = true,
                                isError = shareAmountError != null,
                                supportingText = shareAmountError?.let { msg ->
                                    { Text(text = msg, color = CaixaColors.DangerRed) }
                                },
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Decimal,
                                    imeAction = ImeAction.Next
                                ),
                                trailingIcon = {
                                    if (shareAmountText.isNotEmpty()) {
                                        IconButton(onClick = {
                                            shareAmountText = ""
                                            selectedUnitKeys = emptySet()
                                        }) {
                                            Icon(Icons.Rounded.Close, contentDescription = "Limpar valor")
                                        }
                                    }
                                },
                                shape = RoundedCornerShape(12.dp)
                            )

                            OutlinedTextField(
                                value = shareNoteText,
                                onValueChange = {
                                    shareNoteText = it
                                    shareNoteAutoFilled = false
                                },
                                modifier = Modifier.fillMaxWidth(),
                                label = { Text("Identificação (opcional)") },
                                placeholder = { Text("Ex: Pessoa ${splitEntries.size + 1}, João") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                shape = RoundedCornerShape(12.dp)
                            )

                            // Seletor de forma de pagamento desta parte
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                PaymentOption.entries.forEach { option ->
                                    val selected = splitPaymentMethod == option
                                    Surface(
                                        onClick = { splitPaymentMethod = option },
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (selected) CaixaColors.BrandRed else CaixaColors.AppBackground,
                                        border = BorderStroke(
                                            width = if (selected) 1.5.dp else 1.dp,
                                            color = if (selected) CaixaColors.BrandRed else CaixaColors.OutlineStrong
                                        ),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 4.dp, vertical = 8.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            Icon(
                                                imageVector = option.icon,
                                                contentDescription = null,
                                                tint = if (selected) Color.White else CaixaColors.InkPrimary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Text(
                                                text = option.label,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = if (selected) Color.White else CaixaColors.InkPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }

                            if (splitPaymentMethod == PaymentOption.DINHEIRO) {
                                OutlinedTextField(
                                    value = splitCashReceivedText,
                                    onValueChange = { splitCashReceivedText = it },
                                    modifier = Modifier.fillMaxWidth(),
                                    label = { Text("Recebido em dinheiro (R$) — p/ troco") },
                                    placeholder = { Text("Ex: 50,00") },
                                    singleLine = true,
                                    isError = hasInvalidSplitCash || isSplitCashInsufficient,
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.Decimal,
                                        imeAction = ImeAction.Done
                                    ),
                                    trailingIcon = {
                                        if (splitCashReceivedText.isNotEmpty()) {
                                            IconButton(onClick = { splitCashReceivedText = "" }) {
                                                Icon(Icons.Rounded.Close, contentDescription = "Limpar recebido")
                                            }
                                        }
                                    },
                                    shape = RoundedCornerShape(12.dp)
                                )
                                when {
                                    hasInvalidSplitCash -> {
                                        Text(
                                            text = "Digite um valor válido recebido em dinheiro.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = CaixaColors.DangerRed,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                    isSplitCashInsufficient && parsedSplitCashCents != null && parsedShareCents != null -> {
                                        Text(
                                            text = "Faltam ${CurrencyUtils.formatBrl(parsedShareCents - parsedSplitCashCents)} para esta parte.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = CaixaColors.DangerRed,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    splitChangeCents != null -> {
                                        Surface(
                                            color = CaixaColors.CashGreenSoft,
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = "Troco desta parte:",
                                                    style = MaterialTheme.typography.labelLarge,
                                                    color = CaixaColors.CashGreenDark
                                                )
                                                Text(
                                                    text = CurrencyUtils.formatBrl(splitChangeCents),
                                                    style = MaterialTheme.typography.titleMedium,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = CaixaColors.CashGreenDark
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            Button(
                                onClick = {
                                    val amount = parsedShareCents ?: return@Button
                                    val effectiveNote = shareNoteText.trim()
                                        .ifEmpty { "Pessoa ${splitEntries.size + 1}" }
                                    splitEntries = splitEntries + SplitDraftEntry(
                                        payment = DraftPayment(
                                            amountCents = amount,
                                            paymentMethod = splitPaymentMethod.label,
                                            note = effectiveNote
                                        ),
                                        unitKeys = selectedUnitKeys
                                    )
                                    shareAmountText = ""
                                    shareNoteText = ""
                                    shareNoteAutoFilled = false
                                    splitCashReceivedText = ""
                                    selectedUnitKeys = emptySet()
                                    showItemPicker = false
                                },
                                enabled = !isSaving && isShareAmountValid && !hasInvalidSplitCash && !isSplitCashInsufficient,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = CaixaColors.BrandOrange,
                                    contentColor = Color.White
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(46.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Registrar Pagamento desta Pessoa",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Color.White,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                // Banner informativo ao salvar conta parcialmente paga
                if (splitEntries.isNotEmpty() && remainingCents > 0L) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = CaixaColors.WarningAmberSoft,
                        border = BorderStroke(1.dp, CaixaColors.BrandOrange.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.WarningAmber,
                                contentDescription = null,
                                tint = CaixaColors.WarningAmberInk,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "A comanda ficará em aberto na aba Vendas com ${CurrencyUtils.formatBrl(paidDraftCents)} já registrados para o restante ser pago depois.",
                                style = MaterialTheme.typography.bodySmall,
                                color = CaixaColors.WarningAmberInk,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            } else if (isPending) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = CaixaColors.WarningAmberSoft,
                    border = BorderStroke(1.dp, CaixaColors.BrandOrange.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WarningAmber,
                            contentDescription = null,
                            tint = CaixaColors.WarningAmberInk,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "O pedido será salvo na aba Vendas como Pendente para você marcar como pago depois.",
                            style = MaterialTheme.typography.bodySmall,
                            color = CaixaColors.WarningAmberInk,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            } else {
                Text(
                    text = "Forma de pagamento",
                    style = MaterialTheme.typography.titleSmall,
                    color = CaixaColors.InkPrimary
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PaymentOption.entries.forEach { option ->
                        val selected = selectedPayment == option
                        Surface(
                            onClick = { selectedPayment = option },
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) CaixaColors.BrandRed else CaixaColors.AppBackground,
                            border = BorderStroke(
                                width = if (selected) 1.5.dp else 1.dp,
                                color = if (selected) CaixaColors.BrandRed else CaixaColors.OutlineStrong
                            ),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 6.dp, vertical = 10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = option.icon,
                                    contentDescription = null,
                                    tint = if (selected) Color.White else CaixaColors.InkPrimary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = option.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (selected) Color.White else CaixaColors.InkPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                if (selectedPayment == PaymentOption.DINHEIRO) {
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = receivedText,
                        onValueChange = { receivedText = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Valor recebido (R$) — opcional") },
                        placeholder = { Text("Ex: 50,00") },
                        singleLine = true,
                        isError = hasInvalidCashInput || isCashInsufficient,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Decimal,
                            imeAction = ImeAction.Done
                        ),
                        trailingIcon = {
                            if (receivedText.isNotEmpty()) {
                                IconButton(onClick = { receivedText = "" }) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Limpar valor")
                                }
                            }
                        },
                        shape = RoundedCornerShape(12.dp)
                    )

                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val shortcuts = listOf(
                            "Exato" to totalCents,
                            "R$ 50" to 5000L,
                            "R$ 100" to 10000L
                        )
                        shortcuts.forEach { (label, cents) ->
                            OutlinedButton(
                                onClick = { receivedText = formatCentsPlain(cents) },
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(36.dp)
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    when {
                        hasInvalidCashInput -> {
                            Surface(
                                color = CaixaColors.DangerSoft,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.WarningAmber,
                                        contentDescription = null,
                                        tint = CaixaColors.DangerRed,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Digite um valor válido (ex: 50,00).",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = CaixaColors.DangerRed,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                        parsedReceivedCents != null && parsedReceivedCents < totalCents -> {
                            val missingCents = totalCents - parsedReceivedCents
                            Surface(
                                color = CaixaColors.DangerSoft,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.WarningAmber,
                                        contentDescription = null,
                                        tint = CaixaColors.DangerRed,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Faltam ${CurrencyUtils.formatBrl(missingCents)} para completar a venda.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = CaixaColors.DangerRed,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                        changeCents != null -> {
                            Surface(
                                color = CaixaColors.CashGreenSoft,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Troco a devolver:",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = CaixaColors.CashGreenDark
                                    )
                                    Text(
                                        text = CurrencyUtils.formatBrl(changeCents),
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = CaixaColors.CashGreenDark
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            val confirmLabel = when {
                isSaving && editingOrder != null -> "Salvando alterações..."
                isSaving && isSplitMode && remainingCents > 0L -> "Salvando parcial..."
                isSaving && isPending -> "Salvando pedido..."
                isSaving -> "Registrando venda..."
                isSplitMode && splitEntries.isEmpty() -> "Registre ao menos 1 pagamento acima"
                editingOrder != null && isSplitMode && remainingCents == 0L ->
                    "Salvar Alterações (Quitado) — ${CurrencyUtils.formatBrl(totalCents)}"
                editingOrder != null && isSplitMode ->
                    "Salvar Parcial (Falta ${CurrencyUtils.formatBrl(remainingCents)})"
                editingOrder != null && isPending ->
                    "Salvar Pedido Pendente — ${CurrencyUtils.formatBrl(totalCents)}"
                editingOrder != null ->
                    "Salvar Alterações — ${CurrencyUtils.formatBrl(totalCents)}"
                isSplitMode && remainingCents == 0L ->
                    "Concluir Venda Quitada — ${CurrencyUtils.formatBrl(totalCents)}"
                isSplitMode ->
                    "Salvar Parcial (Falta ${CurrencyUtils.formatBrl(remainingCents)})"
                isPending -> "Salvar Pedido Pendente — ${CurrencyUtils.formatBrl(totalCents)}"
                paymentStatus == CheckoutPaymentStatus.ADVANCE_PAID ->
                    "Confirmar (Pago Adiantado) — ${CurrencyUtils.formatBrl(totalCents)}"
                else -> "Confirmar Venda — ${CurrencyUtils.formatBrl(totalCents)}"
            }

            val confirmContainerColor = when {
                isSplitMode && remainingCents == 0L && splitEntries.isNotEmpty() -> CaixaColors.CashGreen
                isSplitMode -> CaixaColors.BrandOrange
                isPending -> CaixaColors.BrandOrange
                else -> CaixaColors.CashGreen
            }

            val confirmEnabled = when {
                isSaving -> false
                isSplitMode -> splitEntries.isNotEmpty()
                isPending -> true
                else -> !hasInvalidCashInput && !isCashInsufficient
            }

            Button(
                onClick = {
                    when {
                        isSplitMode -> {
                            val isFullyPaidSplit = remainingCents == 0L
                            onConfirmSplitSale(
                                splitEntries.map { it.payment },
                                isFullyPaidSplit && initialIsAdvancePaid
                            )
                        }
                        isPending -> onConfirmSale("A pagar", false, false)
                        else -> onConfirmSale(
                            selectedPayment.label,
                            true,
                            paymentStatus == CheckoutPaymentStatus.ADVANCE_PAID
                        )
                    }
                },
                enabled = confirmEnabled,
                colors = ButtonDefaults.buttonColors(
                    containerColor = confirmContainerColor,
                    contentColor = Color.White
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
            ) {
                Text(
                    text = confirmLabel,
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.height(18.dp))
            Spacer(modifier = Modifier.navigationBarsPadding())
        }
    }
}
