package com.drdisagree.teledrive.presentation.onboarding.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.semantics.contentType
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.drdisagree.teledrive.presentation.components.dpadExit

@OptIn(ExperimentalComposeUiApi::class)
@Composable
internal fun OnboardingField(
    value: String,
    onChange: (String) -> Unit,
    label: String,
    supportingText: String? = null,
    keyboardType: KeyboardType = KeyboardType.Text,
    imeAction: ImeAction = ImeAction.Done,
    onImeAction: (() -> Unit)? = null,
    autofillContentType: ContentType? = null,
    monospace: Boolean = false,
    password: Boolean = false,
    enabled: Boolean = true,
    prefix: String? = null
) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        enabled = enabled,
        label = { Text(label) },
        prefix = prefix?.let {
            {
                Text(text = it, modifier = Modifier.padding(end = PREFIX_GAP))
            }
        },
        supportingText = supportingText?.let { { Text(it) } },
        singleLine = true,
        textStyle = if (monospace) {
            MaterialTheme.typography.bodyLarge.copy(fontFamily = FontFamily.Monospace)
        } else {
            MaterialTheme.typography.bodyLarge
        },
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType, imeAction = imeAction),
        // No handler: keep the platform defaults (Next moves focus, Done
        // dismisses) instead of swallowing the key.
        keyboardActions = if (onImeAction != null) {
            KeyboardActions(onNext = { onImeAction() }, onDone = { onImeAction() })
        } else {
            KeyboardActions()
        },
        visualTransformation = if (password) {
            PasswordVisualTransformation()
        } else {
            VisualTransformation.None
        },
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (autofillContentType != null) {
                    Modifier.semantics { contentType = autofillContentType }
                } else {
                    Modifier
                }
            )
            .dpadExit()
    )
}

private val PREFIX_GAP = 4.dp
