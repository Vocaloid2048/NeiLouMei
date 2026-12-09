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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.rememberScrollbarAdapter
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.voc2048.neiloumei.core.expedition.ActivityRules
import com.voc2048.neiloumei.core.expedition.ActivityType
import com.voc2048.neiloumei.core.expedition.ExpeditionLocation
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

private val DAY_LABELS = listOf(
    1 to "週一",
    2 to "週二",
    3 to "週三",
    4 to "週四",
    5 to "週五",
    6 to "週六",
    7 to "週日",
)

private val HOUR_HEIGHT_DP = 40.dp
private const val TOTAL_HOURS = 24

@Composable
internal fun SchedulePanel(
    state: PetState,
    onUpsertEntry: (ScheduleEntry) -> Unit,
    onReplaceAll: (List<ScheduleEntry>) -> Unit,
    onRemoveEntry: (String) -> Unit,
) {
    val density = LocalDensity.current
    val hourHeightPx = with(density) { HOUR_HEIGHT_DP.toPx() }
    val timetableScroll = rememberScrollState()
    val paletteScroll = rememberScrollState()

    // 預設捲動到 08:00，方便立即瀏覽常用時段
    LaunchedEffect(Unit) {
        timetableScroll.scrollTo((8f * hourHeightPx).roundToInt())
    }

    val paletteItems = remember(state.disabledModIds) {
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
                        title = act.title,
                        subtitle = "日常 · ${act.brothPerMin} 滷汁/分",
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
                        subtitle = "Mod · ${custom.brothPerMin} 滷汁/分",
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
                        title = loc.title,
                        subtitle = "出遊 · 建議 ${loc.durationsMinutes.firstOrNull() ?: 60} 分",
                        bgColor = Color(0xFFF6E3DC),
                        borderColor = Color(0xFFC47A64),
                    ),
                )
            }
        }
    }

    var rootCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
    val dayColumnCoords = remember { mutableStateMapOf<Int, LayoutCoordinates>() }

    var draggingItem by remember { mutableStateOf<TimetablePaletteItem?>(null) }
    var dragPosInRoot by remember { mutableStateOf(Offset.Zero) }

    var editingEntry by remember { mutableStateOf<ScheduleEntry?>(null) }
    var pendingOverlapCandidate by remember { mutableStateOf<ScheduleEntry?>(null) }
    var pendingOverlapAffected by remember { mutableStateOf<List<ScheduleEntry>>(emptyList()) }

    fun resolveTargetTitle(entry: ScheduleEntry): String = when (entry.actionKind) {
        ScheduleActionKind.ACTIVITY ->
            ActivityType.entries.firstOrNull { it.name == entry.targetId }?.title
                ?: ModRegistry.activeCustomActivities(state.disabledModIds).firstOrNull { it.id == entry.targetId }?.title
                ?: entry.targetId
        ScheduleActionKind.EXPEDITION ->
            ExpeditionLocation.entries.firstOrNull { it.name == entry.targetId }?.title ?: entry.targetId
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

    // 計算拖曳懸停目標日與 30 分鐘對齊時段
    fun computeDropSlot(posInRoot: Offset): Pair<Int, Int>? {
        val root = rootCoords ?: return null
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

    val hoverSlot = remember(draggingItem, dragPosInRoot) {
        if (draggingItem != null) computeDropSlot(dragPosInRoot) else null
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
            // 左側可拖曳活動／出遊列表
            Column(
                modifier = Modifier
                    .width(208.dp)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFFFFFDF9))
                    .border(1.dp, Color(0xFFE0CEBA), RoundedCornerShape(10.dp))
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text("活動與出遊項目", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color(0xFF2B2118))
                Text(
                    text = "按住拖曳至右側時間表，或點擊已排程方塊編輯。",
                    fontSize = 11.sp,
                    color = Color(0xFF7D6654),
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
            }

            // 右側 7 天 Timetable 時間表
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFFFFFDF9))
                    .border(1.dp, Color(0xFFE0CEBA), RoundedCornerShape(10.dp))
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("週課表時間表 (00:00 – 24:00)", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color(0xFF2B2118))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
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
                            Text("複製週一至週間", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = {
                                val monEntries = state.scheduleEntries.filter { it.dayOfWeek == 1 }
                                if (monEntries.isNotEmpty()) {
                                    val copied = (1..7).flatMap { d ->
                                        monEntries.map { e -> e.copy(id = UUID.randomUUID().toString().take(8), dayOfWeek = d) }
                                    }
                                    onReplaceAll(copied)
                                }
                            },
                            shape = RoundedCornerShape(8.dp),
                        ) {
                            Text("複製週一至每日", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = { onReplaceAll(emptyList()) },
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFB53B30)),
                        ) {
                            Text("清空", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                // 星期表頭
                Row(modifier = Modifier.fillMaxWidth().padding(end = 10.dp)) {
                    Box(modifier = Modifier.width(44.dp))
                    DAY_LABELS.forEach { (day, label) ->
                        val dayHours = state.scheduleEntries
                            .filter { it.enabled && (it.dayOfWeek == day || it.dayOfWeek == 0) }
                            .sumOf { it.durationMinutes } / 60.0
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .weight(1f)
                                .border(0.5.dp, Color(0xFFE6D9CA))
                                .background(Color(0xFFF6EFE6))
                                .padding(vertical = 4.dp),
                        ) {
                            Text(label, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFF2B2118))
                            Text(
                                text = String.format("%.1fh", dayHours),
                                fontSize = 10.sp,
                                color = Color(0xFF7D6654),
                            )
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

                        // 週一～週日 7 欄
                        DAY_LABELS.forEach { (day, _) ->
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
                                    val topDp = HOUR_HEIGHT_DP * (hoverSlot.second / 60f)
                                    Box(
                                        modifier = Modifier
                                            .offset(y = topDp)
                                            .fillMaxWidth()
                                            .height(HOUR_HEIGHT_DP)
                                            .padding(horizontal = 2.dp)
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(Color(0x559E531A))
                                            .border(1.5.dp, Color(0xFF9E531A), RoundedCornerShape(6.dp)),
                                    )
                                }

                                // 已排程區塊
                                dayEntries.forEach { entry ->
                                    val topDp = HOUR_HEIGHT_DP * (entry.startMinutes / 60f)
                                    val blockHeightDp = (HOUR_HEIGHT_DP * ((entry.endMinutes - entry.startMinutes) / 60f))
                                        .coerceAtLeast(18.dp)
                                    val (bg, border) = resolveColors(entry)
                                    Column(
                                        modifier = Modifier
                                            .offset(y = topDp)
                                            .fillMaxWidth()
                                            .height(blockHeightDp)
                                            .padding(horizontal = 2.dp, vertical = 1.dp)
                                            .alpha(if (entry.enabled) 1f else 0.45f)
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(bg)
                                            .border(1.dp, border, RoundedCornerShape(6.dp))
                                            .clickable { editingEntry = entry }
                                            .padding(horizontal = 4.dp, vertical = 2.dp),
                                    ) {
                                        Text(
                                            text = resolveTargetTitle(entry),
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFF2B2118),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        if (blockHeightDp >= 30.dp) {
                                            Text(
                                                text = "${entry.formattedRange} · x${entry.multiplier}",
                                                fontSize = 9.sp,
                                                color = Color(0xFF4A382B),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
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
        val activeDrag = draggingItem
        if (activeDrag != null) {
            Box(
                modifier = Modifier
                    .offset {
                        IntOffset(
                            (dragPosInRoot.x - 60f).roundToInt(),
                            (dragPosInRoot.y - 18f).roundToInt(),
                        )
                    }
                    .clip(RoundedCornerShape(8.dp))
                    .background(activeDrag.bgColor.copy(alpha = 0.92f))
                    .border(1.5.dp, Color(0xFF9E531A), RoundedCornerShape(8.dp))
                    .padding(horizontal = 10.dp, vertical = 6.dp),
            ) {
                Text(activeDrag.title, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFF2B2118))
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

        AlertDialog(
            onDismissRequest = { editingEntry = null },
            title = { Text("編輯排程：${resolveTargetTitle(current)}", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    @OptIn(ExperimentalLayoutApi::class)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        DAY_LABELS.forEach { (d, lbl) ->
                            val selected = editDay == d
                            Text(
                                text = lbl,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (selected) Color(0xFFFFFBF5) else Color(0xFF4A382B),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (selected) Color(0xFF9E531A) else Color(0xFFF6EFE6))
                                    .clickable { editDay = d }
                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = editHour,
                            onValueChange = { if (it.length <= 2 && it.all(Char::isDigit)) editHour = it },
                            label = { Text("時") },
                            singleLine = true,
                            modifier = Modifier.width(80.dp),
                        )
                        Text(":", fontWeight = FontWeight.Bold)
                        OutlinedTextField(
                            value = editMinute,
                            onValueChange = { if (it.length <= 2 && it.all(Char::isDigit)) editMinute = it },
                            label = { Text("分") },
                            singleLine = true,
                            modifier = Modifier.width(80.dp),
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("時長：", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        listOf(30, 60, 90, 120, 180).forEach { mins ->
                            val selected = editDuration == mins
                            Text(
                                text = if (mins < 60) "${mins}分" else "${mins / 60.0}h".removeSuffix(".0h") + if (mins % 60 == 0) "h" else "",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (selected) Color(0xFFFFFBF5) else Color(0xFF4A382B),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (selected) Color(0xFF9E531A) else Color(0xFFF6EFE6))
                                    .clickable { editDuration = mins }
                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }
                    }

                    if (current.actionKind == ScheduleActionKind.ACTIVITY && maxMult > 1) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text("倍率：", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            (1..maxMult.coerceAtMost(5)).forEach { m ->
                                val selected = editMult == m
                                Text(
                                    text = "x$m",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (selected) Color(0xFFFFFBF5) else Color(0xFF4A382B),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(if (selected) Color(0xFF9E531A) else Color(0xFFF6EFE6))
                                        .clickable { editMult = m }
                                        .padding(horizontal = 8.dp, vertical = 4.dp),
                                )
                            }
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Switch(checked = editEnabled, onCheckedChange = { editEnabled = it })
                        Text("啟用此排程", fontSize = 12.sp)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Switch(checked = editOverride, onCheckedChange = { editOverride = it })
                        Text("觸發時若已有活動進行中，自動切換", fontSize = 12.sp)
                    }
                }
            },
            confirmButton = {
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
                ) {
                    Text("儲存")
                }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            onRemoveEntry(current.id)
                            editingEntry = null
                        },
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFB53B30)),
                    ) {
                        Text("刪除")
                    }
                    OutlinedButton(onClick = { editingEntry = null }) {
                        Text("取消")
                    }
                }
            },
        )
    }

    // 重疊時段二次確認對話框
    pendingOverlapCandidate?.let { candidate ->
        AlertDialog(
            onDismissRequest = {
                pendingOverlapCandidate = null
                pendingOverlapAffected = emptyList()
            },
            title = { Text("時段重疊確認", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "「${resolveTargetTitle(candidate)} (${candidate.formattedRange})」與以下現有行程重疊，確認後將以新行程佔用重疊時段並自動裁切／移除受影響的舊行程：",
                        fontSize = 13.sp,
                    )
                    pendingOverlapAffected.forEach { old ->
                        Text(
                            text = "• ${resolveTargetTitle(old)} (${old.formattedRange})",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFF9E531A),
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpsertEntry(candidate)
                        pendingOverlapCandidate = null
                        pendingOverlapAffected = emptyList()
                    },
                ) {
                    Text("確認佔用重疊時段")
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = {
                        pendingOverlapCandidate = null
                        pendingOverlapAffected = emptyList()
                    },
                ) {
                    Text("取消")
                }
            },
        )
    }
}
