package com.example.kmp.core.mvi

import androidx.lifecycle.ViewModel

/**
 * Adapts a [Store] to the (multiplatform) ViewModel lifecycle, used by CMP UIs and by
 * Jetpack Compose UIs. The store is closed when the owner (NavBackStackEntry,
 * ComposeUIViewController) is cleared. Stores stay lifecycle-agnostic (ADR-0010).
 */
public class StoreHolder<T : Store<*, *, *>>(public val store: T) : ViewModel() {
    override fun onCleared() {
        store.close()
    }
}
