package com.blackbars.app.ui

import android.app.Application
import android.app.AppOpsManager
import android.content.pm.PackageManager
import android.os.Process
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.blackbars.app.data.OverlayRepository
import com.blackbars.app.data.AppVisibilityPreferences
import com.blackbars.app.data.AppProfileRepository
import com.blackbars.app.model.InstalledAppEntry
import com.blackbars.app.model.OverlayRectangle
import com.blackbars.app.service.OverlayForegroundService
import com.blackbars.app.service.OverlayServiceState
import com.blackbars.app.util.PermissionHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

data class BlackBarsUiState(
    val rectangles: List<OverlayRectangle> = emptyList(),
    val selectedId: String? = null,
    val hasOverlayPermission: Boolean = false,
    val hasNotificationPermission: Boolean = true,
    val isOverlaysRunning: Boolean = false,
    val activeOverlayCount: Int = 0,
    val hasUnsavedChanges: Boolean = false,
    val statusMessage: String? = null,
    val errorMessage: String? = null,
    val installedApps: List<InstalledAppEntry> = emptyList(),
    val blockedPackages: Set<String> = emptySet(),
    val hasUsageAccess: Boolean = false,
    val profileTargetPackage: String? = null,
    val appsWithProfiles: Set<String> = emptySet()
) {
    val selectedRectangle: OverlayRectangle?
        get() = rectangles.firstOrNull { it.id == selectedId }
}

class BlackBarsViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = OverlayRepository(application)
    private val appVisibilityPreferences = AppVisibilityPreferences(application)
    private val appProfileRepository = AppProfileRepository(application)
    private val _uiState = MutableStateFlow(BlackBarsUiState())
    val uiState: StateFlow<BlackBarsUiState> = _uiState.asStateFlow()

    init {
        loadInitialState()
        loadInstalledApps()
        observeServiceState()
    }

    private fun loadInitialState() {
        val loaded = repository.loadRectangles()
        val initialList = if (loaded.isEmpty() && !repository.hasSavedConfig()) {
            val defaultBar = OverlayRectangle(
                id = UUID.randomUUID().toString(),
                label = "Rectangle 1",
                xPercent = 0f,
                yPercent = 0f,
                widthPercent = 100f,
                heightPercent = 12f
            )
            repository.saveRectangles(listOf(defaultBar))
            listOf(defaultBar)
        } else {
            loaded
        }

        val ctx = getApplication<Application>()
        _uiState.update {
            it.copy(
                rectangles = initialList,
                selectedId = initialList.firstOrNull()?.id,
                hasOverlayPermission = PermissionHelper.canDrawOverlays(ctx),
                hasNotificationPermission = PermissionHelper.hasNotificationPermission(ctx),
                blockedPackages = appVisibilityPreferences.blockedPackages(),
                hasUsageAccess = hasUsageStatsAccess(ctx),
                isOverlaysRunning = OverlayServiceState.isRunning.value,
                activeOverlayCount = OverlayServiceState.activeOverlayCount.value,
                hasUnsavedChanges = false
            )
        }
    }

    private fun observeServiceState() {
        viewModelScope.launch {
            OverlayServiceState.isRunning.collect { running ->
                _uiState.update { it.copy(isOverlaysRunning = running) }
            }
        }
        viewModelScope.launch {
            OverlayServiceState.activeOverlayCount.collect { count ->
                _uiState.update { it.copy(activeOverlayCount = count) }
            }
        }
        viewModelScope.launch {
            OverlayServiceState.lastError.collect { err ->
                if (err != null) {
                    _uiState.update { it.copy(errorMessage = err) }
                }
            }
        }
    }

    fun refreshPermissions() {
        val ctx = getApplication<Application>()
        _uiState.update {
            it.copy(
                hasOverlayPermission = PermissionHelper.canDrawOverlays(ctx),
                hasNotificationPermission = PermissionHelper.hasNotificationPermission(ctx),
                hasUsageAccess = hasUsageStatsAccess(ctx)
            )
        }
    }

    private fun hasUsageStatsAccess(context: android.content.Context): Boolean {
        val appOps = context.getSystemService(AppOpsManager::class.java) ?: return false
        val mode = appOps.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), context.packageName)
        return mode == AppOpsManager.MODE_ALLOWED
    }

    private fun loadInstalledApps() {
        val context = getApplication<Application>()
        viewModelScope.launch {
            val apps = withContext(Dispatchers.IO) {
                runCatching {
                    @Suppress("DEPRECATION")
                    context.packageManager.getInstalledApplications(PackageManager.GET_META_DATA)
                        .mapNotNull { info ->
                            val launchIntent = context.packageManager.getLaunchIntentForPackage(info.packageName)
                            if (launchIntent == null || info.packageName == context.packageName) null
                            else InstalledAppEntry(info.packageName, context.packageManager.getApplicationLabel(info).toString())
                        }
                        .sortedBy { it.label.lowercase() }
                }.getOrDefault(emptyList())
            }
            _uiState.update { it.copy(installedApps = apps, profileTargetPackage = it.profileTargetPackage ?: apps.firstOrNull()?.packageName, appsWithProfiles = apps.filter { a -> appProfileRepository.hasProfile(a.packageName) }.map { a -> a.packageName }.toSet()) }
        }
    }

    fun setAppBlocked(packageName: String, blocked: Boolean) {
        appVisibilityPreferences.setBlocked(packageName, blocked)
        val updated = appVisibilityPreferences.blockedPackages()
        _uiState.update { it.copy(blockedPackages = updated) }
        if (_uiState.value.isOverlaysRunning) OverlayForegroundService.refreshAppVisibility(getApplication())
    }

    fun setAllAppsBlocked(blocked: Boolean) {
        val packages = _uiState.value.installedApps.map { it.packageName }
        appVisibilityPreferences.setAllBlocked(packages, blocked)
        _uiState.update { it.copy(blockedPackages = appVisibilityPreferences.blockedPackages()) }
        if (_uiState.value.isOverlaysRunning) OverlayForegroundService.refreshAppVisibility(getApplication())
    }


    fun selectProfileTarget(packageName: String) {
        _uiState.update { it.copy(profileTargetPackage = packageName) }
    }

    fun saveProfileForSelectedApp() {
        val target = _uiState.value.profileTargetPackage ?: return
        appProfileRepository.save(target, _uiState.value.rectangles)
        _uiState.update { it.copy(appsWithProfiles = it.appsWithProfiles + target, statusMessage = "Saved a dedicated layout for $target.") }
        if (_uiState.value.isOverlaysRunning) OverlayForegroundService.refreshAppVisibility(getApplication())
    }

    fun loadProfileForSelectedApp() {
        val target = _uiState.value.profileTargetPackage ?: return
        val profile = appProfileRepository.load(target) ?: run {
            _uiState.update { it.copy(errorMessage = "No saved layout exists for this app yet.") }; return
        }
        repository.saveRectangles(profile)
        _uiState.update { it.copy(rectangles = profile, selectedId = profile.firstOrNull()?.id, hasUnsavedChanges = false, statusMessage = "Loaded the selected app layout.") }
        if (_uiState.value.isOverlaysRunning) OverlayForegroundService.startOrUpdate(getApplication(), profile)
    }

    fun addRectangle() {
        var updatedList: List<OverlayRectangle> = emptyList()
        _uiState.update { state ->
            val nextIndex = state.rectangles.size + 1
            val offset = ((nextIndex - 1) * 6f) % 45f
            val newRect = OverlayRectangle(
                id = UUID.randomUUID().toString(),
                label = "Rectangle $nextIndex",
                xPercent = (10f + offset).coerceIn(0f, 70f),
                yPercent = (15f + offset).coerceIn(0f, 75f),
                widthPercent = 40f,
                heightPercent = 15f
            )
            updatedList = state.rectangles + newRect
            state.copy(
                rectangles = updatedList,
                selectedId = newRect.id,
                hasUnsavedChanges = true,
                statusMessage = null,
                errorMessage = null
            )
        }
        syncLiveServiceIfRunning(updatedList)
    }

    fun selectRectangle(id: String) {
        _uiState.update { it.copy(selectedId = id) }
    }

    fun updateSelectedRectangle(transform: (OverlayRectangle) -> OverlayRectangle) {
        var updatedList: List<OverlayRectangle>? = null
        _uiState.update { state ->
            val targetId = state.selectedId ?: return@update state
            val updated = state.rectangles.map { rect ->
                if (rect.id == targetId) transform(rect).sanitized() else rect
            }
            updatedList = updated
            state.copy(
                rectangles = updated,
                hasUnsavedChanges = true,
                statusMessage = null
            )
        }
        updatedList?.let { syncLiveServiceIfRunning(it) }
    }

    fun deleteSelectedRectangle() {
        var updatedList: List<OverlayRectangle>? = null
        _uiState.update { state ->
            val targetId = state.selectedId ?: return@update state
            val remaining = state.rectangles.filterNot { it.id == targetId }
            updatedList = remaining
            state.copy(
                rectangles = remaining,
                selectedId = remaining.firstOrNull()?.id,
                hasUnsavedChanges = true,
                statusMessage = "Rectangle removed. Save or Start Overlays to apply."
            )
        }
        updatedList?.let { syncLiveServiceIfRunning(it) }
    }

    fun saveConfiguration() {
        val current = _uiState.value.rectangles
        repository.saveRectangles(current)
        if (_uiState.value.isOverlaysRunning) {
            OverlayForegroundService.startOrUpdate(getApplication(), current)
        }
        _uiState.update {
            it.copy(
                hasUnsavedChanges = false,
                statusMessage = "Configuration saved (${current.size} rectangle${if (current.size == 1) "" else "s"}).",
                errorMessage = null
            )
        }
    }

    fun reloadSavedConfiguration() {
        val saved = repository.loadRectangles()
        if (_uiState.value.isOverlaysRunning) {
            OverlayForegroundService.startOrUpdate(getApplication(), saved)
        }
        _uiState.update {
            it.copy(
                rectangles = saved,
                selectedId = saved.firstOrNull()?.id,
                hasUnsavedChanges = false,
                statusMessage = "Reloaded saved configuration (${saved.size} rectangle${if (saved.size == 1) "" else "s"}).",
                errorMessage = null
            )
        }
    }

    fun startOverlays() {
        val ctx = getApplication<Application>()
        refreshPermissions()
        if (!PermissionHelper.canDrawOverlays(ctx)) {
            _uiState.update {
                it.copy(errorMessage = "Grant 'Display over other apps' permission in Settings first.")
            }
            return
        }

        val current = _uiState.value.rectangles
        if (current.isEmpty()) {
            _uiState.update {
                it.copy(errorMessage = "Add at least one rectangle before starting overlays.")
            }
            return
        }

        // Persist configuration so service restart and app reopen stay consistent
        repository.saveRectangles(current)
        OverlayForegroundService.startOrUpdate(ctx, current)

        _uiState.update {
            it.copy(
                hasUnsavedChanges = false,
                statusMessage = "Overlays started.",
                errorMessage = null
            )
        }
    }

    private var liveSyncJob: Job? = null

    private fun syncLiveServiceIfRunning(rectangles: List<OverlayRectangle>) {
        if (!_uiState.value.isOverlaysRunning) return
        liveSyncJob?.cancel()
        liveSyncJob = viewModelScope.launch {
            delay(30)
            if (_uiState.value.isOverlaysRunning) {
                OverlayForegroundService.startOrUpdate(getApplication(), rectangles)
            }
        }
    }

    fun stopOverlays() {
        OverlayForegroundService.stop(getApplication())
        _uiState.update {
            it.copy(
                statusMessage = "Overlays stopped.",
                errorMessage = null
            )
        }
    }

    fun clearMessages() {
        _uiState.update { it.copy(statusMessage = null, errorMessage = null) }
    }
}
