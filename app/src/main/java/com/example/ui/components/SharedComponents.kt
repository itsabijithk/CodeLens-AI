package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Inbox
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.FlowchartEdge
import com.example.data.FlowchartNode
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LensCyan
import com.example.ui.theme.LensSky
import com.example.ui.theme.SignalAmber
import com.example.ui.theme.SignalEmerald

@Composable
fun SectionHeader(title: String, subtitle: String? = null, trailing: @Composable (() -> Unit)? = null) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        trailing?.invoke()
    }
}

@Composable
fun CodeBlockCard(
    label: String,
    code: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = label.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(12.dp)
            ) {
                Text(
                    text = code.ifBlank { "// No code" },
                    fontFamily = JetBrainsMonoFontFamily,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@Composable
fun LanguageDropdownButton(
    label: String,
    selected: String,
    options: List<String>,
    onSelect: (String) -> Unit,
    testTag: String
) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        OutlinedButton(
            onClick = { expanded = true },
            modifier = Modifier.testTag(testTag),
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            colors = ButtonDefaults.outlinedButtonColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                contentColor = MaterialTheme.colorScheme.onSurface
            )
        ) {
            Text(
                text = "$label: $selected",
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            options.forEach { lang ->
                DropdownMenuItem(
                    text = { Text(lang, fontFamily = JetBrainsMonoFontFamily) },
                    onClick = {
                        expanded = false
                        onSelect(lang)
                    }
                )
            }
        }
    }
}

@Composable
fun ModeChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label, style = MaterialTheme.typography.labelLarge) },
        modifier = Modifier.testTag(testTag),
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
            selectedLabelColor = MaterialTheme.colorScheme.primary
        ),
        border = FilterChipDefaults.filterChipBorder(
            enabled = true,
            selected = selected,
            borderColor = MaterialTheme.colorScheme.outline,
            selectedBorderColor = MaterialTheme.colorScheme.primary
        )
    )
}

@Composable
fun ErrorBanner(message: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.errorContainer,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Outlined.ErrorOutline,
                contentDescription = "Error",
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.width(10.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onErrorContainer
            )
        }
    }
}

@Composable
fun EmptyStateCard(title: String, hint: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = Icons.Outlined.Inbox,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(32.dp)
            )
            Spacer(Modifier.height(10.dp))
            Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
            Spacer(Modifier.height(4.dp))
            Text(hint, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
fun StatusPill(text: String, accent: Color = MaterialTheme.colorScheme.primary) {
    Surface(
        color = accent.copy(alpha = 0.14f),
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f))
    ) {
        Text(
            text = text.uppercase(),
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = accent,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

/**
 * Native Jetpack Compose Canvas flowchart renderer shared conceptually with Web SVG renderer.
 */
@Composable
fun FlowchartDiagram(
    nodes: List<FlowchartNode>,
    edges: List<FlowchartEdge>,
    modifier: Modifier = Modifier
) {
    val surfaceColor = MaterialTheme.colorScheme.surfaceContainerLowest
    val outlineColor = MaterialTheme.colorScheme.outline
    val textColor = MaterialTheme.colorScheme.onSurface
    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.secondary
    val rowHeightDp = 76.dp
    val canvasHeight = (nodes.size.coerceAtLeast(1) * 76 + 32).dp

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = surfaceColor,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, outlineColor)
    ) {
        Box(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(canvasHeight)
            ) {
                val nodeWidth = (size.width * 0.72f).coerceAtMost(280.dp.toPx())
                val nodeHeight = 44.dp.toPx()
                val centerX = size.width / 2f
                val stepY = rowHeightDp.toPx()

                val centers = mutableMapOf<String, Offset>()
                nodes.forEachIndexed { index, node ->
                    val y = 24.dp.toPx() + index * stepY + nodeHeight / 2f
                    centers[node.id] = Offset(centerX, y)
                }

                // Draw edges
                edges.forEachIndexed { idx, edge ->
                    val start = centers[edge.from]
                    val end = centers[edge.to]
                    if (start != null && end != null) {
                        val isLoopBack = end.y < start.y
                        if (isLoopBack) {
                            val sideX = (centerX + nodeWidth / 2f + 22.dp.toPx()).coerceAtMost(size.width - 8.dp.toPx())
                            val path = Path().apply {
                                moveTo(centerX + nodeWidth / 2f, start.y)
                                lineTo(sideX, start.y)
                                lineTo(sideX, end.y)
                                lineTo(centerX + nodeWidth / 2f, end.y)
                            }
                            drawPath(path, color = SignalAmber.copy(alpha = 0.75f), style = Stroke(width = 2.dp.toPx()))
                        } else {
                            val fromY = start.y + nodeHeight / 2f
                            val toY = end.y - nodeHeight / 2f
                            drawLine(
                                color = primaryColor.copy(alpha = 0.75f),
                                start = Offset(start.x, fromY),
                                end = Offset(end.x, toY),
                                strokeWidth = 2.dp.toPx()
                            )
                            val arrowSize = 6.dp.toPx()
                            val arrow = Path().apply {
                                moveTo(end.x, toY)
                                lineTo(end.x - arrowSize, toY - arrowSize * 1.4f)
                                lineTo(end.x + arrowSize, toY - arrowSize * 1.4f)
                                close()
                            }
                            drawPath(arrow, color = primaryColor)
                        }
                    } else if (idx == 0 && nodes.size > 1) {
                        // Safe no-op for invalid edge references
                    }
                }

                // Draw node shapes
                nodes.forEach { node ->
                    val c = centers[node.id] ?: return@forEach
                    val topLeft = Offset(c.x - nodeWidth / 2f, c.y - nodeHeight / 2f)
                    val accent = when (node.type) {
                        "start" -> SignalEmerald
                        "end" -> secondaryColor
                        "decision" -> SignalAmber
                        "io" -> Color(0xFFA78BFA)
                        else -> primaryColor
                    }
                    val radius = when (node.type) {
                        "start", "end" -> nodeHeight / 2f
                        "decision" -> 4.dp.toPx()
                        else -> 10.dp.toPx()
                    }
                    drawRoundRect(
                        color = accent.copy(alpha = 0.14f),
                        topLeft = topLeft,
                        size = Size(nodeWidth, nodeHeight),
                        cornerRadius = CornerRadius(radius, radius)
                    )
                    drawRoundRect(
                        color = accent,
                        topLeft = topLeft,
                        size = Size(nodeWidth, nodeHeight),
                        cornerRadius = CornerRadius(radius, radius),
                        style = Stroke(width = 1.5.dp.toPx())
                    )
                }
            }

            // Overlay crisp Compose text labels aligned identically to node slots
            Column(modifier = Modifier.fillMaxWidth()) {
                Spacer(Modifier.height(24.dp))
                nodes.forEach { node ->
                    val edgeHint = edges.firstOrNull { it.from == node.id && it.label.isNotBlank() }?.label
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "${node.type.uppercase()}: ${node.label}",
                            style = MaterialTheme.typography.labelMedium,
                            color = textColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 44.dp)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        if (!edgeHint.isNullOrBlank()) {
                            Text(
                                text = edgeHint,
                                style = MaterialTheme.typography.labelSmall,
                                color = SignalAmber
                            )
                        }
                    }
                }
            }
        }
    }
}
