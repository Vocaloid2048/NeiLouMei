package com.voc2048.neiloumei.ui

import androidx.compose.foundation.VerticalScrollbar
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.rememberScrollbarAdapter
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.voc2048.neiloumei.core.expedition.ActivityRules
import com.voc2048.neiloumei.core.expedition.ActivityType
import com.voc2048.neiloumei.core.expedition.ExpeditionLocation
import com.voc2048.neiloumei.core.i18n.I18n
import com.voc2048.neiloumei.core.mod.ModRegistry
import com.voc2048.neiloumei.core.model.PetState
import com.voc2048.neiloumei.core.schedule.ScheduleActionKind
import com.voc2048.neiloumei.core.schedule.ScheduleEntry
import com.voc2048.neiloumei.core.schedule.ScheduleOverlapResolver
import java.util.UUID
import kotlin.math.roundToInt

private data class TimetablePaletteItem(
    val actionKind: ScheduleActionKind,
    val targetId: String,
    val title: String,
    val subtitle: String,
    val bgColor: Color,
    val borderColor: Color,
)

private val DAY_LABELS_MON_FIRST = listOf(
    1 to "schedule.day_mon",
    2 to "schedule.day_tue",
    3 to "schedule.day_wed",
    4 to "schedule.day_thu",
    5 to "schedule.day_fri",
    6 to "schedule.day_sat",
    7 to "schedule.day_sun",
)

private val DAY_LABELS_SUN_FIRST = listOf(
    7 to "schedule.day_sun",
    1 to "schedule.day_mon",
    2 to "schedule.day_tue",
    3 to "schedule.day_wed",
    4 to "schedule.day_thu",
    5 to "schedule.day_fri",
    6 to "schedule.day_sat",
)

private val HOUR_HEIGHT_DP = 56.dp
private const val TOTAL_HOURS = 24

@Composable
internal fun SchedulePanel(
    state: PetState,
    onUpsertEntry: (ScheduleEntry) -> Unit,
    onReplaceAll: (List<ScheduleEntry>) -> Unit,
    onRemoveEntry: (String) -> Unit,
) {
    val theme = LocalAppTheme.current
    val lang = LocalAppLang.current
    val density = LocalDensity.current
    val hourHeightPx = with(density) { HOUR_HEIGHT_DP.toPx() }
    val timetableScroll = rememberScrollState()
    val paletteScroll = rememberScrollState()

    val dayLabels = if (state.weekStartsOnSunday) DAY_LABELS_SUN_FIRST else DAY_LABELS_MON_FIRST

    // 預設捲動到 08:00，方便立即瀏覽常用時段
    LaunchedEffect(Unit) {
        timetableScroll.scrollTo((8f * hourHeightPx).roundToInt())
    }

    val paletteItems = remember(state.disabledModIds, lang) {
        val perMinUnit = I18n.t("activity.per_min", lang)
        val minUnit = I18n.t("hud.min_unit", lang)
        buildList {
            ActivityType.entries.filterNot { it.isEndless }.forEachIndexed { idx, act ->
                val colors = listOf(
                    Color(0xFFDCEBF7) to Color(0xFF7CA7CC),
                    Color(0xFFDFF2D8) to Color(0xFF83B874),
                    Color(0xFFFCE9D2) to Color(0xFFD19552),
                    Color(0xFFEDE2F5) to Color(0xFF9F7EC2),
                )[idx % 4]
                add(
                    TimetablePaletteItem(
                        actionKind = ScheduleActionKind.ACTIVITY,
                        targetId = act.name,
                        title = I18n.t("act.${act.id}", lang),
                        subtitle = "${I18n.t("activity.tab_daily", lang)} · ${act.brothPerMin} ${I18n.t("hud.broth", lang)}$perMinUnit",
                        bgColor = colors.first,
                        borderColor = colors.second,
                    ),
                )
            }
            ModRegistry.activeCustomActivities(state.disabledModIds).forEach { custom ->
                add(
                    TimetablePaletteItem(
                        actionKind = ScheduleActionKind.ACTIVITY,
                        targetId = custom.id,
                        title = custom.title,
                        subtitle = "Mod · ${custom.brothPerMin} ${I18n.t("hud.broth", lang)}$perMinUnit",
                        bgColor = Color(0xFFE7F0FA),
                        borderColor = Color(0xFF6A94C4),
                    ),
                )
            }
            ExpeditionLocation.entries.forEach { loc ->
                add(
                    TimetablePaletteItem(
                        actionKind = ScheduleActionKind.EXPEDITION,
                        targetId = loc.name,
                        title = I18n.t("exp.${loc.id}", lang),
                        subtitle = "${I18n.t("activity.tab_expedition", lang)} · ${loc.durationsMinutes.firstOrNull() ?: 60} $minUnit",
                        bgColor = Color(0xFFF6E3DC),
                        borderColor = Color(0xFFC47A64),
                    ),
                )
            }
        }
    }

    var rootCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
    var trashCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
    val dayColumnCoords = remember { mutableStateMapOf<Int, LayoutCoordinates>() }

    var draggingItem by remember { mutableStateOf<TimetablePaletteItem?>(null) }
    var draggingExisting by remember { mutableStateOf<ScheduleEntry?>(null) }
    var dragPosInRoot by remember { mutableStateOf(Offset.Zero) }

    var editingEntry by remember { mutableStateOf<ScheduleEntry?>(null) }
    var pendingOverlapCandidate by remember { mutableStateOf<ScheduleEntry?>(null) }
    var pendingOverlapAffected by remember { mutableStateOf<List<ScheduleEntry>>(emptyList()) }

    fun resolveTargetTitle(entry: ScheduleEntry): String = when (entry.actionKind) {
        ScheduleActionKind.ACTIVITY ->
            ActivityType.entries.firstOrNull { it.name == entry.targetId }?.let { I18n.t("act.${it.id}", lang) }
                ?: ModRegistry.activeCustomActivities(state.disabledModIds).firstOrNull { it.id == entry.targetId }?.title
                ?: entry.targetId
        ScheduleActionKind.EXPEDITION ->
            ExpeditionLocation.entries.firstOrNull { it.name == entry.targetId }?.let { I18n.t("exp.${it.id}", lang) }
                ?: entry.targetId
    }

    fun estimateBrothForEntry(entry: ScheduleEntry): Int = when (entry.actionKind) {
        ScheduleActionKind.ACTIVITY -> {
            val perMin = ActivityType.entries.firstOrNull { it.name == entry.targetId }?.brothPerMin
                ?: ModRegistry.activeCustomActivities(state.disabledModIds).firstOrNull { it.id == entry.targetId }?.brothPerMin
                ?: 1.5
            (perMin * entry.durationMinutes * entry.multiplier).roundToInt()
        }
        ScheduleActionKind.EXPEDITION -> {
            val loc = ExpeditionLocation.entries.firstOrNull { it.name == entry.targetId }
            ((loc?.minReward ?: 20) + (loc?.maxReward ?: 40)) / 2
        }
    }

    fun resolveColors(entry: ScheduleEntry): Pair<Color, Color> {
        return paletteItems.firstOrNull { it.actionKind == entry.actionKind && it.targetId == entry.targetId }
            ?.let { it.bgColor to it.borderColor }
            ?: (Color(0xFFFCE9D2) to Color(0xFFD19552))
    }

    fun tryCommitEntry(candidate: ScheduleEntry) {
        val overlaps = ScheduleOverlapResolver.findOverlaps(state.scheduleEntries, candidate)
        if (overlaps.isNotEmpty()) {
            pendingOverlapCandidate = candidate
            pendingOverlapAffected = overlaps
        } else {
            onUpsertEntry(candidate)
        }
    }

    fun isInsideTrash(posInRoot: Offset): Boolean {
        val root = rootCoords ?: return false
        val tc = trashCoords ?: return false
        if (!root.isAttached || !tc.isAttached) return false
        val tl = tc.positionInRoot() - root.positionInRoot()
        val sz = tc.size
        return posInRoot.x >= tl.x && posInRoot.x <= tl.x + sz.width &&
            posInRoot.y >= tl.y && posInRoot.y <= tl.y + sz.height
    }

    fun computeDropSlot(posInRoot: Offset): Pair<Int, Int>? {
        val root = rootCoords ?: return null
        if (!root.isAttached) return null
        val rootWinPos = root.positionInRoot()
        for ((day, coords) in dayColumnCoords) {
            if (!coords.isAttached) continue
            val colTopLeft = coords.positionInRoot() - rootWinPos
            val colSize = coords.size
            if (posInRoot.x >= colTopLeft.x && posInRoot.x <= colTopLeft.x + colSize.width &&
                posInRoot.y >= colTopLeft.y && posInRoot.y <= colTopLeft.y + colSize.height
            ) {
                val relY = (posInRoot.y - colTopLeft.y).coerceAtLeast(0f)
                val rawMins = ((relY / hourHeightPx) * 60f).roundToInt()
                val snappedMins = ((rawMins / 30) * 30).coerceIn(0, 23 * 60 + 30)
                return day to snappedMins
            }
        }
        return null
    }

    val isDraggingAnything = draggingItem != null || draggingExisting != null
    val hoverTrash = remember(isDraggingAnything, dragPosInRoot) {
        isDraggingAnything && isInsideTrash(dragPosInRoot)
    }
    val hoverSlot = remember(isDraggingAnything, dragPosInRoot, hoverTrash) {
        if (isDraggingAnything && !hoverTrash) computeDropSlot(dragPosInRoot) else null
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .onGloballyPositioned { rootCoords = it },
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // 左側可拖曳活動／出遊列表 + 丟棄區
            Column(
                modifier = Modifier
                    .width(208.dp)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(10.dp))
                    .background(theme.card)
                    .border(1.dp, theme.borderColor, RoundedCornerShape(10.dp))
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(I18n.t("schedule.palette_title", lang), fontSize = 14.sp, fontWeight = FontWeight.Bold, color = theme.onCard)
                Text(
                    text = I18n.t("schedule.palette_desc", lang),
                    fontSize = 11.sp,
                    color = theme.mutedOnCard,
                )
                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(paletteScroll)
                            .padding(end = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        paletteItems.forEach { item ->
                            var itemTopLeft by remember { mutableStateOf(Offset.Zero) }
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(item.bgColor)
                                    .border(1.dp, item.borderColor, RoundedCornerShape(8.dp))
                                    .onGloballyPositioned { coords ->
                                        val rootPos = rootCoords?.positionInRoot() ?: Offset.Zero
                                        itemTopLeft = coords.positionInRoot() - rootPos
                                    }
                                    .pointerInput(item) {
                                        detectDragGestures(
                                            onDragStart = { startOffset ->
                                                draggingItem = item
                                                draggingExisting = null
                                                dragPosInRoot = itemTopLeft + startOffset
                                            },
                                            onDrag = { change, dragAmount ->
                                                change.consume()
                                                dragPosInRoot += dragAmount
                                            },
                                            onDragEnd = {
                                                val drop = computeDropSlot(dragPosInRoot)
                                                val droppedItem = draggingItem
                                                draggingItem = null
                                                if (drop != null && droppedItem != null) {
                                                    val (day, startMins) = drop
                                                    val candidate = ScheduleEntry(
                                                        id = UUID.randomUUID().toString().take(8),
                                                        hour = startMins / 60,
                                                        minute = startMins % 60,
                                                        actionKind = droppedItem.actionKind,
                                                        targetId = droppedItem.targetId,
                                                        durationMinutes = 60.coerceAtMost(24 * 60 - startMins).coerceAtLeast(30),
                                                        multiplier = 1,
                                                        enabled = true,
                                                        overrideActive = false,
                                                        dayOfWeek = day,
                                                    )
                                                    tryCommitEntry(candidate)
                                                }
                                            },
                                            onDragCancel = { draggingItem = null },
                                        )
                                    }
                                    .padding(horizontal = 10.dp, vertical = 7.dp),
                            ) {
                                Text(item.title, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color(0xFF2B2118))
                                Text(item.subtitle, fontSize = 10.sp, color = Color(0xFF5C4738))
                            }
                        }
                    }
                    VerticalScrollbar(
                        adapter = rememberScrollbarAdapter(paletteScroll),
                        modifier = Modifier.align(Alignment.CenterEnd).fillMaxHeight(),
                    )
                }

                // 丟棄區
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .onGloballyPositioned { trashCoords = it }
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (hoverTrash) Color(0xFFFFD8D4) else Color(0xFFFAF0EE))
                        .border(
                            width = if (hoverTrash) 2.dp else 1.dp,
                            color = if (hoverTrash) Color(0xFFD32F2F) else Color(0xFFE0B4AE),
                            shape = RoundedCornerShape(8.dp),
                        )
                        .padding(horizontal = 8.dp),
                ) {
                    Text(
                        text = if (hoverTrash) I18n.t("schedule.trash_active", lang) else I18n.t("schedule.trash_idle", lang),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFB53B30),
                        textAlign = TextAlign.Center,
                    )
                }
            }

            // 右側 7 天 Timetable 時間表
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(10.dp))
                    .background(theme.card)
                    .border(1.dp, theme.borderColor, RoundedCornerShape(10.dp))
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(I18n.t("schedule.grid_title", lang), fontSize = 14.sp, fontWeight = FontWeight.Bold, color = theme.onCard)
                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    ) {
                        item {
                            OutlinedButton(
                                onClick = {
                                    val monEntries = state.scheduleEntries.filter { it.dayOfWeek == 1 }
                                    if (monEntries.isNotEmpty()) {
                                        val others = state.scheduleEntries.filter { it.dayOfWeek !in 2..5 }
                                        val copied = (2..5).flatMap { d ->
                                            monEntries.map { e -> e.copy(id = UUID.randomUUID().toString().take(8), dayOfWeek = d) }
                                        }
                                        onReplaceAll(others + copied)
                                    }
                                },
                                shape = RoundedCornerShape(8.dp),
                            ) {
                                Text(
                                    I18n.t("schedule.btn_copy_mon_to_weekday", lang),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    softWrap = false,
                                )
                            }
                        }
                        item {
                            OutlinedButton(
                                onClick = {
                                    val firstDay = dayLabels.first().first
                                    val srcEntries = state.scheduleEntries.filter { it.dayOfWeek == firstDay }
                                    if (srcEntries.isNotEmpty()) {
                                        val copied = (1..7).flatMap { d ->
                                            srcEntries.map { e -> e.copy(id = UUID.randomUUID().toString().take(8), dayOfWeek = d) }
                                        }
                                        onReplaceAll(copied)
                                    }
                                },
                                shape = RoundedCornerShape(8.dp),
                            ) {
                                Text(
                                    I18n.t("schedule.btn_copy_first_to_daily", lang),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    softWrap = false,
                                )
                            }
                        }
                        item {
                            OutlinedButton(
                                onClick = { onReplaceAll(emptyList()) },
                                shape = RoundedCornerShape(8.dp),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFD9534F)),
                            ) {
                                Text(
                                    I18n.t("schedule.btn_clear_all", lang),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    softWrap = false,
                                )
                            }
                        }
                    }
                }

                // 星期表頭（於此處顯示當日累積時數與預估滷汁）
                Row(modifier = Modifier.fillMaxWidth().padding(end = 10.dp)) {
                    Box(modifier = Modifier.width(44.dp))
                    dayLabels.forEach { (day, labelKey) ->
                        val activeDayEntries = state.scheduleEntries
                            .filter { it.enabled && (it.dayOfWeek == day || it.dayOfWeek == 0) }
                        val dayBroth = activeDayEntries.sumOf { estimateBrothForEntry(it) }
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .weight(1f)
                                .border(0.5.dp, theme.borderColor)
                                .background(theme.background)
                                .padding(vertical = 4.dp),
                        ) {
                            Text(I18n.t(labelKey, lang), fontSize = 12.sp, fontWeight = FontWeight.Bold, color = theme.onCard)
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterHorizontally),
                            ) {
                                BrothDropletIcon(modifier = Modifier.size(12.dp))
                                Text(
                                    text = "$dayBroth",
                                    fontSize = 11.sp,
                                    color = theme.primary,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }
                }

                // 24 小時可捲動時間格
                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    val gridTotalHeight = HOUR_HEIGHT_DP * TOTAL_HOURS
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(timetableScroll)
                            .padding(end = 10.dp),
                    ) {
                        // 左側時間軸
                        Column(modifier = Modifier.width(44.dp).height(gridTotalHeight)) {
                            for (h in 0 until TOTAL_HOURS) {
                                Box(
                                    contentAlignment = Alignment.TopCenter,
                                    modifier = Modifier.fillMaxWidth().height(HOUR_HEIGHT_DP),
                                ) {
                                    Text(
                                        text = "${h.toString().padStart(2, '0')}:00",
                                        fontSize = 10.sp,
                                        color = Color(0xFF7D6654),
                                    )
                                }
                            }
                        }

                        // 7 天欄位（可右拖右放）
                        dayLabels.forEach { (day, _) ->
                            val dayEntries = state.scheduleEntries.filter { it.dayOfWeek == day || it.dayOfWeek == 0 }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(gridTotalHeight)
                                    .border(0.5.dp, Color(0xFFE6D9CA))
                                    .onGloballyPositioned { dayColumnCoords[day] = it },
                            ) {
                                // 小時與半小時格線
                                Column(modifier = Modifier.fillMaxSize()) {
                                    for (h in 0 until TOTAL_HOURS) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(HOUR_HEIGHT_DP / 2)
                                                .border(0.5.dp, Color(0xFFF0E6DA)),
                                        )
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(HOUR_HEIGHT_DP / 2)
                                                .border(0.5.dp, Color(0xFFF7F0E8)),
                                        )
                                    }
                                }

                                // 拖曳預覽框
                                if (hoverSlot != null && hoverSlot.first == day) {
                                    val previewDur = draggingExisting?.durationMinutes ?: 60
                                    val topDp = HOUR_HEIGHT_DP * (hoverSlot.second / 60f)
                                    val previewHeightDp = HOUR_HEIGHT_DP * (previewDur / 60f)
                                    Box(
                                        modifier = Modifier
                                            .offset(y = topDp)
                                            .fillMaxWidth()
                                            .height(previewHeightDp)
                                            .padding(horizontal = 2.dp)
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(Color(0x559E531A))
                                            .border(1.5.dp, Color(0xFF9E531A), RoundedCornerShape(6.dp)),
                                    )
                                }

                                // 已排程區塊（僅顯示活動名字，支援點擊編輯與右拖右放）
                                dayEntries.forEach { entry ->
                                    val topDp = HOUR_HEIGHT_DP * (entry.startMinutes / 60f)
                                    val blockHeightDp = (HOUR_HEIGHT_DP * ((entry.endMinutes - entry.startMinutes) / 60f))
                                        .coerceAtLeast(24.dp)
                                    val (bg, border) = resolveColors(entry)
                                    var blockTopLeft by remember(entry.id) { mutableStateOf(Offset.Zero) }
                                    val isBeingDragged = draggingExisting?.id == entry.id
                                    Box(
                                        contentAlignment = Alignment.CenterStart,
                                        modifier = Modifier
                                            .offset(y = topDp)
                                            .fillMaxWidth()
                                            .height(blockHeightDp)
                                            .padding(horizontal = 2.dp, vertical = 1.dp)
                                            .alpha(if (isBeingDragged) 0.35f else if (entry.enabled) 1f else 0.45f)
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(bg)
                                            .border(1.dp, border, RoundedCornerShape(6.dp))
                                            .onGloballyPositioned { coords ->
                                                val rootPos = rootCoords?.positionInRoot() ?: Offset.Zero
                                                blockTopLeft = coords.positionInRoot() - rootPos
                                            }
                                            .pointerInput(entry) {
                                                detectDragGestures(
                                                    onDragStart = { startOffset ->
                                                        draggingExisting = entry
                                                        draggingItem = null
                                                        dragPosInRoot = blockTopLeft + startOffset
                                                    },
                                                    onDrag = { change, dragAmount ->
                                                        change.consume()
                                                        dragPosInRoot += dragAmount
                                                    },
                                                    onDragEnd = {
                                                        val dragged = draggingExisting
                                                        val pos = dragPosInRoot
                                                        draggingExisting = null
                                                        if (dragged != null) {
                                                            if (isInsideTrash(pos)) {
                                                                onRemoveEntry(dragged.id)
                                                            } else {
                                                                computeDropSlot(pos)?.let { (newDay, newStartMins) ->
                                                                    val maxDur = (24 * 60 - newStartMins).coerceAtLeast(15)
                                                                    val moved = dragged.copy(
                                                                        dayOfWeek = newDay,
                                                                        hour = newStartMins / 60,
                                                                        minute = newStartMins % 60,
                                                                        durationMinutes = dragged.durationMinutes.coerceAtMost(maxDur),
                                                                    )
                                                                    tryCommitEntry(moved)
                                                                }
                                                            }
                                                        }
                                                    },
                                                    onDragCancel = { draggingExisting = null },
                                                )
                                            }
                                            .clickable { editingEntry = entry }
                                            .padding(horizontal = 6.dp, vertical = 3.dp),
                                    ) {
                                        Text(
                                            text = resolveTargetTitle(entry),
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFF2B2118),
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    VerticalScrollbar(
                        adapter = rememberScrollbarAdapter(timetableScroll),
                        modifier = Modifier.align(Alignment.CenterEnd).fillMaxHeight(),
                    )
                }
            }
        }

        // 拖曳跟隨浮動卡
        val activeDragTitle = draggingItem?.title ?: draggingExisting?.let { resolveTargetTitle(it) }
        val activeDragBg = draggingItem?.bgColor ?: draggingExisting?.let { resolveColors(it).first }
        if (activeDragTitle != null && activeDragBg != null) {
            Box(
                modifier = Modifier
                    .offset {
                        IntOffset(
                            (dragPosInRoot.x - 60f).roundToInt(),
                            (dragPosInRoot.y - 18f).roundToInt(),
                        )
                    }
                    .clip(RoundedCornerShape(8.dp))
                    .background(activeDragBg.copy(alpha = 0.92f))
                    .border(
                        1.5.dp,
                        if (hoverTrash) Color(0xFFD32F2F) else Color(0xFF9E531A),
                        RoundedCornerShape(8.dp),
                    )
                    .padding(horizontal = 10.dp, vertical = 6.dp),
            ) {
                Text(
                    text = if (hoverTrash) I18n.t("schedule.drag_delete_prefix", lang) + activeDragTitle else activeDragTitle,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF2B2118),
                )
            }
        }
    }

    // 點擊時間表項目編輯彈窗
    editingEntry?.let { current ->
        var editDay by remember(current.id) { mutableIntStateOf(current.dayOfWeek.coerceIn(1, 7)) }
        var editHour by remember(current.id) { mutableStateOf(current.hour.toString().padStart(2, '0')) }
        var editMinute by remember(current.id) { mutableStateOf(current.minute.toString().padStart(2, '0')) }
        var editDuration by remember(current.id) { mutableIntStateOf(current.durationMinutes) }
        var editMult by remember(current.id) { mutableIntStateOf(current.multiplier) }
        var editEnabled by remember(current.id) { mutableStateOf(current.enabled) }
        var editOverride by remember(current.id) { mutableStateOf(current.overrideActive) }
        val maxMult = ActivityRules.maxMultiplier(state.levelProgress.level)

        val dialogTitle = I18n.t("schedule.edit_dialog_title", lang).replace("{0}", resolveTargetTitle(current))
        TeaPopupWindow(
            title = dialogTitle,
            windowTitle = dialogTitle,
            size = DpSize(440.dp, 460.dp),
            alwaysOnTop = true,
            theme = theme,
            langCode = lang,
            onDismiss = { editingEntry = null },
        ) {
            Column(
                modifier = Modifier.fillMaxSize().padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                @OptIn(ExperimentalLayoutApi::class)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    dayLabels.forEach { (d, labelKey) ->
                        val selected = editDay == d
                        Text(
                            text = I18n.t(labelKey, lang),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (selected) theme.onPrimary else theme.onCard,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (selected) theme.primary else theme.background)
                                .border(1.dp, theme.borderColor, RoundedCornerShape(6.dp))
                                .clickable { editDay = d }
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = editHour,
                        onValueChange = { if (it.length <= 2 && it.all(Char::isDigit)) editHour = it },
                        label = { Text(I18n.t("schedule.edit_label_hour", lang)) },
                        singleLine = true,
                        modifier = Modifier.width(80.dp),
                    )
                    Text(":", fontWeight = FontWeight.Bold, color = theme.onCard)
                    OutlinedTextField(
                        value = editMinute,
                        onValueChange = { if (it.length <= 2 && it.all(Char::isDigit)) editMinute = it },
                        label = { Text(I18n.t("schedule.edit_label_minute", lang)) },
                        singleLine = true,
                        modifier = Modifier.width(80.dp),
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(I18n.t("schedule.edit_label_duration", lang), fontSize = 12.sp, fontWeight = FontWeight.Bold, color = theme.onCard)
                    listOf(30, 60, 90, 120, 180).forEach { mins ->
                        val selected = editDuration == mins
                        Text(
                            text = if (mins < 60) "$mins ${I18n.t("activity.unit_min", lang)}" else if (mins % 60 == 0) "${mins / 60}h" else "${mins / 60.0}h",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (selected) theme.onPrimary else theme.onCard,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (selected) theme.primary else theme.background)
                                .border(1.dp, theme.borderColor, RoundedCornerShape(6.dp))
                                .clickable { editDuration = mins }
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                }

                if (current.actionKind == ScheduleActionKind.ACTIVITY && maxMult > 1) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(I18n.t("schedule.edit_label_multiplier", lang), fontSize = 12.sp, fontWeight = FontWeight.Bold, color = theme.onCard)
                        (1..maxMult.coerceAtMost(5)).forEach { m ->
                            val selected = editMult == m
                            Text(
                                text = "x$m",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (selected) theme.onPrimary else theme.onCard,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (selected) theme.primary else theme.background)
                                    .border(1.dp, theme.borderColor, RoundedCornerShape(6.dp))
                                    .clickable { editMult = m }
                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Switch(checked = editEnabled, onCheckedChange = { editEnabled = it })
                    Text(I18n.t("schedule.edit_enable_switch", lang), fontSize = 12.sp, color = theme.onCard)
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Switch(checked = editOverride, onCheckedChange = { editOverride = it })
                    Text(I18n.t("schedule.edit_override_switch", lang), fontSize = 12.sp, color = theme.onCard)
                }

                Spacer(modifier = Modifier.weight(1f))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                ) {
                    OutlinedButton(
                        onClick = {
                            onRemoveEntry(current.id)
                            editingEntry = null
                        },
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFD9534F)),
                        shape = RoundedCornerShape(8.dp),
                    ) {
                        Text(I18n.t("schedule.btn_delete", lang), maxLines = 1, softWrap = false)
                    }
                    OutlinedButton(
                        onClick = { editingEntry = null },
                        shape = RoundedCornerShape(8.dp),
                    ) {
                        Text(I18n.t("schedule.btn_cancel", lang), maxLines = 1, softWrap = false)
                    }
                    Button(
                        onClick = {
                            val h = (editHour.toIntOrNull() ?: current.hour).coerceIn(0, 23)
                            val m = (editMinute.toIntOrNull() ?: current.minute).coerceIn(0, 59)
                            val maxDur = (24 * 60 - (h * 60 + m)).coerceAtLeast(15)
                            val updated = current.copy(
                                dayOfWeek = editDay,
                                hour = h,
                                minute = m,
                                durationMinutes = editDuration.coerceIn(15, maxDur),
                                multiplier = editMult.coerceIn(1, maxMult),
                                enabled = editEnabled,
                                overrideActive = editOverride,
                            )
                            editingEntry = null
                            tryCommitEntry(updated)
                        },
                        shape = RoundedCornerShape(8.dp),
                    ) {
                        Text(I18n.t("schedule.btn_save", lang), maxLines = 1, softWrap = false)
                    }
                }
            }
        }
    }

    // 重疊時段二次確認對話框
    pendingOverlapCandidate?.let { candidate ->
        val overlapTitle = I18n.t("schedule.overlap_title", lang)
        TeaPopupWindow(
            title = overlapTitle,
            windowTitle = overlapTitle,
            size = DpSize(420.dp, 280.dp),
            alwaysOnTop = true,
            theme = theme,
            langCode = lang,
            onDismiss = {
                pendingOverlapCandidate = null
                pendingOverlapAffected = emptyList()
            },
        ) {
            Column(
                modifier = Modifier.fillMaxSize().padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = I18n.t("schedule.overlap_msg", lang).replace("{0}", resolveTargetTitle(candidate)).replace("{1}", candidate.formattedRange),
                    fontSize = 13.sp,
                    color = theme.onCard,
                )
                pendingOverlapAffected.forEach { old ->
                    Text(
                        text = "• ${resolveTargetTitle(old)} (${old.formattedRange})",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = theme.primary,
                    )
                }
                Spacer(modifier = Modifier.weight(1f))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                ) {
                    OutlinedButton(
                        onClick = {
                            pendingOverlapCandidate = null
                            pendingOverlapAffected = emptyList()
                        },
                        shape = RoundedCornerShape(8.dp),
                    ) {
                        Text(I18n.t("schedule.btn_cancel", lang), maxLines = 1, softWrap = false)
                    }
                    Button(
                        onClick = {
                            onUpsertEntry(candidate)
                            pendingOverlapCandidate = null
                            pendingOverlapAffected = emptyList()
                        },
                        shape = RoundedCornerShape(8.dp),
                    ) {
                        Text(I18n.t("schedule.overlap_btn_confirm", lang), maxLines = 1, softWrap = false)
                    }
                }
            }
        }
    }
}
