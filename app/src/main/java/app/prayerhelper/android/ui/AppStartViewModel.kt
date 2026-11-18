package app.prayerhelper.android.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.prayerhelper.android.core.data.settings.SettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

enum class AppStart { LOADING, ONBOARDING, MAIN }

/** Shows onboarding until it has been completed once (settings, Group B). */
@HiltViewModel
class AppStartViewModel @Inject constructor(settings: SettingsRepository) : ViewModel() {
    val start: StateFlow<AppStart> = settings.settings
        .map { if (it.onboardingComplete) AppStart.MAIN else AppStart.ONBOARDING }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.Eagerly, AppStart.LOADING)
}
