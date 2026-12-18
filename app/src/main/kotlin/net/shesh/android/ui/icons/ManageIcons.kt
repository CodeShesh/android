package net.shesh.android.ui.icons

import androidx.compose.ui.graphics.vector.ImageVector

object ManageIcons {
    val BarChart: ImageVector by lazy {
        strokeIcon(
            "BarChart",
            "M 3 3 v 18 h 18",
            "M 18 17 V 9",
            "M 13 17 V 5",
            "M 8 17 v -3",
        )
    }
    val FileJson: ImageVector by lazy {
        strokeIcon(
            "FileJson",
            "M 14 2 H 6 a 2 2 0 0 0 -2 2 v 16 a 2 2 0 0 0 2 2 h 12 a 2 2 0 0 0 2 -2 V 8 Z",
            "M 14 2 v 6 h 6",
            "M 10 12 a 1 1 0 0 0 -1 1 v 1 a 1 1 0 0 1 -1 1 a 1 1 0 0 1 1 1 v 1 a 1 1 0 0 0 1 1",
            "M 14 18 a 1 1 0 0 0 1 -1 v -1 a 1 1 0 0 1 1 -1 a 1 1 0 0 1 -1 -1 v -1 a 1 1 0 0 0 -1 -1",
        )
    }
    val FileTable: ImageVector by lazy {
        strokeIcon(
            "FileTable",
            "M 14 2 H 6 a 2 2 0 0 0 -2 2 v 16 a 2 2 0 0 0 2 2 h 12 a 2 2 0 0 0 2 -2 V 8 Z",
            "M 14 2 v 6 h 6",
            "M 8 13 h 8",
            "M 8 17 h 8",
            "M 12 13 v 8",
        )
    }
}
