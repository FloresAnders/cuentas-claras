package cr.floresanders.cuentasclaras.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AttachMoney
import androidx.compose.material.icons.rounded.CurrencyExchange
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import cr.floresanders.cuentasclaras.data.AppSettings
import cr.floresanders.cuentasclaras.data.Currency
import cr.floresanders.cuentasclaras.data.ThemeMode
import cr.floresanders.cuentasclaras.util.Money
import kotlin.math.abs

private val ThemeMode.label: String
    get() = when (this) {
        ThemeMode.SYSTEM -> "Sistema"
        ThemeMode.LIGHT -> "Claro"
        ThemeMode.DARK -> "Oscuro"
    }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    settings: AppSettings,
    onThemeMode: (ThemeMode) -> Unit,
    onMainCurrency: (Currency) -> Unit,
    onRate: (Double) -> Unit
) {
    var rateText by rememberSaveable(settings.crcPerUsd) {
        mutableStateOf(Money.formatRateInput(settings.crcPerUsd))
    }
    val parsedRate = Money.parseRate(rateText)
    val rateError: String? = when {
        rateText.isBlank() -> null
        parsedRate == null || parsedRate <= 0.0 -> "Escribe una tasa mayor a cero"
        else -> null
    }
    val canApply = parsedRate != null && parsedRate > 0.0 && abs(parsedRate - settings.crcPerUsd) > 0.0001

    Column(Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text("Ajustes", fontWeight = FontWeight.Bold) },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.background
            )
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(top = 4.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            SettingsCard(
                icon = Icons.Rounded.Palette,
                title = "Apariencia",
                subtitle = "Elige el tema o deja que siga al sistema."
            ) {
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    ThemeMode.entries.forEachIndexed { index, mode ->
                        SegmentedButton(
                            selected = settings.themeMode == mode,
                            onClick = { onThemeMode(mode) },
                            shape = SegmentedButtonDefaults.itemShape(index = index, count = ThemeMode.entries.size),
                            icon = {}
                        ) {
                            Text(mode.label)
                        }
                    }
                }
            }

            SettingsCard(
                icon = Icons.Rounded.AttachMoney,
                title = "Moneda principal",
                subtitle = "Los totales se muestran en esta moneda. Cada deuda conserva la moneda con la que la registraste."
            ) {
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    Currency.entries.forEachIndexed { index, currency ->
                        SegmentedButton(
                            selected = settings.mainCurrency == currency,
                            onClick = { onMainCurrency(currency) },
                            shape = SegmentedButtonDefaults.itemShape(index = index, count = Currency.entries.size)
                        ) {
                            Text(if (currency == Currency.CRC) "Colones (₡)" else "Dólares ($)")
                        }
                    }
                }
            }

            SettingsCard(
                icon = Icons.Rounded.CurrencyExchange,
                title = "Tipo de cambio",
                subtitle = "Se usa para convertir deudas en dólares a colones (y al revés) en los totales generales y por persona."
            ) {
                OutlinedTextField(
                    value = rateText,
                    onValueChange = { rateText = it },
                    label = { Text("Colones por 1 dólar") },
                    prefix = { Text("₡") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    isError = rateError != null,
                    supportingText = if (rateError != null) {
                        { Text(rateError) }
                    } else {
                        { Text("Ejemplo: 510,00") }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = {
                        val rate = parsedRate
                        if (rate != null && rate > 0.0) onRate(rate)
                    },
                    enabled = canApply,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Aplicar tipo de cambio", fontWeight = FontWeight.SemiBold)
                }
            }

            SettingsCard(
                icon = Icons.Rounded.Lock,
                title = "Tus datos son solo tuyos",
                subtitle = "Todo se guarda automáticamente en este teléfono. La app no pide cuenta, no se conecta a internet y no envía datos a ningún lado."
            ) {
                Text(
                    text = "Cuentas Claras · Versión 1.1.0",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Text(
                text = "Hecha con cariño para FloresAnders · Costa Rica",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp)
            )
        }
    }
}

@Composable
private fun SettingsCard(
    icon: ImageVector,
    title: String,
    subtitle: String?,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(18.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.secondaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
            if (subtitle != null) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.height(14.dp))
            content()
        }
    }
}
