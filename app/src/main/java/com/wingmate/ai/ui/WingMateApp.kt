package com.wingmate.ai.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.view.inputmethod.InputMethodManager
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.wingmate.ai.ChatScannerAccessibilityService
import com.wingmate.ai.ReplyOption
import com.wingmate.ai.WingMateEngine
import com.wingmate.ai.WingMateViewModel

private val AccentGradient = Brush.linearGradient(
    colors = listOf(Color(0xFFFF4D6D), Color(0xFF8B5CF6))
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WingMateApp(vm: WingMateViewModel) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("wingmate_prefs", Context.MODE_PRIVATE) }
    var language by remember { mutableStateOf(prefs.getString("language", "EN") ?: "EN") }
    var kbScale by remember { mutableFloatStateOf(prefs.getFloat("keyboard_scale", 1.0f)) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("WingMate AI", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                        Text("∞ Unlimited • $language", color = Color(0xFF34D399), fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    }
                },
                actions = {
                    FilterChip(
                        selected = language == "Hinglish",
                        onClick = {
                            language = if (language == "EN") "Hinglish" else "EN"
                            prefs.edit().putString("language", language).apply()
                            vm.replies.clear()
                            vm.replies.addAll(WingMateEngine.generateReplies(vm.chatInput, vm.selectedTone, vm.intensity, language))
                            vm.openers.clear()
                            vm.openers.addAll(WingMateEngine.generateOpeners(vm.openerCategory, vm.openerDetail, vm.selectedTone, language))
                        },
                        label = { Text(if (language == "Hinglish") "Hinglish" else "EN", fontSize = 11.sp) },
                        modifier = Modifier.padding(end = 8.dp)
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color(0xFF0A0A12))
            )
        },
        bottomBar = {
            NavigationBar(containerColor = Color(0xFF131320)) {
                NavigationBarItem(
                    selected = vm.activeTab == 0,
                    onClick = { vm.activeTab = 0 },
                    icon = { Icon(Icons.Default.Chat, contentDescription = "Reply") },
                    label = { Text("Reply") }
                )
                NavigationBarItem(
                    selected = vm.activeTab == 1,
                    onClick = { vm.activeTab = 1 },
                    icon = { Icon(Icons.Default.AutoAwesome, contentDescription = "Openers") },
                    label = { Text("Openers") }
                )
                NavigationBarItem(
                    selected = vm.activeTab == 2,
                    onClick = { vm.activeTab = 2 },
                    icon = { Icon(Icons.Default.Keyboard, contentDescription = "Keyboard") },
                    label = { Text("Keyboard") }
                )
                NavigationBarItem(
                    selected = vm.activeTab == 3,
                    onClick = { vm.activeTab = 3 },
                    icon = { Icon(Icons.Default.Bookmark, contentDescription = "Saved") },
                    label = { Text("Saved") }
                )
            }
        }
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp)) {
            when (vm.activeTab) {
                0 -> ReplyScreen(vm, language) { text -> copyToClipboard(context, text) }
                1 -> OpenersScreen(vm, language) { text -> copyToClipboard(context, text) }
                2 -> KeyboardSetupScreen(
                    kbScale = kbScale,
                    onScaleChange = {
                        kbScale = it
                        prefs.edit().putFloat("keyboard_scale", it).apply()
                    },
                    language = language,
                    onLanguageChange = {
                        language = it
                        prefs.edit().putString("language", it).apply()
                    }
                )
                3 -> SavedScreen(vm) { text -> copyToClipboard(context, text) }
            }
        }
    }
}

@Composable
private fun ReplyScreen(vm: WingMateViewModel, language: String, onCopy: (String) -> Unit) {
    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(vertical = 12.dp)) {
        item {
            OutlinedTextField(
                value = vm.chatInput,
                onValueChange = { vm.chatInput = it },
                label = { Text("Paste their message") },
                modifier = Modifier.fillMaxWidth(),
                minLines = 3
            )
        }
        item {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                WingMateEngine.tones.forEach { tone ->
                    val selected = tone == vm.selectedTone
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(if (selected) AccentGradient else Brush.linearGradient(listOf(Color(0xFF1B1B2D), Color(0xFF1B1B2D))))
                            .clickable {
                                vm.selectedTone = tone
                                vm.replies.clear()
                                vm.replies.addAll(WingMateEngine.generateReplies(vm.chatInput, tone, vm.intensity, language))
                                vm.totalGenerated++
                            }
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Text(tone, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF131320))) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Interest Score", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Text("${vm.interest.score}% • ${vm.interest.verdict}", color = Color(0xFF34D399), fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                    Spacer(Modifier.height(6.dp))
                    LinearProgressIndicator(
                        progress = { vm.interest.score / 100f },
                        modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(8.dp))
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(vm.interest.tip, color = Color(0xFF94A3B8), fontSize = 12.sp)
                }
            }
        }
        item {
            Button(
                onClick = {
                    vm.replies.clear()
                    vm.replies.addAll(WingMateEngine.generateReplies(vm.chatInput, vm.selectedTone, vm.intensity, language))
                    vm.totalGenerated++
                },
                modifier = Modifier.fillMaxWidth().height(48.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text("Generate 3 $language Replies (#${vm.totalGenerated})", fontWeight = FontWeight.Bold)
            }
        }
        items(vm.replies) { opt ->
            ReplyCard(
                option = opt,
                isSaved = vm.savedLines.contains(opt.text),
                onCopy = { onCopy(opt.text) },
                onSave = { vm.toggleSave(opt.text) }
            )
        }
    }
}

@Composable
private fun OpenersScreen(vm: WingMateViewModel, language: String, onCopy: (String) -> Unit) {
    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(vertical = 12.dp)) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Match", "Revive", "Pickup").forEach { cat ->
                    FilterChip(
                        selected = vm.openerCategory == cat,
                        onClick = {
                            vm.openerCategory = cat
                            vm.openers.clear()
                            vm.openers.addAll(WingMateEngine.generateOpeners(cat, vm.openerDetail, vm.selectedTone, language))
                            vm.totalGenerated++
                        },
                        label = { Text(cat) }
                    )
                }
            }
        }
        item {
            OutlinedTextField(
                value = vm.openerDetail,
                onValueChange = { vm.openerDetail = it },
                label = { Text("Detail about them (optional)") },
                modifier = Modifier.fillMaxWidth()
            )
        }
        item {
            Button(
                onClick = {
                    vm.openers.clear()
                    vm.openers.addAll(WingMateEngine.generateOpeners(vm.openerCategory, vm.openerDetail, vm.selectedTone, language))
                    vm.totalGenerated++
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Generate 3 $language Openers")
            }
        }
        items(vm.openers) { opt ->
            ReplyCard(
                option = opt,
                isSaved = vm.savedLines.contains(opt.text),
                onCopy = { onCopy(opt.text) },
                onSave = { vm.toggleSave(opt.text) }
            )
        }
    }
}

@Composable
private fun KeyboardSetupScreen(
    kbScale: Float,
    onScaleChange: (Float) -> Unit,
    language: String,
    onLanguageChange: (String) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var scannerOn by remember { mutableStateOf(ChatScannerAccessibilityService.isRunning()) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                scannerOn = ChatScannerAccessibilityService.isRunning()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(vertical = 12.dp)) {
        item {
            Text("Keyboard & Permissions", fontSize = 18.sp, fontWeight = FontWeight.Bold)
        }

        // Screen-Reading Permission Card
        item {
            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF131320))) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Screen Chat Reading Permission", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Text(
                            if (scannerOn) "Active ✓" else "Off",
                            color = if (scannerOn) Color(0xFF34D399) else Color(0xFFFBBF24),
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                    }
                    Text(
                        "Allows WingMate's keyboard button to read only the visible chat bubbles when you tap ✦ Scan. Passwords and OTP fields are always skipped, and nothing leaves your phone.",
                        fontSize = 12.sp,
                        color = Color(0xFF94A3B8)
                    )
                    Button(
                        onClick = { context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(if (scannerOn) "Manage Screen Reading Permission" else "Allow Screen Chat Reading")
                    }
                }
            }
        }

        // Keyboard Size Adjustment Card
        item {
            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF131320))) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Keyboard Size", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Text("${(kbScale * 100).toInt()}%", color = Color(0xFFFF4D6D), fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                    Slider(
                        value = kbScale,
                        onValueChange = onScaleChange,
                        valueRange = 0.8f..1.35f,
                        steps = 10
                    )
                    Text("You can also resize live anytime with the − and + buttons right on the keyboard toolbar.", fontSize = 11.sp, color = Color(0xFF94A3B8))
                }
            }
        }

        // Default Language Card
        item {
            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF131320))) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Reply Language", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = language == "EN", onClick = { onLanguageChange("EN") }, label = { Text("English") })
                        FilterChip(selected = language == "Hinglish", onClick = { onLanguageChange("Hinglish") }, label = { Text("Hinglish") })
                    }
                }
            }
        }

        item {
            Button(
                onClick = { context.startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS)) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("1. Enable WingMate Keyboard")
            }
        }
        item {
            OutlinedButton(
                onClick = {
                    val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
                    imm.showInputMethodPicker()
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("2. Select WingMate as Active Keyboard")
            }
        }
    }
}

@Composable
private fun SavedScreen(vm: WingMateViewModel, onCopy: (String) -> Unit) {
    if (vm.savedLines.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("No saved lines yet.", color = Color(0xFF94A3B8))
        }
    } else {
        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(vertical = 12.dp)) {
            items(vm.savedLines) { line ->
                ReplyCard(
                    option = ReplyOption(line, "Saved line"),
                    isSaved = true,
                    onCopy = { onCopy(line) },
                    onSave = { vm.toggleSave(line) }
                )
            }
        }
    }
}

@Composable
private fun ReplyCard(option: ReplyOption, isSaved: Boolean, onCopy: () -> Unit, onSave: () -> Unit) {
    Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF131320)), shape = RoundedCornerShape(16.dp)) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(option.text, fontSize = 14.sp, fontWeight = FontWeight.Medium)
            Text(option.tip, fontSize = 11.sp, color = Color(0xFF94A3B8))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onCopy, modifier = Modifier.weight(1f), shape = RoundedCornerShape(10.dp)) {
                    Text("Copy", fontSize = 12.sp)
                }
                OutlinedButton(onClick = onSave, shape = RoundedCornerShape(10.dp)) {
                    Text(if (isSaved) "Saved" else "Save", fontSize = 12.sp)
                }
            }
        }
    }
}

private fun copyToClipboard(context: Context, text: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    cm.setPrimaryClip(ClipData.newPlainText("WingMate Reply", text))
    Toast.makeText(context, "Copied!", Toast.LENGTH_SHORT).show()
}
