package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.R
import com.example.media.CapturedMediaItem
import com.example.ui.CameraViewModel
import com.example.ui.theme.AmberGold
import com.example.ui.theme.GraphiteSurface
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.MutedSilver
import com.example.ui.theme.ObsidianBackground
import com.example.ui.theme.OpticalCyan
import com.example.ui.theme.OpticalWhite
import com.example.ui.theme.SmokedGlass
import com.example.ui.theme.TallyRed
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun GalleryScreen(
    viewModel: CameraViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val items = uiState.mediaItems

    LaunchedEffect(Unit) {
        viewModel.refreshGallery()
    }

    var itemPendingDelete by remember { mutableStateOf<CapturedMediaItem?>(null) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBackground)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Top App Bar
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("gallery_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = stringResource(R.string.cd_back),
                    tint = OpticalWhite
                )
            }

            Text(
                text = stringResource(R.string.gallery_title),
                fontSize = 17.sp,
                fontWeight = FontWeight.SemiBold,
                color = OpticalWhite
            )

            Box(modifier = Modifier.size(48.dp))
        }

        if (items.isEmpty()) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(32.dp)
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(72.dp)
                            .clip(CircleShape)
                            .background(GraphiteSurface)
                            .border(1.dp, HairlineBorder, CircleShape)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.PhotoLibrary,
                            contentDescription = null,
                            tint = AmberGold,
                            modifier = Modifier.size(32.dp)
                        )
                    }
                    Text(
                        text = stringResource(R.string.gallery_empty_title),
                        fontSize = 17.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = OpticalWhite,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = stringResource(R.string.gallery_empty_desc),
                        fontSize = 13.sp,
                        color = MutedSilver,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            val pagerState = rememberPagerState(pageCount = { items.size })
            val currentItem = items.getOrNull(pagerState.currentPage)

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier.fillMaxSize()
                ) { page ->
                    val media = items[page]
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 12.dp)
                    ) {
                        AsyncImage(
                            model = media.uri,
                            contentDescription = media.displayName,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(RoundedCornerShape(20.dp))
                        )

                        if (media.isVideo) {
                            IconButton(
                                onClick = {
                                    val playIntent = Intent(Intent.ACTION_VIEW).apply {
                                        setDataAndType(media.uri, "video/mp4")
                                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                    }
                                    runCatching { context.startActivity(playIntent) }
                                },
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(CircleShape)
                                    .background(SmokedGlass)
                                    .border(1.5.dp, AmberGold, CircleShape)
                                    .testTag("play_video_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PlayArrow,
                                    contentDescription = "Putar Video",
                                    tint = AmberGold,
                                    modifier = Modifier.size(34.dp)
                                )
                            }
                        }
                    }
                }

                // Counter Pill
                Text(
                    text = "${pagerState.currentPage + 1} / ${items.size}",
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 12.sp,
                    color = OpticalWhite,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 8.dp)
                        .clip(CircleShape)
                        .background(SmokedGlass)
                        .padding(horizontal = 12.dp, vertical = 4.dp)
                )
            }

            if (currentItem != null) {
                Spacer(modifier = Modifier.height(10.dp))

                // Media Metadata & Actions
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(GraphiteSurface)
                        .border(1.dp, HairlineBorder, RoundedCornerShape(20.dp))
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = currentItem.displayName,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = OpticalWhite
                            )
                            val sizeMb = currentItem.sizeBytes / (1024f * 1024f)
                            val dateStr = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault())
                                .format(Date(currentItem.dateAddedSec * 1000L))
                            val resStr = if (currentItem.width > 0 && currentItem.height > 0) {
                                "${currentItem.width}×${currentItem.height} • "
                            } else {
                                ""
                            }
                            Text(
                                text = String.format(Locale.US, "%s%.2f MB • %s", resStr, sizeMb, dateStr),
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 11.sp,
                                color = MutedSilver
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            IconButton(
                                onClick = {
                                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = if (currentItem.isVideo) "video/mp4" else "image/jpeg"
                                        putExtra(Intent.EXTRA_STREAM, currentItem.uri)
                                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                    }
                                    context.startActivity(
                                        Intent.createChooser(shareIntent, "Bagikan media")
                                    )
                                },
                                modifier = Modifier.testTag("share_media_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Share,
                                    contentDescription = stringResource(R.string.cd_share),
                                    tint = OpticalCyan
                                )
                            }

                            IconButton(
                                onClick = { itemPendingDelete = currentItem },
                                modifier = Modifier.testTag("delete_media_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.DeleteOutline,
                                    contentDescription = stringResource(R.string.cd_delete),
                                    tint = TallyRed
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    itemPendingDelete?.let { pending ->
        AlertDialog(
            onDismissRequest = { itemPendingDelete = null },
            containerColor = GraphiteSurface,
            titleContentColor = OpticalWhite,
            textContentColor = MutedSilver,
            title = { Text(stringResource(R.string.delete_confirm_title)) },
            text = { Text(stringResource(R.string.delete_confirm_msg)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deleteMediaItem(pending)
                        itemPendingDelete = null
                    }
                ) {
                    Text(stringResource(R.string.delete_confirm_yes), color = TallyRed)
                }
            },
            dismissButton = {
                TextButton(onClick = { itemPendingDelete = null }) {
                    Text(stringResource(R.string.delete_confirm_no), color = OpticalWhite)
                }
            }
        )
    }
}
