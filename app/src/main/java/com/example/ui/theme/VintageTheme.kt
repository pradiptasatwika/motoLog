package com.example.ui.theme

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SelectableChipColors
import androidx.compose.material3.SwitchColors
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

object VintageColors {
  val WalnutDark = Color(0xFF281209)
  val WalnutMid = Color(0xFF562814)
  val WalnutLight = Color(0xFF7A3B1C)
  val WalnutCard = Color(0xFF3A1A0D)
  val WalnutSeam = Color(0xFF190A04)

  val CreamDial = Color(0xFFF3E7CE)
  val CreamDialEdge = Color(0xFFDFCEAC)
  val CreamDialInput = Color(0xFFF7EEDF)
  val DialInk = Color(0xFF2B170C)
  val DialRingInk = Color(0xFF6B4C32)

  val ChromeBright = Color(0xFFF2F5F8)
  val ChromeMid = Color(0xFF9AA1AA)
  val ChromeDark = Color(0xFF4D535B)

  val IvoryText = Color(0xFFF7EBD5)
  val IvoryMuted = Color(0xFFDCC39E)
  val AmberAccent = Color(0xFFF4A24E)
  val OnAmber = Color(0xFF241106)
  val VintageRed = Color(0xFFC8432E)
  val VintageRedLight = Color(0xFFFF8A75)
  val VintageTeal = Color(0xFF5AB8B0)
  val OnVintageTeal = Color(0xFF0E2926)
  val VintageGreen = Color(0xFF56A868)
}

val LocalIsVintageChrome = staticCompositionLocalOf { false }

val VintageWalnutPalette =
  MotoPalette(
    isDark = true,
    background = VintageColors.WalnutDark,
    surface = VintageColors.WalnutMid,
    surfaceVariant = VintageColors.WalnutCard,
    border = VintageColors.ChromeMid.copy(alpha = 0.50f),
    primary = VintageColors.AmberAccent,
    onPrimary = VintageColors.OnAmber,
    secondary = VintageColors.VintageTeal,
    onSecondary = VintageColors.OnVintageTeal,
    textPrimary = VintageColors.IvoryText,
    textMuted = VintageColors.IvoryMuted,
    serviceAccent = VintageColors.VintageRed,
    fuelAccent = VintageColors.VintageTeal,
    safeColor = VintageColors.VintageGreen,
    warningColor = VintageColors.AmberAccent,
    dangerColor = VintageColors.VintageRedLight,
  )

val VintageWalnutColorScheme =
  darkColorScheme(
    primary = VintageColors.AmberAccent,
    onPrimary = VintageColors.OnAmber,
    primaryContainer = VintageColors.AmberAccent.copy(alpha = 0.22f),
    onPrimaryContainer = VintageColors.IvoryText,
    secondary = VintageColors.VintageTeal,
    onSecondary = VintageColors.OnVintageTeal,
    secondaryContainer = VintageColors.VintageTeal.copy(alpha = 0.22f),
    onSecondaryContainer = VintageColors.IvoryText,
    background = VintageColors.WalnutDark,
    onBackground = VintageColors.IvoryText,
    surface = VintageColors.WalnutMid,
    onSurface = VintageColors.IvoryText,
    surfaceVariant = VintageColors.WalnutCard,
    onSurfaceVariant = VintageColors.IvoryMuted,
    outline = VintageColors.ChromeMid.copy(alpha = 0.65f),
    error = VintageColors.VintageRedLight,
    onError = VintageColors.WalnutDark,
  )

val VintageCreamDatePickerColorScheme =
  lightColorScheme(
    primary = VintageColors.WalnutMid,
    onPrimary = VintageColors.IvoryText,
    primaryContainer = VintageColors.AmberAccent.copy(alpha = 0.30f),
    onPrimaryContainer = VintageColors.DialInk,
    secondary = VintageColors.VintageTeal,
    onSecondary = VintageColors.OnVintageTeal,
    background = VintageColors.CreamDial,
    onBackground = VintageColors.DialInk,
    surface = VintageColors.CreamDial,
    onSurface = VintageColors.DialInk,
    surfaceVariant = VintageColors.CreamDialEdge,
    onSurfaceVariant = VintageColors.DialRingInk,
    outline = VintageColors.DialRingInk.copy(alpha = 0.55f),
    error = VintageColors.VintageRed,
    onError = VintageColors.IvoryText,
  )

fun vintageWalnutBrush(): Brush =
  Brush.verticalGradient(
    colors =
      listOf(
        VintageColors.WalnutLight,
        VintageColors.WalnutMid,
        VintageColors.WalnutDark,
      )
  )

fun vintageChromeBrush(): Brush =
  Brush.linearGradient(
    colors =
      listOf(
        VintageColors.ChromeBright,
        VintageColors.ChromeDark,
        VintageColors.ChromeBright,
        VintageColors.ChromeMid,
      )
  )

fun vintageCreamBrush(): Brush =
  Brush.verticalGradient(
    colors = listOf(VintageColors.CreamDialInput, VintageColors.CreamDialEdge)
  )

fun Modifier.vintageWalnutPanel(cornerRadiusDp: Int = 26): Modifier {
  val shape = RoundedCornerShape(cornerRadiusDp.dp)
  return this.clip(shape)
    .background(vintageWalnutBrush())
    .border(width = 1.5.dp, brush = vintageChromeBrush(), shape = shape)
    .drawBehind {
      val grooveRatios = listOf(0.06f, 0.14f, 0.24f, 0.76f, 0.86f, 0.94f)
      grooveRatios.forEach { ratio ->
        val x = size.width * ratio
        drawLine(
          color = VintageColors.WalnutSeam.copy(alpha = 0.24f),
          start = Offset(x, 0f),
          end = Offset(x, size.height),
          strokeWidth = 2.dp.toPx(),
        )
      }
      drawRect(
        brush =
          Brush.verticalGradient(
            colors = listOf(Color.White.copy(alpha = 0.15f), Color.Transparent),
            startY = 0f,
            endY = 26.dp.toPx(),
          ),
        size = Size(size.width, 26.dp.toPx()),
      )
    }
}

@Composable
fun retroFilterChipColors(accentColor: Color = VintageColors.AmberAccent): SelectableChipColors =
  if (LocalIsVintageChrome.current) {
    FilterChipDefaults.filterChipColors(
      containerColor = VintageColors.WalnutDark.copy(alpha = 0.72f),
      labelColor = VintageColors.IvoryMuted,
      iconColor = VintageColors.IvoryMuted,
      selectedContainerColor = accentColor.copy(alpha = 0.28f),
      selectedLabelColor = VintageColors.IvoryText,
      selectedLeadingIconColor = accentColor,
    )
  } else {
    FilterChipDefaults.filterChipColors(
      selectedContainerColor = accentColor.copy(alpha = 0.2f),
      selectedLabelColor = accentColor,
    )
  }

@Composable
fun retroFilterChipBorder(
  selected: Boolean,
  accentColor: Color = VintageColors.AmberAccent,
): BorderStroke? =
  if (LocalIsVintageChrome.current) {
    BorderStroke(
      width = if (selected) 1.4.dp else 1.dp,
      color = if (selected) accentColor else VintageColors.ChromeMid.copy(alpha = 0.50f),
    )
  } else {
    null
  }

@Composable
fun retroOutlinedButtonColors(): ButtonColors =
  if (LocalIsVintageChrome.current) {
    ButtonDefaults.outlinedButtonColors(
      containerColor = VintageColors.WalnutDark.copy(alpha = 0.45f),
      contentColor = VintageColors.IvoryText,
    )
  } else {
    ButtonDefaults.outlinedButtonColors()
  }

@Composable
fun retroOutlinedButtonBorder(): BorderStroke =
  if (LocalIsVintageChrome.current) {
    BorderStroke(1.2.dp, VintageColors.ChromeMid.copy(alpha = 0.75f))
  } else {
    BorderStroke(1.dp, LocalMotoPalette.current.border)
  }

@Composable
fun retroSwitchColors(): SwitchColors =
  if (LocalIsVintageChrome.current) {
    SwitchDefaults.colors(
      checkedThumbColor = VintageColors.IvoryText,
      checkedTrackColor = VintageColors.VintageTeal,
      checkedBorderColor = VintageColors.WalnutMid,
      uncheckedThumbColor = VintageColors.WalnutMid,
      uncheckedTrackColor = VintageColors.CreamDialEdge,
      uncheckedBorderColor = VintageColors.DialRingInk.copy(alpha = 0.65f),
    )
  } else {
    SwitchDefaults.colors()
  }

/**
 * Form text field that keeps the existing Material 3 OutlinedTextField on standard themes,
 * and renders a filled Cream Dial plaque with a Chrome/Amber bezel when Klasik Retro is active
 * so floating labels stay completely inside the cream plate with high espresso contrast.
 */
@Composable
fun MotoFormTextField(
  value: String,
  onValueChange: (String) -> Unit,
  label: String,
  modifier: Modifier = Modifier,
  placeholder: String? = null,
  singleLine: Boolean = true,
  maxLines: Int = if (singleLine) 1 else 2,
  keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
  trailingIcon: (@Composable () -> Unit)? = null,
) {
  if (!LocalIsVintageChrome.current) {
    OutlinedTextField(
      value = value,
      onValueChange = onValueChange,
      label = { Text(label) },
      placeholder = placeholder?.let { ph -> { Text(ph) } },
      singleLine = singleLine,
      maxLines = maxLines,
      keyboardOptions = keyboardOptions,
      trailingIcon = trailingIcon,
      modifier = modifier,
    )
    return
  }

  var isFocused by remember { mutableStateOf(false) }
  val fieldShape = RoundedCornerShape(12.dp)
  val borderColor =
    if (isFocused) VintageColors.AmberAccent else VintageColors.ChromeMid.copy(alpha = 0.85f)
  val borderWidth = if (isFocused) 1.8.dp else 1.2.dp

  TextField(
    value = value,
    onValueChange = onValueChange,
    label = {
      Text(
        text = label,
        color = if (isFocused) VintageColors.WalnutMid else VintageColors.DialRingInk,
        fontWeight = if (isFocused) FontWeight.SemiBold else FontWeight.Medium,
      )
    },
    placeholder =
      placeholder?.let { ph ->
        { Text(text = ph, color = VintageColors.DialRingInk.copy(alpha = 0.72f)) }
      },
    singleLine = singleLine,
    maxLines = maxLines,
    keyboardOptions = keyboardOptions,
    trailingIcon = trailingIcon,
    textStyle = LocalTextStyle.current.copy(color = VintageColors.DialInk, fontWeight = FontWeight.Medium),
    shape = fieldShape,
    colors =
      TextFieldDefaults.colors(
        focusedContainerColor = VintageColors.CreamDialInput,
        unfocusedContainerColor = VintageColors.CreamDial,
        disabledContainerColor = VintageColors.CreamDialEdge,
        focusedTextColor = VintageColors.DialInk,
        unfocusedTextColor = VintageColors.DialInk,
        cursorColor = VintageColors.WalnutMid,
        focusedIndicatorColor = Color.Transparent,
        unfocusedIndicatorColor = Color.Transparent,
        disabledIndicatorColor = Color.Transparent,
        focusedLabelColor = VintageColors.WalnutMid,
        unfocusedLabelColor = VintageColors.DialRingInk,
        focusedPlaceholderColor = VintageColors.DialRingInk.copy(alpha = 0.72f),
        unfocusedPlaceholderColor = VintageColors.DialRingInk.copy(alpha = 0.72f),
        focusedTrailingIconColor = VintageColors.WalnutMid,
        unfocusedTrailingIconColor = VintageColors.DialRingInk,
      ),
    modifier =
      modifier
        .onFocusChanged { isFocused = it.isFocused }
        .clip(fieldShape)
        .border(borderWidth, borderColor, fieldShape),
  )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MotoDatePickerDialog(
  initialDateMillis: Long,
  onDismiss: () -> Unit,
  onConfirm: (Long) -> Unit,
) {
  val pickerState = rememberDatePickerState(initialSelectedDateMillis = initialDateMillis)
  val isVintage = LocalIsVintageChrome.current

  if (!isVintage) {
    DatePickerDialog(
      onDismissRequest = onDismiss,
      confirmButton = {
        TextButton(
          onClick = {
            pickerState.selectedDateMillis?.let(onConfirm)
            onDismiss()
          }
        ) {
          Text("Pilih")
        }
      },
      dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } },
    ) {
      DatePicker(state = pickerState)
    }
    return
  }

  MaterialTheme(
    colorScheme = VintageCreamDatePickerColorScheme,
    typography = MaterialTheme.typography,
    shapes = MaterialTheme.shapes,
  ) {
    val creamDateColors =
      DatePickerDefaults.colors(
        containerColor = VintageColors.CreamDial,
        titleContentColor = VintageColors.DialRingInk,
        headlineContentColor = VintageColors.DialInk,
        weekdayContentColor = VintageColors.DialRingInk,
        subheadContentColor = VintageColors.DialInk,
        navigationContentColor = VintageColors.DialInk,
        yearContentColor = VintageColors.DialInk,
        currentYearContentColor = VintageColors.VintageRed,
        selectedYearContentColor = VintageColors.IvoryText,
        selectedYearContainerColor = VintageColors.WalnutMid,
        dayContentColor = VintageColors.DialInk,
        disabledDayContentColor = VintageColors.DialRingInk.copy(alpha = 0.42f),
        selectedDayContentColor = VintageColors.IvoryText,
        disabledSelectedDayContentColor = VintageColors.IvoryText.copy(alpha = 0.6f),
        selectedDayContainerColor = VintageColors.WalnutMid,
        todayContentColor = VintageColors.VintageRed,
        todayDateBorderColor = VintageColors.VintageRed,
        dayInSelectionRangeContainerColor = VintageColors.AmberAccent.copy(alpha = 0.25f),
        dayInSelectionRangeContentColor = VintageColors.DialInk,
        dividerColor = VintageColors.DialRingInk.copy(alpha = 0.30f),
      )

    DatePickerDialog(
      onDismissRequest = onDismiss,
      shape = RoundedCornerShape(24.dp),
      colors = creamDateColors,
      tonalElevation = 0.dp,
      modifier =
        Modifier.fillMaxWidth()
          .border(2.dp, vintageChromeBrush(), RoundedCornerShape(24.dp)),
      confirmButton = {
        TextButton(
          onClick = {
            pickerState.selectedDateMillis?.let(onConfirm)
            onDismiss()
          },
          colors =
            ButtonDefaults.textButtonColors(
              containerColor = VintageColors.WalnutMid,
              contentColor = VintageColors.IvoryText,
            ),
          shape = RoundedCornerShape(10.dp),
        ) {
          Text("Pilih", fontWeight = FontWeight.Bold)
        }
      },
      dismissButton = {
        TextButton(
          onClick = onDismiss,
          colors = ButtonDefaults.textButtonColors(contentColor = VintageColors.DialInk),
        ) {
          Text("Batal", fontWeight = FontWeight.SemiBold)
        }
      },
    ) {
      DatePicker(
        state = pickerState,
        colors = creamDateColors,
      )
    }
  }
}
