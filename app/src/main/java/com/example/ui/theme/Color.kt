package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Pure monochrome Swiss minimalist palette
val PureBlack = Color(0xFF000000)
val PureWhite = Color(0xFFFFFFFF)

// Subtle alpha variants derived strictly from pure black / pure white
val BlackMuted = Color(0xFF000000).copy(alpha = 0.56f)
val BlackHairline = Color(0xFF000000).copy(alpha = 0.14f)
val BlackSurfaceSubtle = Color(0xFF000000).copy(alpha = 0.04f)

val WhiteMuted = Color(0xFFFFFFFF).copy(alpha = 0.62f)
val WhiteHairline = Color(0xFFFFFFFF).copy(alpha = 0.18f)
val WhiteSurfaceSubtle = Color(0xFFFFFFFF).copy(alpha = 0.07f)
