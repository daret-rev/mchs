package com.dar.daret_rev.ui.screens

import java.io.BufferedReader
import java.io.InputStreamReader
import javax.imageio.ImageIO
import kotlin.test.Test
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class HelpResourcesTest {
    @Test
    fun `all help images referenced by guide are packaged`() {
        val guideStream = javaClass.getResourceAsStream("/help/README.md")
        assertNotNull(guideStream, "User guide is missing from application resources")
        val guide = guideStream.use {
            BufferedReader(InputStreamReader(it, Charsets.UTF_8)).readText()
        }
        val imagePaths = Regex("""!\[[^]]*]\(([^)]+)\)""")
            .findAll(guide)
            .map { "/help/${it.groupValues[1].removePrefix("./")}" }
            .toList()

        assertTrue(imagePaths.isNotEmpty(), "Guide does not reference any screenshots")
        imagePaths.forEach { path ->
            val imageStream = javaClass.getResourceAsStream(path)
            assertNotNull(imageStream, "Help screenshot is missing: $path")
            imageStream.use { assertNotNull(ImageIO.read(it), "Invalid help screenshot: $path") }
        }
    }
}
