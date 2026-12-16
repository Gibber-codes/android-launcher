package codes.gibber.launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** Each test class sits in a file of its own name, so a test is found where its name says (GWS-221, 223 retro). */
class TestFilesTest {
    @Test
    fun eachTestClassIsInAFileOfItsName() {
        val root = File("src/test/java")
        assertTrue("tests run from the module folder", root.isDirectory)
        val misplaced = root.walk().filter { it.extension == "kt" }.flatMap { file ->
            Regex("""^class (\w+)""", RegexOption.MULTILINE).findAll(file.readText())
                .map { it.groupValues[1] }
                .filter { it != file.nameWithoutExtension }
                .map { "$it in ${file.name}" }
        }.toList()
        assertEquals(emptyList<String>(), misplaced)
    }
}
