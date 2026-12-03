package com.mindtwist.game.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.mindtwist.game.R

val CartoonHeadingFont = FontFamily(Font(R.font.fredoka, FontWeight.Bold))
val CartoonBodyFont = FontFamily(Font(R.font.patrick_hand, FontWeight.Normal))

val MindTwistTypography = Typography(
    displayMedium = TextStyle(fontFamily = CartoonHeadingFont, fontWeight = FontWeight.Bold, fontSize = 42.sp, lineHeight = 48.sp),
    headlineLarge = TextStyle(fontFamily = CartoonHeadingFont, fontWeight = FontWeight.Bold, fontSize = 32.sp, lineHeight = 38.sp),
    headlineSmall = TextStyle(fontFamily = CartoonHeadingFont, fontWeight = FontWeight.Bold, fontSize = 24.sp, lineHeight = 30.sp),
    titleLarge = TextStyle(fontFamily = CartoonBodyFont, fontWeight = FontWeight.Bold, fontSize = 24.sp, lineHeight = 30.sp),
    titleMedium = TextStyle(fontFamily = CartoonBodyFont, fontWeight = FontWeight.SemiBold, fontSize = 19.sp, lineHeight = 25.sp),
    titleSmall = TextStyle(fontFamily = CartoonBodyFont, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 22.sp),
    bodyLarge = TextStyle(fontFamily = CartoonBodyFont, fontWeight = FontWeight.Normal, fontSize = 18.sp, lineHeight = 24.sp),
    bodyMedium = TextStyle(fontFamily = CartoonBodyFont, fontWeight = FontWeight.Normal, fontSize = 16.sp, lineHeight = 22.sp),
    labelLarge = TextStyle(fontFamily = CartoonHeadingFont, fontWeight = FontWeight.Bold, fontSize = 15.sp, lineHeight = 20.sp)
)
