package com.example.kmp.core.mvi

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/** Handle returned to Swift by store bridges. */
public fun interface Cancellable {
    public fun cancel()
}

/**
 * Callback-based observation of a store, used to build the concrete iOS bridges of
 * native-UI features (ObjC export does not keep generics on interfaces, so each feature
 * wraps this in a concrete class). Callbacks are invoked on [dispatcher] (main by default).
 */
public fun <S : Any, E : Any> Store<S, *, E>.observe(
    onState: (S) -> Unit,
    onEffect: (E) -> Unit,
    dispatcher: CoroutineDispatcher = Dispatchers.Main,
): Cancellable {
    val scope = CoroutineScope(SupervisorJob() + dispatcher)
    scope.launch { state.collect { onState(it) } }
    scope.launch { effects.collect { onEffect(it) } }
    return Cancellable { scope.cancel() }
}
