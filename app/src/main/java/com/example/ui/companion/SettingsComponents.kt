package com.example.ui.companion

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.KeyDensity
import com.example.data.KeyTextColor
import com.example.data.KeyboardSettings
import com.example.data.OverlayOpacity
import com.example.ui.theme.CyanElectric
import com.example.ui.theme.CyanGlow
import com.example.ui.theme.CyanSoft
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassBorderHighlight
import com.example.ui.theme.GlassElevated
import com.example.ui.theme.GlassFocusBorder
import com.example.ui.theme.GlassFocusSurface
import com.example.ui.theme.GlassSurface
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.KeyDefaultSurface
import com.example.ui.theme.ObsidianDeep
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
internal fun GlassCard(
  modifier: Modifier = Modifier,
  contentPadding: androidx.compose.ui.unit.Dp = 18.dp,
  content: @Composable ColumnScope.() -> Unit,
) {
  val shape = RoundedCornerShape(20.dp)
  Surface(
    shape = shape,
    color = GlassSurface,
    border = BorderStroke(1.dp, GlassBorder),
    modifier = modifier,
  ) {
    Column(
      modifier = Modifier.padding(contentPadding),
      verticalArrangement = Arrangement.spacedBy(14.dp),
      content = content,
    )
  }
}

@Composable
internal fun TvFocusWrapper(
  shape: Shape,
  modifier: Modifier = Modifier,
  content: @Composable (Modifier) -> Unit,
) {
  var isFocused by remember { mutableStateOf(false) }
  val scale by animateFloatAsState(
    targetValue = if (isFocused) 1.03f else 1f,
    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
    label = "tv_focus_scale",
  )
  Box(
    modifier = modifier
      .graphicsLayer {
        scaleX = scale
        scaleY = scale
      }
      .then(
        if (isFocused) {
          Modifier
            .shadow(
              elevation = 14.dp,
              shape = shape,
              ambientColor = CyanElectric,
              spotColor = CyanElectric,
            )
            .border(width = 2.dp, color = GlassFocusBorder, shape = shape)
        } else {
          Modifier
        }
      )
      .padding(3.dp),
  ) {
    content(Modifier.onFocusChanged { isFocused = it.hasFocus })
  }
}

@Composable
internal fun StatusPill(
  isEnabled: Boolean,
  isDefault: Boolean,
) {
  val (label, dotColor, bgColor) = when {
    isEnabled && isDefault -> Triple("Active", StatusSuccess, StatusSuccess.copy(alpha = 0.14f))
    isEnabled -> Triple("Enabled · Not Active", StatusWarning, StatusWarning.copy(alpha = 0.14f))
    else -> Triple("Setup Needed", CyanElectric, CyanElectric.copy(alpha = 0.14f))
  }
  Surface(
    shape = CircleShape,
    color = bgColor,
    border = BorderStroke(1.dp, dotColor.copy(alpha = 0.45f)),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Box(
        modifier = Modifier
          .size(8.dp)
          .clip(CircleShape)
          .background(dotColor),
      )
      Text(
        text = label,
        color = dotColor,
        style = MaterialTheme.typography.labelLarge,
        fontSize = 13.sp,
        fontWeight = FontWeight.SemiBold,
      )
    }
  }
}

@Composable
internal fun LiveKeyboardPreviewCard(
  settings: KeyboardSettings,
  modifier: Modifier = Modifier,
) {
  val previewWidthFraction by animateFloatAsState(
    targetValue = settings.keyDensity.widthFraction,
    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
    label = "preview_width",
  )
  val previewAlpha by animateFloatAsState(
    targetValue = settings.overlayOpacity.alpha,
    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
    label = "preview_alpha",
  )
  val keyTextColor = settings.keyTextColor.color
  val keyScale = settings.keyDensity.contentScale

  GlassCard(modifier = modifier, contentPadding = 16.dp) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = "LIVE PREVIEW",
        style = MaterialTheme.typography.labelSmall,
        color = CyanSoft,
        letterSpacing = 1.6.sp,
        fontWeight = FontWeight.SemiBold,
      )
      Text(
        text = "${settings.keyDensity.label} · ${(settings.overlayOpacity.alpha * 100).toInt()}%",
        style = MaterialTheme.typography.labelSmall,
        color = TextSecondary,
      )
    }

    // Mini cinema backdrop so transparency & size changes pop immediately
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .height(210.dp)
        .clip(RoundedCornerShape(16.dp))
        .border(1.dp, GlassBorderHighlight, RoundedCornerShape(16.dp)),
    ) {
      Canvas(modifier = Modifier.fillMaxSize()) {
        drawRect(
          brush = Brush.linearGradient(
            colors = listOf(Color(0xFF0F172A), Color(0xFF1E3A5F), Color(0xFF0B2535)),
            start = Offset.Zero,
            end = Offset(size.width, size.height),
          )
        )
        drawCircle(
          brush = Brush.radialGradient(
            colors = listOf(Color(0x8838BDF8), Color.Transparent),
            center = Offset(size.width * 0.22f, size.height * 0.28f),
            radius = size.width * 0.42f,
          ),
          center = Offset(size.width * 0.22f, size.height * 0.28f),
          radius = size.width * 0.42f,
        )
        drawCircle(
          brush = Brush.radialGradient(
            colors = listOf(Color(0x66818CF8), Color.Transparent),
            center = Offset(size.width * 0.78f, size.height * 0.70f),
            radius = size.width * 0.46f,
          ),
          center = Offset(size.width * 0.78f, size.height * 0.70f),
          radius = size.width * 0.46f,
        )
        drawCircle(
          brush = Brush.radialGradient(
            colors = listOf(Color(0x5534D399), Color.Transparent),
            center = Offset(size.width * 0.52f, size.height * 0.90f),
            radius = size.width * 0.36f,
          ),
          center = Offset(size.width * 0.52f, size.height * 0.90f),
          radius = size.width * 0.36f,
        )
      }

      // Mock TV app bar floating above the keyboard overlay
      Row(
        modifier = Modifier
          .align(Alignment.TopStart)
          .padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Box(
          modifier = Modifier
            .size(width = 48.dp, height = 10.dp)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.22f)),
        )
        Box(
          modifier = Modifier
            .size(width = 84.dp, height = 10.dp)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.12f)),
        )
      }

      // Actual scaled preview keyboard docked at bottom
      val panelShape = if (previewWidthFraction < 0.99f) {
        RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp)
      } else {
        RoundedCornerShape(0.dp)
      }
      val keySurfaceAlpha = (previewAlpha * 0.55f).coerceIn(0.30f, 0.68f)

      Column(
        modifier = Modifier
          .align(Alignment.BottomCenter)
          .fillMaxWidth(previewWidthFraction)
          .clip(panelShape)
          .background(
            Brush.verticalGradient(
              colors = listOf(
                ObsidianDeep.copy(alpha = (previewAlpha - 0.06f).coerceAtLeast(0.45f)),
                ObsidianDeep.copy(alpha = previewAlpha),
              )
            )
          )
          .border(1.dp, Color(0x2EFFFFFF), panelShape)
          .padding(horizontal = 8.dp, vertical = 7.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        AnimatedVisibility(
          visible = settings.showSuggestions,
          enter = fadeIn() + expandVertically(),
          exit = fadeOut() + shrinkVertically(),
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(bottom = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
          ) {
            listOf("netflix", "youtube", "search").forEachIndexed { idx, word ->
              Box(
                modifier = Modifier
                  .weight(1f)
                  .height(17.dp)
                  .clip(CircleShape)
                  .background(
                    if (idx == 0) GlassElevated.copy(alpha = (keySurfaceAlpha + 0.2f).coerceAtMost(0.92f))
                    else KeyDefaultSurface.copy(alpha = keySurfaceAlpha)
                  )
                  .border(
                    width = 0.6.dp,
                    color = if (idx == 0) Color.White.copy(alpha = 0.45f) else GlassBorder,
                    shape = CircleShape,
                  ),
                contentAlignment = Alignment.Center,
              ) {
                Text(
                  text = word,
                  color = if (idx == 0) TextPrimary else TextSecondary,
                  fontSize = (8.5f * keyScale).coerceIn(7.5f, 10f).sp,
                  maxLines = 1,
                )
              }
            }
          }
        }

        PreviewKeyRow(
          keys = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0"),
          hints = listOf("!", "@", "#", "$", "%", "^", "&", "*", "(", ")"),
          keyTextColor = keyTextColor,
          keySurfaceAlpha = keySurfaceAlpha,
          keyScale = keyScale,
          focusedIndex = -1,
        )
        PreviewKeyRow(
          keys = listOf("q", "w", "e", "r", "t", "y", "u", "i", "o", "p"),
          hints = listOf("Q", "W", "E", "R", "T", "Y", "U", "I", "O", "P"),
          keyTextColor = keyTextColor,
          keySurfaceAlpha = keySurfaceAlpha,
          keyScale = keyScale,
          focusedIndex = 2,
        )
        PreviewKeyRow(
          keys = listOf("a", "s", "d", "f", "g", "h", "j", "k", "l", "/"),
          hints = listOf("A", "S", "D", "F", "G", "H", "J", "K", "L", null),
          keyTextColor = keyTextColor,
          keySurfaceAlpha = keySurfaceAlpha,
          keyScale = keyScale,
          focusedIndex = -1,
        )
        // Compact bottom row
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(3.dp),
        ) {
          Box(
            modifier = Modifier
              .weight(1.4f)
              .height(20.dp)
              .clip(RoundedCornerShape(4.dp))
              .background(GlassElevated.copy(alpha = keySurfaceAlpha))
              .border(0.6.dp, GlassBorder, RoundedCornerShape(4.dp)),
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = "SYM",
              color = TextPrimary,
              fontFamily = JetBrainsMonoFontFamily,
              fontSize = 7.sp,
              fontWeight = FontWeight.SemiBold,
            )
          }
          Box(
            modifier = Modifier
              .weight(4.2f)
              .height(20.dp)
              .clip(RoundedCornerShape(4.dp))
              .background(KeyDefaultSurface.copy(alpha = keySurfaceAlpha))
              .border(0.6.dp, GlassBorder, RoundedCornerShape(4.dp)),
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = "SPACE",
              color = TextSecondary,
              fontFamily = JetBrainsMonoFontFamily,
              fontSize = 7.sp,
            )
          }
          Box(
            modifier = Modifier
              .weight(1.8f)
              .height(20.dp)
              .clip(RoundedCornerShape(4.dp))
              .background(Color.White.copy(alpha = 0.22f))
              .border(0.6.dp, Color.White.copy(alpha = 0.45f), RoundedCornerShape(4.dp)),
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = "Go",
              color = TextPrimary,
              fontFamily = SpaceGroteskFontFamily,
              fontSize = 7.5.sp,
              fontWeight = FontWeight.SemiBold,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun PreviewKeyRow(
  keys: List<String>,
  hints: List<String?>,
  keyTextColor: Color,
  keySurfaceAlpha: Float,
  keyScale: Float,
  focusedIndex: Int,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(3.dp),
  ) {
    keys.forEachIndexed { idx, label ->
      val focused = idx == focusedIndex
      val hint = hints.getOrNull(idx)
      Box(
        modifier = Modifier
          .weight(1f)
          .height(24.dp)
          .clip(RoundedCornerShape(4.dp))
          .background(if (focused) Color(0xFF2B3547) else KeyDefaultSurface.copy(alpha = keySurfaceAlpha))
          .border(
            width = if (focused) 1.2.dp else 0.5.dp,
            color = if (focused) Color.White else GlassBorder,
            shape = RoundedCornerShape(4.dp),
          ),
      ) {
        if (hint != null) {
          Text(
            text = hint,
            color = if (focused) Color.White else keyTextColor.copy(alpha = 0.72f),
            fontFamily = JetBrainsMonoFontFamily,
            fontSize = (5.5f * keyScale).coerceIn(5f, 6.8f).sp,
            modifier = Modifier
              .align(Alignment.TopEnd)
              .padding(top = 1.dp, end = 2.dp),
            maxLines = 1,
          )
        }
        Text(
          text = label,
          color = keyTextColor,
          fontFamily = SpaceGroteskFontFamily,
          fontWeight = if (focused) FontWeight.Bold else FontWeight.Medium,
          fontSize = (10.5f * keyScale).coerceIn(8.5f, 12.5f).sp,
          modifier = Modifier.align(Alignment.Center),
          maxLines = 1,
        )
      }
    }
  }
}

@Composable
internal fun ColorSwatchTile(
  option: KeyTextColor,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var isFocused by remember { mutableStateOf(false) }
  val scale by animateFloatAsState(
    targetValue = if (isFocused) 1.08f else 1f,
    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
    label = "swatch_scale",
  )

  Box(
    modifier = modifier
      .minimumInteractiveComponentSize()
      .height(48.dp)
      .graphicsLayer {
        scaleX = scale
        scaleY = scale
      }
      .clip(RoundedCornerShape(14.dp))
      .background(
        when {
          isFocused -> GlassFocusSurface
          selected -> option.color.copy(alpha = 0.16f)
          else -> Color(0x661E293B)
        }
      )
      .border(
        width = when {
          isFocused -> 2.dp
          selected -> 1.5.dp
          else -> 1.dp
        },
        color = when {
          isFocused -> GlassFocusBorder
          selected -> option.color
          else -> GlassBorder
        },
        shape = RoundedCornerShape(14.dp),
      )
      .onFocusChanged { isFocused = it.hasFocus }
      .clickable(onClick = onClick)
      .testTag("key_text_color_${option.name.lowercase()}"),
    contentAlignment = Alignment.Center,
  ) {
    Box(
      modifier = Modifier
        .size(24.dp)
        .clip(CircleShape)
        .background(option.color)
        .then(
          if (selected || isFocused) {
            Modifier.shadow(elevation = 6.dp, shape = CircleShape, ambientColor = option.color, spotColor = option.color)
          } else {
            Modifier
          }
        ),
      contentAlignment = Alignment.Center,
    ) {
      if (selected) {
        Icon(
          imageVector = Icons.Rounded.Check,
          contentDescription = option.label,
          tint = ObsidianDeep,
          modifier = Modifier.size(15.dp),
        )
      }
    }
  }
}

@Composable
internal fun OpacityPreviewTile(
  option: OverlayOpacity,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var isFocused by remember { mutableStateOf(false) }
  val scale by animateFloatAsState(
    targetValue = if (isFocused) 1.03f else 1f,
    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
    label = "opacity_tile_scale",
  )
  val shape = RoundedCornerShape(14.dp)
  val pctText = "${(option.alpha * 100).toInt()}%"
  val shortName = when (option) {
    OverlayOpacity.TRANSLUCENT -> "Glass"
    OverlayOpacity.BALANCED -> "Obsidian"
    OverlayOpacity.SOLID -> "Solid"
  }

  Surface(
    shape = shape,
    color = Color.Transparent,
    border = BorderStroke(
      width = when {
        isFocused -> 2.dp
        selected -> 1.5.dp
        else -> 1.dp
      },
      color = when {
        isFocused -> GlassFocusBorder
        selected -> CyanElectric
        else -> GlassBorder
      },
    ),
    modifier = modifier
      .minimumInteractiveComponentSize()
      .height(64.dp)
      .graphicsLayer {
        scaleX = scale
        scaleY = scale
      }
      .then(
        if (isFocused) {
          Modifier.shadow(elevation = 10.dp, shape = shape, ambientColor = CyanElectric, spotColor = CyanElectric)
        } else {
          Modifier
        }
      )
      .clip(shape)
      .onFocusChanged { isFocused = it.hasFocus }
      .clickable(onClick = onClick)
      .testTag("opacity_option_${option.name.lowercase()}"),
  ) {
    Box(modifier = Modifier.fillMaxSize()) {
      // Vibrant gradient stripe behind translucent overlay so opacity reads at a glance
      Box(
        modifier = Modifier
          .fillMaxSize()
          .background(
            Brush.linearGradient(
              colors = listOf(Color(0xFF0EA5E9), Color(0xFF6366F1), Color(0xFF14B8A6))
            )
          ),
      )
      Box(
        modifier = Modifier
          .fillMaxSize()
          .background(ObsidianDeep.copy(alpha = option.alpha)),
      )
      Column(
        modifier = Modifier
          .fillMaxSize()
          .padding(horizontal = 12.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        Text(
          text = shortName,
          color = if (selected || isFocused) TextPrimary else TextSecondary,
          style = MaterialTheme.typography.titleMedium,
          fontSize = 14.sp,
          fontWeight = FontWeight.SemiBold,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = pctText,
          color = if (selected || isFocused) CyanSoft else TextMuted,
          fontFamily = JetBrainsMonoFontFamily,
          fontSize = 11.sp,
          fontWeight = FontWeight.Medium,
        )
      }
    }
  }
}

@Composable
internal fun DensitySegmentTile(
  option: KeyDensity,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var isFocused by remember { mutableStateOf(false) }
  val scale by animateFloatAsState(
    targetValue = if (isFocused) 1.03f else 1f,
    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
    label = "density_scale",
  )
  val shape = RoundedCornerShape(14.dp)

  Surface(
    shape = shape,
    color = when {
      isFocused -> GlassFocusSurface
      selected -> CyanGlow.copy(alpha = 0.25f)
      else -> Color(0x661E293B)
    },
    border = BorderStroke(
      width = when {
        isFocused -> 2.dp
        selected -> 1.5.dp
        else -> 1.dp
      },
      color = when {
        isFocused -> GlassFocusBorder
        selected -> CyanElectric
        else -> GlassBorder
      },
    ),
    modifier = modifier
      .minimumInteractiveComponentSize()
      .height(58.dp)
      .graphicsLayer {
        scaleX = scale
        scaleY = scale
      }
      .clip(shape)
      .onFocusChanged { isFocused = it.hasFocus }
      .clickable(onClick = onClick)
      .testTag("density_option_${option.name.lowercase()}"),
  ) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .padding(horizontal = 10.dp),
      verticalArrangement = Arrangement.Center,
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      // Proportional width indicator bar matching 60%, 80%, 100%
      Box(
        modifier = Modifier
          .fillMaxWidth(0.75f)
          .height(6.dp)
          .clip(CircleShape)
          .background(Color.White.copy(alpha = 0.12f)),
        contentAlignment = Alignment.Center,
      ) {
        Box(
          modifier = Modifier
            .fillMaxWidth(option.widthFraction)
            .height(6.dp)
            .clip(CircleShape)
            .background(if (selected || isFocused) CyanElectric else TextMuted),
        )
      }
      Spacer(modifier = Modifier.height(7.dp))
      Text(
        text = option.label,
        color = if (selected || isFocused) TextPrimary else TextSecondary,
        style = MaterialTheme.typography.labelLarge,
        fontSize = 13.sp,
        fontWeight = if (selected || isFocused) FontWeight.SemiBold else FontWeight.Medium,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
internal fun GlassToggleRow(
  title: String,
  description: String,
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit,
  testTag: String,
) {
  var isFocused by remember { mutableStateOf(false) }
  val scale by animateFloatAsState(
    targetValue = if (isFocused) 1.015f else 1f,
    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
    label = "toggle_scale",
  )
  val shape = RoundedCornerShape(14.dp)

  Surface(
    shape = shape,
    color = if (isFocused) GlassFocusSurface else Color(0x661E293B),
    border = BorderStroke(
      width = if (isFocused) 2.dp else 1.dp,
      color = if (isFocused) GlassFocusBorder else GlassBorder,
    ),
    modifier = Modifier
      .fillMaxWidth()
      .graphicsLayer {
        scaleX = scale
        scaleY = scale
      }
      .clip(shape)
      .focusProperties {
        left = FocusRequester.Cancel
        right = FocusRequester.Cancel
      }
      .onFocusChanged { isFocused = it.hasFocus }
      .clickable { onCheckedChange(!checked) }
      .testTag(testTag),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 16.dp, vertical = 12.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column(
        modifier = Modifier
          .weight(1f)
          .padding(end = 14.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
      ) {
        Text(
          text = title,
          style = MaterialTheme.typography.titleMedium,
          color = TextPrimary,
          fontSize = 15.sp,
        )
        Text(
          text = description,
          style = MaterialTheme.typography.bodyMedium,
          color = TextSecondary,
          fontSize = 13.sp,
        )
      }
      Switch(
        checked = checked,
        onCheckedChange = null,
        colors = SwitchDefaults.colors(
          checkedThumbColor = ObsidianDeep,
          checkedTrackColor = CyanElectric,
          uncheckedTrackColor = Color(0xFF1E293B),
          uncheckedBorderColor = GlassBorderHighlight,
        ),
      )
    }
  }
}
