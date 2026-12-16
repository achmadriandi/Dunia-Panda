package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.GameRecord
import com.example.data.GameZone
import com.example.data.PandaAccessory
import com.example.data.PandaRepository
import com.example.data.PandaSticker
import com.example.data.PlayerProgress
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

class PandaViewModel(
    private val repository: PandaRepository,
    private val currentUserId: String
) : ViewModel() {

    private val _actionMessage = MutableStateFlow<String?>(null)
    val actionMessage: StateFlow<String?> = _actionMessage.asStateFlow()

    val progressState: StateFlow<UiState<PlayerProgress>> =
        repository.observeProgress(currentUserId)
            .map<PlayerProgress?, UiState<PlayerProgress>> { progress ->
                UiState.Success(progress ?: PlayerProgress(userId = currentUserId))
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing player progress", rootError)
                emit(UiState.Error(rootError.message ?: "Gagal memuat progres Dunia Panda"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    val recordsState: StateFlow<UiState<List<GameRecord>>> =
        repository.observeGameRecords(currentUserId)
            .map<List<GameRecord>, UiState<List<GameRecord>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing game records", rootError)
                emit(UiState.Error(rootError.message ?: "Gagal memuat riwayat permainan"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    init {
        viewModelScope.launch {
            repository.ensureInitialProgress(currentUserId)
                .onFailure { e ->
                    Log.w(TAG, "Could not ensure initial progress", e)
                }
        }
    }

    fun recordMiniGameCompletion(
        zone: GameZone,
        title: String,
        starsEarned: Long,
        stickerToUnlock: PandaSticker?
    ) {
        viewModelScope.launch {
            repository.recordMiniGameCompletion(
                userId = currentUserId,
                zone = zone,
                title = title,
                starsEarned = starsEarned,
                stickerToUnlock = stickerToUnlock
            ).onFailure { e ->
                _actionMessage.value = e.localizedMessage ?: "Gagal menyimpan bintang"
            }
        }
    }

    fun unlockOrEquipAccessory(accessory: PandaAccessory) {
        viewModelScope.launch {
            repository.unlockOrEquipAccessory(currentUserId, accessory)
                .onSuccess {
                    _actionMessage.value = "Poko sekarang memakai ${accessory.title}!"
                }
                .onFailure { e ->
                    _actionMessage.value = e.localizedMessage ?: "Belum bisa membuka item ini"
                }
        }
    }

    fun buyOrEquipOutfitColor(outfitColor: com.example.data.OutfitColor) {
        viewModelScope.launch {
            repository.buyOrEquipOutfitColor(currentUserId, outfitColor)
                .onSuccess {
                    _actionMessage.value = "Baju Poko sekarang warna ${outfitColor.label}!"
                }
                .onFailure { e ->
                    _actionMessage.value = e.localizedMessage ?: "Belum bisa membeli warna baju ini"
                }
        }
    }

    fun updateAvatarStyle(avatarStyle: com.example.data.AvatarStyle) {
        viewModelScope.launch {
            repository.updateAvatarStyle(currentUserId, avatarStyle)
                .onSuccess {
                    _actionMessage.value = "Gaya avatar diubah ke ${avatarStyle.label}!"
                }
                .onFailure { e ->
                    _actionMessage.value = e.localizedMessage ?: "Gagal memperbarui gaya avatar"
                }
        }
    }

    fun updateSettings(pandaName: String, hapticsEnabled: Boolean) {
        viewModelScope.launch {
            repository.updateSettings(currentUserId, pandaName, hapticsEnabled)
                .onSuccess {
                    _actionMessage.value = "Pengaturan disimpan!"
                }
                .onFailure { e ->
                    _actionMessage.value = e.localizedMessage ?: "Gagal menyimpan pengaturan"
                }
        }
    }

    fun resetProgress() {
        viewModelScope.launch {
            repository.resetProgress(currentUserId)
                .onSuccess {
                    _actionMessage.value = "Progres bermain telah diatur ulang."
                }
                .onFailure { e ->
                    _actionMessage.value = e.localizedMessage ?: "Gagal mengatur ulang progres"
                }
        }
    }

    fun clearMessage() {
        _actionMessage.value = null
    }

    private companion object {
        const val TAG = "PandaVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
