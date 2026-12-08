package ir.petropro.app.ui.screens

import ir.petropro.app.ui.theme.PetroSpace
import android.widget.Toast
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import ir.petropro.app.core.Formatters
import ir.petropro.app.core.programRequestMeta
import ir.petropro.app.core.programRequestSummaryText
import ir.petropro.app.core.programWeekMeta
import ir.petropro.app.core.programWeekNumbers
import ir.petropro.app.core.programWeekTitle
import ir.petropro.app.network.ProgramDto
import ir.petropro.app.network.ProgramRequestDto
import ir.petropro.app.network.UserDto
import ir.petropro.app.ui.AthletesViewModel
import ir.petropro.app.ui.ProgramsViewModel
import ir.petropro.app.ui.RequestsViewModel
import ir.petropro.app.ui.ViewModelFactory
import ir.petropro.app.ui.components.AthletePicker
import ir.petropro.app.ui.components.EmptyState
import ir.petropro.app.ui.components.LimeButton
import ir.petropro.app.ui.components.PetroCard
import ir.petropro.app.ui.components.SecondaryButton
import ir.petropro.app.ui.theme.PetroColors

private sealed interface BuilderTarget {
    data class New(val athleteId: Int, val athleteName: String?, val title: String? = null, val notes: String? = null, val requestId: Int? = null) : BuilderTarget
    data class Edit(val program: ProgramDto) : BuilderTarget
    data class Copy(val program: ProgramDto, val athleteId: Int, val athleteName: String?) : BuilderTarget
}

/** «تمرین ورزشکاران» (مربی/مدیر) — فهرست برنامه‌های ورزشکارِ انتخاب‌شده + ساخت/ویرایش/کپی/حذف */
@Composable
fun ProgramsScreen(factory: ViewModelFactory, role: String? = null) {
    val athletesVm: AthletesViewModel = viewModel(factory = factory)
    val users by athletesVm.users.collectAsStateWithLifecycle()
    val vm: ProgramsViewModel = viewModel(factory = factory)
    val programs by vm.programs.collectAsStateWithLifecycle()
    val pctByProgram by vm.pctByProgram.collectAsStateWithLifecycle()
    val loading by vm.loading.collectAsStateWithLifecycle()
    val error by vm.error.collectAsStateWithLifecycle()
    val requestsVm: RequestsViewModel = viewModel(factory = factory)
    val requestsUi by requestsVm.ui.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val myId = factory.appContainer.sessionStore.ownerUserId

    var selectedAthlete by remember { mutableStateOf<UserDto?>(null) }
    var builderTarget by remember { mutableStateOf<BuilderTarget?>(null) }
    var deleteTarget by remember { mutableStateOf<ProgramDto?>(null) }
    var copyTarget by remember { mutableStateOf<ProgramDto?>(null) }

    // پنل درخواست‌های در انتظار (loadProgramRequestsPanel وب): هر بار زنده تازه می‌شود
    LaunchedEffect(Unit) { requestsVm.refresh() }
    val pendingRequests = requestsUi.requests.filter { it.status == "pending" }
    val weekNumbers = remember(programs) { programWeekNumbers(programs) }

    LaunchedEffect(users) {
        if (selectedAthlete == null && users.isNotEmpty()) {
            // ورزشکارِ انتخاب‌شده از «ورزشکاران من» (مثل __setProgramsAthlete وب)
            val target = athletesVm.programsAthleteId
            selectedAthlete = users.firstOrNull { it.id == target }
                ?: users.firstOrNull { it.id == myId } ?: users.firstOrNull()
            athletesVm.programsAthleteId = null
        }
    }
    LaunchedEffect(selectedAthlete) {
        selectedAthlete?.let { vm.loadAthlete(it.id) }
    }

    builderTarget?.let { target ->
        when (target) {
            is BuilderTarget.New -> ProgramBuilderScreen(
                factory = factory, athleteId = target.athleteId, athleteName = target.athleteName,
                existing = null, prefilledTitle = target.title, prefilledNotes = target.notes,
                requestId = target.requestId,
                onDone = { builderTarget = null; selectedAthlete?.let { vm.loadAthlete(it.id) } },
                onCancel = { builderTarget = null },
            )
            is BuilderTarget.Edit -> ProgramBuilderScreen(
                factory = factory, athleteId = target.program.athleteId,
                athleteName = target.program.athleteName, existing = target.program,
                onDone = { builderTarget = null; selectedAthlete?.let { vm.loadAthlete(it.id) } },
                onCancel = { builderTarget = null },
            )
            is BuilderTarget.Copy -> ProgramBuilderScreen(
                factory = factory, athleteId = target.athleteId, athleteName = target.athleteName,
                existing = target.program, asCopy = true,
                onDone = { builderTarget = null; selectedAthlete?.let { vm.loadAthlete(it.id) } },
                onCancel = { builderTarget = null },
            )
        }
        return
    }

    Column(Modifier.fillMaxSize().padding(PetroSpace.PageSide, PetroSpace.PageTop, PetroSpace.PageSide, 0.dp)) {
        AthletePicker(
            users = users, selectedId = selectedAthlete?.id, myId = myId,
            onSelect = { selectedAthlete = it },
        )
        // کارت درخواست‌های تعیین برنامه تمرینی وب (بالای صفحه، فقط وقتی درخواستِ در انتظار هست)
        if (pendingRequests.isNotEmpty()) {
            PetroCard(Modifier.padding(top = 12.dp)) {
                Text(
                    "درخواست‌های تعیین برنامه تمرینی (${pendingRequests.size})",
                    color = PetroColors.Text, fontWeight = FontWeight.Bold, fontSize = 15.sp,
                )
                Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(top = 8.dp)) {
                    pendingRequests.forEach { r ->
                        ProgramRequestRow(
                            request = r,
                            onBuild = {
                                selectedAthlete?.let { sel ->
                                    if (sel.id != r.athleteId) {
                                        users.firstOrNull { it.id == r.athleteId }?.let { selectedAthlete = it }
                                    }
                                }
                                builderTarget = BuilderTarget.New(
                                    athleteId = r.athleteId,
                                    athleteName = r.athleteName,
                                    title = "برنامه تمرینی ${r.athleteName ?: ""}",
                                    notes = programRequestSummaryText(r),
                                    requestId = r.id,
                                )
                            },
                            onDismiss = {
                                requestsVm.markReviewed(r.id)
                                Toast.makeText(context, "درخواست بسته شد", Toast.LENGTH_SHORT).show()
                            },
                        )
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            LimeButton(
                "+ برنامه جدید", enabled = selectedAthlete != null,
                onClick = {
                    selectedAthlete?.let {
                        builderTarget = BuilderTarget.New(it.id, it.fullName ?: it.username)
                    }
                },
            )
            SecondaryButton("تازه‌سازی", onClick = { vm.refresh() })
        }
        error?.let { Text(it, color = PetroColors.Red, fontSize = 13.sp, modifier = Modifier.padding(top = 8.dp)) }
        if (loading) {
            Text("در حال دریافت برنامه‌ها…", color = PetroColors.TextDim, fontSize = 13.sp, modifier = Modifier.padding(top = 12.dp))
        }
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(0.dp, 12.dp, 0.dp, 110.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (!loading && programs.isEmpty()) {
                item { EmptyState("برای این ورزشکار برنامه‌ای ثبت نشده است.") }
            }
            items(programs, key = { it.id }) { program ->
                val weekNum = weekNumbers[program.id] ?: 1
                val pct = pctByProgram[program.id] ?: 0
                PetroCard(onClick = { builderTarget = BuilderTarget.Edit(program) }) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        // نشان شماره‌ی هفته وب (.week-card-badge): قدیمی‌ترین = هفته‌ی ۱
                        Box(
                            Modifier.size(34.dp).clip(CircleShape).background(PetroColors.Panel2),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(weekNum.toString(), color = PetroColors.Brand, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        }
                        Column(Modifier.weight(1f)) {
                            Text(programWeekTitle(weekNum, program.title), color = PetroColors.Text, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                            program.createdAt?.let {
                                Text(Formatters.isoToJalali(it), color = PetroColors.TextDim, fontSize = 13.sp)
                            }
                            Text(programWeekMeta(program.days.size, program.active), color = PetroColors.TextDim, fontSize = 13.sp)
                            program.notes?.takeIf { it.isNotBlank() }?.let {
                                Text(it, color = PetroColors.TextDim, fontSize = 13.sp)
                            }
                        }
                        WeekRingGauge(pct = pct)
                    }
                    Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SecondaryButton("ویرایش", modifier = Modifier.weight(1f), onClick = { builderTarget = BuilderTarget.Edit(program) })
                        SecondaryButton("کپی", modifier = Modifier.weight(1f), onClick = { copyTarget = program })
                        TextButton(onClick = { deleteTarget = program }) { Text("حذف", color = PetroColors.Red) }
                    }
                }
            }
        }
    }

    copyTarget?.let { program ->
        var dest by remember { mutableStateOf<UserDto?>(selectedAthlete) }
        AlertDialog(
            onDismissRequest = { copyTarget = null },
            containerColor = PetroColors.Panel,
            title = { Text("کپی برنامه", color = PetroColors.Text) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("برنامه «${program.title}» برای کدام ورزشکار کپی شود؟", color = PetroColors.TextDim, fontSize = 13.sp)
                    AthletePicker(users = users, selectedId = dest?.id, myId = myId, onSelect = { dest = it })
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    dest?.let {
                        copyTarget = null
                        builderTarget = BuilderTarget.Copy(program, it.id, it.fullName ?: it.username)
                    }
                }) { Text("ادامه در سازنده", color = PetroColors.Brand) }
            },
            dismissButton = { TextButton(onClick = { copyTarget = null }) { Text("انصراف", color = PetroColors.TextDim) } },
        )
    }

    deleteTarget?.let { program ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            containerColor = PetroColors.Panel,
            title = { Text("حذف برنامه", color = PetroColors.Text) },
            text = { Text("برنامه «${program.title}» حذف شود؟", color = PetroColors.TextDim) },
            confirmButton = {
                TextButton(onClick = {
                    vm.delete(program.id)
                    deleteTarget = null
                }) { Text("حذف", color = PetroColors.Red) }
            },
            dismissButton = { TextButton(onClick = { deleteTarget = null }) { Text("انصراف", color = PetroColors.TextDim) } },
        )
    }
}

/** ردیف درخواست تمرینی وب (programRequestRowHtml در app_js.js:5910). */
@Composable
private fun ProgramRequestRow(request: ProgramRequestDto, onBuild: () -> Unit, onDismiss: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(request.athleteName ?: "", color = PetroColors.Text, fontWeight = FontWeight.Bold, fontSize = 14.sp)
        Text(programRequestMeta(request), color = PetroColors.TextDim, fontSize = 13.sp)
        request.notes?.takeIf { it.isNotBlank() }?.let {
            Text(it, color = PetroColors.TextDim, fontSize = 13.sp)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            SecondaryButton("بررسی و ساخت برنامه", onClick = onBuild, modifier = Modifier.weight(1f))
            TextButton(onClick = onDismiss) { Text("✕", color = PetroColors.TextDim, fontSize = 16.sp) }
        }
    }
}

/**
 * رینگ درصدِ تکمیلِ کارت هفته وب (ringSvg در app_js.js:5966): قوس ۳۱۰ درجه با شکافِ
 * ۵۰ درجه در پایین (شروعِ ۲۰۵ درجه‌ی وب = ۱۱۵ درجه‌ی Canvas) و پرشدنِ زرد.
 */
@Composable
private fun WeekRingGauge(pct: Int, modifier: Modifier = Modifier) {
    Box(modifier.size(76.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val stroke = 9.dp.toPx()
            val r = (size.minDimension - stroke) / 2f
            val topLeft = Offset((size.width - 2 * r) / 2f, (size.height - 2 * r) / 2f)
            val arcSize = Size(2 * r, 2 * r)
            drawArc(
                color = PetroColors.Panel2, startAngle = 115f, sweepAngle = 310f, useCenter = false,
                topLeft = topLeft, size = arcSize, style = Stroke(stroke, cap = StrokeCap.Round),
            )
            if (pct > 0) {
                drawArc(
                    color = PetroColors.Yellow, startAngle = 115f, sweepAngle = 310f * pct / 100f, useCenter = false,
                    topLeft = topLeft, size = arcSize, style = Stroke(stroke, cap = StrokeCap.Round),
                )
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("$pct٪", color = PetroColors.Text, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            Text("تکمیل‌شده", color = PetroColors.TextDim, fontSize = 9.sp, textAlign = TextAlign.Center)
        }
    }
}
