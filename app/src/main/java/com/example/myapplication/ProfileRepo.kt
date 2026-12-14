package com.example.myapplication


import android.content.Context
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

data class UserProfile(
    val name: String = "",
    val usage: String = "" // "company" او "myself"
)

object ProfileRepo {
    private val db = FirebaseFirestore.getInstance()

    fun save(
        profile: UserProfile,
        onDone: () -> Unit,
        onError: (String) -> Unit,
        context: Context? = null
    ) {
        val uid = FirebaseAuth.getInstance().currentUser?.uid
        if (uid == null) {
            onError(
                context?.let { Lang.str(it, R.string.rs_error_no_users) }
                    ?: "There isn't any users enrolled"
            )
            return
        }
        db.collection("users").document(uid)
            .set(profile)
            .addOnSuccessListener { onDone() }
            .addOnFailureListener {
                onError(it.message ?: context?.let { c -> Lang.str(c, R.string.rs_error_generic) } ?: "Error happened")
            }
    }

    fun load(
        onResult: (UserProfile?) -> Unit,
        onError: (String) -> Unit,
        context: Context? = null
    ) {
        val uid = FirebaseAuth.getInstance().currentUser?.uid
        if (uid == null) {
            onResult(null)
            return
        }
        db.collection("users").document(uid).get()
            .addOnSuccessListener { onResult(it.toObject(UserProfile::class.java)) }
            .addOnFailureListener {
                onError(it.message ?: context?.let { c -> Lang.str(c, R.string.rs_error_generic) } ?: "Error happened")
            }
    }
}
