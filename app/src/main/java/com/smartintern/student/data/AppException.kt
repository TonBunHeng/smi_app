package com.smartintern.student.data

import kotlinx.coroutines.CancellationException
import retrofit2.HttpException
import java.io.IOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

/** The server's error body: {message, code, errors?}. */
data class ErrorBody(val message: String? = null, val code: String? = null, val errors: Map<String, List<String>>? = null)

/**
 * A failed request, with the message to show. Nothing here pretends a failed request worked:
 * every failure becomes one of these and is shown to the user as it is.
 */
class AppException(
    val status: Int,
    val code: String,
    override val message: String,
    val fieldErrors: Map<String, List<String>> = emptyMap(),
    cause: Throwable? = null,
) : Exception(message, cause) {
    val isUnauthenticated get() = status == 401
    val isNetwork get() = status == 0

    /** The message plus every field error, for a toast or an error card. */
    val detail: String
        get() = if (fieldErrors.isEmpty()) message else fieldErrors.values.flatten().distinct().joinToString("\n")

    companion object {
        fun from(e: Throwable): AppException = when (e) {
            is CancellationException -> throw e
            is AppException -> e
            is HttpException -> {
                val raw = runCatching { e.response()?.errorBody()?.string() }.getOrNull()
                val body = runCatching { ApiFactory.gson.fromJson(raw, ErrorBody::class.java) }.getOrNull()
                val fallback = when (e.code()) {
                    401 -> "សម័យប្រើប្រាស់បានផុតកំណត់។ សូមចូលម្តងទៀត។"
                    403 -> "អ្នកមិនមានសិទ្ធិធ្វើសកម្មភាពនេះទេ។"
                    404 -> "រកមិនឃើញទិន្នន័យ។"
                    429 -> "ស្នើច្រើនដងពេក។ សូមរង់ចាំបន្តិច។"
                    in 500..599 -> "ម៉ាស៊ីនមេមានបញ្ហា (${e.code()})។ សូមព្យាយាមម្តងទៀត។"
                    else -> "សំណើបរាជ័យ (${e.code()})។"
                }
                AppException(e.code(), body?.code ?: "http_${e.code()}", body?.message?.takeIf { it.isNotBlank() } ?: fallback,
                    body?.errors.orEmpty(), e)
            }
            is UnknownHostException, is ConnectException ->
                AppException(0, "network", "មិនអាចភ្ជាប់ទៅម៉ាស៊ីនមេបានទេ។ សូមពិនិត្យអ៊ីនធឺណិត ឬអាសយដ្ឋានម៉ាស៊ីនមេ។", cause = e)
            is SocketTimeoutException -> AppException(0, "timeout", "ម៉ាស៊ីនមេឆ្លើយយឺតពេក។ សូមព្យាយាមម្តងទៀត។", cause = e)
            is IOException -> AppException(0, "network", "បញ្ហាបណ្តាញ៖ ${e.message ?: e.javaClass.simpleName}", cause = e)
            else -> AppException(-1, "app_error", "កំហុសក្នុងកម្មវិធី៖ ${e.message ?: e.javaClass.simpleName}", cause = e)
        }
    }
}

/** Runs a request and turns any failure into an [AppException]. */
suspend fun <T> call(block: suspend () -> T): T = try { block() } catch (e: Throwable) { throw AppException.from(e) }
