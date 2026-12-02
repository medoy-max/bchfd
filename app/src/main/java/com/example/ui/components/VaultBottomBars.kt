package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.VaultMode
import com.example.ui.theme.Accent
import com.example.ui.theme.AccentDeep
import com.example.ui.theme.AccentStrong
import com.example.ui.theme.BgCard
import com.example.ui.theme.BgDeep
import com.example.ui.theme.BgSurface
import com.example.ui.theme.BorderSoft
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.Danger
import com.example.ui.theme.DangerSoft
import com.example.ui.theme.DangerText
import com.example.ui.theme.TextMain

@Composable
fun FloatingVaultFabBar(
    visible: Boolean,
    mode: VaultMode,
    onCreateFolder: () -> Unit,
    onMainAdd: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn() + slideInVertically { it / 2 },
        exit = fadeOut() + slideOutVertically { it / 2 },
        modifier = modifier
            .navigationBarsPadding()
            .padding(bottom = 14.dp),
    ) {
        Row(
            modifier = Modifier
                .shadow(14.dp, RoundedCornerShape(50))
                .clip(RoundedCornerShape(50))
                .background(BgSurface.copy(alpha = 0.94f))
                .border(1.dp, BorderSoft, RoundedCornerShape(50))
                .padding(6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(50))
                    .background(BgCard)
                    .border(1.dp, BorderSubtle, RoundedCornerShape(50))
                    .clickable(onClick = onCreateFolder)
                    .padding(horizontal = 16.dp, vertical = 10.dp)
                    .testTag("add_folder_button"),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Rounded.CreateNewFolder,
                    contentDescription = null,
                    tint = AccentStrong,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.add_folder),
                    style = MaterialTheme.typography.labelLarge,
                    color = TextMain,
                )
            }

            Row(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(50))
                    .background(Brush.verticalGradient(listOf(AccentStrong, AccentDeep)))
                    .clickable(onClick = onMainAdd)
                    .padding(horizontal = 18.dp, vertical = 10.dp)
                    .testTag("main_add_button"),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = null,
                    tint = BgDeep,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(5.dp))
                Text(
                    text = stringResource(
                        if (mode == VaultMode.PHOTOS) R.string.add_photos else R.string.add_text,
                    ).removePrefix("+ "),
                    style = MaterialTheme.typography.labelLarge,
                    color = BgDeep,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

@Composable
fun SelectionBottomBar(
    visible: Boolean,
    selectedCount: Int,
    onSelectAll: () -> Unit,
    onMoveSelected: () -> Unit,
    onDeleteSelected: () -> Unit,
    onCancelSelection: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn() + slideInVertically { it },
        exit = fadeOut() + slideOutVertically { it },
        modifier = modifier
            .navigationBarsPadding()
            .padding(horizontal = 12.dp, vertical = 14.dp),
    ) {
        Row(
            modifier = Modifier
                .widthIn(max = 620.dp)
                .fillMaxWidth()
                .shadow(18.dp, RoundedCornerShape(14.dp))
                .clip(RoundedCornerShape(14.dp))
                .background(BgSurface.copy(alpha = 0.96f))
                .border(1.dp, BorderSoft, RoundedCornerShape(14.dp))
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "تم تحديد $selectedCount",
                style = MaterialTheme.typography.labelLarge,
                color = AccentStrong,
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SelectionChip(
                    label = stringResource(R.string.select_all),
                    onClick = onSelectAll,
                    modifier = Modifier.testTag("select_all_button"),
                )
                SelectionChip(
                    label = stringResource(R.string.move_to),
                    onClick = onMoveSelected,
                    containerColor = Accent,
                    contentColor = BgDeep,
                    borderColor = Accent,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.testTag("move_selected_button"),
                )
                SelectionChip(
                    label = stringResource(R.string.delete_action),
                    onClick = onDeleteSelected,
                    containerColor = DangerSoft,
                    contentColor = DangerText,
                    borderColor = Danger.copy(alpha = 0.34f),
                    modifier = Modifier.testTag("delete_selected_button"),
                )
                SelectionChip(
                    label = stringResource(R.string.cancel_action),
                    onClick = onCancelSelection,
                    modifier = Modifier.testTag("cancel_selection_button"),
                )
            }
        }
    }
}

@Composable
private fun SelectionChip(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: androidx.compose.ui.graphics.Color = BgCard,
    contentColor: androidx.compose.ui.graphics.Color = TextMain,
    borderColor: androidx.compose.ui.graphics.Color = BorderSubtle,
    fontWeight: FontWeight = FontWeight.Medium,
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(containerColor)
            .border(1.dp, borderColor, RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = contentColor,
            fontWeight = fontWeight,
        )
    }
}
