package net.shesh.android.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.window.SecureFlagPolicy

val LocalScreenCaptureAllowed = compositionLocalOf { false }

@Composable
@ReadOnlyComposable
fun screenCapturePolicy(): SecureFlagPolicy =
    if (LocalScreenCaptureAllowed.current) SecureFlagPolicy.SecureOff else SecureFlagPolicy.SecureOn
