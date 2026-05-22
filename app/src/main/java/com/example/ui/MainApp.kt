package com.example.ui

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.ClassDto
import com.example.data.HomeworkItemDto
import com.example.data.PersonalButtonDto
import com.example.data.UserDto
import com.example.ui.theme.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainApp(viewModel: AppViewModel) {
    val currentScreen by viewModel.currentScreen.collectAsState()
    val syncStatus by viewModel.syncStatus.collectAsState()
    val isOfflineMode by viewModel.isOfflineMode.collectAsState()
    val userObj by viewModel.currentUserObj.collectAsState()
    val classObj by viewModel.currentClassObj.collectAsState()

    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        DevoBackground,
                        Color(0xFF0F1524),
                        Color(0xFF141C31)
                    )
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Header Bar
            if (currentScreen != Screen.Setup && currentScreen != Screen.Login) {
                val isDevMode by viewModel.isDeveloperMode.collectAsState()
                AppHeader(
                    userObj = userObj,
                    classObj = classObj,
                    syncStatus = syncStatus,
                    isOffline = isOfflineMode,
                    isDeveloper = isDevMode,
                    onSyncClick = { viewModel.syncData() },
                    onLogoutClick = { viewModel.logout() },
                    onConfigClick = { viewModel.navigateTo(Screen.Setup) },
                    onAdminClick = { viewModel.navigateTo(Screen.AdminPanel) },
                    onDeveloperClick = { viewModel.navigateTo(Screen.DevPanel) }
                )
            }

            // Screen Content
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                when (currentScreen) {
                    Screen.Setup -> SetupScreen(viewModel)
                    Screen.Login -> LoginScreen(viewModel)
                    Screen.Dashboard -> DashboardScreen(viewModel)
                    Screen.Scheduler -> SchedulerScreen(viewModel)
                    Screen.Homework -> HomeworkScreen(viewModel)
                    Screen.BellsAndTeachers -> BellsAndTeachersScreen(viewModel)
                    Screen.MyButtons -> MyButtonsScreen(viewModel)
                    Screen.AIChat -> AIChatScreen(viewModel)
                    Screen.AdminPanel -> AdminPanelScreen(viewModel)
                    Screen.DevPanel -> DeveloperPanelScreen(viewModel)
                }
            }

            // Bottom Navigation (Only inside registered views)
            if (currentScreen != Screen.Setup && currentScreen != Screen.Login) {
                AppBottomBar(
                    currentScreen = currentScreen,
                    onNavigate = { viewModel.navigateTo(it) }
                )
            }
        }
    }
}

@Composable
fun AppHeader(
    userObj: UserDto?,
    classObj: ClassDto?,
    syncStatus: String,
    isOffline: Boolean,
    isDeveloper: Boolean,
    onSyncClick: () -> Unit,
    onLogoutClick: () -> Unit,
    onConfigClick: () -> Unit,
    onAdminClick: () -> Unit,
    onDeveloperClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(12.dp)
            .border(1.dp, BorderOutline.copy(alpha = 0.3f), RoundedCornerShape(16.dp)),
        colors = CardDefaults.cardColors(containerColor = DevoSurface.copy(alpha = 0.7f)),
        shape = RoundedCornerShape(16.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = if (userObj != null) "👋 Привет, ${userObj.first_name}!" else "👋 Devo+Works",
                    fontSize = 18.sp,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.SansSerif
                )
                Text(
                    text = if (classObj != null) "🏫 Класс: ${classObj.class_name}" else "Офлайн-режим",
                    fontSize = 12.sp,
                    color = TextSecondary,
                    fontWeight = FontWeight.Medium
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                // Sync badge
                val (badgeColor, statusLabel) = when {
                    syncStatus.startsWith("Ошибка") -> ErrorColor to "Ошибка"
                    syncStatus == "Синхронизация..." -> WarningColor to "Синхр..."
                    isOffline -> WarningColor to "Офлайн"
                    else -> SuccessColor to "Синхрон."
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(badgeColor.copy(alpha = 0.15f))
                        .border(1.dp, badgeColor, RoundedCornerShape(20.dp))
                        .clickable { onSyncClick() }
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(badgeColor)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = statusLabel,
                            fontSize = 11.sp,
                            color = TextPrimary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
                Spacer(modifier = Modifier.width(6.dp))

                // Conditionally show Admin Panel Crown/Shield
                val isCreator = (userObj != null && classObj != null && classObj.creator_id == userObj.user_id)
                if (isCreator) {
                    IconButton(onClick = onAdminClick) {
                        Icon(
                            imageVector = Icons.Default.Lock, // Crown alternative
                            contentDescription = "Admin Panel",
                            tint = AccentFuchsia
                        )
                    }
                }

                // Conditionally show Developer Panel Icon
                if (isDeveloper) {
                    IconButton(onClick = onDeveloperClick) {
                        Icon(
                            imageVector = Icons.Default.Info, // Dev debug bug alternative
                            contentDescription = "Developer Panel",
                            tint = SecondaryEmerald
                        )
                    }
                }

                IconButton(onClick = onConfigClick) {
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = "DB Config",
                        tint = TextSecondary
                    )
                }
                IconButton(onClick = onLogoutClick) {
                    Icon(
                        imageVector = Icons.Default.ExitToApp,
                        contentDescription = "Logout",
                        tint = ErrorColor
                    )
                }
            }
        }
    }
}

@Composable
fun AppBottomBar(currentScreen: Screen, onNavigate: (Screen) -> Unit) {
    NavigationBar(
        containerColor = DevoSurface,
        tonalElevation = 8.dp,
        modifier = Modifier.border(1.dp, BorderOutline.copy(alpha = 0.5f), RoundedCornerShape(0.dp))
    ) {
        NavigationBarItem(
            selected = currentScreen == Screen.Dashboard,
            onClick = { onNavigate(Screen.Dashboard) },
            icon = { Icon(Icons.Default.Home, "Главная") },
            label = { Text("Главная", fontSize = 10.sp) },
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = PrimaryIndigo,
                selectedTextColor = PrimaryIndigo,
                unselectedIconColor = TextSecondary,
                unselectedTextColor = TextSecondary,
                indicatorColor = PrimaryIndigo.copy(alpha = 0.15f)
            )
        )
        NavigationBarItem(
            selected = currentScreen == Screen.Scheduler,
            onClick = { onNavigate(Screen.Scheduler) },
            icon = { Icon(Icons.Default.DateRange, "Расписание") },
            label = { Text("Уроки", fontSize = 10.sp) },
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = PrimaryIndigo,
                selectedTextColor = PrimaryIndigo,
                unselectedIconColor = TextSecondary,
                unselectedTextColor = TextSecondary,
                indicatorColor = PrimaryIndigo.copy(alpha = 0.15f)
            )
        )
        NavigationBarItem(
            selected = currentScreen == Screen.Homework,
            onClick = { onNavigate(Screen.Homework) },
            icon = { Icon(Icons.Default.Edit, "ДЗ") },
            label = { Text("ДЗ", fontSize = 10.sp) },
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = PrimaryIndigo,
                selectedTextColor = PrimaryIndigo,
                unselectedIconColor = TextSecondary,
                unselectedTextColor = TextSecondary,
                indicatorColor = PrimaryIndigo.copy(alpha = 0.15f)
            )
        )
        NavigationBarItem(
            selected = currentScreen == Screen.BellsAndTeachers,
            onClick = { onNavigate(Screen.BellsAndTeachers) },
            icon = { Icon(Icons.Default.Notifications, "Звонки") },
            label = { Text("Инфо", fontSize = 10.sp) },
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = PrimaryIndigo,
                selectedTextColor = PrimaryIndigo,
                unselectedIconColor = TextSecondary,
                unselectedTextColor = TextSecondary,
                indicatorColor = PrimaryIndigo.copy(alpha = 0.15f)
            )
        )
        NavigationBarItem(
            selected = currentScreen == Screen.MyButtons,
            onClick = { onNavigate(Screen.MyButtons) },
            icon = { Icon(Icons.Default.Star, "Кнопки") },
            label = { Text("Кнопки", fontSize = 10.sp) },
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = PrimaryIndigo,
                selectedTextColor = PrimaryIndigo,
                unselectedIconColor = TextSecondary,
                unselectedTextColor = TextSecondary,
                indicatorColor = PrimaryIndigo.copy(alpha = 0.15f)
            )
        )
        NavigationBarItem(
            selected = currentScreen == Screen.AIChat,
            onClick = { onNavigate(Screen.AIChat) },
            icon = { Icon(Icons.Default.Face, "ИИ") },
            label = { Text("ИИ", fontSize = 10.sp) },
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = PrimaryIndigo,
                selectedTextColor = PrimaryIndigo,
                unselectedIconColor = TextSecondary,
                unselectedTextColor = TextSecondary,
                indicatorColor = PrimaryIndigo.copy(alpha = 0.15f)
            )
        )
    }
}

// ----------------------------------------------------
// SCREEN 1: Setup / Database Configuration
// ----------------------------------------------------
@Composable
fun SetupScreen(viewModel: AppViewModel) {
    val url by viewModel.supabaseUrl.collectAsState()
    val key by viewModel.supabaseKey.collectAsState()
    val table by viewModel.supabaseTable.collectAsState()
    val isDevMode by viewModel.isDeveloperMode.collectAsState()

    var urlInput by remember { mutableStateOf(url) }
    var keyInput by remember { mutableStateOf(key) }
    var tableInput by remember { mutableStateOf(table) }

    var devTapCount by remember { mutableStateOf(0) }
    val context = LocalContext.current

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        item {
            Icon(
                imageVector = Icons.Default.Settings,
                contentDescription = "Setup",
                tint = PrimaryIndigo,
                modifier = Modifier.size(64.dp)
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "Настройка Devo+Works",
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary,
                textAlign = TextAlign.Center,
                modifier = Modifier.clickable {
                    if (!isDevMode) {
                        devTapCount++
                        if (devTapCount >= 5) {
                            viewModel.unlockDeveloperMode("devo_dev")
                            Toast.makeText(context, "⚙️ Режим разработчика успешно активирован!", Toast.LENGTH_SHORT).show()
                        } else if (devTapCount > 1) {
                            Toast.makeText(context, "Нажмите еще ${5 - devTapCount} раз для режима разработчика", Toast.LENGTH_SHORT).show()
                        }
                    }
                }
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Подключите мобильное приложение к базе данных Supabase вашего Telegram-бота.",
                fontSize = 13.sp,
                color = TextSecondary,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(24.dp))
        }

        item {
            OutlinedTextField(
                value = urlInput,
                onValueChange = { urlInput = it },
                label = { Text("Supabase URL", color = TextSecondary) },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary,
                    cursorColor = PrimaryIndigo,
                    focusedBorderColor = PrimaryIndigo,
                    unfocusedBorderColor = BorderOutline
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp)
            )
        }

        item {
            OutlinedTextField(
                value = keyInput,
                onValueChange = { keyInput = it },
                label = { Text("Supabase API Key (service_role)", color = TextSecondary) },
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary,
                    cursorColor = PrimaryIndigo,
                    focusedBorderColor = PrimaryIndigo,
                    unfocusedBorderColor = BorderOutline
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp)
            )
        }

        item {
            OutlinedTextField(
                value = tableInput,
                onValueChange = { tableInput = it },
                label = { Text("Table Name (По умолчанию: kv)", color = TextSecondary) },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary,
                    cursorColor = PrimaryIndigo,
                    focusedBorderColor = PrimaryIndigo,
                    unfocusedBorderColor = BorderOutline
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 24.dp)
            )
        }

        item {
            Button(
                onClick = {
                    viewModel.saveDatabaseConfig(urlInput, keyInput, tableInput)
                },
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryIndigo),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .padding(bottom = 12.dp)
            ) {
                Text("Сохранить и войти", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            }

            TextButton(
                onClick = {
                    viewModel.useLocalOnlyMode()
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Пропустить (Локальный соло-режим)", color = SecondaryEmerald, fontWeight = FontWeight.Bold)
            }
        }

        item {
            if (isDevMode) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 16.dp)
                        .border(1.dp, SecondaryEmerald.copy(alpha = 0.4f), RoundedCornerShape(12.dp)),
                    colors = CardDefaults.cardColors(containerColor = DevoSurfaceVariant.copy(alpha = 0.5f))
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            "⚙️ РЕЖИМ РАЗРАБОТЧИКА АКТИВЕН",
                            color = SecondaryEmerald,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Button(
                            onClick = { viewModel.navigateTo(Screen.DevPanel) },
                            colors = ButtonDefaults.buttonColors(containerColor = SecondaryEmerald),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Открыть Панель разработчика", color = DevoBackground, fontWeight = FontWeight.Bold)
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        TextButton(onClick = { viewModel.lockDeveloperMode() }) {
                            Text("Выйти из режима разработчика", color = ErrorColor)
                        }
                    }
                }
            } else {
                var enterPasscode by remember { mutableStateOf("") }
                var showPassField by remember { mutableStateOf(false) }

                if (showPassField) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        OutlinedTextField(
                            value = enterPasscode,
                            onValueChange = { enterPasscode = it },
                            label = { Text("Код разработчика", color = TextSecondary) },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary,
                                focusedBorderColor = PrimaryIndigo,
                                unfocusedBorderColor = BorderOutline
                            ),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Button(
                            onClick = {
                                val success = viewModel.unlockDeveloperMode(enterPasscode)
                                if (success) {
                                    Toast.makeText(context, "⚙️ Режим разработчика активирован!", Toast.LENGTH_SHORT).show()
                                    enterPasscode = ""
                                    showPassField = false
                                } else {
                                    Toast.makeText(context, "Неверный код!", Toast.LENGTH_SHORT).show()
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = PrimaryIndigo),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Установить соединение", color = Color.White)
                        }
                    }
                } else {
                    Spacer(modifier = Modifier.height(24.dp))
                    TextButton(onClick = { showPassField = true }) {
                        Text("🔒 Вход для разработчиков", color = TextSecondary, fontSize = 12.sp)
                    }
                }
            }
        }
    }
}

// ----------------------------------------------------
// SCREEN 2: Login / Enter User Code
// ----------------------------------------------------
@Composable
fun LoginScreen(viewModel: AppViewModel) {
    val syncStatus by viewModel.syncStatus.collectAsState()
    var codeInput by remember { mutableStateOf("") }
    val context = LocalContext.current

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        item {
            Icon(
                imageVector = Icons.Default.Lock,
                contentDescription = "Login",
                tint = SecondaryEmerald,
                modifier = Modifier.size(64.dp)
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "Регистрация профиля",
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Введите ваш Код Пользователя (8 символов) из Telegram-бота, чтобы синхронизировать всё домашнее задание и настройки класса.",
                fontSize = 13.sp,
                color = TextSecondary,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(24.dp))
        }

        item {
            OutlinedTextField(
                value = codeInput,
                onValueChange = { codeInput = it.take(8).uppercase(Locale.ROOT) },
                placeholder = { Text("Например: K7A9X2M4", color = TextSecondary.copy(alpha = 0.5f)) },
                label = { Text("Код Пользователя", color = TextSecondary) },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary,
                    cursorColor = SecondaryEmerald,
                    focusedBorderColor = SecondaryEmerald,
                    unfocusedBorderColor = BorderOutline
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 24.dp)
            )
        }

        item {
            Button(
                onClick = {
                    if (codeInput.length < 8) {
                        Toast.makeText(context, "Код должен быть длиной 8 символов!", Toast.LENGTH_SHORT).show()
                    } else {
                        viewModel.performLogin(codeInput) { success, msg ->
                            Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                        }
                    }
                },
                enabled = syncStatus != "Синхронизация...",
                colors = ButtonDefaults.buttonColors(containerColor = SecondaryEmerald),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .padding(bottom = 12.dp)
            ) {
                val btnText = if (syncStatus == "Синхронизация...") "Поиск..." else "Синхронизировать и войти"
                Text(btnText, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = DevoBackground)
            }

            TextButton(
                onClick = {
                    viewModel.useLocalOnlyMode()
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Использовать автономно (Офлайн-режим)", color = AccentFuchsia, fontWeight = FontWeight.Bold)
            }
        }
    }
}

// ----------------------------------------------------
// SCREEN 3: Dashboard / Overview
// ----------------------------------------------------
@Composable
fun DashboardScreen(viewModel: AppViewModel) {
    val uObj by viewModel.currentUserObj.collectAsState()
    val cObj by viewModel.currentClassObj.collectAsState()
    val syncStatus by viewModel.syncStatus.collectAsState()

    val context = LocalContext.current

    val greeting = remember {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        when (hour) {
            in 5..11 -> "Доброе утро"
            in 12..16 -> "Добрый день"
            in 17..22 -> "Добрый вечер"
            else -> "Доброй ночи"
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        // Welcoming card
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp)
                    .border(
                        1.dp,
                        Brush.horizontalGradient(listOf(PrimaryIndigo, AccentFuchsia)),
                        RoundedCornerShape(20.dp)
                    ),
                colors = CardDefaults.cardColors(containerColor = DevoSurface),
                shape = RoundedCornerShape(20.dp)
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text(
                        text = "$greeting, ${uObj?.first_name ?: "Ученик"}! 🎒",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (cObj != null) "Школьный кабинет готов. Всё синхронизировано с ботом." else "Вы вошли в полностью автономный локальный режим.",
                        fontSize = 13.sp,
                        color = TextSecondary
                    )
                    
                    if (uObj?.birthday != null) {
                        Spacer(modifier = Modifier.height(12.dp))
                        val today = Calendar.getInstance()
                        val bDate = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).parse(uObj!!.birthday!!)
                        if (bDate != null) {
                            val bCal = Calendar.getInstance().apply { time = bDate }
                            bCal.set(Calendar.YEAR, today.get(Calendar.YEAR))
                            if (bCal.before(today)) {
                                bCal.add(Calendar.YEAR, 1)
                            }
                            val diffDays = (bCal.timeInMillis - today.timeInMillis) / (1000 * 60 * 60 * 24)
                            Text(
                                text = if (diffDays == 0L) "🎉 С ДНЕМ РОЖДЕНИЯ! 🎂" else "🎂 До вашего Дня Рождения: $diffDays дн.",
                                fontSize = 12.sp,
                                color = AccentFuchsia,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        // Quick Stats / Overview
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Today's lessons Count
                val dayOfWeek = SimpleDateFormat("EEEE", Locale("ru")).format(Date())
                    .replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.getDefault()) else it.toString() }
                
                val todayLessons = cObj?.schedule?.get(dayOfWeek) ?: ""
                val count = if (todayLessons.isEmpty()) 0 else todayLessons.split("\n").filter { it.isNotBlank() }.size

                Card(
                    modifier = Modifier.weight(1f),
                    colors = CardDefaults.cardColors(containerColor = DevoSurfaceVariant)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Icon(Icons.Default.DateRange, "Уроки", tint = PrimaryIndigo)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("Уроков сегодня", fontSize = 12.sp, color = TextSecondary)
                        Text("$count уроков", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                    }
                }

                // Homework Pending Count
                val hwCount = cObj?.homework?.values?.flatten()?.size ?: 0
                Card(
                    modifier = Modifier.weight(1f),
                    colors = CardDefaults.cardColors(containerColor = DevoSurfaceVariant)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Icon(Icons.Default.Edit, "ДЗ", tint = SecondaryEmerald)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("Заданий в классе", fontSize = 12.sp, color = TextSecondary)
                        Text("$hwCount заданий", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                    }
                }
            }
        }

        // Homework Quick-view
        item {
            Text(
                text = "⏳ Домашние задания",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary,
                modifier = Modifier.padding(vertical = 12.dp)
            )
        }

        val sortedHw = cObj?.homework?.values?.flatten()?.sortedBy { it.date } ?: emptyList()
        if (sortedHw.isEmpty()) {
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    colors = CardDefaults.cardColors(containerColor = DevoSurface),
                ) {
                    Text(
                        text = "📝 Активных домашних заданий нет!",
                        fontSize = 13.sp,
                        color = TextSecondary,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            items(sortedHw.take(5)) { item ->
                HomeworkRow(item, onChecked = { /* Check done optionally */ })
            }
        }

        // Sync Info Block
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 16.dp)
                    .border(1.dp, BorderOutline.copy(alpha = 0.3f), RoundedCornerShape(12.dp)),
                colors = CardDefaults.cardColors(containerColor = DevoSurfaceVariant.copy(alpha = 0.5f))
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Info, "Sync Info", tint = PrimaryIndigo)
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = "Если вы находитесь офлайн, вы всё равно можете свободно добавлять домашнее задание и вносить расписание. Изменения автоматически отправятся в ваш Telegram-бот при следующем клике на зеленую кнопку синхронизации!",
                        fontSize = 11.sp,
                        color = TextSecondary,
                        lineHeight = 16.sp
                    )
                }
            }
        }
    }
}

@Composable
fun HomeworkRow(item: HomeworkItemDto, onChecked: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp)
            .border(1.dp, BorderOutline.copy(alpha = 0.3f), RoundedCornerShape(12.dp)),
        colors = CardDefaults.cardColors(containerColor = DevoSurface)
    ) {
        Row(
            modifier = Modifier
                .padding(14.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.text,
                    fontSize = 14.sp,
                    color = TextPrimary,
                    fontWeight = FontWeight.Medium
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(AccentFuchsia.copy(alpha = 0.15f))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(item.date, fontSize = 10.sp, color = AccentFuchsia, fontWeight = FontWeight.Bold)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Добавлено: ${item.added_at}",
                        fontSize = 10.sp,
                        color = TextSecondary,
                        modifier = Modifier.align(Alignment.CenterVertically)
                    )
                }
            }
        }
    }
}

// ----------------------------------------------------
// SCREEN 4: Scheduler Screen (Schedules Monday - Sunday)
// ----------------------------------------------------
@Composable
fun SchedulerScreen(viewModel: AppViewModel) {
    val classObj by viewModel.currentClassObj.collectAsState()
    val userObj by viewModel.currentUserObj.collectAsState()
    val days = listOf("Понедельник", "Вторник", "Среда", "Четверг", "Пятница", "Суббота", "Воскресенье")

    val c = classObj
    val u = userObj
    val isCreator = (u != null && c != null && c.creator_id == u.user_id)

    var selectedDay by remember { mutableStateOf("Понедельник") }
    var isEditMode by remember { mutableStateOf(false) }

    val currentContent = classObj?.schedule?.get(selectedDay) ?: ""
    var editContent by remember(selectedDay, isEditMode) { mutableStateOf(currentContent) }

    Column(modifier = Modifier.fillMaxSize()) {
        // Horizontal scroll/grid of days
        ScrollableTabRow(
            selectedTabIndex = days.indexOf(selectedDay),
            containerColor = Color.Transparent,
            contentColor = PrimaryIndigo,
            edgePadding = 12.dp
        ) {
            days.forEach { day ->
                Tab(
                    selected = selectedDay == day,
                    onClick = { selectedDay = day; isEditMode = false },
                    text = { Text(day, fontSize = 12.sp, fontWeight = FontWeight.Bold) }
                )
            }
        }

        Divider(color = BorderOutline.copy(alpha = 0.3f), thickness = 1.dp)

        // Contents
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            if (isEditMode) {
                OutlinedTextField(
                    value = editContent,
                    onValueChange = { editContent = it },
                    label = { Text("Расписание уроков (Построчно)", color = TextSecondary) },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        cursorColor = PrimaryIndigo,
                        focusedBorderColor = PrimaryIndigo,
                        unfocusedBorderColor = BorderOutline
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                )
                
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Button(
                        onClick = { isEditMode = false },
                        colors = ButtonDefaults.buttonColors(containerColor = BorderOutline),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Отмена", color = TextPrimary)
                    }
                    Button(
                        onClick = {
                            viewModel.performUpdateSchedule(selectedDay, editContent)
                            isEditMode = false
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryIndigo),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Сохранить", color = Color.White)
                    }
                }
            } else {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .border(1.dp, BorderOutline.copy(alpha = 0.3f), RoundedCornerShape(16.dp)),
                    colors = CardDefaults.cardColors(containerColor = DevoSurface)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(20.dp)
                    ) {
                        Text(
                            text = "📌 $selectedDay",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = PrimaryIndigo
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        
                        if (currentContent.isBlank()) {
                            Text(
                                text = "Расписание не установлено. Нажмите карандаш снизу, чтобы написать уроки!",
                                fontSize = 13.sp,
                                color = TextSecondary,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth().padding(top = 24.dp)
                            )
                        } else {
                            Text(
                                text = currentContent,
                                fontSize = 15.sp,
                                color = TextPrimary,
                                lineHeight = 24.sp,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.size(16.dp))

                if (isCreator) {
                    Button(
                        onClick = { isEditMode = true },
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryIndigo),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                    ) {
                        Icon(Icons.Default.Edit, "Изменить", tint = Color.White)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Редактировать день")
                    }
                } else {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = DevoSurfaceVariant.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "🔒 Изменение расписания разрешено только создателю класса",
                            color = TextSecondary,
                            fontSize = 12.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp)
                        )
                    }
                }
            }
        }
    }
}

// ----------------------------------------------------
// SCREEN 5: Homework Detail and Insertion (Adding + Listing)
// ----------------------------------------------------
@Composable
fun HomeworkScreen(viewModel: AppViewModel) {
    val classObj by viewModel.currentClassObj.collectAsState()
    var isAddingNew by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize()) {
        if (isAddingNew) {
            AddHomeworkForm(
                classObj = classObj,
                onAddClick = { subject, text, date ->
                    viewModel.performAddHomework(subject, text, date) {
                        isAddingNew = false
                    }
                },
                onCancel = { isAddingNew = false }
            )
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "📝 Актуальное ДЗ",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
                Button(
                    onClick = { isAddingNew = true },
                    colors = ButtonDefaults.buttonColors(containerColor = SecondaryEmerald)
                ) {
                    Icon(Icons.Default.Add, "Добавить", tint = DevoBackground)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Создать", color = DevoBackground, fontWeight = FontWeight.Bold)
                }
            }

            Divider(color = BorderOutline.copy(alpha = 0.3f))

            val groupedHw = remember(classObj) {
                classObj?.homework ?: emptyMap()
            }

            if (groupedHw.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Default.Edit, "Empty HW", tint = TextSecondary, modifier = Modifier.size(48.dp))
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            "Домашних заданий пока нет!",
                            fontSize = 14.sp,
                            color = TextSecondary,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp)
                ) {
                    groupedHw.forEach { (subject, hwList) ->
                        item {
                            Text(
                                text = "📚 $subject",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = PrimaryIndigo,
                                modifier = Modifier.padding(top = 16.dp, bottom = 8.dp)
                            )
                        }
                        itemsIndexed(hwList) { index, homework ->
                            HomeworkItemRow(
                                item = homework,
                                onDelete = { viewModel.performDeleteHomework(subject, index) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun HomeworkItemRow(item: HomeworkItemDto, onDelete: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp)
            .border(1.dp, BorderOutline.copy(alpha = 0.3f), RoundedCornerShape(12.dp)),
        colors = CardDefaults.cardColors(containerColor = DevoSurface)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Text(
                    text = item.text,
                    fontSize = 14.sp,
                    color = TextPrimary,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onDelete, modifier = Modifier.size(24.dp)) {
                    Icon(Icons.Default.Delete, "Удалить", tint = ErrorColor.copy(alpha = 0.7f))
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(AccentFuchsia.copy(alpha = 0.15f))
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text("Срок: ${item.date}", fontSize = 11.sp, color = AccentFuchsia, fontWeight = FontWeight.Bold)
                }
                Text(
                    text = "Добавил(а): ${item.added_by.take(12)}",
                    fontSize = 10.sp,
                    color = TextSecondary
                )
            }
        }
    }
}

@Composable
fun AddHomeworkForm(
    classObj: ClassDto?,
    onAddClick: (String, String, String) -> Unit,
    onCancel: () -> Unit
) {
    var subjectInput by remember { mutableStateOf("") }
    var taskInput by remember { mutableStateOf("") }
    var dateInput by remember {
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
        mutableStateOf(today)
    }

    var dropdownExpanded by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("➕ Добавить задание", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = TextPrimary)

        // Subject picker
        Box(modifier = Modifier.fillMaxWidth()) {
            OutlinedTextField(
                value = subjectInput,
                onValueChange = { subjectInput = it },
                label = { Text("Предмет", color = TextSecondary) },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary,
                    cursorColor = PrimaryIndigo,
                    focusedBorderColor = PrimaryIndigo,
                    unfocusedBorderColor = BorderOutline
                ),
                trailingIcon = {
                    IconButton(onClick = { dropdownExpanded = true }) {
                        Icon(Icons.Default.DateRange, "Select Subject")
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )

            val subjectsList = classObj?.teachers?.keys?.toList() ?: emptyList()
            if (dropdownExpanded && subjectsList.isNotEmpty()) {
                DropdownMenu(
                    expanded = dropdownExpanded,
                    onDismissRequest = { dropdownExpanded = false },
                    modifier = Modifier.fillMaxWidth(0.9f).background(DevoSurface)
                ) {
                    subjectsList.forEach { curSubj ->
                        DropdownMenuItem(
                            text = { Text(curSubj, color = TextPrimary) },
                            onClick = {
                                subjectInput = curSubj
                                dropdownExpanded = false
                            }
                        )
                    }
                }
            }
        }

        // Task Content
        OutlinedTextField(
            value = taskInput,
            onValueChange = { taskInput = it },
            label = { Text("Что задали?", color = TextSecondary) },
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = TextPrimary,
                unfocusedTextColor = TextPrimary,
                cursorColor = PrimaryIndigo,
                focusedBorderColor = PrimaryIndigo,
                unfocusedBorderColor = BorderOutline
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(120.dp)
        )

        // Due Date
        OutlinedTextField(
            value = dateInput,
            onValueChange = { dateInput = it },
            label = { Text("Дата сдачи (ГГГГ-ММ-ДД)", color = TextSecondary) },
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = TextPrimary,
                unfocusedTextColor = TextPrimary,
                cursorColor = PrimaryIndigo,
                focusedBorderColor = PrimaryIndigo,
                unfocusedBorderColor = BorderOutline
            ),
            modifier = Modifier.fillMaxWidth()
        )

        // Actions
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Button(
                onClick = onCancel,
                colors = ButtonDefaults.buttonColors(containerColor = BorderOutline),
                modifier = Modifier.weight(1f)
            ) {
                Text("Отмена", color = TextPrimary)
            }
            Button(
                onClick = {
                    if (subjectInput.isNotBlank() && taskInput.isNotBlank() && dateInput.isNotBlank()) {
                        onAddClick(subjectInput, taskInput, dateInput)
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = SecondaryEmerald),
                modifier = Modifier.weight(1f)
            ) {
                Text("Сохранить", color = DevoBackground, fontWeight = FontWeight.Bold)
            }
        }
    }
}

// ----------------------------------------------------
// SCREEN 6: Bells And Teachers (Information Screen)
// ----------------------------------------------------
@Composable
fun BellsAndTeachersScreen(viewModel: AppViewModel) {
    val classObj by viewModel.currentClassObj.collectAsState()
    val userObj by viewModel.currentUserObj.collectAsState()
    val c = classObj
    val u = userObj
    val isCreator = (u != null && c != null && c.creator_id == u.user_id)

    var showBells by remember { mutableStateOf(true) }
    var selectedTab by remember { mutableStateOf("Звонки") } // "Звонки" or "Учителя"

    var showingAddTeacherDialog by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize()) {
        TabRow(
            selectedTabIndex = if (selectedTab == "Звонки") 0 else 1,
            containerColor = DevoSurface,
            contentColor = PrimaryIndigo
        ) {
            Tab(
                selected = selectedTab == "Звонки",
                onClick = { selectedTab = "Звонки" },
                text = { Text("🔔 Расписание звонков", fontSize = 12.sp, fontWeight = FontWeight.Bold) }
            )
            Tab(
                selected = selectedTab == "Учителя",
                onClick = { selectedTab = "Учителя" },
                text = { Text("👨‍🏫 Наш педсостав", fontSize = 12.sp, fontWeight = FontWeight.Bold) }
            )
        }

        Divider(color = BorderOutline.copy(alpha = 0.3f))

        if (selectedTab == "Звонки") {
            val bells = classObj?.bells?.toList()?.sortedBy { it.first } ?: emptyList()
            if (bells.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("Расписание звонков не настроено.", color = TextSecondary)
                }
            } else {
                LazyColumn(modifier = Modifier.padding(16.dp)) {
                    item {
                        Text(
                            text = "🔔 Тайминги учебных занятий",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary,
                            modifier = Modifier.padding(bottom = 12.dp)
                        )
                    }
                    items(bells) { (num, times) ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 5.dp)
                                .border(1.dp, BorderOutline.copy(alpha = 0.2f), RoundedCornerShape(12.dp)),
                            colors = CardDefaults.cardColors(containerColor = DevoSurface)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(PrimaryIndigo.copy(alpha = 0.15f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text("$num", color = PrimaryIndigo, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Text("Учебный урок #$num", fontSize = 14.sp, color = TextPrimary, fontWeight = FontWeight.Medium)
                                }
                                Text("${times.start} — ${times.end}", fontSize = 15.sp, color = SecondaryEmerald, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        } else {
            val teachers = classObj?.teachers?.toList() ?: emptyList()
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("👨‍🏫 Преподаватели", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                    if (isCreator) {
                        IconButton(onClick = { showingAddTeacherDialog = true }) {
                            Icon(Icons.Default.Add, "Add Teacher", tint = SecondaryEmerald)
                        }
                    }
                }

                if (!isCreator) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = DevoSurfaceVariant.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)
                    ) {
                        Text(
                            text = "🔒 Изменение списка учителей разрешено только создателю класса",
                            color = TextSecondary,
                            fontSize = 11.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth().padding(8.dp)
                        )
                    }
                }

                if (teachers.isEmpty()) {
                    Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Text("Учителя еще не добавлены.", color = TextSecondary)
                    }
                } else {
                    LazyColumn(modifier = Modifier.weight(1f)) {
                        items(teachers) { (subject, name) ->
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 5.dp)
                                    .border(1.dp, BorderOutline.copy(alpha = 0.2f), RoundedCornerShape(12.dp)),
                                colors = CardDefaults.cardColors(containerColor = DevoSurface)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(subject, fontSize = 15.sp, color = PrimaryIndigo, fontWeight = FontWeight.Bold)
                                        Text(name, fontSize = 13.sp, color = TextPrimary)
                                    }
                                    if (isCreator) {
                                        IconButton(onClick = { viewModel.performDeleteTeacher(subject) }) {
                                            Icon(Icons.Default.Delete, "Delete", tint = ErrorColor.copy(alpha = 0.7f))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showingAddTeacherDialog) {
        var subInput by remember { mutableStateOf("") }
        var nameInput by remember { mutableStateOf("") }
        Dialog(onDismissRequest = { showingAddTeacherDialog = false }) {
            Card(
                colors = CardDefaults.cardColors(containerColor = DevoSurface),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, BorderOutline, RoundedCornerShape(16.dp))
                    .padding(16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("👨‍🏫 Добавить Учителя", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                    OutlinedTextField(
                        value = subInput,
                        onValueChange = { subInput = it },
                        label = { Text("Предмет") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = nameInput,
                        onValueChange = { nameInput = it },
                        label = { Text("ФИО Преподавателя") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { showingAddTeacherDialog = false },
                            colors = ButtonDefaults.buttonColors(containerColor = BorderOutline),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Отмена", color = TextPrimary)
                        }
                        Button(
                            onClick = {
                                if (subInput.isNotBlank() && nameInput.isNotBlank()) {
                                    viewModel.performAddTeacher(subInput, nameInput)
                                    showingAddTeacherDialog = false
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = PrimaryIndigo),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Добавить", color = Color.White)
                        }
                    }
                }
            }
        }
    }
}

// ----------------------------------------------------
// SCREEN 7: My Buttons (Links and actions buttons)
// ----------------------------------------------------
@Composable
fun MyButtonsScreen(viewModel: AppViewModel) {
    val buttons by viewModel.personalButtons.collectAsState()
    var showingCreateDialog by remember { mutableStateOf(false) }

    val context = LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("🌟 Мои Быстрые Кнопки", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
            Button(
                onClick = { showingCreateDialog = true },
                colors = ButtonDefaults.buttonColors(containerColor = SecondaryEmerald)
            ) {
                Icon(Icons.Default.Add, "Создать", tint = DevoBackground)
                Spacer(modifier = Modifier.width(4.dp))
                Text("Кнопка", color = DevoBackground, fontWeight = FontWeight.Bold)
            }
        }

        Divider(color = BorderOutline.copy(alpha = 0.3f), modifier = Modifier.padding(bottom = 12.dp))

        if (buttons.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Text("У вас нет дополнительных кнопок. Создайте первую!", color = TextSecondary)
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(buttons) { button ->
                    ButtonRowItem(
                        button = button,
                        onClick = {
                            if (button.button_type == "url") {
                                val urlStr = button.content
                                var parsedUrl = urlStr
                                if (!parsedUrl.startsWith("http://") && !parsedUrl.startsWith("https://")) {
                                    parsedUrl = "https://$parsedUrl"
                                }
                                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(parsedUrl))
                                context.startActivity(intent)
                            } else {
                                Toast.makeText(context, "${button.name}:\n${button.content}", Toast.LENGTH_LONG).show()
                            }
                        },
                        onDelete = { viewModel.performDeletePersonalButton(button.button_id) }
                    )
                }
            }
        }
    }

    if (showingCreateDialog) {
        var btnName by remember { mutableStateOf("") }
        var btnContent by remember { mutableStateOf("") }
        var selectedType by remember { mutableStateOf("text") } // "text" or "url"

        Dialog(onDismissRequest = { showingCreateDialog = false }) {
            Card(
                colors = CardDefaults.cardColors(containerColor = DevoSurface),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, BorderOutline, RoundedCornerShape(16.dp))
                    .padding(16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text("🌟 Создать Личную Кнопку", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                    
                    OutlinedTextField(
                        value = btnName,
                        onValueChange = { btnName = it },
                        label = { Text("Название кнопки") },
                        modifier = Modifier.fillMaxWidth()
                    )

                    Text("Тип кнопки:", color = TextSecondary, fontSize = 13.sp)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { selectedType = "text" }
                                .background(if (selectedType == "text") PrimaryIndigo else DevoSurfaceVariant)
                                .padding(12.dp),
                            color = Color.Transparent
                        ) {
                            Text("📝 Текст", color = TextPrimary, textAlign = TextAlign.Center)
                        }

                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { selectedType = "url" }
                                .background(if (selectedType == "url") PrimaryIndigo else DevoSurfaceVariant)
                                .padding(12.dp),
                            color = Color.Transparent
                        ) {
                            Text("🔗 Ссылка", color = TextPrimary, textAlign = TextAlign.Center)
                        }
                    }

                    OutlinedTextField(
                        value = btnContent,
                        onValueChange = { btnContent = it },
                        label = { Text(if (selectedType == "url") "Адрес Веб-сайта (URL)" else "Содержимое Текста") },
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { showingCreateDialog = false },
                            colors = ButtonDefaults.buttonColors(containerColor = BorderOutline),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Отмена", color = TextPrimary)
                        }
                        Button(
                            onClick = {
                                if (btnName.isNotBlank() && btnContent.isNotBlank()) {
                                    viewModel.performAddPersonalButton(btnName, btnContent, selectedType)
                                    showingCreateDialog = false
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = SecondaryEmerald),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Сделать", color = DevoBackground, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ButtonRowItem(
    button: PersonalButtonDto,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, BorderOutline.copy(alpha = 0.3f), RoundedCornerShape(12.dp))
            .clickable { onClick() },
        colors = CardDefaults.cardColors(containerColor = DevoSurface)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (button.button_type == "url") PrimaryIndigo.copy(alpha = 0.15f) else AccentFuchsia.copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (button.button_type == "url") Icons.Default.DateRange else Icons.Default.Info,
                        contentDescription = "Type Indicator",
                        tint = if (button.button_type == "url") PrimaryIndigo else AccentFuchsia,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(button.name, fontSize = 15.sp, color = TextPrimary, fontWeight = FontWeight.SemiBold)
                    Text(
                        text = if (button.button_type == "url") "🌍 Ссылка на сайт" else "📝 Кликните чтобы просмотреть",
                        fontSize = 11.sp,
                        color = TextSecondary
                    )
                }
            }

            IconButton(onClick = onDelete, modifier = Modifier.size(28.dp)) {
                Icon(Icons.Default.Delete, "Удалить", tint = ErrorColor.copy(alpha = 0.7f))
            }
        }
    }
}

// ----------------------------------------------------
// SCREEN 8: AI Companion Chat (DEVO+ai Chatflow)
// ----------------------------------------------------
@Composable
fun AIChatScreen(viewModel: AppViewModel) {
    val messages by viewModel.chatMessages.collectAsState()
    val aiLoading by viewModel.aiLoading.collectAsState()
    
    var textInput by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Text(
            text = "🤖 Умный Помощник DEVO+ai",
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            color = TextPrimary,
            modifier = Modifier.padding(bottom = 12.dp)
        )

        Divider(color = BorderOutline.copy(alpha = 0.3f), modifier = Modifier.padding(bottom = 12.dp))

        // Chat Log Scroll
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            reverseLayout = true,
            verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.Bottom)
        ) {
            if (aiLoading) {
                item {
                    AIMessageBubble(text = "🤖 DEVO+ai печатает...", isUser = false, isTyping = true)
                }
            }

            items(messages.reversed()) { (txt, isUser) ->
                AIMessageBubble(text = txt, isUser = isUser, isTyping = false)
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // TextInput row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, BorderOutline, RoundedCornerShape(24.dp))
                .background(DevoSurface)
                .padding(horizontal = 8.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = textInput,
                onValueChange = { textInput = it },
                placeholder = { Text("Спроси меня о чем угодно...", color = TextSecondary.copy(alpha = 0.5f)) },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary,
                    cursorColor = PrimaryIndigo,
                    focusedBorderColor = Color.Transparent,
                    unfocusedBorderColor = Color.Transparent
                ),
                maxLines = 3,
                modifier = Modifier.weight(1f)
            )

            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(PrimaryIndigo)
                    .clickable {
                        if (textInput.isNotBlank()) {
                            viewModel.sendChatMessage(textInput)
                            textInput = ""
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.DateRange, // Arrow up simulator
                    contentDescription = "Send",
                    tint = Color.White,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
fun AIMessageBubble(text: String, isUser: Boolean, isTyping: Boolean) {
    val bubbleColor = if (isUser) PrimaryIndigo else DevoSurfaceVariant
    val align = if (isUser) Alignment.End else Alignment.Start
    val shape = if (isUser) {
        RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp, bottomStart = 16.dp, bottomEnd = 2.dp)
    } else {
        RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp, bottomStart = 2.dp, bottomEnd = 16.dp)
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = align
    ) {
        Box(
            modifier = Modifier
                .clip(shape)
                .background(bubbleColor)
                .border(1.dp, BorderOutline.copy(alpha = 0.3f), shape)
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Text(
                text = text,
                color = if (isTyping) SecondaryEmerald else TextPrimary,
                fontSize = 13.sp,
                lineHeight = 18.sp,
                fontWeight = if (isTyping) FontWeight.Bold else FontWeight.Normal
            )
        }
    }
}

// ----------------------------------------------------
// SCREEN 9: Admin Panel (Manage School Class Settings)
// ----------------------------------------------------
@Composable
fun AdminPanelScreen(viewModel: AppViewModel) {
    val classObj by viewModel.currentClassObj.collectAsState()
    val userObj by viewModel.currentUserObj.collectAsState()

    var classNameInput by remember(classObj) { mutableStateOf(classObj?.class_name ?: "") }
    var adminIdInput by remember { mutableStateOf("") }
    
    val context = LocalContext.current

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { viewModel.navigateTo(Screen.Dashboard) }) {
                    Icon(Icons.Default.ArrowBack, "Назад", tint = TextPrimary)
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "🛠 Управление Классом",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
            }
            Divider(color = BorderOutline.copy(alpha = 0.3f), modifier = Modifier.padding(top = 8.dp))
        }

        // Section 1: Class Name Update
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, BorderOutline.copy(alpha = 0.3f), RoundedCornerShape(16.dp)),
                colors = CardDefaults.cardColors(containerColor = DevoSurface)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        "🏫 Название Класса",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = PrimaryIndigo
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = classNameInput,
                        onValueChange = { classNameInput = it },
                        label = { Text("Название класса (например, 10А класс)", color = TextSecondary) },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary,
                            cursorColor = PrimaryIndigo,
                            focusedBorderColor = PrimaryIndigo,
                            unfocusedBorderColor = BorderOutline
                        ),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = {
                            if (classNameInput.isNotBlank()) {
                                viewModel.performUpdateClassName(classNameInput)
                                Toast.makeText(context, "Название класса обновлено!", Toast.LENGTH_SHORT).show()
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryIndigo),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Сохранить название", color = Color.White)
                    }
                }
            }
        }

        // Section 2: Manage Admin Users
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, BorderOutline.copy(alpha = 0.3f), RoundedCornerShape(16.dp)),
                colors = CardDefaults.cardColors(containerColor = DevoSurface)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        "🛡 Администраторы Класса",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = AccentFuchsia
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        "Простые пользователи не могут редактировать расписание и учителей. Добавьте код пользователя из ТГ-бота в список админов, чтобы разрешить им вносить изменения.",
                        fontSize = 11.sp,
                        color = TextSecondary,
                        lineHeight = 16.sp
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    // Existing admins
                    val adminsList = classObj?.admins ?: emptyList()
                    if (adminsList.isEmpty()) {
                        Text(
                            "Дополнительных администраторов нет.",
                            fontSize = 13.sp,
                            color = TextSecondary,
                            modifier = Modifier.padding(vertical = 8.dp)
                        )
                    } else {
                        adminsList.forEach { adminId ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(DevoSurfaceVariant)
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(adminId, color = TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                                IconButton(onClick = {
                                    viewModel.performRemoveClassAdmin(adminId)
                                    Toast.makeText(context, "Администратор удален!", Toast.LENGTH_SHORT).show()
                                }) {
                                    Icon(Icons.Default.Delete, "Удалить", tint = ErrorColor, modifier = Modifier.size(20.dp))
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Divider(color = BorderOutline.copy(alpha = 0.3f))
                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedTextField(
                        value = adminIdInput,
                        onValueChange = { adminIdInput = it.uppercase(Locale.ROOT) },
                        label = { Text("ID нового Администратора", color = TextSecondary) },
                        placeholder = { Text("Например: USR12345") },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary,
                            cursorColor = AccentFuchsia,
                            focusedBorderColor = AccentFuchsia,
                            unfocusedBorderColor = BorderOutline
                        ),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = {
                            if (adminIdInput.isNotBlank()) {
                                viewModel.performAddClassAdmin(adminIdInput)
                                adminIdInput = ""
                                Toast.makeText(context, "Администратор добавлен!", Toast.LENGTH_SHORT).show()
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = AccentFuchsia),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Добавить администратора", color = Color.White)
                    }
                }
            }
        }

        // Section 3: Dangerous Actions
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, ErrorColor.copy(alpha = 0.4f), RoundedCornerShape(16.dp)),
                colors = CardDefaults.cardColors(containerColor = DevoSurface)
            ) {
                var confirmDialogType by remember { mutableStateOf<String?>(null) } // "schedule", "teachers", "homework"
                
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        "🚨 Опасная Зона (Сброс данных)",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = ErrorColor
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    Button(
                        onClick = { confirmDialogType = "schedule" },
                        colors = ButtonDefaults.buttonColors(containerColor = ErrorColor.copy(alpha = 0.2f)),
                        modifier = Modifier.fillMaxWidth().border(1.dp, ErrorColor, RoundedCornerShape(8.dp))
                    ) {
                        Text("Очистить все расписание", color = ErrorColor)
                    }
                    Spacer(modifier = Modifier.height(8.dp))

                    Button(
                        onClick = { confirmDialogType = "teachers" },
                        colors = ButtonDefaults.buttonColors(containerColor = ErrorColor.copy(alpha = 0.2f)),
                        modifier = Modifier.fillMaxWidth().border(1.dp, ErrorColor, RoundedCornerShape(8.dp))
                    ) {
                        Text("Очистить список учителей", color = ErrorColor)
                    }
                    Spacer(modifier = Modifier.height(8.dp))

                    Button(
                        onClick = { confirmDialogType = "homework" },
                        colors = ButtonDefaults.buttonColors(containerColor = ErrorColor.copy(alpha = 0.2f)),
                        modifier = Modifier.fillMaxWidth().border(1.dp, ErrorColor, RoundedCornerShape(8.dp))
                    ) {
                        Text("Удалить все домашние задания", color = ErrorColor)
                    }
                }

                // Confirm Dialog for resets
                if (confirmDialogType != null) {
                    val alertText = when (confirmDialogType) {
                        "schedule" -> "Вы действительно хотите полностью очистить расписание на все 7 дней?"
                        "teachers" -> "Вы действительно хотите полностью стереть всех учителей класса?"
                        else -> "Вы действительно хотите стереть абсолютно всё домашнее задание?"
                    }

                    Dialog(onDismissRequest = { confirmDialogType = null }) {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = DevoSurface),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, ErrorColor, RoundedCornerShape(16.dp))
                                .padding(16.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Text("⚠️ Подтверждение", color = ErrorColor, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                                Text(alertText, color = TextPrimary, fontSize = 14.sp, textAlign = TextAlign.Center)

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Button(
                                        onClick = { confirmDialogType = null },
                                        colors = ButtonDefaults.buttonColors(containerColor = BorderOutline),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("Отмена", color = TextPrimary)
                                    }
                                    Button(
                                        onClick = {
                                            when (confirmDialogType) {
                                                "schedule" -> {
                                                    val daysList = listOf("Понедельник", "Вторник", "Среда", "Четверг", "Пятница", "Суббота", "Воскресенье")
                                                    daysList.forEach { day ->
                                                        viewModel.performUpdateSchedule(day, "")
                                                    }
                                                    Toast.makeText(context, "Расписание полностью очищено!", Toast.LENGTH_SHORT).show()
                                                }
                                                "teachers" -> {
                                                    val oldTeachers = classObj?.teachers ?: emptyMap()
                                                    oldTeachers.keys.forEach { subject ->
                                                        viewModel.performDeleteTeacher(subject)
                                                    }
                                                    Toast.makeText(context, "Список преподавателей удален!", Toast.LENGTH_SHORT).show()
                                                }
                                                "homework" -> {
                                                    val homeworkMap = classObj?.homework ?: emptyMap()
                                                    homeworkMap.forEach { (subject, list) ->
                                                        for (i in list.indices.reversed()) {
                                                            viewModel.performDeleteHomework(subject, i)
                                                        }
                                                    }
                                                    Toast.makeText(context, "Список домашних заданий очищен!", Toast.LENGTH_SHORT).show()
                                                }
                                            }
                                            confirmDialogType = null
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = ErrorColor),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("Да, стереть", color = Color.White)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        item {
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

// ----------------------------------------------------
// SCREEN 10: Developer Panel (System Dashboard & Raw DB Edit)
// ----------------------------------------------------
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DeveloperPanelScreen(viewModel: AppViewModel) {
    val allClasses by viewModel.allClassesObj.collectAsState()
    val allUsers by viewModel.allUsersObj.collectAsState()
    
    val moshi = remember {
        com.squareup.moshi.Moshi.Builder()
            .addLast(com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory())
            .build()
    }
    
    var classesJsonInput by remember { mutableStateOf("") }
    var usersJsonInput by remember { mutableStateOf("") }
    
    var activeTab by remember { mutableStateOf("Статистика") } // "Статистика", "Классы JSON", "Юзеры JSON"
    
    val context = LocalContext.current

    LaunchedEffect(Unit) {
        viewModel.loadDeveloperCollections()
    }

    // Populate editors when collections change or tab changes
    LaunchedEffect(allClasses, allUsers, activeTab) {
        if (activeTab == "Классы JSON") {
            classesJsonInput = try {
                android.util.Log.d("DevPanel", "Formatting classes json")
                val type = com.squareup.moshi.Types.newParameterizedType(Map::class.java, String::class.java, ClassDto::class.java)
                val adapter = moshi.adapter<Map<String, ClassDto>>(type)
                adapter.indent("  ").toJson(allClasses) ?: ""
            } catch (e: Exception) {
                ""
            }
        } else if (activeTab == "Юзеры JSON") {
            usersJsonInput = try {
                android.util.Log.d("DevPanel", "Formatting users json")
                val type = com.squareup.moshi.Types.newParameterizedType(Map::class.java, java.lang.String::class.java, UserDto::class.java)
                val adapter = moshi.adapter<Map<String, UserDto>>(type)
                adapter.indent("  ").toJson(allUsers) ?: ""
            } catch (e: Exception) {
                ""
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = { viewModel.navigateTo(Screen.Setup) }) {
                Icon(Icons.Default.ArrowBack, "Назад", tint = TextPrimary)
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "⚙️ Панель Разработчика CRM",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )
        }

        // Sub-tabs for developer
        TabRow(
            selectedTabIndex = when (activeTab) {
                "Статистика" -> 0
                "Классы JSON" -> 1
                else -> 2
            },
            containerColor = DevoSurface,
            contentColor = SecondaryEmerald
        ) {
            Tab(
                selected = activeTab == "Статистика",
                onClick = { activeTab = "Статистика" },
                text = { Text("📊 Статы", fontSize = 11.sp, fontWeight = FontWeight.Bold) }
            )
            Tab(
                selected = activeTab == "Классы JSON",
                onClick = { activeTab = "Классы JSON" },
                text = { Text("📁 Classes БД", fontSize = 11.sp, fontWeight = FontWeight.Bold) }
            )
            Tab(
                selected = activeTab == "Юзеры JSON",
                onClick = { activeTab = "Юзеры JSON" },
                text = { Text("👥 Users БД", fontSize = 11.sp, fontWeight = FontWeight.Bold) }
            )
        }

        Divider(color = BorderOutline.copy(alpha = 0.3f))

        when (activeTab) {
            "Статистика" -> {
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = DevoSurfaceVariant.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text("🌐 Системная диагностика", color = SecondaryEmerald, fontWeight = FontWeight.Bold)
                                Spacer(modifier = Modifier.height(8.dp))
                                Text("Всего классов в Supabase: ${allClasses.size}", color = TextPrimary)
                                Text("Всего пользователей: ${allUsers.size}", color = TextPrimary)
                                Spacer(modifier = Modifier.height(12.dp))
                                Button(
                                    onClick = {
                                        viewModel.loadDeveloperCollections()
                                        Toast.makeText(context, "Коллекции обновлены!", Toast.LENGTH_SHORT).show()
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = SecondaryEmerald),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("Обновить списки", color = DevoBackground, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    item {
                        Text("🏫 Активные Классы в системе", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    }

                    if (allClasses.isEmpty()) {
                        item {
                            Text("Классы не загружены. Нажмите кнопку выше для синхронизации.", color = TextSecondary, fontSize = 12.sp)
                        }
                    } else {
                        items(allClasses.toList()) { (classCode, cl) ->
                            Card(
                                colors = CardDefaults.cardColors(containerColor = DevoSurface),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, BorderOutline.copy(alpha = 0.2f), RoundedCornerShape(12.dp))
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text("Название: ${cl.class_name} ($classCode)", color = PrimaryIndigo, fontWeight = FontWeight.Bold)
                                    Text("Код Создателя: ${cl.creator_id ?: "Отсутствует"}", color = TextSecondary, fontSize = 12.sp)
                                    Text("Уроков настроено: ${cl.schedule.values.count { it.isNotBlank() }} дн.", color = TextSecondary, fontSize = 12.sp)
                                    Text("Учителей добавлено: ${cl.teachers.size}", color = TextSecondary, fontSize = 12.sp)
                                    Text("Заданий по ДЗ: ${cl.homework.values.flatten().size}", color = TextSecondary, fontSize = 12.sp)
                                    Text("Соадмины: ${cl.admins.joinToString()}", color = TextSecondary, fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }
            }

            "Классы JSON" -> {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(16.dp)
                ) {
                    Text(
                        text = "✏️ JSON Редактор Классов DB",
                        color = SecondaryEmerald,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(bottom = 6.dp)
                    )
                    OutlinedTextField(
                        value = classesJsonInput,
                        onValueChange = { classesJsonInput = it },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary,
                            cursorColor = SecondaryEmerald,
                            focusedBorderColor = SecondaryEmerald,
                            unfocusedBorderColor = BorderOutline
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        textStyle = androidx.compose.ui.text.TextStyle(
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp
                        )
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = {
                            try {
                                val type = com.squareup.moshi.Types.newParameterizedType(Map::class.java, String::class.java, ClassDto::class.java)
                                val adapter = moshi.adapter<Map<String, ClassDto>>(type)
                                val parsed = adapter.fromJson(classesJsonInput)
                                if (parsed != null) {
                                    viewModel.performDeveloperUpdateClasses(parsed)
                                    Toast.makeText(context, "БД классов заменена и засинхронизирована в Supabase!", Toast.LENGTH_SHORT).show()
                                } else {
                                    Toast.makeText(context, "Не удалось спарсить JSON класса (null результат)", Toast.LENGTH_SHORT).show()
                                }
                            } catch (e: Exception) {
                                Toast.makeText(context, "Ошибка валидации JSON: ${e.message}", Toast.LENGTH_LONG).show()
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = SecondaryEmerald),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Сохранить и Записать БД", color = DevoBackground, fontWeight = FontWeight.Bold)
                    }
                }
            }

            "Юзеры JSON" -> {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(16.dp)
                ) {
                    Text(
                        text = "✏️ JSON Редактор Пользователей DB",
                        color = AccentFuchsia,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(bottom = 6.dp)
                    )
                    OutlinedTextField(
                        value = usersJsonInput,
                        onValueChange = { usersJsonInput = it },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary,
                            cursorColor = AccentFuchsia,
                            focusedBorderColor = AccentFuchsia,
                            unfocusedBorderColor = BorderOutline
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        textStyle = androidx.compose.ui.text.TextStyle(
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp
                        )
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = {
                            try {
                                val type = com.squareup.moshi.Types.newParameterizedType(Map::class.java, String::class.java, UserDto::class.java)
                                val adapter = moshi.adapter<Map<String, UserDto>>(type)
                                val parsed = adapter.fromJson(usersJsonInput)
                                if (parsed != null) {
                                    viewModel.performDeveloperUpdateUsers(parsed)
                                    Toast.makeText(context, "БД пользователей заменена и засинхронизирована!", Toast.LENGTH_SHORT).show()
                                } else {
                                    Toast.makeText(context, "Не удалось спарсить JSON юзеров (null результат)", Toast.LENGTH_SHORT).show()
                                }
                            } catch (e: Exception) {
                                Toast.makeText(context, "Ошибка валидации JSON: ${e.message}", Toast.LENGTH_LONG).show()
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = AccentFuchsia),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Сохранить и Записать БД", color = Color.White)
                    }
                }
            }
        }
    }
}
