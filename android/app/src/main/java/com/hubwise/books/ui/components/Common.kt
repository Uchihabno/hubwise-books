package com.hubwise.books.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.hubwise.books.ui.theme.HubWiseTheme

/*
 * Peças de tela reaproveitadas em várias telas (controls.tsx,
 * layout.tsx e overlays.tsx do protótipo). Escrever uma vez garante
 * o mesmo visual e o mesmo comportamento em todo o app.
 */

enum class ButtonKind { PRIMARY, TONAL, SECONDARY, DANGER }

@Composable
fun AppButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    kind: ButtonKind = ButtonKind.PRIMARY,
    icon: ImageVector? = null,
    small: Boolean = false,
    enabled: Boolean = true,
) {
    val c = HubWiseTheme.colors
    val (bg, fg) = when (kind) {
        ButtonKind.PRIMARY -> c.primaryFill to c.onPrimary
        ButtonKind.TONAL -> c.primarySoft to c.text
        ButtonKind.SECONDARY -> c.surface2 to c.text
        ButtonKind.DANGER -> c.errorFill to Color.White
    }
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.heightIn(min = if (small) 40.dp else 52.dp),
        shape = RoundedCornerShape(if (small) 12.dp else 14.dp),
        colors = ButtonDefaults.buttonColors(containerColor = bg, contentColor = fg),
        contentPadding = ButtonDefaults.ContentPadding,
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(label, style = if (small) MaterialTheme.typography.labelMedium else MaterialTheme.typography.labelLarge)
    }
}

/** Botão só com ícone: sempre com nome para o TalkBack e área de 48 dp. */
@Composable
fun IconAction(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color? = null,
    enabled: Boolean = true,
) {
    IconButton(onClick = onClick, modifier = modifier.size(48.dp), enabled = enabled) {
        Icon(icon, contentDescription = label, tint = if (enabled) tint ?: HubWiseTheme.colors.text else HubWiseTheme.colors.text3)
    }
}

@Composable
fun SectionHeader(title: String, modifier: Modifier = Modifier, actionLabel: String? = null, onAction: (() -> Unit)? = null) {
    val c = HubWiseTheme.colors
    Row(modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(
            title,
            style = MaterialTheme.typography.titleMedium,
            color = c.text,
            modifier = Modifier.weight(1f).semantics { heading() },
        )
        if (actionLabel != null && onAction != null) {
            TextButton(onClick = onAction) { Text(actionLabel, style = MaterialTheme.typography.labelMedium, color = c.accent) }
        }
    }
}

@Composable
fun ProgressLine(value: Float, modifier: Modifier = Modifier, done: Boolean = false, thin: Boolean = false) {
    val c = HubWiseTheme.colors
    LinearProgressIndicator(
        progress = { value },
        modifier = modifier.fillMaxWidth().height(if (thin) 3.dp else 4.dp).clip(CircleShape),
        color = if (done) c.success else c.primary,
        trackColor = c.surface3,
        gapSize = 0.dp, // barra contínua, como no protótipo
        drawStopIndicator = {},
    )
}

@Composable
fun EmptyState(icon: ImageVector, title: String, description: String, modifier: Modifier = Modifier, action: (@Composable () -> Unit)? = null) {
    val c = HubWiseTheme.colors
    Column(modifier.fillMaxWidth().padding(vertical = 32.dp, horizontal = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(72.dp).clip(CircleShape).background(c.primarySoft), contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = null, tint = c.primary, modifier = Modifier.size(32.dp))
        }
        Spacer(Modifier.height(16.dp))
        Text(title, style = MaterialTheme.typography.titleMedium, color = c.text, textAlign = TextAlign.Center)
        Spacer(Modifier.height(6.dp))
        Text(description, style = MaterialTheme.typography.bodyMedium, color = c.text2, textAlign = TextAlign.Center)
        if (action != null) {
            Spacer(Modifier.height(16.dp))
            action()
        }
    }
}

@Composable
fun AppChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    /** MEL-01: bolinha com a cor do status (a cor ensina o que a etiqueta da capa quer dizer) */
    dot: androidx.compose.ui.graphics.Color? = null,
) {
    val c = HubWiseTheme.colors
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label, style = MaterialTheme.typography.labelMedium) },
        leadingIcon = dot?.let { color ->
            {
                androidx.compose.foundation.layout.Box(
                    Modifier
                        .size(10.dp)
                        .clip(androidx.compose.foundation.shape.CircleShape)
                        .background(color),
                )
            }
        },
        modifier = modifier.heightIn(min = 40.dp),
        shape = RoundedCornerShape(20.dp),
        colors = FilterChipDefaults.filterChipColors(
            containerColor = c.surface2,
            labelColor = c.text2,
            selectedContainerColor = c.primaryFill,
            selectedLabelColor = c.onPrimary,
        ),
        border = null,
    )
}

/** Linha de ação dentro de uma folha (menu ⋮, ordenar). */
@Composable
fun SheetRow(
    label: String,
    onClick: () -> Unit,
    icon: ImageVector? = null,
    danger: Boolean = false,
    trailing: ImageVector? = null,
    role: Role = Role.Button,
    selected: Boolean? = null,
) {
    val c = HubWiseTheme.colors
    val color = if (danger) c.error else c.text
    // com "selected": opção de escolha única (o TalkBack lê "selecionado"); sem: botão comum
    val click = if (selected != null) {
        Modifier.selectable(selected = selected, role = role, onClick = onClick)
    } else {
        Modifier.clickable(role = role, onClick = onClick)
    }
    Row(
        Modifier
            .fillMaxWidth()
            .then(click)
            .heightIn(min = 56.dp)
            .padding(horizontal = 24.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        if (icon != null) Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(22.dp))
        Text(label, style = MaterialTheme.typography.bodyLarge, color = color, modifier = Modifier.weight(1f))
        if (trailing != null) Icon(trailing, contentDescription = null, tint = c.accent, modifier = Modifier.size(20.dp))
    }
}

/** Diálogo de confirmação (ConfirmDialog do protótipo). */
@Composable
fun ConfirmDialog(
    title: String,
    message: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    danger: Boolean = false,
    dismissLabel: String = "Cancelar",
) {
    val c = HubWiseTheme.colors
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = c.surface,
        title = { Text(title, style = MaterialTheme.typography.titleMedium, color = c.text) },
        text = { Text(message, style = MaterialTheme.typography.bodyLarge, color = c.text2) },
        confirmButton = {
            AppButton(confirmLabel, onConfirm, kind = if (danger) ButtonKind.DANGER else ButtonKind.PRIMARY, small = true)
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(dismissLabel, style = MaterialTheme.typography.labelLarge, color = c.text2) }
        },
    )
}
