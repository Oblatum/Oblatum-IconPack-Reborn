package com.oblatum.iconpack.ui.miuix

import android.content.Intent
import android.widget.ImageView
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.oblatum.iconpack.R
import dev.jahir.frames.R as FramesR
import dev.jahir.frames.data.models.Wallpaper
import dev.jahir.frames.extensions.resources.lower
import dev.jahir.frames.extensions.views.loadFramesPic
import dev.jahir.kuper.ui.activities.KuperViewerActivity
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.scrollEndHaptic

@Composable
internal fun MiuixWallpapersTabContent(
    wallpapers: List<Wallpaper>,
    wallpapersLoaded: Boolean,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    fullResPreviews: Boolean,
    animationsEnabled: Boolean,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    bottomExtraPadding: Dp,
    gridState: LazyGridState = rememberLazyGridState(),
) {
    val context = LocalContext.current
    val trimmed = searchQuery.trim()
    val filtered = remember(wallpapers, trimmed) {
        if (trimmed.isEmpty()) wallpapers
        else {
            val q = trimmed.lower()
            wallpapers.filter {
                it.name.lower().contains(q) ||
                    it.author.orEmpty().lower().contains(q) ||
                    it.collections.orEmpty().lower().contains(q)
            }
        }
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyVerticalGrid(
            state = gridState,
            columns = GridCells.Adaptive(minSize = 156.dp),
            modifier = Modifier
                .widthIn(max = 820.dp)
                .fillMaxSize()
                .overScrollVertical()
                .scrollEndHaptic(),
            contentPadding = PaddingValues(
                start = HyperOsTokens.PageHorizontalPadding,
                end = HyperOsTokens.PageHorizontalPadding,
                top = contentPadding.calculateTopPadding() + 6.dp,
                bottom = contentPadding.calculateBottomPadding() + bottomExtraPadding + 8.dp,
            ),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(
                key = "wallpapers_search",
                span = { GridItemSpan(maxLineSpan) },
            ) {
                MiuixSearchField(
                    query = searchQuery,
                    onQueryChange = onSearchQueryChange,
                    placeholder = stringResource(FramesR.string.search_wallpapers),
                    modifier = Modifier.padding(bottom = 2.dp),
                )
            }

            if (filtered.isEmpty()) {
                item(
                    key = "wallpapers_empty",
                    span = { GridItemSpan(maxLineSpan) },
                ) {
                    MiuixEmptyState(
                        message = stringResource(
                            when {
                                !wallpapersLoaded && trimmed.isEmpty() -> R.string.hyperos_loading
                                trimmed.isEmpty() -> FramesR.string.no_wallpapers_found
                                else -> FramesR.string.no_results_found
                            },
                        ),
                    )
                }
            } else {
                itemsIndexed(
                    items = filtered,
                    key = { index, wp -> "${index}_${wp.url}_${wp.name}" },
                ) { _, wallpaper ->
                    WallpaperTileCard(
                        wallpaper = wallpaper,
                        fullResPreviews = fullResPreviews,
                        animationsEnabled = animationsEnabled,
                        onClick = {
                            val intent = Intent(context, KuperViewerActivity::class.java).apply {
                                putExtra(EXTRA_CAN_TOGGLE_VISIBILITY, true)
                                putExtra(EXTRA_WALLPAPER, wallpaper)
                                putExtra(EXTRA_WALLPAPER_IN_FAVS, wallpaper.isInFavorites)
                                putExtra(EXTRA_LICENSE_CHECK_ENABLED, false)
                                putExtra(EXTRA_IS_FOR_FAVS, false)
                                putExtra(EXTRA_SEARCH_QUERY, trimmed)
                            }
                            context.startActivity(intent)
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun WallpaperTileCard(
    wallpaper: Wallpaper,
    fullResPreviews: Boolean,
    animationsEnabled: Boolean,
    onClick: () -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    OblatumSurfaceCard(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(0.72f),
        cornerRadius = HyperOsTokens.CardCornerRadius,
        mediaSurface = true,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.surfaceContainerHigh)
                .clickable(onClick = onClick),
        ) {
            AndroidView(
                factory = {
                    ImageView(it).apply {
                        scaleType = ImageView.ScaleType.CENTER_CROP
                    }
                },
                modifier = Modifier.fillMaxSize(),
                update = { imageView ->
                    val tagKey = "${wallpaper.url}|$fullResPreviews"
                    if (imageView.tag != tagKey) {
                        imageView.tag = tagKey
                        imageView.loadFramesPic(
                            url = wallpaper.url,
                            thumbnailUrl = wallpaper.thumbnail,
                            placeholder = null,
                            forceLoadFullRes = fullResPreviews,
                            cropAsCircle = false,
                            saturate = animationsEnabled,
                        )
                    }
                },
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomStart)
                    .oblatumBlackSandblastScrim(
                        fallbackBrush = Brush.verticalGradient(
                            colorStops = arrayOf(
                                0.0f to Color.Transparent,
                                0.45f to Color.Black.copy(alpha = 0.22f),
                                1.0f to Color.Black.copy(alpha = 0.68f),
                            ),
                        ),
                        baseMaxAlpha = 0.30f,
                        sandMaxAlpha = 0.50f,
                        fadeEnd = 0.90f,
                    )
                    .padding(start = 14.dp, end = 14.dp, top = 24.dp, bottom = 12.dp),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = wallpaper.name,
                        style = MiuixTheme.textStyles.body2,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    val author = wallpaper.author.orEmpty()
                    if (author.isNotBlank()) {
                        Text(
                            text = author,
                            style = MiuixTheme.textStyles.footnote2,
                            color = Color.White.copy(alpha = 0.78f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

private const val EXTRA_CAN_TOGGLE_VISIBILITY = "can_toggle_visibility"
private const val EXTRA_WALLPAPER = "wallpaper"
private const val EXTRA_WALLPAPER_IN_FAVS = "is_in_favorites"
private const val EXTRA_LICENSE_CHECK_ENABLED = "license_check_enabled"
private const val EXTRA_IS_FOR_FAVS = "viewer_is_for_favs"
private const val EXTRA_SEARCH_QUERY = "search_query"
