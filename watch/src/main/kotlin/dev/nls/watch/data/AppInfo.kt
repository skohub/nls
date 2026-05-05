package dev.nls.watch.data

import androidx.room.ColumnInfo

data class AppInfo(
    @ColumnInfo(name = "package_name") val packageName: String,
    @ColumnInfo(name = "app_label") val appLabel: String,
)
