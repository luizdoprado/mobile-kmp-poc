package com.example.kmp.core.network

import io.ktor.client.plugins.ClientRequestException
import io.ktor.client.plugins.HttpRequestTimeoutException
import io.ktor.client.plugins.ResponseException
import io.ktor.http.HttpStatusCode
import io.ktor.serialization.ContentConvertException
import kotlinx.io.IOException
import kotlinx.serialization.SerializationException
import kotlin.coroutines.cancellation.CancellationException

/** Transport-level errors. Features map them to their own UI states; they never reach hosts as exceptions. */
public sealed interface DataError {
    public data object Network : DataError
    public data object NotFound : DataError
    public data class Server(val statusCode: Int) : DataError
    public data object Serialization : DataError
    public data class Unknown(val message: String?) : DataError
}

public sealed interface ApiResult<out T> {
    public data class Success<T>(val value: T) : ApiResult<T>
    public data class Failure(val error: DataError) : ApiResult<Nothing>
}

public inline fun <T, R> ApiResult<T>.map(transform: (T) -> R): ApiResult<R> = when (this) {
    is ApiResult.Success -> ApiResult.Success(transform(value))
    is ApiResult.Failure -> this
}

/** Runs [block] and maps exceptions to [DataError]. Cancellation is always rethrown. */
public suspend fun <T> safeApiCall(block: suspend () -> T): ApiResult<T> = try {
    ApiResult.Success(block())
} catch (e: HttpRequestTimeoutException) {
    ApiResult.Failure(DataError.Network)
} catch (e: CancellationException) {
    throw e
} catch (e: ClientRequestException) {
    if (e.response.status == HttpStatusCode.NotFound) ApiResult.Failure(DataError.NotFound)
    else ApiResult.Failure(DataError.Server(e.response.status.value))
} catch (e: ResponseException) {
    ApiResult.Failure(DataError.Server(e.response.status.value))
} catch (e: ContentConvertException) {
    ApiResult.Failure(DataError.Serialization)
} catch (e: SerializationException) {
    ApiResult.Failure(DataError.Serialization)
} catch (e: IOException) {
    ApiResult.Failure(DataError.Network)
} catch (e: Exception) {
    ApiResult.Failure(DataError.Unknown(e.message))
}
