package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import top.pxio.authenticator.R
import com.example.ui.TotpCodeItem
import com.example.ui.theme.IssuerBadgeColors
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalPxioExtendedColors
import com.example.ui.theme.SpaceGroteskFontFamily

@Composable
fun PxioGlassShieldLogo(
  size: Dp = 44.dp,
  cornerRadius: Dp = 14.dp,
  modifier: Modifier = Modifier,
) {
  val shape = RoundedCornerShape(cornerRadius)
  Box(
    modifier = modifier
      .size(size)
      .clip(shape)
      .background(
        Brush.linearGradient(
          colors = listOf(
            MaterialTheme.colorScheme.primary.copy(alpha = 0.22f),
            MaterialTheme.colorScheme.secondary.copy(alpha = 0.14f),
            MaterialTheme.colorScheme.surface.copy(alpha = 0.65f),
          )
        )
      )
      .border(
        width = 1.dp,
        brush = Brush.linearGradient(
          colors = listOf(
            Color.White.copy(alpha = 0.36f),
            MaterialTheme.colorScheme.primary.copy(alpha = 0.45f),
            MaterialTheme.colorScheme.secondary.copy(alpha = 0.25f),
          )
        ),
        shape = shape,
      ),
    contentAlignment = Alignment.Center,
  ) {
    Image(
      painter = painterResource(id = R.drawable.img_pxio_shield_logo),
      contentDescription = "Logo escudo de Pxio Auntenticator",
      contentScale = ContentScale.Crop,
      modifier = Modifier
        .fillMaxSize()
        .clip(shape),
    )
    // Top-left glass specular sheen overlay
    Box(
      modifier = Modifier
        .fillMaxSize()
        .background(
          Brush.linearGradient(
            colors = listOf(
              Color.White.copy(alpha = 0.16f),
              Color.Transparent,
              Color.Transparent,
            )
          )
        ),
    )
  }
}

@Composable
fun PxioTopBar(
  accountCount: Int,
  modifier: Modifier = Modifier,
) {
  Row(
    modifier = modifier
      .fillMaxWidth()
      .padding(horizontal = 20.dp, vertical = 14.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Row(verticalAlignment = Alignment.CenterVertically) {
      PxioGlassShieldLogo(
        size = 54.dp,
        cornerRadius = 16.dp,
      )
      Spacer(modifier = Modifier.width(12.dp))
      Column {
        Text(
          text = stringResource(R.string.app_name),
          style = MaterialTheme.typography.titleLarge.copy(fontFamily = SpaceGroteskFontFamily),
          color = MaterialTheme.colorScheme.onBackground,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = if (accountCount == 1) "1 clave protegida" else "$accountCount claves protegidas",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }

    Surface(
      shape = RoundedCornerShape(999.dp),
      color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
    ) {
      Row(
        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Box(
          modifier = Modifier
            .size(7.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primary),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
          text = "TOTP",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onPrimaryContainer,
        )
      }
    }
  }
}

@Composable
fun IssuerAvatar(
  issuer: String,
  colorIndex: Int,
  modifier: Modifier = Modifier,
) {
  val accentColor = IssuerBadgeColors[colorIndex.coerceIn(0, IssuerBadgeColors.lastIndex)]
  val initials = remember(issuer) {
    val words = issuer.trim().split(" ").filter { it.isNotBlank() }
    when {
      words.size >= 2 -> "${words[0].first().uppercaseChar()}${words[1].first().uppercaseChar()}"
      words.isNotEmpty() -> words[0].take(2).uppercase()
      else -> "PX"
    }
  }

  Box(
    modifier = modifier
      .size(44.dp)
      .clip(RoundedCornerShape(14.dp))
      .background(
        Brush.radialGradient(
          colors = listOf(
            accentColor.copy(alpha = 0.28f),
            accentColor.copy(alpha = 0.12f),
          )
        )
      ),
    contentAlignment = Alignment.Center,
  ) {
    Text(
      text = initials,
      style = MaterialTheme.typography.titleSmall.copy(
        fontFamily = SpaceGroteskFontFamily,
        fontWeight = FontWeight.Bold,
      ),
      color = accentColor,
    )
  }
}

@Composable
fun TotpTimerRing(
  remainingSeconds: Int,
  progress: Float,
  modifier: Modifier = Modifier,
) {
  val extended = LocalPxioExtendedColors.current
  val ringColor by animateColorAsState(
    targetValue = when {
      remainingSeconds <= 4 -> extended.timerCritical
      remainingSeconds <= 8 -> extended.timerWarning
      else -> extended.timerSafe
    },
    animationSpec = tween(durationMillis = 250),
    label = "timerRingColor",
  )

  val infiniteTransition = rememberInfiniteTransition(label = "urgentPulse")
  val pulseAlpha by infiniteTransition.animateFloat(
    initialValue = 1f,
    targetValue = 0.45f,
    animationSpec = infiniteRepeatable(
      animation = tween(450, easing = FastOutSlowInEasing),
      repeatMode = RepeatMode.Reverse,
    ),
    label = "pulseAlpha",
  )

  val effectiveColor = if (remainingSeconds <= 4) ringColor.copy(alpha = pulseAlpha) else ringColor
  val trackColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)

  Box(
    modifier = modifier.size(46.dp),
    contentAlignment = Alignment.Center,
  ) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      val strokeWidth = 3.5.dp.toPx()
      drawArc(
        color = trackColor,
        startAngle = 0f,
        sweepAngle = 360f,
        useCenter = false,
        style = Stroke(width = strokeWidth),
      )
      drawArc(
        color = effectiveColor,
        startAngle = -90f,
        sweepAngle = 360f * progress.coerceIn(0f, 1f),
        useCenter = false,
        style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
      )
    }
    Text(
      text = "${remainingSeconds}s",
      style = MaterialTheme.typography.labelSmall.copy(
        fontFamily = JetBrainsMonoFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 11.sp,
      ),
      color = ringColor,
    )
  }
}

@Composable
fun TotpAccountCard(
  item: TotpCodeItem,
  showNextCodePreview: Boolean,
  onCopyOrReveal: () -> Unit,
  onShowDetail: () -> Unit,
  onTogglePin: () -> Unit,
  onEdit: () -> Unit,
  onDelete: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val extended = LocalPxioExtendedColors.current
  var menuExpanded by remember { mutableStateOf(false) }

  val codeColor by animateColorAsState(
    targetValue = when {
      !item.isRevealed -> MaterialTheme.colorScheme.onSurfaceVariant
      item.remainingSeconds <= 4 -> extended.timerCritical
      else -> extended.monoCode
    },
    animationSpec = tween(220),
    label = "codeTextColor",
  )

  Surface(
    modifier = modifier
      .fillMaxWidth()
      .testTag("totp_card_${item.entity.id}")
      .clip(MaterialTheme.shapes.large)
      .clickable(onClick = onCopyOrReveal),
    shape = MaterialTheme.shapes.large,
    color = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.90f),
    tonalElevation = 2.dp,
    border = BorderStroke(
      width = 1.dp,
      brush = if (item.entity.isPinned) {
        Brush.linearGradient(
          colors = listOf(
            MaterialTheme.colorScheme.primary.copy(alpha = 0.55f),
            MaterialTheme.colorScheme.secondary.copy(alpha = 0.30f),
          )
        )
      } else {
        Brush.linearGradient(
          colors = listOf(
            Color.White.copy(alpha = 0.14f),
            extended.cardBorder,
          )
        )
      },
    ),
  ) {
    Column(
      modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        IssuerAvatar(
          issuer = item.entity.issuer,
          colorIndex = item.entity.colorIndex,
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
              text = item.entity.issuer,
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.onSurface,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.weight(1f, fill = false),
            )
            if (item.entity.isPinned) {
              Spacer(modifier = Modifier.width(6.dp))
              Icon(
                imageVector = Icons.Filled.PushPin,
                contentDescription = "Fijado",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(14.dp),
              )
            }
          }
          Text(
            text = item.entity.accountName,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }

        Box {
          IconButton(
            onClick = { menuExpanded = true },
            modifier = Modifier
              .minimumInteractiveComponentSize()
              .testTag("account_menu_${item.entity.id}"),
          ) {
            Icon(
              imageVector = Icons.Filled.MoreVert,
              contentDescription = "Opciones de cuenta",
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          DropdownMenu(
            expanded = menuExpanded,
            onDismissRequest = { menuExpanded = false },
          ) {
            DropdownMenuItem(
              text = { Text("Copiar código") },
              leadingIcon = { Icon(Icons.Filled.ContentCopy, contentDescription = null) },
              onClick = {
                menuExpanded = false
                onCopyOrReveal()
              },
            )
            DropdownMenuItem(
              text = { Text("Ver QR y detalles") },
              leadingIcon = { Icon(Icons.Filled.QrCode2, contentDescription = null) },
              onClick = {
                menuExpanded = false
                onShowDetail()
              },
            )
            DropdownMenuItem(
              text = { Text(if (item.entity.isPinned) "Desfijar" else "Fijar arriba") },
              leadingIcon = {
                Icon(
                  if (item.entity.isPinned) Icons.Outlined.PushPin else Icons.Filled.PushPin,
                  contentDescription = null,
                )
              },
              onClick = {
                menuExpanded = false
                onTogglePin()
              },
            )
            DropdownMenuItem(
              text = { Text("Editar") },
              leadingIcon = { Icon(Icons.Filled.Edit, contentDescription = null) },
              onClick = {
                menuExpanded = false
                onEdit()
              },
            )
            DropdownMenuItem(
              text = { Text("Eliminar", color = MaterialTheme.colorScheme.error) },
              leadingIcon = {
                Icon(
                  Icons.Filled.DeleteOutline,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.error,
                )
              },
              onClick = {
                menuExpanded = false
                onDelete()
              },
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(14.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
              text = if (item.isRevealed) item.formattedCode else stringResource(R.string.code_hidden_mask),
              style = MaterialTheme.typography.displaySmall.copy(
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 31.sp,
                letterSpacing = 1.5.sp,
              ),
              color = codeColor,
              maxLines = 1,
            )
            Spacer(modifier = Modifier.width(8.dp))
            Icon(
              imageVector = if (item.isRevealed) Icons.Filled.ContentCopy else Icons.Filled.Visibility,
              contentDescription = if (item.isRevealed) "Tocar para copiar" else "Tocar para revelar",
              tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
              modifier = Modifier.size(16.dp),
            )
          }

          AnimatedVisibility(
            visible = showNextCodePreview && item.isRevealed && item.remainingSeconds <= 6,
          ) {
            Text(
              text = "Siguiente: ${item.nextFormattedCode}",
              style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
              color = MaterialTheme.colorScheme.secondary,
              modifier = Modifier.padding(top = 4.dp),
            )
          }
        }

        TotpTimerRing(
          remainingSeconds = item.remainingSeconds,
          progress = item.progress,
        )
      }
    }
  }
}

@Composable
fun VaultSkeletonList(
  includeTopBar: Boolean,
  modifier: Modifier = Modifier,
) {
  val transition = rememberInfiniteTransition(label = "skeletonShimmer")
  val shimmerTranslate by transition.animateFloat(
    initialValue = -400f,
    targetValue = 1200f,
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = 1250, easing = FastOutSlowInEasing),
      repeatMode = RepeatMode.Restart,
    ),
    label = "shimmerX",
  )

  val baseColor = MaterialTheme.colorScheme.surfaceContainerHigh
  val highlightColor = MaterialTheme.colorScheme.surfaceContainerHighest
  val shimmerBrush = Brush.linearGradient(
    colors = listOf(baseColor, highlightColor, baseColor),
    start = androidx.compose.ui.geometry.Offset(shimmerTranslate, 0f),
    end = androidx.compose.ui.geometry.Offset(shimmerTranslate + 320f, 180f),
  )

  Column(
    modifier = modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background),
  ) {
    if (includeTopBar) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Box(
            modifier = Modifier
              .size(54.dp)
              .clip(RoundedCornerShape(16.dp))
              .background(shimmerBrush),
          )
          Spacer(modifier = Modifier.width(12.dp))
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(
              modifier = Modifier
                .width(156.dp)
                .height(18.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(shimmerBrush),
            )
            Box(
              modifier = Modifier
                .width(104.dp)
                .height(12.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(shimmerBrush),
            )
          }
        }
        Box(
          modifier = Modifier
            .width(64.dp)
            .height(26.dp)
            .clip(RoundedCornerShape(999.dp))
            .background(shimmerBrush),
        )
      }
    }

    // Search bar skeleton
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 20.dp)
        .height(52.dp)
        .clip(MaterialTheme.shapes.large)
        .background(shimmerBrush),
    )

    // Filter chips skeleton
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 20.dp, vertical = 12.dp),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Box(
        modifier = Modifier
          .width(74.dp)
          .height(32.dp)
          .clip(RoundedCornerShape(10.dp))
          .background(shimmerBrush),
      )
      Box(
        modifier = Modifier
          .width(80.dp)
          .height(32.dp)
          .clip(RoundedCornerShape(10.dp))
          .background(shimmerBrush),
      )
    }

    // TOTP card skeletons
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 20.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      repeat(3) {
        Surface(
          modifier = Modifier.fillMaxWidth(),
          shape = MaterialTheme.shapes.large,
          color = MaterialTheme.colorScheme.surfaceContainerLow,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
          Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Box(
                modifier = Modifier
                  .size(44.dp)
                  .clip(RoundedCornerShape(14.dp))
                  .background(shimmerBrush),
              )
              Spacer(modifier = Modifier.width(12.dp))
              Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Box(
                  modifier = Modifier
                    .width(120.dp)
                    .height(16.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(shimmerBrush),
                )
                Box(
                  modifier = Modifier
                    .width(170.dp)
                    .height(12.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(shimmerBrush),
                )
              }
            }
            Spacer(modifier = Modifier.height(16.dp))
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Box(
                modifier = Modifier
                  .width(148.dp)
                  .height(32.dp)
                  .clip(RoundedCornerShape(8.dp))
                  .background(shimmerBrush),
              )
              Box(
                modifier = Modifier
                  .size(46.dp)
                  .clip(CircleShape)
                  .background(shimmerBrush),
              )
            }
          }
        }
      }
    }
  }
}

