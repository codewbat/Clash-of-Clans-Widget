package com.example.cocwidget.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Brightness4
import androidx.compose.material.icons.filled.Brightness7
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun ImportHubScreen(
    currentJson: String,
    onJsonChange: (String) -> Unit,
    onSync: () -> Unit,
    onDismiss: () -> Unit,
    isDarkTheme: Boolean
) {
    val clipboardManager = LocalClipboardManager.current
    var jsonText by remember { mutableStateOf(currentJson) }
    // var isDarkTheme by remember { mutableStateOf(false) } // Removed local state
    
    // Theme Colors
    val backgroundColor = if (isDarkTheme) Color(0xFF0F172A) else Color(0xFFF8FAFC)
    val cardColor = if (isDarkTheme) Color(0xFF0B1120) else Color.White
    val borderColor = if (isDarkTheme) Color(0xFF1E293B) else Color(0xFFE2E8F0)
    val textColor = if (isDarkTheme) Color.White else Color(0xFF0F172A)
    val subTextColor = if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B)
    val buttonColor = if (isDarkTheme) Color(0xFF1E293B) else Color(0xFF0F172A)
    val iconBgColor = if (isDarkTheme) Color(0xFF1E293B) else Color.White
    val iconTint = if (isDarkTheme) Color.White else Color(0xFF1E293B)
    val editorTextColor = if (isDarkTheme) Color(0xFFE2E8F0) else Color(0xFF0F172A)
    val lineNumberColor = if (isDarkTheme) Color(0xFF475569) else Color(0xFF94A3B8)

    // Derived state for payload size
    val payloadSizeKb = (jsonText.length * 1.0 / 1024).let { "%.2f KB".format(it) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(backgroundColor)
            .padding(24.dp)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(48.dp)
                        .background(iconBgColor, CircleShape)
                        .border(1.dp, borderColor, CircleShape)
                ) {
                    Icon(Icons.Outlined.ArrowBack, contentDescription = "Back", tint = iconTint)
                }

                IconButton(
                    onClick = { /* Toggle Theme? (Global now) */ }, // Optional: Could disable or remove this button since it's redundant
                    enabled = false, // Disable since global switch is on Dashboard
                    modifier = Modifier
                        .size(48.dp)
                        .background(iconBgColor.copy(alpha = 0.5f), CircleShape) // Dimmed
                        .border(1.dp, borderColor.copy(alpha = 0.5f), CircleShape)
                ) {
                   Icon(
                        if (isDarkTheme) Icons.Default.Brightness7 else Icons.Default.Brightness4, 
                        contentDescription = "Theme", 
                        tint = iconTint.copy(alpha = 0.5f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(32.dp))

            // Title
            Text(
                "Json Sync",
                style = MaterialTheme.typography.displaySmall,
                color = textColor,
                fontWeight = FontWeight.Bold
            )
            Text(
                "Synchronize your village using JSON protocols.",
                style = MaterialTheme.typography.bodyMedium,
                color = subTextColor,
                modifier = Modifier.padding(top = 8.dp)
            )

            Spacer(modifier = Modifier.height(32.dp))

            // Code Editor Box
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = cardColor),
                border = androidx.compose.foundation.BorderStroke(1.dp, borderColor)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    // Window Controls & Badge
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Box(modifier = Modifier.size(12.dp).background(Color(0xFFEF4444), CircleShape)) // Red
                            Box(modifier = Modifier.size(12.dp).background(Color(0xFFEAB308), CircleShape)) // Yellow
                            Box(modifier = Modifier.size(12.dp).background(Color(0xFF22C55E), CircleShape)) // Green
                        }

                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (isDarkTheme) Color(0xFF1E293B) else Color(0xFFF1F5F9),
                            border = androidx.compose.foundation.BorderStroke(1.dp, borderColor)
                        ) {
                            Text(
                                "READY TO SYNC",
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                style = MaterialTheme.typography.labelSmall,
                                color = subTextColor,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Editor Area
                    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        Row(modifier = Modifier.fillMaxSize()) {
                            // Line Numbers
                            Column(modifier = Modifier.padding(end = 16.dp)) {
                                (1..15).forEach { i ->
                                    Text(
                                        text = "%02d".format(i),
                                        style = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 14.sp),
                                        color = lineNumberColor
                                    )
                                }
                            }
                            
                            // Text Input
                            BasicTextField(
                                value = jsonText,
                                onValueChange = { 
                                    jsonText = it
                                    onJsonChange(it)
                                },
                                textStyle = TextStyle(
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 14.sp,
                                    color = editorTextColor
                                ),
                                cursorBrush = SolidColor(Color(0xFF3B82F6)),
                                modifier = Modifier.fillMaxSize()
                            )
                        }

                        // Paste Button (Floating)
                        Button(
                            onClick = { 
                                clipboardManager.getText()?.text?.let { 
                                    jsonText = it
                                    onJsonChange(it)
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = buttonColor),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 16.dp),
                             border = androidx.compose.foundation.BorderStroke(1.dp, borderColor)
                        ) {
                            Icon(Icons.Default.ContentPaste, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("PASTE FROM CLIPBOARD", color = Color.White, fontSize = 12.sp)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Stats Row
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                // Payload Size
                StatsCard(
                    modifier = Modifier.weight(1f),
                    label = "PAYLOAD SIZE",
                    value = payloadSizeKb,
                    cardColor = cardColor,
                    borderColor = borderColor,
                    textColor = textColor,
                    labelColor = subTextColor
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Sync Button
            Button(
                onClick = onSync,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF3B82F6) // Blue-500
                )
            ) {
                 Icon(Icons.Default.CheckCircle, contentDescription = null, tint = Color.White) 
                 Spacer(modifier = Modifier.width(8.dp))
                Text("Sync & Update Hub", fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Privacy Footer
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.Lock, contentDescription = null, tint = subTextColor, modifier = Modifier.size(14.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    "PRIVACY GUARANTEED",
                    style = MaterialTheme.typography.labelSmall,
                    color = subTextColor,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
            }
        }
    }
}

@Composable
fun StatsCard(
    modifier: Modifier = Modifier,
    label: String,
    value: String,
    showCheck: Boolean = false,
    cardColor: Color,
    borderColor: Color,
    textColor: Color,
    labelColor: Color
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = cardColor),
        shape = RoundedCornerShape(16.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, borderColor)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                label,
                style = MaterialTheme.typography.labelSmall,
                color = labelColor,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    value,
                    style = MaterialTheme.typography.titleLarge,
                    color = textColor,
                    fontWeight = FontWeight.Normal
                )
                if (showCheck) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Icon(
                        Icons.Default.CheckCircle, 
                        contentDescription = null, 
                        tint = Color(0xFF22C55E), // Green
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}
