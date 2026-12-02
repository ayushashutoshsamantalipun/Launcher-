package com.example.system

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Resources
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Build
import androidx.core.content.res.ResourcesCompat
import com.example.data.model.IconPackInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.io.File

class IconPackManager(private val context: Context) {
    private val pm: PackageManager = context.packageManager
    private val packMaps = HashMap<String, Map<String, String>>()

    private val themeActions = listOf(
        "org.adw.launcher.THEMES",
        "com.novalauncher.THEME",
        "com.anddoes.launcher.THEME",
        "com.gau.go.launcherex.theme"
    )

    suspend fun discoverIconPacks(): List<IconPackInfo> = withContext(Dispatchers.IO) {
        val found = LinkedHashMap<String, IconPackInfo>()
        for (action in themeActions) {
            val intent = Intent(action)
            val activities = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0L))
            } else {
                @Suppress("DEPRECATION")
                pm.queryIntentActivities(intent, 0)
            }
            for (info in activities) {
                val pkg = info.activityInfo?.packageName ?: continue
                if (pkg == context.packageName || found.containsKey(pkg)) continue
                val label = runCatching { info.loadLabel(pm).toString() }.getOrDefault(pkg)
                val icon = runCatching { info.loadIcon(pm) }.getOrNull()
                found[pkg] = IconPackInfo(packageName = pkg, label = label, icon = icon)
            }
        }
        found.values.sortedBy { it.label.lowercase() }
    }

    fun loadIconFromPack(packPackage: String, targetPackage: String, targetActivity: String): Drawable? {
        if (packPackage.isBlank()) return null
        return runCatching {
            val res = pm.getResourcesForApplication(packPackage)
            val mapping = packMaps.getOrPut(packPackage) { parseAppFilter(res, packPackage) }
            val fullKey = "ComponentInfo{$targetPackage/$targetActivity}"
            val drawableName = mapping[fullKey]
                ?: mapping.entries.firstOrNull { it.key.startsWith("ComponentInfo{$targetPackage/") }?.value
                ?: return null
            val resId = res.getIdentifier(drawableName, "drawable", packPackage)
            if (resId != 0) {
                ResourcesCompat.getDrawable(res, resId, null)
            } else null
        }.getOrNull()
    }

    fun previewDrawablesForPack(packPackage: String, limit: Int = 8): List<Drawable> {
        if (packPackage.isBlank()) return emptyList()
        return runCatching {
            val res = pm.getResourcesForApplication(packPackage)
            val mapping = packMaps.getOrPut(packPackage) { parseAppFilter(res, packPackage) }
            mapping.values.distinct().take(limit).mapNotNull { name ->
                val id = res.getIdentifier(name, "drawable", packPackage)
                if (id != 0) ResourcesCompat.getDrawable(res, id, null) else null
            }
        }.getOrDefault(emptyList())
    }

    private fun parseAppFilter(res: Resources, packPackage: String): Map<String, String> {
        val result = HashMap<String, String>()
        runCatching {
            val xmlId = res.getIdentifier("appfilter", "xml", packPackage)
            if (xmlId != 0) {
                val parser = res.getXml(xmlId)
                readAppFilterXml(parser, result)
            } else {
                res.assets.open("appfilter.xml").use { stream ->
                    val factory = XmlPullParserFactory.newInstance()
                    val parser = factory.newPullParser()
                    parser.setInput(stream, "UTF-8")
                    readAppFilterXml(parser, result)
                }
            }
        }
        return result
    }

    private fun readAppFilterXml(parser: XmlPullParser, target: MutableMap<String, String>) {
        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            if (event == XmlPullParser.START_TAG && parser.name == "item") {
                val component = parser.getAttributeValue(null, "component")
                val drawable = parser.getAttributeValue(null, "drawable")
                if (!component.isNullOrBlank() && !drawable.isNullOrBlank()) {
                    target[component] = drawable
                }
            }
            event = parser.next()
        }
    }

    suspend fun copyLocalImageToInternal(uri: Uri, prefix: String): String? = withContext(Dispatchers.IO) {
        runCatching {
            val dir = File(context.filesDir, "local_assets").apply { mkdirs() }
            val dest = File(dir, "${prefix}_${System.currentTimeMillis()}.img")
            context.contentResolver.openInputStream(uri)?.use { input ->
                dest.outputStream().use { output -> input.copyTo(output) }
            } ?: return@withContext null
            Uri.fromFile(dest).toString()
        }.getOrNull()
    }

    suspend fun copyLocalFontToInternal(uri: Uri): String? = withContext(Dispatchers.IO) {
        runCatching {
            val dir = File(context.filesDir, "local_fonts").apply { mkdirs() }
            val dest = File(dir, "custom_font_${System.currentTimeMillis()}.ttf")
            context.contentResolver.openInputStream(uri)?.use { input ->
                dest.outputStream().use { output -> input.copyTo(output) }
            } ?: return@withContext null
            dest.absolutePath
        }.getOrNull()
    }
}
