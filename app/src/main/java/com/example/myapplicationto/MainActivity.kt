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
                var requestVersion by remember { mutableStateOf(0) }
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
                                requestVersion++
                                isAuthenticated = true
                                showOtpScreen = false
                            } else {
                                authError = task.exception?.localizedMessage
                                    ?: "Could not verify the code."
                            }
                        }
                }

                fun requestPhoneVerification(number: String) {
                    if (isSendingCode || isVerifyingCode) return
                    val version = ++requestVersion
                    phoneNumber = number
                    isSendingCode = true
                    authError = null

                    val callbacks =
                        object : PhoneAuthProvider.OnVerificationStateChangedCallbacks() {
                            override fun onVerificationCompleted(
                                credential: PhoneAuthCredential
                            ) {
                                // Only the Verify button may sign in with a user-entered code.
                                if (version != requestVersion || isAuthenticated) return
                                if (isSendingCode && credential.smsCode == null) {
                                    isSendingCode = false
                                    authError = "Firebase verified instantly without SMS. This app requires an SMS code. Try again later."
                                }
                            }

                            override fun onVerificationFailed(exception: FirebaseException) {
                                if (version != requestVersion || isAuthenticated) return
                                isSendingCode = false
                                val reason = exception.message.orEmpty()
                                authError = when {
                                    "BILLING_NOT_ENABLED" in reason -> "SMS is unavailable. The project owner must enable Firebase billing."
                                    exception is com.google.firebase.FirebaseTooManyRequestsException -> "Too many attempts. Please try again later."
                                    exception is com.google.firebase.FirebaseNetworkException -> "Check your internet connection and retry."
                                    else -> "Could not send SMS. Check your number and retry."
                                }
                            }

                            override fun onCodeSent(
                                id: String,
                                token: PhoneAuthProvider.ForceResendingToken
                            ) {
                                if (version != requestVersion || isAuthenticated) return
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
                                logout = {
                                    auth.signOut()
                                    isAuthenticated = false
                                    verificationId = null
                                    resendToken = null
                                    phoneNumber = ""
                                    showOtpScreen = false
                                    authError = null
                                },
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
                                    requestVersion++
                                    isSendingCode = false
                                    verificationId = null
                                    resendToken = null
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
                    phoneNumber = it.filter { digit -> digit in '0'..'9' }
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
        TextButton(enabled = !isVerifying, onClick = onBack) {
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
                otp = it.filter { digit -> digit in '0'..'9' }.take(6)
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
fun HomeScreen(modifier: Modifier = Modifier, logout: () -> Unit = {}) {
    var selectedTab by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(0) }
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
    val app = LocalContext.current.applicationContext
    val prefs = remember(user.uid) { ChatPreferences(app, user.uid) }
    if (Locked(prefs)) return
    var panel by androidx.compose.runtime.saveable.rememberSaveable(user.uid) {
        mutableStateOf<String?>(if (user.displayName.isNullOrBlank()) "Profile & settings" else null)
    }
    var archived by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }
    val chatScope = androidx.compose.runtime.rememberCoroutineScope()
    val store = remember(user.uid) { ChatStore(user, chatScope) }
    var retry by remember { mutableStateOf(0) }
    LaunchedEffect(store, retry) { store.register() }
    DisposableEffect(store, retry, panel, openChat, selectedTab, aiPage) {
        val subscription = if (panel == null && openChat == null && selectedTab == 0 && aiPage == null) store.watchChats() else null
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
    panel?.let {
        AccountPanel(it, user, prefs, { panel = null }, logout)
        return
    }
    androidx.activity.compose.BackHandler(enabled = archived && openChat == null && aiPage == null) { archived = false }
    if (openChat != null) {
        ChatScreen(
            store = store, prefs = prefs,
            chat = openChat!!,
            onBack = { openChat = null }
        )
        return
    }

    if (aiPage != null) {
        AiAssistantScreen(
            store = store,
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
                        listOf("Profile & settings", "Personal notes").forEach { option ->
                            DropdownMenuItem(text = { Text(option) }, onClick = {
                                menuExpanded = false
                                panel = option
                            })
                        }
                        DropdownMenuItem(text = { Text(if (archived) "Show inbox" else "Archived chats") },
                            onClick = {
                                menuExpanded = false
                                selectedTab = 0
                                archived = !archived
                                searchQuery = ""
                            })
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
                            archived = false
                            selectedTab = index
                            isSearchOpen = false
                            searchQuery = ""
                            showAiPanel = false
                        },
                        icon = {
                            Icon(
                                modifier = Modifier.size(androidx.compose.animation.core.animateDpAsState(
                                    if (selectedTab == index) 27.dp else 21.dp, label = "Tab size").value),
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
                            if (archived) "Archived chats" else "Recent conversations"
                        } else {
                            "Search results"
                        },
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    ChatList(
                        chats = store.chats.filter { prefs.active("archive:" + it.id) == archived }
                            .sortedByDescending { prefs.active("pin:" + it.id) }
                            .map { chat ->
                                chat.copy(name = prefs["name:" + chat.id].ifEmpty { chat.name },
                                    lastMessage = if (prefs.active("hide")) "Private chat" else chat.lastMessage)
                            },
                        prefs = prefs, archived = archived,
                        searchQuery = searchQuery,
                        onChatClick = { openChat = it }
                    )
                }
                1 -> UpdatesScreen(store, prefs)
                2 -> ContactsScreen(prefs, store.busy, searchQuery) { name, phone ->
                    store.connect(name, phone) {
                        prefs["name:" + it.id] = name
                        prefs["phone:" + it.id] = android.telephony.PhoneNumberUtils.formatNumberToE164(phone, "IN").orEmpty()
                        openChat = it
                    }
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
    store: ChatStore,
    mode: String,
    onBack: () -> Unit
) {
    val isSummary = mode == "Summarize"
    var chosen by remember { mutableStateOf<ChatPreview?>(null) }
    val context = LocalContext.current
    androidx.activity.compose.BackHandler(onBack = onBack)
    DisposableEffect(chosen) {
        chosen?.let { store.watchMessages(it.id) }
        onDispose { store.clearMessages() }
    }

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

                    Text("Local highlights and template replies · no AI model connected")
                    if (chosen == null) {
                        if (store.chats.isEmpty()) Text("Start a conversation in Connect first.")
                        Column(Modifier.verticalScroll(rememberScrollState())) {
                            store.chats.forEach { chat ->
                                TextButton(onClick = { chosen = chat }) { Text(chat.name) }
                            }
                        }
                    } else {
                        TextButton(onClick = { chosen = null }) { Text("← Change conversation") }
                        val lines = if (isSummary) highlights(store.messages.map { it.text })
                            else replies(store.messages.lastOrNull { !it.fromMe }?.text.orEmpty())
                        if (lines.isEmpty()) Text("No matching messages loaded yet.")
                        Column(Modifier.verticalScroll(rememberScrollState())) {
                            lines.forEach { line ->
                                if (isSummary) Text("• $line", Modifier.padding(vertical = 6.dp))
                                else TextButton(onClick = {
                                    val clipboard = context.getSystemService(android.content.ClipboardManager::class.java)
                                    clipboard?.setPrimaryClip(android.content.ClipData.newPlainText("Reply", line))
                                }) { Text("Copy · $line") }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ContactsScreen(prefs: ChatPreferences, busy: Boolean, query: String, connect: (String, String) -> Unit) {
    val context = LocalContext.current
    val activity = context as? ComponentActivity
    fun allowed() = ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) ==
        PackageManager.PERMISSION_GRANTED
    fun rationale() = activity?.shouldShowRequestPermissionRationale(Manifest.permission.READ_CONTACTS) == true
    var hasContactsPermission by remember { mutableStateOf(allowed()) }
    var denied by remember { mutableStateOf(false) }
    var settings by remember { mutableStateOf(false) }
    var revision by remember { mutableStateOf(0) }
    var loading by remember { mutableStateOf(true) }
    var failed by remember { mutableStateOf(false) }
    var contacts by remember { mutableStateOf<List<ContactPreview>>(emptyList()) }
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        hasContactsPermission = granted
        denied = !granted
        settings = !granted && !rationale()
    }
    DisposableEffect(activity) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                hasContactsPermission = allowed()
                revision++
            }
        }
        activity?.lifecycle?.addObserver(observer)
        onDispose { activity?.lifecycle?.removeObserver(observer) }
    }
    LaunchedEffect(hasContactsPermission, revision) {
        contacts = emptyList()
        if (!hasContactsPermission) return@LaunchedEffect
        loading = true
        failed = false
        try {
            contacts = readPhoneBook(context)
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (_: SecurityException) {
            hasContactsPermission = allowed()
            failed = true
        } catch (_: RuntimeException) {
            failed = true
        } finally {
            loading = false
        }
    }
    DisposableEffect(context, hasContactsPermission) {
        val handler = android.os.Handler(android.os.Looper.getMainLooper())
        val reload = Runnable { revision++ }
        val observer = object : android.database.ContentObserver(handler) {
            override fun onChange(selfChange: Boolean) {
                handler.removeCallbacks(reload)
                handler.postDelayed(reload, 450L)
            }
        }
        var registered = false
        if (hasContactsPermission) {
            try {
                context.contentResolver.registerContentObserver(ContactsContract.Contacts.CONTENT_URI, true, observer)
                registered = true
            } catch (_: SecurityException) { hasContactsPermission = allowed() }
        }
        onDispose {
            if (registered) context.contentResolver.unregisterContentObserver(observer)
            handler.removeCallbacks(reload)
        }
    }
    var favouritesOnly by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }
    fun favourite(c: ContactPreview) = when (prefs["favourite:" + c.key]) {
        "yes" -> true
        "no" -> false
        else -> c.starred
    }
    val filtered = remember(contacts, query) { contacts.filter { it.matches(query) } }
    val visible = if (favouritesOnly) filtered.filter(::favourite) else filtered
    fun addContact() {
        try {
            context.startActivity(android.content.Intent(android.content.Intent.ACTION_INSERT)
                .setType(ContactsContract.Contacts.CONTENT_TYPE))
        } catch (_: android.content.ActivityNotFoundException) {
            android.widget.Toast.makeText(context, "No Contacts app installed", android.widget.Toast.LENGTH_SHORT).show()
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
                text = if (denied || rationale()) "Allow Contacts to see saved names and numbers. You can keep using Chats without access."
                    else "Names and numbers stay on this device. Tap a contact to check that number with Firebase.",
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.75f)
            )
            Spacer(modifier = Modifier.height(20.dp))
            Button(onClick = {
                if (settings) {
                    context.startActivity(android.content.Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        android.net.Uri.fromParts("package", context.packageName, null)))
                } else {
                    permissionLauncher.launch(Manifest.permission.READ_CONTACTS)
                }
            }) {
                Text(if (settings) "Open app settings" else "Allow contacts")
            }
        }
    } else if (loading || failed || filtered.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(when {
                    loading -> "Loading contacts…"
                    failed -> "Couldn't read contacts."
                    contacts.isEmpty() -> "No saved phone numbers on this device."
                    else -> "No matching contacts."
                }, color = Color.White)
                if (!loading) {
                    Button(onClick = { revision++ }) { Text("Refresh") }
                    TextButton(onClick = ::addContact) { Text("+ New contact", color = Color.White) }
                }
            }
        }
    } else {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Text(
                    text = if (busy) "Connecting…" else "${filtered.size} numbers · Tap to check registration",
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    TextButton(onClick = { favouritesOnly = !favouritesOnly }) {
                        Text(if (favouritesOnly) "Show all" else "★ Favourites", color = Color.White)
                    }
                    TextButton(onClick = ::addContact) { Text("+ New", color = Color.White) }
                    TextButton(onClick = { revision++ }) { Text("Refresh", color = Color.White) }
                }
            }
            if (visible.isEmpty()) item { Text("Tap a star in All to add a favourite.", color = Color.White) }
            items(visible, key = { it.key }) { contact ->
                Card(modifier = Modifier.fillMaxWidth().clickable(enabled = !busy) {
                    connect(contact.name, contact.phone)
                }) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ContactPhoto(contact, revision)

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
                            Birthday(contact.name)
                        }
                        val selected = favourite(contact)
                        IconButton(onClick = {
                            prefs["favourite:" + contact.key] = if (selected) "no" else "yes"
                        }) {
                            Text(if (selected) "★" else "☆", style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.primary)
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
