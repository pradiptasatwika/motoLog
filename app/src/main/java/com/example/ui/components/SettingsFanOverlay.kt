package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.ui.MotoLogUiState
import com.example.ui.screens.SettingsCallbacks
import com.example.ui.screens.SettingsChildDialogsHost
import com.example.ui.screens.SettingsSubCategory
import com.example.ui.screens.SettingsSubCategoryContent
import com.example.ui.theme.LocalMotoPalette
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.coroutines.launch

@Composable
fun SettingsFanAndBurstOverlay(
  isFanOpen: Boolean,
  selectedCategory: SettingsSubCategory?,
  anchorCenterInRoot: Offset?,
  useNavigationRail: Boolean,
  uiState: MotoLogUiState,
  callbacks: SettingsCallbacks,
  onDismissFan: () -> Unit,
  onSelectSubCategory: (SettingsSubCategory) -> Unit,
  onDismissSubCategory: () -> Unit,
  onCloseAll: () -> Unit,
  onClearExternalTrigger: () -> Unit = {},
) {
  val palette = LocalMotoPalette.current
  val density = LocalDensity.current
  val scope = rememberCoroutineScope()
  val keyboardController = LocalSoftwareKeyboardController.current

  val fanAnim = remember { Animatable(0f) }
  val burstAnim = remember { Animatable(0f) }
  val shockwaveAnim = remember { Animatable(0f) }

  var renderedCategory by remember { mutableStateOf<SettingsSubCategory?>(null) }
  var isClosingBurst by remember { mutableStateOf(false) }
  var burstOriginInRoot by remember { mutableStateOf<Offset?>(null) }

  val tipCentersInRoot = remember { mutableStateMapOf<SettingsSubCategory, Offset>() }

  // Child dialog states managed cleanly above the burst card
  var showServicePresets by remember { mutableStateOf(false) }
  var showFuelPresets by remember { mutableStateOf(false) }
  var showRepoDialog by remember { mutableStateOf(false) }
  var showChangelogDialog by remember { mutableStateOf(false) }
  var showResetConfirm by remember { mutableStateOf(false) }

  // Animate fan open & close smoothly
  LaunchedEffect(isFanOpen) {
    if (isFanOpen) {
      fanAnim.animateTo(
        targetValue = 1f,
        animationSpec = spring(dampingRatio = 0.76f, stiffness = 360f),
      )
    } else {
      fanAnim.animateTo(
        targetValue = 0f,
        animationSpec = tween(durationMillis = 250, easing = FastOutSlowInEasing),
      )
    }
  }

  // Animate sub-category burst open when selected
  LaunchedEffect(selectedCategory) {
    if (selectedCategory != null) {
      isClosingBurst = false
      renderedCategory = selectedCategory
      if (burstOriginInRoot == null) {
        burstOriginInRoot = tipCentersInRoot[selectedCategory] ?: anchorCenterInRoot
      }
      launch {
        shockwaveAnim.snapTo(0f)
        shockwaveAnim.animateTo(
          targetValue = 1f,
          animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing),
        )
      }
      burstAnim.snapTo(0f)
      burstAnim.animateTo(
        targetValue = 1f,
        animationSpec = tween(durationMillis = 460, easing = FastOutSlowInEasing),
      )
    } else if (renderedCategory != null && !isClosingBurst) {
      // Closed externally (e.g. restarting tutorial)
      keyboardController?.hide()
      burstAnim.animateTo(
        targetValue = 0f,
        animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing),
      )
      renderedCategory = null
    }
  }

  val closeSubCategory: (alsoCloseFan: Boolean) -> Unit = { alsoCloseFan ->
    if (!isClosingBurst && renderedCategory != null) {
      isClosingBurst = true
      keyboardController?.hide()
      scope.launch {
        burstAnim.animateTo(
          targetValue = 0f,
          animationSpec = tween(durationMillis = 380, easing = FastOutSlowInEasing),
        )
        renderedCategory = null
        isClosingBurst = false
        onDismissSubCategory()
        if (alsoCloseFan) {
          onCloseAll()
        }
      }
    } else if (alsoCloseFan) {
      onCloseAll()
    }
  }

  val anyOverlayActive =
    isFanOpen ||
      fanAnim.value > 0.005f ||
      renderedCategory != null ||
      burstAnim.value > 0.005f

  if (anyOverlayActive) {
    BackHandler(enabled = true) {
      when {
        renderedCategory != null -> closeSubCategory(false)
        isFanOpen -> onDismissFan()
        else -> onClearExternalTrigger()
      }
    }

    var overlayOriginInRoot by remember { mutableStateOf(Offset.Zero) }
    val statusTopPx = WindowInsets.statusBars.getTop(density).toFloat()
    val navBottomPx = WindowInsets.navigationBars.getBottom(density).toFloat()

    BoxWithConstraints(
      modifier =
        Modifier.fillMaxSize()
          .onGloballyPositioned { coords ->
            overlayOriginInRoot = coords.positionInRoot()
          }
    ) {
      val containerWidthPx = with(density) { maxWidth.toPx() }
      val containerHeightPx = with(density) { maxHeight.toPx() }
      val fanProgress = fanAnim.value.coerceIn(0f, 1.15f)
      val burstProgress = burstAnim.value.coerceIn(0f, 1.12f)
      val fanBackdropDim = (1f - 0.45f * burstProgress.coerceIn(0f, 1f))

      // Resolve anchor in local overlay coordinates
      val localAnchor =
        remember(anchorCenterInRoot, overlayOriginInRoot, containerWidthPx, containerHeightPx, useNavigationRail) {
          if (anchorCenterInRoot != null) {
            anchorCenterInRoot - overlayOriginInRoot
          } else if (useNavigationRail) {
            Offset(
              x = with(density) { 42.dp.toPx() },
              y = containerHeightPx * 0.65f,
            )
          } else {
            Offset(
              x = containerWidthPx * 0.875f,
              y = containerHeightPx - navBottomPx - with(density) { 40.dp.toPx() },
            )
          }
        }

      // Compute radial fan angles & safe clamped radius so every tip + label fits cleanly on screen
      val categories = SettingsSubCategory.entries
      val startAngleDeg = if (useNavigationRail) -52f else -93f
      val endAngleDeg = if (useNavigationRail) 44f else -163f
      val totalSpanDeg = endAngleDeg - startAngleDeg

      val leftMarginPx = with(density) { 46.dp.toPx() }
      val rightMarginPx = containerWidthPx - with(density) { 46.dp.toPx() }
      val topMarginPx = statusTopPx + with(density) { 46.dp.toPx() }
      val bottomMarginPx =
        containerHeightPx -
          navBottomPx -
          with(density) { if (useNavigationRail) 46.dp.toPx() else 122.dp.toPx() }

      val desiredRadiusPx =
        min(containerWidthPx * 0.68f, containerHeightPx * 0.43f)
          .coerceIn(with(density) { 196.dp.toPx() }, with(density) { 276.dp.toPx() })

      val safeRadiusPx =
        remember(localAnchor, containerWidthPx, containerHeightPx, useNavigationRail, topMarginPx, bottomMarginPx) {
          var maxAllowed = desiredRadiusPx
          categories.indices.forEach { idx ->
            val t = idx.toFloat() / (categories.size - 1).coerceAtLeast(1)
            val rad = (startAngleDeg + totalSpanDeg * t) * (PI / 180.0)
            val ux = cos(rad).toFloat()
            val uy = sin(rad).toFloat()
            if (ux < -0.02f) maxAllowed = min(maxAllowed, (localAnchor.x - leftMarginPx) / (-ux))
            if (ux > 0.02f) maxAllowed = min(maxAllowed, (rightMarginPx - localAnchor.x) / ux)
            if (uy < -0.02f) maxAllowed = min(maxAllowed, (localAnchor.y - topMarginPx) / (-uy))
            if (uy > 0.02f) maxAllowed = min(maxAllowed, (bottomMarginPx - localAnchor.y) / uy)
          }
          maxAllowed.coerceAtLeast(with(density) { 148.dp.toPx() })
        }

      val tipTargetsLocal =
        remember(
          localAnchor,
          safeRadiusPx,
          startAngleDeg,
          totalSpanDeg,
          leftMarginPx,
          rightMarginPx,
          topMarginPx,
          bottomMarginPx,
        ) {
          categories.mapIndexed { idx, cat ->
            val t = idx.toFloat() / (categories.size - 1).coerceAtLeast(1)
            val angleDeg = startAngleDeg + totalSpanDeg * t
            val rad = angleDeg * (PI / 180.0)
            val point =
              Offset(
                x = (localAnchor.x + safeRadiusPx * cos(rad).toFloat()).coerceIn(leftMarginPx, rightMarginPx),
                y = (localAnchor.y + safeRadiusPx * sin(rad).toFloat()).coerceIn(topMarginPx, bottomMarginPx),
              )
            cat to point
          }
        }
      val tipTargetMap = remember(tipTargetsLocal) { tipTargetsLocal.toMap() }

      // Layer 1: Backdrop scrim + Glowing Radial Fan Canvas
      if (fanProgress > 0.005f) {
        Box(
          modifier =
            Modifier.fillMaxSize()
              .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
              ) {
                if (renderedCategory != null) {
                  closeSubCategory(false)
                } else {
                  onDismissFan()
                }
              }
        ) {
          Canvas(modifier = Modifier.fillMaxSize()) {
            // Dimmed background
            drawRect(color = Color.Black.copy(alpha = 0.62f * fanProgress.coerceIn(0f, 1f)))

            val visualRadius = safeRadiusPx * fanProgress
            if (visualRadius > 8f) {
              val sectorPad = if (useNavigationRail) 12f else 10f
              val arcStart =
                if (totalSpanDeg < 0f) startAngleDeg + sectorPad
                else startAngleDeg - sectorPad
              val arcSweep =
                if (totalSpanDeg < 0f) (totalSpanDeg - sectorPad * 2f) * fanProgress.coerceIn(0f, 1f)
                else (totalSpanDeg + sectorPad * 2f) * fanProgress.coerceIn(0f, 1f)

              val arcTopLeft = Offset(localAnchor.x - visualRadius, localAnchor.y - visualRadius)
              val arcSize = Size(visualRadius * 2f, visualRadius * 2f)

              // Glowing translucent fan wedge
              drawArc(
                brush =
                  Brush.radialGradient(
                    colors =
                      listOf(
                        palette.primary.copy(alpha = 0.30f * fanBackdropDim),
                        palette.primary.copy(alpha = 0.14f * fanBackdropDim),
                        palette.primary.copy(alpha = 0.03f * fanBackdropDim),
                      ),
                    center = localAnchor,
                    radius = visualRadius * 1.08f,
                  ),
                startAngle = arcStart,
                sweepAngle = arcSweep,
                useCenter = true,
                topLeft = arcTopLeft,
                size = arcSize,
              )

              // Inner concentric instrument rings
              listOf(0.42f, 0.72f).forEach { ringFraction ->
                val ringR = visualRadius * ringFraction
                drawArc(
                  color = palette.primary.copy(alpha = 0.24f * fanProgress.coerceIn(0f, 1f) * fanBackdropDim),
                  startAngle = arcStart,
                  sweepAngle = arcSweep,
                  useCenter = false,
                  topLeft = Offset(localAnchor.x - ringR, localAnchor.y - ringR),
                  size = Size(ringR * 2f, ringR * 2f),
                  style =
                    Stroke(
                      width = 1.2.dp.toPx(),
                      pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f),
                    ),
                )
              }

              // Outer glowing rim (bloom + core arc)
              drawArc(
                color = palette.primary.copy(alpha = 0.20f * fanProgress.coerceIn(0f, 1f) * fanBackdropDim),
                startAngle = arcStart,
                sweepAngle = arcSweep,
                useCenter = false,
                topLeft = arcTopLeft,
                size = arcSize,
                style = Stroke(width = 11.dp.toPx(), cap = StrokeCap.Round),
              )
              drawArc(
                color = palette.primary.copy(alpha = 0.88f * fanProgress.coerceIn(0f, 1f) * fanBackdropDim),
                startAngle = arcStart,
                sweepAngle = arcSweep,
                useCenter = false,
                topLeft = arcTopLeft,
                size = arcSize,
                style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round),
              )

              // Radial spoke lines to each sub-category orb
              tipTargetsLocal.forEachIndexed { idx, (cat, tipTarget) ->
                val itemP = staggeredFanProgress(fanProgress, idx, categories.size)
                if (itemP > 0.02f) {
                  val currentPos =
                    Offset(
                      x = localAnchor.x + (tipTarget.x - localAnchor.x) * itemP,
                      y = localAnchor.y + (tipTarget.y - localAnchor.y) * itemP,
                    )
                  val accent = cat.accentColor(palette)
                  drawLine(
                    brush =
                      Brush.linearGradient(
                        colors =
                          listOf(
                            palette.primary.copy(alpha = 0.20f * fanBackdropDim),
                            accent.copy(alpha = 0.85f * itemP.coerceIn(0f, 1f) * fanBackdropDim),
                          ),
                        start = localAnchor,
                        end = currentPos,
                      ),
                    start = localAnchor,
                    end = currentPos,
                    strokeWidth = 1.8.dp.toPx(),
                    cap = StrokeCap.Round,
                  )
                }
              }
            }

            // Shockwave pulse ring when a sub-category bursts out
            val shockOriginLocal =
              burstOriginInRoot?.let { it - overlayOriginInRoot }
            if (shockOriginLocal != null && shockwaveAnim.value in 0.01f..0.99f) {
              val sp = shockwaveAnim.value
              val ringColor = (renderedCategory ?: SettingsSubCategory.APPEARANCE).accentColor(palette)
              drawCircle(
                color = ringColor.copy(alpha = (1f - sp) * 0.55f),
                radius = with(density) { (26.dp + 76.dp * sp).toPx() },
                center = shockOriginLocal,
                style = Stroke(width = with(density) { (4.dp * (1f - sp) + 1.dp).toPx() }),
              )
            }
          }

          // Fan Anchor Hinge Button (rotates and closes fan when tapped)
          val hingeSizeDp = 48.dp
          val hingeHalfPx = with(density) { (hingeSizeDp / 2).toPx() }
          Surface(
            shape = CircleShape,
            color = palette.primary,
            shadowElevation = 12.dp,
            border = BorderStroke(2.dp, Color.White.copy(alpha = 0.35f)),
            modifier =
              Modifier.offset {
                  IntOffset(
                    x = (localAnchor.x - hingeHalfPx).roundToInt(),
                    y = (localAnchor.y - hingeHalfPx).roundToInt(),
                  )
                }
                .size(hingeSizeDp)
                .graphicsLayer {
                  val s = (0.65f + 0.35f * fanProgress).coerceAtLeast(0f)
                  scaleX = s
                  scaleY = s
                  alpha = fanProgress.coerceIn(0f, 1f) * fanBackdropDim
                  rotationZ = 135f * fanProgress
                }
                .clickable(onClick = {
                  if (renderedCategory != null) {
                    closeSubCategory(true)
                  } else {
                    onDismissFan()
                  }
                })
                .testTag("settings_fan_hinge_close"),
          ) {
            Box(contentAlignment = Alignment.Center) {
              Icon(
                imageVector = if (fanProgress > 0.45f) Icons.Rounded.Close else Icons.Rounded.Settings,
                contentDescription = "Tutup Kipas Pengaturan",
                tint = palette.onPrimary,
                modifier = Modifier.size(22.dp),
              )
            }
          }

          // 5 Sub-Category Nodes along the Fan Arc
          tipTargetsLocal.forEachIndexed { idx, (cat, tipTarget) ->
            val itemP = staggeredFanProgress(fanProgress, idx, categories.size)
            if (itemP > 0.02f) {
              val accent = cat.accentColor(palette)
              val currentCenter =
                Offset(
                  x = localAnchor.x + (tipTarget.x - localAnchor.x) * itemP,
                  y = localAnchor.y + (tipTarget.y - localAnchor.y) * itemP,
                )
              val nodeWidthDp = 82.dp
              val orbCenterOffsetYPx = with(density) { 27.dp.toPx() }
              val nodeHalfWidthPx = with(density) { (nodeWidthDp / 2).toPx() }
              val isSelectedTip = renderedCategory == cat

              Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier =
                  Modifier.offset {
                      IntOffset(
                        x = (currentCenter.x - nodeHalfWidthPx).roundToInt(),
                        y = (currentCenter.y - orbCenterOffsetYPx).roundToInt(),
                      )
                    }
                    .width(nodeWidthDp)
                    .graphicsLayer {
                      val s = (0.28f + 0.72f * itemP).coerceAtLeast(0f)
                      scaleX = s * if (isSelectedTip) 1.08f else 1f
                      scaleY = s * if (isSelectedTip) 1.08f else 1f
                      alpha = itemP.coerceIn(0f, 1f) * if (isSelectedTip && burstProgress > 0.25f) 0.35f else fanBackdropDim
                    },
              ) {
                // Glowing Orb
                Box(
                  contentAlignment = Alignment.Center,
                  modifier = Modifier.size(54.dp),
                ) {
                  Box(
                    modifier =
                      Modifier.size(54.dp)
                        .background(
                          brush =
                            Brush.radialGradient(
                              colors =
                                listOf(
                                  accent.copy(alpha = 0.42f),
                                  accent.copy(alpha = 0.0f),
                                )
                            ),
                          shape = CircleShape,
                        )
                  )
                  Surface(
                    shape = CircleShape,
                    color = palette.surface,
                    shadowElevation = 10.dp,
                    border = BorderStroke(2.dp, accent.copy(alpha = 0.92f)),
                    modifier =
                      Modifier.size(48.dp)
                        .minimumInteractiveComponentSize()
                        .onGloballyPositioned { coords ->
                          // Store final resting tip center once settled, or track current orb center
                          if (itemP > 0.85f) {
                            tipCentersInRoot[cat] = coords.boundsInRoot().center
                          }
                        }
                        .clickable(enabled = fanProgress > 0.55f && renderedCategory == null) {
                          burstOriginInRoot = tipCentersInRoot[cat] ?: (overlayOriginInRoot + tipTarget)
                          onSelectSubCategory(cat)
                        }
                        .testTag(cat.testTag),
                  ) {
                    Box(contentAlignment = Alignment.Center) {
                      Icon(
                        imageVector = cat.icon,
                        contentDescription = cat.title,
                        tint = accent,
                        modifier = Modifier.size(22.dp),
                      )
                    }
                  }
                }

                Spacer(modifier = Modifier.height(3.dp))

                // Crisp Label Pill at Fan Tip
                Surface(
                  shape = RoundedCornerShape(999.dp),
                  color = palette.surface.copy(alpha = 0.95f),
                  border = BorderStroke(1.dp, accent.copy(alpha = 0.55f)),
                  shadowElevation = 4.dp,
                  modifier =
                    Modifier.clickable(enabled = fanProgress > 0.55f && renderedCategory == null) {
                      burstOriginInRoot = tipCentersInRoot[cat] ?: (overlayOriginInRoot + tipTarget)
                      onSelectSubCategory(cat)
                    },
                ) {
                  Text(
                    text = cat.shortLabel,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = palette.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                  )
                }
              }
            }
          }
        }
      }

      // Layer 2: Origin-Burst Tri-Fold Warm Note Paper Sheet (unfolds from & refolds back into tip)
      val activeCategory = renderedCategory
      if (activeCategory != null && burstProgress > 0.005f) {
        val accent = activeCategory.accentColor(palette)
        var imeContainerOriginInRoot by remember { mutableStateOf(Offset.Zero) }
        var imeContainerSize by remember { mutableStateOf(IntSize.Zero) }

        val targetCenterInRoot =
          if (imeContainerSize.width > 0 && imeContainerSize.height > 0) {
            imeContainerOriginInRoot +
              Offset(imeContainerSize.width / 2f, imeContainerSize.height / 2f)
          } else {
            overlayOriginInRoot + Offset(containerWidthPx / 2f, containerHeightPx / 2f)
          }

        val resolvedOriginInRoot =
          tipTargetMap[activeCategory]?.let { overlayOriginInRoot + it }
            ?: burstOriginInRoot
            ?: tipCentersInRoot[activeCategory]
            ?: (overlayOriginInRoot + localAnchor)
        val deltaOrigin = resolvedOriginInRoot - targetCenterInRoot

        Box(
          modifier =
            Modifier.fillMaxSize()
              .background(Color.Black.copy(alpha = 0.36f * burstProgress.coerceIn(0f, 1f)))
              .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
              ) {
                closeSubCategory(false)
              }
              .statusBarsPadding()
              .navigationBarsPadding()
              .imePadding()
              .padding(horizontal = 16.dp, vertical = 14.dp)
              .onGloballyPositioned { coords ->
                imeContainerOriginInRoot = coords.positionInRoot()
              }
              .onSizeChanged { size ->
                imeContainerSize = size
              },
          contentAlignment = Alignment.Center,
        ) {
          TriFoldNotePaperSheet(
            title = activeCategory.title,
            subtitle = activeCategory.subtitle,
            icon = activeCategory.icon,
            rawAccentColor = accent,
            burstProgress = burstProgress,
            deltaFromOrigin = deltaOrigin,
            testTag = "settings_burst_card_${activeCategory.name.lowercase()}",
            onClose = { closeSubCategory(false) },
            footerContent = { accentInk ->
              OutlinedButton(
                onClick = { closeSubCategory(false) },
                modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
              ) {
                Text("Kembali")
              }
              OutlinedButton(
                onClick = { closeSubCategory(true) },
                modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
              ) {
                Text("Tutup Semua", color = accentInk, fontWeight = FontWeight.SemiBold)
              }
            },
          ) {
            SettingsSubCategoryContent(
              category = activeCategory,
              uiState = uiState,
              callbacks = callbacks,
              onOpenServicePresets = { showServicePresets = true },
              onOpenFuelPresets = { showFuelPresets = true },
              onOpenRepoDialog = { showRepoDialog = true },
              onOpenChangelogDialog = { showChangelogDialog = true },
              onRequestResetConfirm = { showResetConfirm = true },
            )
          }
        }
      }
    }
  }

  // Child dialogs rendered via FloatingOverlayLayer above the fan & burst card
  SettingsChildDialogsHost(
    uiState = uiState,
    callbacks = callbacks,
    showServicePresets = showServicePresets,
    onDismissServicePresets = { showServicePresets = false },
    showFuelPresets = showFuelPresets,
    onDismissFuelPresets = { showFuelPresets = false },
    showRepoDialog = showRepoDialog,
    onDismissRepoDialog = { showRepoDialog = false },
    showChangelogDialog = showChangelogDialog,
    onDismissChangelogDialog = { showChangelogDialog = false },
    showResetConfirm = showResetConfirm,
    onDismissResetConfirm = { showResetConfirm = false },
  )
}

private fun staggeredFanProgress(
  fanProgress: Float,
  index: Int,
  total: Int,
): Float {
  val clampedTotal = (total - 1).coerceAtLeast(1)
  val start = 0.05f * index
  val span = 0.68f
  val normalized = ((fanProgress - start) / span)
  // Allow slight spring overshoot at the end while preserving crisp 0 start
  return if (fanProgress >= 0.99f && normalized > 1f) {
    1f + (fanProgress - 1f) * (1f - 0.12f * (clampedTotal - index))
  } else {
    normalized.coerceIn(0f, 1.15f)
  }
}
