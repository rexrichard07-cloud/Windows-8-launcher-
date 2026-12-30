package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CalcHistoryEntry
import com.example.data.CalculatorEngine
import com.example.data.UnitCategory
import com.example.data.UnitConverter
import com.example.ui.components.MetroEmptyState
import com.example.ui.components.MetroHubHeader
import com.example.ui.components.MetroPrimaryButton
import com.example.ui.components.MetroSectionHeading
import com.example.ui.theme.BrandCalcTeal
import com.example.ui.theme.LocalMetroExtras

@Composable
fun CalculatorScreen(
    history: List<CalcHistoryEntry>,
    hubColor: Color = BrandCalcTeal,
    saveHistory: Boolean = true,
    showBatteryPercent: Boolean = false,
    onOpenHubSettings: () -> Unit = {},
    onRecordCalc: (expression: String, result: String) -> Unit,
    onClearHistory: () -> Unit,
    onSpeakResult: (String) -> Unit,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val cs = MaterialTheme.colorScheme
    val extras = LocalMetroExtras.current

    var selectedTab by remember { mutableIntStateOf(0) }
    var expression by remember { mutableStateOf("") }
    var livePreview by remember { mutableStateOf("0") }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var useDegrees by remember { mutableStateOf(true) }
    var memory by remember { mutableDoubleStateOf(0.0) }

    fun recomputePreview(expr: String) {
        if (expr.isBlank()) {
            livePreview = "0"
            errorMsg = null
            return
        }
        CalculatorEngine.evaluate(expr, useDegrees)
            .onSuccess {
                livePreview = CalculatorEngine.formatResult(it)
                errorMsg = null
            }
            .onFailure {
                // Don't show intrusive errors while mid-typing
            }
    }

    fun appendToken(token: String) {
        errorMsg = null
        expression += token
        recomputePreview(expression)
    }

    fun evaluateNow() {
        if (expression.isBlank()) return
        CalculatorEngine.evaluate(expression, useDegrees)
            .onSuccess { v ->
                val formatted = CalculatorEngine.formatResult(v)
                if (saveHistory) onRecordCalc(expression, formatted)
                onSpeakResult("Equals $formatted")
                expression = formatted
                livePreview = formatted
                errorMsg = null
            }
            .onFailure { e ->
                errorMsg = e.message ?: "Error"
            }
    }

    fun copyResult(text: String) {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        cm?.setPrimaryClip(ClipData.newPlainText("Calculator result", text))
        onSpeakResult("Copied $text")
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(cs.background),
    ) {
        MetroHubHeader(
            appTitle = "calculator",
            tabs = listOf("standard", "scientific", "converter", "history"),
            selectedTab = selectedTab,
            onTabSelected = { selectedTab = it },
            onBack = onBack,
            accentOverride = hubColor,
            showBatteryPercent = showBatteryPercent,
            onOpenHubSettings = onOpenHubSettings,
        )

        when (selectedTab) {
            0, 1 -> {
                val isSci = selectedTab == 1
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                    verticalArrangement = Arrangement.Bottom,
                ) {
                    // Compact display panel
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp, vertical = 4.dp),
                        verticalArrangement = Arrangement.Bottom,
                        horizontalAlignment = Alignment.End,
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                if (memory != 0.0) {
                                    Text("M=${CalculatorEngine.formatResult(memory)}", style = MaterialTheme.typography.labelMedium, color = hubColor)
                                }
                                Box(
                                    modifier = Modifier
                                        .border(1.dp, hubColor)
                                        .clickable {
                                            useDegrees = !useDegrees
                                            recomputePreview(expression)
                                        }
                                        .padding(horizontal = 10.dp, vertical = 4.dp),
                                ) {
                                    Text(
                                        text = if (useDegrees) "DEG" else "RAD",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = hubColor,
                                    )
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clickable { copyResult(livePreview) }
                                    .semantics { contentDescription = "Copy result" },
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(Icons.Default.ContentCopy, contentDescription = null, tint = extras.subtleText, modifier = Modifier.size(18.dp))
                            }
                        }

                        Text(
                            text = expression.ifBlank { "0" },
                            style = MaterialTheme.typography.titleLarge,
                            color = extras.subtleText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.End,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Text(
                            text = errorMsg ?: livePreview,
                            style = MaterialTheme.typography.displayMedium.copy(
                                fontSize = if ((errorMsg ?: livePreview).length > 10) 28.sp else 40.sp,
                                fontWeight = FontWeight.Light,
                            ),
                            color = if (errorMsg != null) cs.error else cs.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.End,
                            modifier = Modifier.fillMaxWidth().testTag("calc_result_text"),
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    // Compact memory bar
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        listOf("MC", "MR", "M+", "M-").forEach { m ->
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .background(cs.surfaceVariant)
                                    .clickable {
                                        val cur = CalculatorEngine.evaluate(expression.ifBlank { livePreview }, useDegrees).getOrNull() ?: 0.0
                                        when (m) {
                                            "MC" -> memory = 0.0
                                            "MR" -> appendToken(CalculatorEngine.formatResult(memory))
                                            "M+" -> memory += cur
                                            "M-" -> memory -= cur
                                        }
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(m, style = MaterialTheme.typography.labelMedium, color = hubColor)
                            }
                        }
                    }

                    if (isSci) {
                        val sciRows = listOf(
                            listOf("sin(", "cos(", "tan(", "ln(", "log("),
                            listOf("√(", "^", "!", "(", ")"),
                            listOf("π", "e", "asin(", "acos(", "atan("),
                        )
                        sciRows.forEach { row ->
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                row.forEach { tok ->
                                    CalcKeyButton(
                                        label = tok.removeSuffix("("),
                                        bg = cs.surfaceVariant,
                                        fg = hubColor,
                                        height = 48,
                                        modifier = Modifier.weight(1f),
                                        onClick = { appendToken(tok) },
                                    )
                                }
                            }
                        }
                    }

                    // Compact main keypad (48.dp minimum accessible touch height)
                    val keyRows = listOf(
                        listOf("C", "⌫", "%", "÷"),
                        listOf("7", "8", "9", "×"),
                        listOf("4", "5", "6", "−"),
                        listOf("1", "2", "3", "+"),
                        listOf("±", "0", ".", "="),
                    )
                    keyRows.forEach { row ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            row.forEach { label ->
                                val isOp = label in listOf("÷", "×", "−", "+")
                                val isEq = label == "="
                                val bg = when {
                                    isEq -> hubColor
                                    isOp -> hubColor.copy(alpha = 0.22f)
                                    label == "C" -> cs.error.copy(alpha = 0.18f)
                                    else -> cs.surfaceVariant
                                }
                                val fg = when {
                                    isEq -> Color.White
                                    isOp -> hubColor
                                    label == "C" -> cs.error
                                    else -> cs.onBackground
                                }
                                CalcKeyButton(
                                    label = label,
                                    bg = bg,
                                    fg = fg,
                                    height = 48,
                                    modifier = Modifier.weight(1f),
                                    testTag = "calc_key_$label",
                                    onClick = {
                                        when (label) {
                                            "C" -> {
                                                expression = ""
                                                livePreview = "0"
                                                errorMsg = null
                                            }
                                            "⌫" -> {
                                                expression = expression.dropLast(1)
                                                recomputePreview(expression)
                                            }
                                            "±" -> {
                                                expression = if (expression.startsWith("-")) expression.drop(1) else "-$expression"
                                                recomputePreview(expression)
                                            }
                                            "=" -> evaluateNow()
                                            else -> appendToken(label)
                                        }
                                    },
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                }
            }

            2 -> UnitConverterTab(modifier = Modifier.weight(1f).fillMaxWidth())

            3 -> {
                Column(modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        MetroSectionHeading("History")
                        if (history.isNotEmpty()) {
                            Text(
                                text = "CLEAR",
                                style = MaterialTheme.typography.labelMedium,
                                color = BrandCalcTeal,
                                modifier = Modifier.clickable(onClick = onClearHistory).padding(12.dp),
                            )
                        }
                    }
                    if (history.isEmpty()) {
                        MetroEmptyState(Icons.Default.History, "No calculations yet", "Evaluated expressions are saved here so you can tap to reuse them.")
                    } else {
                        LazyColumn(contentPadding = PaddingValues(bottom = 16.dp)) {
                            items(history, key = { it.id }) { item ->
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            expression = item.result
                                            livePreview = item.result
                                            selectedTab = 0
                                        }
                                        .padding(vertical = 12.dp),
                                ) {
                                    Text(item.expression, style = MaterialTheme.typography.bodyMedium, color = extras.subtleText)
                                    Text("= ${item.result}", style = MaterialTheme.typography.headlineMedium, color = cs.onBackground)
                                }
                                HorizontalDivider(color = extras.borderColor)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CalcKeyButton(
    label: String,
    bg: Color,
    fg: Color,
    height: Int,
    modifier: Modifier = Modifier,
    testTag: String = "",
    onClick: () -> Unit,
) {
    val extras = LocalMetroExtras.current
    Box(
        modifier = modifier
            .height(height.dp)
            .background(bg)
            .then(if (extras.highContrast) Modifier.border(1.dp, extras.borderColor) else Modifier)
            .clickable(role = Role.Button, onClick = onClick)
            .let { if (testTag.isNotEmpty()) it.testTag(testTag) else it }
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.headlineSmall.copy(
                fontWeight = if (label == "=") FontWeight.Bold else FontWeight.Normal,
            ),
            color = fg,
            maxLines = 1,
        )
    }
}

@Composable
private fun UnitConverterTab(modifier: Modifier = Modifier) {
    val cs = MaterialTheme.colorScheme
    val extras = LocalMetroExtras.current

    var category by remember { mutableStateOf(UnitCategory.LENGTH) }
    var fromIdx by remember(category) { mutableIntStateOf(0) }
    var toIdx by remember(category) { mutableIntStateOf(1.coerceAtMost(category.units.lastIndex)) }
    var inputText by remember { mutableStateOf("1") }

    val fromUnit = category.units[fromIdx]
    val toUnit = category.units[toIdx]
    val numeric = inputText.toDoubleOrNull() ?: 0.0
    val converted = UnitConverter.convert(category, numeric, fromUnit, toUnit)

    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        MetroSectionHeading("Category")
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            UnitCategory.entries.forEach { cat ->
                val active = cat == category
                Box(
                    modifier = Modifier
                        .background(if (active) BrandCalcTeal else cs.surfaceVariant)
                        .border(1.dp, if (active) BrandCalcTeal else extras.borderColor)
                        .clickable { category = cat }
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                ) {
                    Text(
                        text = cat.label.lowercase(),
                        style = MaterialTheme.typography.labelLarge,
                        color = if (active) Color.White else cs.onBackground,
                    )
                }
            }
        }

        OutlinedTextField(
            value = inputText,
            onValueChange = { inputText = it },
            label = { Text("Value in ${fromUnit.name} (${fromUnit.symbol})") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            MetroPrimaryButton(
                text = "from: ${fromUnit.symbol}",
                filled = false,
                onClick = { fromIdx = (fromIdx + 1) % category.units.size },
                modifier = Modifier.weight(1f),
            )
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .background(BrandCalcTeal)
                    .clickable {
                        val tmp = fromIdx
                        fromIdx = toIdx
                        toIdx = tmp
                    }
                    .semantics { contentDescription = "Swap units" },
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Default.SwapVert, contentDescription = null, tint = Color.White)
            }
            MetroPrimaryButton(
                text = "to: ${toUnit.symbol}",
                filled = false,
                onClick = { toIdx = (toIdx + 1) % category.units.size },
                modifier = Modifier.weight(1f),
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(BrandCalcTeal)
                .padding(18.dp),
        ) {
            Column {
                Text(
                    text = "${CalculatorEngine.formatResult(numeric)} ${fromUnit.symbol} =",
                    style = MaterialTheme.typography.bodyLarge,
                    color = Color.White.copy(alpha = 0.85f),
                )
                Text(
                    text = "${CalculatorEngine.formatResult(converted)} ${toUnit.symbol}",
                    style = MaterialTheme.typography.displaySmall,
                    color = Color.White,
                )
                Text(
                    text = toUnit.name,
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White.copy(alpha = 0.85f),
                )
            }
        }
    }
}
