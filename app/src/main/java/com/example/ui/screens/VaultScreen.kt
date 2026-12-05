package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.TotpAccountEntity
import com.example.ui.TotpCodeItem
import com.example.ui.VaultFilter
import com.example.ui.VaultUiState
import com.example.ui.components.PxioTopBar
import com.example.ui.components.TotpAccountCard

@Composable
fun VaultScreen(
  uiState: VaultUiState,
  onSearchQueryChange: (String) -> Unit,
  onFilterChange: (VaultFilter) -> Unit,
  onRevealAccount: (Long) -> Unit,
  onCopySuccess: (String) -> Unit,
  onShowDetail: (TotpCodeItem) -> Unit,
  onTogglePin: (TotpAccountEntity) -> Unit,
  onEditAccount: (TotpAccountEntity) -> Unit,
  onDeleteAccount: (TotpAccountEntity) -> Unit,
  onOpenScanner: () -> Unit,
  onOpenManualAdd: () -> Unit,
  onPickQrFromGallery: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val clipboardManager = LocalClipboardManager.current
  val haptic = LocalHapticFeedback.current

  Column(
    modifier = modifier.fillMaxSize(),
  ) {
    PxioTopBar(accountCount = uiState.totalAccountsCount)

    if (!uiState.isLoaded) {
      Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
      ) {
        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
      }
      return
    }

    if (uiState.totalAccountsCount == 0) {
      EmptyVaultContent(
        onOpenScanner = onOpenScanner,
        onOpenManualAdd = onOpenManualAdd,
        onPickQrFromGallery = onPickQrFromGallery,
        modifier = Modifier.fillMaxSize(),
      )
      return
    }

    BoxWithConstraints(
      modifier = Modifier.fillMaxSize(),
      contentAlignment = Alignment.TopCenter,
    ) {
      val columns = if (maxWidth >= 680.dp) 2 else 1

      Column(
        modifier = Modifier
          .fillMaxSize()
          .widthIn(max = 920.dp),
      ) {
        OutlinedTextField(
          value = uiState.searchQuery,
          onValueChange = onSearchQueryChange,
          placeholder = { Text(stringResource(R.string.search_placeholder)) },
          leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
          trailingIcon = {
            if (uiState.searchQuery.isNotEmpty()) {
              IconButton(onClick = { onSearchQueryChange("") }) {
                Icon(Icons.Filled.Close, contentDescription = "Limpiar búsqueda")
              }
            }
          },
          singleLine = true,
          shape = MaterialTheme.shapes.large,
          colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            focusedBorderColor = MaterialTheme.colorScheme.primary,
            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
          ),
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .testTag("vault_search_input"),
        )

        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 10.dp),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          VaultFilter.entries.forEach { filter ->
            FilterChip(
              selected = uiState.filter == filter,
              onClick = { onFilterChange(filter) },
              label = { Text(filter.label) },
              modifier = Modifier.testTag("filter_${filter.name.lowercase()}"),
            )
          }
        }

        if (uiState.items.isEmpty()) {
          Column(
            modifier = Modifier
              .fillMaxSize()
              .padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
          ) {
            Icon(
              imageVector = Icons.Filled.SearchOff,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.size(48.dp),
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
              text = "Sin coincidencias",
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
              text = "Prueba con otro término de búsqueda o cambia el filtro.",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              textAlign = TextAlign.Center,
            )
          }
        } else {
          val pinned = uiState.items.filter { it.entity.isPinned }
          val unpinned = uiState.items.filter { !it.entity.isPinned }

          LazyVerticalGrid(
            columns = GridCells.Fixed(columns),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 96.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize(),
          ) {
            if (pinned.isNotEmpty()) {
              item(span = { GridItemSpan(columns) }) {
                Text(
                  text = stringResource(R.string.section_pinned),
                  style = MaterialTheme.typography.labelLarge,
                  color = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.padding(top = 4.dp, bottom = 2.dp),
                )
              }
              items(pinned, key = { "pin_${it.entity.id}" }) { item ->
                TotpAccountCard(
                  item = item,
                  showNextCodePreview = uiState.preferences.showNextCodePreview,
                  onCopyOrReveal = {
                    if (!item.isRevealed) {
                      onRevealAccount(item.entity.id)
                    } else {
                      haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                      clipboardManager.setText(AnnotatedString(item.rawCode))
                      onCopySuccess(item.entity.issuer)
                    }
                  },
                  onShowDetail = { onShowDetail(item) },
                  onTogglePin = { onTogglePin(item.entity) },
                  onEdit = { onEditAccount(item.entity) },
                  onDelete = { onDeleteAccount(item.entity) },
                )
              }
            }

            if (unpinned.isNotEmpty()) {
              if (pinned.isNotEmpty()) {
                item(span = { GridItemSpan(columns) }) {
                  Text(
                    text = stringResource(R.string.section_all_accounts),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 8.dp, bottom = 2.dp),
                  )
                }
              }
              items(unpinned, key = { it.entity.id }) { item ->
                TotpAccountCard(
                  item = item,
                  showNextCodePreview = uiState.preferences.showNextCodePreview,
                  onCopyOrReveal = {
                    if (!item.isRevealed) {
                      onRevealAccount(item.entity.id)
                    } else {
                      haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                      clipboardManager.setText(AnnotatedString(item.rawCode))
                      onCopySuccess(item.entity.issuer)
                    }
                  },
                  onShowDetail = { onShowDetail(item) },
                  onTogglePin = { onTogglePin(item.entity) },
                  onEdit = { onEditAccount(item.entity) },
                  onDelete = { onDeleteAccount(item.entity) },
                )
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun EmptyVaultContent(
  onOpenScanner: () -> Unit,
  onOpenManualAdd: () -> Unit,
  onPickQrFromGallery: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Column(
    modifier = modifier
      .verticalScroll(rememberScrollState())
      .padding(horizontal = 24.dp, vertical = 16.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.Center,
  ) {
    Surface(
      modifier = Modifier
        .widthIn(max = 380.dp)
        .fillMaxWidth(),
      shape = MaterialTheme.shapes.extraLarge,
      color = MaterialTheme.colorScheme.surfaceContainerLow,
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
      Column(
        modifier = Modifier.padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        Image(
          painter = painterResource(id = R.drawable.img_vault_empty),
          contentDescription = "Ilustración de bóveda segura vacía",
          contentScale = ContentScale.Crop,
          modifier = Modifier
            .fillMaxWidth()
            .height(190.dp)
            .clip(RoundedCornerShape(18.dp)),
        )
        Spacer(modifier = Modifier.height(20.dp))
        Text(
          text = stringResource(R.string.vault_empty_title),
          style = MaterialTheme.typography.headlineSmall,
          color = MaterialTheme.colorScheme.onSurface,
          textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
          text = stringResource(R.string.vault_empty_subtitle),
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(22.dp))

        Button(
          onClick = onOpenScanner,
          modifier = Modifier
            .fillMaxWidth()
            .height(50.dp)
            .testTag("empty_scan_qr_button"),
        ) {
          Icon(Icons.Filled.QrCodeScanner, contentDescription = null)
          Spacer(modifier = Modifier.width(8.dp))
          Text(stringResource(R.string.action_scan_qr))
        }
        Spacer(modifier = Modifier.height(10.dp))

        OutlinedButton(
          onClick = onOpenManualAdd,
          modifier = Modifier
            .fillMaxWidth()
            .height(50.dp)
            .testTag("empty_manual_add_button"),
        ) {
          Icon(Icons.Filled.Key, contentDescription = null)
          Spacer(modifier = Modifier.width(8.dp))
          Text(stringResource(R.string.action_add_manual))
        }
        Spacer(modifier = Modifier.height(6.dp))

        TextButton(
          onClick = onPickQrFromGallery,
          modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .testTag("empty_gallery_qr_button"),
        ) {
          Icon(Icons.Filled.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(8.dp))
          Text(stringResource(R.string.action_pick_qr_image))
        }
      }
    }
    Spacer(modifier = Modifier.height(64.dp))
  }
}
