package app.gym

import android.content.Context
import android.util.Log
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import app.gym.data.GoogleToken
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import java.security.MessageDigest
import java.util.UUID

/**
 * The id of the "Web application" client in Google Cloud, which ends in .apps.googleusercontent.com. It is not a secret.
 * Google Cloud also needs an "Android" client with this app's id and signing key, and a new one when either changes.
 */
const val GOOGLE_CLIENT = "1045530722386-q4o3n8lmcji68ajn73an36m40b1gk5l0.apps.googleusercontent.com"

/** Null if the user closed the window of Google. [activity] has to be one, because the window opens on top of it. */
suspend fun askGoogle(activity: Context): GoogleToken? {
    // Google signs the hash and Supabase checks it against the nonce, so that a stolen answer can't be used again.
    val nonce = UUID.randomUUID().toString()
    val hash = MessageDigest.getInstance("SHA-256").digest(nonce.toByteArray()).joinToString("") { "%02x".format(it) }
    val option = GetSignInWithGoogleOption.Builder(GOOGLE_CLIENT).setNonce(hash).build()
    val credential = try {
        CredentialManager.create(activity).getCredential(activity, GetCredentialRequest.Builder().addCredentialOption(option).build()).credential
    } catch (_: GetCredentialCancellationException) {
        return null
    } catch (error: GetCredentialException) {
        // The type and the text of Google say what is wrong with the setup. They hold nothing about the user.
        Log.w("Google", "${error.type}: ${error.message}")
        throw error
    }
    check(credential is CustomCredential && credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) { "Not a Google account" }
    return GoogleToken(GoogleIdTokenCredential.createFrom(credential.data).idToken, nonce)
}
