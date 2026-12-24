package com.izzatismail.sandbox.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.unit.sp

private val Default = Typography()

// System font. DESIGN section 3: title 24, body 16, meta 14.
val Typography = Typography(
    headlineSmall = Default.headlineSmall.copy(fontSize = 24.sp),
    bodyLarge = Default.bodyLarge.copy(fontSize = 16.sp),
    bodyMedium = Default.bodyMedium.copy(fontSize = 14.sp)
)
