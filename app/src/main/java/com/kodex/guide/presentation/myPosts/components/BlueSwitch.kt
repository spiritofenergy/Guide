package com.kodex.guide.presentation.myPosts.components

import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.kodex.guide.ui.theme.ColorBlue
@Composable
fun BlueSwitch(
        checked: Boolean,
        onCheckedChange: (Boolean) -> Unit,
        modifier: Modifier = Modifier,
        enabled: Boolean = true,
        checkedThumbColor: Color = Color.White,
        checkedTrackColor: Color = ColorBlue,
        checkedBorderColor: Color = ColorBlue,
        uncheckedThumbColor: Color = Color.White,
        uncheckedTrackColor: Color = ColorBlue.copy(alpha = 0.3f),
        uncheckedBorderColor: Color = ColorBlue.copy(alpha = 0.5f),
    ) {
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = modifier,
            enabled = enabled,
            colors = SwitchDefaults.colors(
                checkedThumbColor = checkedThumbColor,
                checkedTrackColor = checkedTrackColor,
                checkedBorderColor = checkedBorderColor,
                uncheckedThumbColor = uncheckedThumbColor,
                uncheckedTrackColor = uncheckedTrackColor,
                uncheckedBorderColor = uncheckedBorderColor,
            )
        )
    }

