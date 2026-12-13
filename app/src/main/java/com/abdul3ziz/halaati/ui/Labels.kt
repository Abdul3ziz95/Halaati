package com.abdul3ziz.halaati.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.abdul3ziz.halaati.R
import com.abdul3ziz.halaati.data.ThemeMode
import com.abdul3ziz.halaati.data.VideoQuality

@Composable
fun qualityLabel(quality: VideoQuality): String = stringResource(
    when (quality) {
        VideoQuality.ORIGINAL -> R.string.quality_original
        VideoQuality.HIGH -> R.string.quality_high
        VideoQuality.MEDIUM -> R.string.quality_medium
        VideoQuality.LOW -> R.string.quality_low
    }
)

@Composable
fun themeLabel(mode: ThemeMode): String = stringResource(
    when (mode) {
        ThemeMode.SYSTEM -> R.string.theme_system
        ThemeMode.LIGHT -> R.string.theme_light
        ThemeMode.DARK -> R.string.theme_dark
    }
)
