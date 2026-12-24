package com.metrolist.shared.ui.melodia

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.melodia_about_authors
import com.metrolist.shared.generated.resources.melodia_about_based
import com.metrolist.shared.generated.resources.melodia_about_code
import com.metrolist.shared.generated.resources.melodia_about_license
import com.metrolist.shared.generated.resources.melodia_about_original
import com.metrolist.shared.generated.resources.melodia_about_version
import com.metrolist.shared.ui.components.images.AsyncImage
import com.metrolist.shared.ui.icons.MetrolistIcons
import com.metrolist.shared.ui.screens.AboutContributor
import com.metrolist.shared.ui.screens.AboutContributors
import com.metrolist.shared.ui.screens.AboutScreenText
import com.metrolist.shared.ui.screens.aboutLicenseLink
import com.metrolist.shared.ui.theme.continuousCorners
import org.jetbrains.compose.resources.stringResource

private const val MELODIA_CODE = "https://github.com/duartemiguelsn-sudo/melodia"
private const val METROLIST_CODE = "https://github.com/MetrolistGroup/Metrolist"

/** «Sobre»: o que a app é, onde está o código e quem fez o Metrolist, em linhas lisas. */
@Composable
fun ColumnScope.MelodiaAbout(
    logo: Painter,
    version: String,
    text: AboutScreenText,
    onLogoClick: () -> Unit,
    onOpenUrl: (String) -> Unit,
    onContributor: (AboutContributor) -> Unit,
    onContributorLongClick: ((AboutContributor) -> Unit)?,
) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 32.dp, vertical = 20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier
                .size(96.dp)
                .pressable(onClick = onLogoClick)
                .clip(continuousCorners(22.dp))
                .background(MelodiaColors.Raised),
            Alignment.Center,
        ) {
            Image(logo, null, Modifier.size(64.dp))
        }
        Spacer(Modifier.height(16.dp))
        Text("Melodia", color = Color.White, fontSize = 24.sp, lineHeight = 30.sp, fontWeight = FontWeight.Bold)
        Text(
            stringResource(Res.string.melodia_about_version, version),
            color = MelodiaColors.Muted,
            fontSize = 14.sp,
            lineHeight = 20.sp,
        )
        Spacer(Modifier.height(12.dp))
        Text(
            stringResource(Res.string.melodia_about_based),
            color = MelodiaColors.Muted,
            fontSize = 14.sp,
            lineHeight = 20.sp,
            textAlign = TextAlign.Center,
        )
    }
    MelodiaMenuRow(stringResource(Res.string.melodia_about_code), { onOpenUrl(MELODIA_CODE) }, icon = MetrolistIcons.Outlined.MusicNote)
    MelodiaMenuRow(
        stringResource(Res.string.melodia_about_original),
        { onOpenUrl(METROLIST_CODE) },
        icon = MetrolistIcons.Outlined.Language,
    )
    MelodiaMenuRow(
        stringResource(Res.string.melodia_about_license),
        { onOpenUrl(aboutLicenseLink.url) },
        icon = MetrolistIcons.Outlined.Info,
    )
    Text(
        stringResource(Res.string.melodia_about_authors),
        color = Color.White,
        fontSize = 18.sp,
        lineHeight = 24.sp,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 28.dp, bottom = 8.dp).semantics { heading() },
    )
    AboutContributors.all.forEach { contributor ->
        MelodiaMenuRow(
            contributor.name,
            { onContributor(contributor) },
            modifier = Modifier.fillMaxWidth(),
            leading = { AsyncImage(url = contributor.avatarUrl, modifier = Modifier.size(44.dp), shape = CircleShape) },
            hint = text.roleLabel(contributor.role),
            onLongClick =
                onContributorLongClick
                    ?.takeIf { contributor.favoriteSongVideoId != null }
                    ?.let { { it(contributor) } },
        )
    }
}
