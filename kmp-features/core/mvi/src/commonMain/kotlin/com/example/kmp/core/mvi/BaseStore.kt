package com.example.kmp.core.mvi

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Base MVI implementation:
 *
 * `Intent -> process() -> Mutation -> reduce() (pure) -> State`, plus `Effect`s for one-off events.
 *
 * Subclasses implement [reduce] as a pure function and [process] for side effects
 * (use cases, analytics). The store owns its [scope]; [close] cancels everything.
 */
public abstract class BaseStore<S : Any, I : Any, M : Any, E : Any>(
    initialState: S,
    dispatcher: CoroutineDispatcher = Dispatchers.Main.immediate,
) : Store<S, I, E> {

    protected val scope: CoroutineScope = CoroutineScope(SupervisorJob() + dispatcher)

    private val mutableState = MutableStateFlow(initialState)
    final override val state: StateFlow<S> = mutableState.asStateFlow()

    private val effectChannel = Channel<E>(Channel.BUFFERED)
    final override val effects: Flow<E> = effectChannel.receiveAsFlow()

    private val keyedJobs = mutableMapOf<String, Job>()

    protected val currentState: S get() = mutableState.value

    /** Pure reducer: no side effects, no coroutines. */
    protected abstract fun reduce(state: S, mutation: M): S

    /** Handles an intent: call use cases, [mutate] state, [emitEffect]. */
    protected abstract suspend fun process(intent: I)

    final override fun dispatch(intent: I) {
        scope.launch { process(intent) }
    }

    protected fun mutate(mutation: M) {
        mutableState.update { reduce(it, mutation) }
    }

    protected suspend fun emitEffect(effect: E) {
        effectChannel.send(effect)
    }

    /** Starts [block], cancelling a previous job started with the same [key] (search, paging). */
    protected fun launchLatest(key: String, block: suspend CoroutineScope.() -> Unit): Job {
        keyedJobs[key]?.cancel()
        return scope.launch(block = block).also { keyedJobs[key] = it }
    }

    /** True while a job started with [key] is running. */
    protected fun isRunning(key: String): Boolean = keyedJobs[key]?.isActive == true

    override fun close() {
        scope.cancel()
        effectChannel.close()
    }
}
