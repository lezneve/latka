package app.universal.patch.manager.patcher.util

import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * Drops the translations of a compiled resource table (resources.arsc) for languages the user
 * does not read. Default resources and every region of a kept language stay.
 *
 * Locale type chunks are removed, and the strings only they used are pointed at one empty
 * string. String indices do not move, so no reference has to be rewritten.
 */
internal object ArscLocaleStripper {
    private const val STRING_POOL = 0x0001
    private const val TABLE = 0x0002
    private const val PACKAGE = 0x0200
    private const val TYPE = 0x0201
    private const val UTF8_FLAG = 0x100
    private const val SORTED_FLAG = 0x1
    private const val VALUE_STRING = 0x03

    /** Returns the smaller table, or null when there is nothing to drop. */
    fun strip(table: ByteArray, languages: Set<String>): ByteArray? {
        val data = ByteBuffer.wrap(table).order(ByteOrder.LITTLE_ENDIAN)
        require(data.u16(0) == TABLE && data.getInt(4) == table.size) { "Not a resource table" }
        val keep = languages.mapTo(HashSet()) { normalize(it) }

        val poolStart = data.u16(2)
        require(data.u16(poolStart) == STRING_POOL) { "Resource table has no string pool" }
        val poolSize = data.getInt(poolStart + 4)

        val usedByKept = BitSetOf()
        val usedByDropped = BitSetOf()
        val packages = ArrayList<Piece>()
        var dropped = false

        var offset = poolStart + poolSize
        while (offset < table.size) {
            val size = data.chunkSize(offset, table.size)
            if (data.u16(offset) != PACKAGE) {
                packages.add(Piece(offset, size, null))
            } else {
                val header = data.u16(offset + 2)
                val children = ArrayList<IntRange>()
                var child = offset + header
                while (child < offset + size) {
                    val childSize = data.chunkSize(child, offset + size)
                    var retain = true
                    if (data.u16(child) == TYPE) {
                        val language = data.language(child)
                        retain = language.isEmpty() || normalize(language) in keep
                        data.collectStrings(child, if (retain) usedByKept else usedByDropped)
                        if (!retain) dropped = true
                    }
                    if (retain) children.add(child until child + childSize)
                    child += childSize
                }
                packages.add(Piece(offset, header + children.sumOf { it.count() }, children))
            }
            offset += size
        }
        if (!dropped) return null

        val pool = rebuildPool(data, poolStart) { it in usedByDropped && it !in usedByKept }
        val total = poolStart + pool.size + packages.sumOf { it.size }
        val result = ByteBuffer.allocate(total).order(ByteOrder.LITTLE_ENDIAN)
        result.put(table, 0, poolStart)
        result.putInt(4, total)
        result.put(pool)
        for (piece in packages) {
            val start = result.position()
            val children = piece.children
            if (children == null) {
                result.put(table, piece.offset, piece.size)
                continue
            }
            val header = data.u16(piece.offset + 2)
            result.put(table, piece.offset, header)
            result.putInt(start + 4, piece.size)
            children.forEach { result.put(table, it.first, it.count()) }
        }
        return result.array()
    }

    /** Android keeps the pre-1989 codes for Hebrew, Indonesian and Yiddish. */
    private fun normalize(language: String) = when (val code = language.lowercase()) {
        "he" -> "iw"
        "id" -> "in"
        "yi" -> "ji"
        "fil" -> "tl"
        else -> code
    }

    private class Piece(val offset: Int, val size: Int, val children: List<IntRange>?)

    private class BitSetOf {
        private val bits = java.util.BitSet()
        fun add(index: Int) { if (index >= 0) bits.set(index) }
        operator fun contains(index: Int) = bits.get(index)
    }

    private fun ByteBuffer.u8(offset: Int) = get(offset).toInt() and 0xff
    private fun ByteBuffer.u16(offset: Int) = getShort(offset).toInt() and 0xffff

    private fun ByteBuffer.chunkSize(offset: Int, end: Int): Int {
        val size = getInt(offset + 4)
        require(size >= 8 && size <= end - offset) { "Corrupt resource chunk at $offset" }
        return size
    }

    /** The language of a type chunk's configuration; empty for the default configuration. */
    private fun ByteBuffer.language(chunk: Int): String {
        val config = chunk + 20
        if (getInt(config) < 12) return ""
        val first = u8(config + 8)
        val second = u8(config + 9)
        if (first == 0 && second == 0) return ""
        if (first and 0x80 == 0) return "${first.toChar()}${second.toChar()}"
        // Three-letter codes are packed into the two bytes, five bits a letter.
        val letters = intArrayOf(
            second and 0x1f,
            (second and 0xe0 shr 5) + (first and 0x03 shl 3),
            first and 0x7c shr 2
        )
        return String(CharArray(3) { 'a' + letters[it] })
    }

    private fun ByteBuffer.collectStrings(chunk: Int, into: BitSetOf) {
        val header = u16(chunk + 2)
        val flags = u8(chunk + 9)
        val count = getInt(chunk + 12)
        val entries = chunk + getInt(chunk + 16)
        for (i in 0 until count) {
            val relative = when {
                flags and 0x01 != 0 -> u16(chunk + header + 4 * i + 2) * 4 // sparse
                flags and 0x02 != 0 -> u16(chunk + header + 2 * i).let { if (it == 0xffff) -1 else it * 4 }
                else -> getInt(chunk + header + 4 * i)
            }
            if (relative == -1) continue
            val entry = entries + relative
            val entryFlags = u16(entry + 2)
            when {
                entryFlags and 0x08 != 0 -> // compact: the type is in the flags, the data follows
                    if (entryFlags shr 8 == VALUE_STRING) into.add(getInt(entry + 4))
                entryFlags and 0x01 != 0 -> { // bag
                    var value = entry + u16(entry)
                    repeat(getInt(entry + 12)) {
                        if (u8(value + 7) == VALUE_STRING) into.add(getInt(value + 8))
                        value += 4 + u16(value + 4)
                    }
                }
                else -> {
                    val value = entry + u16(entry)
                    if (u8(value + 3) == VALUE_STRING) into.add(getInt(value + 4))
                }
            }
        }
    }

    /** Length in bytes of the encoded string at [offset], with its length prefix and terminator. */
    private fun ByteBuffer.stringBytes(offset: Int, utf8: Boolean): Int {
        var at = offset
        if (utf8) {
            at += if (u8(at) and 0x80 != 0) 2 else 1 // UTF-16 length
            var length = u8(at++)
            if (length and 0x80 != 0) length = (length and 0x7f shl 8) or u8(at++)
            return at + length + 1 - offset
        }
        var length = u16(at)
        at += 2
        if (length and 0x8000 != 0) {
            length = (length and 0x7fff shl 16) or u16(at)
            at += 2
        }
        return at + length * 2 + 2 - offset
    }

    private fun rebuildPool(data: ByteBuffer, pool: Int, unused: (Int) -> Boolean): ByteArray {
        val header = data.u16(pool + 2)
        val size = data.getInt(pool + 4)
        val count = data.getInt(pool + 8)
        val styleCount = data.getInt(pool + 12)
        val flags = data.getInt(pool + 16)
        val stringsStart = data.getInt(pool + 20)
        val stylesStart = data.getInt(pool + 24)
        val utf8 = flags and UTF8_FLAG != 0
        val source = data.array()

        val strings = java.io.ByteArrayOutputStream(size)
        val moved = HashMap<Int, Int>()
        var empty = -1
        val offsets = IntArray(count) { index ->
            // Styled strings keep their text: their spans point into it.
            if (index >= styleCount && unused(index)) {
                if (empty < 0) {
                    empty = strings.size()
                    strings.write(ByteArray(if (utf8) 3 else 4))
                }
                empty
            } else {
                val old = data.getInt(pool + header + 4 * index)
                moved.getOrPut(old) {
                    val from = pool + stringsStart + old
                    strings.size().also { strings.write(source, from, data.stringBytes(from, utf8)) }
                }
            }
        }
        while (strings.size() % 4 != 0) strings.write(0)

        val tables = (count + styleCount) * 4
        val styleBytes = if (styleCount > 0) size - stylesStart else 0
        val newStringsStart = header + tables
        val newSize = newStringsStart + strings.size() + styleBytes
        val result = ByteBuffer.allocate(newSize).order(ByteOrder.LITTLE_ENDIAN)
        result.put(source, pool, header)
        result.putInt(4, newSize)
        // Emptied strings break the sort order a sorted pool promises.
        result.putInt(16, flags and SORTED_FLAG.inv())
        result.putInt(20, newStringsStart)
        result.putInt(24, if (styleCount > 0) newStringsStart + strings.size() else 0)
        offsets.forEach { result.putInt(it) }
        for (i in 0 until styleCount) result.putInt(data.getInt(pool + header + 4 * (count + i)))
        result.put(strings.toByteArray())
        if (styleCount > 0) result.put(source, pool + stylesStart, styleBytes)
        return result.array()
    }
}
