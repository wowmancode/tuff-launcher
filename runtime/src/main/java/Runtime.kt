package dev.tuff.runtime

import java.io.File

interface Runtime {
    fun install(base: File, report: (String) -> Unit): File
    fun libraries(root: File): List<String>
}

object AndroidJdk21 : Runtime {
    override fun install(base: File, report: (String) -> Unit): File = Ports.install(base, report)
    override fun libraries(root: File) =
        listOf("jli", "server/libjvm", "verify", "java", "jimage", "zip", "net", "nio")
            .map { if ('/' in it) "$root/jdk/lib/$it.so" else "$root/jdk/lib/lib$it.so" }
}
