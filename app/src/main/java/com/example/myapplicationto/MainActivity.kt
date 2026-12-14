package com.example.myapplicationto

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import android.provider.ContactsContract
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.enableEdgeToEdge
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.TopAppBar
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.VideoCall
import androidx.compose.material.icons.filled.Update
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.core.tween
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.myapplicationto.ui.theme.ChatBlue
import com.example.myapplicationto.ui.theme.ChatBlueDark
import com.example.myapplicationto.ui.theme.MyApplicationToTheme
import com.google.firebase.FirebaseException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.PhoneAuthCredential
import com.google.firebase.auth.PhoneAuthOptions
import com.google.firebase.auth.PhoneAuthProvider
import java.util.concurrent.TimeUnit

private const val COUNTRY_CODE = "+91"

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            MyApplicationToTheme {
                val auth = remember { FirebaseAuth.getInstance() }
                var showOtpScreen by remember { mutableStateOf(false) }
                var isAuthenticated by remember { mutableStateOf(auth.currentUser != null) }
                var resendToken by remember { mutableStateOf<PhoneAuthProvider.ForceResendingToken?>(null) }
                var phoneNumber by remember { mutableStateOf("") }
                var verificationId by remember { mutableStateOf<String?>(null) }
                var authError by remember { mutableStateOf<String?>(null) }
                var isSendingCode by remember { mutableStateOf(false) }
                var isVerifyingCode by remember { mutableStateOf(false) }

                fun finishSignIn(credential: PhoneAuthCredential) {
                    isVerifyingCode = true
                    authError = null

                    auth.signInWithCredential(credential)
                        .addOnCompleteListener { task ->
                            isVerifyingCode = false
                            isSendingCode = false
                            if (task.isSuccessful) {
                                isAuthenticated = true
                                showOtpScreen = false
                            } else {
                                authError = task.exception?.localizedMessage
                                    ?: "Could not verify the code."
                            }
                        }
                }

                fun requestPhoneVerification(number: String) {
                    phoneNumber = number
                    isSendingCode = true
                    authError = null

                    val callbacks =
                        object : PhoneAuthProvider.OnVerificationStateChangedCallbacks() {
                            override fun onVerificationCompleted(
                                credential: PhoneAuthCredential
                            ) {
                                finishSignIn(credential)
                            }

                            override fun onVerificationFailed(exception: FirebaseException) {
                                isSendingCode = false
                                authError = exception.localizedMessage
                                    ?: "Could not send the verification code."
                            }

                            override fun onCodeSent(
                                id: String,
                                token: PhoneAuthProvider.ForceResendingToken
                            ) {
                                resendToken = token
                                verificationId = id
                                isSendingCode = false
                                showOtpScreen = true
                            }
                        }

                    val options = PhoneAuthOptions.newBuilder(auth)
                        .setPhoneNumber(COUNTRY_CODE + number)
                        .setTimeout(60L, TimeUnit.SECONDS)
                        .setActivity(this@MainActivity)
                        .setCallbacks(callbacks)
                        .apply { resendToken?.let { setForceResendingToken(it) } }
                        .build()

                    PhoneAuthProvider.verifyPhoneNumber(options)
                }

                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    when {
                        isAuthenticated -> {
                            HomeScreen(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(innerPadding)
                            )
                        }

                        showOtpScreen && verificationId != null -> {
                            OtpScreen(
                                phoneNumber = phoneNumber,
                                errorMessage = authError,
                                isVerifying = isVerifyingCode || isSendingCode,
                                onResend = { requestPhoneVerification(phoneNumber) },
                                onBack = {
                                    showOtpScreen = false
                                    authError = null
                                },
                                onOtpChanged = { authError = null },
                                onVerify = { code ->
                                    val credential = PhoneAuthProvider.getCredential(
                                        verificationId!!,
                                        code
                                    )
                                    finishSignIn(credential)
                                },
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(innerPadding)
                            )
                        }

                        else -> {
                            LoginScreen(
                                errorMessage = authError,
                                isSendingCode = isSendingCode,
                                onContinue = { resendToken = null; requestPhoneVerification(it) },
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(innerPadding)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChatAppLogo(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val primaryBubble = ChatBlue
        val secondaryBubble = ChatBlueDark

        drawRoundRect(
            color = primaryBubble,
            topLeft = Offset(size.width * 0.04f, size.height * 0.08f),
            size = Size(size.width * 0.62f, size.height * 0.54f),
            cornerRadius = CornerRadius(22f, 22f)
        )

        drawRoundRect(
            color = secondaryBubble,
            topLeft = Offset(size.width * 0.34f, size.height * 0.36f),
            size = Size(size.width * 0.62f, size.height * 0.54f),
            cornerRadius = CornerRadius(22f, 22f)
        )

        val firstTail = Path().apply {
            moveTo(size.width * 0.22f, size.height * 0.55f)
            lineTo(size.width * 0.12f, size.height * 0.82f)
            lineTo(size.width * 0.40f, size.height * 0.60f)
            close()
        }
        drawPath(path = firstTail, color = primaryBubble)

        val secondTail = Path().apply {
            moveTo(size.width * 0.64f, size.height * 0.78f)
            lineTo(size.width * 0.58f, size.height * 0.98f)
            lineTo(size.width * 0.84f, size.height * 0.78f)
            close()
        }
        drawPath(path = secondTail, color = secondaryBubble)

        drawCircle(
            color = Color.White,
            radius = size.width * 0.045f,
            center = Offset(size.width * 0.24f, size.height * 0.35f)
        )
        drawCircle(
            color = Color.White,
            radius = size.width * 0.045f,
            center = Offset(size.width * 0.40f, size.height * 0.35f)
        )
        drawCircle(
            color = Color.White,
            radius = size.width * 0.045f,
            center = Offset(size.width * 0.56f, size.height * 0.62f)
        )
        drawCircle(
            color = Color.White,
            radius = size.width * 0.045f,
            center = Offset(size.width * 0.72f, size.height * 0.62f)
        )
    }
}

@Composable
fun LoginScreen(
    modifier: Modifier = Modifier,
    errorMessage: String? = null,
    isSendingCode: Boolean = false,
    onContinue: (String) -> Unit = {}
) {
    var phoneNumber by remember { mutableStateOf("") }
    var validationError by remember { mutableStateOf<String?>(null) }
    val displayedError = validationError ?: errorMessage

    Box(
        modifier = modifier
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        ChatBlueDark,
                        MaterialTheme.colorScheme.background
                    )
                )
            )
            .padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            shape = RoundedCornerShape(28.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                ChatAppLogo(Modifier.size(76.dp))

                Spacer(modifier = Modifier.height(20.dp))
        Text(
            text = "Welcome to ChatApp",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = "Enter your phone number to get started",
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(32.dp))

        Text(
            text = "Phone number",
            modifier = Modifier.fillMaxWidth(),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold
        )

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top
        ) {
            OutlinedTextField(
                value = COUNTRY_CODE,
                onValueChange = {},
                readOnly = true,
                singleLine = true,
                label = { Text("Code") },
                modifier = Modifier.width(92.dp)
            )

            Spacer(modifier = Modifier.width(12.dp))

            OutlinedTextField(
                value = phoneNumber,
                onValueChange = {
                    phoneNumber = it.filter(Char::isDigit)
                    validationError = null
                },
                singleLine = true,
                label = { Text("Mobile number") },
                placeholder = { Text("9876543210") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                isError = displayedError != null,
                supportingText = {
                    displayedError?.let { Text(it) }
                },
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = "Firebase will send a verification SMS to this number.",
            modifier = Modifier.fillMaxWidth(),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(28.dp))

        Button(
            onClick = {
                if (phoneNumber.length == 10) {
                    onContinue(phoneNumber)
                } else {
                    validationError = "Enter a valid 10-digit phone number"
                }
            },
            enabled = !isSendingCode,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(if (isSendingCode) "Sending code..." else "Continue")
        }

        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text = "By continuing, you agree to our Terms of Service and Privacy Policy.",
            modifier = Modifier.fillMaxWidth(),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
            }
        }
    }
}

@Composable
fun OtpScreen(
    phoneNumber: String,
    onBack: () -> Unit,
    onVerify: (String) -> Unit,
    modifier: Modifier = Modifier,
    errorMessage: String? = null,
    isVerifying: Boolean = false,
    onResend: () -> Unit = {},
    onOtpChanged: () -> Unit = {}
) {
    var otp by remember { mutableStateOf("") }

    Box(
        modifier = modifier
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        ChatBlueDark,
                        MaterialTheme.colorScheme.background
                    )
                )
            )
            .padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            shape = RoundedCornerShape(28.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                ChatAppLogo(Modifier.size(76.dp))

                Spacer(modifier = Modifier.height(20.dp))
        TextButton(onClick = onBack) {
            Text("← Change phone number")
        }

        Spacer(modifier = Modifier.height(20.dp))

        Text(
            text = "Verify your phone number",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = "Enter the code sent to $COUNTRY_CODE $phoneNumber",
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(32.dp))

        OutlinedTextField(
            value = otp,
            onValueChange = {
                otp = it.filter(Char::isDigit).take(6)
                onOtpChanged()
            },
            singleLine = true,
            label = { Text("Verification code") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            isError = errorMessage != null,
            supportingText = {
                errorMessage?.let { Text(it) }
            },
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(24.dp))

        Button(
            onClick = { onVerify(otp) },
            enabled = otp.length == 6 && !isVerifying,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(if (isVerifying) "Verifying..." else "Verify")
        }

        Spacer(modifier = Modifier.height(16.dp))

        TextButton(enabled = !isVerifying, onClick = { otp = ""; onResend() }) {
            Text("Resend code")
        }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(modifier: Modifier = Modifier) {
    var selectedTab by remember { mutableStateOf(0) }
    var isSearchOpen by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var menuExpanded by remember { mutableStateOf(false) }
    var showAiPanel by remember { mutableStateOf(false) }
    var aiPage by remember { mutableStateOf<String?>(null) }
    var openChat by remember { mutableStateOf<ChatPreview?>(null) }

    if (androidx.compose.ui.platform.LocalInspectionMode.current) {
        Text("Chat box")
        return
    }
    val user = FirebaseAuth.getInstance().currentUser ?: return
    val chatScope = androidx.compose.runtime.rememberCoroutineScope()
    val store = remember(user.uid) { ChatStore(user, chatScope) }
    var retry by remember { mutableStateOf(0) }
    LaunchedEffect(store, retry) { store.register() }
    DisposableEffect(store, retry, openChat, selectedTab, aiPage) {
        val subscription = if (openChat == null && selectedTab == 0 && aiPage == null) store.watchChats() else null
        onDispose { subscription?.cancel() }
    }
    store.error?.let { detail ->
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { store.error = null },
            title = { Text("Chat box") },
            text = { Text(detail) },
            confirmButton = { TextButton(onClick = { store.error = null }) { Text("OK") } },
            dismissButton = { TextButton(onClick = { store.error = null; retry++ }) { Text("Sync profile") } }
        )
    }
    if (openChat != null) {
        ChatScreen(
            store = store,
            chat = openChat!!,
            onBack = { openChat = null }
        )
        return
    }

    if (aiPage != null) {
        AiAssistantScreen(
            mode = aiPage!!,
            onBack = { aiPage = null }
        )
        return
    }

    val tabs = listOf("Chats", "Updates", "Connect", "Calls", "Games")
    val tabIcons = listOf(
        Icons.AutoMirrored.Filled.Chat,
        Icons.Default.Update,
        Icons.Default.PersonAdd,
        Icons.Default.Phone,
        Icons.Default.SportsEsports
    )

    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    if (isSearchOpen) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = { Text(if (selectedTab == 2) "Search contacts" else "Search chats") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    } else {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            ChatAppLogo(Modifier.size(34.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Chat box",
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = {
                        isSearchOpen = !isSearchOpen
                        if (!isSearchOpen) searchQuery = ""
                    }) {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = if (isSearchOpen) "Close search" else "Search"
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { menuExpanded = true }) {
                        Icon(
                            imageVector = Icons.Default.MoreVert,
                            contentDescription = "More options"
                        )
                    }
                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("New group") },
                            onClick = { menuExpanded = false }
                        )
                        DropdownMenuItem(
                            text = { Text("Starred messages") },
                            onClick = { menuExpanded = false }
                        )
                        DropdownMenuItem(
                            text = { Text("Settings") },
                            leadingIcon = {
                                Icon(Icons.Default.Settings, contentDescription = null)
                            },
                            onClick = { menuExpanded = false }
                        )
                        DropdownMenuItem(
                            text = { Text("Help") },
                            leadingIcon = {
                                Icon(Icons.Default.HelpOutline, contentDescription = null)
                            },
                            onClick = { menuExpanded = false }
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.White,
                    titleContentColor = MaterialTheme.colorScheme.onSurface,
                    navigationIconContentColor = MaterialTheme.colorScheme.onSurface,
                    actionIconContentColor = MaterialTheme.colorScheme.onSurface
                )
            )
        },
        bottomBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.White)
            ) {
                if (selectedTab == 0) {
                    if (showAiPanel) {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer
                        )
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = "Gemini",
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(28.dp)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Choose an action to get started.",
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(onClick = {
                                    showAiPanel = false
                                    aiPage = "Summarize"
                                }) {
                                    Text("Summarize")
                                }
                                Button(onClick = {
                                    showAiPanel = false
                                    aiPage = "Suggest reply"
                                }) {
                                    Text("Suggest reply")
                                }
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(ChatBlueDark)
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.End
                ) {
                    IconButton(onClick = { showAiPanel = !showAiPanel }) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = "Gemini",
                            tint = Color.White,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }
                }

                NavigationBar(
                    containerColor = Color.White,
                    tonalElevation = 8.dp
                ) {
                tabs.forEachIndexed { index, title ->
                    NavigationBarItem(
                        selected = selectedTab == index,
                        onClick = {
                            selectedTab = index
                            isSearchOpen = false
                            searchQuery = ""
                            showAiPanel = false
                        },
                        icon = {
                            Icon(
                                imageVector = tabIcons[index],
                                contentDescription = title
                            )
                        },
                        label = { Text(title) }
                    )
                }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            ChatBlueDark,
                            Color(0xFF124B8D),
                            ChatBlueDark
                        )
                    )
                )
                .padding(innerPadding)
        ) {
            when (selectedTab) {
                0 -> {
                    Text(
                        text = if (searchQuery.isBlank()) {
                            "Recent conversations"
                        } else {
                            "Search results"
                        },
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    ChatList(
                        chats = store.chats,
                        searchQuery = searchQuery,
                        onChatClick = { openChat = it }
                    )
                }
                1 -> UpdatesScreen()
                2 -> ContactsScreen(store.busy, searchQuery) { name, phone ->
                    store.connect(name, phone) { openChat = it }
                }
                3 -> CallsScreen()
                4 -> GamesScreen()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AiAssistantScreen(
    mode: String,
    onBack: () -> Unit
) {
    val isSummary = mode == "Summarize"

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = "Gemini",
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isSummary) "Chat summary" else "Reply suggestions",
                            fontWeight = FontWeight.Bold
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.Default.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.White,
                    titleContentColor = MaterialTheme.colorScheme.onSurface,
                    navigationIconContentColor = MaterialTheme.colorScheme.onSurface
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(ChatBlueDark, Color(0xFF124B8D))
                    )
                )
                .padding(innerPadding)
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = Icons.Default.AutoAwesome,
                contentDescription = "Gemini",
                tint = Color.White,
                modifier = Modifier.size(64.dp)
            )
            Spacer(modifier = Modifier.height(16.dp))

            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text(
                        text = if (isSummary) "Conversation summary" else "Suggested replies",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    if (isSummary) {
                        Text(
                            text = "• You and your contact discussed meeting later.\n\n• The conversation is friendly and no urgent action is needed.",
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Text(
                            text = "Choose a reply to send:",
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(
                            onClick = { },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Sounds great, see you later!")
                        }
                        Button(
                            onClick = { },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Sure, let me check.")
                        }
                        Button(
                            onClick = { },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Thanks for letting me know.")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ContactsScreen(busy: Boolean, query: String, connect: (String, String) -> Unit) {
    val context = LocalContext.current
    var hasContactsPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.READ_CONTACTS
            ) == PackageManager.PERMISSION_GRANTED
        )
    }
    var contacts by remember { mutableStateOf<List<ContactPreview>>(emptyList()) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasContactsPermission = granted
    }

    LaunchedEffect(hasContactsPermission) {
        if (hasContactsPermission) {
            contacts = withContext(Dispatchers.IO) {
                val loadedContacts = mutableListOf<ContactPreview>()
                val projection = arrayOf(
                    ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                    ContactsContract.CommonDataKinds.Phone.NUMBER
                )
                val cursor = context.contentResolver.query(
                    ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                    projection,
                    null,
                    null,
                    ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME + " ASC"
                )

                cursor?.use {
                    val nameIndex = it.getColumnIndex(
                        ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME
                    )
                    val numberIndex = it.getColumnIndex(
                        ContactsContract.CommonDataKinds.Phone.NUMBER
                    )
                    while (it.moveToNext()) {
                        val name = it.getString(nameIndex).orEmpty()
                        val number = it.getString(numberIndex).orEmpty()
                        if (name.isNotBlank() && number.isNotBlank()) {
                            loadedContacts.add(
                                ContactPreview(name, number, "Phone contact")
                            )
                        }
                    }
                }

                loadedContacts.distinctBy { it.name + it.phone }
            }
        }
    }

    if (!hasContactsPermission) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = Icons.Default.PersonAdd,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(56.dp)
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "Connect your phone contacts",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Allow access to show the contacts saved on your phone.",
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.75f)
            )
            Spacer(modifier = Modifier.height(20.dp))
            Button(onClick = {
                permissionLauncher.launch(Manifest.permission.READ_CONTACTS)
            }) {
                Text("Allow contacts")
            }
        }
    } else if (contacts.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "No phone contacts found.",
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.75f)
            )
        }
    } else {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Text(
                    text = if (busy) "Connecting…" else "Tap to check a number and open chat",
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            items(contacts.filter { it.name.contains(query, true) || it.phone.contains(query) }) { contact ->
                Card(modifier = Modifier.fillMaxWidth().clickable(enabled = !busy) {
                    connect(contact.name, contact.phone)
                }) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(54.dp)
                                .clip(RoundedCornerShape(50))
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = contact.name.take(1).uppercase(),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        Spacer(modifier = Modifier.width(14.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = contact.name,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = contact.phone,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = contact.status,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChatList(
    chats: List<ChatPreview>,
    searchQuery: String = "",
    onChatClick: (ChatPreview) -> Unit = {}
) {
    if (chats.isEmpty()) {
        Text("Open Connect to start a conversation.", Modifier.padding(20.dp), color = Color.White)
        return
    }
    val filteredChats = chats.filter {
        searchQuery.isBlank() ||
            it.name.contains(searchQuery, ignoreCase = true) ||
            it.lastMessage.contains(searchQuery, ignoreCase = true)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(filteredChats) { chat ->
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onChatClick(chat) }
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = chat.name.take(1),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )

                    Spacer(modifier = Modifier.width(16.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = chat.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = chat.lastMessage,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Text(
                        text = chat.time,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
private fun ChatScreen(
    store: ChatStore,
    chat: ChatPreview,
    onBack: () -> Unit
) {
    var messageText by remember { mutableStateOf("") }
    var chatMenuExpanded by remember { mutableStateOf(false) }
    var messageMenuIndex by remember { mutableStateOf<String?>(null) }
    var deletedMessageIds by remember { mutableStateOf(setOf<String>()) }
    androidx.activity.compose.BackHandler(onBack = onBack)
    DisposableEffect(store, chat.id) {
        store.watchMessages(chat.id)
        onDispose { store.clearMessages() }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(50))
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = chat.name.take(1),
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = chat.name,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Private chat",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.Default.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { }) {
                        Icon(
                            imageVector = Icons.Default.Phone,
                            contentDescription = "Voice call"
                        )
                    }
                    IconButton(onClick = { }) {
                        Icon(
                            imageVector = Icons.Default.VideoCall,
                            contentDescription = "Video call"
                        )
                    }
                    Box {
                        IconButton(onClick = { chatMenuExpanded = true }) {
                            Icon(
                                imageVector = Icons.Default.MoreVert,
                                contentDescription = "Chat options"
                            )
                        }
                        DropdownMenu(
                            expanded = chatMenuExpanded,
                            onDismissRequest = { chatMenuExpanded = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("Contact info") },
                                onClick = { chatMenuExpanded = false }
                            )
                            DropdownMenuItem(
                                text = { Text("Search messages") },
                                onClick = { chatMenuExpanded = false }
                            )
                            DropdownMenuItem(
                                text = { Text("Mute notifications") },
                                onClick = { chatMenuExpanded = false }
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.White,
                    titleContentColor = MaterialTheme.colorScheme.onSurface,
                    navigationIconContentColor = MaterialTheme.colorScheme.onSurface,
                    actionIconContentColor = MaterialTheme.colorScheme.onSurface
                )
            )
        },
        bottomBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.White)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = messageText,
                        onValueChange = { messageText = it.take(4000) },
                        placeholder = { Text("Type a message") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            if (messageText.isNotBlank()) {
                                val body = messageText.trim()
                                messageText = ""
                                store.send(chat.id, body) {
                                    if (messageText.isEmpty()) messageText = body
                                }
                            }
                        },
                        enabled = messageText.isNotBlank()
                    ) {
                        Text("Send")
                    }
                }
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(store.messages, key = { it.id }) { message ->
                AnimatedVisibility(
                    visible = message.id !in deletedMessageIds,
                    exit = fadeOut(tween(450)) +
                        shrinkVertically(tween(450)) +
                        scaleOut(tween(450))
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = if (message.fromMe) {
                            Arrangement.End
                        } else {
                            Arrangement.Start
                        }
                    ) {
                        Box {
                            Card(
                                modifier = Modifier.combinedClickable(
                                    onClick = { },
                                    onLongClick = {
                                        if (message.fromMe) messageMenuIndex = message.id
                                    }
                                ),
                                colors = CardDefaults.cardColors(
                                    containerColor = if (message.fromMe) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.surface
                                    }
                                ),
                                shape = RoundedCornerShape(
                                    topStart = 18.dp,
                                    topEnd = 18.dp,
                                    bottomStart = if (message.fromMe) 18.dp else 4.dp,
                                    bottomEnd = if (message.fromMe) 4.dp else 18.dp
                                )
                            ) {
                                Text(
                                    text = message.text,
                                    modifier = Modifier.padding(
                                        horizontal = 16.dp,
                                        vertical = 12.dp
                                    ),
                                    color = if (message.fromMe) {
                                        MaterialTheme.colorScheme.onPrimary
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    }
                                )
                            }

                            DropdownMenu(
                                expanded = messageMenuIndex == message.id,
                                onDismissRequest = { messageMenuIndex = null }
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Delete for both") },
                                    onClick = {
                                        deletedMessageIds =
                                            deletedMessageIds + message.id
                                        store.delete(chat.id, message) {
                                            deletedMessageIds = deletedMessageIds - message.id
                                        }
                                        messageMenuIndex = null
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GamesScreen() {
    var selectedGame by remember { mutableStateOf<String?>(null) }

    when (selectedGame) {
        "Tic-Tac-Toe" -> TicTacToeScreen(onBack = { selectedGame = null })
        "Rock Paper Scissors" -> RockPaperScissorsScreen(onBack = { selectedGame = null })
        else -> {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(modifier = Modifier.height(20.dp))
                Box(
                    modifier = Modifier
                        .size(92.dp)
                        .clip(RoundedCornerShape(28.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.SportsEsports,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(48.dp)
                    )
                }
                Spacer(modifier = Modifier.height(18.dp))
                Text(
                    text = "Offline games",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Play without an internet connection.",
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.75f)
                )
                Spacer(modifier = Modifier.height(24.dp))
                GameChoiceCard(
                    title = "Tic-Tac-Toe",
                    description = "A classic two-player game.",
                    onPlay = { selectedGame = "Tic-Tac-Toe" }
                )
                Spacer(modifier = Modifier.height(12.dp))
                GameChoiceCard(
                    title = "Rock Paper Scissors",
                    description = "Choose your move and beat the computer.",
                    onPlay = { selectedGame = "Rock Paper Scissors" }
                )
            }
        }
    }
}

@Composable
private fun GameChoiceCard(
    title: String,
    description: String,
    onPlay: () -> Unit
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(20.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = description,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(14.dp))
            Button(onClick = onPlay) {
                Text("Play offline")
            }
        }
    }
}

@Composable
private fun TicTacToeScreen(onBack: () -> Unit) {
    var board by remember { mutableStateOf(List(9) { "" }) }
    var xTurn by remember { mutableStateOf(true) }
    val winningLines = listOf(
        listOf(0, 1, 2), listOf(3, 4, 5), listOf(6, 7, 8),
        listOf(0, 3, 6), listOf(1, 4, 7), listOf(2, 5, 8),
        listOf(0, 4, 8), listOf(2, 4, 6)
    )
    val winner = winningLines.firstNotNullOfOrNull { line ->
        val value = board[line[0]]
        if (value.isNotBlank() && line.all { board[it] == value }) value else null
    }
    val gameOver = winner != null || board.none { it.isBlank() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(onClick = onBack) {
                Text("← Games")
            }
            Text(
                text = "Tic-Tac-Toe",
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.width(70.dp))
        }
        Spacer(modifier = Modifier.height(18.dp))
        Text(
            text = when {
                winner != null -> "Player " + winner + " wins!"
                gameOver -> "It's a draw!"
                else -> "Player " + (if (xTurn) "X" else "O") + "'s turn"
            },
            color = MaterialTheme.colorScheme.onBackground,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(20.dp))

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            board.chunked(3).forEachIndexed { rowIndex, row ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    row.forEachIndexed { columnIndex, value ->
                        val index = rowIndex * 3 + columnIndex
                        Button(
                            onClick = {
                                if (value.isBlank() && !gameOver) {
                                    val updated = board.toMutableList()
                                    updated[index] = if (xTurn) "X" else "O"
                                    board = updated
                                    xTurn = !xTurn
                                }
                            },
                            enabled = value.isBlank() && !gameOver,
                            modifier = Modifier.size(86.dp),
                            contentPadding = PaddingValues(0.dp)
                        ) {
                            Text(
                                text = value,
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
        Button(onClick = {
            board = List(9) { "" }
            xTurn = true
        }) {
            Text("New game")
        }
    }
}

@Composable
private fun RockPaperScissorsScreen(onBack: () -> Unit) {
    val choices = listOf("Rock", "Paper", "Scissors")
    var userChoice by remember { mutableStateOf<String?>(null) }
    var computerChoice by remember { mutableStateOf<String?>(null) }

    val result = if (userChoice != null && computerChoice != null) {
        when {
            userChoice == computerChoice -> "It's a draw!"
            (userChoice == "Rock" && computerChoice == "Scissors") ||
                (userChoice == "Paper" && computerChoice == "Rock") ||
                (userChoice == "Scissors" && computerChoice == "Paper") -> "You win!"
            else -> "Computer wins!"
        }
    } else {
        "Choose your move"
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(onClick = onBack) {
                Text("← Games")
            }
            Text(
                text = "Rock Paper Scissors",
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.width(70.dp))
        }
        Spacer(modifier = Modifier.height(28.dp))

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = result,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = "You: " + (userChoice ?: "-"),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "Computer: " + (computerChoice ?: "-"),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(modifier = Modifier.height(20.dp))
        Text(
            text = "Pick one",
            color = MaterialTheme.colorScheme.onBackground,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(12.dp))

        choices.forEach { choice ->
            Button(
                onClick = {
                    userChoice = choice
                    computerChoice = choices.random()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
            ) {
                Text(choice)
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        TextButton(onClick = {
            userChoice = null
            computerChoice = null
        }) {
            Text("Reset game")
        }
    }
}

@Composable
private fun CallsScreen() {
    val calls = listOf(
        CallPreview("Aarav", "Incoming", "Today, 10:42 AM"),
        CallPreview("Priya", "Outgoing", "Yesterday, 6:18 PM"),
        CallPreview("Study Group", "Missed", "Monday, 8:30 PM")
    )

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Recent calls",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Stay connected with your friends",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.75f)
                )
            }

            Button(onClick = { }) {
                Icon(
                    imageVector = Icons.Default.Phone,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("New call")
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(calls) { call ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(50.dp)
                                .clip(RoundedCornerShape(50))
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = call.name.take(1),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        Spacer(modifier = Modifier.width(14.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = call.name,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = call.direction + "  •  " + call.time,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (call.direction == "Missed") {
                                    MaterialTheme.colorScheme.error
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }

                        Icon(
                            imageVector = Icons.Default.Phone,
                            contentDescription = "Call " + call.name,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun UpdatesScreen() {
    val recentUpdates = listOf(
        StatusPreview("Aarav", "Today, 10:15 AM"),
        StatusPreview("Priya", "Today, 9:42 AM"),
        StatusPreview("Study Group", "Yesterday, 8:30 PM")
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Text(
                text = "Status",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .clip(RoundedCornerShape(50))
                            .background(MaterialTheme.colorScheme.primary),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "+",
                            style = MaterialTheme.typography.headlineSmall,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Spacer(modifier = Modifier.width(16.dp))

                    Column {
                        Text(
                            text = "My status",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Tap to add a status update",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        item {
            Text(
                text = "Recent updates",
                modifier = Modifier.padding(top = 10.dp),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        items(recentUpdates) { status ->
            StatusRow(status)
        }

        item {
            Text(
                text = "Viewed updates",
                modifier = Modifier.padding(top = 10.dp),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        item {
            Text(
                text = "No viewed updates",
                modifier = Modifier.padding(vertical = 18.dp),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun StatusRow(status: StatusPreview) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(54.dp)
                .clip(RoundedCornerShape(50))
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = status.name.take(1),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        }

        Spacer(modifier = Modifier.width(16.dp))

        Column {
            Text(
                text = status.name,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = status.time,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun EmptyTabMessage(title: String, message: String) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(text = message, textAlign = TextAlign.Center)
    }
}

private data class ContactPreview(
    val name: String,
    val phone: String,
    val status: String
)

private data class StatusPreview(
    val name: String,
    val time: String
)

private data class CallPreview(
    val name: String,
    val direction: String,
    val time: String
)

@Preview(showBackground = true)
@Composable
fun LoginScreenPreview() {
    MyApplicationToTheme {
        LoginScreen()
    }
}

@Preview(showBackground = true)
@Composable
fun OtpScreenPreview() {
    MyApplicationToTheme {
        OtpScreen(
            phoneNumber = "9876543210",
            onBack = {},
            onVerify = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
fun HomeScreenPreview() {
    MyApplicationToTheme {
        HomeScreen()
    }
}
