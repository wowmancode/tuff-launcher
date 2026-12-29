package dev.tuff.lwjgl

import java.io.File

interface Bindings {
    fun arguments(root: File, nativeDir: String, renderer: String, width: Int, height: Int): List<String>
}

object Lwjgl333 : Bindings {
    override fun arguments(root: File, nativeDir: String, renderer: String, width: Int, height: Int) =
        listOf("-Djava.library.path=$nativeDir:$root:$root/jdk/lib:$root/jdk/lib/server",
            "-Dorg.lwjgl.librarypath=$root:$nativeDir",
            "-Dorg.lwjgl.opengl.libname=$renderer",
            "-Dglfwstub.windowWidth=$width", "-Dglfwstub.windowHeight=$height",
            "-cp", "$root/triangle.jar:$root/core.jar:$root/gl.jar")
}
