package com.example.cocwidget.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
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
    onDismiss: () -> Unit
) {
    val clipboardManager = LocalClipboardManager.current
    var jsonText by remember { mutableStateOf(currentJson) }
    
    // Derived state for payload size
    val payloadSizeKb = (jsonText.length * 1.0 / 1024).let { "%.2f KB".format(it) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0F172A)) // Dark background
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
                        .background(Color(0xFF1E293B), CircleShape)
                ) {
                    Icon(Icons.Outlined.ArrowBack, contentDescription = "Back", tint = Color.White)
                }

                IconButton(
                    onClick = { /* Toggle Theme? */ },
                    modifier = Modifier
                        .size(48.dp)
                        .background(Color(0xFF1E293B), CircleShape)
                ) {
                   Icon(
                        Icons.Default.Settings, 
                        contentDescription = "Theme", 
                        tint = Color.White
                    )
                }
            }

            Spacer(modifier = Modifier.height(32.dp))

            // Title
            Text(
                "Json Sync",
                style = MaterialTheme.typography.displaySmall,
                color = Color.White,
                fontWeight = FontWeight.Bold
            )
            Text(
                "Synchronize your village using JSON protocols.",
                style = MaterialTheme.typography.bodyMedium,
                color = Color(0xFF94A3B8), // Slate-400
                modifier = Modifier.padding(top = 8.dp)
            )

            Spacer(modifier = Modifier.height(32.dp))

            // Code Editor Box
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF0B1120)), // Darker inner bg
                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF1E293B))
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
                            color = Color(0xFF1E293B),
                            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF334155))
                        ) {
                            Text(
                                "READY TO SYNC",
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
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
                                        color = Color(0xFF475569)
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
                                    color = Color(0xFFE2E8F0) // Slate-200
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
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1E293B)),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 16.dp),
                             border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF334155))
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
                    value = payloadSizeKb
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
                // Icon?
                 Icon(Icons.Default.CheckCircle, contentDescription = null, tint = Color.White) // Using CheckCircle instead for "Update" feel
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
                Icon(Icons.Default.Lock, contentDescription = null, tint = Color(0xFF64748B), modifier = Modifier.size(14.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    "PRIVACY GUARANTEED",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFF64748B),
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
    showCheck: Boolean = false
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = Color(0xFF0B1120)),
        shape = RoundedCornerShape(16.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF1E293B))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                label,
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xFF64748B),
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    value,
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White,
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
