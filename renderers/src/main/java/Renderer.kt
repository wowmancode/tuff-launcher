package dev.tuff.renderers

import java.io.File

interface Renderer {
    fun library(root: File): String
    fun environment(root: File): Map<String, String>
}

object MobileGlues : Renderer {
    override fun library(root: File) = "$root/libmobileglues.so"
    override fun environment(root: File) = mapOf(
        "AMETHYST_RENDERER" to "opengles_mobileglues",
        "LIBGL_ES" to "3", "FORCE_VSYNC" to "true",
        "MG_DIR_PATH" to File(root, "mg").apply { mkdirs() }.path,
        "POJAVEXEC_EGL" to library(root)
    )
}
