package edu.mob2.minisocial.model

data class FeedAnchor(val id: String?, val offset: Int, val top: Boolean) {
    fun resolve(ids: List<String>): Pair<Int, Int>? {
        if (ids.isEmpty()) return null
        if (top) return 0 to 0
        val index = ids.indexOfFirst { it == id }
        return if (index >= 0) index to offset else null
    }

    companion object {
        fun capture(ids: List<String>, index: Int, offset: Int, top: Boolean) =
            FeedAnchor(ids.getOrNull(index), offset, top)
    }
}
