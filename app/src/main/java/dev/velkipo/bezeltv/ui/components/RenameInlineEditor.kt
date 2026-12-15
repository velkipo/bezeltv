package dev.velkipo.bezeltv.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Button
import androidx.tv.material3.ButtonDefaults
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import dev.velkipo.bezeltv.R
import dev.velkipo.bezeltv.ui.theme.BezelColors
import dev.velkipo.bezeltv.ui.theme.tvTouchClick

/**
 * Shared TV-friendly rename block using [BasicTextField] with [ImeAction.Done]
 * so pressing Done/Enter on the TV keyboard immediately saves the custom label.
 */
@Composable
fun RenameSection(
    defaultLabel: String,
    customLabel: String?,
    editingName: Boolean,
    onEditingChange: (Boolean) -> Unit,
    onSaveLabel: (String?) -> Unit,
    triggerModifier: Modifier = Modifier
) {
    var draftName by remember(defaultLabel, customLabel) {
        mutableStateOf(customLabel ?: defaultLabel)
    }
    val textFieldFocus = remember { FocusRequester() }
    val triggerFocus = remember { FocusRequester() }
    var hadEdited by remember { mutableStateOf(false) }
    val keyboardController = LocalSoftwareKeyboardController.current

    fun commitSave() {
        val cleaned = draftName.trim()
        onSaveLabel(if (cleaned.isEmpty() || cleaned == defaultLabel) null else cleaned)
        keyboardController?.hide()
        onEditingChange(false)
    }

    LaunchedEffect(editingName) {
        if (editingName) {
            hadEdited = true
            draftName = customLabel ?: defaultLabel
            textFieldFocus.requestFocus()
            keyboardController?.show()
        } else if (hadEdited) {
            hadEdited = false
            runCatching { triggerFocus.requestFocus() }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(BezelColors.SurfaceContainerHigh, RoundedCornerShape(18.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = stringResource(R.string.app_custom_name_label),
            style = MaterialTheme.typography.titleMedium,
            color = BezelColors.TextPrimary
        )
        if (editingName) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(BezelColors.SurfaceTheme, RoundedCornerShape(12.dp))
                    .border(1.dp, BezelColors.ChassisOutline, RoundedCornerShape(12.dp))
                    .padding(horizontal = 14.dp, vertical = 12.dp)
            ) {
                if (draftName.isEmpty()) {
                    Text(
                        text = stringResource(R.string.app_custom_name_hint),
                        style = MaterialTheme.typography.bodyMedium,
                        color = BezelColors.TextSecondary
                    )
                }
                BasicTextField(
                    value = draftName,
                    onValueChange = { draftName = it },
                    singleLine = true,
                    cursorBrush = SolidColor(BezelColors.TextPrimary),
                    textStyle = TextStyle(
                        color = BezelColors.TextPrimary,
                        fontSize = 16.sp
                    ),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { commitSave() }),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(textFieldFocus)
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                RenameActionButton(
                    label = stringResource(R.string.action_save),
                    onClick = { commitSave() }
                )
                RenameActionButton(
                    label = stringResource(R.string.action_cancel),
                    onClick = {
                        draftName = customLabel ?: defaultLabel
                        keyboardController?.hide()
                        onEditingChange(false)
                    }
                )
            }
        } else {
            Text(
                text = customLabel?.takeIf { it.isNotBlank() }
                    ?: stringResource(R.string.app_custom_name_default),
                style = MaterialTheme.typography.bodyMedium,
                color = BezelColors.TextSecondary
            )
            RenameActionButton(
                label = stringResource(R.string.app_custom_name_label),
                onClick = { onEditingChange(true) },
                modifier = triggerModifier.focusRequester(triggerFocus)
            )
        }
    }
}

@Composable
private fun RenameActionButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Button(
        onClick = onClick,
        modifier = modifier.tvTouchClick(onClick = onClick),
        colors = ButtonDefaults.colors(
            containerColor = BezelColors.SurfaceContainerHighest,
            contentColor = BezelColors.TextPrimary,
            focusedContainerColor = BezelColors.TextPrimary,
            focusedContentColor = BezelColors.SurfaceTheme
        )
    ) {
        Text(
            text = label,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
