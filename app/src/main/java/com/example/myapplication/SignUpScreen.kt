package com.example.myapplication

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.res.stringResource

@Composable
fun SignUpScreen(
    loading: Boolean = false,
    errorMessage: String? = null,
    onCreateClick: (String, String, String, String) -> Unit = { _, _, _, _ -> },
    onSignInClick: () -> Unit = {}
) {
    var userName by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var usage by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        AuthLogo()
        Spacer(Modifier.height(8.dp))
        Text(stringResource(R.string.rs_create_account_title), fontSize = 20.sp)
        Spacer(Modifier.height(24.dp))
        TextField(
            value = userName,
            onValueChange = { userName = it },
            placeholder = { Text(stringResource(R.string.rs_user_name)) },
            singleLine = true,
            colors = fieldColors(),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(12.dp))
        TextField(
            value = email,
            onValueChange = { email = it },
            placeholder = { Text(stringResource(R.string.rs_email)) },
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
        Spacer(Modifier.height(12.dp))
        PasswordField(
            value = confirm,
            onValueChange = { confirm = it },
            placeholder = stringResource(R.string.rs_confirm_password)
        )
        Spacer(Modifier.height(16.dp))
        Text(stringResource(R.string.rs_usage_question), fontSize = 14.sp, modifier = Modifier.align(Alignment.Start))
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.align(Alignment.Start)) {
            Checkbox(
                checked = usage == "company",
                onCheckedChange = { usage = "company" },
                colors = CheckboxDefaults.colors(checkedColor = ResetOrange)
            )
            Text(stringResource(R.string.rs_my_company), fontSize = 13.sp)
            Spacer(Modifier.padding(horizontal = 8.dp))
            Checkbox(
                checked = usage == "myself",
                onCheckedChange = { usage = "myself" },
                colors = CheckboxDefaults.colors(checkedColor = ResetOrange)
            )
            Text(stringResource(R.string.rs_for_myself), fontSize = 13.sp)
        }

        ErrorText(errorMessage)
        Spacer(Modifier.height(24.dp))
        Button(
            onClick = { onCreateClick(userName, email, password, confirm) },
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
                Text(stringResource(R.string.rs_create_account_btn), color = Color.White, fontWeight = FontWeight.Bold)
            }
        }

        Spacer(Modifier.height(16.dp))
        Row {
            Text(stringResource(R.string.rs_have_account), color = Color.Gray, fontSize = 14.sp)
            Text(
                stringResource(R.string.rs_sign_in_link),
                color = ResetOrange,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.clickable { onSignInClick() }
            )
        }
    }
}
