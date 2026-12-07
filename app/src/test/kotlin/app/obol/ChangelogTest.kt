package app.obol

import app.obol.data.changelog.ChangelogRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.time.LocalDate

/** Guards the hand-edited changelog so a typo can't crash the What's New screen. */
class ChangelogTest {

    private val file = sequenceOf("src/main/assets/changelog.json", "app/src/main/assets/changelog.json")
        .map(::File).first { it.exists() }

    @Test fun `bundled changelog parses and is well formed`() {
        val releases = ChangelogRepository.parse(file.readText())
        assertTrue("changelog must not be empty", releases.isNotEmpty())
        releases.forEach { r ->
            LocalDate.parse(r.date) // must be ISO-8601
            assertTrue("${r.version} has no changes", r.changes.isNotEmpty())
        }
        assertEquals("versions must be unique", releases.size, releases.map { it.version }.toSet().size)
    }

    @Test fun `newest release matches the app version`() {
        val newest = ChangelogRepository.parse(file.readText()).first()
        assertEquals(BuildConfig.VERSION_NAME.removeSuffix("-debug"), newest.version)
    }

    @Test fun `unknown keys are ignored for forward compatibility`() {
        val releases = ChangelogRepository.parse(
            """{"releases":[{"version":"9.9.9","date":"2030-01-01","changes":["x"],"emoji":"🎉"}]}""",
        )
        assertEquals("9.9.9", releases.single().version)
    }
}
