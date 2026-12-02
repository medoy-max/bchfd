package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.CheckBoxOutlineBlank
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.BreadcrumbNode
import com.example.data.VaultMode
import com.example.ui.theme.Accent
import com.example.ui.theme.AccentSoft
import com.example.ui.theme.AccentStrong
import com.example.ui.theme.BgCard
import com.example.ui.theme.BgDeep
import com.example.ui.theme.BgElevated
import com.example.ui.theme.BgSurface
import com.example.ui.theme.BorderFocus
import com.example.ui.theme.BorderSoft
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.Success
import com.example.ui.theme.TextDim
import com.example.ui.theme.TextMain
import com.example.ui.theme.TextMuted

@Composable
fun VaultTopBar(
    mode: VaultMode,
    storageBadge: String,
    selectionMode: Boolean,
    searchQuery: String,
    breadcrumbs: List<BreadcrumbNode>,
    onToggleSelectionMode: () -> Unit,
    onSwitchMode: (VaultMode) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onBreadcrumbClick: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(BgDeep.copy(alpha = 0.92f))
            .statusBarsPadding()
            .padding(horizontal = 14.dp, vertical = 10.dp),
    ) {
        // Brand row
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(BgCard)
                        .border(1.dp, BorderSoft, RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "م",
                        color = AccentStrong,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                    )
                }
                Spacer(Modifier.width(10.dp))
                Column {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.titleMedium,
                        color = TextMain,
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(Success),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = storageBadge,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextDim,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            val selectBg by animateColorAsState(
                targetValue = if (selectionMode) AccentSoft else BgCard,
                label = "selectBg",
            )
            val selectBorder by animateColorAsState(
                targetValue = if (selectionMode) BorderFocus else BorderSubtle,
                label = "selectBorder",
            )
            val selectTextColor by animateColorAsState(
                targetValue = if (selectionMode) AccentStrong else TextMain,
                label = "selectTextColor",
            )

            Row(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .height(38.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(selectBg)
                    .border(1.dp, selectBorder, RoundedCornerShape(10.dp))
                    .clickable(onClick = onToggleSelectionMode)
                    .padding(horizontal = 12.dp)
                    .testTag("toggle_select_button"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Icon(
                    imageVector = if (selectionMode) Icons.Rounded.CheckBox else Icons.Rounded.CheckBoxOutlineBlank,
                    contentDescription = stringResource(R.string.action_select),
                    tint = selectTextColor,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = stringResource(R.string.action_select),
                    style = MaterialTheme.typography.labelMedium,
                    color = selectTextColor,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }

        Spacer(Modifier.height(10.dp))

        // Mode segmented tabs
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(BgSurface)
                .border(1.dp, BorderSubtle, RoundedCornerShape(12.dp))
                .padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            ModeTabButton(
                label = stringResource(R.string.tab_photos),
                icon = Icons.Rounded.PhotoLibrary,
                selected = mode == VaultMode.PHOTOS,
                onClick = { onSwitchMode(VaultMode.PHOTOS) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("tab_photos"),
            )
            ModeTabButton(
                label = stringResource(R.string.tab_texts),
                icon = Icons.Rounded.Description,
                selected = mode == VaultMode.TEXTS,
                onClick = { onSwitchMode(VaultMode.TEXTS) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("tab_texts"),
            )
        }

        Spacer(Modifier.height(9.dp))

        // Search input
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(42.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(BgSurface)
                .border(
                    width = 1.dp,
                    color = if (searchQuery.isNotEmpty()) BorderFocus else BorderSubtle,
                    shape = RoundedCornerShape(10.dp),
                )
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = null,
                tint = TextMuted,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(8.dp))
            Box(modifier = Modifier.weight(1f)) {
                if (searchQuery.isEmpty()) {
                    Text(
                        text = stringResource(R.string.search_placeholder),
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextMuted,
                    )
                }
                BasicTextField(
                    value = searchQuery,
                    onValueChange = onSearchQueryChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = TextMain),
                    cursorBrush = SolidColor(Accent),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("search_input"),
                )
            }
            if (searchQuery.isNotEmpty()) {
                IconButton(
                    onClick = { onSearchQueryChange("") },
                    modifier = Modifier.size(32.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.clear_drawing),
                        tint = TextDim,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        // Breadcrumbs
        val scrollState = rememberScrollState()
        LaunchedEffect(breadcrumbs.size) {
            scrollState.animateScrollTo(scrollState.maxValue)
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(scrollState),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            breadcrumbs.forEachIndexed { index, node ->
                val isCurrent = index == breadcrumbs.lastIndex
                if (index > 0) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                        contentDescription = null,
                        tint = TextMuted,
                        modifier = Modifier
                            .padding(horizontal = 2.dp)
                            .size(16.dp),
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(if (isCurrent) BgElevated else BgCard)
                        .border(
                            1.dp,
                            if (isCurrent) BorderSoft else BorderSubtle,
                            RoundedCornerShape(50),
                        )
                        .clickable { onBreadcrumbClick(node.id) }
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                        .testTag("breadcrumb_${node.id}"),
                ) {
                    Text(
                        text = node.name,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isCurrent) TextMain else TextDim,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
private fun ModeTabButton(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val bg by animateColorAsState(if (selected) BgCard else BgSurface, label = "tabBg")
    val fg by animateColorAsState(if (selected) TextMain else TextDim, label = "tabFg")

    Row(
        modifier = modifier
            .height(38.dp)
            .clip(RoundedCornerShape(9.dp))
            .background(bg)
            .clickable(onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (selected) AccentStrong else TextDim,
            modifier = Modifier.size(16.dp),
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = fg,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
        )
    }
}
