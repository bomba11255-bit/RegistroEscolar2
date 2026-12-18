package com.tuapp.registroescolar.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.tuapp.registroescolar.data.GroupEntity
import com.tuapp.registroescolar.data.GroupWithStudents
import com.tuapp.registroescolar.data.ValuationLevel
import com.tuapp.registroescolar.viewmodel.ExportFormat
import com.tuapp.registroescolar.viewmodel.SchoolViewModel
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GroupsScreen(
    viewModel: SchoolViewModel,
    onSelectGroup: (Long) -> Unit,
    onOpenRollCall: (Long) -> Unit,
    onOpenActivities: (Long) -> Unit
) {
    val context = LocalContext.current
    val groups by viewModel.groups.collectAsState()
    var groupQuery by remember { mutableStateOf("") }
    var showCreateGroup by remember { mutableStateOf(false) }
    var showLimitDialog by remember { mutableStateOf(false) }
    var showMenu by remember { mutableStateOf(false) }
    var showHelpDialog by remember { mutableStateOf(false) }
    var showImportGuide by remember { mutableStateOf(false) }

    val filteredGroups = remember(groups, groupQuery) {
        if (groupQuery.isBlank()) groups
        else groups.filter {
            it.group.name.contains(groupQuery, ignoreCase = true) ||
                it.group.subject.contains(groupQuery, ignoreCase = true)
        }
    }

    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let { viewModel.importStudentsFromUri(context, it) }
    }
    val backupSaveLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        uri?.let { viewModel.saveBackupToUri(context, it) }
    }
    val backupRestoreLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let { viewModel.restoreBackupFromUri(context, it) }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Mis Grupos Escolares") },
                actions = {
                    IconButton(onClick = { showHelpDialog = true }) {
                        Icon(Icons.Default.HelpOutline, contentDescription = "GuÃ­a e indicaciones")
                    }
                    Box {
                        IconButton(onClick = { showMenu = true }) {
                            Icon(Icons.Default.MoreVert, contentDescription = "MÃ¡s opciones")
                        }
                        DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
                            DropdownMenuItem(
                                text = { Text("Importar alumnos (Excel o CSV)") },
                                leadingIcon = { Icon(Icons.Default.UploadFile, null) },
                                onClick = { showMenu = false; showImportGuide = true }
                            )
                            DropdownMenuItem(
                                text = { Text("Descargar lista de ejemplo (Excel)") },
                                leadingIcon = { Icon(Icons.Default.TableView, null) },
                                onClick = { showMenu = false; viewModel.downloadTemplate(context) }
                            )
                            HorizontalDivider()
                            DropdownMenuItem(
                                text = { Text("Guardar copia de seguridad") },
                                leadingIcon = { Icon(Icons.Default.CloudUpload, null) },
                                onClick = { showMenu = false; backupSaveLauncher.launch("copia_registro_escolar.json") }
                            )
                            DropdownMenuItem(
                                text = { Text("Restaurar copia de seguridad") },
                                leadingIcon = { Icon(Icons.Default.CloudDownload, null) },
                                onClick = { showMenu = false; backupRestoreLauncher.launch(arrayOf("application/json", "*/*")) }
                            )
                        }
                    }
                }
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = {
                    if (groups.size >= SchoolViewModel.MAX_GROUPS) showLimitDialog = true
                    else showCreateGroup = true
                },
                icon = { Icon(Icons.Default.GroupAdd, null) },
                text = { Text("Nuevo grupo (${groups.size}/${SchoolViewModel.MAX_GROUPS})") }
            )
        }
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize().padding(16.dp)) {
            // Indicador de capacidad (hasta 15 grupos)
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Capacidad de grupos: ${groups.size} de ${SchoolViewModel.MAX_GROUPS}",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = if (groups.size >= SchoolViewModel.MAX_GROUPS) "LÃ­mite alcanzado" else "Disponibles: ${SchoolViewModel.MAX_GROUPS - groups.size}",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (groups.size >= SchoolViewModel.MAX_GROUPS) StatusColors.RedMain else StatusColors.GreenText
                )
            }
            Spacer(Modifier.height(4.dp))
            LinearProgressIndicator(
                progress = { (groups.size.toFloat() / SchoolViewModel.MAX_GROUPS).coerceIn(0f, 1f) },
                modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                color = if (groups.size >= SchoolViewModel.MAX_GROUPS) StatusColors.AmberMain else MaterialTheme.colorScheme.primary
            )
            Spacer(Modifier.height(10.dp))

            Card(
                colors = CardDefaults.cardColors(containerColor = StatusColors.BlueBg),
                modifier = Modifier.fillMaxWidth().clickable { showHelpDialog = true }
            ) {
                Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Info, null, tint = StatusColors.BlueText)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "Toca un grupo para ver alumnos, estadÃ­sticas y escalas, o usa los botones directos. Pulsa (?) para ver las indicaciones.",
                        color = StatusColors.BlueText,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }

            if (groups.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = groupQuery,
                    onValueChange = { groupQuery = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Buscar grupo o materia") },
                    leadingIcon = { Icon(Icons.Default.Search, null) },
                    singleLine = true
                )
            }
            Spacer(Modifier.height(10.dp))

            if (groups.isEmpty()) {
                Box(Modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.Center) {
                    Text(
                        "AÃºn no tienes grupos registrados (puedes crear hasta ${SchoolViewModel.MAX_GROUPS}).\n\nPulsa el botÃ³n '+ Nuevo grupo' abajo a la derecha o importa tu lista desde Excel en el menÃº superior (â‹®).",
                        style = MaterialTheme.typography.bodyLarge
                    )
                }
            } else if (filteredGroups.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("NingÃºn grupo coincide con '$groupQuery'.")
                }
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(filteredGroups, key = { it.group.id }) { gData ->
                        GroupCard(
                            groupData = gData,
                            onOpen = { onSelectGroup(gData.group.id) },
                            onRollCall = { onOpenRollCall(gData.group.id) },
                            onActivities = { onOpenActivities(gData.group.id) },
                            onPrintStats = { viewModel.exportOrPrintGroup(context, gData, ExportFormat.PDF, printDirectly = true) }
                        )
                    }
                    item { Spacer(Modifier.height(76.dp)) }
                }
            }
        }
    }

    if (showCreateGroup) {
        val nextColor = StatusColors.GroupPalette[groups.size % StatusColors.GroupPalette.size]
        GroupEditorDialog(
            initial = null,
            defaultColorHex = nextColor,
            onDismiss = { showCreateGroup = false },
            onSave = { newGroup ->
                viewModel.saveGroup(newGroup)
                showCreateGroup = false
            }
        )
    }

    if (showLimitDialog) {
        AlertDialog(
            onDismissRequest = { showLimitDialog = false },
            title = { Text("LÃ­mite de ${SchoolViewModel.MAX_GROUPS} grupos alcanzado") },
            text = { Text("Ya tienes los ${SchoolViewModel.MAX_GROUPS} grupos mÃ¡ximos permitidos. Si necesitas agregar uno nuevo, primero elimina un grupo anterior desde su pantalla.") },
            confirmButton = { Button(onClick = { showLimitDialog = false }) { Text("Entendido") } }
        )
    }

    if (showImportGuide) {
        AlertDialog(
            onDismissRequest = { showImportGuide = false },
            title = { Text("Importar alumnos desde Excel o CSV") },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Tu archivo debe tener estas 5 columnas en la primera hoja, en este orden:")
                    Text("1. MatrÃ­cula o nÃºmero de lista\n2. Nombre completo*\n3. Grupo*\n4. TelÃ©fono o correo del tutor (opcional)\n5. Observaciones (opcional)", fontWeight = FontWeight.SemiBold)
                    Text("Si el grupo escrito en el archivo aÃºn no existe en la app, se crearÃ¡ automÃ¡ticamente (hasta completar el lÃ­mite de ${SchoolViewModel.MAX_GROUPS} grupos).", style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = {
                Button(onClick = {
                    showImportGuide = false
                    importLauncher.launch(arrayOf("text/*", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                }) { Text("Elegir archivo") }
            },
            dismissButton = {
                TextButton(onClick = { showImportGuide = false; viewModel.downloadTemplate(context) }) {
                    Text("Descargar ejemplo")
                }
            }
        )
    }

    if (showHelpDialog) {
        AlertDialog(
            onDismissRequest = { showHelpDialog = false },
            title = { Text("GuÃ­a rÃ¡pida e indicaciones") },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("1. Hasta 15 Grupos y Escalas:", fontWeight = FontWeight.Bold)
                    Text("Puedes administrar hasta 15 grupos con distintos colores, materias y su propia escala de evaluaciÃ³n (sumando 100%).")
                    Text("2. Actividades y Asistencia:", fontWeight = FontWeight.Bold)
                    Text("Usa los botones 'Asistencia' y 'Actividades' para calificar o pasar lista a todo el grupo en una sola pantalla.")
                    Text("3. SemÃ¡foro de colores:", fontWeight = FontWeight.Bold)
                    Text("â€¢ Morado: Sobresaliente (Nivel IV)\nâ€¢ Verde: Satisfactorio (Nivel III)\nâ€¢ Ãmbar: En proceso (Nivel II)\nâ€¢ Rojo: Requiere apoyo (Nivel I)")
                    Text("4. Escala individual:", fontWeight = FontWeight.Bold)
                    Text("Dentro del perfil de cualquier alumno puedes activar una escala personalizada si requiere adecuaciÃ³n curricular.")
                    Text("5. Imprimir y Exportar:", fontWeight = FontWeight.Bold)
                    Text("Imprime boletas y estadÃ­sticas grupales directo en impresora o expÃ³rtalas a PDF, Word y Excel con colores.")
                }
            },
            confirmButton = { Button(onClick = { showHelpDialog = false }) { Text("Entendido") } }
        )
    }
}

@Composable
private fun GroupCard(
    groupData: GroupWithStudents,
    onOpen: () -> Unit,
    onRollCall: () -> Unit,
    onActivities: () -> Unit,
    onPrintStats: () -> Unit
) {
    val g = groupData.group
    val accent = StatusColors.parseHex(g.colorHex)
    val counts = groupData.levelCounts()

    ElevatedCard(modifier = Modifier.fillMaxWidth().clickable(onClick = onOpen)) {
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
            Box(Modifier.width(10.dp).fillMaxHeight().background(accent))
            Column(Modifier.padding(14.dp).weight(1f)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(g.name, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Text("${g.subject} â€¢ Ciclo ${g.schoolCycle}", style = MaterialTheme.typography.bodySmall)
                    }
                    Text("${groupData.students.size} alumnos", fontWeight = FontWeight.SemiBold, color = accent)
                }
                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Promedio: ${"%.1f".format(Locale.US, groupData.averageGroupScore)}/${g.scaleMax.toInt()}", fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodySmall)
                    Text("AprobaciÃ³n: ${"%.0f".format(Locale.US, groupData.approvalRate)}%", style = MaterialTheme.typography.bodySmall)
                    Text("Asistencia: ${"%.0f".format(Locale.US, groupData.averageAttendanceRate)}%", style = MaterialTheme.typography.bodySmall)
                }
                Spacer(Modifier.height(8.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ValuationLevel.entries.forEach { lvl ->
                        val c = counts[lvl] ?: 0
                        val st = StatusColors.forValuationLevel(lvl)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(9.dp).background(st.borderColor, CircleShape))
                            Spacer(Modifier.width(4.dp))
                            Text("$c", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilledTonalButton(onClick = onRollCall, contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)) {
                        Icon(Icons.Default.FactCheck, null, Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Asistencia")
                    }
                    FilledTonalButton(onClick = onActivities, contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)) {
                        Icon(Icons.Default.Assignment, null, Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Actividades")
                    }
                    OutlinedButton(onClick = onPrintStats, contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)) {
                        Icon(Icons.Default.Print, null, Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Imprimir")
                    }
                }
            }
        }
    }
}

@Composable
fun GroupEditorDialog(
    initial: GroupEntity?,
    defaultColorHex: String = StatusColors.GroupPalette.first(),
    onDismiss: () -> Unit,
    onSave: (GroupEntity) -> Unit
) {
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var subject by remember { mutableStateOf(initial?.subject ?: "") }
    var cycle by remember { mutableStateOf(initial?.schoolCycle ?: "2026-2027") }
    var colorHex by remember { mutableStateOf(initial?.colorHex ?: defaultColorHex) }
    var scaleMax by remember { mutableStateOf((initial?.scaleMax ?: 10f).toInt().toString()) }
    var passing by remember { mutableStateOf((initial?.passingGrade ?: 6f).toString()) }
    var minAtt by remember { mutableStateOf((initial?.minAttendance ?: 80f).toInt().toString()) }
    var wWork by remember { mutableStateOf((initial?.weightAssignments ?: 50).toString()) }
    var wExam by remember { mutableStateOf((initial?.weightExams ?: 30).toString()) }
    var wPart by remember { mutableStateOf((initial?.weightParticipation ?: 10).toString()) }
    var wAtt by remember { mutableStateOf((initial?.weightAttendance ?: 10).toString()) }

    val totalWeight = (wWork.toIntOrNull() ?: 0) + (wExam.toIntOrNull() ?: 0) +
        (wPart.toIntOrNull() ?: 0) + (wAtt.toIntOrNull() ?: 0)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Nuevo grupo y escala" else "Editar grupo y escala") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Nombre del grupo (ej. 3Â°A)*") })
                OutlinedTextField(value = subject, onValueChange = { subject = it }, label = { Text("Materia o asignatura*") })
                OutlinedTextField(value = cycle, onValueChange = { cycle = it }, label = { Text("Ciclo escolar") })
                Text("Color identificador del grupo (15 colores):", style = MaterialTheme.typography.labelMedium)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatusColors.GroupPalette.forEach { hex ->
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(StatusColors.parseHex(hex))
                                .clickable { colorHex = hex },
                            contentAlignment = Alignment.Center
                        ) {
                            if (colorHex == hex) Icon(Icons.Default.Check, null, tint = Color.White, modifier = Modifier.size(16.dp))
                        }
                    }
                }
                HorizontalDivider()
                Text("Escala de valoraciÃ³n del grupo", fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = scaleMax,
                        onValueChange = { scaleMax = it },
                        label = { Text("Calif. mÃ¡xima (10 o 100)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = passing,
                        onValueChange = { passing = it },
                        label = { Text("MÃ­nima aprobatoria") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = minAtt,
                    onValueChange = { minAtt = it },
                    label = { Text("Porcentaje mÃ­nimo de asistencia (%)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
                Text("Porcentaje de cada rubro (deben sumar 100%):", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(value = wWork, onValueChange = { wWork = it }, label = { Text("Trabajos %") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                    OutlinedTextField(value = wExam, onValueChange = { wExam = it }, label = { Text("ExÃ¡menes %") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(value = wPart, onValueChange = { wPart = it }, label = { Text("ParticipaciÃ³n %") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                    OutlinedTextField(value = wAtt, onValueChange = { wAtt = it }, label = { Text("Asistencia %") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                }
                Text(
                    text = if (totalWeight == 100) "Suma total: 100% âœ“ Correcto" else "Suma total: $totalWeight% (ajusta para que sume 100%)",
                    color = if (totalWeight == 100) StatusColors.GreenText else StatusColors.RedMain,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        confirmButton = {
            Button(
                enabled = name.isNotBlank() && subject.isNotBlank() && totalWeight == 100,
                onClick = {
                    onSave(
                        GroupEntity(
                            id = initial?.id ?: 0,
                            name = name.trim(),
                            subject = subject.trim(),
                            schoolCycle = cycle.trim(),
                            colorHex = colorHex,
                            scaleMax = scaleMax.toFloatOrNull() ?: 10f,
                            passingGrade = passing.toFloatOrNull() ?: 6f,
                            minAttendance = minAtt.toFloatOrNull() ?: 80f,
                            weightAssignments = wWork.toIntOrNull() ?: 50,
                            weightExams = wExam.toIntOrNull() ?: 30,
                            weightParticipation = wPart.toIntOrNull() ?: 10,
                            weightAttendance = wAtt.toIntOrNull() ?: 10
                        )
                    )
                }
            ) { Text("Guardar") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}