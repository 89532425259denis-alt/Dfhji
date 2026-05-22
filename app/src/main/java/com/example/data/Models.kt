package com.example.data

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class UserDto(
    val user_id: String,
    val username: String? = "",
    val first_name: String? = "User",
    val timezone: Int = 3,
    val class_code: String? = null,
    val birthday: String? = null,
    val show_birthday_countdown: Boolean = true,
    val show_birthday_to_class: Boolean = true,
    val custom_buttons: Map<String, String>? = emptyMap()
)

@JsonClass(generateAdapter = true)
data class ClassDto(
    val class_code: String,
    val class_name: String,
    val creator_id: String,
    val admins: List<String> = emptyList(),
    val students: List<String> = emptyList(),
    val schedule: Map<String, String> = emptyMap(),
    val teachers: Map<String, String> = emptyMap(),
    val bells: Map<String, BellTimeDto> = emptyMap(),
    val holidays: String? = null,
    val homework: Map<String, List<HomeworkItemDto>> = emptyMap()
)

@JsonClass(generateAdapter = true)
data class BellTimeDto(
    val start: String,
    val end: String
)

@JsonClass(generateAdapter = true)
data class HomeworkItemDto(
    val text: String,
    val date: String,
    val added_by: String,
    val added_at: String
)

@JsonClass(generateAdapter = true)
data class PersonalButtonDto(
    val button_id: String,
    val user_id: String,
    val name: String,
    val content: String,
    val button_type: String = "text" // "text" or "url"
)
