package com.abue.app.data

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONArray

object Storage {
    private const val PREFS_NAME = "abue_prefs"
    private const val KEY_DOCUMENTS = "documents"
    private const val KEY_REMINDERS = "reminders"
    private const val KEY_USER_NAME = "user_name"
    private const val DEFAULT_USER_NAME = "amigo/a"

    private var prefs: SharedPreferences? = null

    fun init(context: Context) {
        if (prefs == null) {
            prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        }
    }

    private fun requirePrefs(context: Context? = null): SharedPreferences? {
        if (prefs == null && context != null) {
            init(context)
        }
        return prefs
    }

    var userName: String
        get() = prefs?.getString(KEY_USER_NAME, DEFAULT_USER_NAME)
            ?.takeIf { it.isNotBlank() }
            ?: DEFAULT_USER_NAME
        set(value) {
            val cleaned = value.trim().ifEmpty { DEFAULT_USER_NAME }
            prefs?.edit()?.putString(KEY_USER_NAME, cleaned)?.apply()
        }

    fun listDocuments(context: Context? = null): List<DocumentInfo> {
        val raw = requirePrefs(context)?.getString(KEY_DOCUMENTS, null) ?: return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    add(DocumentInfo.fromJson(obj))
                }
            }.sortedByDescending { it.createdAt }
        }.getOrDefault(emptyList())
    }

    fun saveDocument(doc: DocumentInfo, context: Context? = null) {
        val sp = requirePrefs(context) ?: return
        val current = listDocuments(context).filterNot { it.id == doc.id }.toMutableList()
        current.add(0, doc)
        val array = JSONArray().apply {
            current.take(30).forEach { put(it.toJson()) }
        }
        sp.edit().putString(KEY_DOCUMENTS, array.toString()).apply()
    }

    fun getDocument(id: String, context: Context? = null): DocumentInfo? =
        listDocuments(context).firstOrNull { it.id == id }

    fun listReminders(context: Context? = null): List<Reminder> {
        val raw = requirePrefs(context)?.getString(KEY_REMINDERS, null) ?: return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    add(Reminder.fromJson(obj))
                }
            }.sortedBy { it.triggerAtMillis }
        }.getOrDefault(emptyList())
    }

    fun saveReminder(reminder: Reminder, context: Context? = null) {
        val sp = requirePrefs(context) ?: return
        val current = listReminders(context).filterNot { it.id == reminder.id }.toMutableList()
        current.add(reminder)
        val array = JSONArray().apply {
            current.sortedBy { it.triggerAtMillis }.forEach { put(it.toJson()) }
        }
        sp.edit().putString(KEY_REMINDERS, array.toString()).apply()
    }

    fun getReminder(id: String, context: Context? = null): Reminder? =
        listReminders(context).firstOrNull { it.id == id }

    fun deleteReminder(id: String, context: Context? = null) {
        val sp = requirePrefs(context) ?: return
        val remaining = listReminders(context).filterNot { it.id == id }
        val array = JSONArray().apply {
            remaining.forEach { put(it.toJson()) }
        }
        sp.edit().putString(KEY_REMINDERS, array.toString()).apply()
    }
}
