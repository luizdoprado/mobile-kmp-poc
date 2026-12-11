package com.example.kmp.core.mvi

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

/**
 * MVI store (ADR-0010).
 *
 * - [state]: single immutable source of truth for rendering.
 * - [effects]: one-off events (navigation, host events). Single collector.
 * - [dispatch]: the only input.
 * - [close]: cancels all work. Lifecycle owners (ViewModel, Swift `deinit`) must call it.
 */
public interface Store<S : Any, I : Any, E : Any> {
    public val state: StateFlow<S>
    public val effects: Flow<E>
    public fun dispatch(intent: I)
    public fun close()
}
