package com.vivek.pulsetrade.core.common

class RingBuffer<T>(val capacity: Int) {
    init {
        require(capacity > 0) { "RingBuffer capacity must be positive, was $capacity" }
    }

    @Suppress("UNCHECKED_CAST")
    private val storage: Array<Any?> = arrayOfNulls(capacity)
    private var head: Int = 0
    private var count: Int = 0

    val size: Int get() = count

    fun add(item: T) {
        val tail = (head + count) % capacity
        storage[tail] = item
        if (count == capacity) {
            head = (head + 1) % capacity
        } else {
            count++
        }
    }

    fun addAll(items: Iterable<T>) {
        for (item in items) {
            add(item)
        }
    }

    fun lastOrNull(): T? {
        if (count == 0) return null
        val lastIdx = (head + count - 1) % capacity
        @Suppress("UNCHECKED_CAST")
        return storage[lastIdx] as T
    }

    fun snapshot(): List<T> {
        if (count == 0) return emptyList()
        val result = ArrayList<T>(count)
        for (i in 0 until count) {
            @Suppress("UNCHECKED_CAST")
            result.add(storage[(head + i) % capacity] as T)
        }
        return result
    }

    fun clear() {
        storage.fill(null)
        head = 0
        count = 0
    }
}
