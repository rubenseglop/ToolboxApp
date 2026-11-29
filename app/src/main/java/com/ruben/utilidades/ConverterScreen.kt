package com.ruben.utilidades

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import java.math.BigDecimal
import java.math.BigInteger
import java.math.MathContext
import java.math.RoundingMode

private data class UnitDef(val name: String, val symbol: String, val factor: Double)
private data class UnitGroup(val name: String, val units: List<UnitDef>)

private val unitGroups = listOf(
    UnitGroup("Longitud", listOf(UnitDef("Milímetros","mm",0.001), UnitDef("Centímetros","cm",0.01), UnitDef("Metros","m",1.0), UnitDef("Kilómetros","km",1000.0), UnitDef("Pulgadas","in",0.0254), UnitDef("Pies","ft",0.3048), UnitDef("Yardas","yd",0.9144), UnitDef("Millas","mi",1609.344))),
    UnitGroup("Superficie", listOf(UnitDef("Milímetros cuadrados","mm²",0.000001), UnitDef("Centímetros cuadrados","cm²",0.0001), UnitDef("Metros cuadrados","m²",1.0), UnitDef("Hectáreas","ha",10000.0), UnitDef("Kilómetros cuadrados","km²",1000000.0), UnitDef("Pies cuadrados","ft²",0.09290304), UnitDef("Acres","ac",4046.8564224))),
    UnitGroup("Volumen", listOf(UnitDef("Mililitros","ml",0.001), UnitDef("Centímetros cúbicos","cm³",0.001), UnitDef("Litros","l",1.0), UnitDef("Metros cúbicos","m³",1000.0), UnitDef("Galones US","gal US",3.785411784), UnitDef("Galones imperiales","gal UK",4.54609), UnitDef("Onzas líquidas US","fl oz",0.0295735295625), UnitDef("Tazas US","cup",0.2365882365))),
    UnitGroup("Masa y peso", listOf(UnitDef("Miligramos","mg",0.000001), UnitDef("Gramos","g",0.001), UnitDef("Kilogramos","kg",1.0), UnitDef("Toneladas","t",1000.0), UnitDef("Onzas","oz",0.028349523125), UnitDef("Libras","lb",0.45359237), UnitDef("Stone","st",6.35029318))),
    UnitGroup("Tiempo", listOf(UnitDef("Milisegundos","ms",0.001), UnitDef("Segundos","s",1.0), UnitDef("Minutos","min",60.0), UnitDef("Horas","h",3600.0), UnitDef("Días","d",86400.0), UnitDef("Semanas","sem",604800.0), UnitDef("Años (365 días)","año",31536000.0))),
    UnitGroup("Velocidad", listOf(UnitDef("Metros/segundo","m/s",1.0), UnitDef("Kilómetros/hora","km/h",0.2777777778), UnitDef("Millas/hora","mph",0.44704), UnitDef("Nudos","kn",0.5144444444))),
    UnitGroup("Almacenamiento", listOf(UnitDef("Bits","bit",0.125), UnitDef("Bytes","B",1.0), UnitDef("Kilobytes (KB)","KB",1000.0), UnitDef("Megabytes (MB)","MB",1000000.0), UnitDef("Gigabytes (GB)","GB",1e9), UnitDef("Terabytes (TB)","TB",1e12), UnitDef("Kibibytes (KiB)","KiB",1024.0), UnitDef("Mebibytes (MiB)","MiB",1048576.0), UnitDef("Gibibytes (GiB)","GiB",1073741824.0), UnitDef("Tebibytes (TiB)","TiB",1099511627776.0))),
    UnitGroup("Temperatura", listOf(UnitDef("Celsius","°C",1.0), UnitDef("Fahrenheit","°F",1.0), UnitDef("Kelvin","K",1.0))),
    UnitGroup("Presión", listOf(UnitDef("Pascales","Pa",1.0), UnitDef("Kilopascales","kPa",1000.0), UnitDef("Bares","bar",100000.0), UnitDef("Atmósferas","atm",101325.0), UnitDef("PSI","psi",6894.757293))),
    UnitGroup("Energía", listOf(UnitDef("Julios","J",1.0), UnitDef("Kilojulios","kJ",1000.0), UnitDef("Calorías","cal",4.184), UnitDef("Kilocalorías","kcal",4184.0), UnitDef("Vatios-hora","Wh",3600.0), UnitDef("Kilovatios-hora","kWh",3600000.0)))
)

@Composable
fun ConverterScreen() {
    var mode by remember { mutableStateOf("Unidades") }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text("Calculadora y conversor", style = MaterialTheme.typography.headlineSmall)
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            listOf("Unidades", "Bases").forEachIndexed { index, item ->
                SegmentedButton(selected = mode == item, onClick = { mode = item }, shape = SegmentedButtonDefaults.itemShape(index, 2)) { Text(item) }
            }
        }
        if (mode == "Unidades") UnitConverter()
        else BaseConverter()
    }
}

@Composable
private fun UnitConverter() {
    var groupName by remember { mutableStateOf(unitGroups.first().name) }
    val group = unitGroups.first { it.name == groupName }
    var from by remember(groupName) { mutableStateOf(group.units.first()) }
    var to by remember(groupName) { mutableStateOf(group.units.getOrElse(1) { group.units.first() }) }
    var input by remember { mutableStateOf("1") }
    val result = remember(input, from, to, groupName) {
        val number = input.replace(',', '.').toDoubleOrNull()
        if (number == null) "" else {
            val converted = when (groupName) {
                "Temperatura" -> convertTemperature(number, from.symbol, to.symbol)
                else -> number * from.factor / to.factor
            }
            BigDecimal.valueOf(converted).stripTrailingZeros().toPlainString()
        }
    }
    Text("Tipo de conversión", style = MaterialTheme.typography.titleMedium)
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        unitGroups.forEach { g ->
            FilterChip(selected = groupName == g.name, onClick = { groupName = g.name }, label = { Text(g.name) })
        }
    }
    OutlinedTextField(value = input, onValueChange = { input = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Cantidad") }, singleLine = true)
    UnitDropdown("De", from, group.units) { from = it }
    OutlinedButton(onClick = { val old = from; from = to; to = old }, modifier = Modifier.fillMaxWidth()) { Text("⇅  Intercambiar unidades") }
    UnitDropdown("A", to, group.units) { to = it }
    HorizontalDivider()
    Text("Resultado", style = MaterialTheme.typography.titleMedium)
    Text(if (result.isBlank()) "Introduce un número válido" else "$result ${to.symbol}", style = MaterialTheme.typography.headlineMedium)
    if (result.isNotBlank()) Text("$input ${from.symbol} = $result ${to.symbol}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun UnitDropdown(label: String, selected: UnitDef, units: List<UnitDef>, onSelect: (UnitDef) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
        OutlinedTextField(value = "${selected.name} (${selected.symbol})", onValueChange = {}, readOnly = true, label = { Text(label) }, trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) }, modifier = Modifier.menuAnchor().fillMaxWidth())
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            units.forEach { unit ->
                DropdownMenuItem(text = { Text("${unit.name} (${unit.symbol})") }, onClick = { onSelect(unit); expanded = false })
            }
        }
    }
}

private fun convertTemperature(value: Double, from: String, to: String): Double {
    val celsius = when (from) { "°F" -> (value - 32.0) * 5.0 / 9.0; "K" -> value - 273.15; else -> value }
    return when (to) { "°F" -> celsius * 9.0 / 5.0 + 32.0; "K" -> celsius + 273.15; else -> celsius }
}

@Composable
private fun BaseConverter() {
    var input by remember { mutableStateOf("255") }
    var from by remember { mutableIntStateOf(10) }
    var to by remember { mutableIntStateOf(2) }
    val result = remember(input, from, to) { runCatching { convertBase(input.trim(), from, to) }.getOrNull() }
    Text("Conversión entre sistemas numéricos", style = MaterialTheme.typography.titleMedium)
    OutlinedTextField(value = input, onValueChange = { input = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Número de origen") }, singleLine = true)
    BaseDropdown("Base de origen", from) { from = it }
    OutlinedButton(onClick = { val old = from; from = to; to = old }, modifier = Modifier.fillMaxWidth()) { Text("⇅  Intercambiar bases") }
    BaseDropdown("Convertir a", to) { to = it }
    HorizontalDivider()
    Text("Resultado", style = MaterialTheme.typography.titleMedium)
    Text(result ?: "Número no válido para la base seleccionada", style = MaterialTheme.typography.headlineMedium)
    Text("Admite fracciones. Usa punto o coma como separador decimal. En hexadecimal puedes usar A–F.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    Text("Ejemplos: decimal 10 = binario 1010 = hexadecimal A.", style = MaterialTheme.typography.bodySmall)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BaseDropdown(label: String, selected: Int, onSelect: (Int) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    val name = when (selected) { 2 -> "Binario (base 2)"; 8 -> "Octal (base 8)"; 10 -> "Decimal (base 10)"; else -> "Hexadecimal (base 16)" }
    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
        OutlinedTextField(value = name, onValueChange = {}, readOnly = true, label = { Text(label) }, trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) }, modifier = Modifier.menuAnchor().fillMaxWidth())
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            listOf(2, 8, 10, 16).forEach { radix ->
                DropdownMenuItem(text = { Text(when(radix) { 2 -> "Binario (base 2)"; 8 -> "Octal (base 8)"; 10 -> "Decimal (base 10)"; else -> "Hexadecimal (base 16)" }) }, onClick = { onSelect(radix); expanded = false })
            }
        }
    }
}

private fun convertBase(raw: String, from: Int, to: Int): String {
    require(raw.isNotBlank())
    val normalized = raw.uppercase().replace(',', '.')
    val negative = normalized.startsWith("-")
    val unsigned = normalized.removePrefix("-").removePrefix("+")
    val parts = unsigned.split(".")
    require(parts.size <= 2 && parts[0].isNotEmpty())
    val integer = BigInteger(parts[0], from)
    var value = BigDecimal(integer)
    if (parts.size == 2 && parts[1].isNotEmpty()) {
        var fraction = BigDecimal.ZERO
        val radix = BigDecimal(from)
        parts[1].forEachIndexed { index, char ->
            val digit = Character.digit(char, from)
            require(digit >= 0)
            fraction = fraction.add(BigDecimal(digit).divide(radix.pow(index + 1), MathContext.DECIMAL128))
        }
        value = value.add(fraction)
    }
    if (negative) value = value.negate()
    val sign = if (value.signum() < 0) "-" else ""
    val absolute = value.abs()
    val whole = absolute.toBigInteger()
    var output = whole.toString(to).uppercase()
    var fraction = absolute.subtract(BigDecimal(whole))
    if (fraction.signum() != 0) {
        val digits = StringBuilder()
        val radix = BigDecimal(to)
        repeat(16) {
            fraction = fraction.multiply(radix)
            val digit = fraction.toInt()
            digits.append("0123456789ABCDEF"[digit])
            fraction = fraction.subtract(BigDecimal(digit))
            if (fraction.signum() == 0) return@repeat
        }
        output += "." + digits.toString().trimEnd('0')
    }
    return sign + output
}
