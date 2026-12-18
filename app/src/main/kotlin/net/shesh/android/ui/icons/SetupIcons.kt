package net.shesh.android.ui.icons

import androidx.compose.ui.graphics.vector.ImageVector

object SetupIcons {
    val ExternalLink: ImageVector by lazy {
        strokeIcon(
            "ExternalLink",
            "M 18 13 v 6 a 2 2 0 0 1 -2 2 H 5 a 2 2 0 0 1 -2 -2 V 8 a 2 2 0 0 1 2 -2 h 6",
            "M 15 3 h 6 v 6",
            "M 10 14 L 21 3",
            autoMirror = true,
        )
    }
    val Camera: ImageVector by lazy {
        strokeIcon(
            "Camera",
            "M 23 19 a 2 2 0 0 1 -2 2 H 3 a 2 2 0 0 1 -2 -2 V 8 a 2 2 0 0 1 2 -2 h 4 l 2 -3 h 6 l 2 3 h 4 a 2 2 0 0 1 2 2 Z",
            "M 8 13 a 4 4 0 1 0 8 0 a 4 4 0 1 0 -8 0 Z",
        )
    }
    val Keyboard: ImageVector by lazy {
        strokeIcon(
            "Keyboard",
            "M 4 5 h 16 a 2 2 0 0 1 2 2 v 10 a 2 2 0 0 1 -2 2 h -16 a 2 2 0 0 1 -2 -2 v -10 a 2 2 0 0 1 2 -2 Z",
            "M 6 9 h 0.01 M 10 9 h 0.01 M 14 9 h 0.01 M 18 9 h 0.01",
            "M 6 13 h 0.01 M 10 13 h 0.01 M 14 13 h 0.01 M 18 13 h 0.01",
            "M 8 16 h 8",
        )
    }
}
