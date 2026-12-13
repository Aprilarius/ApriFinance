package com.aprifinance.app.core.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aprifinance.app.core.model.CurrencyFormatter
import com.aprifinance.app.core.ui.theme.LocalApriColors
import kotlin.math.roundToLong

fun Modifier.apriPressScale(
  pressedScale: Float = 0.965f,
  enabled: Boolean = true,
  onClick: () -> Unit,
): Modifier = composed {
  val interactionSource = remember { MutableInteractionSource() }
  val isPressed by interactionSource.collectIsPressedAsState()
  val haptic = LocalHapticFeedback.current
  val scale by animateFloatAsState(
    targetValue = if (isPressed && enabled) pressedScale else 1f,
    animationSpec = spring(
      dampingRatio = Spring.DampingRatioMediumBouncy,
      stiffness = Spring.StiffnessMedium,
    ),
    label = "apriPressScale",
  )

  this
    .graphicsLayer {
      scaleX = scale
      scaleY = scale
    }
    .clickable(
      interactionSource = interactionSource,
      indication = null,
      enabled = enabled,
      onClick = {
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        onClick()
      },
    )
}

@Composable
fun ApriCard(
  modifier: Modifier = Modifier,
  cornerRadius: Dp = 22.dp,
  onClick: (() -> Unit)? = null,
  content: @Composable ColumnScope.() -> Unit,
) {
  val apriColors = LocalApriColors.current
  val shape = RoundedCornerShape(cornerRadius)
  val interactiveModifier = if (onClick != null) {
    modifier.apriPressScale(onClick = onClick)
  } else {
    modifier
  }

  Surface(
    modifier = interactiveModifier,
    shape = shape,
    color = apriColors.cardSurface,
    border = BorderStroke(1.dp, apriColors.cardBorder),
    shadowElevation = if (apriColors.isDark) 0.dp else 1.5.dp,
  ) {
    Column(content = content)
  }
}

@Composable
fun ApriHeroCard(
  modifier: Modifier = Modifier,
  cornerRadius: Dp = 26.dp,
  content: @Composable ColumnScope.() -> Unit,
) {
  val apriColors = LocalApriColors.current
  val shape = RoundedCornerShape(cornerRadius)
  val borderBrush = Brush.linearGradient(
    colors = listOf(
      Color.White.copy(alpha = 0.22f),
      apriColors.heroGlow.copy(alpha = 0.45f),
      Color.White.copy(alpha = 0.06f),
    ),
  )

  Box(
    modifier = modifier
      .shadow(
        elevation = if (apriColors.isDark) 12.dp else 10.dp,
        shape = shape,
        ambientColor = apriColors.heroGlow.copy(alpha = 0.28f),
        spotColor = apriColors.heroGlow.copy(alpha = 0.35f),
      )
      .clip(shape)
      .background(
        brush = Brush.linearGradient(
          colors = listOf(apriColors.heroStart, apriColors.heroMid, apriColors.heroEnd),
        ),
      )
      .drawBehind {
        // Warm copper ambient radial glow (top-right)
        drawCircle(
          brush = Brush.radialGradient(
            colors = listOf(
              apriColors.heroGlow.copy(alpha = 0.44f),
              apriColors.heroGlow.copy(alpha = 0.14f),
              Color.Transparent,
            ),
            center = Offset(size.width * 0.90f, size.height * 0.10f),
            radius = size.maxDimension * 0.72f,
          ),
          radius = size.maxDimension * 0.72f,
          center = Offset(size.width * 0.90f, size.height * 0.10f),
        )
        // Subtle cool slate depth (bottom-left)
        drawCircle(
          brush = Brush.radialGradient(
            colors = listOf(
              Color(0xFF334155).copy(alpha = 0.24f),
              Color.Transparent,
            ),
            center = Offset(size.width * 0.12f, size.height * 0.92f),
            radius = size.maxDimension * 0.55f,
          ),
          radius = size.maxDimension * 0.55f,
          center = Offset(size.width * 0.12f, size.height * 0.92f),
        )
      }
      .border(width = 1.dp, brush = borderBrush, shape = shape),
  ) {
    Column(modifier = Modifier.fillMaxWidth(), content = content)
  }
}

@Composable
fun ApriIconBadge(
  icon: ImageVector,
  tint: Color,
  modifier: Modifier = Modifier,
  size: Dp = 40.dp,
  iconSize: Dp = 20.dp,
  cornerRadius: Dp = 13.dp,
) {
  val isDark = LocalApriColors.current.isDark
  Box(
    modifier = modifier
      .size(size)
      .clip(RoundedCornerShape(cornerRadius))
      .background(tint.copy(alpha = if (isDark) 0.18f else 0.12f)),
    contentAlignment = Alignment.Center,
  ) {
    Icon(
      imageVector = icon,
      contentDescription = null,
      tint = tint,
      modifier = Modifier.size(iconSize),
    )
  }
}

@Composable
fun AnimatedBalanceText(
  amountMinor: Long,
  currencyCode: String,
  masked: Boolean,
  style: TextStyle,
  color: Color,
  modifier: Modifier = Modifier,
) {
  val animatedMinor by animateFloatAsState(
    targetValue = amountMinor.toFloat(),
    animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing),
    label = "animatedBalance",
  )
  val formatted = if (masked) {
    CurrencyFormatter.formatMinor(amountMinor, currencyCode, masked = true)
  } else {
    CurrencyFormatter.formatMinor(animatedMinor.roundToLong(), currencyCode, masked = false)
  }
  Text(
    text = formatted,
    style = style,
    color = color,
    maxLines = 1,
    overflow = TextOverflow.Ellipsis,
    modifier = modifier,
  )
}

@Composable
fun ApriSegmentedBar(
  options: List<String>,
  selectedIndex: Int,
  onSelected: (Int) -> Unit,
  modifier: Modifier = Modifier,
) {
  if (options.isEmpty()) return
  val apriColors = LocalApriColors.current
  val haptic = LocalHapticFeedback.current
  val clampedIndex = selectedIndex.coerceIn(0, options.lastIndex)

  BoxWithConstraints(
    modifier = modifier
      .fillMaxWidth()
      .height(46.dp)
      .clip(RoundedCornerShape(16.dp))
      .background(MaterialTheme.colorScheme.surfaceContainerHigh)
      .border(1.dp, apriColors.cardBorder, RoundedCornerShape(16.dp))
      .padding(4.dp),
  ) {
    val segmentWidth = maxWidth / options.size
    val indicatorOffset by animateDpAsState(
      targetValue = segmentWidth * clampedIndex,
      animationSpec = spring(
        dampingRatio = 0.82f,
        stiffness = Spring.StiffnessMediumLow,
      ),
      label = "segmentedIndicatorOffset",
    )

    // Sliding active pill
    Box(
      modifier = Modifier
        .offset { IntOffset(indicatorOffset.roundToPx(), 0) }
        .width(segmentWidth)
        .fillMaxHeight()
        .shadow(
          elevation = if (apriColors.isDark) 2.dp else 3.dp,
          shape = RoundedCornerShape(12.dp),
        )
        .clip(RoundedCornerShape(12.dp))
        .background(MaterialTheme.colorScheme.primary),
    )

    Row(modifier = Modifier.fillMaxSize()) {
      options.forEachIndexed { index, label ->
        val selected = index == clampedIndex
        val textColor by animateColorAsState(
          targetValue = if (selected) {
            MaterialTheme.colorScheme.onPrimary
          } else {
            MaterialTheme.colorScheme.onSurfaceVariant
          },
          animationSpec = tween(180),
          label = "segmentTextColor",
        )
        Box(
          modifier = Modifier
            .weight(1f)
            .fillMaxHeight()
            .clip(RoundedCornerShape(12.dp))
            .clickable(
              interactionSource = remember { MutableInteractionSource() },
              indication = null,
            ) {
              if (!selected) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onSelected(index)
              }
            }
            .padding(horizontal = 6.dp),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = textColor,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
    }
  }
}

@Immutable
data class NavDockItem(
  val label: String,
  val icon: ImageVector,
)

@Composable
fun ApriFloatingNavDock(
  tabs: List<NavDockItem>,
  selectedIndex: Int,
  onSelectTab: (Int) -> Unit,
  onQuickAdd: () -> Unit,
  quickAddDescription: String,
  modifier: Modifier = Modifier,
) {
  val apriColors = LocalApriColors.current
  val haptic = LocalHapticFeedback.current
  val dockShape = RoundedCornerShape(30.dp)

  Box(
    modifier = modifier
      .fillMaxWidth()
      .navigationBarsPadding()
      .padding(horizontal = 16.dp, vertical = 10.dp),
    contentAlignment = Alignment.Center,
  ) {
    Surface(
      modifier = Modifier.fillMaxWidth(),
      shape = dockShape,
      color = apriColors.dockBackground,
      border = BorderStroke(1.dp, apriColors.dockBorder),
      shadowElevation = if (apriColors.isDark) 16.dp else 10.dp,
    ) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 8.dp, vertical = 7.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        // Left 2 tabs
        tabs.take(2).forEachIndexed { index, item ->
          DockTabButton(
            item = item,
            selected = selectedIndex == index,
            onClick = {
              haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
              onSelectTab(index)
            },
            modifier = Modifier.weight(1f),
          )
        }

        // Center integrated copper "+" action button
        Box(
          modifier = Modifier
            .weight(1f),
          contentAlignment = Alignment.Center,
        ) {
          Box(
            modifier = Modifier
              .size(50.dp)
              .shadow(
                elevation = 8.dp,
                shape = CircleShape,
                ambientColor = apriColors.copperGradientStart.copy(alpha = 0.45f),
                spotColor = apriColors.copperGradientStart.copy(alpha = 0.55f),
              )
              .clip(CircleShape)
              .background(
                brush = Brush.linearGradient(
                  colors = listOf(apriColors.copperGradientStart, apriColors.copperGradientEnd),
                ),
              )
              .apriPressScale(pressedScale = 0.90f, onClick = onQuickAdd),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = Icons.Rounded.Add,
              contentDescription = quickAddDescription,
              tint = Color.White,
              modifier = Modifier.size(26.dp),
            )
          }
        }

        // Right 2 tabs
        tabs.drop(2).forEachIndexed { offset, item ->
          val index = offset + 2
          DockTabButton(
            item = item,
            selected = selectedIndex == index,
            onClick = {
              haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
              onSelectTab(index)
            },
            modifier = Modifier.weight(1f),
          )
        }
      }
    }
  }
}

@Composable
private fun DockTabButton(
  item: NavDockItem,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val iconTint by animateColorAsState(
    targetValue = if (selected) {
      MaterialTheme.colorScheme.primary
    } else {
      MaterialTheme.colorScheme.onSurfaceVariant
    },
    animationSpec = tween(180),
    label = "dockIconTint",
  )
  val pillColor by animateColorAsState(
    targetValue = if (selected) {
      MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
    } else {
      Color.Transparent
    },
    animationSpec = tween(180),
    label = "dockPillColor",
  )

  Column(
    modifier = modifier
      .clip(RoundedCornerShape(18.dp))
      .clickable(
        interactionSource = remember { MutableInteractionSource() },
        indication = null,
        onClick = onClick,
      )
      .padding(vertical = 3.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.Center,
  ) {
    Box(
      modifier = Modifier
        .clip(RoundedCornerShape(14.dp))
        .background(pillColor)
        .padding(horizontal = 12.dp, vertical = 4.dp),
      contentAlignment = Alignment.Center,
    ) {
      Icon(
        imageVector = item.icon,
        contentDescription = item.label,
        tint = iconTint,
        modifier = Modifier.size(21.dp),
      )
    }
    Spacer(modifier = Modifier.height(2.dp))
    Text(
      text = item.label,
      fontSize = 10.5.sp,
      lineHeight = 12.sp,
      fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
      color = iconTint,
      maxLines = 1,
      softWrap = false,
      overflow = TextOverflow.Ellipsis,
    )
  }
}
