package com.cruizp.tv.feature.home

import android.util.Log
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.tv.material3.Button
import androidx.tv.material3.ButtonDefaults
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.phlox.tvwebbrowser.BuildConfig
import com.phlox.tvwebbrowser.R

private val Canvas = Color(0xFF0B0D14)
private val Rail = Color(0xFF131521)
private val Surface = Color(0xFF222635)
private val Focus = Color(0xFFC4B5FD)
private val Primary = Color(0xFF7549C9)
private val Ink = Color(0xFFF8FAFC)
private val Muted = Color(0xFFABB3C7)
private val Shape = RoundedCornerShape(12.dp)

@Composable
internal fun CruizLauncher(
    ready: Boolean,
    canResume: Boolean,
    live: Boolean,
    focusResume: Boolean,
    onOpen: (String) -> Unit,
    onResume: () -> Unit,
) {
    val openFocus = remember { FocusRequester() }
    val resumeFocus = remember { FocusRequester() }
    var editing by rememberSaveable { mutableStateOf(false) }

    MaterialTheme {
        Row(Modifier.fillMaxSize().background(Canvas)) {
            Column(
                Modifier.width(165.dp).fillMaxHeight().background(Rail).padding(22.dp, 30.dp),
                verticalArrangement = Arrangement.spacedBy(36.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Image(painterResource(R.drawable.cruiz_mark), null, Modifier.size(28.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.cruiz_name), color = Ink, fontSize = 21.sp, fontWeight = FontWeight.Bold)
                }
                LauncherButton(stringResource(R.string.cruiz_home), { openFocus.requestFocus() })
            }
            Column(
                Modifier.fillMaxSize().padding(horizontal = 32.dp, vertical = 28.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                Text(stringResource(R.string.cruiz_home), color = Ink, fontSize = 32.sp, fontWeight = FontWeight.Bold)
                Column(
                    Modifier.fillMaxWidth().background(
                        Brush.linearGradient(listOf(Surface, Color(0xFF251B3E))), Shape
                    ).border(1.dp, Color(0xFF383D50), Shape).padding(28.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Text(stringResource(R.string.cruiz_empty), color = Ink, fontSize = 25.sp, fontWeight = FontWeight.SemiBold)
                    Text(stringResource(R.string.cruiz_empty_hint), color = Muted, fontSize = 18.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        LauncherButton(stringResource(R.string.cruiz_open_url), { editing = true },
                            Modifier.focusRequester(openFocus).onFocusChanged {
                                if (BuildConfig.DEBUG && it.isFocused) Log.d("CruizLauncher", "Open URL focused")
                            })
                        if (canResume) {
                            LauncherButton(stringResource(if (live) R.string.cruiz_resume else R.string.cruiz_reopen), onResume, Modifier.focusRequester(resumeFocus).onFocusChanged {
                                if (BuildConfig.DEBUG && it.isFocused) Log.d("CruizLauncher", "Resume focused")
                            })
                        }
                    }
                }
            }
        }
        LaunchedEffect(Unit) {
            if (focusResume && canResume) resumeFocus.requestFocus() else openFocus.requestFocus()
        }
        if (editing) {
            AddressDialog(ready, onDismiss = { editing = false }, onOpen = {
                editing = false
                onOpen(it)
            })
        }
    }
}

@Composable
private fun LauncherButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    Button(
        onClick = onClick, enabled = enabled, modifier = modifier.heightIn(min = 50.dp),
        colors = ButtonDefaults.colors(containerColor = Primary, contentColor = Ink,
            focusedContainerColor = Focus, focusedContentColor = Canvas),
    ) { Text(text, fontSize = 16.sp) }
}

@Composable
private fun AddressDialog(ready: Boolean, onDismiss: () -> Unit, onOpen: (String) -> Unit) {
    val fieldState = rememberTextFieldState()
    val input = fieldState.text.toString()
    var rejected by remember { mutableStateOf<String?>(null) }
    val invalid = rejected == input
    var fieldFocused by remember { mutableStateOf(false) }
    val field = remember { FocusRequester() }
    val submit = {
        val url = websiteAddress(input)
        if (url == null) rejected = input else if (ready) onOpen(url)
    }
    Dialog(onDismissRequest = onDismiss) {
        Column(Modifier.widthIn(max = 480.dp).fillMaxWidth().background(Rail, Shape).padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Text(stringResource(R.string.cruiz_open_url), color = Ink, fontSize = 24.sp)
            val hint = stringResource(R.string.cruiz_address_hint)
            BasicTextField(state = fieldState,
                modifier = Modifier.fillMaxWidth().focusRequester(field).onFocusChanged { fieldFocused = it.isFocused }
                    .border(2.dp, if (fieldFocused) Focus else Muted, Shape).padding(14.dp),
                lineLimits = TextFieldLineLimits.SingleLine, textStyle = TextStyle(color = Ink, fontSize = 18.sp), cursorBrush = SolidColor(Focus),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Go),
                onKeyboardAction = { submit() },
                decorator = { inner -> Box { if (input.isEmpty()) Text(hint, color = Muted); inner() } })
            if (invalid || input.trim().startsWith("http://", ignoreCase = true)) {
                Text(stringResource(if (invalid) R.string.cruiz_invalid else R.string.cruiz_http), color = Ink)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                LauncherButton(stringResource(R.string.open), submit, enabled = ready)
                LauncherButton(stringResource(R.string.cancel), onDismiss)
            }
        }
        LaunchedEffect(Unit) { field.requestFocus() }
    }
}
