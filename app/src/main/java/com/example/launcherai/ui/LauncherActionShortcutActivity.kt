package com.example.launcherai.ui

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.ListView
import androidx.appcompat.app.AppCompatActivity
import com.example.launcherai.MainActivity
import com.example.launcherai.R
import com.example.launcherai.gestures.NovaAction

/**
 * Built-in ACTION_CREATE_SHORTCUT activity matching Nova Launcher's "Nova action" shortcut creator.
 * Lets the user place any launcher action (App drawer, Settings, Search, Overview, etc.) as a 1x1 shortcut.
 */
class LauncherActionShortcutActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val actions = NovaAction.entries.filter { it != NovaAction.NONE }
        val labels = actions.map { it.title }

        val listView = ListView(this).apply {
            adapter = ArrayAdapter(this@LauncherActionShortcutActivity, android.R.layout.simple_list_item_1, labels)
            setOnItemClickListener { _, _, position, _ ->
                val chosen = actions[position]
                val launchIntent = Intent(this@LauncherActionShortcutActivity, MainActivity::class.java).apply {
                    action = Intent.ACTION_MAIN
                    putExtra(EXTRA_NOVA_ACTION, chosen.name)
                }
                @Suppress("DEPRECATION")
                val result = Intent().apply {
                    putExtra(Intent.EXTRA_SHORTCUT_INTENT, launchIntent)
                    putExtra(Intent.EXTRA_SHORTCUT_NAME, chosen.title)
                    putExtra(
                        Intent.EXTRA_SHORTCUT_ICON_RESOURCE,
                        Intent.ShortcutIconResource.fromContext(
                            this@LauncherActionShortcutActivity,
                            R.mipmap.ic_launcher
                        )
                    )
                }
                setResult(Activity.RESULT_OK, result)
                finish()
            }
        }
        setContentView(listView)
        title = "LauncherAI action"
    }

    companion object {
        const val EXTRA_NOVA_ACTION = "extra_nova_action"
    }
}
