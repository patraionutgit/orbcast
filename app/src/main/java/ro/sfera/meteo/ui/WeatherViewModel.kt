package ro.sfera.meteo.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import ro.sfera.meteo.domain.DemoSettings
import ro.sfera.meteo.domain.DemoTime
import ro.sfera.meteo.model.MainUiState
import ro.sfera.meteo.model.MockWeather
import java.time.LocalDateTime

/**
 * Sursa stării ecranului principal. Un ticker la fiecare minut (aliniat la
 * începutul minutului) recalculează momentul zilei, razele și orele, fără
 * request nou. Fluxul se oprește când aplicația nu e în prim-plan.
 */
class WeatherViewModel : ViewModel() {

    private val _demo = MutableStateFlow(DemoSettings())
    val demo: StateFlow<DemoSettings> = _demo.asStateFlow()

    private val minuteTicks = flow {
        while (true) {
            emit(LocalDateTime.now(MockWeather.zone))
            delay(60_000L - System.currentTimeMillis() % 60_000L)
        }
    }

    val state: StateFlow<MainUiState> = combine(minuteTicks, _demo, ::build)
        .flowOn(Dispatchers.Default)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = build(LocalDateTime.now(MockWeather.zone), DemoSettings()),
        )

    fun updateDemo(transform: (DemoSettings) -> DemoSettings) = _demo.update(transform)

    private fun build(realNow: LocalDateTime, demo: DemoSettings): MainUiState {
        val now = DemoTime.resolve(demo, realNow, MockWeather.zone, MockWeather::sunFor)
        return MockWeather.build(now, demo.weatherCode ?: MockWeather.DEFAULT_CODE)
    }
}
