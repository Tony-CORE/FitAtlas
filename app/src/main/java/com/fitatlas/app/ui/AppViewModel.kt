package com.fitatlas.app.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.fitatlas.app.AppContainer
import com.fitatlas.app.data.ContentRepository
import com.fitatlas.app.data.PlanEngine
import com.fitatlas.app.data.Profile
import com.fitatlas.app.data.local.FavoriteEntity
import com.fitatlas.app.data.local.LogEntity
import com.fitatlas.app.data.local.WeightEntity
import com.fitatlas.app.data.three.ThreeDIndex
import com.fitatlas.app.data.three.ThreeDRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.time.LocalDate
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** App-wide state: favourites, workout history and profile. Content itself is read-only. */
class AppViewModel(container: AppContainer) : ViewModel() {

    val content: ContentRepository = container.content
    val planEngine: PlanEngine = container.planEngine
    private val dao = container.database.dao()
    private val profileStore = container.profileStore

    val favorites: StateFlow<Set<String>> = dao.favorites()
        .map { list -> list.map { it.exerciseId }.toSet() }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptySet())

    val logs: StateFlow<List<LogEntity>> = dao.logs()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val profile: StateFlow<Profile> = profileStore.profile

    val weights: StateFlow<List<WeightEntity>> = dao.weights()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    /** Bundled 3D exercise library. The index (map + catalogue) is read once, off the main thread. */
    val threeDRepo: ThreeDRepository = container.threeD
    private val _threeD = MutableStateFlow(ThreeDIndex.EMPTY)
    val threeD: StateFlow<ThreeDIndex> = _threeD.asStateFlow()

    init {
        viewModelScope.launch(Dispatchers.IO) { _threeD.value = threeDRepo.load() }
    }

    /** Logs a body weight for today and keeps the profile's weight (used for nutrition) in sync. */
    fun addWeight(kg: Double) {
        viewModelScope.launch { dao.insertWeight(WeightEntity(epochDay = LocalDate.now().toEpochDay(), kg = kg)) }
        updateProfile(profile.value.copy(weightKg = kg.toFloat()))
    }

    fun deleteWeight(id: Long) {
        viewModelScope.launch { dao.deleteWeight(id) }
    }

    /** Saves the wizard answers; the plan starts on the date picked in the wizard (Day 1). */
    fun completeOnboarding(p: Profile) {
        val fresh = p.copy(onboarded = true)
        updateProfile(fresh)
        if (weights.value.isEmpty()) {
            viewModelScope.launch { dao.insertWeight(WeightEntity(epochDay = LocalDate.now().toEpochDay(), kg = p.weightKg.toDouble())) }
        }
    }

    fun toggleFavorite(id: String) {
        viewModelScope.launch {
            if (id in favorites.value) dao.removeFavorite(id)
            else dao.addFavorite(FavoriteEntity(id, System.currentTimeMillis()))
        }
    }

    fun log(
        itemId: String,
        itemName: String,
        categoryId: String,
        sets: Int? = null,
        reps: Int? = null,
        weightKg: Double? = null,
        durationSec: Int? = null,
        note: String? = null,
    ) {
        viewModelScope.launch {
            dao.insertLog(
                LogEntity(
                    itemId = itemId, itemName = itemName, categoryId = categoryId,
                    timestamp = System.currentTimeMillis(), sets = sets, reps = reps,
                    weightKg = weightKg, durationSec = durationSec, note = note?.takeIf { it.isNotBlank() },
                )
            )
        }
    }

    fun deleteLog(id: Long) {
        viewModelScope.launch { dao.deleteLog(id) }
    }

    fun updateProfile(profile: Profile) = profileStore.update(profile)

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = AppViewModel(container) as T
    }
}
