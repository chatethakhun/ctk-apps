package cc.ctkplayground.steamtracker.ui.gunpla

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import cc.ctkplayground.steamtracker.R
import cc.ctkplayground.steamtracker.data.ApiException
import cc.ctkplayground.steamtracker.data.GunplaSavedColor
import cc.ctkplayground.steamtracker.data.TrackerRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SavedColorsUiState(
    val loading: Boolean = true,
    val busy: Boolean = false,
    val error: String? = null,
    val colors: List<GunplaSavedColor> = emptyList(),
    /** The saved color whose row is open for editing, if any. */
    val editingId: Int? = null,
)

class SavedColorsViewModel(
    application: Application,
    private val repository: TrackerRepository,
) : AndroidViewModel(application) {
    private val _state = MutableStateFlow(SavedColorsUiState())
    val state: StateFlow<SavedColorsUiState> = _state.asStateFlow()

    init {
        load()
    }

    fun load() {
        viewModelScope.launch {
            _state.update { it.copy(loading = true, error = null) }
            try {
                val colors = repository.listGunplaSavedColors()
                _state.update { it.copy(loading = false, colors = colors) }
            } catch (e: Exception) {
                _state.update {
                    it.copy(loading = false, error = messageFor(e, R.string.saved_colors_load_failed))
                }
            }
        }
    }

    fun setEditing(id: Int?) {
        _state.update { it.copy(editingId = id, error = null) }
    }

    fun add(name: String, hex: String) {
        mutate(R.string.saved_colors_save_failed) {
            val created = repository.createGunplaSavedColor(name, hex)
            _state.update { it.copy(colors = it.colors + created) }
        }
    }

    fun update(id: Int, name: String, hex: String) {
        mutate(R.string.saved_colors_save_failed) {
            val updated = repository.updateGunplaSavedColor(id, name = name, hex = hex)
            _state.update { current ->
                current.copy(
                    colors = current.colors.map { if (it.id == id) updated else it },
                    editingId = null,
                )
            }
        }
    }

    fun delete(id: Int) {
        mutate(R.string.saved_colors_save_failed) {
            repository.deleteGunplaSavedColor(id)
            _state.update { current ->
                current.copy(
                    colors = current.colors.filterNot { it.id == id },
                    editingId = null,
                )
            }
        }
    }

    private fun mutate(fallbackRes: Int, block: suspend () -> Unit) {
        viewModelScope.launch {
            _state.update { it.copy(busy = true, error = null) }
            try {
                block()
                _state.update { it.copy(busy = false) }
            } catch (e: Exception) {
                _state.update { it.copy(busy = false, error = messageFor(e, fallbackRes)) }
            }
        }
    }

    private fun messageFor(error: Exception, fallbackRes: Int): String {
        val app = getApplication<Application>()
        if (error is ApiException) {
            when (error.status) {
                409 -> return app.getString(R.string.saved_colors_duplicate)
                400 -> return app.getString(R.string.saved_colors_invalid)
            }
        }
        return app.getString(fallbackRes)
    }

    companion object {
        fun factory(app: Application, repository: TrackerRepository) =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T =
                    SavedColorsViewModel(app, repository) as T
            }
    }
}
