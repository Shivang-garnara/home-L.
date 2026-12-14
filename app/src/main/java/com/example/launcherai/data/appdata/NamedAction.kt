package com.example.launcherai.data.appdata

import android.content.Context
import android.content.Intent
import com.example.launcherai.R
import com.example.launcherai.gestures.GestureAction
import com.example.launcherai.gestures.NovaAction

data class NamedAction(
    val label: String,
    val kind: Kind,
    val novaAction: NovaAction = NovaAction.NONE,
    val packageName: String? = null,
    val className: String? = null,
    val intentUri: String? = null,
    val pageIndex: Int = 0
) {
    enum class Kind {
        NONE,
        NOVA_ACTION,
        APP,
        INTENT_URI
    }

    val isNone: Boolean
        get() = kind == Kind.NONE || (kind == Kind.NOVA_ACTION && novaAction == NovaAction.NONE)

    fun displaySummary(context: Context? = null): String {
        if (isNone) {
            return context?.getString(R.string.hs_placement_none) ?: "None"
        }
        return when (kind) {
            Kind.NOVA_ACTION -> {
                if (novaAction == NovaAction.GOTO_SCREEN) {
                    if (context != null) {
                        "${context.getString(R.string.nova_action_goto_screen)} (${context.getString(R.string.nova_action_goto_screen_page, pageIndex + 1)})"
                    } else {
                        "Jump to page (Page ${pageIndex + 1})"
                    }
                } else {
                    if (context != null) {
                        novaAction.getTitle(context)
                    } else {
                        label.ifBlank { novaAction.title }
                    }
                }
            }
            Kind.APP, Kind.INTENT_URI -> label.ifBlank {
                context?.getString(R.string.custom_shortcut) ?: "Custom shortcut"
            }
            Kind.NONE -> context?.getString(R.string.hs_placement_none) ?: "None"
        }
    }

    fun serialize(): String {
        if (isNone) return "None\$none:"
        val safeLabel = label.replace('$', '_')
        return when (kind) {
            Kind.NOVA_ACTION -> {
                if (novaAction == NovaAction.GOTO_SCREEN) {
                    "$safeLabel\$nova:${novaAction.name}:$pageIndex"
                } else {
                    "$safeLabel\$nova:${novaAction.name}"
                }
            }
            Kind.APP -> "$safeLabel\$app:${packageName.orEmpty()}/${className.orEmpty()}"
            Kind.INTENT_URI -> "$safeLabel\$uri:${intentUri.orEmpty()}"
            Kind.NONE -> "None\$none:"
        }
    }

    fun toLaunchIntent(context: Context): Intent? {
        return when (kind) {
            Kind.NONE -> null
            Kind.APP -> {
                val pkg = packageName ?: return null
                val cls = className
                if (!cls.isNullOrBlank()) {
                    Intent(Intent.ACTION_MAIN).apply {
                        addCategory(Intent.CATEGORY_LAUNCHER)
                        setClassName(pkg, cls)
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
                    }
                } else {
                    context.packageManager.getLaunchIntentForPackage(pkg)?.apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                }
            }
            Kind.INTENT_URI -> {
                val raw = intentUri ?: return null
                try {
                    Intent.parseUri(raw, Intent.URI_INTENT_SCHEME).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                } catch (_: Exception) {
                    null
                }
            }
            Kind.NOVA_ACTION -> null
        }
    }

    companion object {
        val NONE = NamedAction(label = "None", kind = Kind.NONE, novaAction = NovaAction.NONE)

        fun nova(action: NovaAction, pageIndex: Int = 0): NamedAction {
            if (action == NovaAction.NONE) return NONE
            val lbl = if (action == NovaAction.GOTO_SCREEN) {
                "Page ${pageIndex + 1}"
            } else {
                action.title
            }
            return NamedAction(
                label = lbl,
                kind = Kind.NOVA_ACTION,
                novaAction = action,
                pageIndex = pageIndex
            )
        }

        fun app(label: String, packageName: String, className: String): NamedAction {
            return NamedAction(
                label = label.replace('$', '_'),
                kind = Kind.APP,
                packageName = packageName,
                className = className
            )
        }

        fun fromIntent(label: String, intent: Intent): NamedAction {
            val safeName = label.ifBlank { "Shortcut" }.replace('$', '_')
            val sanitized = Intent(intent)
            // Nova fh.f.z promotes ACTION_DIAL direct tel intents when launched as shortcuts
            if (sanitized.action == Intent.ACTION_CALL && sanitized.data != null) {
                sanitized.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            return NamedAction(
                label = safeName,
                kind = Kind.INTENT_URI,
                intentUri = sanitized.toUri(Intent.URI_INTENT_SCHEME)
            )
        }

        fun deserialize(raw: String?): NamedAction {
            if (raw.isNullOrBlank()) return NONE
            val idx = raw.indexOf('$')
            if (idx < 0 || idx >= raw.length - 1) {
                val legacy = GestureAction.entries.firstOrNull { it.name == raw }
                if (legacy != null) return fromLegacyGestureAction(legacy)
                val directNova = NovaAction.fromName(raw)
                return if (directNova != null) nova(directNova) else NONE
            }
            val label = raw.substring(0, idx)
            val payload = raw.substring(idx + 1)
            return when {
                payload.startsWith("none:") -> NONE
                payload.startsWith("nova:") -> {
                    val rest = payload.removePrefix("nova:")
                    val colon = rest.indexOf(':')
                    val actionName = if (colon >= 0) rest.substring(0, colon) else rest
                    val pageIdx = if (colon >= 0) rest.substring(colon + 1).toIntOrNull() ?: 0 else 0
                    val action = NovaAction.fromName(actionName) ?: return NONE
                    nova(action, pageIdx).copy(label = label.ifBlank { action.title })
                }
                payload.startsWith("app:") -> {
                    val rest = payload.removePrefix("app:")
                    val slash = rest.indexOf('/')
                    val pkg = if (slash >= 0) rest.substring(0, slash) else rest
                    val cls = if (slash >= 0) rest.substring(slash + 1) else ""
                    if (pkg.isBlank()) NONE else app(label, pkg, cls)
                }
                payload.startsWith("uri:") -> {
                    val uri = payload.removePrefix("uri:")
                    if (uri.isBlank()) NONE else NamedAction(label = label, kind = Kind.INTENT_URI, intentUri = uri)
                }
                else -> NONE
            }
        }

        fun fromLegacyGestureAction(action: GestureAction): NamedAction {
            return when (action) {
                GestureAction.NONE -> NONE
                GestureAction.APP_DRAWER -> nova(NovaAction.APP_DRAWER)
                GestureAction.SETTINGS -> nova(NovaAction.NOVA_SETTINGS)
                GestureAction.EXPAND_NOTIFICATIONS -> nova(NovaAction.EXPAND_STATUS_BAR)
                GestureAction.EXPAND_QUICK_SETTINGS -> nova(NovaAction.EXPAND_STATUS_SETTINGS_BAR)
                GestureAction.SEARCH -> nova(NovaAction.APP_SEARCH)
                GestureAction.LOCK_SCREEN -> nova(NovaAction.SCREEN_OFF)
            }
        }
    }
}