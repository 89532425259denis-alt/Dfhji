package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.data.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

enum class Screen {
    Setup,
    Login,
    Dashboard,
    Scheduler,
    Homework,
    BellsAndTeachers,
    MyButtons,
    AIChat,
    AdminPanel,
    DevPanel
}

class AppViewModel(application: Application) : AndroidViewModel(application) {

    private val db = AppDatabase.getDatabase(application)
    private val repository = SyncRepository(application, db.keyValueDao())
    private val prefs = application.getSharedPreferences("devo_works_prefs", android.content.Context.MODE_PRIVATE)

    // UI Screen Navigation State
    private val _currentScreen = MutableStateFlow(Screen.Login)
    val currentScreen: StateFlow<Screen> = _currentScreen.asStateFlow()

    // Developer Unlock and Collections States
    private val _isDeveloperMode = MutableStateFlow(prefs.getBoolean("is_developer_mode", false))
    val isDeveloperMode: StateFlow<Boolean> = _isDeveloperMode.asStateFlow()

    private val _allClassesObj = MutableStateFlow<Map<String, ClassDto>>(emptyMap())
    val allClassesObj: StateFlow<Map<String, ClassDto>> = _allClassesObj.asStateFlow()

    private val _allUsersObj = MutableStateFlow<Map<String, UserDto>>(emptyMap())
    val allUsersObj: StateFlow<Map<String, UserDto>> = _allUsersObj.asStateFlow()

    // Config form data
    val supabaseUrl = MutableStateFlow(repository.getSupabaseUrl())
    val supabaseKey = MutableStateFlow(repository.getSupabaseKey())
    val supabaseTable = MutableStateFlow(repository.getTableName())
    val userCode = MutableStateFlow(repository.getUserCode())

    // Active loaded models
    private val _currentUserObj = MutableStateFlow<UserDto?>(null)
    val currentUserObj: StateFlow<UserDto?> = _currentUserObj.asStateFlow()

    private val _currentClassObj = MutableStateFlow<ClassDto?>(null)
    val currentClassObj: StateFlow<ClassDto?> = _currentClassObj.asStateFlow()

    private val _personalButtons = MutableStateFlow<List<PersonalButtonDto>>(emptyList())
    val personalButtons: StateFlow<List<PersonalButtonDto>> = _personalButtons.asStateFlow()

    // Syncing States
    private val _syncStatus = MutableStateFlow<String>("Не синхронизировано") // "Синхронизация...", "Успех", "Ошибка: ..."
    val syncStatus: StateFlow<String> = _syncStatus.asStateFlow()

    private val _isOfflineMode = MutableStateFlow(false)
    val isOfflineMode: StateFlow<Boolean> = _isOfflineMode.asStateFlow()

    // AI Chat History
    private val _chatMessages = MutableStateFlow<List<Pair<String, Boolean>>>(
        listOf("Привет! Я твой школьный ИИ-ассистент DEVO+ai. Задай мне любой вопрос!" to false)
    )
    val chatMessages: StateFlow<List<Pair<String, Boolean>>> = _chatMessages.asStateFlow()

    private val _aiLoading = MutableStateFlow(false)
    val aiLoading: StateFlow<Boolean> = _aiLoading.asStateFlow()

    init {
        // Pre-fill configurations if available in BuildConfig
        val buildUrl = "https://kxmpzqruoyitbvdunbov.supabase.co" // preset template URL if any, or empty
        val buildKey = "" // preset template Key if any, or empty
        
        if (supabaseUrl.value.isEmpty() && buildUrl.isNotEmpty()) {
            supabaseUrl.value = buildUrl
        }
        
        viewModelScope.launch {
            // Seed local default test data when the database is empty or we start fresh
            repository.createLocalDefaultData()
            loadLocalCache()

            // Determine starting screen
            val isUserRegistered = repository.getUserCode().isNotEmpty() || repository.getUserId().isNotEmpty()
            if (isUserRegistered) {
                _currentScreen.value = Screen.Dashboard
                // Try initial sync on launch in background
                syncData()
            } else {
                if (repository.getSupabaseUrl().isEmpty()) {
                    _currentScreen.value = Screen.Setup
                } else {
                    _currentScreen.value = Screen.Login
                }
            }
        }
    }

    // LOAD PROFILE FROM SQLite
    suspend fun loadLocalCache() {
        _currentUserObj.value = repository.getLocalUser()
        _currentClassObj.value = repository.getLocalClass()
        _personalButtons.value = repository.getLocalPersonalButtons()
    }

    fun navigateTo(screen: Screen) {
        _currentScreen.value = screen
    }

    // SAVE CONFIGURATION & PREPARE DATABASE
    fun saveDatabaseConfig(url: String, key: String, table: String) {
        viewModelScope.launch {
            repository.saveConfig(
                url = url,
                key = key,
                table = table,
                userCode = repository.getUserCode(),
                userId = repository.getUserId(),
                classCode = repository.getClassCode()
            )
            supabaseUrl.value = url
            supabaseKey.value = key
            supabaseTable.value = table
            navigateTo(Screen.Login)
        }
    }

    // LOGIN / USER CODE SUBMIT
    fun performLogin(code: String, onComplete: (Boolean, String) -> Unit) {
        viewModelScope.launch {
            _syncStatus.value = "Синхронизация..."
            // Temporarily store code
            repository.saveConfig(
                url = getSupabaseUrlSafe(),
                key = getSupabaseKeySafe(),
                table = getSupabaseTableSafe(),
                userCode = code,
                userId = "",
                classCode = ""
            )
            userCode.value = code

            val result = repository.syncWithCloud()
            if (result.isSuccess) {
                loadLocalCache()
                _syncStatus.value = "Успех"
                navigateTo(Screen.Dashboard)
                onComplete(true, "Вход выполнен успешно!")
            } else {
                val errorMsg = result.exceptionOrNull()?.message ?: "Возникла непредвиденная ошибка"
                _syncStatus.value = "Ошибка: $errorMsg"
                onComplete(false, errorMsg)
            }
        }
    }

    // PERFORM MANUAL SYNC (Download + Upload)
    fun syncData() {
        viewModelScope.launch {
            _syncStatus.value = "Синхронизация..."
            val result = repository.syncWithCloud()
            if (result.isSuccess) {
                loadLocalCache()
                _syncStatus.value = "Успех"
                _isOfflineMode.value = false
            } else {
                val errorMsg = result.exceptionOrNull()?.message ?: "Ошибка синхронизации"
                _syncStatus.value = "Ошибка: $errorMsg"
                _isOfflineMode.value = true
                
                // Fallback to local cache in case of offline launch
                loadLocalCache()
            }
        }
    }

    fun useLocalOnlyMode() {
        viewModelScope.launch {
            _isOfflineMode.value = true
            _syncStatus.value = "Локальный режим"
            loadLocalCache()
            navigateTo(Screen.Dashboard)
        }
    }

    fun logout() {
        viewModelScope.launch {
            repository.logout()
            userCode.value = ""
            _currentUserObj.value = null
            _currentClassObj.value = null
            _personalButtons.value = emptyList()
            navigateTo(Screen.Login)
        }
    }

    // ACTION WRITERS
    fun performAddHomework(subject: String, taskText: String, dueDate: String, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            val success = repository.addHomework(subject, taskText, dueDate)
            if (success) {
                loadLocalCache()
                onResult(true)
                // Auto sync if online
                if (!_isOfflineMode.value) {
                    syncData()
                }
            } else {
                onResult(false)
            }
        }
    }

    fun performDeleteHomework(subject: String, index: Int) {
        viewModelScope.launch {
            val success = repository.deleteHomework(subject, index)
            if (success) {
                loadLocalCache()
                // Auto sync if online
                if (!_isOfflineMode.value) {
                    syncData()
                }
            }
        }
    }

    fun performUpdateSchedule(dayName: String, content: String) {
        viewModelScope.launch {
            val success = repository.updateSchedule(dayName, content)
            if (success) {
                loadLocalCache()
                if (!_isOfflineMode.value) {
                    syncData()
                }
            }
        }
    }

    fun performAddTeacher(subject: String, teacherName: String) {
        viewModelScope.launch {
            val success = repository.updateTeachers(subject, teacherName)
            if (success) {
                loadLocalCache()
                if (!_isOfflineMode.value) {
                    syncData()
                }
            }
        }
    }

    fun performDeleteTeacher(subject: String) {
        viewModelScope.launch {
            val success = repository.deleteTeacher(subject)
            if (success) {
                loadLocalCache()
                if (!_isOfflineMode.value) {
                    syncData()
                }
            }
        }
    }

    fun performUpdateBells(lessonNum: String, start: String, end: String) {
        viewModelScope.launch {
            val success = repository.updateBells(lessonNum, start, end)
            if (success) {
                loadLocalCache()
                if (!_isOfflineMode.value) {
                    syncData()
                }
            }
        }
    }

    fun performAddPersonalButton(name: String, content: String, type: String) {
        viewModelScope.launch {
            val success = repository.addPersonalButton(name, content, type)
            if (success) {
                loadLocalCache()
                if (!_isOfflineMode.value) {
                    syncData()
                }
            }
        }
    }

    fun performDeletePersonalButton(buttonId: String) {
        viewModelScope.launch {
            val success = repository.deletePersonalButton(buttonId)
            if (success) {
                loadLocalCache()
                if (!_isOfflineMode.value) {
                    syncData()
                }
            }
        }
    }

    // AI CHAT RESPONDER
    fun sendChatMessage(message: String) {
        val userMsg = message.trim()
        if (userMsg.isEmpty()) return
        
        val currentHistory = _chatMessages.value.toMutableList()
        currentHistory.add(userMsg to true)
        _chatMessages.value = currentHistory
        
        _aiLoading.value = true
        viewModelScope.launch {
            val key = BuildConfig.GEMINI_API_KEY
            val aiResponse = GeminiService.getAIResponse(userMsg, key)
            
            val updatedHistory = _chatMessages.value.toMutableList()
            updatedHistory.add(aiResponse to false)
            _chatMessages.value = updatedHistory
            _aiLoading.value = false
        }
    }

    // Sate configurations helpers
    private fun getSupabaseUrlSafe(): String = supabaseUrl.value.ifEmpty { "https://kxmpzqruoyitbvdunbov.supabase.co" }
    private fun getSupabaseKeySafe(): String = supabaseKey.value
    private fun getSupabaseTableSafe(): String = supabaseTable.value.ifEmpty { "kv" }

    // Developer Unlock & Lock Controls
    fun unlockDeveloperMode(passcode: String): Boolean {
        if (passcode == "devo_dev" || passcode == "dev2026") {
            prefs.edit().putBoolean("is_developer_mode", true).apply()
            _isDeveloperMode.value = true
            return true
        }
        return false
    }

    fun lockDeveloperMode() {
        prefs.edit().putBoolean("is_developer_mode", false).apply()
        _isDeveloperMode.value = false
    }

    // Developer Collections Loader
    fun loadDeveloperCollections() {
        viewModelScope.launch {
            _allClassesObj.value = repository.getAllClasses()
            _allUsersObj.value = repository.getAllUsers()
        }
    }

    fun performDeveloperUpdateClasses(updatedClasses: Map<String, ClassDto>) {
        viewModelScope.launch {
            repository.saveAllClasses(updatedClasses)
            _allClassesObj.value = updatedClasses
            loadLocalCache() // Sync view targets locally
            if (!_isOfflineMode.value) {
                syncData()
            }
        }
    }

    fun performDeveloperUpdateUsers(updatedUsers: Map<String, UserDto>) {
        viewModelScope.launch {
            repository.saveAllUsers(updatedUsers)
            _allUsersObj.value = updatedUsers
            loadLocalCache() // Sync status configs locally
            if (!_isOfflineMode.value) {
                syncData()
            }
        }
    }

    // Admin Panel Actions
    fun performUpdateClassName(newName: String) {
        viewModelScope.launch {
            val success = repository.updateClassName(newName)
            if (success) {
                loadLocalCache()
                if (!_isOfflineMode.value) {
                    syncData()
                }
            }
        }
    }

    fun performAddClassAdmin(adminId: String) {
        viewModelScope.launch {
            val success = repository.addClassAdmin(adminId)
            if (success) {
                loadLocalCache()
                if (!_isOfflineMode.value) {
                    syncData()
                }
            }
        }
    }

    fun performRemoveClassAdmin(adminId: String) {
        viewModelScope.launch {
            val success = repository.removeClassAdmin(adminId)
            if (success) {
                loadLocalCache()
                if (!_isOfflineMode.value) {
                    syncData()
                }
            }
        }
    }

    class Factory(private val application: Application) : ViewModelProvider.Factory {
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(AppViewModel::class.java)) {
                @Suppress("UNCHECKED_CAST")
                return AppViewModel(application) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class")
        }
    }
}
