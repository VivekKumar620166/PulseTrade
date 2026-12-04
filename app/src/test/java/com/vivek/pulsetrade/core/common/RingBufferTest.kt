package com.vivek.pulsetrade.core.common

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test

class RingBufferTest {

    @Test
    fun `non-positive capacity throws IllegalArgumentException`() {
        assertThrows(IllegalArgumentException::class.java) {
            RingBuffer<Int>(0)
        }
    }

    @Test
    fun `maintains chronological order within bounded capacity`() {
        val buffer = RingBuffer<Int>(capacity = 3)
        assertNull(buffer.lastOrNull())

        buffer.addAll(listOf(10, 20, 30, 40, 50))

        assertEquals(3, buffer.size)
        assertEquals(listOf(30, 40, 50), buffer.snapshot())
        assertEquals(50, buffer.lastOrNull())

        buffer.clear()
        assertEquals(0, buffer.size)
        assertEquals(emptyList<Int>(), buffer.snapshot())
    }
}
