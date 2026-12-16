package com.smartintern.student.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.smartintern.student.Iis
import com.smartintern.student.data.AppException
import com.smartintern.student.data.IisApi
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Ok<T>(val data: T) : UiState<T>
    data class Err(val error: AppException) : UiState<Nothing>
}

/** A message for the user after an action: the server's own text on failure. */
data class Event(val text: String, val error: Boolean)

/**
 * The ViewModel behind every screen: loads data through [fetch] and runs actions. A failed load shows an error with a retry
 * button; a failed action shows the server's message. Nothing falls back to stored or invented data.
 */
class DataViewModel<T>(private val fetch: suspend (IisApi) -> T) : ViewModel() {
    var state by mutableStateOf<UiState<T>>(UiState.Loading)
        private set
    var busy by mutableStateOf(false)
        private set
    val events = MutableSharedFlow<Event>(extraBufferCapacity = 8)
    val data: T? get() = (state as? UiState.Ok<T>)?.data

    init { load() }

    /** True while a pull-to-refresh reload runs, so the spinner stays until the new data is in. */
    var refreshing by mutableStateOf(false)
        private set

    fun pullRefresh() {
        if (refreshing) return
        refreshing = true
        load(silent = true).invokeOnCompletion { refreshing = false }
    }

    fun load(silent: Boolean = false): Job =
        viewModelScope.launch {
            if (!silent || state !is UiState.Ok) state = UiState.Loading
            state = try { UiState.Ok(fetch(Iis.api)) } catch (e: CancellationException) { throw e } catch (e: Throwable) { UiState.Err(AppException.from(e)) }
        }

    /** Reloads quietly when the screen is shown again, but not on its first showing (init already loads). */
    fun refresh() { if (state is UiState.Ok) load(silent = true) }

    /** Runs [block]; on success shows [success] (or the returned message), reloads and calls [then]. */
    fun <R> act(success: String? = null, reload: Boolean = true, then: (R) -> Unit = {}, block: suspend (IisApi) -> R) {
        if (busy) return
        viewModelScope.launch {
            busy = true
            try {
                val r = block(Iis.api)
                (success ?: (r as? com.smartintern.student.data.MessageRes)?.message?.takeIf { it.isNotBlank() && it != "ok" })?.let { events.emit(Event(it, false)) }
                if (reload) load(silent = true)
                then(r)
            } catch (e: CancellationException) { throw e } catch (e: Throwable) {
                val err = AppException.from(e)
                events.emit(Event(err.detail, true))
            } finally { busy = false }
        }
    }
}

/** A [DataViewModel] for this screen. [key] must name everything [fetch] depends on. */
@Composable
fun <T> rememberData(key: String, fetch: suspend (IisApi) -> T): DataViewModel<T> = viewModel(key = key) { DataViewModel(fetch) }
