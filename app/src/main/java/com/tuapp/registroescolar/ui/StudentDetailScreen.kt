package com.tuapp.registroescolar.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.tuapp.registroescolar.data.*
import com.tuapp.registroescolar.viewmodel.SchoolViewModel
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudentDetailScreen(
    studentId: Long,
    groupId: Long,
    viewModel: SchoolViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val groupData by viewModel.observeGroup(groupId).collectAsState(initial = null)
    val record by viewModel.observeStudent(studentId).collectAsState(initial = null)
    var selectedTab by remember { mutableIntStateOf(0) }
    var showAddWork by remember { mutableStateOf(false) }
    var showAddAttendance by remember { mutableStateOf(false) }
    var showScaleDialog by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    val today = remember { SimpleDateFormat("dd/MM/yyyy", Locale("es", "MX")).format(Date()) }

    val currentGroup = groupData ?: return
    val current = record ?: return
    val scale = current.effectiveScale(currentGroup.group)
    val finalScore = current.weightedScore(currentGroup.group)
    val level = current.valuationLevel(currentGroup.group)
    val levelStyle = StatusColors.forValuationLevel(level)
    val diffGroup = finalScore - currentGroup.averageGroupScore

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(current.student.fullName) },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Regresar") }
                },
                actions = {
                    IconButton(onClick = { viewModel.printOrExportStudentPdf(context, current, currentGroup, printDirectly = true) }) {
                        Icon(Icons.Default.Print, contentDescription = "Imprimir boleta individual")
                    }
                    IconButton(onClick = { viewModel.printOrExportStudentPdf(context, current, currentGroup, printDirectly = false) }) {
                        Icon(Icons.Default.Share, contentDescription = "Compartir boleta en PDF")
                    }
                    IconButton(onClick = { showDeleteConfirm = true }) {
                        Icon(Icons.Default.Delete, contentDescription = "Eliminar alumno")
                    }
                }
            )
        },
        floatingActionButton = {
            if (selectedTab == 1) {
                FloatingActionButton(onClick = { showAddWork = true }) { Icon(Icons.Default.AddTask, "Registrar actividad") }
            } else if (selectedTab == 2) {
                FloatingActionButton(onClick = { showAddAttendance = true }) { Icon(Icons.Default.EventAvailable, "Registrar asistencia") }
            }
        }
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            TabRow(selectedTabIndex = selectedTab) {
                Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("EstadÃ­sticas") })
                Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Actividades (${current.assignments.size})") })
                Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text("Asistencia (${current.attendanceList.size})") })
            }

            when (selectedTab) {
                0 -> {
                    LazyColumn(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        item {
                            Card(colors = CardDefaults.cardColors(containerColor = levelStyle.containerColor)) {
                                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(level.label, color = levelStyle.contentColor, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        "CalificaciÃ³n final ponderada: ${"%.2f".format(Locale.US, finalScore)} / ${scale.scaleMax.toInt()}",
                                        color = levelStyle.contentColor, fontWeight = FontWeight.Bold
                                    )
                                    val diffLabel = if (diffGroup >= 0) "+${"%.2f".format(Locale.US, diffGroup)} arriba del promedio grupal" else "${"%.2f".format(Locale.US, diffGroup)} debajo del promedio grupal"
                                    Text("Comparativa: $diffLabel (${"%.2f".format(Locale.US, currentGroup.averageGroupScore)})", color = levelStyle.contentColor, style = MaterialTheme.typography.bodySmall)
                                    Text(current.diagnosticAlert(currentGroup.group), color = levelStyle.contentColor, style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                        }
                        item {
                            ElevatedCard(Modifier.fillMaxWidth()) {
                                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Text("Escala de valoraciÃ³n aplicada", fontWeight = FontWeight.Bold)
                                        TextButton(onClick = { showScaleDialog = true }) { Text("Personalizar") }
                                    }
                                    Text(if (scale.isIndividual) "Modo: Escala individual (${scale.note})" else "Modo: Escala grupal (${currentGroup.group.name})", fontWeight = FontWeight.SemiBold)
                                    Text("â€¢ Trabajos y proyectos (${scale.weightAssignments}%): ${current.assignmentsAvg?.let { "%.2f".format(Locale.US, it) } ?: "Sin registro"}")
                                    Text("â€¢ ExÃ¡menes (${scale.weightExams}%): ${current.examsAvg?.let { "%.2f".format(Locale.US, it) } ?: "Sin registro"}")
                                    Text("â€¢ ParticipaciÃ³n (${scale.weightParticipation}%): ${current.participationAvg?.let { "%.2f".format(Locale.US, it) } ?: "Sin registro"}")
                                    Text("â€¢ Asistencia (${scale.weightAttendance}%): ${"%.1f".format(Locale.US, current.attendanceRate)}%")
                                    Spacer(Modifier.height(4.dp))
                                    Button(
                                        onClick = { viewModel.printOrExportStudentPdf(context, current, currentGroup, printDirectly = true) },
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Icon(Icons.Default.Print, null)
                                        Spacer(Modifier.width(8.dp))
                                        Text("Imprimir boleta y estadÃ­sticas")
                                    }
                                }
                            }
                        }
                        item {
                            ElevatedCard(Modifier.fillMaxWidth()) {
                                GradesBarChart(current.assignments, scale, Modifier.padding(16.dp))
                            }
                        }
                        item {
                            ElevatedCard(Modifier.fillMaxWidth()) {
                                Column(Modifier.padding(16.dp)) {
                                    Text("DistribuciÃ³n de asistencias", fontWeight = FontWeight.Bold)
                                    Spacer(Modifier.height(10.dp))
                                    AttendanceDonutChart(current.attendanceList)
                                }
                            }
                        }
                    }
                }
                1 -> {
                    if (current.assignments.isEmpty()) {
                        Box(Modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.Center) {
                            Text("Sin actividades individuales.\nPulsa + para agregar una o usa 'Actividades' en la pantalla del grupo.")
                        }
                    } else {
                        LazyColumn(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(current.assignments, key = { it.id }) { work ->
                                val st = StatusColors.forAssignment(work.status)
                                ElevatedCard(Modifier.fillMaxWidth()) {
                                    Row(Modifier.padding(14.dp).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                        Column(Modifier.weight(1f)) {
                                            Text(work.title, fontWeight = FontWeight.Bold)
                                            Text("${work.category.label} â€¢ ${work.date}", style = MaterialTheme.typography.bodySmall)
                                            Spacer(Modifier.height(4.dp))
                                            Box(Modifier.clip(RoundedCornerShape(8.dp)).background(st.containerColor).padding(horizontal = 8.dp, vertical = 2.dp)) {
                                                Text(st.label, color = st.contentColor, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                        Text("${work.grade}", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = StatusColors.forScore(work.grade, scale))
                                        IconButton(onClick = { viewModel.deleteAssignment(work) }) { Icon(Icons.Default.Delete, "Eliminar") }
                                    }
                                }
                            }
                            item { Spacer(Modifier.height(72.dp)) }
                        }
                    }
                }
                2 -> {
                    if (current.attendanceList.isEmpty()) {
                        Box(Modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.Center) {
                            Text("Sin asistencias registradas.\nPulsa + para registrar una asistencia individual.")
                        }
                    } else {
                        LazyColumn(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(current.attendanceList, key = { it.id }) { att ->
                                val st = StatusColors.forAttendance(att.status)
                                ElevatedCard(Modifier.fillMaxWidth()) {
                                    Row(Modifier.fillMaxWidth().background(st.containerColor.copy(alpha = 0.4f)).padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Column(Modifier.weight(1f)) {
                                            Text("${att.date} â€” ${att.status.label}", fontWeight = FontWeight.Bold, color = st.contentColor)
                                            if (att.note.isNotBlank()) Text(att.note, style = MaterialTheme.typography.bodySmall)
                                        }
                                        IconButton(onClick = { viewModel.deleteAttendance(att) }) { Icon(Icons.Default.Delete, "Eliminar") }
                                    }
                                }
                            }
                            item { Spacer(Modifier.height(72.dp)) }
                        }
                    }
                }
            }
        }
    }

    if (showScaleDialog) {
        IndividualScaleDialog(
            student = current.student,
            group = currentGroup.group,
            onDismiss = { showScaleDialog = false },
            onSave = { updated -> viewModel.updateStudentScale(updated); showScaleDialog = false }
        )
    }

    if (showAddWork) {
        var title by remember { mutableStateOf("") }
        var category by remember { mutableStateOf(EvaluationCategory.TRABAJO) }
        var date by remember { mutableStateOf(today) }
        var gradeText by remember { mutableStateOf(scale.scaleMax.toInt().toString()) }
        var status by remember { mutableStateOf(AssignmentStatus.ENTREGADO) }
        var feedback by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showAddWork = false },
            title = { Text("Registrar actividad individual") },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Nombre de la actividad*") })
                    Text("Rubro de evaluaciÃ³n:", style = MaterialTheme.typography.labelMedium)
                    Column {
                        EvaluationCategory.entries.forEach { cat ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                RadioButton(selected = category == cat, onClick = { category = cat })
                                Text(cat.label)
                            }
                        }
                    }
                    OutlinedTextField(value = date, onValueChange = { date = it }, label = { Text("Fecha (dd/mm/aaaa)") })
                    OutlinedTextField(
                        value = gradeText,
                        onValueChange = { gradeText = it },
                        label = { Text("CalificaciÃ³n (0 a ${scale.scaleMax.toInt()})") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                    )
                    Text("Estado de entrega:", style = MaterialTheme.typography.labelMedium)
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        AssignmentStatus.entries.forEach { s ->
                            val st = StatusColors.forAssignment(s)
                            FilterChip(
                                selected = status == s,
                                onClick = { status = s },
                                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = st.containerColor, selectedLabelColor = st.contentColor),
                                label = { Text(s.label) }
                            )
                        }
                    }
                    OutlinedTextField(value = feedback, onValueChange = { feedback = it }, label = { Text("RetroalimentaciÃ³n (opcional)") })
                }
            },
            confirmButton = {
                Button(enabled = title.isNotBlank(), onClick = {
                    val g = (gradeText.toFloatOrNull() ?: 0f).coerceIn(0f, scale.scaleMax)
                    viewModel.addAssignment(studentId, title, category, date, status, g, feedback)
                    showAddWork = false
                }) { Text("Guardar") }
            },
            dismissButton = { TextButton(onClick = { showAddWork = false }) { Text("Cancelar") } }
        )
    }

    if (showAddAttendance) {
        var date by remember { mutableStateOf(today) }
        var status by remember { mutableStateOf(AttendanceStatus.PRESENTE) }
        var note by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddAttendance = false },
            title = { Text("Registrar asistencia") },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = date, onValueChange = { date = it }, label = { Text("Fecha (dd/mm/aaaa)") })
                    AttendanceStatus.entries.forEach { s ->
                        val st = StatusColors.forAttendance(s)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(selected = status == s, onClick = { status = s })
                            Text(s.label, color = st.contentColor, fontWeight = FontWeight.SemiBold)
                        }
                    }
                    OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("ObservaciÃ³n o motivo (opcional)") })
                }
            },
            confirmButton = {
                Button(onClick = { viewModel.addAttendance(studentId, date, status, note); showAddAttendance = false }) { Text("Guardar") }
            },
            dismissButton = { TextButton(onClick = { showAddAttendance = false }) { Text("Cancelar") } }
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Eliminar alumno") },
            text = { Text("Â¿Seguro que deseas eliminar a ${current.student.fullName}? Se borrarÃ¡n todas sus actividades y asistencias.") },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = StatusColors.RedMain),
                    onClick = { showDeleteConfirm = false; viewModel.deleteStudent(current.student); onBack() }
                ) { Text("Eliminar") }
            },
            dismissButton = { TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancelar") } }
        )
    }
}

@Composable
private fun IndividualScaleDialog(
    student: StudentEntity,
    group: GroupEntity,
    onDismiss: () -> Unit,
    onSave: (StudentEntity) -> Unit
) {
    var useCustom by remember { mutableStateOf(student.useIndividualScale) }
    var note by remember { mutableStateOf(student.indScaleNote.ifBlank { "AdecuaciÃ³n curricular" }) }
    var scaleMax by remember { mutableStateOf((if (student.useIndividualScale) student.indScaleMax else group.scaleMax).toInt().toString()) }
    var passing by remember { mutableStateOf((if (student.useIndividualScale) student.indPassingGrade else group.passingGrade).toString()) }
    var minAtt by remember { mutableStateOf((if (student.useIndividualScale) student.indMinAttendance else group.minAttendance).toInt().toString()) }
    var wWork by remember { mutableStateOf((if (student.useIndividualScale) student.indWeightAssignments else group.weightAssignments).toString()) }
    var wExam by remember { mutableStateOf((if (student.useIndividualScale) student.indWeightExams else group.weightExams).toString()) }
    var wPart by remember { mutableStateOf((if (student.useIndividualScale) student.indWeightParticipation else group.weightParticipation).toString()) }
    var wAtt by remember { mutableStateOf((if (student.useIndividualScale) student.indWeightAttendance else group.weightAttendance).toString()) }

    val totalWeight = (wWork.toIntOrNull() ?: 0) + (wExam.toIntOrNull() ?: 0) +
        (wPart.toIntOrNull() ?: 0) + (wAtt.toIntOrNull() ?: 0)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Escala de valoraciÃ³n individual") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "IndicaciÃ³n: Activa esta opciÃ³n Ãºnicamente si el alumno requiere criterios de evaluaciÃ³n distintos al resto de su grupo.",
                    style = MaterialTheme.typography.bodySmall
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Usar escala personalizada", fontWeight = FontWeight.Bold)
                    Switch(checked = useCustom, onCheckedChange = { useCustom = it })
                }
                if (useCustom) {
                    OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("Motivo o etiqueta") })
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = scaleMax, onValueChange = { scaleMax = it }, label = { Text("MÃ¡xima") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                        OutlinedTextField(value = passing, onValueChange = { passing = it }, label = { Text("MÃ­n. aprob.") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
                    }
                    OutlinedTextField(value = minAtt, onValueChange = { minAtt = it }, label = { Text("Asistencia mÃ­nima (%)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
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
                        text = if (totalWeight == 100) "Suma total: 100% âœ“ Correcto" else "Suma total: $totalWeight% (debe sumar 100%)",
                        color = if (totalWeight == 100) StatusColors.GreenText else StatusColors.RedMain,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                } else {
                    Text("Este alumno usarÃ¡ automÃ¡ticamente la escala configurada para el grupo ${group.name}.", style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !useCustom || totalWeight == 100,
                onClick = {
                    onSave(
                        student.copy(
                            useIndividualScale = useCustom,
                            indScaleNote = note.trim(),
                            indScaleMax = scaleMax.toFloatOrNull() ?: group.scaleMax,
                            indPassingGrade = passing.toFloatOrNull() ?: group.passingGrade,
                            indMinAttendance = minAtt.toFloatOrNull() ?: group.minAttendance,
                            indWeightAssignments = wWork.toIntOrNull() ?: group.weightAssignments,
                            indWeightExams = wExam.toIntOrNull() ?: group.weightExams,
                            indWeightParticipation = wPart.toIntOrNull() ?: group.weightParticipation,
                            indWeightAttendance = wAtt.toIntOrNull() ?: group.weightAttendance
                        )
                    )
                }
            ) { Text("Aplicar") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}