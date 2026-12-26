package foundation.prayerpartner.app.data

import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.io.IOException

/** One saved file. A write that is cut short, by a flat battery for example, leaves the last good one in place. */
class JsonFile(private val file: File) {
    private val next = File(file.path + ".new")

    @Synchronized fun read(): JSONObject? = runCatching { JSONObject(file.readText()) }.getOrNull()

    @Synchronized fun write(value: JSONObject?) {
        if (value == null) {
            file.delete()
            return
        }
        try {
            FileOutputStream(next).use { it.write(value.toString().toByteArray()); it.fd.sync() }
            next.renameTo(file)
        } catch (_: IOException) {
            next.delete() // the phone is full: what was saved before is still there
        }
    }
}
