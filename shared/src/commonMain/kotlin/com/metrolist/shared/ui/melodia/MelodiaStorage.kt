package com.metrolist.shared.ui.melodia

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.calculating
import com.metrolist.shared.generated.resources.melodia_storage_used
import com.metrolist.shared.ui.icons.MetrolistIcons
import com.metrolist.shared.ui.utils.rememberFileSizeFormatter
import org.jetbrains.compose.resources.stringResource

@Immutable
class MelodiaStorageShare(
    val label: String,
    val hint: String,
    val bytes: Long,
    val clearLabel: String,
    val onClear: () -> Unit,
)

/** As músicas descarregadas são o que interessa guardar, por isso só elas levam o verde. */
private val ShareColors = listOf(MelodiaColors.Accent, Color(0xFFB3B3B3), Color(0xFF6A6A6A))

/** Uma só barra dividida pelo que ocupa espaço, e por baixo a legenda, que também serve para apagar. */
@Composable
fun MelodiaStorageOverview(
    shares: List<MelodiaStorageShare>,
    loading: Boolean,
) {
    val format = rememberFileSizeFormatter()
    val calculating = stringResource(Res.string.calculating)
    val total = if (loading) 0L else shares.sumOf { it.bytes }
    val filled by animateFloatAsState(if (total > 0) 1f else 0f, tween(400))
    Column {
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                stringResource(Res.string.melodia_storage_used),
                color = Color.White,
                fontSize = 18.sp,
                lineHeight = 24.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f),
            )
            Text(if (loading) calculating else format(total), color = MelodiaColors.Muted, fontSize = 16.sp, lineHeight = 22.sp)
        }
        Spacer(Modifier.height(14.dp))
        Canvas(
            Modifier
                .fillMaxWidth()
                .height(10.dp)
                .clip(CircleShape)
                .background(MelodiaColors.Raised),
        ) {
            if (total <= 0) return@Canvas
            val gap = 2.dp.toPx()
            val visible = shares.withIndex().filter { it.value.bytes > 0 }
            // O que é muito pequeno fica com uma ponta à vista, para a legenda ter sempre par na barra.
            val widths = visible.map { maxOf(size.width * it.value.bytes / total, 4.dp.toPx()) }
            val scale = (size.width - gap * (visible.size - 1)) / widths.sum() * filled
            var x = 0f
            visible.forEachIndexed { index, share ->
                val width = widths[index] * scale
                drawRect(ShareColors[share.index % ShareColors.size], Offset(x, 0f), Size(width, size.height))
                x += width + gap
            }
        }
        Spacer(Modifier.height(10.dp))
        shares.forEachIndexed { index, share ->
            Row(Modifier.fillMaxWidth().heightIn(min = 60.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(10.dp).clip(CircleShape).background(ShareColors[index % ShareColors.size]))
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(share.label, color = Color.White, fontSize = 16.sp, lineHeight = 21.sp)
                    Text(share.hint, color = MelodiaColors.Muted, fontSize = 13.sp, lineHeight = 17.sp)
                }
                Text(
                    if (loading) "" else format(share.bytes),
                    color = MelodiaColors.Muted,
                    fontSize = 14.sp,
                    lineHeight = 18.sp,
                    modifier = Modifier.padding(start = 12.dp),
                )
                MelodiaIconButton(
                    MetrolistIcons.Outlined.Delete,
                    share.clearLabel,
                    share.onClear,
                    modifier = Modifier.offset(x = 10.dp),
                    tint = MelodiaColors.Muted,
                    iconSize = 22.dp,
                    enabled = !loading && share.bytes > 0,
                )
            }
        }
    }
}
