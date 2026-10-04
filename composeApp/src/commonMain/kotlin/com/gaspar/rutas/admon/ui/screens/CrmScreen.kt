package com.gaspar.rutas.admon.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.border
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gaspar.rutas.admon.data.CrmItem
import com.gaspar.rutas.admon.data.RutasAdmonDatabase
import org.jetbrains.compose.resources.painterResource
import rutas_admon.composeapp.generated.resources.Res
import rutas_admon.composeapp.generated.resources.tekins_icon

enum class CrmOption {
    TOP_TEN, RUTAS, DISTANCIA, AGRUPACIONES
}

// Data Classes Helper
data class TopSenderista(val nombre: String, val sexo: String, val edad: Int, val totalSalidas: Int, val salidas: List<CrmItem>, val grupo: String)
data class RutaResumen(val nombre: String, val senderistasUnicos: Int, val totalAsistencias: Int, val participantes: List<CrmItem>)
data class DistanciaGrupo(val nombre: String, val rango: String, val items: List<CrmItem>)

@Composable
fun CrmScreen(db: RutasAdmonDatabase, groupId: String) {
    val itemsFlow = db.rutasAdmonDao().getCrmDataFlow(groupId).collectAsState(initial = emptyList())
    val filteredItems = itemsFlow.value

    var selectedOption by remember { mutableStateOf(CrmOption.TOP_TEN) }

    // Estados de selección activa para el Header
    var selectedSenderista by remember { mutableStateOf<TopSenderista?>(null) }
    var selectedRuta by remember { mutableStateOf<RutaResumen?>(null) }
    var selectedDistancia by remember { mutableStateOf<DistanciaGrupo?>(null) }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isCompact = maxWidth < 760.dp
        val isVeryCompact = maxWidth < 640.dp
        val railWidth = if (isCompact) 64.dp else 80.dp
        val contentPadding = if (isCompact) 8.dp else 16.dp

        Row(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
            NavigationRail(
                modifier = Modifier.width(railWidth),
                containerColor = MaterialTheme.colorScheme.surfaceVariant
            ) {
                Spacer(Modifier.height(if (isCompact) 8.dp else 16.dp))
                NavigationRailItem(
                    selected = selectedOption == CrmOption.TOP_TEN,
                    onClick = { selectedOption = CrmOption.TOP_TEN },
                    icon = { Icon(Icons.Default.Person, contentDescription = "Top 30", modifier = Modifier.size(if (isCompact) 20.dp else 24.dp)) },
                    label = { Text("Top 30", fontSize = if (isCompact) 9.sp else 10.sp) }
                )
                Spacer(Modifier.height(if (isCompact) 4.dp else 8.dp))
                NavigationRailItem(
                    selected = selectedOption == CrmOption.RUTAS,
                    onClick = { selectedOption = CrmOption.RUTAS },
                    icon = { Icon(Icons.Default.Place, contentDescription = "Rutas", modifier = Modifier.size(if (isCompact) 20.dp else 24.dp)) },
                    label = { Text("Rutas", fontSize = if (isCompact) 9.sp else 10.sp) }
                )
                Spacer(Modifier.height(if (isCompact) 4.dp else 8.dp))
                NavigationRailItem(
                    selected = selectedOption == CrmOption.DISTANCIA,
                    onClick = { selectedOption = CrmOption.DISTANCIA },
                    icon = { Icon(Icons.Default.TrendingUp, contentDescription = "Distancia", modifier = Modifier.size(if (isCompact) 20.dp else 24.dp)) },
                    label = { Text("Distancia", fontSize = if (isCompact) 9.sp else 10.sp) }
                )
                Spacer(Modifier.height(if (isCompact) 4.dp else 8.dp))
                NavigationRailItem(
                    selected = selectedOption == CrmOption.AGRUPACIONES,
                    onClick = { selectedOption = CrmOption.AGRUPACIONES },
                    icon = { Icon(Icons.Default.Group, contentDescription = "Agrupaciones", modifier = Modifier.size(if (isCompact) 20.dp else 24.dp)) },
                    label = { Text("Grupos", fontSize = if (isCompact) 9.sp else 10.sp) }
                )
            }

            Column(modifier = Modifier.fillMaxSize().padding(contentPadding)) {
                val currentDate = remember { 
                    java.text.SimpleDateFormat("dd/MM/yyyy", java.util.Locale.getDefault()).format(java.util.Date())
                }
                
                val dateRange = remember(filteredItems) {
                    if (filteredItems.isEmpty()) {
                        "Sin datos"
                    } else {
                        val sdfIn = java.text.SimpleDateFormat("dd/MM/yyyy", java.util.Locale.getDefault())
                        val dates = filteredItems.mapNotNull { item ->
                            try {
                                val strDate = item.fechaHoraSalida.split(" ").firstOrNull()
                                if (strDate != null) sdfIn.parse(strDate) else null
                            } catch (e: Exception) {
                                null
                            }
                        }
                        if (dates.isNotEmpty()) {
                            val minDate = dates.minOrNull()
                            val maxDate = dates.maxOrNull()
                            if (minDate != null && maxDate != null) {
                                "${sdfIn.format(minDate)} al ${sdfIn.format(maxDate)}"
                            } else {
                                "Sin datos"
                            }
                        } else {
                            "Sin datos"
                        }
                    }
                }

                val tabName = when(selectedOption) {
                    CrmOption.TOP_TEN -> "Top 30"
                    CrmOption.RUTAS -> "Rutas"
                    CrmOption.DISTANCIA -> "Distancia"
                    CrmOption.AGRUPACIONES -> "Grupos"
                }

                // Info del elemento activo seleccionado para el Header
                val activeBadgeInfo = when (selectedOption) {
                    CrmOption.TOP_TEN -> selectedSenderista?.let {
                        Triple(
                            Icons.Default.Person,
                            it.nombre,
                            "${it.totalSalidas} salidas registradas • ${it.grupo}"
                        )
                    }
                    CrmOption.RUTAS -> selectedRuta?.let {
                        Triple(
                            Icons.Default.Place,
                            it.nombre,
                            "${it.totalAsistencias} asistencias totales • ${it.senderistasUnicos} senderistas"
                        )
                    }
                    CrmOption.DISTANCIA -> selectedDistancia?.let {
                        Triple(
                            Icons.Default.TrendingUp,
                            "Rutas ${it.nombre} (${it.rango})",
                            "${it.items.size} asistencias registradas"
                        )
                    }
                    CrmOption.AGRUPACIONES -> {
                        val totalSenderistas = remember(filteredItems) { filteredItems.distinctBy { it.senderistaNombre }.size }
                        val totalGrupos = remember(filteredItems) { filteredItems.distinctBy { it.agrupacionNombre ?: it.idAgrupacion }.size }
                        Triple(
                            Icons.Default.Group,
                            "Resumen por Agrupación",
                            "$totalGrupos grupos • $totalSenderistas senderistas"
                        )
                    }
                }

                Card(
                    modifier = Modifier.fillMaxWidth().padding(bottom = if (isCompact) 8.dp else 14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = if (isCompact) 10.dp else 16.dp, vertical = if (isCompact) 8.dp else 10.dp)
                    ) {
                        // Fila superior: Periodo a la izquierda y Fecha del día a la derecha
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "Periodo: $dateRange",
                                fontSize = if (isCompact) 10.sp else 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            Text(
                                currentDate,
                                fontSize = if (isCompact) 10.sp else 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = FontWeight.Medium
                            )
                        }

                        Spacer(modifier = Modifier.height(if (isCompact) 4.dp else 6.dp))

                        // Fila principal: A la izquierda el Logo + Título; y a la derecha (abajo de la fecha del día) la selección
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            // Izquierda: Logo + Título
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f, fill = false)
                            ) {
                                Image(
                                    painter = painterResource(Res.drawable.tekins_icon),
                                    contentDescription = "Tekins",
                                    modifier = Modifier.size(if (isCompact) 28.dp else 36.dp)
                                )
                                Spacer(modifier = Modifier.width(if (isCompact) 8.dp else 10.dp))
                                Column {
                                    Text(
                                        "Estadísticas - $tabName",
                                        style = if (isCompact) MaterialTheme.typography.titleSmall else MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (!isVeryCompact) {
                                        Text(
                                            "Análisis de datos de senderismo",
                                            style = MaterialTheme.typography.bodySmall,
                                            fontSize = if (isCompact) 10.sp else 12.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }

                            // Derecha: Abajo de la fecha del día (y con margen hacia la izquierda)
                            if (activeBadgeInfo != null) {
                                Spacer(modifier = Modifier.width(8.dp))
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.90f),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                                    modifier = Modifier.padding(start = 6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = if (isCompact) 8.dp else 12.dp, vertical = if (isCompact) 4.dp else 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(if (isCompact) 22.dp else 26.dp)
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = activeBadgeInfo.first,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(if (isCompact) 14.dp else 18.dp)
                                            )
                                        }

                                        Column {
                                            Text(
                                                text = activeBadgeInfo.second,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = if (isCompact) 11.sp else 12.sp,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = activeBadgeInfo.third,
                                                fontSize = if (isCompact) 9.sp else 10.sp,
                                                color = MaterialTheme.colorScheme.primary,
                                                fontWeight = FontWeight.Medium,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                Box(modifier = Modifier.weight(1f)) {
                    when (selectedOption) {
                        CrmOption.TOP_TEN -> TopTenView(
                            items = filteredItems,
                            selectedSenderista = selectedSenderista,
                            onSelectSenderista = { selectedSenderista = it }
                        )
                        CrmOption.RUTAS -> RutasView(
                            items = filteredItems,
                            selectedRuta = selectedRuta,
                            onSelectRuta = { selectedRuta = it }
                        )
                        CrmOption.DISTANCIA -> DistanciaView(
                            items = filteredItems,
                            selectedGrupo = selectedDistancia,
                            onSelectGrupo = { selectedDistancia = it }
                        )
                        CrmOption.AGRUPACIONES -> AgrupacionesView(filteredItems)
                    }
                }
            }
        }
    }
}

// ====================== TOP 30 ======================
@Composable
fun TopTenView(
    items: List<CrmItem>,
    selectedSenderista: TopSenderista?,
    onSelectSenderista: (TopSenderista) -> Unit
) {
    val topTen = remember(items) {
        items.groupBy { it.senderistaNombre }
            .map { (nombre, salidas) -> 
                val first = salidas.first()
                TopSenderista(nombre, first.sexo, first.edad, salidas.size, salidas, first.agrupacionNombre ?: first.idAgrupacion ?: "Sin Agrupación")
            }
            .sortedByDescending { it.totalSalidas }
            .take(30)
    }

    var selectedTab by remember { mutableStateOf(0) }
    
    LaunchedEffect(topTen) {
        if (selectedSenderista == null && topTen.isNotEmpty()) {
            onSelectSenderista(topTen.first())
        }
    }

    Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        // Master
        Card(modifier = Modifier.weight(0.35f).fillMaxHeight()) {
            LazyColumn(modifier = Modifier.fillMaxSize()) {
                items(topTen) { senderista ->
                    val isSelected = selectedSenderista?.nombre == senderista.nombre
                    Box(modifier = Modifier.fillMaxWidth().clickable { 
                            onSelectSenderista(senderista)
                        }
                        .background(if (isSelected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent)
                        .padding(16.dp)
                    ) {
                        Column {
                            Text(senderista.nombre, fontWeight = FontWeight.Bold, color = if(isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface)
                            Text("${senderista.totalSalidas} salidas", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    Divider()
                }
            }
        }

        // Detail
        Card(modifier = Modifier.weight(0.65f).fillMaxHeight()) {
            if (selectedSenderista != null) {
                Column(modifier = Modifier.fillMaxSize()) {
                    TabRow(selectedTabIndex = selectedTab) {
                        Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Kilómetros") })
                        Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Dificultad") })
                        Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text("Meses") })
                        Tab(selected = selectedTab == 3, onClick = { selectedTab = 3 }, text = { Text("Lista") })
                    }
                    
                    Box(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                        when(selectedTab) {
                            0 -> {
                                val kmData = selectedSenderista!!.salidas.map {
                                    Pair(it.rutaNombre, it.distanciaGps / 1000.0)
                                }.sortedByDescending { it.second }
                                AnimatedHorizontalBarChart(data = kmData, modifier = Modifier.fillMaxSize())
                            }
                            1 -> {
                                val diffCount = selectedSenderista!!.salidas.groupingBy { it.dificultad }.eachCount()
                                val pieData = diffCount.map { Pair(it.key, it.value) }
                                AnimatedPieChart(data = pieData, modifier = Modifier.fillMaxSize())
                            }
                            2 -> {
                                val sdfOut = java.text.SimpleDateFormat("MMMM", java.util.Locale("es", "MX"))
                                val sdfIn = java.text.SimpleDateFormat("dd/MM/yyyy", java.util.Locale.getDefault())
                                
                                val monthsCount = selectedSenderista!!.salidas.mapNotNull { salida ->
                                    try {
                                        val date = sdfIn.parse(salida.fechaHoraSalida.split(" ").first())
                                        if (date != null) sdfOut.format(date).replaceFirstChar { it.uppercase() } else null
                                    } catch (e: Exception) {
                                        null
                                    }
                                }.groupingBy { it }.eachCount()
                                
                                val barData = monthsCount.map { Pair(it.key, it.value) }
                                AnimatedVerticalBarChart(data = barData, modifier = Modifier.fillMaxSize())
                            }
                            3 -> {
                                Column(modifier = Modifier.fillMaxSize()) {
                                    // Header del Grid
                                    Row(modifier = Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.secondaryContainer).padding(8.dp)) {
                                        Text("Fecha", modifier = Modifier.weight(1.5f), fontWeight = FontWeight.Bold)
                                        Text("Nombre", modifier = Modifier.weight(2f), fontWeight = FontWeight.Bold)
                                        Text("Longitud", modifier = Modifier.weight(1f), fontWeight = FontWeight.Bold)
                                        Text("Dificultad", modifier = Modifier.weight(1f), fontWeight = FontWeight.Bold)
                                        Text("Part.", modifier = Modifier.weight(1f), fontWeight = FontWeight.Bold)
                                    }
                                    
                                    // Filas del Grid con colores alternos
                                    LazyColumn(modifier = Modifier.fillMaxSize()) {
                                        items(selectedSenderista!!.salidas.size) { index ->
                                            val salida = selectedSenderista!!.salidas[index]
                                            val bgColor = if (index % 2 == 0) Color.Transparent else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                            
                                            Row(modifier = Modifier.fillMaxWidth().background(bgColor).padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                                Text(salida.fechaHoraSalida.split(" ").firstOrNull() ?: "", modifier = Modifier.weight(1.5f), style = MaterialTheme.typography.bodyMedium)
                                                Text(salida.rutaNombre, modifier = Modifier.weight(2f), style = MaterialTheme.typography.bodyMedium)
                                                Text("${String.format("%.1f", salida.distanciaGps / 1000.0)} km", modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                
                                                Text(salida.dificultad, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                                                
                                                val totalRuta = items.count { it.rutaNombre == salida.rutaNombre && it.fechaHoraSalida == salida.fechaHoraSalida }
                                                Text("$totalRuta", modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                                            }
                                            Divider(color = Color.LightGray.copy(alpha = 0.5f))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// ====================== RUTAS ======================
@Composable
fun RutasView(
    items: List<CrmItem>,
    selectedRuta: RutaResumen?,
    onSelectRuta: (RutaResumen) -> Unit
) {
    val rutasResumen = remember(items) {
        items.groupBy { it.rutaNombre }
            .map { (nombre, participantes) ->
                RutaResumen(nombre, participantes.distinctBy { it.senderistaNombre }.size, participantes.size, participantes)
            }
            .sortedByDescending { it.totalAsistencias }
    }

    var selectedTab by remember { mutableStateOf(0) }

    LaunchedEffect(rutasResumen) {
        if (selectedRuta == null && rutasResumen.isNotEmpty()) {
            onSelectRuta(rutasResumen.first())
        }
    }

    Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        // Master
        Card(modifier = Modifier.weight(0.35f).fillMaxHeight()) {
            LazyColumn(modifier = Modifier.fillMaxSize()) {
                items(rutasResumen) { ruta ->
                    val isSelected = selectedRuta?.nombre == ruta.nombre
                    Box(modifier = Modifier.fillMaxWidth().clickable { onSelectRuta(ruta) }
                        .background(if (isSelected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent)
                        .padding(16.dp)
                    ) {
                        Column {
                            Text(ruta.nombre, fontWeight = FontWeight.Bold, color = if(isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface)
                            Text("${ruta.totalAsistencias} asistencias totales", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    Divider()
                }
            }
        }

        // Detail
        Card(modifier = Modifier.weight(0.65f).fillMaxHeight()) {
            if (selectedRuta != null) {
                Column(modifier = Modifier.fillMaxSize()) {
                    TabRow(selectedTabIndex = selectedTab) {
                        Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Por Sexo") })
                        Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Por Edad") })
                        Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text("Participantes") })
                    }
                    
                    Box(modifier = Modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.Center) {
                        when(selectedTab) {
                            0 -> {
                                val hombres = selectedRuta!!.participantes.count { it.sexo.uppercase().startsWith("H") || it.sexo.uppercase() == "M" }
                                val mujeres = selectedRuta!!.participantes.size - hombres
                                SimplePieChart(listOf("Hombres" to hombres, "Mujeres" to mujeres))
                            }
                            1 -> {
                                val jovenes = selectedRuta!!.participantes.count { it.edad in 0..29 }
                                val adultos = selectedRuta!!.participantes.count { it.edad in 30..59 }
                                val mayores = selectedRuta!!.participantes.count { it.edad >= 60 }
                                SimplePieChart(listOf("Joven" to jovenes, "Adultos" to adultos, "Mayores" to mayores))
                            }
                            2 -> {
                                Column(modifier = Modifier.fillMaxSize()) {
                                    Row(modifier = Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.secondaryContainer).padding(8.dp)) {
                                        Text("Fecha", modifier = Modifier.weight(1f), fontWeight = FontWeight.Bold)
                                        Text("Participante", modifier = Modifier.weight(2f), fontWeight = FontWeight.Bold)
                                        Text("Edad", modifier = Modifier.weight(1f), fontWeight = FontWeight.Bold)
                                        Text("Sexo", modifier = Modifier.weight(1f), fontWeight = FontWeight.Bold)
                                    }
                                    LazyColumn {
                                        items(selectedRuta!!.participantes.size) { i ->
                                            val p = selectedRuta!!.participantes[i]
                                            val bgColor = if (i % 2 == 0) Color.Transparent else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                            Row(modifier = Modifier.fillMaxWidth().background(bgColor).padding(8.dp)) {
                                                Text(p.fechaHoraSalida.split(" ").firstOrNull() ?: "", modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                                                Text(p.senderistaNombre, modifier = Modifier.weight(2f), style = MaterialTheme.typography.bodyMedium)
                                                Text("${p.edad}", modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                                                Text(p.sexo, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// ====================== DISTANCIA ======================
@Composable
fun DistanciaView(
    items: List<CrmItem>,
    selectedGrupo: DistanciaGrupo?,
    onSelectGrupo: (DistanciaGrupo) -> Unit
) {
    val distanciaResumen = remember(items) {
        val corta = items.filter { (it.distanciaGps / 1000.0) < 5.0 }
        val media = items.filter { (it.distanciaGps / 1000.0) in 5.0..9.99 }
        val larga = items.filter { (it.distanciaGps / 1000.0) >= 10.0 }
        
        listOf(
            DistanciaGrupo("Cortas", "< 5 km", corta),
            DistanciaGrupo("Medianas", "5 - 10 km", media),
            DistanciaGrupo("Largas", "10+ km", larga)
        )
    }

    var selectedTab by remember { mutableStateOf(0) }

    LaunchedEffect(distanciaResumen) {
        if (selectedGrupo == null && distanciaResumen.isNotEmpty()) {
            onSelectGrupo(distanciaResumen.first())
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isCompact = maxWidth < 760.dp

        Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(if (isCompact) 8.dp else 16.dp)) {
            // Master
            Card(modifier = Modifier.weight(if (isCompact) 0.30f else 0.35f).fillMaxHeight()) {
                LazyColumn(modifier = Modifier.fillMaxSize()) {
                    items(distanciaResumen) { grupo ->
                        val isSelected = selectedGrupo?.nombre == grupo.nombre
                        Box(modifier = Modifier.fillMaxWidth().clickable { onSelectGrupo(grupo) }
                            .background(if (isSelected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent)
                            .padding(if (isCompact) 10.dp else 16.dp)
                        ) {
                            Column {
                                Text(grupo.nombre, fontWeight = FontWeight.Bold, color = if(isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface, fontSize = if (isCompact) 12.sp else 14.sp)
                                Text(grupo.rango, style = MaterialTheme.typography.bodySmall, fontSize = if (isCompact) 10.sp else 12.sp)
                            }
                        }
                        Divider()
                    }
                }
            }

            // Detail
            Card(modifier = Modifier.weight(if (isCompact) 0.70f else 0.65f).fillMaxHeight()) {
                if (selectedGrupo != null) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        TabRow(selectedTabIndex = selectedTab) {
                            Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Dificultad", fontSize = if (isCompact) 11.sp else 13.sp) })
                            Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Edad", fontSize = if (isCompact) 11.sp else 13.sp) })
                            Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text("Sexo", fontSize = if (isCompact) 11.sp else 13.sp) })
                            Tab(selected = selectedTab == 3, onClick = { selectedTab = 3 }, text = { Text("Rutas", fontSize = if (isCompact) 11.sp else 13.sp) })
                        }
                        
                        Box(modifier = Modifier.fillMaxSize().padding(if (isCompact) 10.dp else 16.dp), contentAlignment = if (selectedTab == 3) Alignment.TopStart else Alignment.Center) {
                            if (selectedGrupo!!.items.isEmpty()) {
                                Text("No hay datos para esta distancia.", color = Color.Gray)
                            } else {
                                when(selectedTab) {
                                    0 -> {
                                        val facil = selectedGrupo!!.items.count { it.desnivelPositivo < 100 }
                                        val inter = selectedGrupo!!.items.count { it.desnivelPositivo in 100.0..300.0 }
                                        val dificil = selectedGrupo!!.items.count { it.desnivelPositivo > 300 }
                                        SimplePieChart(listOf("Fácil (<100m)" to facil, "Intermedia (100-300m)" to inter, "Difícil (>300m)" to dificil))
                                    }
                                    1 -> {
                                        val jovenes = selectedGrupo!!.items.count { it.edad in 0..29 }
                                        val adultos = selectedGrupo!!.items.count { it.edad in 30..59 }
                                        val mayores = selectedGrupo!!.items.count { it.edad >= 60 }
                                        SimplePieChart(listOf("Joven" to jovenes, "Adultos" to adultos, "Mayores" to mayores))
                                    }
                                    2 -> {
                                        val hombres = selectedGrupo!!.items.count { it.sexo.uppercase().startsWith("H") || it.sexo.uppercase() == "M" }
                                        val mujeres = selectedGrupo!!.items.size - hombres
                                        SimplePieChart(listOf("Hombres" to hombres, "Mujeres" to mujeres))
                                    }
                                    3 -> {
                                        RutasPorDificultadView(selectedGrupo!!.items)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// ====================== AGRUPACIONES ======================
@Composable
fun AgrupacionesView(items: List<CrmItem>) {
    val groups = remember(items) {
        items.groupBy { it.agrupacionNombre ?: it.idAgrupacion ?: "Sin Agrupación" }
            .map { (groupName, list) ->
                val senderistasUnicos = list.distinctBy { it.senderistaNombre }.size
                Pair(groupName, senderistasUnicos)
            }
            .sortedByDescending { it.second }
    }

    if (groups.isEmpty()) {
        Text("No hay datos de agrupaciones.", modifier = Modifier.padding(16.dp))
        return
    }

    Card(modifier = Modifier.fillMaxSize()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            SimplePieChart(groups)
        }
    }
}


// ====================== CHARTS ======================
@Composable
fun SimplePieChart(data: List<Pair<String, Int>>) {
    val total = data.sumOf { it.second }.toFloat()
    if (total == 0f) {
        Text("No hay datos", color = Color.Gray)
        return
    }

    // Paleta de alta saturación y contraste calibrada para tinta electrónica a color
    val colors = listOf(
        Color(0xFF2E7D32), // Verde esmeralda intenso
        Color(0xFFF57F17), // Ámbar dorado intenso
        Color(0xFFC62828), // Rojo carmesí intenso
        Color(0xFF1565C0), // Azul cobalto profundo
        Color(0xFF6A1B9A), // Púrpura intenso
        Color(0xFF00695C), // Teal profundo
        Color(0xFFE65100), // Naranja quemado
        Color(0xFFAD1457)  // Magenta intenso
    )

    BoxWithConstraints(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        val isNarrow = maxWidth < 380.dp
        val chartSize = if (maxWidth < 340.dp) 120.dp else if (maxWidth < 440.dp) 140.dp else 190.dp

        if (isNarrow) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.verticalScroll(rememberScrollState()).padding(8.dp)
            ) {
                Canvas(modifier = Modifier.size(chartSize)) {
                    var startAngle = 0f
                    data.forEachIndexed { index, pair ->
                        val sweepAngle = (pair.second / total) * 360f
                        if (sweepAngle > 0) {
                            drawArc(
                                color = colors[index % colors.size],
                                startAngle = startAngle,
                                sweepAngle = sweepAngle,
                                useCenter = true,
                                size = Size(size.width, size.height)
                            )
                            // Borde separador nítido para tinta electrónica
                            drawArc(
                                color = Color.Black,
                                startAngle = startAngle,
                                sweepAngle = sweepAngle,
                                useCenter = true,
                                size = Size(size.width, size.height),
                                style = Stroke(width = 2f)
                            )
                        }
                        startAngle += sweepAngle
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    data.forEachIndexed { index, pair ->
                        if (pair.second > 0) {
                            val percentage = (pair.second / total) * 100
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(12.dp)
                                        .background(colors[index % colors.size], RoundedCornerShape(3.dp))
                                        .border(1.dp, Color.Black.copy(alpha = 0.6f), RoundedCornerShape(3.dp))
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "${pair.first}: ${pair.second} (${String.format("%.1f", percentage)}%)",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }
        } else {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(if (maxWidth < 480.dp) 16.dp else 28.dp),
                modifier = Modifier.padding(8.dp)
            ) {
                Canvas(modifier = Modifier.size(chartSize)) {
                    var startAngle = 0f
                    data.forEachIndexed { index, pair ->
                        val sweepAngle = (pair.second / total) * 360f
                        if (sweepAngle > 0) {
                            drawArc(
                                color = colors[index % colors.size],
                                startAngle = startAngle,
                                sweepAngle = sweepAngle,
                                useCenter = true,
                                size = Size(size.width, size.height)
                            )
                            // Borde separador nítido para tinta electrónica
                            drawArc(
                                color = Color.Black,
                                startAngle = startAngle,
                                sweepAngle = sweepAngle,
                                useCenter = true,
                                size = Size(size.width, size.height),
                                style = Stroke(width = 2f)
                            )
                        }
                        startAngle += sweepAngle
                    }
                }

                Column(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.verticalScroll(rememberScrollState())
                ) {
                    data.forEachIndexed { index, pair ->
                        if (pair.second > 0) {
                            val percentage = (pair.second / total) * 100
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(14.dp)
                                        .background(colors[index % colors.size], RoundedCornerShape(3.dp))
                                        .border(1.dp, Color.Black.copy(alpha = 0.6f), RoundedCornerShape(3.dp))
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "${pair.first}: ${pair.second} (${String.format("%.1f", percentage)}%)",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// Data Classes Helper
data class RutaDificultadResumen(
    val rutaNombre: String,
    val distanciaKm: Double,
    val desnivelPositivo: Double,
    val totalParticipantes: Int,
    val totalHombres: Int,
    val totalMujeres: Int
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RutasPorDificultadView(items: List<CrmItem>) {
    var filterDificultad by remember { mutableStateOf("TODAS") }

    val facilRoutes = remember(items) {
        items.filter { it.desnivelPositivo < 100.0 }
            .groupBy { it.rutaNombre }
            .map { (nombre, list) ->
                val hombres = list.count { it.sexo.uppercase().startsWith("H") || it.sexo.uppercase() == "M" }
                val mujeres = list.size - hombres
                RutaDificultadResumen(
                    rutaNombre = nombre,
                    distanciaKm = (list.firstOrNull()?.distanciaGps ?: 0.0) / 1000.0,
                    desnivelPositivo = list.firstOrNull()?.desnivelPositivo ?: 0.0,
                    totalParticipantes = list.size,
                    totalHombres = hombres,
                    totalMujeres = mujeres
                )
            }.sortedByDescending { it.totalParticipantes }
    }

    val interRoutes = remember(items) {
        items.filter { it.desnivelPositivo in 100.0..300.0 }
            .groupBy { it.rutaNombre }
            .map { (nombre, list) ->
                val hombres = list.count { it.sexo.uppercase().startsWith("H") || it.sexo.uppercase() == "M" }
                val mujeres = list.size - hombres
                RutaDificultadResumen(
                    rutaNombre = nombre,
                    distanciaKm = (list.firstOrNull()?.distanciaGps ?: 0.0) / 1000.0,
                    desnivelPositivo = list.firstOrNull()?.desnivelPositivo ?: 0.0,
                    totalParticipantes = list.size,
                    totalHombres = hombres,
                    totalMujeres = mujeres
                )
            }.sortedByDescending { it.totalParticipantes }
    }

    val dificilRoutes = remember(items) {
        items.filter { it.desnivelPositivo > 300.0 }
            .groupBy { it.rutaNombre }
            .map { (nombre, list) ->
                val hombres = list.count { it.sexo.uppercase().startsWith("H") || it.sexo.uppercase() == "M" }
                val mujeres = list.size - hombres
                RutaDificultadResumen(
                    rutaNombre = nombre,
                    distanciaKm = (list.firstOrNull()?.distanciaGps ?: 0.0) / 1000.0,
                    desnivelPositivo = list.firstOrNull()?.desnivelPositivo ?: 0.0,
                    totalParticipantes = list.size,
                    totalHombres = hombres,
                    totalMujeres = mujeres
                )
            }.sortedByDescending { it.totalParticipantes }
    }

    val totalRutas = facilRoutes.size + interRoutes.size + dificilRoutes.size

    Column(modifier = Modifier.fillMaxSize()) {
        // Selector / Filtro rápido de dificultad
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = filterDificultad == "TODAS",
                onClick = { filterDificultad = "TODAS" },
                label = { Text("Todas ($totalRutas)") }
            )
            FilterChip(
                selected = filterDificultad == "FACIL",
                onClick = { filterDificultad = "FACIL" },
                label = { Text("Fácil (${facilRoutes.size})") },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = Color(0xFF2E7D32).copy(alpha = 0.35f),
                    selectedLabelColor = Color(0xFF2E7D32)
                )
            )
            FilterChip(
                selected = filterDificultad == "INTERMEDIA",
                onClick = { filterDificultad = "INTERMEDIA" },
                label = { Text("Intermedia (${interRoutes.size})") },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = Color(0xFFF57F17).copy(alpha = 0.35f),
                    selectedLabelColor = Color(0xFFF57F17)
                )
            )
            FilterChip(
                selected = filterDificultad == "DIFICIL",
                onClick = { filterDificultad = "DIFICIL" },
                label = { Text("Difícil (${dificilRoutes.size})") },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = Color(0xFFC62828).copy(alpha = 0.35f),
                    selectedLabelColor = Color(0xFFC62828)
                )
            )
        }

        if (totalRutas == 0) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("No hay rutas registradas para esta distancia.", color = Color.Gray)
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                if (filterDificultad == "TODAS" || filterDificultad == "FACIL") {
                    item {
                        DificultadSection(
                            titulo = "Rutas Fácil (< 100m desnivel)",
                            color = Color(0xFF2E7D32),
                            rutas = facilRoutes
                        )
                    }
                }
                if (filterDificultad == "TODAS" || filterDificultad == "INTERMEDIA") {
                    item {
                        DificultadSection(
                            titulo = "Rutas Intermedia (100 - 300m desnivel)",
                            color = Color(0xFFF57F17),
                            rutas = interRoutes
                        )
                    }
                }
                if (filterDificultad == "TODAS" || filterDificultad == "DIFICIL") {
                    item {
                        DificultadSection(
                            titulo = "Rutas Difícil (> 300m desnivel)",
                            color = Color(0xFFC62828),
                            rutas = dificilRoutes
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DificultadSection(
    titulo: String,
    color: Color,
    rutas: List<RutaDificultadResumen>
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(modifier = Modifier.size(10.dp).clip(RoundedCornerShape(5.dp)).background(color))
                    Text(
                        text = titulo,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Text(
                    text = "${rutas.size} ${if (rutas.size == 1) "ruta" else "rutas"} • ${rutas.sumOf { it.totalParticipantes }} participantes",
                    fontSize = 12.sp,
                    color = color,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            if (rutas.isEmpty()) {
                Text(
                    text = "Sin rutas registradas en este nivel.",
                    fontSize = 12.sp,
                    color = Color.Gray,
                    modifier = Modifier.padding(vertical = 8.dp)
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    rutas.forEach { ruta ->
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.7f),
                            border = androidx.compose.foundation.BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = ruta.rutaNombre,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Text(
                                            text = "Hombres: ${ruta.totalHombres}",
                                            fontSize = 12.sp,
                                            color = Color(0xFF1565C0),
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "•",
                                            fontSize = 12.sp,
                                            color = Color.Gray
                                        )
                                        Text(
                                            text = "Mujeres: ${ruta.totalMujeres}",
                                            fontSize = 12.sp,
                                            color = Color(0xFFC2185B),
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "•",
                                            fontSize = 12.sp,
                                            color = Color.Gray
                                        )
                                        Text(
                                            text = "${String.format("%.1f", ruta.distanciaKm)} km (${String.format("%.0f", ruta.desnivelPositivo)}m desnivel)",
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }

                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    modifier = Modifier.padding(start = 12.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Person,
                                            contentDescription = null,
                                            modifier = Modifier.size(14.dp),
                                            tint = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                        Text(
                                            text = "${ruta.totalParticipantes}",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.sp,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
