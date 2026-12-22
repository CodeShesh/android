package net.shesh.android.ui.icons

import androidx.compose.ui.graphics.vector.ImageVector

object SheshIcons {
    val Sun: ImageVector by lazy {
        strokeIcon(
            "Sun",
            "M 8 12 a 4 4 0 1 0 8 0 a 4 4 0 1 0 -8 0 Z",
            "M 12 2 v 2",
            "M 12 20 v 2",
            "M 4.93 4.93 l 1.41 1.41",
            "M 17.66 17.66 l 1.41 1.41",
            "M 2 12 h 2",
            "M 20 12 h 2",
            "M 4.93 19.07 l 1.41 -1.41",
            "M 17.66 6.34 l 1.41 -1.41",
        )
    }
    val Moon: ImageVector by lazy {
        strokeIcon(
            "Moon",
            "M 21 12.79 A 9 9 0 1 1 11.21 3 A 7 7 0 0 0 21 12.79 Z",
        )
    }
    val Eye: ImageVector by lazy {
        strokeIcon(
            "Eye",
            "M 2 12 s 3.5 -7 10 -7 s 10 7 10 7 s -3.5 7 -10 7 s -10 -7 -10 -7 Z",
            "M 9 12 a 3 3 0 1 0 6 0 a 3 3 0 1 0 -6 0 Z",
        )
    }
    val EyeOff: ImageVector by lazy {
        strokeIcon(
            "EyeOff",
            "M 9.88 9.88 a 3 3 0 1 0 4.24 4.24",
            "M 10.73 5.08 A 10.43 10.43 0 0 1 12 5 c 7 0 10 7 10 7 a 13.16 13.16 0 0 1 -1.67 2.68",
            "M 6.61 6.61 A 13.526 13.526 0 0 0 2 12 s 3 7 10 7 a 9.74 9.74 0 0 0 5.39 -1.61",
            "M 2 2 L 22 22",
        )
    }
    val Close: ImageVector by lazy {
        strokeIcon(
            "Close",
            "M 18 6 L 6 18 M 6 6 l 12 12",
        )
    }
    val Lock: ImageVector by lazy {
        strokeIcon(
            "Lock",
            "M 5 11 h 14 a 2 2 0 0 1 2 2 v 7 a 2 2 0 0 1 -2 2 h -14 a 2 2 0 0 1 -2 -2 v -7 a 2 2 0 0 1 2 -2 Z",
            "M 7 11 V 7 a 5 5 0 0 1 10 0 v 4",
        )
    }
    val Edit: ImageVector by lazy {
        strokeIcon(
            "Edit",
            "M 12 20 h 9",
            "M 16.5 3.5 a 2.121 2.121 0 0 1 3 3 L 7 19 l -4 1 l 1 -4 Z",
        )
    }
    val SelectMultiple: ImageVector by lazy {
        strokeIcon(
            "SelectMultiple",
            "M 9 11 l 3 3 L 22 4",
            "M 21 12 v 7 a 2 2 0 0 1 -2 2 H 5 a 2 2 0 0 1 -2 -2 V 5 a 2 2 0 0 1 2 -2 h 11",
        )
    }
    val Settings: ImageVector by lazy {
        strokeIcon(
            "Settings",
            "M 9 12 a 3 3 0 1 0 6 0 a 3 3 0 1 0 -6 0 Z",
            "M 19.4 15 a 1.65 1.65 0 0 0 0.33 1.82 l 0.06 0.06 a 2 2 0 1 1 -2.83 2.83 l -0.06 -0.06 a 1.65 1.65 0 0 0 -1.82 -0.33 a 1.65 1.65 0 0 0 -1 1.51 V 21 a 2 2 0 0 1 -4 0 v -0.09 A 1.65 1.65 0 0 0 9 19.4 a 1.65 1.65 0 0 0 -1.82 0.33 l -0.06 0.06 a 2 2 0 1 1 -2.83 -2.83 l 0.06 -0.06 a 1.65 1.65 0 0 0 0.33 -1.82 a 1.65 1.65 0 0 0 -1.51 -1 H 3 a 2 2 0 0 1 0 -4 h 0.09 A 1.65 1.65 0 0 0 4.6 9 a 1.65 1.65 0 0 0 -0.33 -1.82 l -0.06 -0.06 a 2 2 0 1 1 2.83 -2.83 l 0.06 0.06 a 1.65 1.65 0 0 0 1.82 0.33 H 9 a 1.65 1.65 0 0 0 1 -1.51 V 3 a 2 2 0 0 1 4 0 v 0.09 a 1.65 1.65 0 0 0 1 1.51 a 1.65 1.65 0 0 0 1.82 -0.33 l 0.06 -0.06 a 2 2 0 1 1 2.83 2.83 l -0.06 0.06 a 1.65 1.65 0 0 0 -0.33 1.82 V 9 a 1.65 1.65 0 0 0 1.51 1 H 21 a 2 2 0 0 1 0 4 h -0.09 a 1.65 1.65 0 0 0 -1.51 1 Z",
        )
    }
    val Folder: ImageVector by lazy {
        strokeIcon(
            "Folder",
            "M 3 7 a 2 2 0 0 1 2 -2 h 4 l 2 2 h 8 a 2 2 0 0 1 2 2 v 8 a 2 2 0 0 1 -2 2 H 5 a 2 2 0 0 1 -2 -2 Z",
        )
    }
    val FolderPlus: ImageVector by lazy {
        strokeIcon(
            "FolderPlus",
            "M 3 7 a 2 2 0 0 1 2 -2 h 4 l 2 2 h 8 a 2 2 0 0 1 2 2 v 8 a 2 2 0 0 1 -2 2 H 5 a 2 2 0 0 1 -2 -2 Z",
            "M 12 11 v 5 M 9.5 13.5 h 5",
        )
    }
    val FolderEdit: ImageVector by lazy {
        strokeIcon(
            "FolderEdit",
            "M 11 19 H 4 a 2 2 0 0 1 -2 -2 V 7 a 2 2 0 0 1 2 -2 h 4 l 2 2 h 8 a 2 2 0 0 1 2 2 v 2",
            "M 18.4 12.6 a 1.9 1.9 0 0 1 2.7 2.7 L 16.5 20 l -3 0.8 l 0.8 -3 Z",
        )
    }
    val Building: ImageVector by lazy {
        strokeIcon(
            "Building",
            "M 6 22 V 4 a 2 2 0 0 1 2 -2 h 8 a 2 2 0 0 1 2 2 v 18 Z",
            "M 6 12 H 4 a 2 2 0 0 0 -2 2 v 6 a 2 2 0 0 0 2 2 h 2",
            "M 18 9 h 2 a 2 2 0 0 1 2 2 v 9 a 2 2 0 0 1 -2 2 h -2",
            "M 10 6 h 4 M 10 10 h 4 M 10 14 h 4 M 10 18 h 4",
        )
    }
    val Plus: ImageVector by lazy {
        strokeIcon(
            "Plus",
            "M 12 5 v 14 M 5 12 h 14",
        )
    }
    val Search: ImageVector by lazy {
        strokeIcon(
            "Search",
            "M 3 11 a 8 8 0 1 0 16 0 a 8 8 0 1 0 -16 0 Z",
            "m 21 21 l -4.3 -4.3",
        )
    }
    val Wifi: ImageVector by lazy {
        strokeIcon(
            "Wifi",
            "M 5 12.55 a 11 11 0 0 1 14.08 0",
            "M 1.42 9 a 16 16 0 0 1 21.16 0",
            "M 8.53 16.11 a 6 6 0 0 1 6.95 0",
            "M 12 20 h 0.01",
        )
    }
    val Retry: ImageVector by lazy {
        strokeIcon(
            "Retry",
            "M 21 12 a 9 9 0 1 1 -2.64 -6.36",
            "M 21 3 v 6 h -6",
        )
    }
    val Sync: ImageVector by lazy {
        strokeIcon(
            "Sync",
            "M 21 12 a 9 9 0 0 1 -9 9 a 9 9 0 0 1 -7.7 -4.4",
            "M 3 12 a 9 9 0 0 1 9 -9 a 9 9 0 0 1 7.7 4.4",
            "M 21 3 v 5 h -5",
            "M 3 21 v -5 h 5",
        )
    }
    val Phone: ImageVector by lazy {
        strokeIcon(
            "Phone",
            "M 7 2 h 10 a 2 2 0 0 1 2 2 v 16 a 2 2 0 0 1 -2 2 h -10 a 2 2 0 0 1 -2 -2 v -16 a 2 2 0 0 1 2 -2 Z",
            "M 12 18 h 0.01",
        )
    }
    val PhoneCall: ImageVector by lazy {
        strokeIcon(
            "PhoneCall",
            "M 22 16.92 v 3 a 2 2 0 0 1 -2.18 2 a 19.79 19.79 0 0 1 -8.63 -3.07 a 19.5 19.5 0 0 1 -6 -6 a 19.79 19.79 0 0 1 -3.07 -8.67 A 2 2 0 0 1 4.11 2 h 3 a 2 2 0 0 1 2 1.72 c 0.13 0.96 0.36 1.9 0.7 2.81 a 2 2 0 0 1 -0.45 2.11 L 8.09 9.91 a 16 16 0 0 0 6 6 l 1.27 -1.27 a 2 2 0 0 1 2.11 -0.45 c 0.9 0.34 1.85 0.57 2.81 0.7 A 2 2 0 0 1 22 16.92 Z",
        )
    }
    val Trash: ImageVector by lazy {
        strokeIcon(
            "Trash",
            "M 3 6 h 18",
            "M 8 6 V 4 a 2 2 0 0 1 2 -2 h 4 a 2 2 0 0 1 2 2 v 2",
            "M 19 6 l -1 14 a 2 2 0 0 1 -2 2 H 8 a 2 2 0 0 1 -2 -2 L 5 6",
        )
    }
    val ChevronDown: ImageVector by lazy {
        strokeIcon(
            "ChevronDown",
            "M 6 9 l 6 6 l 6 -6",
        )
    }
    val Back: ImageVector by lazy {
        strokeIcon(
            "Back",
            "M 15 18 l -6 -6 l 6 -6",
            autoMirror = true,
        )
    }
    val ChevronForward: ImageVector by lazy {
        strokeIcon(
            "ChevronForward",
            "M 9 18 l 6 -6 l -6 -6",
            autoMirror = true,
        )
    }
    val Shield: ImageVector by lazy {
        strokeIcon(
            "Shield",
            "M 12 22 s 8 -4 8 -10 V 5 l -8 -3 l -8 3 v 7 c 0 6 8 10 8 10 Z",
        )
    }
    val ShieldCheck: ImageVector by lazy {
        strokeIcon(
            "ShieldCheck",
            "M 20 13 c 0 5 -3.5 7.5 -7.66 8.95 a 1 1 0 0 1 -0.67 -0.01 C 7.5 20.5 4 18 4 13 V 6 a 1 1 0 0 1 1 -1 c 2 0 4.5 -1.2 6.24 -2.72 a 1.17 1.17 0 0 1 1.52 0 C 14.51 3.81 17 5 19 5 a 1 1 0 0 1 1 1 Z",
            "m 9 12 l 2 2 l 4 -4",
        )
    }
    val User: ImageVector by lazy {
        strokeIcon(
            "User",
            "M 20 21 v -2 a 4 4 0 0 0 -4 -4 H 8 a 4 4 0 0 0 -4 4 v 2",
            "M 8 7 a 4 4 0 1 0 8 0 a 4 4 0 1 0 -8 0 Z",
        )
    }
    val Check: ImageVector by lazy {
        strokeIcon(
            "Check",
            "M 20 6 L 9 17 l -5 -5",
        )
    }
    val Copy: ImageVector by lazy {
        strokeIcon(
            "Copy",
            "M 11 9 h 9 a 2 2 0 0 1 2 2 v 9 a 2 2 0 0 1 -2 2 h -9 a 2 2 0 0 1 -2 -2 v -9 a 2 2 0 0 1 2 -2 Z",
            "M 5 15 H 4 a 2 2 0 0 1 -2 -2 V 4 a 2 2 0 0 1 2 -2 h 9 a 2 2 0 0 1 2 2 v 1",
        )
    }
    val Scan: ImageVector by lazy {
        strokeIcon(
            "Scan",
            "M 3 7 V 5 a 2 2 0 0 1 2 -2 h 2 M 17 3 h 2 a 2 2 0 0 1 2 2 v 2 M 21 17 v 2 a 2 2 0 0 1 -2 2 h -2 M 7 21 H 5 a 2 2 0 0 1 -2 -2 v -2",
            "M 3 12 h 18",
        )
    }
    val QrCode: ImageVector by lazy {
        strokeIcon(
            "QrCode",
            "M 4 3 h 5 a 1 1 0 0 1 1 1 v 5 a 1 1 0 0 1 -1 1 h -5 a 1 1 0 0 1 -1 -1 v -5 a 1 1 0 0 1 1 -1 Z",
            "M 15 3 h 5 a 1 1 0 0 1 1 1 v 5 a 1 1 0 0 1 -1 1 h -5 a 1 1 0 0 1 -1 -1 v -5 a 1 1 0 0 1 1 -1 Z",
            "M 4 14 h 5 a 1 1 0 0 1 1 1 v 5 a 1 1 0 0 1 -1 1 h -5 a 1 1 0 0 1 -1 -1 v -5 a 1 1 0 0 1 1 -1 Z",
            "M 14 14 h 3 v 3 h -3 Z",
            "M 20 20 h 1",
            "M 14 20 h 3",
            "M 20 14 v 3",
        )
    }
    val Image: ImageVector by lazy {
        strokeIcon(
            "Image",
            "M 5 3 h 14 a 2 2 0 0 1 2 2 v 14 a 2 2 0 0 1 -2 2 h -14 a 2 2 0 0 1 -2 -2 v -14 a 2 2 0 0 1 2 -2 Z",
            "M 7 8.5 a 1.5 1.5 0 1 0 3 0 a 1.5 1.5 0 1 0 -3 0 Z",
            "M 21 15 l -5 -5 L 5 21",
        )
    }
    val Clipboard: ImageVector by lazy {
        strokeIcon(
            "Clipboard",
            "M 9 3 h 6 a 1 1 0 0 1 1 1 v 1 H 8 V 4 a 1 1 0 0 1 1 -1 Z",
            "M 8 5 H 6 a 2 2 0 0 0 -2 2 v 12 a 2 2 0 0 0 2 2 h 12 a 2 2 0 0 0 2 -2 V 7 a 2 2 0 0 0 -2 -2 h -2",
        )
    }
    val Download: ImageVector by lazy {
        strokeIcon(
            "Download",
            "M 21 15 v 4 a 2 2 0 0 1 -2 2 H 5 a 2 2 0 0 1 -2 -2 v -4",
            "M 7 10 l 5 5 l 5 -5",
            "M 12 15 V 3",
        )
    }
    val Upload: ImageVector by lazy {
        strokeIcon(
            "Upload",
            "M 21 15 v 4 a 2 2 0 0 1 -2 2 H 5 a 2 2 0 0 1 -2 -2 v -4",
            "M 7 8 l 5 -5 l 5 5",
            "M 12 3 v 12",
        )
    }
    val Link: ImageVector by lazy {
        strokeIcon(
            "Link",
            "M 9 17 H 7 A 5 5 0 0 1 7 7 h 2",
            "M 15 7 h 2 a 5 5 0 1 1 0 10 h -2",
            "M 8 12 h 8",
        )
    }
    val Mail: ImageVector by lazy {
        strokeIcon(
            "Mail",
            "M 4 4 h 16 a 2 2 0 0 1 2 2 v 12 a 2 2 0 0 1 -2 2 h -16 a 2 2 0 0 1 -2 -2 v -12 a 2 2 0 0 1 2 -2 Z",
            "m 22 7 l -8.97 5.7 a 1.94 1.94 0 0 1 -2.06 0 L 2 7",
        )
    }
    val Info: ImageVector by lazy {
        strokeIcon(
            "Info",
            "M 2 12 a 10 10 0 1 0 20 0 a 10 10 0 1 0 -20 0 Z",
            "M 12 16 v -4",
            "M 12 8 h 0.01",
        )
    }
    val AlertTriangle: ImageVector by lazy {
        strokeIcon(
            "AlertTriangle",
            "M 10.29 3.86 L 1.82 18 a 2 2 0 0 0 1.71 3 h 16.94 a 2 2 0 0 0 1.71 -3 L 13.71 3.86 a 2 2 0 0 0 -3.42 0 Z",
            "M 12 9 v 4",
            "M 12 17 h 0.01",
        )
    }
    val Power: ImageVector by lazy {
        strokeIcon(
            "Power",
            "M 18.36 6.64 a 9 9 0 1 1 -12.73 0",
            "M 12 2 v 10",
        )
    }
    val Database: ImageVector by lazy {
        strokeIcon(
            "Database",
            "M 3 5 a 9 3 0 1 0 18 0 a 9 3 0 1 0 -18 0 Z",
            "M 3 5 v 14 c 0 1.66 4 3 9 3 s 9 -1.34 9 -3 V 5",
            "M 3 12 c 0 1.66 4 3 9 3 s 9 -1.34 9 -3",
        )
    }
    val Sliders: ImageVector by lazy {
        strokeIcon(
            "Sliders",
            "M 4 21 v -7 M 4 10 V 3 M 12 21 v -9 M 12 8 V 3 M 20 21 v -5 M 20 12 V 3 M 1 14 h 6 M 9 8 h 6 M 17 16 h 6",
        )
    }
    val File: ImageVector by lazy {
        strokeIcon(
            "File",
            "M 14 2 H 6 a 2 2 0 0 0 -2 2 v 16 a 2 2 0 0 0 2 2 h 12 a 2 2 0 0 0 2 -2 V 8 Z",
            "M 14 2 v 6 h 6",
            "M 8 13 h 8",
            "M 8 17 h 5",
        )
    }
    val Star: ImageVector by lazy {
        strokeIcon(
            "Star",
            "M 12 2 L 15.09 8.26 L 22 9.27 L 17 14.14 L 18.18 21.02 L 12 17.77 L 5.82 21.02 L 7 14.14 L 2 9.27 L 8.91 8.26 Z",
        )
    }
    val MoreVertical: ImageVector by lazy {
        strokeIcon(
            "MoreVertical",
            "M 11 5 a 1 1 0 1 0 2 0 a 1 1 0 1 0 -2 0 Z",
            "M 11 12 a 1 1 0 1 0 2 0 a 1 1 0 1 0 -2 0 Z",
            "M 11 19 a 1 1 0 1 0 2 0 a 1 1 0 1 0 -2 0 Z",
        )
    }
    val Key: ImageVector by lazy {
        strokeIcon(
            "Key",
            "M 2 18 v 3 c 0 0.6 0.4 1 1 1 h 4 v -3 h 3 v -3 h 2 l 1.4 -1.4 a 6.5 6.5 0 1 0 -4 -4 Z",
            "M 15.9 7.5 a 0.6 0.6 0 1 0 1.2 0 a 0.6 0.6 0 1 0 -1.2 0 Z",
        )
    }
    val Fingerprint: ImageVector by lazy {
        strokeIcon(
            "Fingerprint",
            "M 12 10 a 2 2 0 0 0 -2 2 c 0 1.02 -0.1 2.51 -0.26 4",
            "M 14 13.12 c 0 2.38 0 6.38 -1 8.88",
            "M 17.29 21.02 c 0.12 -0.6 0.43 -2.3 0.5 -3.02",
            "M 2 12 a 10 10 0 0 1 18 -6",
            "M 2 16 h 0.01",
            "M 21.8 16 c 0.2 -2 0.131 -5.354 0 -6",
            "M 5 19.5 C 5.5 18 6 15 6 12 a 6 6 0 0 1 0.34 -2",
            "M 8.65 22 c 0.21 -0.66 0.45 -1.32 0.57 -2",
            "M 9 6.8 a 6 6 0 0 1 9 5.2 v 2",
        )
    }
    val Globe: ImageVector by lazy {
        strokeIcon(
            "Globe",
            "M 2 12 a 10 10 0 1 0 20 0 a 10 10 0 1 0 -20 0 Z",
            "M 12 2 a 14.5 14.5 0 0 0 0 20 a 14.5 14.5 0 0 0 0 -20",
            "M 2 12 h 20",
        )
    }
    val UpDown: ImageVector by lazy {
        strokeIcon(
            "UpDown",
            "M 7 15 l 5 5 l 5 -5",
            "M 7 9 l 5 -5 l 5 5",
        )
    }
}
