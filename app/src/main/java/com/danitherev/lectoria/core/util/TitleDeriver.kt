package com.danitherev.lectoria.core.util

/**
 * Derives a display title from a file name by stripping the extension.
 * Returns "Untitled" for empty, blank, or hyphen-only names.
 */
object TitleDeriver {

    /**
     * Derives a title from a file name.
     *
     * @param fileName The file name (may include extension).
     * @return The title without extension, or "Untitled" if the name is
     *         empty, blank, or exactly "-".
     */
    fun derive(fileName: String): String {
        val name = fileName.trim()
        if (name.isBlank() || name == "-") return "Untitled"
        return name.substringBeforeLast('.', name)
    }
}