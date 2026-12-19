package com.expensetracker.app.data.backup

import java.io.FilterInputStream
import java.io.FilterOutputStream
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream

internal class CountingOutputStream(private val delegate: OutputStream) : FilterOutputStream(delegate) {
    var count: Long = 0L
        private set

    override fun write(b: Int) {
        delegate.write(b)
        count++
    }

    override fun write(b: ByteArray, off: Int, len: Int) {
        if (len <= 0) return
        delegate.write(b, off, len)
        count += len.toLong()
    }

    override fun flush() = delegate.flush()
}

internal class LimitedInputStream(
    source: InputStream,
    private val maxBytes: Long,
) : FilterInputStream(source) {
    private var readBytes: Long = 0L

    private fun increase(n: Int) {
        if (n <= 0) return
        readBytes += n.toLong()
        if (readBytes > maxBytes) throw IOException("Backup file is too large (limit ${maxBytes / (1024 * 1024)} MB)")
    }

    override fun read(): Int {
        val value = super.read()
        if (value != -1) increase(1)
        return value
    }

    override fun read(b: ByteArray, off: Int, len: Int): Int {
        val n = super.read(b, off, len)
        if (n > 0) increase(n)
        return n
    }
}

internal class TeeInputStream(
    source: InputStream,
    private val sink: OutputStream,
) : FilterInputStream(source) {

    override fun read(): Int {
        val value = super.read()
        if (value != -1) sink.write(value)
        return value
    }

    override fun read(b: ByteArray, off: Int, len: Int): Int {
        val n = super.read(b, off, len)
        if (n > 0) sink.write(b, off, n)
        return n
    }
}
