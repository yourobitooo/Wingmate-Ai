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
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("WingMate AI", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                        Text("∞ Unlimited Credits", color = Color(0xFF34D399), fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    }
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
                0 -> ReplyScreen(vm) { text -> copyToClipboard(context, text) }
                1 -> OpenersScreen(vm) { text -> copyToClipboard(context, text) }
                2 -> KeyboardSetupScreen()
                3 -> SavedScreen(vm) { text -> copyToClipboard(context, text) }
            }
        }
    }
}

@Composable
private fun ReplyScreen(vm: WingMateViewModel, onCopy: (String) -> Unit) {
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
                                vm.generateReplies()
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
                onClick = { vm.generateReplies() },
                modifier = Modifier.fillMaxWidth().height(48.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text("Generate 3 Replies (0 credits • #${vm.totalGenerated})", fontWeight = FontWeight.Bold)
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
private fun OpenersScreen(vm: WingMateViewModel, onCopy: (String) -> Unit) {
    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(vertical = 12.dp)) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Match", "Revive", "Pickup").forEach { cat ->
                    FilterChip(
                        selected = vm.openerCategory == cat,
                        onClick = {
                            vm.openerCategory = cat
                            vm.generateOpeners()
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
            Button(onClick = { vm.generateOpeners() }, modifier = Modifier.fillMaxWidth()) {
                Text("Generate 3 Openers")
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
private fun KeyboardSetupScreen() {
    val context = LocalContext.current
    val scannerOn = ChatScannerAccessibilityService.isRunning()
    Column(verticalArrangement = Arrangement.spacedBy(14.dp), modifier = Modifier.padding(vertical = 12.dp)) {
        Text("Connect WingMate Keyboard", fontSize = 18.sp, fontWeight = FontWeight.Bold)
        Text("Enable the keyboard and tap ✦ Scan & Reply inside WhatsApp, Instagram, Hinge, or Tinder.", fontSize = 13.sp, color = Color(0xFF94A3B8))

        Button(
            onClick = { context.startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS)) },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("1. Enable WingMate Keyboard")
        }
        OutlinedButton(
            onClick = {
                val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
                imm.showInputMethodPicker()
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("2. Select WingMate as Active Keyboard")
        }
        OutlinedButton(
            onClick = { context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(if (scannerOn) "3. Chat Scanner Active ✓" else "3. Enable Chat Scanner (Optional)")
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
