package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.BOOTSTRAP_ADMIN_EMAIL
import com.example.data.GoogleSignInActionButton
import com.example.ui.components.BrandLogo
import com.example.ui.components.DemoModeBanner
import com.example.ui.components.StatusChip
import com.example.ui.components.ToastBanner

@Composable
fun LiveAuthScreen(
    isDarkTheme: Boolean,
    authMessage: String?,
    authIsError: Boolean,
    onToggleTheme: () -> Unit,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
    onDismissMessage: () -> Unit,
    onBrowsePublic: (() -> Unit)? = null
) {
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing
    ) { padding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            val isWide = maxWidth >= 840.dp
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    BrandLogo(size = 42.dp)
                    IconButton(
                        onClick = onToggleTheme,
                        modifier = Modifier.testTag("auth_theme_toggle")
                    ) {
                        Icon(
                            imageVector = if (isDarkTheme) Icons.Filled.LightMode else Icons.Filled.DarkMode,
                            contentDescription = "Switch Light or Dark theme"
                        )
                    }
                }

                ToastBanner(
                    message = authMessage,
                    isError = authIsError,
                    onDismiss = onDismissMessage
                )

                val scroll = rememberScrollState()
                if (isWide) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(scroll)
                            .padding(horizontal = 32.dp, vertical = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(32.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AuthHeroCard(modifier = Modifier.weight(1.1f))
                        GoogleSignInCard(
                            onAuthSuccess = onAuthSuccess,
                            onAuthError = onAuthError,
                            onBrowsePublic = onBrowsePublic,
                            modifier = Modifier.weight(0.9f)
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(scroll)
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        AuthHeroCard(modifier = Modifier.fillMaxWidth())
                        GoogleSignInCard(
                            onAuthSuccess = onAuthSuccess,
                            onAuthError = onAuthError,
                            onBrowsePublic = onBrowsePublic,
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 520.dp)
                        )
                        Spacer(Modifier.height(16.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun AuthHeroCard(modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Image(
                painter = painterResource(id = R.drawable.img_hero_student),
                contentDescription = "Students learning together on Life Education",
                modifier = Modifier
                    .fillMaxWidth()
                    .height(168.dp)
                    .clip(RoundedCornerShape(16.dp)),
                contentScale = ContentScale.Crop
            )
            Text(
                text = "किताब वही • समझ आसान • अभ्यास मजबूत • Test स्मार्ट",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "बिहार बोर्ड कक्षा 10 के लिए सरल हिंदी में लाइव क्लास, नोट्स, सूत्र शीट और स्मार्ट टेस्ट — सुरक्षित क्लाउड डेटाबेस के साथ।",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                HeroPill(Icons.Filled.Verified, "BSEB Class 10")
                HeroPill(Icons.Filled.Security, "Server RBAC")
                HeroPill(Icons.Filled.Lock, "Batch Isolated")
            }
        }
    }
}

@Composable
private fun HeroPill(icon: ImageVector, text: String) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(14.dp))
            Text(text, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onPrimaryContainer)
        }
    }
}

@Composable
private fun GoogleSignInCard(
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
    onBrowsePublic: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        tonalElevation = 1.dp
    ) {
        Column(
            modifier = Modifier.padding(22.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            StatusChip(
                label = "LIVE CLOUD AUTH • FIREBASE",
                containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                leadingDot = true
            )
            Text(
                text = "सुरक्षित लॉग इन करें",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "आपका Role (Admin / Teacher / Student) और बैच अनुमतियाँ सीधे सर्वर डेटाबेस से सत्यापित होंगी। एक ही खाते से आप पढ़ भी सकते हैं और अपना टीचिंग चैनल भी बना सकते हैं।",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            GoogleSignInActionButton(
                label = "Google से जारी रखें (Sign in)",
                onAuthSuccess = onAuthSuccess,
                onAuthError = onAuthError
            )

            if (onBrowsePublic != null) {
                OutlinedButton(
                    onClick = onBrowsePublic,
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("browse_public_guest_btn")
                ) {
                    Icon(Icons.Filled.Explore, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("बिना लॉग इन सार्वजनिक वीडियो देखें")
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            DemoModeBanner(
                text = "आपका पुराना खाता, चैनल, वीडियो और प्रगति हमेशा Cloud Firestore में सुरक्षित रहती है — अपडेट के बाद बस वही Google खाता चुनें।"
            )

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("पहुँच नियम:", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                Text("• Student: पंजीकरण के बाद तुरंत डैशबोर्ड खुलेगा।", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("• Teacher: Admin स्वीकृति (Approval) के बाद ही शिक्षण एक्सेस मिलेगा।", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("• Admin: केवल सर्वर-सत्यापित Owner खाते को पूर्ण नियंत्रण मिलेगा।", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
fun OnboardingProfileScreen(
    email: String,
    defaultName: String,
    isEmailVerified: Boolean,
    isSubmitting: Boolean,
    errorMessage: String?,
    onDismissError: () -> Unit,
    onSubmit: (name: String, mobile: String, role: String, specialization: String) -> Unit,
    onLogout: () -> Unit
) {
    val isBootstrapAdmin = isEmailVerified && email.equals(BOOTSTRAP_ADMIN_EMAIL, ignoreCase = true)
    var name by remember(defaultName) { mutableStateOf(defaultName) }
    var mobile by remember { mutableStateOf("") }
    var selectedRole by remember { mutableStateOf(if (isBootstrapAdmin) "ADMIN" else "STUDENT") }
    var specialization by remember { mutableStateOf("") }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                BrandLogo(size = 40.dp, compact = true)
                TextButton(onClick = onLogout) {
                    Icon(Icons.AutoMirrored.Filled.Logout, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("लॉग आउट")
                }
            }

            ToastBanner(message = errorMessage, isError = true, onDismiss = onDismissError)

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 520.dp),
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Text("अपनी प्रोफ़ाइल पूरी करें", style = MaterialTheme.typography.headlineSmall)
                    Text(
                        text = "सत्यापित ईमेल: $email",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )

                    if (isBootstrapAdmin) {
                        StatusChip(
                            label = "VERIFIED PLATFORM OWNER (ADMIN)",
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            leadingDot = true
                        )
                        Text(
                            "आपका खाता सर्वर सुरक्षा नियमों में प्रारंभिक Admin के रूप में सत्यापित है।",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Text("अपनी भूमिका चुनें (Admin स्वयं नहीं चुना जा सकता):", style = MaterialTheme.typography.labelLarge)
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            FilterChip(
                                selected = selectedRole == "STUDENT",
                                onClick = { selectedRole = "STUDENT" },
                                label = { Text("विद्यार्थी (Student)") },
                                leadingIcon = { Icon(Icons.Filled.School, null, modifier = Modifier.size(16.dp)) },
                                modifier = Modifier.testTag("onboard_student_chip")
                            )
                            FilterChip(
                                selected = selectedRole == "TEACHER",
                                onClick = { selectedRole = "TEACHER" },
                                label = { Text("शिक्षक (Teacher)") },
                                leadingIcon = { Icon(Icons.Filled.MenuBook, null, modifier = Modifier.size(16.dp)) },
                                modifier = Modifier.testTag("onboard_teacher_chip")
                            )
                        }
                        if (selectedRole == "TEACHER") {
                            DemoModeBanner("Teacher पंजीकरण के बाद आपका खाता Pending Approval में रहेगा। Admin स्वीकृति मिलते ही पढ़ाने का एक्सेस मिल जाएगा।")
                        }
                    }

                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("पूरा नाम (Full Name)") },
                        leadingIcon = { Icon(Icons.Filled.Badge, null) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("onboard_name_input")
                    )
                    OutlinedTextField(
                        value = mobile,
                        onValueChange = { mobile = it.filter(Char::isDigit).take(10) },
                        label = { Text("मोबाइल नंबर (वैकल्पिक, 10 अंक)") },
                        leadingIcon = { Icon(Icons.Filled.Phone, null) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (!isBootstrapAdmin && selectedRole == "TEACHER") {
                        OutlinedTextField(
                            value = specialization,
                            onValueChange = { specialization = it },
                            label = { Text("मुख्य विषय (जैसे: गणित व विज्ञान)") },
                            leadingIcon = { Icon(Icons.Filled.AutoStories, null) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    Button(
                        onClick = { onSubmit(name, mobile, selectedRole, specialization) },
                        enabled = !isSubmitting,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("onboard_submit_btn")
                    ) {
                        if (isSubmitting) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Text(
                                when {
                                    isBootstrapAdmin -> "Admin डैशबोर्ड शुरू करें"
                                    selectedRole == "TEACHER" -> "Approval के लिए आवेदन भेजें"
                                    else -> "Student खाता बनाएँ"
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AccountStatusGateScreen(
    name: String,
    email: String,
    status: String,
    onLogout: () -> Unit
) {
    val isPending = status == "PENDING_APPROVAL"
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth().widthIn(max = 480.dp),
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .background(
                                if (isPending) MaterialTheme.colorScheme.secondaryContainer
                                else MaterialTheme.colorScheme.errorContainer
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isPending) Icons.Filled.HourglassTop else Icons.Filled.Block,
                            contentDescription = status,
                            tint = if (isPending) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(32.dp)
                        )
                    }
                    Text(
                        text = if (isPending) "Admin स्वीकृति लंबित है" else "खाता निलंबित है",
                        style = MaterialTheme.typography.headlineSmall
                    )
                    Text(
                        text = if (isPending) {
                            "नमस्ते $name! आपका Teacher आवेदन सुरक्षित रूप से जमा हो गया है ($email)। Admin स्वीकृति मिलने के बाद यह स्क्रीन अपने आप Teacher डैशबोर्ड में बदल जाएगी।"
                        } else {
                            "आपका खाता ($email) वर्तमान में निलंबित है। पुनः सक्रिय कराने के लिए प्लेटफ़ॉर्म Admin से संपर्क करें।"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(
                        onClick = onLogout,
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Logout, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("लॉग आउट करें")
                    }
                }
            }
        }
    }
}

@Composable
fun AuthLoadingScreen(message: String = "सुरक्षित खाता सत्यापित किया जा रहा है...") {
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            BrandLogo(size = 56.dp, compact = false)
            Spacer(Modifier.height(24.dp))
            CircularProgressIndicator()
            Spacer(Modifier.height(14.dp))
            Text(message, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
