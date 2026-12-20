package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalIsVintageChrome
import com.example.ui.theme.LocalMotoPalette
import com.example.ui.theme.VintageWalnutColorScheme
import com.example.ui.theme.VintageWalnutPalette
import com.example.ui.theme.vintageWalnutPanel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class FloatingOverlayEntry(
  val id: Long,
  val contentState: State<@Composable () -> Unit>,
)

class FloatingOverlayHostState {
  private var nextId = 1L
  val entries = mutableStateListOf<FloatingOverlayEntry>()

  fun register(contentState: State<@Composable () -> Unit>): FloatingOverlayEntry {
    val entry = FloatingOverlayEntry(id = nextId++, contentState = contentState)
    entries.add(entry)
    return entry
  }

  fun unregister(entry: FloatingOverlayEntry) {
    entries.removeAll { it.id == entry.id }
  }
}

val LocalFloatingOverlayHost = staticCompositionLocalOf<FloatingOverlayHostState?> { null }

/**
 * Provides an animated close trigger: plays exit animation (~200ms) before running [action].
 */
val LocalFloatingCloseAction = compositionLocalOf<((() -> Unit) -> Unit)?> { null }

@Composable
fun FloatingOverlayLayer(state: FloatingOverlayHostState) {
  state.entries.forEach { entry ->
    androidx.compose.runtime.key(entry.id) {
      entry.contentState.value.invoke()
    }
  }
}

/**
 * Renders a floating modal card inside the Activity root window so `WindowInsets.ime`,
 * `statusBars`, and `navigationBars` resize it reliably in sync with the soft keyboard,
 * while playing smooth spring enter and close animations.
 */
@Composable
fun FloatingModalPortal(
  onDismissRequest: () -> Unit,
  dismissOnClickOutside: Boolean = true,
  dismissOnBackPress: Boolean = true,
  content: @Composable (requestCloseThen: (() -> Unit) -> Unit) -> Unit,
) {
  val host = LocalFloatingOverlayHost.current
  val currentContent by rememberUpdatedState(content)
  val currentDismiss by rememberUpdatedState(onDismissRequest)

  val modalContent: @Composable () -> Unit = {
    var visible by remember { mutableStateOf(false) }
    var isClosing by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val keyboardController = LocalSoftwareKeyboardController.current

    LaunchedEffect(Unit) { visible = true }

    val requestCloseThen: (() -> Unit) -> Unit = { afterClose ->
      if (!isClosing) {
        isClosing = true
        keyboardController?.hide()
        visible = false
        scope.launch {
          delay(210L)
          afterClose()
        }
      }
    }

    BackHandler(enabled = dismissOnBackPress) {
      requestCloseThen { currentDismiss() }
    }

    val scrimAlpha by animateFloatAsState(
      targetValue = if (visible) 0.62f else 0f,
      animationSpec = tween(durationMillis = 220),
      label = "floating_modal_scrim",
    )

    Box(
      modifier =
        Modifier.fillMaxSize()
          .background(Color.Black.copy(alpha = scrimAlpha))
          .clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
          ) {
            if (dismissOnClickOutside) {
              requestCloseThen { currentDismiss() }
            }
          }
          .statusBarsPadding()
          .navigationBarsPadding()
          .imePadding()
          .padding(horizontal = 16.dp, vertical = 14.dp),
      contentAlignment = Alignment.Center,
    ) {
      AnimatedVisibility(
        visible = visible,
        enter =
          fadeIn(animationSpec = tween(220)) +
            scaleIn(
              initialScale = 0.90f,
              animationSpec = spring(dampingRatio = 0.78f, stiffness = 420f),
            ) +
            slideInVertically(
              initialOffsetY = { it / 9 },
              animationSpec = spring(dampingRatio = 0.82f, stiffness = 390f),
            ),
        exit =
          fadeOut(animationSpec = tween(190)) +
            scaleOut(
              targetScale = 0.92f,
              animationSpec = tween(190),
            ) +
            slideOutVertically(
              targetOffsetY = { it / 10 },
              animationSpec = tween(190),
            ),
      ) {
        Box(
          modifier =
            Modifier.widthIn(max = 560.dp)
              .fillMaxWidth()
              .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {},
              ),
        ) {
          CompositionLocalProvider(LocalFloatingCloseAction provides requestCloseThen) {
            currentContent(requestCloseThen)
          }
        }
      }
    }
  }

  if (host != null) {
    val updatedModalState = rememberUpdatedState(modalContent)
    DisposableEffect(host) {
      val entry = host.register(updatedModalState)
      onDispose {
        host.unregister(entry)
      }
    }
  } else {
    modalContent()
  }
}

@Composable
fun FloatingModalSurface(
  modifier: Modifier = Modifier,
  content: @Composable () -> Unit,
) {
  val palette = LocalMotoPalette.current
  val isVintage = LocalIsVintageChrome.current

  if (isVintage) {
    Surface(
      modifier = modifier.fillMaxWidth(),
      shape = RoundedCornerShape(28.dp),
      color = Color.Transparent,
      tonalElevation = 0.dp,
      shadowElevation = 24.dp,
    ) {
      Box(modifier = Modifier.fillMaxWidth().vintageWalnutPanel(cornerRadiusDp = 28)) {
        CompositionLocalProvider(LocalMotoPalette provides VintageWalnutPalette) {
          MaterialTheme(
            colorScheme = VintageWalnutColorScheme,
            typography = MaterialTheme.typography,
            shapes = MaterialTheme.shapes,
            content = content,
          )
        }
      }
    }
  } else {
    Surface(
      modifier = modifier.fillMaxWidth(),
      shape = RoundedCornerShape(28.dp),
      color = palette.surface,
      tonalElevation = 8.dp,
      shadowElevation = 24.dp,
      border = BorderStroke(1.dp, palette.primary.copy(alpha = 0.24f)),
    ) {
      content()
    }
  }
}
