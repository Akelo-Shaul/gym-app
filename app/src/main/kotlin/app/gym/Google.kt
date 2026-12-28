package app.gym

import android.content.Context
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import app.gym.data.GoogleToken
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import java.security.MessageDigest
import java.util.UUID

/**
 * The id of the "Web application" client in Google Cloud, which ends in .apps.googleusercontent.com. It is not a secret.
 * While it is empty, the app offers only the email code. Google Cloud also needs an "Android" client with this app's id and signing key.
 */
const val GOOGLE_CLIENT = ""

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
    }
    check(credential is CustomCredential && credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) { "Not a Google account" }
    return GoogleToken(GoogleIdTokenCredential.createFrom(credential.data).idToken, nonce)
}
