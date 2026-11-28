package dev.veyra.desktop

import dev.veyra.desktop.runtime.DesktopNativeRuntime
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class BundledRuntimeArchiveTest {
    @Test
    fun usesTheVerbatimArchiveFromApplicationResourcesWhenPresent() {
        val resources = Files.createTempDirectory("veyra-app-resources")
        try {
            assertNull(DesktopNativeRuntime.bundledArchive(null, "macos-arm64"))
            assertNull(DesktopNativeRuntime.bundledArchive("", "macos-arm64"))
            assertNull(DesktopNativeRuntime.bundledArchive(resources.toString(), "macos-arm64"))

            val archive = Files.createDirectories(resources.resolve("mpv-runtime")).resolve("mpv-natives-macos-arm64.jar")
            Files.write(archive, byteArrayOf(1))
            assertEquals(archive, DesktopNativeRuntime.bundledArchive(resources.toString(), "macos-arm64"))
            // Another target's archive is never borrowed.
            assertNull(DesktopNativeRuntime.bundledArchive(resources.toString(), "macos-x64"))
        } finally {
            Files.walk(resources).use { paths -> paths.sorted(Comparator.reverseOrder()).forEach(Files::delete) }
        }
    }

    @Test
    fun aSymbolicLinkIsNotAcceptedAsTheArchive() {
        val resources = Files.createTempDirectory("veyra-app-resources")
        try {
            val real = Files.write(resources.resolve("elsewhere.jar"), byteArrayOf(1))
            val link = Files.createDirectories(resources.resolve("mpv-runtime")).resolve("mpv-natives-linux-x64.jar")
            val linked = runCatching { Files.createSymbolicLink(link, real) }.isSuccess
            if (linked) assertNull(DesktopNativeRuntime.bundledArchive(resources.toString(), "linux-x64"))
        } finally {
            Files.walk(resources).use { paths -> paths.sorted(Comparator.reverseOrder()).forEach(Files::delete) }
        }
    }
}
