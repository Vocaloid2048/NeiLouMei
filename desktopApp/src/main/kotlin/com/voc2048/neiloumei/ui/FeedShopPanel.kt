package com.voc2048.neiloumei.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.voc2048.neiloumei.core.economy.ShopCatalog
import com.voc2048.neiloumei.core.economy.ShopCategory
import com.voc2048.neiloumei.core.economy.ShopItem
import com.voc2048.neiloumei.core.i18n.I18n
import com.voc2048.neiloumei.core.mod.ModRegistry
import com.voc2048.neiloumei.core.model.PetState

private enum class ShopSortMode(val labelKey: String) {
    DEFAULT("feed.sort_default"),
    PRICE_ASC("feed.sort_price_asc"),
    PRICE_DESC("feed.sort_price_desc"),
    OWNED_DESC("feed.sort_owned_desc"),
}

private enum class QuantityMode { BUY, USE }

private data class QuantityRequest(
    val item: ShopItem,
    val mode: QuantityMode,
)

/**
 * 投餵與商店分頁：含免費自動餵食／購買開關、分類 Chip 列、搜尋／排序／星號置頂與數量選擇彈窗。
 * Feed & shop panel with free auto-feed/auto-buy switches, category chips, search/sort/star, and quantity dialog.
 */
@Composable
internal fun FeedShopPanel(
    state: PetState,
    onToggleAutoFeed: (Boolean) -> Unit,
    onToggleAutoBuyNecessities: (Boolean) -> Unit,
    onToggleAutoBuyGift: (Boolean) -> Unit,
    onToggleStar: (String) -> Unit,
    onBuyItem: (String, Int) -> Unit,
    onUseItem: (String, Int) -> Unit,
) {
    val theme = LocalAppTheme.current
    val lang = LocalAppLang.current
    var selectedCategory by remember { mutableStateOf<ShopCategory?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var sortMode by remember { mutableStateOf(ShopSortMode.DEFAULT) }
    var pendingRequest by remember { mutableStateOf<QuantityRequest?>(null) }

    FeedAutoSwitchesBar(
        state = state,
        theme = theme,
        lang = lang,
        onToggleAutoFeed = onToggleAutoFeed,
        onToggleAutoBuyNecessities = onToggleAutoBuyNecessities,
        onToggleAutoBuyGift = onToggleAutoBuyGift,
    )

    FeedCategoryChips(
        selectedCategory = selectedCategory,
        lang = lang,
        onSelectCategory = { selectedCategory = it },
    )

    FeedSearchAndSortBar(
        searchQuery = searchQuery,
        sortMode = sortMode,
        lang = lang,
        onSearchChange = { searchQuery = it },
        onSortChange = { sortMode = it },
    )

    val allItems = ShopCatalog.items + ModRegistry.activeCustomItems(state.disabledModIds)
    val filtered = allItems
        .filter { item ->
            val localizedItemName = I18n.t("item.${item.id}", lang).let {
                if (it == "item.${item.id}") item.name else it
            }
            (selectedCategory == null || item.category == selectedCategory) &&
                (searchQuery.isBlank() ||
                    item.name.contains(searchQuery.trim(), ignoreCase = true) ||
                    localizedItemName.contains(searchQuery.trim(), ignoreCase = true))
        }
        .sortedWith(
            compareByDescending<ShopItem> { it.id in state.starredItemIds }
                .thenComparator { a, b ->
                    when (sortMode) {
                        ShopSortMode.DEFAULT -> 0
                        ShopSortMode.PRICE_ASC -> a.price.compareTo(b.price)
                        ShopSortMode.PRICE_DESC -> b.price.compareTo(a.price)
                        ShopSortMode.OWNED_DESC -> state.itemCount(b.id).compareTo(state.itemCount(a.id))
                    }
                },
        )

    FeedShopGrid(
        items = filtered,
        state = state,
        theme = theme,
        lang = lang,
        onToggleStar = onToggleStar,
        onUse = { pendingRequest = QuantityRequest(it, QuantityMode.USE) },
        onBuy = { pendingRequest = QuantityRequest(it, QuantityMode.BUY) },
    )

    pendingRequest?.let { req ->
        QuantityPickerDialog(
            request = req,
            broth = state.broth,
            owned = state.itemCount(req.item.id),
            onConfirm = { qty ->
                if (req.mode == QuantityMode.BUY) {
                    onBuyItem(req.item.id, qty)
                } else {
                    onUseItem(req.item.id, qty)
                }
                pendingRequest = null
            },
            onDismiss = { pendingRequest = null },
        )
    }
}

@Composable
private fun FeedAutoSwitchesBar(
    state: PetState,
    theme: AppThemePalette,
    lang: String,
    onToggleAutoFeed: (Boolean) -> Unit,
    onToggleAutoBuyNecessities: (Boolean) -> Unit,
    onToggleAutoBuyGift: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(theme.card)
            .border(1.dp, theme.borderColor, RoundedCornerShape(10.dp))
            .padding(horizontal = 14.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(I18n.t("feed.auto_heat", lang), fontSize = 13.sp, fontWeight = FontWeight.Bold, color = theme.onCard)
            Switch(checked = state.autoHeatEnabled, onCheckedChange = onToggleAutoFeed)
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(I18n.t("feed.auto_buy_need", lang), fontSize = 13.sp, fontWeight = FontWeight.Bold, color = theme.onCard)
            Switch(checked = state.autoBuyNecessitiesEnabled, onCheckedChange = onToggleAutoBuyNecessities)
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(I18n.t("feed.auto_buy_gift", lang), fontSize = 13.sp, fontWeight = FontWeight.Bold, color = theme.onCard)
            Switch(checked = state.autoBuyGiftEnabled, onCheckedChange = onToggleAutoBuyGift)
        }
    }
}

@Composable
private fun FeedCategoryChips(
    selectedCategory: ShopCategory?,
    lang: String,
    onSelectCategory: (ShopCategory?) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        FilterChipPill(
            label = I18n.t("feed.cat_all", lang),
            selected = selectedCategory == null,
            onClick = { onSelectCategory(null) },
        )
        ShopCategory.entries.forEach { category ->
            FilterChipPill(
                label = I18n.t("feed.cat_" + category.name.lowercase(), lang),
                selected = selectedCategory == category,
                onClick = { onSelectCategory(category) },
            )
        }
    }
}

@Composable
private fun FeedSearchAndSortBar(
    searchQuery: String,
    sortMode: ShopSortMode,
    lang: String,
    onSearchChange: (String) -> Unit,
    onSortChange: (ShopSortMode) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchChange,
            singleLine = true,
            placeholder = { Text(I18n.t("feed.search_placeholder", lang), fontSize = 13.sp) },
            modifier = Modifier.weight(1f),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            ShopSortMode.entries.forEach { mode ->
                FilterChipPill(
                    label = I18n.t(mode.labelKey, lang),
                    selected = sortMode == mode,
                    onClick = { onSortChange(mode) },
                )
            }
        }
    }
}

@Composable
private fun FeedShopGrid(
    items: List<ShopItem>,
    state: PetState,
    theme: AppThemePalette,
    lang: String,
    onToggleStar: (String) -> Unit,
    onUse: (ShopItem) -> Unit,
    onBuy: (ShopItem) -> Unit,
) {
    if (items.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0xFFFFFDF9))
                .padding(24.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(I18n.t("feed.empty_search", lang), color = Color(0xFF7A6B5D), fontSize = 13.sp)
        }
    } else {
        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 230.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 160.dp, max = 500.dp),
        ) {
            items(items, key = { it.id }) { item ->
                ShopItemCard(
                    item = item,
                    owned = state.itemCount(item.id),
                    starred = item.id in state.starredItemIds,
                    canAfford = state.broth >= item.price,
                    onToggleStar = { onToggleStar(item.id) },
                    onClickUse = { onUse(item) },
                    onClickBuy = { onBuy(item) },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
private fun ShopItemCard(
    item: ShopItem,
    owned: Int,
    starred: Boolean,
    canAfford: Boolean,
    onToggleStar: () -> Unit,
    onClickUse: () -> Unit,
    onClickBuy: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val theme = LocalAppTheme.current
    val lang = LocalAppLang.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(theme.card)
            .border(1.dp, if (starred) theme.primary else theme.borderColor, RoundedCornerShape(10.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val itemName = I18n.t("item.${item.id}", lang).let {
                if (it == "item.${item.id}") item.name else it
            }
            Text(
                text = itemName,
                color = theme.onCard,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = if (starred) "★" else "☆",
                color = if (starred) theme.primary else theme.mutedOnCard,
                fontSize = 16.sp,
                modifier = Modifier.clickable(onClick = onToggleStar).padding(horizontal = 4.dp),
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            CategoryItemIcon(item.category)
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    BrothDropletIcon()
                    Text(
                        text = "${item.price}",
                        color = theme.primary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Text(
                    text = I18n.t("feed.owned_count", lang).replace("{0}", "$owned"),
                    color = theme.mutedOnCard,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                )
            }
        }

        val itemDesc = I18n.t("item_desc.${item.id}", lang).let {
            if (it == "item_desc.${item.id}") item.description else it
        }
        Text(
            text = itemDesc,
            color = theme.mutedOnCard,
            fontSize = 12.sp,
            minLines = 2,
            maxLines = 2,
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedButton(
                onClick = onClickUse,
                enabled = owned > 0,
                shape = RoundedCornerShape(7.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                modifier = Modifier.weight(1f),
            ) {
                Text(I18n.t("feed.use", lang), fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }
            Button(
                onClick = onClickBuy,
                enabled = canAfford,
                shape = RoundedCornerShape(7.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                modifier = Modifier.weight(1f),
            ) {
                Text(I18n.t("feed.buy", lang), fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun QuantityPickerDialog(
    request: QuantityRequest,
    broth: Int,
    owned: Int,
    onConfirm: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val maxQty = if (request.mode == QuantityMode.BUY) {
        (broth / request.item.price).coerceAtLeast(1)
    } else {
        owned.coerceAtLeast(1)
    }
    var qty by remember(request) { mutableIntStateOf(1) }

    val theme = LocalAppTheme.current
    val lang = LocalAppLang.current
    val itemName = I18n.t("item.${request.item.id}", lang).let {
        if (it == "item.${request.item.id}") request.item.name else it
    }
    val dialogTitle = if (request.mode == QuantityMode.BUY) {
        I18n.t("feed.dialog_buy_title", lang).replace("{0}", itemName)
    } else {
        I18n.t("feed.dialog_use_title", lang).replace("{0}", itemName)
    }
    TeaPopupWindow(
        title = dialogTitle,
        windowTitle = dialogTitle,
        size = DpSize(340.dp, 220.dp),
        alwaysOnTop = true,
        theme = theme,
        langCode = lang,
        onDismiss = onDismiss,
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = if (request.mode == QuantityMode.BUY) {
                    I18n.t("feed.dialog_buy_sub", lang)
                        .replace("{0}", "${request.item.price}")
                        .replace("{1}", "${qty * request.item.price}")
                } else {
                    I18n.t("feed.dialog_use_sub", lang)
                        .replace("{0}", "$owned")
                        .replace("{1}", "$qty")
                },
                color = theme.onCard,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedButton(onClick = { qty = (qty - 1).coerceAtLeast(1) }) { Text("-") }
                Text(
                    text = "$qty",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = theme.onCard,
                    modifier = Modifier.width(36.dp),
                )
                OutlinedButton(onClick = { qty = (qty + 1).coerceAtMost(maxQty) }) { Text("+") }
                TextButton(onClick = { qty = 5.coerceAtMost(maxQty) }) { Text("5") }
                TextButton(onClick = { qty = maxQty }) { Text(I18n.t("feed.dialog_max", lang)) }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
            ) {
                TextButton(onClick = onDismiss) { Text(I18n.t("feed.dialog_cancel", lang)) }
                Button(
                    onClick = { onConfirm(qty) },
                ) {
                    Text(I18n.t("feed.dialog_confirm", lang), fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun FilterChipPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val theme = LocalAppTheme.current
    val lang = LocalAppLang.current
    Text(
        text = label,
        color = if (selected) theme.onPrimary else theme.onCard,
        fontSize = 12.sp,
        fontWeight = FontWeight.Bold,
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(if (selected) theme.primary else theme.card)
            .border(1.dp, if (selected) theme.primary else theme.borderColor, RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
    )
}

@Composable
internal fun BrothDropletIcon(modifier: Modifier = Modifier.size(14.dp)) {
    Canvas(modifier = modifier) {
        if (size.width <= 0f || size.height <= 0f) return@Canvas
        val px = size.width / 7f
        if (px <= 0f || px.isNaN()) return@Canvas
        fun block(gx: Int, gy: Int, gw: Int, gh: Int, color: Color) {
            drawRect(color, Offset(gx * px, gy * px), Size(gw * px, gh * px))
        }
        block(3, 0, 1, 2, Color(0xFFB86B25))
        block(2, 2, 3, 2, Color(0xFFD97925))
        block(1, 3, 5, 3, Color(0xFFD97925))
        block(2, 6, 3, 1, Color(0xFF9E531A))
        block(2, 4, 1, 1, Color(0xFFFFD180))
    }
}

@Composable
internal fun CategoryItemIcon(category: ShopCategory) {
    Canvas(modifier = Modifier.size(46.dp)) {
        if (size.width <= 0f || size.height <= 0f) return@Canvas
        val px = size.width / 12f
        if (px <= 0f || px.isNaN()) return@Canvas
        fun block(gx: Int, gy: Int, gw: Int, gh: Int, color: Color) {
            drawRect(color, Offset(gx * px, gy * px), Size(gw * px, gh * px))
        }
        when (category) {
            ShopCategory.FUEL -> {
                block(2, 7, 8, 3, Color(0xFF7A4B2A))
                block(4, 3, 4, 4, Color(0xFFE26A2C))
                block(5, 2, 2, 3, Color(0xFFFFB74D))
            }
            ShopCategory.BROTH_BASE -> {
                block(3, 3, 6, 6, Color(0xFF9E531A))
                block(4, 2, 4, 1, Color(0xFF6B3E2E))
                block(5, 5, 2, 2, Color(0xFFFFD180))
            }
            ShopCategory.FOOD -> {
                block(2, 6, 8, 3, Color(0xFFD9B89C))
                block(3, 3, 6, 4, Color(0xFFB46927))
                block(6, 5, 2, 1, Color(0xFF69AE49))
            }
            ShopCategory.GIFT -> {
                block(3, 4, 6, 6, Color(0xFFD97925))
                block(5, 4, 2, 6, Color(0xFFFFD180))
                block(3, 6, 6, 2, Color(0xFFFFD180))
            }
            ShopCategory.TONIC -> {
                block(4, 2, 4, 2, Color(0xFF8C5A3C))
                block(3, 4, 6, 6, Color(0xFF69AE49))
                block(5, 6, 2, 2, Color(0xFFFFFFFF))
            }
            ShopCategory.ACCESSORY -> {
                block(3, 5, 6, 4, Color(0xFFD6A84C))
                block(4, 3, 4, 2, Color(0xFFE87A4A))
                block(5, 6, 2, 2, Color(0xFFFFF8EC))
            }
            ShopCategory.MYSTERY -> {
                block(3, 3, 6, 7, Color(0xFF5A534F))
                block(5, 4, 2, 2, Color(0xFFFFD180))
                block(5, 7, 2, 2, Color(0xFFFFD180))
            }
        }
    }
}

@Composable
private fun SpacerPlaceholder(modifier: Modifier) {
    Box(modifier = modifier)
}
