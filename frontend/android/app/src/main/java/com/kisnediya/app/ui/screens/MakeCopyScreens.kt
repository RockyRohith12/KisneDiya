package com.kisnediya.app.ui.screens

import android.Manifest
import android.app.DatePickerDialog
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Matrix
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.kisnediya.app.data.SampleCard
import com.kisnediya.app.data.ShareHelper
import com.kisnediya.app.domain.DocTypes
import com.kisnediya.app.domain.IdField
import com.kisnediya.app.domain.PurposeRules
import com.kisnediya.app.domain.Sensitivity
import com.kisnediya.app.domain.pretty
import com.kisnediya.app.ui.KisneViewModel
import com.kisnediya.app.ui.components.*
import com.kisnediya.app.ui.theme.Muted

@Composable
private fun CardImage(bitmap: Bitmap?) {
    if (bitmap == null) return
    Image(
        bitmap.asImageBitmap(), contentDescription = "Preview of the copy",
        contentScale = ContentScale.FillWidth,
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)),
    )
}

// ---------------------------------------------------------------- 1. Scan
@Composable
fun ScanScreen(vm: KisneViewModel, onBack: () -> Unit, onNext: () -> Unit) {
    val context = LocalContext.current
    val owner = LocalLifecycleOwner.current
    val draft = vm.draft
    var error by remember { mutableStateOf<String?>(null) }
    var hasCamera by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED)
    }
    val askCamera = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { hasCamera = it }
    val capture = remember { ImageCapture.Builder().build() }

    fun takePhoto() {
        capture.takePicture(ContextCompat.getMainExecutor(context), object : ImageCapture.OnImageCapturedCallback() {
            override fun onCaptureSuccess(image: ImageProxy) {
                val raw = image.toBitmap()
                val turn = image.imageInfo.rotationDegrees.toFloat()
                image.close()
                val upright = if (turn == 0f) raw
                else Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, Matrix().apply { postRotate(turn) }, true)
                    .also { raw.recycle() }
                // BACKEND: crop to the card edges (OpenCV) and run field detection (ML Kit + rules).
                // Until then we assume the card fills the frame like the sample card.
                vm.startDraft(upright, SampleCard.boxes)
            }
            override fun onError(e: ImageCaptureException) { error = "Couldn't take the photo. Try again." }
        })
    }

    Screen(
        title = "Scan your ID",
        onBack = { vm.discardDraft(); onBack() },
        footer = {
            if (draft != null) {
                PrimaryButton("Continue", onClick = onNext)
                SecondaryButton("Scan again") { vm.discardDraft() }
            } else {
                PrimaryButton("Capture", enabled = hasCamera) { takePhoto() }
                SecondaryButton("Use the sample card (demo)") { vm.startDraft(SampleCard.draw(), SampleCard.boxes) }
            }
        },
    ) {
        when {
            draft != null -> {
                CardImage(draft.scan)
                InfoCard("ID found", "Read on this phone only. The scan stays in memory and is erased when you finish or leave.")
            }
            !hasCamera -> {
                InfoCard("Camera needed", "KisneDiya uses the camera only to scan IDs and found copies. Photos never go to your gallery.")
                SecondaryButton("Allow camera") { askCamera.launch(Manifest.permission.CAMERA) }
            }
            else -> {
                AndroidView(
                    factory = { c ->
                        PreviewView(c).also { view ->
                            val future = ProcessCameraProvider.getInstance(c)
                            future.addListener({
                                val provider = future.get()
                                val preview = Preview.Builder().build().also { it.setSurfaceProvider(view.surfaceProvider) }
                                provider.unbindAll()
                                provider.bindToLifecycle(owner, CameraSelector.DEFAULT_BACK_CAMERA, preview, capture)
                            }, ContextCompat.getMainExecutor(c))
                        }
                    },
                    modifier = Modifier.fillMaxWidth().aspectRatio(130f / 82f).clip(RoundedCornerShape(16.dp)),
                )
                Text("Place the card inside the frame, on a flat surface in good light. Nothing is saved until you finish.", color = Muted, fontSize = 13.sp)
            }
        }
        error?.let { WarningCard(it) }
    }
}

// ---------------------------------------------------------------- 2. Recipient and purpose
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RecipientScreen(vm: KisneViewModel, onBack: () -> Unit, onNext: () -> Unit) {
    val draft = vm.draft ?: return
    val context = LocalContext.current
    Screen(
        title = "Who is this copy for?",
        onBack = onBack,
        footer = {
            PrimaryButton("Next: choose what to hide", enabled = draft.recipient.isNotBlank() && draft.purpose != null, onClick = onNext)
        },
    ) {
        OutlinedTextField(
            value = draft.recipient, onValueChange = vm::setRecipient,
            label = { Text("Given to") }, placeholder = { Text("e.g. Sri Sai Lodge, Bengaluru") },
            singleLine = true, modifier = Modifier.fillMaxWidth(),
        )
        Text("Document", color = Muted, fontSize = 13.sp)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            DocTypes.all.forEach { t ->
                FilterChip(selected = draft.docType == t, onClick = { vm.setDocType(t) }, label = { Text(t) })
            }
        }
        Text("Purpose", color = Muted, fontSize = 13.sp)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            PurposeRules.hideFor.keys.forEach { p ->
                FilterChip(selected = draft.purpose == p, onClick = { vm.setPurpose(p) }, label = { Text(p) })
            }
        }
        OutlinedButton(onClick = {
            val d = draft.date
            DatePickerDialog(context, { _, y, m, day -> vm.setDate(java.time.LocalDate.of(y, m + 1, day)) },
                d.year, d.monthValue - 1, d.dayOfMonth).show()
        }) { Text("Date: ${draft.date.pretty()}") }
        Text("This is printed on the copy and saved in your encrypted log, so you can tell copies apart later.", color = Muted, fontSize = 13.sp)
    }
}

// ---------------------------------------------------------------- 3. Choose what to hide (criterion 3)
@Composable
fun HideFieldsScreen(vm: KisneViewModel, onBack: () -> Unit, onNext: () -> Unit) {
    val draft = vm.draft ?: return
    val preview = remember(draft.hidden) { vm.preview(withMark = false) }
    var confirmShow by remember { mutableStateOf<IdField?>(null) }

    Screen(
        title = "What should they see?",
        onBack = onBack,
        footer = { PrimaryButton("Preview the copy") { vm.prepareReview(); onNext() } },
    ) {
        CardImage(preview)
        Text(
            "Suggested for ${draft.purpose} by fixed on-device rules. ${draft.purpose?.let { PurposeRules.notes[it] }.orEmpty()}",
            color = Muted, fontSize = 13.sp,
        )
        IdField.entries.forEach { f ->
            SwitchRow(
                title = f.label, body = f.why, checked = f in draft.hidden,
                tag = { SensitivityTag(f.sensitivity) },
                onChange = { hide ->
                    if (!hide && f.sensitivity == Sensitivity.EXTREME) confirmShow = f   // second check
                    else vm.setHidden(f, hide)
                },
            )
        }
        Text("Switched on = hidden under a solid black box. We never blur, because blur can be undone.", color = Muted, fontSize = 13.sp)
    }

    confirmShow?.let { f ->
        ConfirmDialog(
            title = if (f == IdField.NUMBER) "Show your ID number?" else "Show the ID's own QR?",
            text = "${f.why} Most places don't need it. If this one does, ask whether they could check the original card instead of keeping a copy.",
            risky = "Show it anyway", safe = "Keep it hidden",
            onRisky = { vm.setHidden(f, false); confirmShow = null },
            onDismiss = { confirmShow = null },
        )
    }
}

// ---------------------------------------------------------------- 4. Review (criterion 1: see before you share)
@Composable
fun ReviewScreen(vm: KisneViewModel, onBack: () -> Unit, onMade: () -> Unit) {
    val draft = vm.draft ?: return
    val preview = remember(draft) { vm.preview(withMark = true) }
    val shown = IdField.entries.filter { it !in draft.hidden }
    val risky = shown.filter { it.sensitivity == Sensitivity.EXTREME }

    Screen(
        title = "Check before sharing",
        onBack = onBack,
        footer = { PrimaryButton("Make protected copy") { vm.commit(); onMade() } },
    ) {
        CardImage(preview)
        if (risky.isNotEmpty()) WarningCard("${risky.joinToString(" and ") { it.label }} will be visible. Only share this if the receiver truly needs it.")
        InfoCard("This copy shows", shown.joinToString(", ") { it.label }.ifEmpty { "Nothing but the marks" })
        InfoCard("Hidden for good", draft.hidden.joinToString(", ") { it.label }.ifEmpty { "Nothing" })
        InfoCard(
            "Marked for",
            "${draft.docType} · ${draft.recipient.trim()} · ${draft.purpose} · ${draft.date.pretty()}\nCode ${draft.code}, printed across the whole card plus 3 QR marks.",
        )
    }
}

// ---------------------------------------------------------------- 5. Done
@Composable
fun DoneScreen(vm: KisneViewModel, onDone: () -> Unit) {
    val made = vm.lastMade ?: return
    val context = LocalContext.current
    Screen(
        title = "Copy ready",
        footer = {
            PrimaryButton("Share copy") { ShareHelper.share(context, made.second, made.first.code) }
            SecondaryButton("Done") { vm.clearLastMade(); onDone() }
        },
    ) {
        CardImage(made.second)
        CheckLine("Saved to your encrypted log as ${made.first.code}")
        CheckLine("Original scan erased from memory")
        CheckLine("Exported image is flattened: hidden parts can't be uncovered, and location and camera details are removed")
        Text("Tip: share it in a chat, not as a printout you leave behind.", color = Muted, fontSize = 13.sp)
    }
}
