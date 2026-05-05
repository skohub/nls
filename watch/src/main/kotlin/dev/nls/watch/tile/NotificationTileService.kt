package dev.nls.watch.tile

import android.net.Uri
import androidx.wear.protolayout.ActionBuilders
import androidx.wear.protolayout.ColorBuilders.argb
import androidx.wear.protolayout.DimensionBuilders.dp
import androidx.wear.protolayout.DimensionBuilders.expand
import androidx.wear.protolayout.DimensionBuilders.sp
import androidx.wear.protolayout.DimensionBuilders.wrap
import androidx.wear.protolayout.LayoutElementBuilders
import androidx.wear.protolayout.LayoutElementBuilders.Box
import androidx.wear.protolayout.LayoutElementBuilders.Column
import androidx.wear.protolayout.LayoutElementBuilders.Row
import androidx.wear.protolayout.LayoutElementBuilders.Spacer
import androidx.wear.protolayout.LayoutElementBuilders.Text
import androidx.wear.protolayout.ModifiersBuilders.Clickable
import androidx.wear.protolayout.ModifiersBuilders.Modifiers
import androidx.wear.protolayout.ModifiersBuilders.Padding
import androidx.wear.protolayout.ResourceBuilders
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
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.guava.future
import kotlin.math.abs

class NotificationTileService : TileService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var cachedEntries: List<NotificationEntry> = emptyList()

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onTileRequest(requestParams: RequestBuilders.TileRequest) =
        serviceScope.future { buildTile() }

    override fun onTileResourcesRequest(requestParams: RequestBuilders.ResourcesRequest) =
        serviceScope.future { buildResources() }

    private fun buildResources(): Resources {
        val builder = Resources.Builder().setVersion(resourcesVersion())
        for (entry in cachedEntries) {
            val bytes = entry.iconBytes ?: continue
            builder.addIdToImageMapping(
                iconResourceId(entry.packageName),
                ResourceBuilders.ImageResource.Builder()
                    .setInlineResource(
                        ResourceBuilders.InlineImageResource.Builder()
                            .setData(bytes)
                            .setWidthPx(48)
                            .setHeightPx(48)
                            .setFormat(ResourceBuilders.IMAGE_FORMAT_UNDEFINED)
                            .build()
                    )
                    .build()
            )
        }
        return builder.build()
    }

    private suspend fun buildTile(): Tile {
        val dao = AppDatabase.getInstance(this).notificationDao()
        val blocked = PrefsManager.getBlockedPackages(this)
        cachedEntries = dao.getRecent(limit = 8, blocked = blocked)

        val layout = if (cachedEntries.isEmpty()) {
            buildEmptyLayout()
        } else {
            buildNotificationList(cachedEntries)
        }

        return Tile.Builder()
            .setResourcesVersion(resourcesVersion())
            .setTileTimeline(
                Timeline.Builder()
                    .addTimelineEntry(
                        TimelineEntry.Builder()
                            .setLayout(
                                LayoutElementBuilders.Layout.Builder()
                                    .setRoot(layout)
                                    .build()
                            )
                            .build()
                    )
                    .build()
            )
            .build()
    }

    private fun resourcesVersion(): String {
        val iconHashes = cachedEntries
            .filter { it.iconBytes != null }
            .distinctBy { it.packageName }
            .sortedBy { it.packageName }
            .map { it.packageName.hashCode() xor it.iconBytes.contentHashCode() }
        return iconHashes.hashCode().toString()
    }

    private fun iconResourceId(packageName: String) = "icon_$packageName"

    private fun buildEmptyLayout(): LayoutElementBuilders.LayoutElement {
        return Box.Builder()
            .setWidth(expand())
            .setHeight(expand())
            .addContent(
                Column.Builder()
                    .setWidth(expand())
                    .setHorizontalAlignment(LayoutElementBuilders.HORIZONTAL_ALIGN_CENTER)
                    .addContent(
                        Text.Builder()
                            .setText("No notifications")
                            .setFontStyle(
                                LayoutElementBuilders.FontStyle.Builder()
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
    ): LayoutElementBuilders.LayoutElement {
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
    ): LayoutElementBuilders.LayoutElement {
        val encodedId = Uri.encode(entry.id)
        val clickable = launchActivityClickable("detail/$encodedId")

        return Row.Builder()
            .setWidth(expand())
            .setVerticalAlignment(LayoutElementBuilders.VERTICAL_ALIGN_CENTER)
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
            .addContent(buildAppIcon(entry))
            .addContent(
                Spacer.Builder().setWidth(dp(6f)).build()
            )
            .addContent(
                Column.Builder()
                    .setWidth(expand())
                    .addContent(
                        Box.Builder()
                            .setWidth(expand())
                            .setHorizontalAlignment(LayoutElementBuilders.HORIZONTAL_ALIGN_CENTER)
                            .addContent(
                                Text.Builder()
                                    .setText(entry.title.take(30))
                                    .setFontStyle(
                                        LayoutElementBuilders.FontStyle.Builder()
                                            .setSize(sp(12f))
                                            .setColor(argb(0xFFFFFFFF.toInt()))
                                            .setWeight(LayoutElementBuilders.FONT_WEIGHT_BOLD)
                                            .build()
                                    )
                                    .setMaxLines(1)
                                    .build()
                            )
                            .build()
                    )
                    .addContent(
                        Box.Builder()
                            .setWidth(expand())
                            .setHorizontalAlignment(LayoutElementBuilders.HORIZONTAL_ALIGN_START)
                            .addContent(
                                Text.Builder()
                                    .setText(entry.body.take(50))
                                    .setFontStyle(
                                        LayoutElementBuilders.FontStyle.Builder()
                                            .setSize(sp(11f))
                                            .setColor(argb(0xFFCCCCCC.toInt()))
                                            .build()
                                    )
                                    .setMaxLines(1)
                                    .build()
                            )
                            .build()
                    )
                    .build()
            )
            .build()
    }

    private fun buildAppIcon(
        entry: NotificationEntry,
    ): LayoutElementBuilders.LayoutElement {
        if (entry.iconBytes != null) {
            return LayoutElementBuilders.Image.Builder()
                .setResourceId(iconResourceId(entry.packageName))
                .setWidth(dp(22f))
                .setHeight(dp(22f))
                .setModifiers(
                    Modifiers.Builder()
                        .setBackground(
                            androidx.wear.protolayout.ModifiersBuilders.Background.Builder()
                                .setCorner(
                                    androidx.wear.protolayout.ModifiersBuilders.Corner.Builder()
                                        .setRadius(dp(11f))
                                        .build()
                                )
                                .build()
                        )
                        .build()
                )
                .build()
        }

        val initial = entry.appLabel.firstOrNull()?.uppercase() ?: "?"
        val hue = abs(entry.appLabel.hashCode() % 360).toFloat()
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
                        LayoutElementBuilders.FontStyle.Builder()
                            .setSize(sp(11f))
                            .setColor(argb(0xFFFFFFFF.toInt()))
                            .build()
                    )
                    .build()
            )
            .build()
    }

    private fun buildSettingsChip(): LayoutElementBuilders.LayoutElement {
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
                        LayoutElementBuilders.FontStyle.Builder()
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

    private fun spacer(heightDp: Float): LayoutElementBuilders.LayoutElement {
        return Spacer.Builder()
            .setHeight(dp(heightDp))
            .build()
    }
}
