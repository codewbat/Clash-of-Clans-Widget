package com.example.cocwidget.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.glance.LocalContext
import androidx.glance.unit.ColorProvider
import com.example.cocwidget.R

/**
 * Custom color palette for the CocWidget.
 */
data class GlanceColors(
    val background: ColorProvider,
    val cardBackground: ColorProvider,
    val primary: ColorProvider,
    val title: ColorProvider,
    val subText: ColorProvider,
    val progressTrack: ColorProvider,
    val statusBusy: ColorProvider,
    val statusAvailable: ColorProvider
)

/**
 * CompositionLocal to hold the current [GlanceColors].
 */
val LocalGlanceColors = staticCompositionLocalOf<GlanceColors> {
    error("No GlanceColors provided")
}

/**
 * Centralized theme for CocWidget.
 */
object CocGlanceTheme {
    val colors: GlanceColors
        @Composable
        @ReadOnlyComposable
        get() = LocalGlanceColors.current
}

@Composable
fun CocGlanceTheme(content: @Composable () -> Unit) {
    val context = LocalContext.current
    
    val colors = GlanceColors(
        background = R.color.widget_background.toColorProvider(context),
        cardBackground = R.color.widget_card_bg.toColorProvider(context),
        primary = R.color.widget_primary.toColorProvider(context),
        title = R.color.widget_title.toColorProvider(context),
        subText = R.color.widget_sub_text.toColorProvider(context),
        progressTrack = R.color.widget_progress_track.toColorProvider(context),
        statusBusy = R.color.widget_status_busy.toColorProvider(context),
        statusAvailable = R.color.widget_status_available.toColorProvider(context)
    )

    CompositionLocalProvider(LocalGlanceColors provides colors) {
        content()
    }
}

/**
 * Extension to simplify ColorProvider creation from resources while avoiding restricted APIs.
 */
fun Int.toColorProvider(context: Context): ColorProvider {
    return ColorProvider(Color(context.getColor(this)))
}
