package com.tuapp.registroescolar.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.tuapp.registroescolar.data.*
import com.tuapp.registroescolar.viewmodel.SchoolViewModel
import java.text.SimpleDateFormat
import java.util.*

private data class ActivityGroupKey(
    val title: String,
    val category: EvaluationCategory,
    val date: String
)

private data class GroupActivitySummary(
    val key: ActivityGroupKey,
    val deliveredCount: Int,
    val lateCount: Int,
    val pendingCount: Int,
    val avgGrade: Float
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GroupActivitiesScreen(
    groupId: Long,
    viewModel: SchoolViewModel,
    onBack: () -> Unit
) {
    val groupData by viewModel.observeGroup(groupId).collectAsState(initial = null)
    val current = groupData ?: return

    var isEditing by remember { mutableStateOf(false) }
    var editingKey by remember { mutableStateOf<ActivityGroupKey?>(null) }
    var activityToDelete by remember { mutableStateOf<ActivityGroupKey?>(null) }

    val activitySummaries = remember(current.students) {
        val grouped = linkedMapOf<ActivityGroupKey, MutableList<AssignmentEntity>>()
        current.students.forEach { st ->
            st.assignments.forEach { a ->
                val k = ActivityGroupKey(a.title, a.category, a.date)
                grouped.getOrPut(k) { mutableListOf() }.add(a)
            }
        }
        grouped.map { (k, list) ->
            GroupActivitySummary(
                key = k,
                deliveredCount = list.count { it.status == AssignmentStatus.ENTREGADO },
                lateCount = list.count { it.status == AssignmentStatus.TARDE },
                pendingCount = list.count { it.status == AssignmentStatus.PENDIENTE },
                avgGrade = if (list.isEmpty()) 0f else list.map { it.grade }.average().toFloat()
            )
        }.reversed()
    }

    if (isEditing) {
        GroupActivityEditor(
            groupData = current,
            existingKey = editingKey,
            onCancel = { isEditing = false; editingKey = null },
            onSave = { newTitle, newCat, newDate, entries ->
                viewModel.saveGroupActivity(
                    groupId = current.group.id,
                    oldTitle = editingKey?.title,
                    oldCategory = editingKey?.category,
                    oldDate = editingKey?.date,
                    newTitle = newTitle,
                    newCategory = newCat,
                    newDate = newDate,
                    entries = entries,
                    onDone = { isEditing = false; editingKey = null }
                )
            }
        )
        return
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Actividades â€¢ ${current.group.name}") },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Regresar") }
                }
            )
        },
        floatingActionButton = {
            if (current.students.isNotEmpty()) {
                ExtendedFloatingActionButton(
                    onClick = { editingKey = null; isEditing = true },
                    icon = { Icon(Icons.Default.AddTask, null) },
                    text = { Text("Nueva actividad grupal") }
                )
            }
        }
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize().padding(16.dp)) {
            Card(
                colors = CardDefaults.cardColors(containerColor = StatusColors.BlueBg),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "IndicaciÃ³n: Crea una actividad para todo el grupo y califica a cada alumno en una sola lista. Toca cualquier actividad guardada para editar sus calificaciones.",
                    color = StatusColors.BlueText,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(12.dp)
                )
            }
            Spacer(Modifier.height(12.dp))

            if (current.students.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("Primero agrega alumnos al grupo para poder asignarles actividades.")
                }
            } else if (activitySummaries.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("AÃºn no hay actividades registradas.\nPulsa 'Nueva actividad grupal' para crear la primera.")
                }
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(activitySummaries) { item ->
                        ElevatedCard(
                            Modifier.fillMaxWidth().clickable {
                                editingKey = item.key
                                isEditing = true
                            }
                        ) {
                            Column(Modifier.padding(14.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Column(Modifier.weight(1f)) {
                                        Text(item.key.title, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                                        Text("${item.key.category.label} â€¢ Fecha: ${item.key.date}", style = MaterialTheme.typography.bodySmall)
                                    }
                                    IconButton(onClick = { activityToDelete = item.key }) {
                                        Icon(Icons.Default.Delete, "Eliminar actividad", tint = StatusColors.RedMain)
                                    }
                                }
                                Spacer(Modifier.height(8.dp))
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Entregaron: ${item.deliveredCount}", color = StatusColors.GreenText, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                    Text("Con retardo: ${item.lateCount}", color = StatusColors.AmberText, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                    Text("Faltaron: ${item.pendingCount}", color = StatusColors.RedText, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                }
                                Spacer(Modifier.height(4.dp))
                                Text("Promedio del grupo en esta actividad: ${"%.2f".format(Locale.US, item.avgGrade)}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }
        }
    }

    activityToDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { activityToDelete = null },
            title = { Text("Eliminar actividad grupal") },
            text = { Text("Â¿Seguro que deseas borrar '${target.title}' de todos los alumnos de ${current.group.name}?") },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = StatusColors.RedMain),
                    onClick = {
                        viewModel.deleteGroupActivity(current.group.id, target.title, target.category, target.date)
                        activityToDelete = null
                    }
                ) { Text("Eliminar") }
            },
            dismissButton = { TextButton(onClick = { activityToDelete = null }) { Text("Cancelar") } }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GroupActivityEditor(
    groupData: GroupWithStudents,
    existingKey: ActivityGroupKey?,
    onCancel: () -> Unit,
    onSave: (String, EvaluationCategory, String, List<AssignmentEntity>) -> Unit
) {
    val g = groupData.group
    val today = remember { SimpleDateFormat("dd/MM/yyyy", Locale("es", "MX")).format(Date()) }
    var title by remember { mutableStateOf(existingKey?.title ?: "") }
    var category by remember { mutableStateOf(existingKey?.category ?: EvaluationCategory.TRABAJO) }
    var date by remember { mutableStateOf(existingKey?.date ?: today) }
    var bulkGrade by remember { mutableStateOf(g.scaleMax.toInt().toString()) }

    val statusMap = remember { mutableStateMapOf<Long, AssignmentStatus>() }
    val gradeMap = remember { mutableStateMapOf<Long, String>() }

    LaunchedEffect(existingKey, groupData.students) {
        groupData.students.forEach { st ->
            val found = existingKey?.let { k ->
                st.assignments.firstOrNull { it.title == k.title && it.category == k.category && it.date == k.date }
            }
            statusMap[st.student.id] = found?.status ?: AssignmentStatus.ENTREGADO
            gradeMap[st.student.id] = found?.grade?.toString() ?: g.scaleMax.toInt().toString()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (existingKey == null) "Nueva Actividad Grupal" else "Calificar Actividad") },
                navigationIcon = {
                    IconButton(onClick = onCancel) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Cancelar") }
                }
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = {
                    if (title.isBlank()) return@ExtendedFloatingActionButton
                    val list = groupData.students.map { st ->
                        val scale = st.effectiveScale(g)
                        val stStatus = statusMap[st.student.id] ?: AssignmentStatus.ENTREGADO
                        val rawGrade = gradeMap[st.student.id]?.toFloatOrNull() ?: 0f
                        val finalG = if (stStatus == AssignmentStatus.PENDIENTE) 0f else rawGrade.coerceIn(0f, scale.scaleMax)
                        AssignmentEntity(
                            studentId = st.student.id,
                            title = title.trim(),
                            category = category,
                            date = date.trim(),
                            status = stStatus,
                            grade = finalG
                        )
                    }
                    onSave(title.trim(), category, date.trim(), list)
                },
                icon = { Icon(Icons.Default.Check, null) },
                text = { Text("Guardar para todo el grupo") }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.padding(padding).fillMaxSize().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Nombre de la actividad (ej. PrÃ¡ctica 1)*") },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                Text("Rubro de evaluaciÃ³n:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    EvaluationCategory.entries.forEach { cat ->
                        FilterChip(selected = category == cat, onClick = { category = cat }, label = { Text(cat.label) })
                    }
                }
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = date,
                        onValueChange = { date = it },
                        label = { Text("Fecha (dd/mm/aaaa)") },
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = bulkGrade,
                        onValueChange = { bulkGrade = it },
                        label = { Text("Calif. base") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.width(105.dp)
                    )
                    FilledTonalButton(onClick = {
                        groupData.students.forEach { st ->
                            if (statusMap[st.student.id] != AssignmentStatus.PENDIENTE) {
                                gradeMap[st.student.id] = bulkGrade
                            }
                        }
                    }) { Text("Aplicar") }
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    "IndicaciÃ³n: Toca 'Aplicar' para asignar la calificaciÃ³n base a todos y luego ajusta solo a quienes sea necesario.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                HorizontalDivider(Modifier.padding(top = 8.dp))
            }

            items(groupData.students, key = { it.student.id }) { st ->
                val curStatus = statusMap[st.student.id] ?: AssignmentStatus.ENTREGADO
                val curGrade = gradeMap[st.student.id] ?: ""
                val stStyle = StatusColors.forAssignment(curStatus)

                ElevatedCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.fillMaxWidth().background(stStyle.containerColor.copy(alpha = 0.25f)).padding(12.dp)) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(st.student.fullName, fontWeight = FontWeight.Bold)
                                Text("MatrÃ­cula: ${st.student.enrollmentCode}", style = MaterialTheme.typography.bodySmall)
                            }
                            OutlinedTextField(
                                value = curGrade,
                                onValueChange = { gradeMap[st.student.id] = it },
                                label = { Text("Calif.") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.width(92.dp)
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            AssignmentStatus.entries.forEach { opt ->
                                val style = StatusColors.forAssignment(opt)
                                FilterChip(
                                    selected = curStatus == opt,
                                    onClick = {
                                        statusMap[st.student.id] = opt
                                        if (opt == AssignmentStatus.PENDIENTE) gradeMap[st.student.id] = "0"
                                        else if (gradeMap[st.student.id] == "0") gradeMap[st.student.id] = bulkGrade
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = style.containerColor,
                                        selectedLabelColor = style.contentColor
                                    ),
                                    label = { Text(opt.label) }
                                )
                            }
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(72.dp)) }
        }
    }
}