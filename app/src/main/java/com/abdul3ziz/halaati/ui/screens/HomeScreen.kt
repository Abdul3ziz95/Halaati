package com.abdul3ziz.halaati.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.abdul3ziz.halaati.R
import com.abdul3ziz.halaati.ui.HomeCard
import com.abdul3ziz.halaati.ui.Routes
import com.abdul3ziz.halaati.ui.SectionHeader
import com.abdul3ziz.halaati.ui.theme.BrandBlue
import com.abdul3ziz.halaati.ui.theme.BrandGreen
import com.abdul3ziz.halaati.ui.theme.BrandTeal

@Composable
fun HomeScreen(navigate: (String) -> Unit) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
    ) {
        Hero()
        Spacer(Modifier.height(22.dp))
        SectionHeader(stringResource(R.string.home_tools))
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            HomeCard(Modifier.weight(1f), R.drawable.ic_cut,
                stringResource(R.string.card_split_title), stringResource(R.string.card_split_desc)) { navigate(Routes.SPLIT) }
            HomeCard(Modifier.weight(1f), R.drawable.ic_image,
                stringResource(R.string.card_status_images_title), stringResource(R.string.card_status_images_desc)) { navigate(Routes.STATUS_IMAGES) }
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            HomeCard(Modifier.weight(1f), R.drawable.ic_videocam,
                stringResource(R.string.card_status_videos_title), stringResource(R.string.card_status_videos_desc)) { navigate(Routes.STATUS_VIDEOS) }
            HomeCard(Modifier.weight(1f), R.drawable.ic_folder,
                stringResource(R.string.card_saved_title), stringResource(R.string.card_saved_desc)) { navigate(Routes.SAVED) }
        }
        Spacer(Modifier.height(26.dp))
        Text(
            stringResource(R.string.home_privacy_note),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(12.dp))
    }
}

/** Premium gradient hero matching the app icon (green → teal → blue). */
@Composable
private fun Hero() {
    Box(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp))
            .background(Brush.linearGradient(listOf(BrandGreen, BrandTeal, BrandBlue)))
            .padding(22.dp),
    ) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    painterResource(R.drawable.ic_logo), null,
                    tint = Color.White, modifier = Modifier.size(42.dp),
                )
                Spacer(Modifier.width(14.dp))
                Column {
                    Text(
                        stringResource(R.string.app_name),
                        style = MaterialTheme.typography.headlineMedium,
                        color = Color.White,
                    )
                    Text(
                        stringResource(R.string.welcome_title),
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.9f),
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            Text(
                stringResource(R.string.welcome_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.92f),
            )
            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                stringResource(R.string.home_privacy_note).split("•").map { it.trim() }.forEach { label ->
                    Box(
                        Modifier.background(Color.White.copy(alpha = 0.18f), CircleShape)
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                    ) {
                        Text(label, style = MaterialTheme.typography.bodySmall, color = Color.White)
                    }
                }
            }
        }
    }
}
