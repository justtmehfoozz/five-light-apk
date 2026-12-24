package com.example.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
fun BoxScope.MorphLanguageMenu(
    options: List<String>,
    selected: String,
    onSelect: (String) -> Unit,
    glass: @Composable (Shape) -> Modifier,
    icon: @Composable () -> Unit,
    modifier: Modifier = Modifier
) {
    var open by remember { mutableStateOf(false) }

    MorphMenu(
        open = open,
        onOpenChange = { open = it },
        glass = glass,
        icon = icon,
        modifier = modifier
    ) { close ->
        options.forEach { option ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .clickable(enabled = open) {
                        onSelect(option)
                        close()
                    }
                    .padding(horizontal = 20.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    option,
                    Modifier.weight(1f),
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = if (option == selected) FontWeight.Bold else FontWeight.Normal
                )
                if (option == selected) {
                    Icon(
                        Icons.Default.Check,
                        null,
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}
