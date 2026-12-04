package dz.techvision.noor.presentation.update

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dz.techvision.noor.update.MandatoryGate
import dz.techvision.noor.update.UpdateManager
import dz.techvision.noor.update.UpdateUiState
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

/**
 * Presents update state to Compose and relays user actions to [UpdateManager].
 * All network, download, verification and installation work stays outside the
 * UI layer.
 */
class UpdateViewModel(private val manager: UpdateManager) : ViewModel() {

    val state: StateFlow<UpdateUiState> = manager.state
    val gate: StateFlow<MandatoryGate?> = manager.gate

    fun checkForUpdates() {
        viewModelScope.launch { manager.checkForUpdates(manual = true) }
    }

    /** Called on open/resume: verifies the installed build and checks (throttled). */
    fun onResumed() {
        manager.refreshInstalled()
        viewModelScope.launch { manager.checkForUpdates(manual = false) }
    }

    fun startUpdate() = manager.startUpdate()

    fun cancelDownload() = manager.cancelDownload()

    fun clearError() = manager.clearTransientError()

    fun installPermissionIntent() = manager.installPermissionIntent()

    fun canRequestPackageInstalls(): Boolean = manager.canRequestPackageInstalls()
}
