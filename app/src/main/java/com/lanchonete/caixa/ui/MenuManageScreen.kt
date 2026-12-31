package com.lanchonete.caixa.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lanchonete.caixa.model.CurrencyUtils
import com.lanchonete.caixa.model.ItemCategory
import com.lanchonete.caixa.model.MenuItem
import com.lanchonete.caixa.ui.theme.CaixaColors
import java.util.Locale

private val MENU_LOCALE = Locale.forLanguageTag("pt-BR")

private enum class MenuFilter {
    LANCHES,
    BEBIDAS,
    ADICIONAIS,
    INATIVOS
}

private data class EditorState(
    val existing: MenuItem?,
    val forceActive: Boolean = false,
    val defaultCategory: ItemCategory = ItemCategory.LANCHE
)

@Composable
fun MenuManageScreen(viewModel: CaixaViewModel) {
    val allItems by viewModel.allMenuItems.collectAsStateWithLifecycle()

    var selectedFilter by remember { mutableStateOf(MenuFilter.LANCHES) }
    var searchQuery by remember { mutableStateOf("") }
    var editorState by remember { mutableStateOf<EditorState?>(null) }
    var itemToDelete by remember { mutableStateOf<MenuItem?>(null) }
    var showRestoreConfirm by remember { mutableStateOf(false) }

    val activeLanches = remember(allItems) {
        allItems.filter { it.category == ItemCategory.LANCHE && it.isActive }
            .sortedWith(compareBy<MenuItem>({ it.sortOrder }, { it.code.toIntOrNull() ?: Int.MAX_VALUE }, { it.code }, { it.name }))
    }
    val activeBebidas = remember(allItems) {
        allItems.filter { it.category == ItemCategory.BEBIDA && it.isActive }
            .sortedWith(compareBy<MenuItem>({ it.sortOrder }, { it.code }, { it.name }))
    }
    val activeAddons = remember(allItems) {
        allItems.filter { it.category == ItemCategory.ADICIONAL && it.isActive }
            .sortedWith(compareBy<MenuItem>({ it.sortOrder }, { it.name }))
    }
    val inactiveItems = remember(allItems) {
        allItems.filterNot { it.isActive }
            .sortedWith(compareBy<MenuItem>({ it.category }, { it.sortOrder }, { it.code.toIntOrNull() ?: Int.MAX_VALUE }, { it.name }))
    }

    val normalizedQuery = remember(searchQuery) { searchQuery.trim().lowercase(MENU_LOCALE) }
    val visibleItems = remember(selectedFilter, normalizedQuery, allItems, activeLanches, activeBebidas, activeAddons, inactiveItems) {
        if (normalizedQuery.isNotEmpty()) {
            allItems.filter {
                it.name.lowercase(MENU_LOCALE).contains(normalizedQuery) ||
                    it.code.lowercase(MENU_LOCALE).contains(normalizedQuery) ||
                    it.description.lowercase(MENU_LOCALE).contains(normalizedQuery)
            }.sortedWith(compareBy<MenuItem>({ !it.isActive }, { it.category }, { it.sortOrder }, { it.name }))
        } else {
            when (selectedFilter) {
                MenuFilter.LANCHES -> activeLanches
                MenuFilter.BEBIDAS -> activeBebidas
                MenuFilter.ADICIONAIS -> activeAddons
                MenuFilter.INATIVOS -> inactiveItems
            }
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = {
                    val defaultCat = when (selectedFilter) {
                        MenuFilter.ADICIONAIS -> ItemCategory.ADICIONAL
                        MenuFilter.BEBIDAS -> ItemCategory.BEBIDA
                        else -> ItemCategory.LANCHE
                    }
                    editorState = EditorState(existing = null, defaultCategory = defaultCat)
                },
                containerColor = CaixaColors.BrandRed,
                contentColor = Color.White,
                icon = {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null
                    )
                },
                text = {
                    Text(
                        text = "Novo Item",
                        fontWeight = FontWeight.Bold
                    )
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Cabeçalho com ação Restaurar padrão e filtros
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
                            text = "Cardápio",
                            style = MaterialTheme.typography.titleLarge,
                            color = CaixaColors.BrandRed,
                            fontWeight = FontWeight.ExtraBold
                        )
                        TextButton(
                            onClick = { showRestoreConfirm = true },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.RestartAlt,
                                contentDescription = null,
                                tint = CaixaColors.InkSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Restaurar padrão",
                                style = MaterialTheme.typography.labelMedium,
                                color = CaixaColors.InkSecondary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = {
                            Text(
                                text = "Buscar produto (ativo ou inativo)...",
                                style = MaterialTheme.typography.bodyMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp)
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = selectedFilter == MenuFilter.LANCHES && normalizedQuery.isEmpty(),
                            onClick = {
                                selectedFilter = MenuFilter.LANCHES
                                searchQuery = ""
                            },
                            label = {
                                Text(
                                    text = "Lanches (${activeLanches.size})",
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = CaixaColors.BrandRed,
                                selectedLabelColor = Color.White
                            )
                        )
                        FilterChip(
                            selected = selectedFilter == MenuFilter.BEBIDAS && normalizedQuery.isEmpty(),
                            onClick = {
                                selectedFilter = MenuFilter.BEBIDAS
                                searchQuery = ""
                            },
                            label = {
                                Text(
                                    text = "Bebidas (${activeBebidas.size})",
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = CaixaColors.BrandOrange,
                                selectedLabelColor = Color.White
                            )
                        )
                        FilterChip(
                            selected = selectedFilter == MenuFilter.ADICIONAIS && normalizedQuery.isEmpty(),
                            onClick = {
                                selectedFilter = MenuFilter.ADICIONAIS
                                searchQuery = ""
                            },
                            label = {
                                Text(
                                    text = "Adicionais (${activeAddons.size})",
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = CaixaColors.BrandOrange,
                                selectedLabelColor = Color.White
                            )
                        )
                        FilterChip(
                            selected = selectedFilter == MenuFilter.INATIVOS && normalizedQuery.isEmpty(),
                            onClick = {
                                selectedFilter = MenuFilter.INATIVOS
                                searchQuery = ""
                            },
                            label = {
                                Text(
                                    text = "Inativos (${inactiveItems.size})",
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = CaixaColors.InkPrimary,
                                selectedLabelColor = Color.White
                            )
                        )
                    }

                    if (selectedFilter == MenuFilter.INATIVOS && inactiveItems.isNotEmpty() && normalizedQuery.isEmpty()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Toque em Ativar e informe o preço para o item aparecer no Caixa.",
                            style = MaterialTheme.typography.bodySmall,
                            color = CaixaColors.InkSecondary
                        )
                    }
                }
            }

            if (visibleItems.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Inventory2,
                        contentDescription = null,
                        tint = CaixaColors.OutlineStrong,
                        modifier = Modifier.size(48.dp)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = if (normalizedQuery.isNotEmpty()) {
                            "Nenhum produto encontrado para \"$searchQuery\""
                        } else when (selectedFilter) {
                            MenuFilter.LANCHES -> "Nenhum lanche ativo"
                            MenuFilter.BEBIDAS -> "Nenhuma bebida ativa"
                            MenuFilter.ADICIONAIS -> "Nenhum adicional ativo"
                            MenuFilter.INATIVOS -> "Todos os itens estão ativos!"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = CaixaColors.InkSecondary
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 10.dp, bottom = 92.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(
                        items = visibleItems,
                        key = { it.id }
                    ) { item ->
                        MenuManageCard(
                            item = item,
                            showCategoryBadge = selectedFilter == MenuFilter.INATIVOS || normalizedQuery.isNotEmpty(),
                            onEdit = {
                                editorState = EditorState(existing = item)
                            },
                            onToggleActive = { desiredActive ->
                                if (desiredActive && item.priceCents <= 0L) {
                                    // Itens sem preço abrem edição para informar valor antes de ativar
                                    editorState = EditorState(existing = item, forceActive = true)
                                } else {
                                    viewModel.toggleMenuItemActive(item)
                                }
                            },
                            onDelete = { itemToDelete = item }
                        )
                    }
                }
            }
        }
    }

    val currentEditor = editorState
    if (currentEditor != null) {
        val maxSortOrderByCategory = remember(allItems) {
            ItemCategory.entries.associateWith { cat ->
                allItems.filter { it.category == cat }.maxOfOrNull { it.sortOrder }
                    ?: when (cat) {
                        ItemCategory.ADICIONAL -> 100
                        ItemCategory.BEBIDA -> 200
                        ItemCategory.LANCHE -> 0
                    }
            }
        }
        MenuItemEditorDialog(
            state = currentEditor,
            maxSortOrderByCategory = maxSortOrderByCategory,
            onDismiss = { editorState = null },
            onSave = { savedItem ->
                viewModel.saveMenuItem(savedItem)
                editorState = null
            }
        )
    }

    val deleting = itemToDelete
    if (deleting != null) {
        AlertDialog(
            onDismissRequest = { itemToDelete = null },
            title = { Text("Excluir \"${deleting.name}\"?") },
            text = {
                Text("O item será removido do cardápio. Vendas já registradas continuam salvas no relatório.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteMenuItem(deleting.id)
                        itemToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CaixaColors.DangerRed)
                ) {
                    Text("Excluir", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { itemToDelete = null }) {
                    Text("Cancelar")
                }
            }
        )
    }

    if (showRestoreConfirm) {
        AlertDialog(
            onDismissRequest = { showRestoreConfirm = false },
            title = { Text("Restaurar cardápio padrão?") },
            text = {
                Text(
                    "Todos os 32 lanches, 40 bebidas/sucos e 11 adicionais voltarão aos nomes, preços e status originais. Itens criados manualmente serão removidos. As vendas já feitas não serão apagadas."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.restoreDefaultMenu()
                        showRestoreConfirm = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CaixaColors.BrandRed)
                ) {
                    Text("Restaurar padrão", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showRestoreConfirm = false }) {
                    Text("Cancelar")
                }
            }
        )
    }
}

@Composable
private fun MenuManageCard(
    item: MenuItem,
    showCategoryBadge: Boolean,
    onEdit: () -> Unit,
    onToggleActive: (Boolean) -> Unit,
    onDelete: () -> Unit
) {
    Surface(
        onClick = onEdit,
        shape = RoundedCornerShape(14.dp),
        color = if (item.isActive) MaterialTheme.colorScheme.surface else Color(0xFFFAF3EE),
        border = BorderStroke(1.dp, CaixaColors.OutlineWarm),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            when {
                                !item.isActive -> CaixaColors.OutlineWarm
                                item.category == ItemCategory.ADICIONAL -> CaixaColors.BrandOrangeSoft
                                item.category == ItemCategory.BEBIDA -> CaixaColors.CodeBadgeAmber.copy(alpha = 0.45f)
                                else -> CaixaColors.CodeBadgeAmber
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    val defaultBadge = when (item.category) {
                        ItemCategory.ADICIONAL -> "AD"
                        ItemCategory.BEBIDA -> "BD"
                        ItemCategory.LANCHE -> "LN"
                    }
                    Text(
                        text = if (item.code.isNotBlank()) item.code else defaultBadge,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (item.category == ItemCategory.ADICIONAL) {
                            CaixaColors.BrandOrange
                        } else {
                            CaixaColors.CodeBadgeText
                        }
                    )
                }

                Spacer(modifier = Modifier.width(10.dp))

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
                        if (showCategoryBadge) {
                            Surface(
                                color = CaixaColors.SurfaceWarm,
                                shape = RoundedCornerShape(999.dp)
                            ) {
                                val catLabel = when (item.category) {
                                    ItemCategory.LANCHE -> "Lanche"
                                    ItemCategory.BEBIDA -> "Bebida"
                                    ItemCategory.ADICIONAL -> "Adicional"
                                }
                                Text(
                                    text = catLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CaixaColors.InkSecondary,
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
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                if (item.priceCents > 0L) {
                    Text(
                        text = CurrencyUtils.formatBrl(item.priceCents),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (item.isActive) CaixaColors.CashGreen else CaixaColors.InkSecondary
                    )
                } else {
                    Surface(
                        color = CaixaColors.WarningAmberSoft,
                        shape = RoundedCornerShape(999.dp)
                    ) {
                        Text(
                            text = "Sem preço",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = CaixaColors.WarningAmberInk,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Surface(
                        onClick = { onToggleActive(!item.isActive) },
                        shape = RoundedCornerShape(999.dp),
                        color = if (item.isActive) CaixaColors.DangerSoft else CaixaColors.CashGreenSoft,
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (item.isActive) CaixaColors.DangerRed.copy(alpha = 0.35f) else CaixaColors.CashGreen.copy(alpha = 0.45f)
                        )
                    ) {
                        Text(
                            text = if (item.isActive) "Inativar" else "Ativar",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (item.isActive) CaixaColors.DangerRed else CaixaColors.CashGreenDark,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                    Switch(
                        checked = item.isActive,
                        onCheckedChange = onToggleActive,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = CaixaColors.CashGreen,
                            uncheckedThumbColor = Color.White,
                            uncheckedTrackColor = CaixaColors.OutlineStrong
                        )
                    )
                    IconButton(onClick = onEdit, modifier = Modifier.size(36.dp)) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = "Editar ${item.name}",
                            tint = CaixaColors.BrandRed,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    IconButton(onClick = onDelete, modifier = Modifier.size(36.dp)) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Excluir ${item.name}",
                            tint = CaixaColors.DangerRed,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MenuItemEditorDialog(
    state: EditorState,
    maxSortOrderByCategory: Map<ItemCategory, Int>,
    onDismiss: () -> Unit,
    onSave: (MenuItem) -> Unit
) {
    val existing = state.existing
    var category by remember(state) {
        mutableStateOf(existing?.category ?: state.defaultCategory)
    }
    var code by remember(state) {
        mutableStateOf(existing?.code.orEmpty())
    }
    var name by remember(state) {
        mutableStateOf(existing?.name.orEmpty())
    }
    var description by remember(state) {
        mutableStateOf(existing?.description.orEmpty())
    }
    var priceText by remember(state) {
        mutableStateOf(
            if (existing != null && existing.priceCents > 0L) {
                String.format(MENU_LOCALE, "%d,%02d", existing.priceCents / 100L, existing.priceCents % 100L)
            } else {
                ""
            }
        )
    }
    var isActive by remember(state) {
        mutableStateOf(if (state.forceActive) true else (existing?.isActive ?: true))
    }

    var nameError by remember { mutableStateOf<String?>(null) }
    var priceError by remember { mutableStateOf<String?>(null) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 24.dp)
                .imePadding()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = when {
                        state.forceActive -> "Ativar e Definir Preço"
                        existing == null -> "Novo Item"
                        else -> "Editar Item"
                    },
                    style = MaterialTheme.typography.headlineSmall
                )

                if (state.forceActive) {
                    Surface(
                        color = CaixaColors.WarningAmberSoft,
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
                                tint = CaixaColors.WarningAmberInk,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Informe um preço maior que R$ 0,00 para ativar este item no Caixa.",
                                style = MaterialTheme.typography.bodySmall,
                                color = CaixaColors.WarningAmberInk,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                // Categoria
                Text(
                    text = "Categoria",
                    style = MaterialTheme.typography.labelLarge,
                    color = CaixaColors.InkSecondary
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = category == ItemCategory.LANCHE,
                        onClick = { category = ItemCategory.LANCHE },
                        label = { Text("Lanche", fontWeight = FontWeight.Bold) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = CaixaColors.BrandRed,
                            selectedLabelColor = Color.White
                        )
                    )
                    FilterChip(
                        selected = category == ItemCategory.BEBIDA,
                        onClick = { category = ItemCategory.BEBIDA },
                        label = { Text("Bebida", fontWeight = FontWeight.Bold) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = CaixaColors.InkPrimary,
                            selectedLabelColor = Color.White
                        )
                    )
                    FilterChip(
                        selected = category == ItemCategory.ADICIONAL,
                        onClick = { category = ItemCategory.ADICIONAL },
                        label = { Text("Adicional", fontWeight = FontWeight.Bold) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = CaixaColors.BrandOrange,
                            selectedLabelColor = Color.White
                        )
                    )
                }

                // Código e Preço lado a lado
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = code,
                        onValueChange = { code = it },
                        label = {
                            Text(if (category == ItemCategory.ADICIONAL) "Código (opc.)" else "Código")
                        },
                        placeholder = {
                            Text(
                                when (category) {
                                    ItemCategory.LANCHE -> "Ex: 29"
                                    ItemCategory.BEBIDA -> "Ex: B20"
                                    ItemCategory.ADICIONAL -> ""
                                }
                            )
                        },
                        singleLine = true,
                        modifier = Modifier.weight(0.42f),
                        shape = RoundedCornerShape(12.dp)
                    )
                    OutlinedTextField(
                        value = priceText,
                        onValueChange = {
                            priceText = it
                            priceError = null
                        },
                        label = { Text("Preço (R$)") },
                        placeholder = { Text("Ex: 38,00") },
                        singleLine = true,
                        isError = priceError != null,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(0.58f),
                        shape = RoundedCornerShape(12.dp)
                    )
                }
                if (priceError != null) {
                    Text(
                        text = priceError!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = CaixaColors.DangerRed,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        nameError = null
                    },
                    label = { Text("Nome *") },
                    placeholder = {
                        Text(
                            when (category) {
                                ItemCategory.LANCHE -> "Ex: X Mignon"
                                ItemCategory.BEBIDA -> "Ex: Coca 2L"
                                ItemCategory.ADICIONAL -> "Ex: Cheddar"
                            }
                        )
                    },
                    singleLine = true,
                    isError = nameError != null,
                    supportingText = nameError?.let { err -> { Text(err) } },
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Ingredientes / Descrição") },
                    placeholder = { Text("Ex: Refrigerante 2 litros") },
                    minLines = 2,
                    maxLines = 3,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = CaixaColors.AppBackground,
                    border = BorderStroke(1.dp, CaixaColors.OutlineWarm),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Ativo no Caixa",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (isActive) "Visível para venda imediata" else "Oculto na tela do Caixa",
                                style = MaterialTheme.typography.bodySmall,
                                color = CaixaColors.InkSecondary
                            )
                        }
                        Switch(
                            checked = isActive,
                            onCheckedChange = {
                                isActive = it
                                priceError = null
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = CaixaColors.CashGreen
                            )
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Cancelar", fontWeight = FontWeight.Bold)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            val trimmedName = name.trim()
                            var hasError = false
                            if (trimmedName.isEmpty()) {
                                nameError = "Informe o nome do item."
                                hasError = true
                            }

                            val cents = if (priceText.isBlank()) {
                                0L
                            } else {
                                val parsed = CurrencyUtils.parseBrlToCents(priceText)
                                if (parsed == null || parsed < 0L) {
                                    priceError = "Preço inválido. Use formato como 28,00."
                                    hasError = true
                                    0L
                                } else {
                                    parsed
                                }
                            }

                            if (!hasError && isActive && cents <= 0L) {
                                priceError = "Para deixar ativo no Caixa, informe um preço maior que R$ 0,00."
                                hasError = true
                            }

                            if (!hasError) {
                                val defaultSort = when (category) {
                                    ItemCategory.ADICIONAL -> 100
                                    ItemCategory.BEBIDA -> 200
                                    ItemCategory.LANCHE -> 0
                                }
                                val nextSort = (maxSortOrderByCategory[category] ?: defaultSort) + 1
                                val sortOrder = if (existing != null && existing.category == category) existing.sortOrder else nextSort
                                onSave(
                                    MenuItem(
                                        id = existing?.id ?: 0L,
                                        code = code.trim(),
                                        name = trimmedName,
                                        description = description.trim(),
                                        priceCents = cents,
                                        category = category,
                                        isActive = isActive,
                                        sortOrder = sortOrder
                                    )
                                )
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = CaixaColors.CashGreen),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Salvar", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
