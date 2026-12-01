package com.angon.kakei

import android.content.Context
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.MetadataChanges
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate

fun Entry.fields(): Map<String, Any?> = mapOf("title" to title, "category" to category,
    "yen" to yen, "kind" to kind.name, "scheduled" to scheduled.toString(),
    "actual" to actual?.toString(), "include" to include)
private fun decode(id: String, data: Map<String, Any?>) = Entry(id, data["title"] as String,
    data["category"] as String, (data["yen"] as Number).toLong(), Kind.valueOf(data["kind"] as String),
    LocalDate.parse(data["scheduled"] as String), (data["actual"] as? String)?.let(LocalDate::parse), data["include"] == true)

class CloudStore(db: FirebaseFirestore, uid: String) {
    private val entries = db.collection("users").document(uid).collection("entries")
    fun watch(update: (List<Entry>, String) -> Unit, error: (String) -> Unit): ListenerRegistration =
        entries.addSnapshotListener(MetadataChanges.INCLUDE) { snap, ex ->
            if (ex != null) error(ex.localizedMessage ?: "Sync failed")
            if (snap != null) runCatching {
                update(snap.documents.map { decode(it.id, it.data.orEmpty()) }, when {
                    snap.metadata.hasPendingWrites() -> "Changes waiting to sync"
                    snap.metadata.isFromCache -> "Showing cached entries"
                    else -> "Synced"
                })
            }.onFailure { error("An entry could not be read.") }
        }
    fun add(entry: Entry) = entries.document(entry.id).set(entry.fields())
    fun complete(entry: Entry, date: LocalDate) = entries.document(entry.id).update("actual", date.toString())
    fun delete(entry: Entry) = entries.document(entry.id).delete()
}
class LocalStore(context: Context, private val sample: Boolean) {
    private val prefs = context.getSharedPreferences(if (sample) "local_sample_book" else "local_personal_book", Context.MODE_PRIVATE)
    fun load(): List<Entry> {
        val raw = prefs.getString("entries", null) ?: return (if (sample) samples(LocalDate.now()) else emptyList()).also(::save)
        val array = JSONArray(raw)
        return (0 until array.length()).map {
            val obj = array.getJSONObject(it)
            decode(obj.getString("id"), obj.keys().asSequence().associateWith { key -> obj.opt(key).takeUnless { v -> v == JSONObject.NULL } })
        }
    }
    fun save(rows: List<Entry>) {
        val array = JSONArray()
        rows.forEach { array.put(JSONObject(it.fields()).put("id", it.id)) }
        prefs.edit().putString("entries", array.toString()).apply()
    }
}

