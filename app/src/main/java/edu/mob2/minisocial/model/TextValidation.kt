package edu.mob2.minisocial.model

enum class TextField(val limit: Int) {
    NAME(60), BIO(300), POST(2000), MESSAGE(1000);

    fun clean(raw: String): String = raw.trim()

    fun error(raw: String): String? {
        val text = clean(raw)
        return when {
            this != BIO && text.isBlank() -> "This field is required."
            this == NAME && text.any { it == '\n' || it == '\r' } -> "Use a single line."
            text.length > limit -> "Use at most $limit characters."
            else -> null
        }
    }
}
