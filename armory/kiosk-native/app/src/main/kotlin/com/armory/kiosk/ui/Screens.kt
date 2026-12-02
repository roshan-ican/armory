package com.armory.kiosk.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.armory.kiosk.R
import com.armory.kiosk.data.GunRequest
import com.armory.kiosk.data.Locker
import com.armory.kiosk.data.MaintLocker
import com.armory.kiosk.data.Slot
import com.armory.kiosk.face.ChallengeKind
import com.armory.kiosk.face.ScanState
import java.util.Calendar

private fun titleOf(step: Step): String = when (step) {
    Step.FACE -> tr("Face verification", "التحقق من الوجه")
    Step.WELCOME -> tr("Welcome", "مرحباً")
    Step.MAINTENANCE, Step.MAINT_HOME -> tr("Maintenance", "الصيانة")
    Step.CATALOG -> tr("Choose a locker", "اختر خزانة")
    Step.GUNS -> tr("Choose guns", "اختر الأسلحة")
    Step.REVIEW -> tr("Review", "المراجعة")
    Step.WAITING -> tr("Approval", "الموافقة")
    Step.OPEN -> tr("Locker access", "فتح الخزانة")
    Step.WRONG -> tr("Wrong slot", "خانة خاطئة")
    Step.COLLECTED -> tr("Collected", "تم الاستلام")
    Step.DECLINED -> tr("Declined", "مرفوض")
    Step.RETURNED -> tr("Confirm", "التأكيد")
    Step.CLOSED -> tr("Complete", "مكتمل")
    Step.ENROLL_NAME -> tr("Your details", "بياناتك")
    Step.ENROLL_FACE -> tr("Face capture", "التقاط الوجه")
    Step.ENROLL_PENDING -> tr("Request sent", "تم إرسال الطلب")
    Step.ENTERED -> tr("Self entry", "دخول ذاتي")
}

@Composable
fun KioskApp(model: KioskViewModel, cameraGranted: Boolean) {
    val state by model.state.collectAsStateWithLifecycle()
    ArmoryTheme {
        val direction = if (Language.arabic) LayoutDirection.Rtl else LayoutDirection.Ltr
        CompositionLocalProvider(LocalLayoutDirection provides direction) {
        Column(Modifier.fillMaxSize().background(Palette.Bg)) {
            TopBar(titleOf(state.step), state.person?.name, state.connected)
            AnimatedContent(
                targetState = state.step,
                modifier = Modifier.weight(1f).fillMaxWidth(),
                transitionSpec = {
                    val dir = if (state.forward) 1 else -1
                    (slideInHorizontally { it / 8 * dir } + fadeIn()) togetherWith (slideOutHorizontally { -it / 8 * dir } + fadeOut())
                },
                label = "step",
            ) { step ->
                Box(Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 12.dp), contentAlignment = Alignment.Center) {
                    when (step) {
                        Step.FACE -> FaceStep(model, state, cameraGranted)
                        Step.WELCOME -> WelcomeStep(model, state)
                        Step.MAINT_HOME -> MaintHomeStep(model, state)
                        Step.MAINTENANCE -> MaintenanceStep(model, state)
                        Step.CATALOG -> CatalogStep(model, state)
                        Step.GUNS -> GunsStep(model, state)
                        Step.REVIEW -> ReviewStep(model, state)
                        Step.WAITING -> WaitingStep(model, state)
                        Step.OPEN, Step.WRONG -> OpenStep(model, state, step == Step.WRONG)
                        Step.COLLECTED -> CollectedStep(model, state)
                        Step.DECLINED -> Simple("×", Palette.Red, tr("NOT APPROVED", "لم تتم الموافقة"), tr("Request declined", "تم رفض الطلب"), tr("Ask an administrator if you need help.", "اسأل المسؤول إذا كنت بحاجة إلى مساعدة."), tr("Start over", "البدء من جديد"), model::beginFace)
                        Step.RETURNED -> ConfirmStep(model, state)
                        Step.CLOSED -> Simple("✓", Palette.Green, tr("COMPLETE", "مكتمل"), tr("All good", "كل شيء على ما يرام"), tr("Everything is back in place. Please close the locker door as you leave.", "كل شيء في مكانه. يرجى إغلاق باب الخزانة عند المغادرة."), tr("Done", "تم"), model::beginFace)
                        Step.ENROLL_NAME -> EnrollNameStep(model, state)
                        Step.ENROLL_FACE -> EnrollFaceStep(model, state, cameraGranted)
                        Step.ENTERED -> Simple("✓", Palette.Green, tr("SELF ENTRY", "دخول ذاتي"), tr("Door open", "الباب مفتوح"), tr("Go ahead. The lockers stay locked.", "تفضل بالدخول. الخزائن تبقى مغلقة."), tr("Done", "تم"), model::beginFace)
                        Step.ENROLL_PENDING -> Simple("✓", Palette.Green, tr("SUBMITTED", "تم الإرسال"), tr("Request sent", "تم إرسال الطلب"), tr("An admin must approve your enrollment before your face can be used.", "يجب أن يوافق المسؤول على تسجيلك قبل استخدام وجهك."), tr("Return to face scan", "العودة إلى مسح الوجه"), model::beginFace)
                    }
                }
            }
            if (state.step == Step.GUNS) GunsBar(model, state) else Footer(titleOf(state.step))
        }
        }
    }
}

@Composable
private fun TopBar(context: String, name: String?, connected: Boolean) {
    Row(
        Modifier.fillMaxWidth().height(60.dp).padding(horizontal = 32.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Image(painterResource(R.drawable.logo_mark), contentDescription = "Armory", modifier = Modifier.height(30.dp))
            Text("Armory", color = Palette.Text, fontWeight = FontWeight.SemiBold, fontSize = 17.sp)
            if (!connected) Text(tr("Offline", "غير متصل"), color = Palette.Yellow, fontSize = 12.sp)
        }
        Text(context, color = Palette.Muted, fontSize = 13.sp)
        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                if (name != null) Text(name, color = Palette.Sub, fontSize = 14.sp)
                LanguageToggle()
                ThemeToggle()
            }
        }
    }
}

@Composable
private fun Footer(step: String) {
    Row(Modifier.fillMaxWidth().height(34.dp), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
        Text(tr("Secure local system", "نظام محلي آمن"), color = Palette.Dim, fontSize = 12.sp)
        Box(Modifier.padding(horizontal = 10.dp).size(4.dp).clip(CircleShape).background(Palette.Dim))
        Text(step, color = Palette.Dim, fontSize = 12.sp)
    }
}

@Composable
private fun Screen(content: @Composable () -> Unit) {
    BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            Modifier.widthIn(max = 720.dp).fillMaxWidth().heightIn(min = maxHeight).verticalScroll(rememberScrollState()).padding(vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp, Alignment.CenterVertically),
        ) { content() }
    }
}

@Composable
private fun ErrorLine(text: String) {
    if (text.isNotEmpty()) {
        Text(
            text, color = Palette.DangerText, textAlign = TextAlign.Center,
            modifier = Modifier.clip(RoundedCornerShape(14.dp)).background(Color(0x1FFF453A)).padding(horizontal = 16.dp, vertical = 12.dp),
        )
    }
}

@Composable
private fun CameraBox(model: KioskViewModel, granted: Boolean, heightDp: Int, missing: String = tr("Allow camera access to continue.", "اسمح بالوصول إلى الكاميرا للمتابعة.")) {
    Box(
        Modifier.height(heightDp.dp).aspectRatio(3f / 4f).clip(RoundedCornerShape(34.dp)).background(Color(0xFF1C1C1E)),
        contentAlignment = Alignment.Center,
    ) {
        if (granted) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                FaceCamera(Modifier.fillMaxSize(), model::onObservation)
            }
            Box(
                Modifier.fillMaxSize().padding(horizontal = 40.dp, vertical = 36.dp)
                    .border(2.dp, Color(0xE0FFFFFF), RoundedCornerShape(50)),
            )
        } else {
            Text(missing, color = Palette.Muted, textAlign = TextAlign.Center, modifier = Modifier.padding(24.dp))
        }
    }
}

private fun scanMessage(scan: ScanState, notice: String, modelMissing: Boolean): String {
    if (modelMissing) return tr("The face model is missing from this build.", "نموذج الوجه غير موجود في هذا الإصدار.")
    if (notice.isNotEmpty()) return line(notice)
    return when (scan) {
        ScanState.Starting -> tr("Preparing the camera…", "جارٍ تجهيز الكاميرا…")
        ScanState.NoFace -> tr("Look at the camera.", "انظر إلى الكاميرا.")
        ScanState.ManyFaces -> tr("Only one person at a time, please.", "شخص واحد فقط في كل مرة، من فضلك.")
        is ScanState.Adjust -> line(scan.hint)
        is ScanState.Prompt -> when {
            scan.name.isEmpty() -> line(scan.kind.prompt)
            Language.arabic -> "${scan.name.substringBefore(' ')}، ${line(scan.kind.prompt)}"
            else -> "${scan.name.substringBefore(' ')}, ${scan.kind.prompt.replaceFirstChar { it.lowercase() }}"
        }
        ScanState.Checking -> tr("Checking…", "جارٍ التحقق…")
        is ScanState.Guide -> "${line(scan.prompt)} (${scan.done + 1} ${tr("of", "من")} ${scan.total})"
        is ScanState.Captured -> tr("Captured ${scan.done} of ${scan.total}", "تم التقاط ${scan.done} من ${scan.total}")
    }
}

@Composable
private fun FaceStep(model: KioskViewModel, state: UiState, granted: Boolean) {
    Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(48.dp, Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically) {
        CameraBox(model, granted && !state.modelMissing, 420, if (granted) tr("Camera paused: no face model installed.", "الكاميرا متوقفة: لا يوجد نموذج وجه مثبت.") else tr("Allow camera access to continue.", "اسمح بالوصول إلى الكاميرا للمتابعة."))
        Column(Modifier.width(420.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(20.dp)) {
            Copy(tr("IDENTITY CHECK", "التحقق من الهوية"), tr("Look at the camera", "انظر إلى الكاميرا"), "")
            val prompt = state.scan is ScanState.Prompt
            Text(
                scanMessage(state.scan, state.notice, state.modelMissing),
                color = if (prompt) Palette.Text else Palette.Muted,
                fontSize = if (prompt) 24.sp else 18.sp,
                fontWeight = if (prompt) FontWeight.SemiBold else FontWeight.Normal,
                textAlign = TextAlign.Center,
            )
            SecondaryButton(tr("Enroll yourself", "سجّل نفسك"), model::startEnrollment)
        }
    }
}

@Composable
private fun WelcomeStep(model: KioskViewModel, state: UiState) {
    val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
    val local = if (hour < 12) "morning" else if (hour < 18) "afternoon" else "evening"
    val greeting = if (Language.arabic) {
        state.person?.greetingAr.orEmpty().ifEmpty { if (hour < 12) "صباح الخير" else if (hour < 16) "مساء الخير" else "طاب مساؤك" }
    } else {
        state.person?.greeting.orEmpty().ifEmpty { "Good $local" }
    }
    Screen {
        Symbol("✓", Palette.Green)
        Copy(tr("VERIFIED", "تم التحقق"), "$greeting${tr(", ", "، ")}${state.person?.name?.substringBefore(' ').orEmpty()}", tr("What are you here for?", "ما سبب زيارتك؟"))
        PrimaryButton(tr("Take a gun  →", "أخذ سلاح  ←"), enabled = !state.busy, onClick = { model.loadCatalog() })
        SecondaryButton(
            when (state.person?.maintenanceStatus) {
                "requested" -> tr("Maintenance · waiting for approval", "الصيانة · بانتظار الموافقة")
                "assigned", "active" -> tr("Maintenance · approved", "الصيانة · تمت الموافقة")
                else -> tr("Maintenance", "الصيانة")
            },
        ) { if (!state.busy) model.chooseMaintenance() }
        QuietButton(tr("‹ Not you? Back to face scan", "› لست أنت؟ العودة إلى مسح الوجه"), onClick = model::beginFace)
        ErrorLine(state.error)
    }
}

private fun readingTone(reading: Int): Color = when (reading) {
    1 -> Palette.Green
    0 -> Palette.Red
    2 -> Palette.Yellow
    else -> Palette.Grey
}

@Composable
private fun Chip(text: String, enabled: Boolean = true, onClick: () -> Unit) {
    Box(
        Modifier.clip(RoundedCornerShape(50)).background(Palette.Fill).clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 10.dp),
    ) { Text(text, color = if (enabled) Palette.Text else Palette.Dim, fontSize = 15.sp, fontWeight = FontWeight.SemiBold) }
}

@Composable
private fun MaintHomeStep(model: KioskViewModel, state: UiState) {
    val job = state.maint?.job
    Screen {
        when (job?.status) {
            null -> {
                Symbol("⚙", Palette.Yellow)
                Copy(
                    tr("MAINTENANCE", "الصيانة"), tr("Request maintenance", "طلب صيانة"),
                    tr("An admin approves it, then the door and the lockers open for you. While you work, nobody else can request a gun.", "يوافق المسؤول على الطلب، ثم يُفتح الباب والخزائن لك. أثناء عملك، لا يمكن لأي شخص آخر طلب سلاح."),
                )
                PrimaryButton(if (state.busy) tr("Sending…", "جارٍ الإرسال…") else tr("Request maintenance", "طلب صيانة"), enabled = !state.busy, onClick = { model.requestMaintenance() })
            }
            "requested" -> {
                Box(Modifier.size(104.dp).clip(CircleShape).background(Color(0x1A0A84FF)), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = Palette.Blue, strokeWidth = 4.dp, modifier = Modifier.size(58.dp))
                }
                Copy(tr("REQUEST SENT", "تم إرسال الطلب"), tr("Waiting for approval", "بانتظار الموافقة"), tr("An admin has been notified. Keep this screen open or come back later.", "تم إبلاغ المسؤول. أبقِ هذه الشاشة مفتوحة أو عد لاحقاً."))
            }
            else -> {
                Symbol("✓", Palette.Green)
                Copy(tr("APPROVED", "تمت الموافقة"), tr("You are cleared", "تم السماح لك"), tr("Tap below and the door and the lockers will open for your work.", "اضغط أدناه وسيُفتح الباب والخزائن لعملك."))
                PrimaryButton(tr("Open the door", "افتح الباب"), enabled = !state.busy, onClick = { model.startMaintenance() })
            }
        }
        QuietButton(tr("‹ Back", "› رجوع")) { model.back(Step.WELCOME) }
        ErrorLine(state.error)
    }
}

@Composable
private fun MaintenanceStep(model: KioskViewModel, state: UiState) {
    val lockers = state.maint?.lockers.orEmpty()
    Screen {
        Symbol("⚙", Palette.Yellow)
        Copy(
            tr("MAINTENANCE", "الصيانة"), tr("Maintenance work", "أعمال الصيانة"),
            tr("The door is open and the lockers have been unlocked. Tap Unlock if a locker locks again. Do your work, update the sensor count if it changed, then tap Finished.", "الباب مفتوح والخزائن غير مقفلة. اضغط فتح إذا أُقفلت خزانة مرة أخرى. قم بعملك، وحدّث عدد الحساسات إذا تغيّر، ثم اضغط انتهيت."),
        )
        lockers.forEach { locker ->
            Card(Modifier.width(520.dp)) {
                Row(Modifier.padding(18.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(locker.name, color = Palette.Text, fontWeight = FontWeight.SemiBold, fontSize = 17.sp)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            locker.slots.forEach { Box(Modifier.size(14.dp).clip(CircleShape).background(if (it.disabled) Palette.Grey else readingTone(it.reading))) }
                        }
                    }
                    Chip(tr("Unlock", "فتح")) { model.unlockLocker(locker.id) }
                    Chip("−", enabled = locker.capacity > 1 && !state.busy) { model.changeCapacity(locker.id, locker.capacity - 1) }
                    Text("${locker.capacity}", color = Palette.Text, fontWeight = FontWeight.Bold, fontSize = 22.sp)
                    Chip("+", enabled = locker.capacity < 5 && !state.busy) { model.changeCapacity(locker.id, locker.capacity + 1) }
                }
            }
        }
        PrimaryButton(tr("Finished", "انتهيت"), enabled = !state.busy, onClick = { model.finishMaintenance() })
        ErrorLine(state.error)
    }
}

fun toneOf(locker: Locker, slot: Slot): Color = when {
    slot.disabled -> Palette.Grey
    !locker.online || slot.reading == 2 -> Palette.Yellow
    slot.reading == 1 -> Palette.Green
    slot.reading == 0 -> Palette.Red
    else -> Palette.Grey
}

private fun slotLabel(locker: Locker, slot: Slot): String = when {
    slot.available -> tr("Available", "متاح")
    slot.takenBy.isNotEmpty() -> tr("Taken by ${slot.takenBy}", "أخذه ${slot.takenBy}")
    !locker.online || slot.reading == 2 -> tr("Sensor not there", "الحساس غير موجود")
    slot.reading == 0 -> tr("Missing", "مفقود")
    else -> tr("No data yet", "لا توجد بيانات بعد")
}

@Composable
private fun CatalogStep(model: KioskViewModel, state: UiState) {
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterVertically)) {
        Copy(tr("STEP 1 OF 3", "الخطوة 1 من 3"), tr("Choose a locker", "اختر خزانة"), "")
        LazyRow(
            Modifier.weight(1f, fill = false),
            horizontalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterHorizontally),
            contentPadding = PaddingValues(horizontal = 4.dp),
        ) {
            items(state.catalog, key = { it.id }) { locker ->
                Card(Modifier.width(400.dp), onClick = if (locker.available > 0) ({ model.chooseLocker(locker) }) else null) {
                    Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Column(Modifier.weight(1f)) {
                                Text(locker.name, color = Palette.Text, fontWeight = FontWeight.SemiBold, fontSize = 17.sp)
                                Text(locker.location.ifEmpty { kindWord(locker.kind) }, color = Palette.Muted, fontSize = 13.sp)
                            }
                            StatePill(locker.online)
                            Text(
                                if (locker.available > 0) tr("${locker.available} available", "${locker.available} متاح") else tr("Guns not available", "لا توجد أسلحة متاحة"),
                                color = if (locker.available > 0) Palette.Green else Palette.Dim, fontSize = 13.sp,
                            )
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally), verticalAlignment = Alignment.Top) {
                            locker.slots.forEach { slot ->
                                Column(Modifier.width(64.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    GunIcon(locker.kind, toneOf(locker, slot), if (locker.kind == "pistol") 76 else 140)
                                    Text("${slot.no}", color = Palette.Muted, fontSize = 11.sp)
                                    if (slot.takenBy.isNotEmpty()) {
                                        Text(tr("Taken by ${slot.takenBy}", "أخذه ${slot.takenBy}"), color = Palette.DangerText, fontSize = 11.sp, maxLines = 2, textAlign = TextAlign.Center)
                                    } else if (slot.requestedBy.isNotEmpty()) {
                                        Text(tr("Requested by ${slot.requestedBy}", "طلبه ${slot.requestedBy}"), color = Palette.Green, fontSize = 11.sp, maxLines = 2, textAlign = TextAlign.Center)
                                    }                                }
                            }
                        }
                        Legend(locker)
                    }
                }
            }
        }
        QuietButton(tr("Cancel", "إلغاء"), onClick = model::beginFace)
        ErrorLine(state.error)
    }
}

@Composable
private fun StatePill(online: Boolean) {
    val tone = if (online) Palette.Green else Palette.Yellow
    Row(
        Modifier.clip(RoundedCornerShape(50)).background(tone.copy(alpha = 0.12f)).padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(Modifier.size(6.dp).clip(CircleShape).background(tone))
        Text(if (online) tr("Detecting", "يستشعر") else tr("Not detecting", "لا يستشعر"), color = tone, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun Legend(locker: Locker) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterHorizontally)) {
        if (locker.online) {
            LegendItem(Palette.Green, tr("Present", "موجود"))
            LegendItem(Palette.Red, tr("Missing", "مفقود"))
            LegendItem(Palette.Yellow, tr("Sensor not there", "الحساس غير موجود"))
            if (locker.slots.any { it.disabled }) LegendItem(Palette.Grey, tr("Disabled", "معطّل"))
            if (locker.slots.any { it.reading < 0 && !it.disabled }) LegendItem(Palette.Grey, tr("No data yet", "لا توجد بيانات بعد"))
        } else {
            LegendItem(Palette.Yellow, tr("No sensor data is being received", "لا يتم استقبال بيانات من الحساسات"))
        }
    }
}

@Composable
private fun LegendItem(color: Color, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(Modifier.size(8.dp).clip(CircleShape).background(color))
        Text(text, color = Palette.Muted, fontSize = 12.sp)
    }
}

@Composable
private fun GunsStep(model: KioskViewModel, state: UiState) {
    val locker = state.selected
    Screen {
        Row(Modifier.fillMaxWidth()) { QuietButton(tr("‹ Back", "› رجوع")) { model.back(Step.CATALOG) } }
        Copy(tr("STEP 2 OF 3", "الخطوة 2 من 3"), tr("Choose your ${kindWord(locker?.kind.orEmpty(), true)}", "اختر ${kindWord(locker?.kind.orEmpty(), true)}"), tr("Tap each gun you need from ${locker?.name.orEmpty()}. You can pick more than one.", "اضغط على كل سلاح تحتاجه من ${locker?.name.orEmpty()}. يمكنك اختيار أكثر من واحد."))
        var showDisabled by remember { mutableStateOf(false) }
        if (locker != null) {
            GunRack(
                locker, Modifier.width(680.dp), picked = state.picked,
                onToggle = { showDisabled = false; model.togglePick(it) },
                onDisabled = { showDisabled = true },
                iconHeight = if (locker.kind == "pistol") 84 else 130, panelHeight = 300,
            )
        }
        if (showDisabled) Text(tr("Disabled", "معطّل"), color = Palette.Muted, fontSize = 14.sp, textAlign = TextAlign.Center)
    }
}

@Composable
private fun GunsBar(model: KioskViewModel, state: UiState) {
    val n = state.picked.size
    val availableCount = state.selected?.slots?.count { it.available } ?: 0
    Row(
        Modifier.fillMaxWidth().background(Palette.Bg).padding(horizontal = 32.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (availableCount > 1) QuietButton(tr("Select all available", "اختر كل المتاح"), onClick = model::pickAll)
        PrimaryButton(
            when {
                n > 1 -> tr("Continue with $n guns  →", "متابعة مع $n أسلحة  ←")
                n == 1 -> tr("Continue with 1 gun  →", "متابعة مع سلاح واحد  ←")
                else -> tr("Select a gun to continue", "اختر سلاحاً للمتابعة")
            },
            enabled = n > 0,
            onClick = { model.next(Step.REVIEW) },
        )
    }
}

@Composable
private fun SummaryRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 18.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, color = Palette.Muted)
        Text(value, color = Palette.Text, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun ReviewStep(model: KioskViewModel, state: UiState) {
    val locker = state.selected
    Screen {
        Row(Modifier.fillMaxWidth()) { QuietButton(tr("‹ Back", "› رجوع")) { model.back(Step.GUNS) } }
        Copy(tr("STEP 3 OF 3", "الخطوة 3 من 3"), tr("Review your request", "راجع طلبك"), tr("Nothing opens until an admin approves it.", "لن يُفتح شيء حتى يوافق المسؤول."))
        Card(Modifier.width(520.dp)) {
            Column(Modifier.padding(horizontal = 22.dp)) {
                SummaryRow(tr("Locker", "الخزانة"), locker?.name.orEmpty())
                SummaryRow(tr("Type", "النوع"), kindWord(locker?.kind.orEmpty()).replaceFirstChar { it.uppercase() })
                SummaryRow(if (state.picked.size > 1) tr("Guns", "الأسلحة") else tr("Gun", "السلاح"), state.picked.joinToString(tr(", ", "، ")))
            }
        }
        OutlinedTextField(
            value = state.reason,
            onValueChange = model::setReason,
            label = { Text(tr("Reason (optional)", "السبب (اختياري)")) },
            placeholder = { Text(tr("e.g. Range practice", "مثال: تدريب في الميدان")) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            colors = fieldColors(),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.width(520.dp),
        )
        PrimaryButton(if (state.busy) tr("Sending…", "جارٍ الإرسال…") else tr("Send request", "إرسال الطلب"), enabled = !state.busy, onClick = { model.sendRequest() })
        ErrorLine(state.error)
    }
}

@Composable
private fun fieldColors() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = Palette.Text,
    unfocusedTextColor = Palette.Text,
    focusedBorderColor = Palette.Blue,
    unfocusedBorderColor = Palette.FieldLine,
    focusedLabelColor = Palette.BlueSoft,
    unfocusedLabelColor = Palette.Muted,
    cursorColor = Palette.Blue,
    focusedContainerColor = Palette.Fill,
    unfocusedContainerColor = Palette.Fill,
)

private fun listNos(nos: List<Int>): String = when {
    nos.size < 2 -> nos.firstOrNull()?.toString().orEmpty()
    else -> nos.dropLast(1).joinToString(tr(", ", "، ")) + tr(" and ", " و ") + nos.last()
}

@Composable
private fun WaitingStep(model: KioskViewModel, state: UiState) {
    val r = state.request
    val nos = r?.chosenNos().orEmpty()
    Screen {
        Box(Modifier.size(104.dp).clip(CircleShape).background(Color(0x1A0A84FF)), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = Palette.Blue, strokeWidth = 4.dp, modifier = Modifier.size(58.dp))
        }
        Copy(tr("REQUEST SENT", "تم إرسال الطلب"), tr("Waiting for approval", "بانتظار الموافقة"), tr("An admin has been notified. Keep this screen open.", "تم إبلاغ المسؤول. أبقِ هذه الشاشة مفتوحة."))
        Row(
            Modifier.width(320.dp).clip(RoundedCornerShape(16.dp)).background(Palette.Surface).padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(state.selected?.name ?: r?.lockerName.orEmpty(), color = Palette.Text, fontWeight = FontWeight.SemiBold)
            Text(if (nos.isNotEmpty()) "${if (nos.size > 1) tr("Guns", "الأسلحة") else tr("Gun", "السلاح")} ${nos.joinToString(tr(", ", "، "))}" else r?.kind.orEmpty(), color = Palette.Muted)
        }
        QuietButton(tr("Cancel request", "إلغاء الطلب"), danger = true) { model.cancelRequest() }
    }
}

@Composable
private fun OpenStep(model: KioskViewModel, state: UiState, wrong: Boolean) {
    val r = state.request
    val remaining = r?.chosenNos("chosen").orEmpty()
    val body = when {
        wrong && remaining.isEmpty() -> tr(
            "Do not take more than you requested. Put gun ${r?.wrong?.joinToString(", ").orEmpty()} back.",
            "لا تأخذ أكثر مما طلبت. أعد السلاح ${r?.wrong?.joinToString("، ").orEmpty()}.",
        )
        wrong -> tr(
            "Return gun ${r?.wrong?.joinToString(", ").orEmpty()}, then use the highlighted ${if (remaining.size > 1) "slots" else "slot"}.",
            "أعد السلاح ${r?.wrong?.joinToString("، ").orEmpty()}، ثم استخدم ${if (remaining.size > 1) "الخانات المحددة" else "الخانة المحددة"}.",
        )
        r?.chosenNos("collected")?.isNotEmpty() == true -> tr("Now take gun ${listNos(remaining)}.", "الآن خذ السلاح ${listNos(remaining)}.")
        else -> {
            val all = r?.chosenNos().orEmpty()
            if (all.size > 1) {
                tr("Take guns ${listNos(all)}.", "خذ الأسلحة ${listNos(all)}.")
            } else {
                tr("Take the ${r?.kind.orEmpty()} from slot ${r?.slotNo ?: 0}.", "خذ ${kindWord(r?.kind.orEmpty())} من الخانة ${r?.slotNo ?: 0}.")
            }
        }
    }
    Screen {
        Symbol(if (wrong) "!" else "↗", if (wrong) Palette.Red else Palette.Blue)
        Copy(if (wrong) tr("WRONG SLOT", "خانة خاطئة") else tr("APPROVED", "تمت الموافقة"), if (wrong) tr("Put it back", "أعده إلى مكانه") else tr("${r?.lockerName.orEmpty()} is opening", "جارٍ فتح ${r?.lockerName.orEmpty()}"), body)
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            r?.slots?.forEach { slot ->
                val target = slot.no in remaining
                val done = slot.no in r.chosenNos("collected")
                val bad = slot.no in r.wrong
                val line = when {
                    bad -> Palette.Red
                    done -> Palette.Green
                    target -> Palette.Blue
                    else -> Palette.Ghost
                }
                Box(
                    Modifier.size(64.dp, 92.dp).clip(RoundedCornerShape(15.dp)).background(line.copy(alpha = if (line == Palette.Ghost) 1f else 0.18f))
                        .border(2.dp, line, RoundedCornerShape(15.dp)),
                    contentAlignment = Alignment.BottomCenter,
                ) { Text("${slot.no}", color = Palette.Text, fontWeight = FontWeight.Bold, modifier = Modifier.padding(10.dp)) }
            }
        }
        PrimaryButton(
            if (state.busy) tr("Please wait…", "يرجى الانتظار…") else if (wrong) tr("Put it back", "أعده إلى مكانه") else tr("Open locker", "افتح الخزانة"),
            enabled = !state.busy,
            onClick = { model.openForReturn() },
        )
        if (!wrong) QuietButton(tr("Done", "تم")) { model.beginFace() }
        ErrorLine(state.error)
    }
}

@Composable
private fun CollectedStep(model: KioskViewModel, state: UiState) {
    val r: GunRequest? = state.request
    val nos = r?.chosenNos().orEmpty()
    val back = r?.chosenNos("returned").orEmpty()
    val locker = r?.lockerName.orEmpty()
    val plural = nos.size > 1
    val gunWord = if (plural) tr("guns", "الأسلحة") else tr("gun", "السلاح")
    if (r?.returnState == "pending") {
        Screen {
            Box(Modifier.size(104.dp).clip(CircleShape).background(Color(0x1A0A84FF)), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = Palette.Blue, strokeWidth = 4.dp, modifier = Modifier.size(58.dp))
            }
            Copy(tr("RETURN REQUEST SENT", "تم إرسال طلب الإرجاع"), tr("Waiting for admin approval", "بانتظار موافقة المسؤول"), tr("An admin has been notified. Keep this screen open.", "تم إبلاغ المسؤول. أبقِ هذه الشاشة مفتوحة."))
            QuietButton(tr("Done", "تم")) { model.beginFace() }
        }
        return
    }
    val approved = r?.returnState == "approved"
    val declined = r?.returnState == "declined"
    val action = when {
        state.busy -> tr("Please wait…", "يرجى الانتظار…")
        approved -> tr("Open $locker again", "افتح $locker مرة أخرى")
        declined -> tr("Ask again", "اطلب مرة أخرى")
        else -> tr("Return the $gunWord", "أعد $gunWord")
    }
    if (plural && back.isNotEmpty()) {
        val left = nos - back.toSet()
        Screen {
            Symbol("↩", Palette.Yellow)
            Copy(
                tr("RETURNING", "جارٍ الإرجاع"), tr("${back.size} of ${nos.size} guns returned", "تم إرجاع ${back.size} من ${nos.size} أسلحة"),
                tr(
                    "Still to return to $locker: slot${if (left.size > 1) "s" else ""} ${listNos(left)}.",
                    "متبقٍ للإرجاع إلى $locker: ${if (left.size > 1) "الخانات" else "الخانة"} ${listNos(left)}.",
                ),
            )
            PrimaryButton(action, enabled = !state.busy, onClick = { model.openForReturn() })
            QuietButton(tr("Done", "تم")) { model.beginFace() }
            ErrorLine(state.error)
        }
        return
    }
    val body = when {
        approved -> tr(
            "Approved. $locker is open. Return the $gunWord to slot${if (plural) "s" else ""} ${if (plural) listNos(nos) else (r?.slotNo ?: 0).toString()}.",
            "تمت الموافقة. $locker مفتوحة. أعد $gunWord إلى ${if (plural) "الخانات" else "الخانة"} ${if (plural) listNos(nos) else (r?.slotNo ?: 0).toString()}.",
        )
        declined -> tr("The admin did not approve the return. Please speak to the admin.", "لم يوافق المسؤول على الإرجاع. يرجى التحدث إلى المسؤول.")
        plural -> tr("You still have these guns out. Return them to $locker, slots ${listNos(nos)}.", "لا تزال هذه الأسلحة معك. أعدها إلى $locker، الخانات ${listNos(nos)}.")
        else -> tr("You still have a gun out. Return it to $locker, slot ${r?.slotNo ?: 0}.", "لا يزال معك سلاح. أعده إلى $locker، الخانة ${r?.slotNo ?: 0}.")
    }
    Screen {
        Symbol(if (declined) "!" else "✓", if (declined) Palette.Red else Palette.Green)
        Copy(tr("COLLECTED", "تم الاستلام"), if (plural) tr("Guns still out", "أسلحة لم تُعد بعد") else tr("Gun still out", "سلاح لم يُعد بعد"), body)
        PrimaryButton(action, enabled = !state.busy, onClick = { model.openForReturn() })
        QuietButton(tr("Done", "تم")) { model.beginFace() }
        ErrorLine(state.error)
    }
}

@Composable
private fun ConfirmStep(model: KioskViewModel, state: UiState) {
    val failed = state.problems.isNotEmpty()
    Screen {
        if (failed) {
            Symbol("!", Palette.Red)
            Copy(tr("CHECK FAILED", "فشل التحقق"), tr("Something isn't right", "هناك خطأ ما"), state.problems.joinToString("\n"))
        } else {
            Symbol("✓", Palette.Green)
            Copy(tr("ALL RETURNED", "تم إرجاع الكل"), tr("Is your collection done?", "هل انتهيت؟"), tr("We will check that every gun and locker is as it should be.", "سنتحقق من أن كل سلاح وخزانة في مكانهما الصحيح."))
        }
        PrimaryButton(
            when {
                state.busy -> tr("Checking…", "جارٍ التحقق…")
                failed -> tr("Check again", "تحقق مرة أخرى")
                else -> tr("Yes, I'm done", "نعم، انتهيت")
            },
            enabled = !state.busy,
            onClick = { model.confirmClose() },
        )
        QuietButton(tr("Not yet", "ليس بعد"), onClick = model::beginFace)
        ErrorLine(state.error)
    }
}

@Composable
private fun Simple(glyph: String, tone: Color, eyebrow: String, title: String, body: String, action: String, onClick: () -> Unit) {
    Screen {
        Symbol(glyph, tone)
        Copy(eyebrow, title, body)
        PrimaryButton(action, onClick = onClick)
    }
}

@Composable
private fun EnrollNameStep(model: KioskViewModel, state: UiState) {
    Screen {
        Row(Modifier.fillMaxWidth()) { QuietButton(tr("‹ Cancel", "› إلغاء"), onClick = model::beginFace) }
        Copy(tr("ENROLLMENT · STEP 1 OF 2", "التسجيل · الخطوة 1 من 2"), tr("Tell us who you are", "أخبرنا من أنت"), tr("An admin will verify these details before activating your face.", "سيتحقق المسؤول من هذه البيانات قبل تفعيل وجهك."))
        OutlinedTextField(
            value = state.enrollName, onValueChange = model::setEnrollName, label = { Text(tr("Full name", "الاسم الكامل")) },
            singleLine = true, colors = fieldColors(), shape = RoundedCornerShape(16.dp), modifier = Modifier.width(520.dp),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
        )
        PrimaryButton(tr("Continue  →", "متابعة  ←"), enabled = state.enrollName.isNotBlank(), onClick = model::prepareEnrollCamera)
    }
}

@Composable
private fun EnrollFaceStep(model: KioskViewModel, state: UiState, granted: Boolean) {
    Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(48.dp, Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically) {
        CameraBox(model, granted && !state.modelMissing, 380, if (granted) tr("Camera paused: no face model installed.", "الكاميرا متوقفة: لا يوجد نموذج وجه مثبت.") else tr("Allow camera access to continue.", "اسمح بالوصول إلى الكاميرا للمتابعة."))
        Column(Modifier.width(420.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(18.dp)) {
            Row(Modifier.fillMaxWidth()) { QuietButton(tr("‹ Back", "› رجوع")) { model.back(Step.ENROLL_NAME) } }
            Copy(tr("ENROLLMENT · STEP 2 OF 2", "التسجيل · الخطوة 2 من 2"), tr("Capture your face", "التقط صورة وجهك"), "")
            Text(
                if (state.busy) tr("Sending…", "جارٍ الإرسال…") else scanMessage(state.scan, "", state.modelMissing),
                color = Palette.Muted, fontSize = 18.sp, textAlign = TextAlign.Center,
            )
            if ((state.scan as? ScanState.Guide)?.swap == true && !state.busy) {
                PrimaryButton(tr("Continue  →", "متابعة  ←"), onClick = model::continueLook)
                SecondaryButton(tr("I don't wear glasses", "لا أرتدي نظارة"), model::skipLook)
            }
            ErrorLine(state.error)
            Spacer(Modifier.height(4.dp))
        }
    }
}
