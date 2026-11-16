package ng.sorosoke.ui

import android.app.Application
import android.util.Log
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import ng.sorosoke.data.Forecast
import ng.sorosoke.data.Place
import ng.sorosoke.data.WeatherApi
import ng.sorosoke.data.WeatherRepository

data class UiState(
    val loading: Boolean = false,
    val forecast: Forecast? = null,
    val offline: Boolean = false,
    val error: Boolean = false,
    val searchResults: List<Place> = emptyList(),
    val searching: Boolean = false,
    val noResults: Boolean = false,
    val searchFailed: Boolean = false,
)

class MainViewModel(app: Application) : AndroidViewModel(app) {
    val repo = WeatherRepository(app)
    private val _state = MutableStateFlow(UiState(forecast = repo.cached()))
    val state: StateFlow<UiState> = _state

    init { refresh() }

    private var refreshJob: Job? = null

    fun refresh() {
        // Cancel any older request so a slow, stale response can't overwrite a newer town's forecast.
        refreshJob?.cancel()
        refreshJob = viewModelScope.launch {
            _state.update { it.copy(loading = true, error = false) }
            try {
                val f = repo.refresh()
                _state.update { it.copy(loading = false, forecast = f, offline = false) }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w("Sorosoke", "Weather refresh failed", e)
                val cached = repo.cached()
                _state.update { it.copy(loading = false, forecast = cached, offline = cached != null, error = cached == null) }
            }
        }
    }

    private var searchJob: Job? = null

    /** Called on every keystroke: waits briefly, then searches (no need to press Enter). */
    fun search(query: String, immediate: Boolean = false) {
        searchJob?.cancel()
        val q = query.trim()
        if (q.length < 2) {
            _state.update { it.copy(searchResults = emptyList(), searching = false, noResults = false, searchFailed = false) }
            return
        }
        searchJob = viewModelScope.launch {
            if (!immediate) delay(350)
            _state.update { it.copy(searching = true, noResults = false, searchFailed = false) }
            val results = try {
                WeatherApi.searchPlaces(q)
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w("Sorosoke", "Town search failed", e)
                null
            }
            _state.update {
                it.copy(
                    searchResults = results.orEmpty(), searching = false,
                    noResults = results?.isEmpty() == true, searchFailed = results == null,
                )
            }
        }
    }

    fun clearSearch() = search("")

    fun choose(place: Place) {
        searchJob?.cancel()
        repo.place = place
        _state.update { it.copy(searchResults = emptyList(), searching = false, noResults = false, searchFailed = false) }
        refresh()
    }
}
