# ADR-0010 — MVI as the mandatory presentation architecture

* Status: Proposed
* Date: 2026-12-11

## Context
Features can have a CMP UI or a native UI (ADR-0011). We need one presentation model that works with all three UI technologies (CMP, Jetpack Compose, SwiftUI), is testable without UI, and produces predictable state.

## Options
* MVVM with several `StateFlow`s per screen: flexible, but inconsistent state is possible and testing is uneven.
* **MVI**: a single immutable `State`, `Intent`s as the only input, a pure `Reducer`, one-off `Effect`s.
* External MVI library (Orbit, MVIKotlin, FlowRedux): more ready-made functionality, but an extra dependency in every feature and an extra concept for hosts and the Swift bridge.

## Decision
MVI, implemented in a small **`:core:mvi`** module with no third-party library:

```kotlin
public interface Store<S : Any, I : Any, E : Any> {
    public val state: StateFlow<S>
    public val effects: Flow<E>
    public fun dispatch(intent: I)
    public fun close()
}
public abstract class BaseStore<S, I, M, E>(initial: S, dispatcher: CoroutineDispatcher = Dispatchers.Main.immediate) : Store<S, I, E> {
    protected abstract fun reduce(state: S, mutation: M): S              // pure
    protected abstract suspend fun process(intent: I, emit: suspend (M) -> Unit, effect: suspend (E) -> Unit)
}
public class StoreHolder<T : Store<*, *, *>>(public val store: T) : ViewModel() { override fun onCleared() = store.close() }
```

* The Store does not depend on the lifecycle. A `StoreHolder` (multiplatform ViewModel) adapts it for Android/CMP. A Swift `@Observable` object adapts it for SwiftUI and calls `close()` in `deinit`.
* `iosMain` of `:core:mvi` provides a collection helper (`observe(onState, onEffect): Cancellable`) that features use to build their concrete bridges.
* Effects addressed to the host are translated into the feature's public `XxxFeatureEvent`.
* Analytics is called in `process`, so it is identical regardless of UI.

## Consequences
+ Every feature has the same structure. Reducers are tested as pure functions and Stores with Turbine. The same tests cover CMP and native UI.
+ Native UIs (Jetpack Compose and SwiftUI) render the same `State`, so behavior stays consistent across platforms.
− Some boilerplate (Mutation + Reducer) for simple screens. Accepted for consistency.
