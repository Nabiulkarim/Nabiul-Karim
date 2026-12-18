package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.local.ControllerEntity
import com.example.data.local.ControllerRole
import com.example.data.local.SampleDataSeed
import com.example.data.local.WorkerEntity
import com.example.ui.components.AvatarPhoto
import com.example.ui.components.AvatarPickerSection
import com.example.ui.theme.KajMonoFont
import com.example.util.Formatters
import java.util.Calendar
import java.util.TimeZone

@Composable
fun AddEditWorkerDialog(
  initialWorker: WorkerEntity?,
  suggestedEmployeeId: String = "",
  onDismiss: () -> Unit,
  onSave:
    (
      name: String,
      role: String,
      mobile: String,
      rate: Double,
      employeeId: String,
      photoUri: String?,
    ) -> Unit,
) {
  var employeeId by remember { mutableStateOf(initialWorker?.employeeId ?: suggestedEmployeeId) }
  var name by remember { mutableStateOf(initialWorker?.name ?: "") }
  var role by remember { mutableStateOf(initialWorker?.role ?: "") }
  var mobile by remember { mutableStateOf(initialWorker?.mobile ?: "") }
  var photoUri by remember {
    mutableStateOf(initialWorker?.photoUri ?: SampleDataSeed.PRESET_ARTISAN_1)
  }
  var rateText by remember {
    mutableStateOf(
      initialWorker?.hourlyRate?.let {
        if (it % 1.0 == 0.0) it.toInt().toString() else it.toString()
      } ?: ""
    )
  }
  var validationError by remember { mutableStateOf<String?>(null) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = {
      Text(
        text =
          if (initialWorker == null) "Add Worker • নতুন কর্মী যোগ"
          else "Edit Worker & Rate • কর্মী ও রেট আপডেট",
        fontWeight = FontWeight.Bold,
      )
    },
    text = {
      Column(
        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        AvatarPickerSection(
          selectedPhotoUri = photoUri,
          isController = false,
          onPhotoSelected = { photoUri = it },
        )
        OutlinedTextField(
          value = employeeId,
          onValueChange = { input ->
            employeeId =
              input.uppercase().filter { ch -> ch.isLetterOrDigit() || ch == '-' || ch == '_' }.take(16)
            validationError = null
          },
          label = { Text("Employee ID • এমপ্লয়ি আইডি") },
          placeholder = {
            Text(
              if (suggestedEmployeeId.isNotBlank()) "Auto (e.g. $suggestedEmployeeId)"
              else "e.g. KH-W005"
            )
          },
          singleLine = true,
          textStyle =
            MaterialTheme.typography.bodyLarge.copy(
              fontFamily = KajMonoFont,
              fontWeight = FontWeight.SemiBold,
            ),
          modifier = Modifier.fillMaxWidth().testTag("worker_form_employee_id"),
        )
        OutlinedTextField(
          value = name,
          onValueChange = { name = it; validationError = null },
          label = { Text("Full Name • পুরো নাম") },
          placeholder = { Text("e.g. Ramesh Mondal") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("worker_form_name"),
        )
        OutlinedTextField(
          value = role,
          onValueChange = { role = it; validationError = null },
          label = { Text("Role / Trade • কাজের ধরন") },
          placeholder = { Text("e.g. Carpenter • কাঠমিস্ত্রি") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("worker_form_role"),
        )
        OutlinedTextField(
          value = mobile,
          onValueChange = {
            mobile = it.filter { ch -> ch.isDigit() }.take(10)
            validationError = null
          },
          label = { Text("10-Digit Mobile • মোবাইল নম্বর") },
          singleLine = true,
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          modifier = Modifier.fillMaxWidth().testTag("worker_form_mobile"),
        )
        OutlinedTextField(
          value = rateText,
          onValueChange = {
            rateText = it.filter { ch -> ch.isDigit() || ch == '.' }
            validationError = null
          },
          label = { Text("Hourly Rate (₹/hr) • ঘণ্টা প্রতি রেট") },
          placeholder = { Text("e.g. 15") },
          singleLine = true,
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
          modifier = Modifier.fillMaxWidth().testTag("worker_form_rate"),
        )

        if (initialWorker != null) {
          Surface(
            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
            shape = RoundedCornerShape(10.dp),
          ) {
            Text(
              text =
                "Historical Rate Protection: Past shifts remain locked at their original rate. Only new shifts use the updated rate.",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSecondaryContainer,
              modifier = Modifier.padding(10.dp),
            )
          }
        }

        validationError?.let { err ->
          Text(err, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          val rate = rateText.toDoubleOrNull()
          when {
            name.isBlank() -> validationError = "Enter worker's full name"
            role.isBlank() -> validationError = "Enter worker's role or trade"
            mobile.length != 10 -> validationError = "Mobile number must be 10 digits"
            rate == null || rate <= 0.0 -> validationError = "Enter a valid hourly rate (> ₹0)"
            else -> onSave(name, role, mobile, rate, employeeId.trim(), photoUri)
          }
        },
        modifier = Modifier.testTag("worker_form_save"),
      ) {
        Text("Save • সংরক্ষণ")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Cancel") }
    },
  )
}

@Composable
fun CheckOutDialog(
  worker: WorkerEntity,
  nowMillis: Long,
  onDismiss: () -> Unit,
  onConfirm: (note: String) -> Unit,
) {
  var note by remember { mutableStateOf("") }
  val start = worker.activeStartTime ?: nowMillis
  val elapsed = (nowMillis - start).coerceAtLeast(0L)
  val rate = worker.activeRateApplied ?: worker.hourlyRate
  val estEarned = (elapsed.toDouble() / 3_600_000.0) * rate

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Check Out • কাজ শেষ করুন", fontWeight = FontWeight.Bold) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          AvatarPhoto(photoUri = worker.photoUri, contentDescription = worker.name, size = 40.dp)
          Column {
            Text(
              text = worker.name,
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
            )
            if (worker.employeeId.isNotBlank()) {
              Text(
                text = "ID: ${worker.employeeId}",
                fontFamily = KajMonoFont,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary,
              )
            }
          }
        }
        Surface(
          color = MaterialTheme.colorScheme.surfaceVariant,
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Text(
              text = "Duration: ${Formatters.formatStopwatch(elapsed)}",
              fontFamily = KajMonoFont,
              fontWeight = FontWeight.Bold,
            )
            Text(
              text = "Locked Rate: ${Formatters.formatRate(rate)}",
              fontFamily = KajMonoFont,
              fontSize = 13.sp,
            )
            Text(
              text = "Estimated Wage: ${Formatters.formatRupees(estEarned)}",
              fontFamily = KajMonoFont,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.primary,
            )
          }
        }
        OutlinedTextField(
          value = note,
          onValueChange = { note = it },
          label = { Text("Shift Note (Optional) • কাজের বিবরণ") },
          placeholder = { Text("e.g. Roof slab work completed") },
          modifier = Modifier.fillMaxWidth().testTag("checkout_note_input"),
        )
      }
    },
    confirmButton = {
      Button(
        onClick = { onConfirm(note) },
        modifier = Modifier.testTag("confirm_checkout_button"),
      ) {
        Text("Confirm Check Out")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Cancel") }
    },
  )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun RecordPaymentDialog(
  workers: List<WorkerEntity>,
  preselectedWorker: WorkerEntity?,
  onDismiss: () -> Unit,
  onSave: (workerId: String, amount: Double, mode: String, dateMillis: Long, note: String) -> Unit,
) {
  var selectedWorker by remember { mutableStateOf(preselectedWorker ?: workers.firstOrNull()) }
  var workerDropdownExpanded by remember { mutableStateOf(false) }
  var amountText by remember { mutableStateOf("") }
  var selectedMode by remember { mutableStateOf("Cash") }
  var selectedDateMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
  var dateChoiceTag by remember { mutableStateOf("TODAY") } // "TODAY", "YESTERDAY", "CUSTOM"
  var showDatePicker by remember { mutableStateOf(false) }
  var note by remember { mutableStateOf("") }
  var errorText by remember { mutableStateOf<String?>(null) }

  val modes = listOf("Cash", "UPI", "Bank Transfer")

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Record Payment / Advance • পেমেন্ট এন্ট্রি", fontWeight = FontWeight.Bold) },
    text = {
      Column(
        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        if (preselectedWorker == null) {
          ExposedDropdownMenuBox(
            expanded = workerDropdownExpanded,
            onExpandedChange = { workerDropdownExpanded = !workerDropdownExpanded },
          ) {
            OutlinedTextField(
              value =
                selectedWorker?.let {
                  if (it.employeeId.isNotBlank()) "${it.employeeId} • ${it.name}" else it.name
                } ?: "Select Worker",
              onValueChange = {},
              readOnly = true,
              label = { Text("Worker • কর্মী") },
              trailingIcon = {
                ExposedDropdownMenuDefaults.TrailingIcon(expanded = workerDropdownExpanded)
              },
              modifier =
                Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable)
                  .fillMaxWidth()
                  .testTag("payment_worker_dropdown"),
            )
            ExposedDropdownMenu(
              expanded = workerDropdownExpanded,
              onDismissRequest = { workerDropdownExpanded = false },
            ) {
              workers.forEach { w ->
                DropdownMenuItem(
                  leadingIcon = {
                    AvatarPhoto(photoUri = w.photoUri, contentDescription = w.name, size = 28.dp)
                  },
                  text = {
                    Text(
                      if (w.employeeId.isNotBlank()) "${w.employeeId} • ${w.name}" else w.name
                    )
                  },
                  onClick = {
                    selectedWorker = w
                    workerDropdownExpanded = false
                  },
                )
              }
            }
          }
        } else {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            AvatarPhoto(
              photoUri = preselectedWorker.photoUri,
              contentDescription = preselectedWorker.name,
              size = 36.dp,
            )
            Column {
              Text(
                text = "To: ${preselectedWorker.name}",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
              )
              if (preselectedWorker.employeeId.isNotBlank()) {
                Text(
                  text = "ID: ${preselectedWorker.employeeId}",
                  fontFamily = KajMonoFont,
                  fontSize = 11.sp,
                  fontWeight = FontWeight.SemiBold,
                  color = MaterialTheme.colorScheme.primary,
                )
              }
            }
          }
        }

        OutlinedTextField(
          value = amountText,
          onValueChange = {
            amountText = it.filter { ch -> ch.isDigit() || ch == '.' }
            errorText = null
          },
          label = { Text("Amount (₹) • টাকার পরিমাণ") },
          placeholder = { Text("e.g. 500") },
          singleLine = true,
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
          modifier = Modifier.fillMaxWidth().testTag("payment_amount_input"),
        )

        Text(
          text = "Payment Mode • মাধ্যম",
          style = MaterialTheme.typography.labelMedium,
          fontWeight = FontWeight.SemiBold,
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          modes.forEach { mode ->
            FilterChip(
              selected = selectedMode == mode,
              onClick = { selectedMode = mode },
              label = { Text(mode) },
              modifier = Modifier.testTag("payment_mode_$mode"),
            )
          }
        }

        Text(
          text = "Payment Date • তারিখ",
          style = MaterialTheme.typography.labelMedium,
          fontWeight = FontWeight.SemiBold,
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          FilterChip(
            selected = dateChoiceTag == "TODAY",
            onClick = {
              dateChoiceTag = "TODAY"
              selectedDateMillis = System.currentTimeMillis()
            },
            label = { Text("Today • আজ") },
            modifier = Modifier.testTag("payment_date_today"),
          )
          FilterChip(
            selected = dateChoiceTag == "YESTERDAY",
            onClick = {
              dateChoiceTag = "YESTERDAY"
              selectedDateMillis = System.currentTimeMillis() - 24L * 3600_000L
            },
            label = { Text("Yesterday • গতকাল") },
            modifier = Modifier.testTag("payment_date_yesterday"),
          )
          FilterChip(
            selected = dateChoiceTag == "CUSTOM",
            onClick = { showDatePicker = true },
            leadingIcon = {
              Icon(
                Icons.Rounded.CalendarMonth,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
              )
            },
            label = { Text("Pick Date • ক্যালেন্ডার") },
            modifier = Modifier.testTag("payment_date_pick_chip"),
          )
        }

        Surface(
          shape = RoundedCornerShape(12.dp),
          color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
          modifier =
            Modifier.fillMaxWidth()
              .clickable { showDatePicker = true }
              .testTag("payment_selected_date_row"),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Icon(
                Icons.Rounded.CalendarMonth,
                contentDescription = "Change payment date",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp),
              )
              Text(
                text = "Selected: ${Formatters.formatDate(selectedDateMillis)}",
                fontFamily = KajMonoFont,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
              )
            }
            Text(
              text = "Change",
              style = MaterialTheme.typography.labelMedium,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.primary,
            )
          }
        }

        OutlinedTextField(
          value = note,
          onValueChange = { note = it },
          label = { Text("Note • মন্তব্য") },
          placeholder = { Text("e.g. Weekly advance • সাপ্তাহিক অগ্রিম") },
          modifier = Modifier.fillMaxWidth().testTag("payment_note_input"),
        )

        errorText?.let { err ->
          Text(err, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          val target = selectedWorker
          val amt = amountText.toDoubleOrNull()
          when {
            target == null -> errorText = "Please select a worker"
            amt == null || amt <= 0.0 -> errorText = "Enter a valid amount greater than ₹0"
            else -> onSave(target.id, amt, selectedMode, selectedDateMillis, note)
          }
        },
        modifier = Modifier.testTag("payment_save_button"),
      ) {
        Text("Record Payment • সেভ করুন")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Cancel") }
    },
  )

  if (showDatePicker) {
    val initialUtcMillis =
      remember(selectedDateMillis) {
        val localCal = Calendar.getInstance().apply { timeInMillis = selectedDateMillis }
        Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
          clear()
          set(
            localCal.get(Calendar.YEAR),
            localCal.get(Calendar.MONTH),
            localCal.get(Calendar.DAY_OF_MONTH),
          )
        }.timeInMillis
      }
    val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialUtcMillis)

    DatePickerDialog(
      onDismissRequest = { showDatePicker = false },
      confirmButton = {
        TextButton(
          onClick = {
            datePickerState.selectedDateMillis?.let { utcMillis ->
              val utcCal =
                Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { timeInMillis = utcMillis }
              val localCal =
                Calendar.getInstance().apply {
                  timeInMillis = selectedDateMillis
                  set(Calendar.YEAR, utcCal.get(Calendar.YEAR))
                  set(Calendar.MONTH, utcCal.get(Calendar.MONTH))
                  set(Calendar.DAY_OF_MONTH, utcCal.get(Calendar.DAY_OF_MONTH))
                }
              selectedDateMillis = localCal.timeInMillis
              dateChoiceTag = "CUSTOM"
            }
            showDatePicker = false
          },
          modifier = Modifier.testTag("payment_date_picker_confirm"),
        ) {
          Text("OK • ঠিক আছে")
        }
      },
      dismissButton = {
        TextButton(onClick = { showDatePicker = false }) { Text("Cancel") }
      },
    ) {
      DatePicker(state = datePickerState)
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ManageControllersDialog(
  controllers: List<ControllerEntity>,
  activeControllerId: String,
  canManageControllers: Boolean,
  onDismiss: () -> Unit,
  onAddController:
    (
      name: String,
      mobile: String,
      pin: String,
      employeeId: String,
      role: String,
      photoUri: String?,
    ) -> Unit,
  onUpdateController:
    (
      id: String,
      name: String,
      mobile: String,
      pin: String,
      employeeId: String,
      role: String,
      photoUri: String?,
    ) -> Unit,
  onRemoveController: (id: String) -> Unit,
) {
  var editingController by remember { mutableStateOf<ControllerEntity?>(null) }
  var showAddForm by remember { mutableStateOf(false) }

  val suggestedControllerId =
    remember(controllers) {
      val maxNum =
        controllers
          .mapNotNull {
            Regex("^KH-C(\\d+)$", RegexOption.IGNORE_CASE).find(it.employeeId)?.groupValues?.getOrNull(1)?.toIntOrNull()
          }
          .maxOrNull() ?: controllers.size
      "KH-C${(maxNum + 1).coerceAtLeast(1).toString().padStart(3, '0')}"
    }

  var employeeId by remember { mutableStateOf("") }
  var name by remember { mutableStateOf("") }
  var mobile by remember { mutableStateOf("") }
  var pin by remember { mutableStateOf("") }
  var role by remember { mutableStateOf(ControllerRole.SITE_CONTROLLER) }
  var photoUri by remember { mutableStateOf<String?>(SampleDataSeed.PRESET_SUPERVISOR_1) }
  var formError by remember { mutableStateOf<String?>(null) }

  val canAddMore = controllers.size < ControllerRole.MAX_AUTHORIZED_CONTROLLERS

  Dialog(onDismissRequest = onDismiss) {
    Surface(
      shape = RoundedCornerShape(22.dp),
      color = MaterialTheme.colorScheme.surface,
      tonalElevation = 6.dp,
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(
        modifier = Modifier.fillMaxWidth().padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text =
                "Authorized Controllers (${controllers.size}/${ControllerRole.MAX_AUTHORIZED_CONTROLLERS})",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
            )
            Text(
              text =
                if (canManageControllers) {
                  "Max 5 controllers with role-based access • সর্বোচ্চ ৫ জন কন্ট্রোলার"
                } else {
                  "Only Primary Admin can add, edit, or change roles"
                },
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          if (canManageControllers && !showAddForm && editingController == null) {
            Button(
              onClick = {
                employeeId = suggestedControllerId
                name = ""
                mobile = ""
                pin = ""
                role = ControllerRole.SITE_CONTROLLER
                photoUri = SampleDataSeed.PRESET_SUPERVISOR_1
                formError = null
                showAddForm = true
              },
              enabled = canAddMore,
              shape = RoundedCornerShape(10.dp),
              modifier = Modifier.testTag("add_controller_open_button"),
            ) {
              Icon(Icons.Rounded.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(modifier = Modifier.width(4.dp))
              Text(if (canAddMore) "Add" else "5/5", fontSize = 13.sp)
            }
          }
        }

        if (canManageControllers && !canAddMore && !showAddForm && editingController == null) {
          Surface(
            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Text(
              text =
                "Maximum 5 authorized controllers active. Edit or remove an existing controller to add a new one.",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSecondaryContainer,
              modifier = Modifier.padding(10.dp),
            )
          }
        }

        if (canManageControllers && (showAddForm || editingController != null)) {
          Card(
            colors =
              CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
              ),
            shape = RoundedCornerShape(14.dp),
          ) {
            Column(
              modifier =
                Modifier.fillMaxWidth()
                  .heightIn(max = 420.dp)
                  .verticalScroll(rememberScrollState())
                  .padding(12.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Text(
                text =
                  if (editingController == null) "New Controller • নতুন কন্ট্রোলার"
                  else "Edit Controller • তথ্য সংশোধন",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
              )
              AvatarPickerSection(
                selectedPhotoUri = photoUri,
                isController = true,
                onPhotoSelected = { photoUri = it },
              )
              Text(
                text = "Access Role • অনুমোদিত ভূমিকা",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
              )
              FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                listOf(
                  ControllerRole.PRIMARY_ADMIN,
                  ControllerRole.SITE_CONTROLLER,
                  ControllerRole.VIEWER_AUDITOR,
                ).forEach { roleOption ->
                  FilterChip(
                    selected = role == roleOption,
                    onClick = { role = roleOption },
                    label = { Text(ControllerRole.shortBadge(roleOption), fontSize = 12.sp) },
                    modifier = Modifier.testTag("controller_role_${roleOption.lowercase()}"),
                  )
                }
              }
              OutlinedTextField(
                value = employeeId,
                onValueChange = { input ->
                  employeeId =
                    input.uppercase().filter { ch -> ch.isLetterOrDigit() || ch == '-' || ch == '_' }.take(16)
                  formError = null
                },
                label = { Text("Employee ID • এমপ্লয়ি আইডি") },
                placeholder = { Text("Auto (e.g. $suggestedControllerId)") },
                singleLine = true,
                textStyle =
                  MaterialTheme.typography.bodyLarge.copy(
                    fontFamily = KajMonoFont,
                    fontWeight = FontWeight.SemiBold,
                  ),
                modifier = Modifier.fillMaxWidth().testTag("controller_form_employee_id"),
              )
              OutlinedTextField(
                value = name,
                onValueChange = { name = it; formError = null },
                label = { Text("Name • নাম") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("controller_form_name"),
              )
              OutlinedTextField(
                value = mobile,
                onValueChange = {
                  mobile = it.filter { ch -> ch.isDigit() }.take(10)
                  formError = null
                },
                label = { Text("10-Digit Mobile • মোবাইল") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth().testTag("controller_form_mobile"),
              )
              OutlinedTextField(
                value = pin,
                onValueChange = {
                  pin = it.filter { ch -> ch.isDigit() }.take(4)
                  formError = null
                },
                label = { Text("4-Digit PIN (Local Fallback) • ৪ সংখ্যার পিন") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth().testTag("controller_form_pin"),
              )
              formError?.let {
                Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
              }
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
              ) {
                TextButton(
                  onClick = {
                    showAddForm = false
                    editingController = null
                  }
                ) {
                  Text("Cancel")
                }
                Spacer(modifier = Modifier.width(6.dp))
                Button(
                  onClick = {
                    when {
                      name.isBlank() -> formError = "Name is required"
                      mobile.length != 10 -> formError = "Mobile must be 10 digits"
                      pin.length != 4 -> formError = "PIN must be 4 digits"
                      else -> {
                        val edit = editingController
                        if (edit == null) {
                          onAddController(name, mobile, pin, employeeId.trim(), role, photoUri)
                        } else {
                          onUpdateController(
                            edit.id,
                            name,
                            mobile,
                            pin,
                            employeeId.trim(),
                            role,
                            photoUri,
                          )
                        }
                        showAddForm = false
                        editingController = null
                      }
                    }
                  },
                  modifier = Modifier.testTag("controller_form_save"),
                ) {
                  Text("Save")
                }
              }
            }
          }
        }

        HorizontalDivider()

        LazyColumn(
          modifier = Modifier.fillMaxWidth().heightIn(max = 280.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          items(controllers, key = { it.id }) { ctrl ->
            val isSelf = ctrl.id == activeControllerId
            Surface(
              shape = RoundedCornerShape(12.dp),
              color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                AvatarPhoto(
                  photoUri = ctrl.photoUri,
                  contentDescription = ctrl.name,
                  size = 42.dp,
                  isController = true,
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(
                  modifier = Modifier.weight(1f),
                  verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                  Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    if (ctrl.employeeId.isNotBlank()) {
                      Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(6.dp),
                      ) {
                        Text(
                          text = ctrl.employeeId,
                          fontFamily = KajMonoFont,
                          fontSize = 10.sp,
                          fontWeight = FontWeight.Bold,
                          color = MaterialTheme.colorScheme.onPrimaryContainer,
                          modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                      }
                    }
                    Surface(
                      color =
                        if (ControllerRole.normalize(ctrl.role) == ControllerRole.PRIMARY_ADMIN) {
                          MaterialTheme.colorScheme.tertiaryContainer
                        } else {
                          MaterialTheme.colorScheme.secondaryContainer
                        },
                      shape = RoundedCornerShape(6.dp),
                    ) {
                      Text(
                        text = ControllerRole.shortBadge(ctrl.role),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color =
                          if (ControllerRole.normalize(ctrl.role) == ControllerRole.PRIMARY_ADMIN) {
                            MaterialTheme.colorScheme.onTertiaryContainer
                          } else {
                            MaterialTheme.colorScheme.onSecondaryContainer
                          },
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                      )
                    }
                  }
                  Text(
                    text = if (isSelf) "${ctrl.name} (You)" else ctrl.name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                  )
                  Text(
                    text = "${ctrl.mobile} • PIN: ${ctrl.pin}",
                    fontFamily = KajMonoFont,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                if (canManageControllers) {
                  Row {
                    IconButton(
                      onClick = {
                        editingController = ctrl
                        showAddForm = false
                        employeeId = ctrl.employeeId.ifBlank { suggestedControllerId }
                        name = ctrl.name
                        mobile = ctrl.mobile
                        pin = ctrl.pin
                        role = ControllerRole.normalize(ctrl.role)
                        photoUri = ctrl.photoUri ?: SampleDataSeed.PRESET_SUPERVISOR_1
                        formError = null
                      },
                      modifier = Modifier.size(48.dp),
                    ) {
                      Icon(Icons.Rounded.Edit, contentDescription = "Edit controller")
                    }
                    if (!isSelf && controllers.size > 1) {
                      IconButton(
                        onClick = { onRemoveController(ctrl.id) },
                        modifier = Modifier.size(48.dp),
                      ) {
                        Icon(
                          Icons.Rounded.Delete,
                          contentDescription = "Remove controller",
                          tint = MaterialTheme.colorScheme.error,
                        )
                      }
                    }
                  }
                }
              }
            }
          }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
          TextButton(onClick = onDismiss) { Text("Close • বন্ধ করুন") }
        }
      }
    }
  }
}

@Composable
fun ResetClearDataDialog(
  onDismiss: () -> Unit,
  onRestoreSampleData: () -> Unit,
  onClearAllData: () -> Unit,
) {
  AlertDialog(
    onDismissRequest = onDismiss,
    icon = {
      Icon(
        Icons.Rounded.Warning,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.tertiary,
      )
    },
    title = { Text("Reset or Clear Data • ডেটা রিসেট", fontWeight = FontWeight.Bold) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
          text =
            "Choose whether to restore the realistic Indian sample dataset (including ₹12/hr & ₹15/hr shifts) or clear all workers, logs, and payments.",
          style = MaterialTheme.typography.bodySmall,
        )
        OutlinedButton(
          onClick = {
            onRestoreSampleData()
            onDismiss()
          },
          modifier = Modifier.fillMaxWidth().height(48.dp).testTag("restore_sample_data_button"),
          shape = RoundedCornerShape(12.dp),
        ) {
          Text("Restore Sample Data • ডেমো ডেটা ফিরিয়ে আনুন")
        }
        Button(
          onClick = {
            onClearAllData()
            onDismiss()
          },
          colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
          modifier = Modifier.fillMaxWidth().height(48.dp).testTag("clear_all_data_button"),
          shape = RoundedCornerShape(12.dp),
        ) {
          Text("Clear All Data • সব ডেটা মুছে ফেলুন")
        }
      }
    },
    confirmButton = {},
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Cancel") }
    },
  )
}
