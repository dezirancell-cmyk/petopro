package ir.petropro.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import ir.petropro.app.core.Formatters
import ir.petropro.app.network.ProgramDto
import ir.petropro.app.network.UserDto
import ir.petropro.app.ui.AthletesViewModel
import ir.petropro.app.ui.ProgramsViewModel
import ir.petropro.app.ui.ViewModelFactory
import ir.petropro.app.ui.components.AthletePicker
import ir.petropro.app.ui.components.EmptyState
import ir.petropro.app.ui.components.LimeButton
import ir.petropro.app.ui.components.PetroCard
import ir.petropro.app.ui.components.Pill
import ir.petropro.app.ui.components.SecondaryButton
import ir.petropro.app.ui.theme.PetroColors

private sealed interface BuilderTarget {
    data class New(val athleteId: Int, val athleteName: String?, val title: String? = null, val notes: String? = null) : BuilderTarget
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
    val loading by vm.loading.collectAsStateWithLifecycle()
    val error by vm.error.collectAsStateWithLifecycle()
    val myId = factory.appContainer.sessionStore.ownerUserId

    var selectedAthlete by remember { mutableStateOf<UserDto?>(null) }
    var builderTarget by remember { mutableStateOf<BuilderTarget?>(null) }
    var deleteTarget by remember { mutableStateOf<ProgramDto?>(null) }
    var copyTarget by remember { mutableStateOf<ProgramDto?>(null) }

    LaunchedEffect(users) {
        if (selectedAthlete == null && users.isNotEmpty()) {
            selectedAthlete = users.firstOrNull { it.id == myId } ?: users.firstOrNull()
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

    Column(Modifier.fillMaxSize().padding(16.dp, 12.dp, 16.dp, 0.dp)) {
        AthletePicker(
            users = users, selectedId = selectedAthlete?.id, myId = myId,
            onSelect = { selectedAthlete = it },
        )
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
                PetroCard {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(Modifier.weight(1f)) {
                            Text(program.title, color = PetroColors.Text, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                            Text(
                                "${program.days.size} روز" +
                                    (program.createdAt?.let { " · ${Formatters.isoToJalali(it)}" } ?: ""),
                                color = PetroColors.TextDim, fontSize = 13.sp,
                            )
                            program.notes?.takeIf { it.isNotBlank() }?.let {
                                Text(it, color = PetroColors.TextDim, fontSize = 13.sp)
                            }
                        }
                        if (program.active) Pill("فعال", PetroColors.Green)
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
