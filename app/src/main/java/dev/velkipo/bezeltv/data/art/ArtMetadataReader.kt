package dev.velkipo.bezeltv.data.art

import java.io.EOFException
import java.io.InputStream
import java.nio.charset.StandardCharsets

/**
 * Lightweight bounded stream inspector for detecting lossless PNG / WebP Lossless (`VP8L`)
 * images and BezelTV `preoptimized` metadata (`XMP ` / `EXIF` in WebP, `tEXt` / `iTXt` in PNG).
 */
object ArtMetadataReader {

    enum class LosslessContainer {
        NONE,
        PNG,
        WEBP_LOSSLESS
    }

    data class Inspection(
        val container: LosslessContainer,
        val hasPreoptimizedMarker: Boolean
    ) {
        val isPreoptimizedLossless: Boolean
            get() = container != LosslessContainer.NONE && hasPreoptimizedMarker
    }

    private const val MAX_METADATA_CHUNK_BYTES = 256 * 1024
    private const val MAX_CHUNKS_SCANNED = 64

    private val PNG_SIGNATURE = byteArrayOf(
        0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A
    )

    fun inspect(input: InputStream): Inspection {
        val header = ByteArray(12)
        if (!readExact(input, header, 0, 12)) {
            return Inspection(LosslessContainer.NONE, false)
        }
        return when {
            isPngSignature(header) -> inspectPng(input, header)
            isRiffWebpSignature(header) -> inspectWebp(input)
            else -> Inspection(LosslessContainer.NONE, false)
        }
    }

    private fun inspectPng(input: InputStream, header12: ByteArray): Inspection {
        // PNG signature is 8 bytes; bytes 8..11 of header12 are the big-endian length of the 1st chunk.
        var nextLen = readIntBe(header12, 8)
        val typeBuf = ByteArray(4)
        val nextLenBuf = ByteArray(4)
        var marked = false
        var chunks = 0

        while (chunks < MAX_CHUNKS_SCANNED) {
            chunks++
            if (nextLen < 0) break
            if (!readExact(input, typeBuf, 0, 4)) break
            val chunkType = String(typeBuf, StandardCharsets.US_ASCII)

            if (chunkType == "tEXt" || chunkType == "iTXt") {
                if (nextLen <= MAX_METADATA_CHUNK_BYTES) {
                    val data = ByteArray(nextLen)
                    if (!readExact(input, data, 0, nextLen)) break
                    if (containsPreoptimizedMarker(data)) {
                        marked = true
                    }
                    // Skip 4-byte CRC
                    if (!skipExact(input, 4L)) break
                } else {
                    if (!skipExact(input, nextLen.toLong() + 4L)) break
                }
            } else {
                // Skip chunk payload + 4-byte CRC
                if (!skipExact(input, nextLen.toLong() + 4L)) break
            }

            if (chunkType == "IEND" || (marked && chunkType == "IDAT")) {
                break
            }
            if (!readExact(input, nextLenBuf, 0, 4)) break
            nextLen = readIntBe(nextLenBuf, 0)
        }

        return Inspection(LosslessContainer.PNG, marked)
    }

    private fun inspectWebp(input: InputStream): Inspection {
        val chunkHeader = ByteArray(8)
        var isLossless = false
        var marked = false
        var chunks = 0

        while (chunks < MAX_CHUNKS_SCANNED) {
            chunks++
            if (!readExact(input, chunkHeader, 0, 8)) break
            val fourCc = String(chunkHeader, 0, 4, StandardCharsets.US_ASCII)
            val chunkSize = readIntLe(chunkHeader, 4).toLong() and 0xFFFFFFFFL
            // RIFF chunks are padded to an even number of bytes.
            val paddedSize = chunkSize + (chunkSize and 1L)

            when (fourCc) {
                "VP8L" -> {
                    isLossless = true
                    if (!skipExact(input, paddedSize)) break
                }
                "VP8 " -> {
                    // Lossy WebP bitstream: cannot be treated as lossless.
                    return Inspection(LosslessContainer.NONE, false)
                }
                "XMP ", "EXIF" -> {
                    if (chunkSize <= MAX_METADATA_CHUNK_BYTES) {
                        val sizeInt = chunkSize.toInt()
                        val data = ByteArray(sizeInt)
                        if (!readExact(input, data, 0, sizeInt)) break
                        if (containsPreoptimizedMarker(data)) {
                            marked = true
                        }
                        if ((chunkSize and 1L) == 1L && !skipExact(input, 1L)) break
                    } else {
                        if (!skipExact(input, paddedSize)) break
                    }
                }
                else -> {
                    if (!skipExact(input, paddedSize)) break
                }
            }
        }

        val container = if (isLossless) LosslessContainer.WEBP_LOSSLESS else LosslessContainer.NONE
        return Inspection(container, marked)
    }

    internal fun containsPreoptimizedMarker(payload: ByteArray): Boolean {
        if (payload.isEmpty()) return false
        val text = String(payload, StandardCharsets.UTF_8)
        return text.contains("bezeltv:preoptimized=\"true\"", ignoreCase = true) ||
            text.contains("bezeltv:preoptimized='true'", ignoreCase = true) ||
            text.contains("bezeltv:preoptimized=true", ignoreCase = true) ||
            text.contains("bezeltv:preoptimized\u0000true", ignoreCase = true)
    }

    private fun isPngSignature(header: ByteArray): Boolean {
        for (i in PNG_SIGNATURE.indices) {
            if (header[i] != PNG_SIGNATURE[i]) return false
        }
        return true
    }

    private fun isRiffWebpSignature(header: ByteArray): Boolean {
        return header[0] == 'R'.code.toByte() &&
            header[1] == 'I'.code.toByte() &&
            header[2] == 'F'.code.toByte() &&
            header[3] == 'F'.code.toByte() &&
            header[8] == 'W'.code.toByte() &&
            header[9] == 'E'.code.toByte() &&
            header[10] == 'B'.code.toByte() &&
            header[11] == 'P'.code.toByte()
    }

    private fun readIntBe(buf: ByteArray, offset: Int): Int =
        ((buf[offset].toInt() and 0xff) shl 24) or
            ((buf[offset + 1].toInt() and 0xff) shl 16) or
            ((buf[offset + 2].toInt() and 0xff) shl 8) or
            (buf[offset + 3].toInt() and 0xff)

    private fun readIntLe(buf: ByteArray, offset: Int): Int =
        (buf[offset].toInt() and 0xff) or
            ((buf[offset + 1].toInt() and 0xff) shl 8) or
            ((buf[offset + 2].toInt() and 0xff) shl 16) or
            ((buf[offset + 3].toInt() and 0xff) shl 24)

    private fun readExact(input: InputStream, buf: ByteArray, offset: Int, len: Int): Boolean {
        var total = 0
        while (total < len) {
            val read = input.read(buf, offset + total, len - total)
            if (read <= 0) return false
            total += read
        }
        return true
    }

    private fun skipExact(input: InputStream, bytes: Long): Boolean {
        var remaining = bytes
        val scratch = ByteArray(4096)
        while (remaining > 0L) {
            val skipped = input.skip(remaining)
            if (skipped > 0L) {
                remaining -= skipped
            } else {
                val toRead = minOf(remaining, scratch.size.toLong()).toInt()
                val read = input.read(scratch, 0, toRead)
                if (read <= 0) return false
                remaining -= read.toLong()
            }
        }
        return true
    }
}
