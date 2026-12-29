package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R

val FredokaFont = FontFamily(Font(R.font.fredoka, FontWeight.Normal))
val NunitoFont = FontFamily(Font(R.font.nunito, FontWeight.Normal))

// Aliases kept so untouched screens compile seamlessly with the new bundled fonts
val PixelDisplayFont = FredokaFont
val CozyBodyFont = NunitoFont

val KeepFishingTypography = Typography(
  displaySmall = TextStyle(
    fontFamily = FredokaFont,
    fontWeight = FontWeight.Bold,
    fontSize = 30.sp,
    lineHeight = 36.sp,
    letterSpacing = 0.2.sp,
  ),
  headlineMedium = TextStyle(
    fontFamily = FredokaFont,
    fontWeight = FontWeight.Bold,
    fontSize = 24.sp,
    lineHeight = 29.sp,
    letterSpacing = 0.2.sp,
  ),
  headlineSmall = TextStyle(
    fontFamily = FredokaFont,
    fontWeight = FontWeight.SemiBold,
    fontSize = 20.sp,
    lineHeight = 24.sp,
    letterSpacing = 0.1.sp,
  ),
  titleLarge = TextStyle(
    fontFamily = FredokaFont,
    fontWeight = FontWeight.SemiBold,
    fontSize = 18.sp,
    lineHeight = 22.sp,
    letterSpacing = 0.1.sp,
  ),
  titleMedium = TextStyle(
    fontFamily = FredokaFont,
    fontWeight = FontWeight.SemiBold,
    fontSize = 16.sp,
    lineHeight = 20.sp,
  ),
  titleSmall = TextStyle(
    fontFamily = FredokaFont,
    fontWeight = FontWeight.SemiBold,
    fontSize = 14.sp,
    lineHeight = 18.sp,
  ),
  bodyLarge = TextStyle(
    fontFamily = NunitoFont,
    fontWeight = FontWeight.Normal,
    fontSize = 15.sp,
    lineHeight = 20.sp,
  ),
  bodyMedium = TextStyle(
    fontFamily = NunitoFont,
    fontWeight = FontWeight.Normal,
    fontSize = 13.sp,
    lineHeight = 18.sp,
  ),
  bodySmall = TextStyle(
    fontFamily = NunitoFont,
    fontWeight = FontWeight.SemiBold,
    fontSize = 11.sp,
    lineHeight = 15.sp,
  ),
  labelLarge = TextStyle(
    fontFamily = FredokaFont,
    fontWeight = FontWeight.SemiBold,
    fontSize = 14.sp,
    lineHeight = 18.sp,
    letterSpacing = 0.2.sp,
  ),
  labelMedium = TextStyle(
    fontFamily = NunitoFont,
    fontWeight = FontWeight.Bold,
    fontSize = 12.sp,
    lineHeight = 16.sp,
  ),
  labelSmall = TextStyle(
    fontFamily = NunitoFont,
    fontWeight = FontWeight.SemiBold,
    fontSize = 11.sp,
    lineHeight = 14.sp,
  ),
)
