package com.vivek.pulsetrade.core.utils.extensions

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

fun <T> Flow<T>.stateInUi(
    scope: CoroutineScope,
    initialValue: T,
    stopTimeoutMs: Long,
): StateFlow<T> = stateIn(
    scope = scope,
    started = SharingStarted.WhileSubscribed(stopTimeoutMs),
    initialValue = initialValue,
)
