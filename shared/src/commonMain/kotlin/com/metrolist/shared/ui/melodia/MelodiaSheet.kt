/*
 * Melodia: aspeto próprio por cima do Metrolist.
 * Licensed under GPL-3.0
 */

package com.metrolist.shared.ui.melodia

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.metrolist.shared.ui.components.AutoPlaylistThumbnail
import com.metrolist.shared.ui.components.MenuBottomSheet
import com.metrolist.shared.ui.components.PlayerMenuAction
import com.metrolist.shared.ui.components.images.AsyncImage
import com.metrolist.shared.ui.components.isAutoPlaylistIcon
import com.metrolist.shared.ui.haptics.HapticEvent
import com.metrolist.shared.ui.haptics.rememberMetrolistHaptics
import com.metrolist.shared.ui.icons.MetrolistIcons
import com.metrolist.shared.ui.menu.MediaMenuModel

/** A pega das folhas: fina e discreta, só para dizer que se arrasta. */
@Composable
fun MelodiaSheetHandle() {
    Box(
        Modifier
            .padding(top = 10.dp, bottom = 6.dp)
            .size(36.dp, 4.dp)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.3f)),
    )
}

/** Uma linha de menu: ícone, texto e mais nada. Clareia ao toque em vez de mostrar uma onda. */
@Composable
fun MelodiaMenuRow(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    leading: (@Composable () -> Unit)? = null,
    leadingGap: Dp = 16.dp,
    hint: String? = null,
    selected: Boolean = false,
    checked: Boolean = false,
    enabled: Boolean = true,
    onLongClick: (() -> Unit)? = null,
) {
    val haptics = rememberMetrolistHaptics()
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val background by animateColorAsState(Color.White.copy(alpha = if (pressed) 0.08f else 0f), tween(if (pressed) 40 else 180))
    val tint by animateColorAsState(if (selected) MelodiaColors.Accent else Color.White, tween(150))
    Row(
        modifier
            .fillMaxWidth()
            .background(background)
            .combinedClickable(source, null, enabled = enabled, onLongClick = onLongClick) {
                haptics.perform(HapticEvent.PRESS)
                onClick()
            }.heightIn(min = 52.dp)
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .alpha(if (enabled) 1f else 0.4f),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(icon, null, tint = if (selected) tint else MelodiaColors.Muted, modifier = Modifier.size(24.dp))
            Spacer(Modifier.width(16.dp))
        } else if (leading != null) {
            leading()
            Spacer(Modifier.width(leadingGap))
        }
        Column(Modifier.weight(1f)) {
            Text(
                label,
                color = if (checked) MelodiaColors.Accent else Color.White,
                fontSize = 16.sp,
                lineHeight = 21.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            hint?.let { Text(it, color = MelodiaColors.Muted, fontSize = 13.sp, lineHeight = 17.sp) }
        }
        if (checked) {
            Icon(
                MetrolistIcons.Filled.Check,
                null,
                tint = MelodiaColors.Accent,
                modifier = Modifier.padding(start = 12.dp).size(20.dp),
            )
        }
    }
}

/** Ordem das linhas pelo uso: guardar e fila primeiro, ir a outro sítio a meio, o que é raro no fim. */
private val MenuOrder: List<ImageVector> by lazy {
    listOf(
        MetrolistIcons.Outlined.FavoriteBorder,
        MetrolistIcons.Filled.Favorite,
        MetrolistIcons.AutoMirrored.Outlined.PlaylistAdd,
        MetrolistIcons.AutoMirrored.Outlined.QueueMusic,
        MetrolistIcons.AutoMirrored.Filled.PlaylistPlay,
        MetrolistIcons.Outlined.Download,
        MetrolistIcons.Outlined.OfflinePin,
        MetrolistIcons.Rounded.Shuffle,
        MetrolistIcons.Outlined.Album,
        MetrolistIcons.Outlined.Person,
        MetrolistIcons.Outlined.Radio,
        MetrolistIcons.Outlined.Share,
        MetrolistIcons.Filled.PushPin,
        MetrolistIcons.Outlined.KeepOff,
    )
}

private val RareActions: List<ImageVector> by lazy {
    listOf(
        MetrolistIcons.Outlined.ThumbDown,
        MetrolistIcons.Filled.ThumbDown,
        MetrolistIcons.Outlined.Block,
        MetrolistIcons.Filled.VisibilityOff,
        MetrolistIcons.Outlined.Info,
        MetrolistIcons.Outlined.Delete,
    )
}

private fun menuRank(action: PlayerMenuAction): Int {
    val rare = RareActions.indexOf(action.icon)
    val usual = MenuOrder.indexOf(action.icon)
    return when {
        rare >= 0 -> 200 + rare
        usual >= 0 -> usual
        else -> 100
    }
}

/** O menu «⋯» de uma música, álbum, playlist ou artista: uma lista simples por baixo do que se escolheu. */
@Composable
fun MelodiaMenuContent(model: MediaMenuModel) {
    val actions =
        remember(model) {
            (model.headerActions.filterNot { it.prominent } + model.primaryActions + model.actionGroups.flatten()).sortedBy(::menuRank)
        }
    Column(Modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val shape = if (model.artistId != null) CircleShape else RoundedCornerShape(4.dp)
            if (model.thumbnail.isAutoPlaylistIcon()) {
                AutoPlaylistThumbnail(model.thumbnail, Modifier.size(52.dp), shape)
                Spacer(Modifier.width(12.dp))
            } else if (model.thumbnail != null) {
                AsyncImage(url = model.thumbnail, modifier = Modifier.size(52.dp), shape = shape)
                Spacer(Modifier.width(12.dp))
            }
            Column(Modifier.weight(1f)) {
                Text(
                    model.title,
                    color = Color.White,
                    fontSize = 16.sp,
                    lineHeight = 21.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                model.subtitle?.takeIf(String::isNotBlank)?.let {
                    Text(
                        it,
                        color = MelodiaColors.Muted,
                        fontSize = 14.sp,
                        lineHeight = 18.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(Color.White.copy(alpha = 0.1f)))
        Spacer(Modifier.height(6.dp))
        actions.forEach { action ->
            MelodiaMenuRow(
                label = action.title,
                icon = action.icon,
                selected = action.selected == true,
                enabled = action.enabled && !action.isLoading,
                onLongClick = action.onLongClick,
                onClick = action.onClick,
            )
        }
    }
}

/** Escolher uma opção de uma lista (ordenar, idioma, qualidade): folha de baixo, a atual a verde com visto. */
@Composable
fun <T> MelodiaChoiceSheet(
    options: List<T>,
    selected: T?,
    label: @Composable (T) -> String,
    onSelect: (T) -> Unit,
    onDismiss: () -> Unit,
    leading: (@Composable (T) -> Unit)? = null,
    hint: (@Composable (T) -> String?)? = null,
    enabled: (T) -> Boolean = { true },
) {
    MenuBottomSheet(onDismissRequest = onDismiss) {
        options.forEach { option ->
            MelodiaMenuRow(
                label = label(option),
                hint = hint?.invoke(option),
                leading = leading?.let { { it(option) } },
                checked = selected != null && option == selected,
                enabled = enabled(option),
                onClick = {
                    onSelect(option)
                    onDismiss()
                },
            )
        }
    }
}

/** Folha de baixo com linhas soltas, para menus pequenos que no computador abrem ao lado do botão. */
@Composable
fun MelodiaActionSheet(
    visible: Boolean,
    onDismiss: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    if (visible) MenuBottomSheet(onDismissRequest = onDismiss, content = content)
}

/** Interruptor simples: a bola estica enquanto se carrega e assenta com uma mola curta. */
@Composable
fun MelodiaSwitch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val track by animateColorAsState(if (checked) MelodiaColors.Accent else Color(0xFF535353), tween(180))
    val ball by animateDpAsState(if (pressed) 26.dp else 22.dp, spring(0.8f, Spring.StiffnessMedium))
    val x by animateDpAsState(if (checked) 46.dp - ball - 2.dp else 2.dp, spring(0.75f, 600f))
    Box(
        modifier
            .then(
                if (onCheckedChange != null) {
                    Modifier.toggleable(checked, source, null, enabled, Role.Switch, onCheckedChange)
                } else {
                    Modifier
                },
            ).alpha(if (enabled) 1f else 0.4f)
            .size(46.dp, 26.dp)
            .clip(CircleShape)
            .background(track),
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(
            Modifier
                .offset(x = x)
                .size(ball, 22.dp)
                .clip(CircleShape)
                .background(Color.White),
        )
    }
}

/** Barra de título das páginas simples: baixa, com o título ao centro, sempre à vista. */
@Composable
fun MelodiaTopBar(
    title: String?,
    modifier: Modifier = Modifier,
    navigationIcon: @Composable () -> Unit = {},
    actions: @Composable RowScope.() -> Unit = {},
) {
    Box(
        modifier
            .fillMaxWidth()
            .background(MelodiaColors.Background)
            .windowInsetsPadding(WindowInsets.statusBars)
            .height(52.dp),
    ) {
        CompositionLocalProvider(LocalContentColor provides Color.White) {
            Box(Modifier.align(Alignment.CenterStart).padding(start = 4.dp)) { navigationIcon() }
            title?.let {
                Text(
                    it,
                    fontSize = 16.sp,
                    lineHeight = 20.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.align(Alignment.Center).padding(horizontal = 72.dp).semantics { heading() },
                )
            }
            Row(Modifier.align(Alignment.CenterEnd).padding(end = 4.dp), verticalAlignment = Alignment.CenterVertically, content = actions)
        }
    }
}
