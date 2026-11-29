package cc.ctkplayground.steamtracker.ui.gunpla

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import cc.ctkplayground.steamtracker.R

/**
 * Canonical runner color chips. Mirrors the web app's `lib/gunpla-colors.ts` so both
 * clients read and write the same "white / red" text.
 */
data class GunplaColorPreset(
    val id: String,
    val argb: Long,
    @StringRes val labelRes: Int,
    val bordered: Boolean = false,
    /** Alternate spellings (Thai/English) that map to this preset when parsing free text. */
    val aliases: List<String> = emptyList(),
)

val GUNPLA_COLOR_PRESETS: List<GunplaColorPreset> = listOf(
    GunplaColorPreset("white", 0xFFF4F4F5, R.string.gunpla_color_white, bordered = true, aliases = listOf("ขาว")),
    GunplaColorPreset("gray", 0xFFA1A1AA, R.string.gunpla_color_gray, aliases = listOf("grey", "เทา")),
    GunplaColorPreset(
        "darkGray", 0xFF3F3F46, R.string.gunpla_color_dark_gray,
        aliases = listOf("dark grey", "dark-gray", "เทาเข้ม", "black", "ดำ"),
    ),
    GunplaColorPreset("red", 0xFFDC2626, R.string.gunpla_color_red, aliases = listOf("แดง")),
    GunplaColorPreset("blue", 0xFF2563EB, R.string.gunpla_color_blue, aliases = listOf("น้ำเงิน", "ฟ้า")),
    GunplaColorPreset("yellow", 0xFFEAB308, R.string.gunpla_color_yellow, aliases = listOf("เหลือง")),
    GunplaColorPreset("green", 0xFF16A34A, R.string.gunpla_color_green, aliases = listOf("เขียว")),
    GunplaColorPreset("orange", 0xFFEA580C, R.string.gunpla_color_orange, aliases = listOf("ส้ม")),
    GunplaColorPreset("purple", 0xFF7C3AED, R.string.gunpla_color_purple, aliases = listOf("ม่วง")),
    GunplaColorPreset("pink", 0xFFDB2777, R.string.gunpla_color_pink, aliases = listOf("ชมพู")),
    GunplaColorPreset("brown", 0xFF92400E, R.string.gunpla_color_brown, aliases = listOf("น้ำตาล")),
    GunplaColorPreset(
        "clear", 0xFFE0F2FE, R.string.gunpla_color_clear, bordered = true,
        aliases = listOf("ใส", "translucent", "transparent"),
    ),
    GunplaColorPreset(
        "gold", 0xFFD4A017, R.string.gunpla_color_gold,
        aliases = listOf("ทอง", "chrome", "metallic"),
    ),
    GunplaColorPreset("silver", 0xFFC0C0C0, R.string.gunpla_color_silver, bordered = true, aliases = listOf("เงิน")),
)

private val PRESET_BY_KEY: Map<String, GunplaColorPreset> = buildMap {
    for (preset in GUNPLA_COLOR_PRESETS) {
        put(preset.id.lowercase(), preset)
        for (alias in preset.aliases) put(alias.lowercase(), preset)
    }
}

private val SEPARATORS = Regex("[/|,]+")

data class ParsedRunnerColors(
    val presetIds: List<String>,
    val custom: List<String>,
)

private fun normalizeToken(raw: String): String = raw.trim().replace(Regex("\\s+"), " ")

/** Splits stored text into chip ids and free-text labels. */
fun parseRunnerColors(value: String?): ParsedRunnerColors {
    val tokens = (value ?: "").split(SEPARATORS).map(::normalizeToken).filter { it.isNotEmpty() }
    val presetIds = mutableListOf<String>()
    val custom = mutableListOf<String>()
    val seenPreset = mutableSetOf<String>()
    val seenCustom = mutableSetOf<String>()
    for (token in tokens) {
        val preset = PRESET_BY_KEY[token.lowercase()]
        if (preset != null) {
            if (seenPreset.add(preset.id)) presetIds += preset.id
            continue
        }
        if (seenCustom.add(token.lowercase())) custom += token
    }
    return ParsedRunnerColors(presetIds, custom)
}

/** Stores as slash-separated preset ids followed by custom labels. */
fun formatRunnerColors(presetIds: List<String>, custom: List<String>): String {
    val parts = mutableListOf<String>()
    val seen = mutableSetOf<String>()
    for (id in presetIds) {
        val preset = GUNPLA_COLOR_PRESETS.firstOrNull { it.id == id } ?: continue
        if (seen.add(preset.id)) parts += preset.id
    }
    for (raw in custom) {
        val token = normalizeToken(raw)
        if (token.isEmpty()) continue
        val preset = PRESET_BY_KEY[token.lowercase()]
        if (preset != null) {
            if (seen.add(preset.id)) parts += preset.id
            continue
        }
        if (seen.add(token.lowercase())) parts += token
    }
    return parts.joinToString(" / ").take(200)
}

/**
 * Preset color chips plus a free-text field for anything else. The stored value is the same
 * text the web app uses, so the two clients stay compatible.
 */
@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun RunnerColorPicker(
    value: String,
    enabled: Boolean,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var selectedIds by remember { mutableStateOf(parseRunnerColors(value).presetIds) }
    var customText by remember {
        mutableStateOf(parseRunnerColors(value).custom.joinToString(" / "))
    }

    fun emit() {
        val custom = customText.split(SEPARATORS)
        onValueChange(formatRunnerColors(selectedIds, custom))
    }

    // Resync only when the stored value changes from outside (e.g. after a save or reset),
    // so typing separators like "/" is not overwritten while the user edits.
    LaunchedEffect(value) {
        val current = formatRunnerColors(selectedIds, customText.split(SEPARATORS))
        if (current != value) {
            val parsed = parseRunnerColors(value)
            selectedIds = parsed.presetIds
            customText = parsed.custom.joinToString(" / ")
        }
    }

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            GUNPLA_COLOR_PRESETS.forEach { preset ->
                val selected = preset.id in selectedIds
                FilterChip(
                    selected = selected,
                    enabled = enabled,
                    onClick = {
                        selectedIds = if (selected) selectedIds - preset.id else selectedIds + preset.id
                        emit()
                    },
                    label = { Text(stringResource(preset.labelRes)) },
                    leadingIcon = {
                        Box(
                            Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(Color(preset.argb))
                                .then(
                                    if (preset.bordered) {
                                        Modifier.border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
                                    } else {
                                        Modifier
                                    },
                                ),
                        )
                    },
                )
            }
        }
        OutlinedTextField(
            value = customText,
            onValueChange = {
                customText = it
                emit()
            },
            label = { Text(stringResource(R.string.gunpla_color_other)) },
            placeholder = { Text(stringResource(R.string.gunpla_color_custom_hint)) },
            singleLine = true,
            enabled = enabled,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
