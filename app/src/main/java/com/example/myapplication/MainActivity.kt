package com.example.myapplication

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.delay
import androidx.activity.compose.LocalActivityResultRegistryOwner

enum class Screen { Login, SignUp, Checking, Home }

class MainActivity : ComponentActivity() {

    private val auth = FirebaseAuth.getInstance()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        ThemeSettings.init(this)
        Lang.init(this)
        PomodoroEngine.attach(this)

        setContent {
            // Language: the chosen locale wraps the whole tree, so every stringResource
            // and the layout direction flip the moment Lang.code changes.
            val langCode = Lang.code
            val baseContext = LocalContext.current
            val localizedContext = remember(langCode) { Lang.localized(baseContext) }
            val direction = if (langCode == Lang.AR) LayoutDirection.Rtl else LayoutDirection.Ltr

            CompositionLocalProvider(
                LocalContext provides localizedContext,
                LocalLayoutDirection provides direction,
                LocalActivityResultRegistryOwner provides this@MainActivity
            ) {
            AppTheme {
                var screen by remember {
                    mutableStateOf(if (auth.currentUser != null) Screen.Checking else Screen.Login)
                }
                var loading by remember { mutableStateOf(false) }
                var error by remember { mutableStateOf<String?>(null) }
                var showSplash by remember { mutableStateOf(true) }

                LaunchedEffect(Unit) {
                    delay(1800)
                    showSplash = false
                }

                Box(modifier = Modifier.fillMaxSize()) {

                    when (screen) {
                        Screen.Login -> LoginScreen(
                            loading = loading,
                            errorMessage = error,
                            onLoginClick = { email, password ->
                                if (email.isBlank() || password.isBlank()) {
                                    error = localizedContext.getString(R.string.rs_fill_email_password)
                                } else {
                                    error = null
                                    loading = true
                                    auth.signInWithEmailAndPassword(email.trim(), password)
                                        .addOnSuccessListener {
                                            loading = false
                                            screen = Screen.Checking
                                        }
                                        .addOnFailureListener {
                                            loading = false
                                            error = it.message ?: localizedContext.getString(R.string.rs_login_failed)
                                        }
                                }
                            },
                            onCreateAccountClick = {
                                error = null
                                screen = Screen.SignUp
                            }
                        )

                        Screen.SignUp -> SignUpScreen(
                            loading = loading,
                            errorMessage = error,
                            onCreateClick = { userName, email, password, confirm ->
                                if (userName.isBlank() || email.isBlank() || password.isBlank()) {
                                    error = localizedContext.getString(R.string.rs_fill_all_fields)
                                } else if (password != confirm) {
                                    error = localizedContext.getString(R.string.rs_passwords_do_not_match)
                                } else {
                                    error = null
                                    loading = true
                                    auth.createUserWithEmailAndPassword(email.trim(), password)
                                        .addOnSuccessListener {
                                            ProfileRepo.save(
                                                UserProfile(userName.trim(), "myself"),
                                                onDone = { loading = false; screen = Screen.Home },
                                                onError = { loading = false; error = it },
                                                context = localizedContext
                                            )
                                        }
                                        .addOnFailureListener {
                                            loading = false
                                            error = it.message ?: localizedContext.getString(R.string.rs_signup_failed)
                                        }
                                }
                            },
                            onSignInClick = {
                                error = null
                                screen = Screen.Login
                            }
                        )

                        Screen.Checking -> {
                            LaunchedEffect(Unit) {
                                ProfileRepo.load(
                                    context = localizedContext,
                                    onResult = { p ->
                                        if (p == null || p.name.isBlank()) {
                                            val fallback = auth.currentUser?.email?.substringBefore("@") ?: localizedContext.getString(R.string.rs_user)
                                            ProfileRepo.save(
                                                UserProfile(fallback, "myself"),
                                                onDone = { screen = Screen.Home },
                                                onError = { screen = Screen.Home },
                                                context = localizedContext
                                            )
                                        } else {
                                            screen = Screen.Home
                                        }
                                    },
                                    onError = { screen = Screen.Home }
                                )
                            }
                            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator()
                            }
                        }

                        Screen.Home -> AppShell(
                            email = auth.currentUser?.email ?: "",
                            onLogoutClick = {
                                auth.signOut()
                                screen = Screen.Login
                            }
                        )
                    }

                    // Splash sits on top of everything and removes itself after 1.8 seconds
                    if (showSplash) {
                        SplashScreen()
                    }
                }
            }
            }
        }
    }
}
