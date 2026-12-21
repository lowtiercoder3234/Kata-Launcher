package id.minimal.kata.data

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import java.text.Collator
import java.util.Locale

class AppRepository(
    private val context: Context,
    private val prefs: LauncherPreferences
) {
    private val pm: PackageManager = context.packageManager

    fun loadAllApps(): List<AppEntry> {
        val intent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val resolveInfos = pm.queryIntentActivities(intent, 0)
        val hidden = prefs.getHiddenApps()
        val favorites = prefs.getFavorites().toSet()
        val customLabels = prefs.getCustomLabels()
        val myPackage = context.packageName
        val collator = Collator.getInstance(Locale.getDefault()).apply {
            strength = Collator.PRIMARY
        }

        val seen = mutableSetOf<String>()
        val result = mutableListOf<AppEntry>()
        for (ri in resolveInfos) {
            val ai = ri.activityInfo ?: continue
            if (ai.packageName == myPackage) continue
            val key = "${ai.packageName}/${ai.name}"
            if (!seen.add(key)) continue
            val original = ri.loadLabel(pm).toString().trim().ifEmpty { ai.packageName }
            val display = customLabels[key]?.takeIf { it.isNotBlank() } ?: original
            result.add(
                AppEntry(
                    packageName = ai.packageName,
                    activityName = ai.name,
                    componentKey = key,
                    originalLabel = original,
                    displayLabel = display,
                    isFavorite = favorites.contains(key),
                    isHidden = hidden.contains(key)
                )
            )
        }

        return result.sortedWith { a, b ->
            collator.compare(a.displayLabel, b.displayLabel)
        }
    }

    fun launchApp(entry: AppEntry): Boolean {
        return try {
            val intent = Intent(Intent.ACTION_MAIN).apply {
                addCategory(Intent.CATEGORY_LAUNCHER)
                component = ComponentName(entry.packageName, entry.activityName)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED
            }
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            try {
                val fallback = pm.getLaunchIntentForPackage(entry.packageName) ?: return false
                fallback.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(fallback)
                true
            } catch (_: Exception) {
                false
            }
        }
    }

    fun openAppInfo(entry: AppEntry) {
        try {
            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.parse("package:${entry.packageName}")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (_: Exception) {
        }
    }

    fun requestUninstall(entry: AppEntry) {
        try {
            val intent = Intent(Intent.ACTION_DELETE).apply {
                data = Uri.parse("package:${entry.packageName}")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (_: Exception) {
        }
    }
}
