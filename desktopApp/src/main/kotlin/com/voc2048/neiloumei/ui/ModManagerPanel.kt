package com.voc2048.neiloumei.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.voc2048.neiloumei.core.mod.LoadedMod
import com.voc2048.neiloumei.core.mod.ModRegistry
import com.voc2048.neiloumei.core.model.PetState
import com.voc2048.neiloumei.mod.DesktopModLoader
import com.voc2048.neiloumei.render.PetLayersCanvas
import com.voc2048.neiloumei.render.skins.PetSkinRegistry
import java.awt.Desktop
import java.io.File
import javax.imageio.ImageIO
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * 模組管理分頁：顯示本體內容 Mod 與掃描到的第三方 Mod，支援熱重載、開啟目錄與啟用／停用開關。
 * Mod Manager panel showing built-in core mod and external mods with reload, folder open, and enable toggles.
 */
@Composable
internal fun ModManagerPanel(
    state: PetState,
    mods: List<LoadedMod>,
    onToggleMod: (String, Boolean) -> Unit,
    onRescanMods: () -> Unit,
) {
    val modsDir = DesktopModLoader.modsDirectory()

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xFFFFFDF9))
            .border(1.dp, Color(0xFFE0CEBA), RoundedCornerShape(10.dp))
            .padding(14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text("模組目錄（Mods）", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color(0xFF2B2118))
            Text(modsDir.absolutePath, fontSize = 11.sp, color = Color(0xFF6B5544))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = {
                    runCatching {
                        if (Desktop.isDesktopSupported()) {
                            Desktop.getDesktop().open(modsDir)
                        }
                    }
                },
                shape = RoundedCornerShape(8.dp),
            ) {
                Text("開啟資料夾", fontWeight = FontWeight.Bold)
            }
            Button(
                onClick = onRescanMods,
                shape = RoundedCornerShape(8.dp),
            ) {
                Text("重新掃描 Mod", fontWeight = FontWeight.Bold)
            }
        }
    }

    mods.forEach { mod ->
        val m = mod.manifest
        val enabled = m.isBuiltin || m.id !in state.disabledModIds
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0xFFFFFDF9))
                .border(1.dp, Color(0xFFE0CEBA), RoundedCornerShape(10.dp))
                .padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ModIconView(mod = mod)

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(m.name, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Color(0xFF2B2118))
                    Text(
                        text = if (m.isBuiltin) "核心內建 v${m.version}" else "第三方 v${m.version}",
                        color = if (m.isBuiltin) Color(0xFF9E531A) else Color(0xFF4D8FD6),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(5.dp))
                            .background(Color(0xFFF6EFE6))
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                }
                if (m.description.isNotBlank()) {
                    Text(m.description, fontSize = 12.sp, color = Color(0xFF5C4738))
                }
                val statsText = if (m.isBuiltin) {
                    "作者：${m.author} · 含 23 位角色、5 種承載物、12 種飾物與核心玩法"
                } else {
                    "作者：${m.author} · ID: ${m.id} · 道具 ${mod.itemCount} / 活動 ${mod.activityCount} / 皮膚 ${mod.skinCount}"
                }
                Text(statsText, fontSize = 11.sp, color = Color(0xFF7D6654))

                val categories = mod.detectedCategories()
                if (categories.isNotEmpty()) {
                    @OptIn(ExperimentalLayoutApi::class)
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        categories.forEach { tag ->
                            Text(
                                text = tag,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color(0xFF6B4226),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(Color(0xFFF3E6D8))
                                    .border(1.dp, Color(0xFFE0CEBA), RoundedCornerShape(4.dp))
                                    .padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                    }
                }
            }

            Switch(
                checked = enabled,
                enabled = !m.isBuiltin,
                onCheckedChange = { onToggleMod(m.id, it) },
            )
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xFFF9F4EE))
            .border(1.dp, Color(0xFFD4BEA7), RoundedCornerShape(10.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text = "第三方 Mod 標準規範（Core v${ModRegistry.CORE_VERSION}）",
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF4A382B),
        )
        Text(
            text = "於 Mods 資料夾下建立子資料夾並放入 `mod.json` 與 `icon.png`（建議 256×256），支援自訂 `items`（道具）、`activities`（活動）、`skins`（方團團皮膚）與 `features`（功能申報標籤）。詳細範例已自動產生於目錄內的 `MOD_SPEC.md`。",
            fontSize = 12.sp,
            color = Color(0xFF6B5544),
        )
    }
}

@Composable
private fun ModIconView(mod: LoadedMod) {
    val modifier = Modifier
        .size(72.dp)
        .clip(RoundedCornerShape(14.dp))
        .background(Color(0xFFF6EFE6))
        .border(1.dp, Color(0xFFD9C3AA), RoundedCornerShape(14.dp))

    if (mod.manifest.isBuiltin) {
        val ringSkins = remember {
            PetSkinRegistry.allOptions
                .map { it.first }
                .filter { it != "tea_egg" }
                .shuffled()
                .take(8)
        }
        Box(modifier = modifier, contentAlignment = Alignment.Center) {
            ringSkins.forEachIndexed { idx, skinId ->
                val angle = (idx * 45.0) * (PI / 180.0)
                val dx = (cos(angle) * 24.0).dp
                val dy = (sin(angle) * 24.0).dp
                PetLayersCanvas(
                    state = PetState(characterId = skinId, containerId = "none"),
                    modifier = Modifier.offset(x = dx, y = dy).size(18.dp),
                )
            }
            PetLayersCanvas(
                state = PetState(characterId = "tea_egg", containerId = "lou_mei_pot"),
                modifier = Modifier.size(34.dp),
            )
        }
        return
    }

    val iconBitmap: ImageBitmap? = remember(mod.sourcePath, mod.manifest.iconFile) {
        if (mod.sourcePath.isBlank()) null
        else runCatching {
            val f = File(mod.sourcePath, mod.manifest.iconFile)
            if (f.exists() && f.isFile) ImageIO.read(f)?.toComposeImageBitmap() else null
        }.getOrNull()
    }

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        if (iconBitmap != null) {
            Image(
                bitmap = iconBitmap,
                contentDescription = mod.manifest.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Text(
                text = mod.manifest.name.take(2),
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF9E531A),
            )
        }
    }
}
