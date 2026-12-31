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
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import com.lanchonete.caixa.model.MenuItem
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
fun PosScreen(viewModel: CaixaViewModel) {
    val activeLanches by viewModel.activeLanches.collectAsStateWithLifecycle()
    val activeAddons by viewModel.activeAddons.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val cartItems by viewModel.cartItems.collectAsStateWithLifecycle()
    val cartTotalCents by viewModel.cartTotalCents.collectAsStateWithLifecycle()
    val cartLanchesCount by viewModel.cartLanchesCount.collectAsStateWithLifecycle()
    val isSavingSale by viewModel.isSavingSale.collectAsStateWithLifecycle()

    val focusManager = LocalFocusManager.current
    var isComandaExpanded by remember { mutableStateOf(false) }
    var targetQuickAddonLineId by remember { mutableStateOf<String?>(null) }
    var addonSheetLineId by remember { mutableStateOf<String?>(null) }
    var showCheckoutSheet by remember { mutableStateOf(false) }
    var showClearConfirm by remember { mutableStateOf(false) }

    val filteredLanches = remember(activeLanches, searchQuery) {
        filterLanches(activeLanches, searchQuery)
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
        } else {
            val stillExists = cartItems.any { it.lineId == targetQuickAddonLineId }
            if (!stillExists) {
                targetQuickAddonLineId = cartItems.last().lineId
            }
        }
    }

    val targetQuickLine = remember(cartItems, targetQuickAddonLineId) {
        cartItems.find { it.lineId == targetQuickAddonLineId } ?: cartItems.lastOrNull()
    }

    val addonSheetLine = remember(cartItems, addonSheetLineId) {
        cartItems.find { it.lineId == addonSheetLineId }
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
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Caixa Lanchonete",
                        style = MaterialTheme.typography.titleLarge,
                        color = CaixaColors.BrandRed,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Surface(
                        color = CaixaColors.SurfaceWarm,
                        shape = RoundedCornerShape(999.dp)
                    ) {
                        Text(
                            text = "${activeLanches.size} lanches",
                            style = MaterialTheme.typography.labelMedium,
                            color = CaixaColors.InkSecondary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = viewModel::updateSearchQuery,
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = {
                        Text(
                            text = "Buscar por número (15) ou nome (bacon)...",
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
            }
        }

        // Lista de lanches ativos (SEM fotos)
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
                            horizontalArrangement = Arrangement.SpaceBetween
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
                            Text(
                                text = "1 toque",
                                style = MaterialTheme.typography.labelSmall,
                                color = CaixaColors.InkSecondary
                            )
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
                        TextButton(
                            onClick = { showClearConfirm = true },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "Limpar",
                                color = CaixaColors.DangerRed,
                                fontWeight = FontWeight.Bold
                            )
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
                }

                // Barra fixa inferior de total e botão Finalizar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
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
                                text = "Toque em um lanche para iniciar",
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
                            val lanchesLabel = "$cartLanchesCount ${if (cartLanchesCount == 1) "lanche" else "lanches"}"
                            val addonsLabel = if (totalAddonsInCart > 0) " • $totalAddonsInCart adic." else ""
                            Text(
                                text = "$lanchesLabel$addonsLabel",
                                style = MaterialTheme.typography.labelMedium,
                                color = CaixaColors.InkSecondary
                            )
                            Text(
                                text = CurrencyUtils.formatBrl(cartTotalCents),
                                fontSize = 23.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = CaixaColors.InkPrimary,
                                lineHeight = 26.sp
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Button(
                            onClick = { showCheckoutSheet = true },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CaixaColors.CashGreen,
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.height(50.dp),
                            contentPadding = PaddingValues(horizontal = 24.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Finalizar",
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White,
                                fontWeight = FontWeight.ExtraBold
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

    // Sheet de finalização da venda e cálculo de troco
    if (showCheckoutSheet && cartItems.isNotEmpty()) {
        CheckoutSheet(
            cartItems = cartItems,
            totalCents = cartTotalCents,
            isSaving = isSavingSale,
            onDismiss = { if (!isSavingSale) showCheckoutSheet = false },
            onConfirmSale = { paymentMethod ->
                viewModel.finalizeSale(paymentMethod) {
                    showCheckoutSheet = false
                    isComandaExpanded = false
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
private fun LancheCard(
    item: MenuItem,
    quantityInCart: Int,
    onClick: () -> Unit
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
                Box(
                    modifier = Modifier
                        .size(26.dp)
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

            // Controles: + Adicional e Stepper de quantidade
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CheckoutSheet(
    cartItems: List<CartLineItem>,
    totalCents: Long,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onConfirmSale: (String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedPayment by remember { mutableStateOf(PaymentOption.DINHEIRO) }
    var receivedText by remember { mutableStateOf("") }

    val parsedReceivedCents = remember(receivedText) {
        if (receivedText.isBlank()) null else CurrencyUtils.parseBrlToCents(receivedText)
    }
    val hasInvalidCashInput = selectedPayment == PaymentOption.DINHEIRO &&
        receivedText.isNotBlank() &&
        parsedReceivedCents == null
    val isCashInsufficient = selectedPayment == PaymentOption.DINHEIRO &&
        parsedReceivedCents != null &&
        parsedReceivedCents < totalCents
    val changeCents = if (selectedPayment == PaymentOption.DINHEIRO &&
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
                text = "Finalizar Venda",
                style = MaterialTheme.typography.headlineSmall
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

            Spacer(modifier = Modifier.height(14.dp))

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
                    isCashInsufficient && parsedReceivedCents != null -> {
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
                                    text = "Faltam ${CurrencyUtils.formatBrl(totalCents - parsedReceivedCents)} para completar a venda.",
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

            Spacer(modifier = Modifier.height(16.dp))

            Button(
                onClick = { onConfirmSale(selectedPayment.label) },
                enabled = !isSaving && !hasInvalidCashInput && !isCashInsufficient,
                colors = ButtonDefaults.buttonColors(
                    containerColor = CaixaColors.CashGreen,
                    contentColor = Color.White
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
            ) {
                Text(
                    text = if (isSaving) {
                        "Registrando venda..."
                    } else {
                        "Confirmar Venda — ${CurrencyUtils.formatBrl(totalCents)}"
                    },
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                    fontWeight = FontWeight.ExtraBold
                )
            }

            Spacer(modifier = Modifier.height(18.dp))
            Spacer(modifier = Modifier.navigationBarsPadding())
        }
    }
}
