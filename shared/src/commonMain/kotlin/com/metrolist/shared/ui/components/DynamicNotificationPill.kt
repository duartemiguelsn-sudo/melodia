package com.metrolist.shared.ui.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarData
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.metrolist.shared.ui.navigation.LocalUseDesktopUi

@Composable
fun DynamicNotificationPill(
    snackbarData: SnackbarData,
    modifier: Modifier = Modifier,
) {
    val desktopUi = LocalUseDesktopUi.current
    Snackbar(
        snackbarData = snackbarData,
        modifier =
            modifier
                .padding(horizontal = if (desktopUi) 16.dp else 8.dp, vertical = if (desktopUi) 0.dp else 8.dp)
                .then(if (desktopUi) Modifier.widthIn(min = 120.dp, max = 400.dp).wrapContentWidth() else Modifier.fillMaxWidth()),
        actionOnNewLine = desktopUi,
        shape = RoundedCornerShape(if (desktopUi) 24.dp else 6.dp),
        containerColor = MaterialTheme.colorScheme.inverseSurface,
        contentColor = MaterialTheme.colorScheme.inverseOnSurface,
        actionColor = MaterialTheme.colorScheme.inversePrimary,
    )
}
