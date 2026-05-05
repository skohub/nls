package dev.nls.watch.tile

import android.content.ComponentName
import android.content.Intent
import android.net.Uri
import androidx.wear.protolayout.ActionBuilders
import androidx.wear.protolayout.ColorBuilders.argb
import androidx.wear.protolayout.DimensionBuilders.dp
import androidx.wear.protolayout.DimensionBuilders.expand
import androidx.wear.protolayout.DimensionBuilders.sp
import androidx.wear.protolayout.DimensionBuilders.wrap
import androidx.wear.protolayout.LayoutElementBuilders.Box
import androidx.wear.protolayout.LayoutElementBuilders.Column
import androidx.wear.protolayout.LayoutElementBuilders.FontStyles
import androidx.wear.protolayout.LayoutElementBuilders.Row
import androidx.wear.protolayout.LayoutElementBuilders.Spacer
import androidx.wear.protolayout.LayoutElementBuilders.Text
import androidx.wear.protolayout.ModifiersBuilders.Clickable
import androidx.wear.protolayout.ModifiersBuilders.Modifiers
import androidx.wear.protolayout.ModifiersBuilders.Padding
import androidx.wear.protolayout.ResourceBuilders.Resources
import androidx.wear.protolayout.TimelineBuilders.Timeline
import androidx.wear.protolayout.TimelineBuilders.TimelineEntry
import androidx.wear.tiles.RequestBuilders
import androidx.wear.tiles.TileBuilders.Tile
import androidx.wear.tiles.TileService
import dev.nls.watch.data.AppDatabase
import dev.nls.watch.data.NotificationEntry
import dev.nls.watch.data.PrefsManager
import dev.nls.watch.ui.WatchActivity
import dev.nls.watch.ui.log.formatRelativeTime
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.guava.future
import kotlin.math.abs

class NotificationTileService : TileService() {

    companion object {
        private const val RESOURCES_VERSION = "1"
    }

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onTileRequest(requestParams: RequestBuilders.TileRequest) =
        serviceScope.future { buildTile() }

    override fun onTileResourcesRequest(requestParams: RequestBuilders.ResourcesRequest) =
        serviceScope.future {
            Resources.Builder()
                .setVersion(RESOURCES_VERSION)
                .build()
        }

    private suspend fun buildTile(): Tile {
        val dao = AppDatabase.getInstance(this).notificationDao()
        val blocked = PrefsManager.getBlockedPackages(this)
        val entries = dao.getRecent(limit = 8, blocked = blocked)

        val layout = if (entries.isEmpty()) {
            buildEmptyLayout()
        } else {
            buildNotificationList(entries)
        }

        return Tile.Builder()
            .setResourcesVersion(RESOURCES_VERSION)
            .setTileTimeline(
                Timeline.Builder()
                    .addTimelineEntry(
                        TimelineEntry.Builder()
                            .setLayout(
                                androidx.wear.protolayout.LayoutElementBuilders.Layout.Builder()
                                    .setRoot(layout)
                                    .build()
                            )
                            .build()
                    )
                    .build()
            )
            .build()
    }

    private fun buildEmptyLayout(): androidx.wear.protolayout.LayoutElementBuilders.LayoutElement {
        return Box.Builder()
            .setWidth(expand())
            .setHeight(expand())
            .addContent(
                Column.Builder()
                    .setWidth(expand())
                    .setHorizontalAlignment(
                        androidx.wear.protolayout.LayoutElementBuilders.HORIZONTAL_ALIGN_CENTER
                    )
                    .addContent(
                        Text.Builder()
                            .setText("No notifications")
                            .setFontStyle(
                                androidx.wear.protolayout.LayoutElementBuilders.FontStyle.Builder()
                                    .setSize(sp(14f))
                                    .setColor(argb(0xFFAAAAAA.toInt()))
                                    .build()
                            )
                            .build()
                    )
                    .addContent(spacer(8f))
                    .addContent(buildSettingsChip())
                    .build()
            )
            .build()
    }

    private fun buildNotificationList(
        entries: List<NotificationEntry>,
    ): androidx.wear.protolayout.LayoutElementBuilders.LayoutElement {
        val column = Column.Builder()
            .setWidth(expand())
            .setModifiers(
                Modifiers.Builder()
                    .setPadding(
                        Padding.Builder()
                            .setStart(dp(8f))
                            .setEnd(dp(8f))
                            .setTop(dp(24f))
                            .build()
                    )
                    .build()
            )

        for (entry in entries) {
            column.addContent(buildNotificationRow(entry))
            column.addContent(spacer(4f))
        }

        column.addContent(spacer(4f))
        column.addContent(buildSettingsChip())

        return column.build()
    }

    private fun buildNotificationRow(
        entry: NotificationEntry,
    ): androidx.wear.protolayout.LayoutElementBuilders.LayoutElement {
        val encodedId = Uri.encode(entry.id)
        val clickable = launchActivityClickable("detail/$encodedId")

        return Row.Builder()
            .setWidth(expand())
            .setVerticalAlignment(
                androidx.wear.protolayout.LayoutElementBuilders.VERTICAL_ALIGN_CENTER
            )
            .setModifiers(
                Modifiers.Builder()
                    .setClickable(clickable)
                    .setPadding(
                        Padding.Builder()
                            .setTop(dp(4f))
                            .setBottom(dp(4f))
                            .build()
                    )
                    .build()
            )
            .addContent(buildAppInitial(entry.appLabel))
            .addContent(spacer(6f))
            .addContent(
                Column.Builder()
                    .setWidth(expand())
                    .addContent(
                        Text.Builder()
                            .setText(entry.title.take(30))
                            .setFontStyle(
                                androidx.wear.protolayout.LayoutElementBuilders.FontStyle.Builder()
                                    .setSize(sp(12f))
                                    .setColor(argb(0xFFFFFFFF.toInt()))
                                    .setWeight(
                                        androidx.wear.protolayout.LayoutElementBuilders.FONT_WEIGHT_BOLD
                                    )
                                    .build()
                            )
                            .setMaxLines(1)
                            .build()
                    )
                    .addContent(
                        Text.Builder()
                            .setText(entry.body.take(50))
                            .setFontStyle(
                                androidx.wear.protolayout.LayoutElementBuilders.FontStyle.Builder()
                                    .setSize(sp(11f))
                                    .setColor(argb(0xFFCCCCCC.toInt()))
                                    .build()
                            )
                            .setMaxLines(1)
                            .build()
                    )
                    .addContent(
                        Text.Builder()
                            .setText(formatRelativeTime(entry.timestamp))
                            .setFontStyle(
                                androidx.wear.protolayout.LayoutElementBuilders.FontStyle.Builder()
                                    .setSize(sp(10f))
                                    .setColor(argb(0xFF888888.toInt()))
                                    .build()
                            )
                            .build()
                    )
                    .build()
            )
            .build()
    }

    private fun buildAppInitial(
        appLabel: String,
    ): androidx.wear.protolayout.LayoutElementBuilders.LayoutElement {
        val initial = (appLabel.firstOrNull()?.uppercase() ?: "?")
        val hue = abs(appLabel.hashCode() % 360).toFloat()
        val color = android.graphics.Color.HSVToColor(floatArrayOf(hue, 0.5f, 0.7f))

        return Box.Builder()
            .setWidth(dp(22f))
            .setHeight(dp(22f))
            .setModifiers(
                Modifiers.Builder()
                    .setBackground(
                        androidx.wear.protolayout.ModifiersBuilders.Background.Builder()
                            .setColor(argb(color))
                            .setCorner(
                                androidx.wear.protolayout.ModifiersBuilders.Corner.Builder()
                                    .setRadius(dp(11f))
                                    .build()
                            )
                            .build()
                    )
                    .build()
            )
            .addContent(
                Text.Builder()
                    .setText(initial)
                    .setFontStyle(
                        androidx.wear.protolayout.LayoutElementBuilders.FontStyle.Builder()
                            .setSize(sp(11f))
                            .setColor(argb(0xFFFFFFFF.toInt()))
                            .build()
                    )
                    .build()
            )
            .build()
    }

    private fun buildSettingsChip(): androidx.wear.protolayout.LayoutElementBuilders.LayoutElement {
        return Box.Builder()
            .setWidth(expand())
            .setHeight(wrap())
            .setModifiers(
                Modifiers.Builder()
                    .setClickable(launchActivityClickable("preferences"))
                    .setPadding(
                        Padding.Builder()
                            .setTop(dp(4f))
                            .setBottom(dp(4f))
                            .build()
                    )
                    .setBackground(
                        androidx.wear.protolayout.ModifiersBuilders.Background.Builder()
                            .setColor(argb(0xFF333333.toInt()))
                            .setCorner(
                                androidx.wear.protolayout.ModifiersBuilders.Corner.Builder()
                                    .setRadius(dp(16f))
                                    .build()
                            )
                            .build()
                    )
                    .build()
            )
            .addContent(
                Text.Builder()
                    .setText("Settings")
                    .setFontStyle(
                        androidx.wear.protolayout.LayoutElementBuilders.FontStyle.Builder()
                            .setSize(sp(12f))
                            .setColor(argb(0xFFFFFFFF.toInt()))
                            .build()
                    )
                    .build()
            )
            .build()
    }

    private fun launchActivityClickable(navigateTo: String): Clickable {
        return Clickable.Builder()
            .setOnClick(
                ActionBuilders.LaunchAction.Builder()
                    .setAndroidActivity(
                        ActionBuilders.AndroidActivity.Builder()
                            .setClassName(WatchActivity::class.java.name)
                            .setPackageName(packageName)
                            .addKeyToExtraMapping(
                                "navigate_to",
                                ActionBuilders.AndroidStringExtra.Builder()
                                    .setValue(navigateTo)
                                    .build()
                            )
                            .build()
                    )
                    .build()
            )
            .build()
    }

    private fun spacer(heightDp: Float): androidx.wear.protolayout.LayoutElementBuilders.LayoutElement {
        return Spacer.Builder()
            .setHeight(dp(heightDp))
            .build()
    }
}
