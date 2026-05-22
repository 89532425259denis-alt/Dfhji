package com.example.data

import android.content.Context
import android.content.SharedPreferences
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class SyncRepository(
    private val context: Context,
    private val keyValueDao: KeyValueDao
) {
    private val sharedPrefs: SharedPreferences =
        context.getSharedPreferences("devo_works_prefs", Context.MODE_PRIVATE)

    private val moshi: Moshi = SupabaseClient.getMoshi()

    // Configuration Accessors
    fun getSupabaseUrl(): String = sharedPrefs.getString("supabase_url", "") ?: ""
    fun getSupabaseKey(): String = sharedPrefs.getString("supabase_key", "") ?: ""
    fun getTableName(): String = sharedPrefs.getString("supabase_table", "kv") ?: "kv"
    fun getUserCode(): String = sharedPrefs.getString("user_code", "") ?: ""
    fun getUserId(): String = sharedPrefs.getString("user_id", "") ?: ""
    fun getClassCode(): String = sharedPrefs.getString("class_code", "") ?: ""

    fun saveConfig(
        url: String,
        key: String,
        table: String,
        userCode: String,
        userId: String,
        classCode: String
    ) {
        sharedPrefs.edit()
            .putString("supabase_url", url.trim())
            .putString("supabase_key", key.trim())
            .putString("supabase_table", table.trim().ifEmpty { "kv" })
            .putString("user_code", userCode.trim().uppercase(Locale.ROOT))
            .putString("user_id", userId.trim())
            .putString("class_code", classCode.trim().uppercase(Locale.ROOT))
            .apply()
    }

    fun isConfigured(): Boolean {
        return getSupabaseUrl().isNotEmpty() && getSupabaseKey().isNotEmpty()
    }

    fun logout() {
        sharedPrefs.edit()
            .remove("user_code")
            .remove("user_id")
            .remove("class_code")
            .apply()
    }

    private fun getApi(): SupabaseApi? {
        val url = getSupabaseUrl()
        return if (url.isNotEmpty()) SupabaseClient.createApi(url) else null
    }

    // JSON adapters
    private val usersMapType = Types.newParameterizedType(Map::class.java, String::class.java, UserDto::class.java)
    private val usersAdapter = moshi.adapter<Map<String, UserDto>>(usersMapType)

    private val classesMapType = Types.newParameterizedType(Map::class.java, String::class.java, ClassDto::class.java)
    private val classesAdapter = moshi.adapter<Map<String, ClassDto>>(classesMapType)

    private val buttonsMapType = Types.newParameterizedType(Map::class.java, String::class.java, PersonalButtonDto::class.java)
    private val buttonsAdapter = moshi.adapter<Map<String, PersonalButtonDto>>(buttonsMapType)

    private val userCodesMapType = Types.newParameterizedType(Map::class.java, String::class.java, String::class.java)
    private val userCodesAdapter = moshi.adapter<Map<String, String>>(userCodesMapType)

    // GET LOCAL CACHED AS OBJECTS
    suspend fun getLocalUser(): UserDto? = withContext(Dispatchers.IO) {
        val entity = keyValueDao.getByKey("users.json") ?: return@withContext null
        val users = try {
            usersAdapter.fromJson(entity.value)
        } catch (e: Exception) {
            null
        }
        users?.get(getUserId())
    }

    suspend fun getLocalClass(): ClassDto? = withContext(Dispatchers.IO) {
        val entity = keyValueDao.getByKey("classes.json") ?: return@withContext null
        val classes = try {
            classesAdapter.fromJson(entity.value)
        } catch (e: Exception) {
            null
        }
        val classCode = getClassCode().ifEmpty { getLocalUser()?.class_code } ?: ""
        classes?.get(classCode)
    }

    suspend fun getLocalPersonalButtons(): List<PersonalButtonDto> = withContext(Dispatchers.IO) {
        val entity = keyValueDao.getByKey("personal_buttons.json") ?: return@withContext emptyList()
        val buttons = try {
            buttonsAdapter.fromJson(entity.value)
        } catch (e: Exception) {
            null
        } ?: return@withContext emptyList()
        buttons.values.filter { it.user_id == getUserId() }
    }

    // LOCAL OFFLINE WRITES
    suspend fun addHomework(subject: String, taskText: String, dueDate: String): Boolean = withContext(Dispatchers.IO) {
        val entity = keyValueDao.getByKey("classes.json") ?: return@withContext false
        val classesMap = try {
            classesAdapter.fromJson(entity.value)?.toMutableMap()
        } catch (e: Exception) {
            null
        } ?: return@withContext false

        val classCode = getClassCode()
        val classObj = classesMap[classCode] ?: return@withContext false

        val currentHw = classObj.homework.toMutableMap()
        val subjectList = currentHw[subject]?.toMutableList() ?: mutableListOf()
        
        val timestamp = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date())
        subjectList.add(
            HomeworkItemDto(
                text = taskText,
                date = dueDate,
                added_by = getUserId().ifEmpty { "Android" },
                added_at = timestamp
            )
        )
        currentHw[subject] = subjectList

        val updatedClass = classObj.copy(homework = currentHw)
        classesMap[classCode] = updatedClass

        val jsonStr = classesAdapter.toJson(classesMap)
        keyValueDao.insert(KeyValueEntity("classes.json", jsonStr, isPendingSync = true))
        true
    }

    suspend fun deleteHomework(subject: String, index: Int): Boolean = withContext(Dispatchers.IO) {
        val entity = keyValueDao.getByKey("classes.json") ?: return@withContext false
        val classesMap = try {
            classesAdapter.fromJson(entity.value)?.toMutableMap()
        } catch (e: Exception) {
            null
        } ?: return@withContext false

        val classCode = getClassCode()
        val classObj = classesMap[classCode] ?: return@withContext false

        val currentHw = classObj.homework.toMutableMap()
        val subjectList = currentHw[subject]?.toMutableList() ?: return@withContext false
        if (index in 0 until subjectList.size) {
            subjectList.removeAt(index)
            if (subjectList.isEmpty()) {
                currentHw.remove(subject)
            } else {
                currentHw[subject] = subjectList
            }
            val updatedClass = classObj.copy(homework = currentHw)
            classesMap[classCode] = updatedClass

            val jsonStr = classesAdapter.toJson(classesMap)
            keyValueDao.insert(KeyValueEntity("classes.json", jsonStr, isPendingSync = true))
            true
        } else {
            false
        }
    }

    suspend fun updateSchedule(dayName: String, content: String): Boolean = withContext(Dispatchers.IO) {
        val entity = keyValueDao.getByKey("classes.json") ?: return@withContext false
        val classesMap = try {
            classesAdapter.fromJson(entity.value)?.toMutableMap()
        } catch (e: Exception) {
            null
        } ?: return@withContext false

        val classCode = getClassCode()
        val classObj = classesMap[classCode] ?: return@withContext false

        val updatedSchedule = classObj.schedule.toMutableMap()
        updatedSchedule[dayName] = content

        val updatedClass = classObj.copy(schedule = updatedSchedule)
        classesMap[classCode] = updatedClass

        val jsonStr = classesAdapter.toJson(classesMap)
        keyValueDao.insert(KeyValueEntity("classes.json", jsonStr, isPendingSync = true))
        true
    }

    suspend fun updateTeachers(subject: String, teacherName: String): Boolean = withContext(Dispatchers.IO) {
        val entity = keyValueDao.getByKey("classes.json") ?: return@withContext false
        val classesMap = try {
            classesAdapter.fromJson(entity.value)?.toMutableMap()
        } catch (e: Exception) {
            null
        } ?: return@withContext false

        val classCode = getClassCode()
        val classObj = classesMap[classCode] ?: return@withContext false

        val updatedTeachers = classObj.teachers.toMutableMap()
        updatedTeachers[subject] = teacherName

        val updatedClass = classObj.copy(teachers = updatedTeachers)
        classesMap[classCode] = updatedClass

        val jsonStr = classesAdapter.toJson(classesMap)
        keyValueDao.insert(KeyValueEntity("classes.json", jsonStr, isPendingSync = true))
        true
    }

    suspend fun deleteTeacher(subject: String): Boolean = withContext(Dispatchers.IO) {
        val entity = keyValueDao.getByKey("classes.json") ?: return@withContext false
        val classesMap = try {
            classesAdapter.fromJson(entity.value)?.toMutableMap()
        } catch (e: Exception) {
            null
        } ?: return@withContext false

        val classCode = getClassCode()
        val classObj = classesMap[classCode] ?: return@withContext false

        val updatedTeachers = classObj.teachers.toMutableMap()
        updatedTeachers.remove(subject)

        val updatedClass = classObj.copy(
            teachers = updatedTeachers
        )
        classesMap[classCode] = updatedClass

        val jsonStr = classesAdapter.toJson(classesMap)
        keyValueDao.insert(KeyValueEntity("classes.json", jsonStr, isPendingSync = true))
        true
    }

    suspend fun updateBells(lessonNum: String, start: String, end: String): Boolean = withContext(Dispatchers.IO) {
        val entity = keyValueDao.getByKey("classes.json") ?: return@withContext false
        val classesMap = try {
            classesAdapter.fromJson(entity.value)?.toMutableMap()
        } catch (e: Exception) {
            null
        } ?: return@withContext false

        val classCode = getClassCode()
        val classObj = classesMap[classCode] ?: return@withContext false

        val updatedBells = classObj.bells.toMutableMap()
        updatedBells[lessonNum] = BellTimeDto(start, end)

        val updatedClass = classObj.copy(bells = updatedBells)
        classesMap[classCode] = updatedClass

        val jsonStr = classesAdapter.toJson(classesMap)
        keyValueDao.insert(KeyValueEntity("classes.json", jsonStr, isPendingSync = true))
        true
    }

    suspend fun addPersonalButton(name: String, content: String, type: String): Boolean = withContext(Dispatchers.IO) {
        val entity = keyValueDao.getByKey("personal_buttons.json")
        val buttonsMap = if (entity != null) {
            try {
                buttonsAdapter.fromJson(entity.value)?.toMutableMap()
            } catch (e: Exception) {
                mutableMapOf()
            }
        } else {
            mutableMapOf()
        } ?: mutableMapOf()

        val buttonId = java.util.UUID.randomUUID().toString().take(12)
        val newButton = PersonalButtonDto(
            button_id = buttonId,
            user_id = getUserId(),
            name = name,
            content = content,
            button_type = type
        )
        buttonsMap[buttonId] = newButton

        val jsonStr = buttonsAdapter.toJson(buttonsMap)
        keyValueDao.insert(KeyValueEntity("personal_buttons.json", jsonStr, isPendingSync = true))
        true
    }

    suspend fun deletePersonalButton(buttonId: String): Boolean = withContext(Dispatchers.IO) {
        val entity = keyValueDao.getByKey("personal_buttons.json") ?: return@withContext false
        val buttonsMap = try {
            buttonsAdapter.fromJson(entity.value)?.toMutableMap()
        } catch (e: Exception) {
            null
        } ?: return@withContext false

        if (buttonsMap.containsKey(buttonId)) {
            buttonsMap.remove(buttonId)
            val jsonStr = buttonsAdapter.toJson(buttonsMap)
            keyValueDao.insert(KeyValueEntity("personal_buttons.json", jsonStr, isPendingSync = true))
            true
        } else {
            false
        }
    }

    // CLOUD INTEGRATION & TWO-WAY SYNCHRONIZATION
    suspend fun syncWithCloud(): Result<Unit> = withContext(Dispatchers.IO) {
        if (!isConfigured()) {
            return@withContext Result.failure(Exception("Database configurations are missing! Tap Setup to configure."))
        }
        val api = getApi() ?: return@withContext Result.failure(Exception("Could not build network client."))
        val key = getSupabaseKey()
        val auth = "Bearer $key"
        val table = getTableName()

        try {
            // 1. Sync User Code / Mapping if UserID is missing
            var userId = getUserId()
            val userCode = getUserCode()
            if (userId.isEmpty() && userCode.isNotEmpty()) {
                val codesData = api.getValue(table, key, auth, "key=eq.user_codes.json")
                if (codesData.isNotEmpty()) {
                    val rawValue = codesData.first()["value"]
                    if (rawValue != null) {
                        val codesJson = moshi.adapter(Any::class.java).toJson(rawValue)
                        val codesMap = userCodesAdapter.fromJson(codesJson)
                        val foundId = codesMap?.get(userCode)
                        if (!foundId.isNullOrEmpty()) {
                            userId = foundId
                            sharedPrefs.edit().putString("user_id", foundId).apply()
                        } else {
                            return@withContext Result.failure(Exception("Registration Code '$userCode' not found. Enter your Devo+Works user code."))
                        }
                    }
                } else {
                    return@withContext Result.failure(Exception("Telegram mapping database not initialized on server."))
                }
            }

            if (userId.isEmpty()) {
                return@withContext Result.failure(Exception("Could not resolve user ID. Please provide user code."))
            }

            // 2. Clear pending local table keys or resolve conflicts sequentially
            
            // --- SYNC USERS.JSON ---
            var usersEntity = keyValueDao.getByKey("users.json")
            val cloudUsersData = api.getValue(table, key, auth, "key=eq.users.json")
            var cloudUsersMap: MutableMap<String, UserDto> = mutableMapOf()
            
            if (cloudUsersData.isNotEmpty()) {
                val rawValue = cloudUsersData.first()["value"]
                if (rawValue != null) {
                    val mapJson = moshi.adapter(Any::class.java).toJson(rawValue)
                    cloudUsersMap = usersAdapter.fromJson(mapJson)?.toMutableMap() ?: mutableMapOf()
                }
            }
            
            if (usersEntity != null && usersEntity.isPendingSync) {
                // Merge local user into cloud map
                val localUsers = usersAdapter.fromJson(usersEntity.value)
                val localUserObj = localUsers?.get(userId)
                if (localUserObj != null) {
                    cloudUsersMap[userId] = localUserObj
                    // Upload back
                    val updatedValue = moshi.adapter(Any::class.java).fromJson(usersAdapter.toJson(cloudUsersMap)) as Map<String, Any>
                    api.upsertValue(table, key, auth, body = mapOf("key" to "users.json", "value" to updatedValue))
                }
            }
            // Download latest state locally
            val finalUserJson = usersAdapter.toJson(cloudUsersMap)
            val finalUserObj = cloudUsersMap[userId]
            if (finalUserObj != null) {
                val fetchedClassCode = finalUserObj.class_code ?: ""
                sharedPrefs.edit().putString("class_code", fetchedClassCode).apply()
            }
            keyValueDao.insert(KeyValueEntity("users.json", finalUserJson, isPendingSync = false))


            // --- SYNC CLASSES.JSON ---
            var classesEntity = keyValueDao.getByKey("classes.json")
            val cloudClassesData = api.getValue(table, key, auth, "key=eq.classes.json")
            var cloudClassesMap: MutableMap<String, ClassDto> = mutableMapOf()

            if (cloudClassesData.isNotEmpty()) {
                val rawValue = cloudClassesData.first()["value"]
                if (rawValue != null) {
                    val mapJson = moshi.adapter(Any::class.java).toJson(rawValue)
                    cloudClassesMap = classesAdapter.fromJson(mapJson)?.toMutableMap() ?: mutableMapOf()
                }
            }

            val currentClassCode = getClassCode()
            if (currentClassCode.isNotEmpty()) {
                if (classesEntity != null && classesEntity.isPendingSync) {
                    val localClasses = classesAdapter.fromJson(classesEntity.value)
                    val localClassObj = localClasses?.get(currentClassCode)
                    if (localClassObj != null) {
                        // Merge local updates securely without wiping out other classes
                        cloudClassesMap[currentClassCode] = localClassObj
                        val updatedValue = moshi.adapter(Any::class.java).fromJson(classesAdapter.toJson(cloudClassesMap)) as Map<String, Any>
                        api.upsertValue(table, key, auth, body = mapOf("key" to "classes.json", "value" to updatedValue))
                    }
                }
            }
            val finalClassesJson = classesAdapter.toJson(cloudClassesMap)
            keyValueDao.insert(KeyValueEntity("classes.json", finalClassesJson, isPendingSync = false))


            // --- SYNC PERSONAL_BUTTONS.JSON ---
            var buttonsEntity = keyValueDao.getByKey("personal_buttons.json")
            val cloudButtonsData = api.getValue(table, key, auth, "key=eq.personal_buttons.json")
            var cloudButtonsMap: MutableMap<String, PersonalButtonDto> = mutableMapOf()

            if (cloudButtonsData.isNotEmpty()) {
                val rawValue = cloudButtonsData.first()["value"]
                if (rawValue != null) {
                    val mapJson = moshi.adapter(Any::class.java).toJson(rawValue)
                    cloudButtonsMap = buttonsAdapter.fromJson(mapJson)?.toMutableMap() ?: mutableMapOf()
                }
            }

            if (buttonsEntity != null && buttonsEntity.isPendingSync) {
                // Keep buttons of other users untouched, but update ours
                val localButtonsMap = buttonsAdapter.fromJson(buttonsEntity.value) ?: emptyMap()
                val ourLocalButtons = localButtonsMap.filter { it.value.user_id == userId }
                
                // Remove ours from cloud set and inject local set
                val filteredCloud = cloudButtonsMap.filter { it.value.user_id != userId }.toMutableMap()
                filteredCloud.putAll(ourLocalButtons)
                cloudButtonsMap = filteredCloud

                val updatedValue = moshi.adapter(Any::class.java).fromJson(buttonsAdapter.toJson(cloudButtonsMap)) as Map<String, Any>
                api.upsertValue(table, key, auth, body = mapOf("key" to "personal_buttons.json", "value" to updatedValue))
            }
            val finalButtonsJson = buttonsAdapter.toJson(cloudButtonsMap)
            keyValueDao.insert(KeyValueEntity("personal_buttons.json", finalButtonsJson, isPendingSync = false))

            Result.success(Unit)

        } catch (e: Exception) {
            e.printStackTrace()
            Result.failure(e)
        }
    }

    // RESET TO LOCAL DEFAULT IF CLEAN LAUNCH
    suspend fun createLocalDefaultData() = withContext(Dispatchers.IO) {
        // If rooms.json doesn't exist, seed local dummy data to work locally as fallback
        val defaultUserId = "123456"
        val defaultClassCode = "TEST10A"
        
        if (sharedPrefs.getString("user_id", "").isNullOrEmpty()) {
            sharedPrefs.edit()
                .putString("user_id", defaultUserId)
                .putString("class_code", defaultClassCode)
                .apply()
        }

        if (keyValueDao.getByKey("users.json") == null) {
            val userMap = mapOf(
                defaultUserId to UserDto(
                    user_id = defaultUserId,
                    username = "devo_student",
                    first_name = "Никита",
                    timezone = 3,
                    class_code = defaultClassCode
                )
            )
            keyValueDao.insert(KeyValueEntity("users.json", usersAdapter.toJson(userMap)))
        }

        if (keyValueDao.getByKey("classes.json") == null) {
            val classMap = mapOf(
                defaultClassCode to ClassDto(
                    class_code = defaultClassCode,
                    class_name = "10А Класс",
                    creator_id = defaultUserId,
                    admins = listOf(defaultUserId),
                    students = listOf(defaultUserId),
                    schedule = mapOf(
                        "Понедельник" to "1. Математика\n2. Русский язык\n3. Физика\n4. Литература",
                        "Вторник" to "1. Общая история\n2. Английский язык\n3. Химия",
                        "Среда" to "1. Алгебра\n2. География\n3. Физическая культура",
                        "Четверг" to "1. Информатика\n2. Биология\n3. Обществознание",
                        "Пятница" to "1. Черчение\n2. Геометрия\n3. Русский язык"
                    ),
                    teachers = mapOf(
                        "Математика" to "Иванова Татьяна Васильевна",
                        "Алгебра" to "Иванова Татьяна Васильевна",
                        "Геометрия" to "Иванова Татьяна Васильевна",
                        "Русский язык" to "Петрова Ольга Сергеевна",
                        "Физика" to "Козлов Игорь Дмитриевич"
                    ),
                    bells = mapOf(
                        "1" to BellTimeDto("08:00", "08:45"),
                        "2" to BellTimeDto("08:55", "09:40"),
                        "3" to BellTimeDto("09:50", "10:35"),
                        "4" to BellTimeDto("10:45", "11:30")
                    ),
                    homework = mapOf(
                        "Математика" to listOf(
                            HomeworkItemDto("Решить №453, №455 на стр. 112", "2026-05-25", defaultUserId, "2026-05-22 14:00")
                        ),
                        "Физика" to listOf(
                            HomeworkItemDto("Повторить параграф 23-24, принести лабораторную тетрадь", "2026-05-25", defaultUserId, "2026-05-22 15:30")
                        )
                    )
                )
            )
            keyValueDao.insert(KeyValueEntity("classes.json", classesAdapter.toJson(classMap)))
        }

        if (keyValueDao.getByKey("personal_buttons.json") == null) {
            val buttonsMap = mapOf(
                "btn1" to PersonalButtonDto(
                    button_id = "btn1",
                    user_id = defaultUserId,
                    name = "Электронный дневник",
                    content = "https://dnevnik.ru",
                    button_type = "url"
                ),
                "btn2" to PersonalButtonDto(
                    button_id = "btn2",
                    user_id = defaultUserId,
                    name = "Заметки о проекте",
                    content = "Закончить разработку Android-клиента для Devo+Works в срок!",
                    button_type = "text"
                )
            )
            keyValueDao.insert(KeyValueEntity("personal_buttons.json", buttonsAdapter.toJson(buttonsMap)))
        }
    }

    suspend fun updateClassName(newName: String): Boolean = withContext(Dispatchers.IO) {
        val entity = keyValueDao.getByKey("classes.json") ?: return@withContext false
        val classesMap = try {
            classesAdapter.fromJson(entity.value)?.toMutableMap()
        } catch (e: Exception) {
            null
        } ?: return@withContext false

        val classCode = getClassCode()
        val classObj = classesMap[classCode] ?: return@withContext false

        val updatedClass = classObj.copy(class_name = newName)
        classesMap[classCode] = updatedClass

        val jsonStr = classesAdapter.toJson(classesMap)
        keyValueDao.insert(KeyValueEntity("classes.json", jsonStr, isPendingSync = true))
        true
    }

    suspend fun addClassAdmin(adminId: String): Boolean = withContext(Dispatchers.IO) {
        val entity = keyValueDao.getByKey("classes.json") ?: return@withContext false
        val classesMap = try {
            classesAdapter.fromJson(entity.value)?.toMutableMap()
        } catch (e: Exception) {
            null
        } ?: return@withContext false

        val classCode = getClassCode()
        val classObj = classesMap[classCode] ?: return@withContext false

        val currentAdmins = classObj.admins.toMutableList()
        if (!currentAdmins.contains(adminId)) {
            currentAdmins.add(adminId)
        }

        val updatedClass = classObj.copy(admins = currentAdmins)
        classesMap[classCode] = updatedClass

        val jsonStr = classesAdapter.toJson(classesMap)
        keyValueDao.insert(KeyValueEntity("classes.json", jsonStr, isPendingSync = true))
        true
    }

    suspend fun removeClassAdmin(adminId: String): Boolean = withContext(Dispatchers.IO) {
        val entity = keyValueDao.getByKey("classes.json") ?: return@withContext false
        val classesMap = try {
            classesAdapter.fromJson(entity.value)?.toMutableMap()
        } catch (e: Exception) {
            null
        } ?: return@withContext false

        val classCode = getClassCode()
        val classObj = classesMap[classCode] ?: return@withContext false

        val currentAdmins = classObj.admins.toMutableList()
        currentAdmins.remove(adminId)

        val updatedClass = classObj.copy(admins = currentAdmins)
        classesMap[classCode] = updatedClass

        val jsonStr = classesAdapter.toJson(classesMap)
        keyValueDao.insert(KeyValueEntity("classes.json", jsonStr, isPendingSync = true))
        true
    }

    suspend fun getAllClasses(): Map<String, ClassDto> = withContext(Dispatchers.IO) {
        val entity = keyValueDao.getByKey("classes.json") ?: return@withContext emptyMap()
        try {
            classesAdapter.fromJson(entity.value) ?: emptyMap()
        } catch (e: Exception) {
            emptyMap()
        }
    }

    suspend fun getAllUsers(): Map<String, UserDto> = withContext(Dispatchers.IO) {
        val entity = keyValueDao.getByKey("users.json") ?: return@withContext emptyMap()
        try {
            usersAdapter.fromJson(entity.value) ?: emptyMap()
        } catch (e: Exception) {
            emptyMap()
        }
    }

    suspend fun saveAllClasses(classes: Map<String, ClassDto>): Boolean = withContext(Dispatchers.IO) {
        val jsonStr = classesAdapter.toJson(classes)
        keyValueDao.insert(KeyValueEntity("classes.json", jsonStr, isPendingSync = true))
        true
    }

    suspend fun saveAllUsers(users: Map<String, UserDto>): Boolean = withContext(Dispatchers.IO) {
        val jsonStr = usersAdapter.toJson(users)
        keyValueDao.insert(KeyValueEntity("users.json", jsonStr, isPendingSync = true))
        true
    }
}
