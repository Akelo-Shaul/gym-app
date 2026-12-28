package app.gym

import android.content.Context
import java.io.File
import java.io.FileNotFoundException
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/**
 * The files of the 3D exercises. Those of the free plans come with the app, the others are downloaded once and kept.
 * All of this blocks, so call it away from the main thread.
 */
class ExerciseFiles(private val context: Context) {
    private val folder = File(context.filesDir, "exercises")

    /** [path] is a place in the data folder of the library, such as `clips/push-up-male.bin`. */
    fun read(path: String): ByteArray {
        try {
            return context.assets.open("data/$path").use { it.readBytes() }
        } catch (_: FileNotFoundException) {
            // Not built in
        }
        val file = File(folder, path)
        if (!file.exists()) download(path, file)
        return file.readBytes()
    }

    fun downloadedBytes(): Long = folder.walk().filter { it.isFile }.sumOf { it.length() }

    fun clear() {
        folder.deleteRecursively()
    }

    private fun download(path: String, file: File) {
        val connection = URL("$SOURCE/$path").openConnection() as HttpURLConnection
        connection.connectTimeout = 15_000
        connection.readTimeout = 30_000
        try {
            if (connection.responseCode != HttpURLConnection.HTTP_OK) throw IOException("$path: ${connection.responseCode}")
            file.parentFile!!.mkdirs()
            // Under its real name only when it is complete, so that a lost connection never leaves half a file.
            val part = File(file.path + ".part")
            connection.inputStream.use { from -> part.outputStream().use { from.copyTo(it) } }
            if (!part.renameTo(file)) throw IOException("Can't store $path")
        } finally {
            connection.disconnect()
        }
    }

    private companion object {
        /**
         * One fixed version of the library, on GitHub. This is for test versions only: before the launch, run the workflow
         * "Upload the 3D exercises", which copies it to our own Cloudflare R2 storage and prints the address to put here.
         */
        const val SOURCE = "https://raw.githubusercontent.com/cihataykas/talktofit-3d-exercises/bb23e63eb1ffb52d192842584e12abadb783ffe4/data"
    }
}
