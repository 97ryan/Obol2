package app.obol.data.changelog

import android.content.res.AssetManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class ChangelogFile(val releases: List<Release>)

@Serializable
data class Release(
    val version: String,
    val date: String,
    val title: String? = null,
    val changes: List<String>,
)

/**
 * Reads the in-app changelog from assets/changelog.json. To ship an update,
 * add a new object at the top of "releases" — that's all.
 */
class ChangelogRepository(private val assets: AssetManager) {
    suspend fun load(): List<Release> = withContext(Dispatchers.IO) {
        parse(assets.open(FILE).bufferedReader().use { it.readText() })
    }

    companion object {
        const val FILE = "changelog.json"
        private val json = Json { ignoreUnknownKeys = true }

        fun parse(text: String): List<Release> =
            json.decodeFromString(ChangelogFile.serializer(), text).releases
    }
}
