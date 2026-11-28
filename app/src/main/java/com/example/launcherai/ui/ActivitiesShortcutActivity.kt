package com.example.launcherai.ui

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.ListView
import androidx.appcompat.app.AppCompatActivity
import com.example.launcherai.R

/**
 * Built-in ACTION_CREATE_SHORTCUT activity matching Nova Launcher's "Activities" shortcut creator.
 * Lets the user pick any launchable app activity and place it as a 1x1 shortcut on the home screen.
 */
class ActivitiesShortcutActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val mainIntent = Intent(Intent.ACTION_MAIN).apply { addCategory(Intent.CATEGORY_LAUNCHER) }
        val resolved = packageManager.queryIntentActivities(mainIntent, 0)
            .sortedBy { it.loadLabel(packageManager).toString().lowercase() }

        val labels = resolved.map {
            val label = it.loadLabel(packageManager).toString()
            "$label (${it.activityInfo.name.substringAfterLast('.')})"
        }

        val listView = ListView(this).apply {
            adapter = ArrayAdapter(this@ActivitiesShortcutActivity, android.R.layout.simple_list_item_1, labels)
            setOnItemClickListener { _, _, position, _ ->
                val info = resolved[position].activityInfo
                val shortcutIntent = Intent(Intent.ACTION_MAIN).apply {
                    setClassName(info.packageName, info.name)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                @Suppress("DEPRECATION")
                val result = Intent().apply {
                    putExtra(Intent.EXTRA_SHORTCUT_INTENT, shortcutIntent)
                    putExtra(Intent.EXTRA_SHORTCUT_NAME, resolved[position].loadLabel(packageManager).toString())
                    putExtra(
                        Intent.EXTRA_SHORTCUT_ICON_RESOURCE,
                        Intent.ShortcutIconResource.fromContext(
                            this@ActivitiesShortcutActivity,
                            R.mipmap.ic_launcher
                        )
                    )
                }
                setResult(Activity.RESULT_OK, result)
                finish()
            }
        }
        setContentView(listView)
        title = "Activities"
    }
}
