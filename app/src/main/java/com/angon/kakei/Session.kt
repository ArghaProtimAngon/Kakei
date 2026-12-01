package com.angon.kakei

import android.app.Application
import androidx.compose.runtime.*
import androidx.lifecycle.AndroidViewModel
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.android.gms.tasks.Task
import java.time.LocalDate

class Session(app: Application) : AndroidViewModel(app) {
    private val auth = FirebaseApp.getApps(app).firstOrNull()?.let { FirebaseAuth.getInstance(it) }
    val configured = auth != null
    private val demo = LocalStore(app, true)
    private val personal = LocalStore(app, false)
    private var cloud: CloudStore? = null
    private var listener: ListenerRegistration? = null
    var account by mutableStateOf<String?>(null); private set
    var label by mutableStateOf(""); private set
    var rows by mutableStateOf(emptyList<Entry>()); private set
    var sync by mutableStateOf(""); private set
    var message by mutableStateOf("")
    var busy by mutableStateOf(false); private set
    private val observer = FirebaseAuth.AuthStateListener { service ->
        val user = service.currentUser
        if (user != null && user.uid != account) {
            clear()
            val uid = user.uid
            account = uid
            label = user.email ?: "My account"
            sync = "Loading entries…"
            cloud = CloudStore(FirebaseFirestore.getInstance(), uid)
            listener = cloud?.watch({ entries, status -> if (account == uid) { rows = entries; sync = status } },
                { if (account == uid) { rows = emptyList(); sync = "Sync unavailable"; message = it } })
        } else if (user == null && cloud != null) clear()
    }
    init { auth?.addAuthStateListener(observer) }
    fun signIn(email: String, password: String, create: Boolean) {
        val service = auth ?: return
        busy = true
        val task = if (create) service.createUserWithEmailAndPassword(email.trim(), password)
            else service.signInWithEmailAndPassword(email.trim(), password)
        task.addOnCompleteListener { busy = false; message = it.exception?.localizedMessage.orEmpty() }
    }
    fun enterPersonal() { clear(); rows = personal.load(); account = "local"; label = "My personal ledger"; sync = "Saved on this device" }
    fun enterDemo() { clear(); rows = demo.load(); account = "demo"; label = "Sample ledger"; sync = "Saved on this device" }
    private fun clear() { listener?.remove(); listener = null; cloud = null; account = null; rows = emptyList(); message = "" }
    fun leave() { clear(); auth?.signOut() }
    private fun persist(local: () -> List<Entry>, remote: (CloudStore) -> Task<Void>) {
        val uid = account ?: return
        val store = cloud
        if (store == null) { rows = local(); (if (uid == "demo") demo else personal).save(rows) }
        else remote(store).addOnFailureListener { if (account == uid) message = it.localizedMessage ?: "Could not save." }
    }
    fun add(e: Entry) = persist({ rows + e }, { it.add(e) })
    fun finish(e: Entry, day: LocalDate) = persist({ rows.map { if (it.id == e.id && it.actual == null) it.complete(day) else it } }, { it.complete(e, day) })
    fun remove(e: Entry) = persist({ rows.filterNot { it.id == e.id } }, { it.delete(e) })
    override fun onCleared() { listener?.remove(); auth?.removeAuthStateListener(observer) }
}

