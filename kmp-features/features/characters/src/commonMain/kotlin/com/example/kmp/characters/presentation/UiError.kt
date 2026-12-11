package com.example.kmp.characters.presentation

import com.example.kmp.core.network.DataError

internal enum class UiError { Network, Generic }

internal fun DataError.toUiError(): UiError = if (this == DataError.Network) UiError.Network else UiError.Generic
