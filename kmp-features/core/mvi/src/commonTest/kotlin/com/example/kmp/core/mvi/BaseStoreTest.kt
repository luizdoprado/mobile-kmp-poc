package com.example.kmp.core.mvi

import app.cash.turbine.test
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

private data class CounterState(val count: Int = 0)
private sealed interface CounterIntent {
    data object Increment : CounterIntent
    data object IncrementSlowly : CounterIntent
    data object Finish : CounterIntent
    data object Hang : CounterIntent
}
private sealed interface CounterMutation { data object Incremented : CounterMutation }
private sealed interface CounterEffect { data class Finished(val total: Int) : CounterEffect }

private class CounterStore(dispatcher: kotlinx.coroutines.CoroutineDispatcher) :
    BaseStore<CounterState, CounterIntent, CounterMutation, CounterEffect>(CounterState(), dispatcher) {
    var hangCancelled = false
    override fun reduce(state: CounterState, mutation: CounterMutation) = when (mutation) {
        CounterMutation.Incremented -> state.copy(count = state.count + 1)
    }
    override suspend fun process(intent: CounterIntent) {
        when (intent) {
            CounterIntent.Increment -> mutate(CounterMutation.Incremented)
            CounterIntent.IncrementSlowly -> launchLatest("slow") { delay(100); mutate(CounterMutation.Incremented) }
            CounterIntent.Finish -> emitEffect(CounterEffect.Finished(currentState.count))
            CounterIntent.Hang -> try { awaitCancellation() } finally { hangCancelled = true }
        }
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class BaseStoreTest {

    @Test
    fun intentsAreReducedIntoState() = runTest {
        val store = CounterStore(UnconfinedTestDispatcher(testScheduler))
        store.dispatch(CounterIntent.Increment)
        store.dispatch(CounterIntent.Increment)
        assertEquals(2, store.state.value.count)
        store.close()
    }

    @Test
    fun effectsAreDeliveredOnce() = runTest {
        val store = CounterStore(UnconfinedTestDispatcher(testScheduler))
        store.effects.test {
            store.dispatch(CounterIntent.Increment)
            store.dispatch(CounterIntent.Finish)
            assertEquals(CounterEffect.Finished(1), awaitItem())
        }
        store.close()
    }

    @Test
    fun launchLatestCancelsPreviousJob() = runTest {
        val store = CounterStore(StandardTestDispatcher(testScheduler))
        repeat(3) { store.dispatch(CounterIntent.IncrementSlowly) }
        advanceUntilIdle()
        assertEquals(1, store.state.value.count)
        store.close()
    }

    @Test
    fun closeCancelsRunningWork() = runTest {
        val store = CounterStore(UnconfinedTestDispatcher(testScheduler))
        store.dispatch(CounterIntent.Hang)
        assertFalse(store.hangCancelled)
        store.close()
        assertTrue(store.hangCancelled)
    }

    @Test
    fun observeDeliversStateAndEffectsUntilCancelled() = runTest {
        val dispatcher = UnconfinedTestDispatcher(testScheduler)
        val store = CounterStore(dispatcher)
        val states = mutableListOf<Int>()
        val effects = mutableListOf<CounterEffect>()
        val handle = store.observe(onState = { states += it.count }, onEffect = { effects += it }, dispatcher = dispatcher)
        store.dispatch(CounterIntent.Increment)
        store.dispatch(CounterIntent.Finish)
        handle.cancel()
        store.dispatch(CounterIntent.Increment)
        assertEquals(listOf(0, 1), states)
        assertEquals(listOf<CounterEffect>(CounterEffect.Finished(1)), effects)
        store.close()
    }
}
