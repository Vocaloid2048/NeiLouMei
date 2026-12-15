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
import com.voc2048.neiloumei.core.i18n.I18n
import com.voc2048.neiloumei.core.mod.LoadedMod
import com.voc2048.neiloumei.core.mod.ModFeature
import com.voc2048.neiloumei.core.mod.ModRegistry
import com.voc2048.neiloumei.core.model.PetState
import com.voc2048.neiloumei.mod.DesktopModLoader
import com.voc2048.neiloumei.mod.LoadedJarAddon
import com.voc2048.neiloumei.render.PetLayersCanvas
import java.awt.Desktop
import java.io.File
import javax.imageio.ImageIO

/**
 * 模組管理分頁：顯示本體內容 Mod 與掃描到的第三方 Mod，支援熱重載、開啟目錄與啟用／停用開關。
 * Mod Manager panel showing built-in core mod and external mods with reload, folder open, and enable toggles.
 */
@Composable
internal fun ModManagerPanel(
    state: PetState,
    mods: List<LoadedMod>,
    jarAddons: List<LoadedJarAddon> = emptyList(),
    onToggleMod: (String, Boolean) -> Unit,
    onRescanMods: () -> Unit,
) {
    val theme = LocalAppTheme.current
    val lang = LocalAppLang.current

    ModDirectoryCard(theme = theme, lang = lang, onRescanMods = onRescanMods)

    val jarIds = jarAddons.map { it.addon.id }.toSet()
    mods.filter { it.manifest.id !in jarIds }.forEach { mod ->
        ModItemCard(mod = mod, state = state, theme = theme, lang = lang, onToggleMod = onToggleMod)
    }

    jarAddons.forEach { jarEntry ->
        val a = jarEntry.addon
        val enabled = a.id !in state.disabledModIds
        val synthetic = LoadedMod(
            manifest = com.voc2048.neiloumei.core.mod.ModManifest(
                id = a.id,
                name = a.localizedName(lang),
                version = a.version,
                author = a.author,
                description = buildString {
                    append(a.localizedDescription(lang))
                    if (jarEntry.lastError != null) append(" [Error: ${jarEntry.lastError}]")
                },
                isBuiltin = false,
                customFeatureLabels = a.features,
            ),
            sourcePath = jarEntry.jarFile.parentFile?.absolutePath.orEmpty(),
        )
        ModItemCard(mod = synthetic, state = state, theme = theme, lang = lang, onToggleMod = onToggleMod)
    }

    ModSpecCard(theme = theme, lang = lang)
}

@Composable
private fun ModDirectoryCard(
    theme: AppThemePalette,
    lang: String,
    onRescanMods: () -> Unit,
) {
    val modsDir = DesktopModLoader.modsDirectory()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(theme.card)
            .border(1.dp, theme.borderColor, RoundedCornerShape(10.dp))
            .padding(14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(I18n.t("mods.dir_title", lang), fontSize = 14.sp, fontWeight = FontWeight.Bold, color = theme.onCard)
            Text(modsDir.absolutePath, fontSize = 11.sp, color = theme.mutedOnCard)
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
                Text(I18n.t("mods.open_dir", lang), fontWeight = FontWeight.Bold)
            }
            Button(
                onClick = onRescanMods,
                shape = RoundedCornerShape(8.dp),
            ) {
                Text(I18n.t("mods.rescan", lang), fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun ModItemCard(
    mod: LoadedMod,
    state: PetState,
    theme: AppThemePalette,
    lang: String,
    onToggleMod: (String, Boolean) -> Unit,
) {
    val m = mod.manifest
    val enabled = m.isBuiltin || m.id !in state.disabledModIds
    val isOfficial = m.isBuiltin || m.id == ModRegistry.SCHEDULE_MOD_ID
    val modName = when (m.id) {
        ModRegistry.BUILTIN_MOD_ID -> I18n.t("mods.core_name", lang)
        ModRegistry.SCHEDULE_MOD_ID -> m.name.ifBlank { I18n.t("mods.schedule_name", lang) }
        else -> m.name
    }
    val modDesc = when (m.id) {
        ModRegistry.BUILTIN_MOD_ID -> I18n.t("mods.core_desc", lang)
        ModRegistry.SCHEDULE_MOD_ID -> m.description.ifBlank { I18n.t("mods.schedule_desc", lang) }
        else -> m.description
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(theme.card)
            .border(1.dp, theme.borderColor, RoundedCornerShape(10.dp))
            .padding(14.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ModIconView(mod = mod, theme = theme)

        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(modName, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = theme.onCard)
                Text(
                    text = when {
                        m.isBuiltin -> I18n.t("mods.type_official_core", lang).replace("{0}", m.version)
                        isOfficial -> I18n.t("mods.type_official_addon", lang).replace("{0}", m.version)
                        else -> I18n.t("mods.type_third_party", lang).replace("{0}", m.version)
                    },
                    color = if (isOfficial) theme.primary else Color(0xFF4D8FD6),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(5.dp))
                        .background(theme.background)
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                )
            }
            if (modDesc.isNotBlank()) {
                Text(modDesc, fontSize = 12.sp, color = theme.mutedOnCard)
            }
            val metaText = if (isOfficial) {
                I18n.t("mods.meta_official", lang).replace("{0}", m.author)
            } else {
                I18n.t("mods.meta_third_party", lang)
                    .replace("{0}", m.author)
                    .replace("{1}", m.id)
                    .replace("{2}", "${mod.itemCount}")
                    .replace("{3}", "${mod.activityCount}")
                    .replace("{4}", "${mod.skinCount}")
            }
            Text(metaText, fontSize = 11.sp, color = theme.mutedOnCard)

            val categories = mod.detectedCategories()
            if (categories.isNotEmpty()) {
                @OptIn(ExperimentalLayoutApi::class)
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    categories.forEach { tag ->
                        val localizedTag = ModFeature.fromRawOrNull(tag)?.let {
                            I18n.t("mod_feature.${it.name.lowercase()}", lang)
                        } ?: tag
                        Text(
                            text = localizedTag,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = theme.onCard,
                            modifier = Modifier
                                .clip(RoundedCornerShape(5.dp))
                                .background(theme.background)
                                .border(1.dp, theme.borderColor, RoundedCornerShape(5.dp))
                                .padding(horizontal = 8.dp, vertical = 3.dp),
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

@Composable
private fun ModSpecCard(
    theme: AppThemePalette,
    lang: String,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(theme.card)
            .border(1.dp, theme.borderColor, RoundedCornerShape(10.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text = I18n.t("mods.spec_title", lang).replace("{0}", ModRegistry.CORE_VERSION),
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = theme.onCard,
        )
        Text(
            text = I18n.t("mods.spec_desc", lang),
            fontSize = 12.sp,
            color = theme.mutedOnCard,
        )
    }
}

@Composable
private fun ModIconView(mod: LoadedMod, theme: AppThemePalette) {
    val modifier = Modifier
        .size(72.dp)
        .clip(RoundedCornerShape(14.dp))
        .background(theme.background)
        .border(1.dp, theme.borderColor, RoundedCornerShape(14.dp))

    if (mod.manifest.isBuiltin) {
        Box(modifier = modifier, contentAlignment = Alignment.Center) {
            PetLayersCanvas(
                state = PetState(characterId = "tea_egg", containerId = "lou_mei_pot"),
                modifier = Modifier.size(56.dp),
            )
        }
        return
    }

    val iconBitmap: ImageBitmap? = remember(mod.manifest.id, mod.sourcePath, mod.manifest.iconFile) {
        if (mod.manifest.id == ModRegistry.SCHEDULE_MOD_ID) {
            runCatching {
                Thread.currentThread().contextClassLoader
                    .getResourceAsStream("schedule_mod_icon.png")
                    ?.use { ImageIO.read(it)?.toComposeImageBitmap() }
            }.getOrNull()
        } else if (mod.sourcePath.isBlank()) {
            null
        } else {
            runCatching {
                val f = File(mod.sourcePath, mod.manifest.iconFile)
                if (f.exists() && f.isFile) ImageIO.read(f)?.toComposeImageBitmap() else null
            }.getOrNull()
        }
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
