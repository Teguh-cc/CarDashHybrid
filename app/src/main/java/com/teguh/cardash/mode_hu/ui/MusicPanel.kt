package com.teguh.cardash.mode_hu.ui

import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.teguh.cardash.core.model.MediaPacket
import com.teguh.cardash.core.util.BlurUtil
import com.teguh.cardash.mode_hu.lyrics.LrcLibClient
import com.teguh.cardash.mode_hu.lyrics.LrcLine
import com.teguh.cardash.mode_hu.lyrics.LrcParser
import kotlinx.coroutines.delay

@Composable
fun MusicPanel(
    media: MediaPacket,
    lrcClient: LrcLibClient,
    lyricOffsetMs: Long = 0L,
    onCommand: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val coverBitmap = remember(media.albumArtB64) { BlurUtil.decodeBase64(media.albumArtB64) }
    val blurredBg = remember(coverBitmap) { coverBitmap?.let { BlurUtil.softBlurBitmap(it, 48) } }

    var lyrics by remember { mutableStateOf<List<LrcLine>>(emptyList()) }
    var currentPosMs by remember { mutableLongStateOf(media.positionMs) }

    LaunchedEffect(media.title, media.artist) {
        currentPosMs = media.positionMs
        lyrics = if (media.title.isNotBlank()) {
            lrcClient.fetchSyncedLyrics(
                title = media.title,
                artist = media.artist,
                durationSec = (media.durationMs / 1000L).toInt()
            )
        } else {
            emptyList()
        }
    }

    LaunchedEffect(media.positionMs, media.isPlaying) {
        currentPosMs = media.positionMs
        while (media.isPlaying) {
            delay(250L)
            currentPosMs = (currentPosMs + 250L).coerceAtMost(media.durationMs.coerceAtLeast(currentPosMs))
        }
    }

    val activeIdx = remember(lyrics, currentPosMs, lyricOffsetMs) {
        LrcParser.activeIndex(lyrics, (currentPosMs + lyricOffsetMs).coerceAtLeast(0L))
    }
    val prevLine = if (activeIdx > 0) lyrics[activeIdx - 1].text else ""
    val activeLine = if (activeIdx in lyrics.indices) lyrics[activeIdx].text else if (media.title.isBlank()) "Putar musik di HP" else "♪"
    val nextLine = if (activeIdx >= 0 && activeIdx + 1 < lyrics.size) lyrics[activeIdx + 1].text else ""

    val progress = if (media.durationMs > 0) (currentPosMs.toFloat() / media.durationMs) else 0f

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(Color(0xFF141923))
    ) {
        if (blurredBg != null) {
            Image(
                bitmap = blurredBg.asImageBitmap(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color(0xB30B0F17), Color(0xCC0B0F17), Color(0xE60B0F17))
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (prevLine.isNotBlank()) {
                    Text(
                        text = prevLine,
                        color = Color(0x88E2E8F0),
                        fontSize = 16.sp,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(6.dp))
                }
                Text(
                    text = activeLine,
                    color = Color.White,
                    fontSize = 25.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
                if (nextLine.isNotBlank()) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = nextLine,
                        color = Color(0x88E2E8F0),
                        fontSize = 16.sp,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0x33FFFFFF)),
                        contentAlignment = Alignment.Center
                    ) {
                        if (coverBitmap != null) {
                            Image(
                                bitmap = coverBitmap.asImageBitmap(),
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = Color.White)
                        }
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = media.title.ifBlank { "Belum ada lagu" },
                            color = Color.White,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = media.artist.ifBlank { "Hubungkan Mode HP" },
                            color = Color(0xCCCBD5E1),
                            fontSize = 15.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${formatMs(currentPosMs)} / ${formatMs(media.durationMs)}",
                            color = Color(0xAA94A3B8),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                Spacer(Modifier.height(8.dp))

                SquigglyProgressBar(
                    progress = progress,
                    isPlaying = media.isPlaying
                )

                Spacer(Modifier.height(4.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { onCommand("prev") }) {
                        Icon(
                            Icons.Rounded.SkipPrevious,
                            contentDescription = "Prev",
                            tint = Color.White,
                            modifier = Modifier.size(32.dp)
                        )
                    }
                    Spacer(Modifier.size(14.dp))
                    IconButton(
                        onClick = { onCommand("toggle_play") },
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(Color.White)
                    ) {
                        Icon(
                            imageVector = if (media.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = "Play/Pause",
                            tint = Color(0xFF0F172A),
                            modifier = Modifier.size(30.dp)
                        )
                    }
                    Spacer(Modifier.size(14.dp))
                    IconButton(onClick = { onCommand("next") }) {
                        Icon(
                            Icons.Rounded.SkipNext,
                            contentDescription = "Next",
                            tint = Color.White,
                            modifier = Modifier.size(32.dp)
                        )
                    }
                }
            }
        }
    }
}

private fun formatMs(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val min = totalSec / 60L
    val sec = totalSec % 60L
    return "%02d:%02d".format(min, sec)
}
