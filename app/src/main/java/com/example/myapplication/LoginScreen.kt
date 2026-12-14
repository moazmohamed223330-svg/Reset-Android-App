package com.example.myapplication

import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.res.stringResource
import com.google.firebase.auth.FirebaseAuth

@Composable
fun LoginScreen(
    loading: Boolean = false,
    errorMessage: String? = null,
    onLoginClick: (String, String) -> Unit = { _, _ -> },
    onGoogleClick: () -> Unit = {},
    onForgotClick: () -> Unit = {},
    onCreateAccountClick: () -> Unit = {}
) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    val context = LocalContext.current

    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        AuthLogo()
        Spacer(Modifier.height(8.dp))
        Text(stringResource(R.string.rs_brand_slogan), color = Color.Gray, fontSize = 14.sp)
        Spacer(Modifier.height(32.dp))

        TextField(
            value = email,
            onValueChange = { email = it },
            placeholder = { Text(stringResource(R.string.rs_university_email)) },
            singleLine = true,
            colors = fieldColors(),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(12.dp))
        PasswordField(
            value = password,
            onValueChange = { password = it },
            placeholder = stringResource(R.string.rs_password)
        )
        ErrorText(errorMessage)
        Text(
            stringResource(R.string.rs_forgot_password),
            color = ResetOrange,
            fontSize = 13.sp,
            modifier = Modifier
                .align(Alignment.End)
                .padding(top = 8.dp)
                .clickable {
                    if (email.isBlank()) {
                        Toast.makeText(context, context.getString(R.string.rs_enter_email_first), Toast.LENGTH_SHORT).show()
                    } else {
                        FirebaseAuth.getInstance().sendPasswordResetEmail(email.trim())
                            .addOnCompleteListener { task ->
                                val msg = if (task.isSuccessful) context.getString(R.string.rs_reset_email_sent)
                                else task.exception?.message ?: context.getString(R.string.rs_something_wrong)
                                Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                            }
                    }
                    onForgotClick()
                }
        )
        Spacer(Modifier.height(24.dp))
        Button(
            onClick = { onLoginClick(email, password) },
            enabled = !loading,
            colors = ButtonDefaults.buttonColors(containerColor = ResetOrange),
            shape = RoundedCornerShape(50),
            modifier = Modifier.fillMaxWidth().height(52.dp)
        ) {
            if (loading) {
                CircularProgressIndicator(
                    color = Color.White,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(24.dp)
                )
            } else {
                Text(stringResource(R.string.rs_log_in), color = Color.White, fontWeight = FontWeight.Bold)
            }
        }

        Spacer(Modifier.height(12.dp))
        Text("or", color = Color.Gray, fontSize = 13.sp)
        Spacer(Modifier.height(12.dp))
        OutlinedButton(
            onClick = onGoogleClick,
            shape = RoundedCornerShape(50),
            modifier = Modifier.fillMaxWidth().height(52.dp)
        ) {
            Text(stringResource(R.string.rs_continue_google), color = Color.DarkGray)
        }

        Spacer(Modifier.height(24.dp))
        Row {
            Text(stringResource(R.string.rs_new_here), color = Color.Gray, fontSize = 14.sp)
            Text(
                stringResource(R.string.rs_create_account_link),
                color = ResetOrange,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.clickable { onCreateAccountClick() }
            )
        }
    }
}
