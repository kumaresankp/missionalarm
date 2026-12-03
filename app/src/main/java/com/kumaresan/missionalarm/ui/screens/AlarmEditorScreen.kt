package com.kumaresan.missionalarm.ui.screens

import android.app.Activity
import android.content.Intent
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowBackIosNew
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kumaresan.missionalarm.domain.mission.MathDifficulty
import com.kumaresan.missionalarm.domain.mission.MissionConfig
import com.kumaresan.missionalarm.domain.mission.MissionEngine
import com.kumaresan.missionalarm.domain.mission.TypingMode
import com.kumaresan.missionalarm.domain.model.AlarmTimeCalculator
import com.kumaresan.missionalarm.ui.components.DrumRollTimePicker
import com.kumaresan.missionalarm.ui.components.HardwareToggleSwitch
import com.kumaresan.missionalarm.ui.components.TactileCard
import com.kumaresan.missionalarm.ui.components.missionIconFor
import com.kumaresan.missionalarm.ui.missions.MissionChainController
import com.kumaresan.missionalarm.ui.missions.MissionChainHost
import com.kumaresan.missionalarm.ui.theme.MissionColors
import com.kumaresan.missionalarm.ui.theme.MissionTypography

@Composable
fun AlarmEditorScreen(
    viewModel: AlarmEditorViewModel,
    onNavigateBack: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    val ringtoneTitle = remember(uiState.ringtoneUri) {
        val uri = uiState.ringtoneUri.takeIf { it.isNotBlank() }?.let { Uri.parse(it) }
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
        runCatching {
            RingtoneManager.getRingtone(context, uri)?.getTitle(context)
        }.getOrNull() ?: "System Default Alarm"
    }

    val ringtonePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val pickedUri: Uri? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                result.data?.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI, Uri::class.java)
            } else {
                @Suppress("DEPRECATION")
                result.data?.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI)
            }
            viewModel.updateRingtoneUri(pickedUri?.toString() ?: "")
        }
    }

    Scaffold(
        containerColor = MissionColors.CanvasObsidian,
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .safeDrawingPadding()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.Rounded.ArrowBackIosNew,
                            contentDescription = "Back",
                            tint = MissionColors.TextPrimary
                        )
                    }
                    Text(
                        text = if (uiState.alarmId > 0L) "Edit Alarm" else "New Alarm",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = MissionColors.TextPrimary
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (uiState.alarmId > 0L) {
                        IconButton(onClick = { viewModel.deleteAlarm(onNavigateBack) }) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "Delete Alarm",
                                tint = MissionColors.SignalRed
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(MissionColors.ElectricLime)
                            .clickable { viewModel.saveAlarm(onNavigateBack) }
                            .padding(horizontal = 16.dp, vertical = 10.dp)
                    ) {
                        Text(
                            text = "Save",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = MissionColors.CanvasObsidian
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        if (uiState.isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "LOADING ALARM...",
                    style = MissionTypography.SectionLabel,
                    color = MissionColors.TextSecondary
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item(key = "time_wheel") {
                    DrumRollTimePicker(
                        hour24 = uiState.hour,
                        minute = uiState.minute,
                        use24Hour = uiState.use24Hour,
                        onHour24Changed = { h -> viewModel.updateHour24(h) },
                        onMinuteChanged = { m -> viewModel.updateMinute(m) },
                        onPeriodChanged = { pm -> viewModel.updatePeriod(pm) }
                    )
                }

            item(key = "repeat_days") {
                TactileCard(shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "SCHEDULE",
                                style = MissionTypography.SectionLabel,
                                color = MissionColors.TextSecondary
                            )
                            Text(
                                text = AlarmTimeCalculator.formatRepeatSummary(uiState.repeatDaysBitmask),
                                style = MissionTypography.HardwareBadge,
                                color = MissionColors.ElectricLime
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            AlarmTimeCalculator.dayInitials.forEachIndexed { idx, label ->
                                val selected = AlarmTimeCalculator.isDaySelected(uiState.repeatDaysBitmask, idx)
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (selected) MissionColors.ElectricLime else MissionColors.CanvasObsidian
                                        )
                                        .border(
                                            1.dp,
                                            if (selected) MissionColors.ElectricLime else MissionColors.BorderHairline,
                                            CircleShape
                                        )
                                        .clickable { viewModel.toggleRepeatDay(idx) },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = label,
                                        style = MissionTypography.HardwareBadge.copy(fontWeight = FontWeight.Bold),
                                        color = if (selected) MissionColors.CanvasObsidian else MissionColors.TextSecondary
                                    )
                                }
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            PresetChip("Once", uiState.repeatDaysBitmask == 0) {
                                viewModel.setRepeatBitmask(0)
                            }
                            PresetChip("Weekdays", uiState.repeatDaysBitmask == 0b0011111) {
                                viewModel.setRepeatBitmask(0b0011111)
                            }
                            PresetChip("Every Day", uiState.repeatDaysBitmask == 0b1111111) {
                                viewModel.setRepeatBitmask(0b1111111)
                            }
                        }
                    }
                }
            }

            item(key = "label_and_audio") {
                TactileCard(shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "ALARM LABEL",
                                style = MissionTypography.SectionLabel,
                                color = MissionColors.TextSecondary
                            )
                            BasicTextField(
                                value = uiState.label,
                                onValueChange = { viewModel.updateLabel(it) },
                                singleLine = true,
                                cursorBrush = SolidColor(MissionColors.ElectricLime),
                                textStyle = MaterialTheme.typography.titleMedium.copy(
                                    color = MissionColors.TextPrimary
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(MissionColors.CanvasObsidian)
                                    .border(1.dp, MissionColors.BorderHairline, RoundedCornerShape(14.dp))
                                    .padding(horizontal = 14.dp, vertical = 12.dp)
                            )
                        }

                        // Ringtone Picker Row
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(MissionColors.CanvasObsidian)
                                .border(1.dp, MissionColors.BorderHairline, RoundedCornerShape(14.dp))
                                .clickable {
                                    val currentUri = uiState.ringtoneUri.takeIf { it.isNotBlank() }?.let { Uri.parse(it) }
                                        ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                                    val intent = Intent(RingtoneManager.ACTION_RINGTONE_PICKER).apply {
                                        putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_ALARM)
                                        putExtra(RingtoneManager.EXTRA_RINGTONE_TITLE, "Select Alarm Tone")
                                        putExtra(RingtoneManager.EXTRA_RINGTONE_EXISTING_URI, currentUri)
                                        putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT, false)
                                        putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_DEFAULT, true)
                                    }
                                    ringtonePickerLauncher.launch(intent)
                                }
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MusicNote,
                                contentDescription = null,
                                tint = MissionColors.ElectricLime,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "RINGTONE",
                                    style = MissionTypography.SectionLabel,
                                    color = MissionColors.TextSecondary
                                )
                                Text(
                                    text = ringtoneTitle,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MissionColors.TextPrimary
                                )
                            }
                            Text(
                                text = "CHANGE",
                                style = MissionTypography.HardwareBadge,
                                color = MissionColors.ElectricLime
                            )
                        }

                        // Volume Slider
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "ALARM VOLUME",
                                    style = MissionTypography.SectionLabel,
                                    color = MissionColors.TextSecondary
                                )
                                Text(
                                    text = "${(uiState.volume * 100).toInt()}%",
                                    style = MissionTypography.HardwareBadge,
                                    color = MissionColors.ElectricLime
                                )
                            }
                            Slider(
                                value = uiState.volume,
                                onValueChange = { viewModel.updateVolume(it) },
                                valueRange = 0.2f..1.0f,
                                colors = SliderDefaults.colors(
                                    thumbColor = MissionColors.ElectricLime,
                                    activeTrackColor = MissionColors.ElectricLime,
                                    inactiveTrackColor = MissionColors.BorderHairline
                                )
                            )
                        }

                        // Fade-in Duration
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Gradual Volume",
                                style = MissionTypography.SectionLabel,
                                color = MissionColors.TextSecondary
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(0 to "Off", 15 to "15s", 30 to "30s").forEach { (sec, label) ->
                                    PresetChip(label, uiState.fadeInSeconds == sec) {
                                        viewModel.updateFadeInSeconds(sec)
                                    }
                                }
                            }
                        }

                        // Quiet While Solving Toggle
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Quiet While Solving",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MissionColors.TextPrimary
                                )
                                Text(
                                    text = "Lowers volume to 25% while you interact, then returns to 100% after 4s idle",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MissionColors.TextSecondary
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            HardwareToggleSwitch(
                                checked = uiState.smartDuckingEnabled,
                                onCheckedChange = { viewModel.updateSmartDucking(it) }
                            )
                        }
                    }
                }
            }

            item(key = "missions_section") {
                TactileCard(
                    isActive = true,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Wake-up Missions",
                                    style = MissionTypography.SectionLabel,
                                    color = MissionColors.ElectricLime
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "Choose 1 or 2 challenges to dismiss this alarm",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MissionColors.TextSecondary
                                )
                            }

                            Spacer(modifier = Modifier.width(12.dp))

                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MissionColors.ElectricLimeGlow)
                                    .border(1.dp, MissionColors.ElectricLime, RoundedCornerShape(12.dp))
                                    .clickable { viewModel.setPreviewVisible(true) }
                                    .padding(horizontal = 12.dp, vertical = 9.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Rounded.PlayArrow,
                                        contentDescription = "Preview Mission",
                                        tint = MissionColors.ElectricLime,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "Preview",
                                        style = MissionTypography.HardwareBadge.copy(fontWeight = FontWeight.Bold),
                                        color = MissionColors.ElectricLime
                                    )
                                }
                            }
                        }

                        uiState.missions.forEachIndexed { slotIndex, mission ->
                            MissionSlotEditor(
                                slotIndex = slotIndex,
                                mission = mission,
                                onSelectType = { key -> viewModel.selectMissionType(slotIndex, key) },
                                onUpdateConfig = { updated -> viewModel.updateMissionConfig(slotIndex, updated) },
                                onRemoveSlot = if (slotIndex == 1) {
                                    { viewModel.toggleSecondMission(false) }
                                } else {
                                    null
                                }
                            )
                        }

                        if (uiState.missions.size < 2) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(MissionColors.CanvasObsidian)
                                    .border(1.dp, MissionColors.BorderActive, RoundedCornerShape(14.dp))
                                    .clickable { viewModel.toggleSecondMission(true) }
                                    .padding(vertical = 12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Rounded.Add,
                                        contentDescription = null,
                                        tint = MissionColors.ElectricLime,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "CHAIN 2ND MISSION",
                                        style = MissionTypography.HardwareBadge.copy(fontWeight = FontWeight.Bold),
                                        color = MissionColors.ElectricLime
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item(key = "bottom_spacer") {
                Spacer(modifier = Modifier.height(36.dp))
            }
        }
        }
    }

    if (uiState.isPreviewingMission) {
        MissionPreviewDialog(
            missions = uiState.missions,
            onDismiss = { viewModel.setPreviewVisible(false) }
        )
    }
}

@Composable
private fun MissionSlotEditor(
    slotIndex: Int,
    mission: MissionConfig,
    onSelectType: (String) -> Unit,
    onUpdateConfig: (MissionConfig) -> Unit,
    onRemoveSlot: (() -> Unit)?
) {
    val descriptors = remember { MissionEngine.availableDescriptors() }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MissionColors.CanvasObsidian)
            .border(1.dp, MissionColors.BorderHairline, RoundedCornerShape(16.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "MISSION ${slotIndex + 1}",
                style = MissionTypography.SectionLabel,
                color = MissionColors.TextSecondary
            )
            if (onRemoveSlot != null) {
                Text(
                    text = "REMOVE",
                    style = MissionTypography.HardwareBadge,
                    color = MissionColors.SignalRed,
                    modifier = Modifier.clickable(onClick = onRemoveSlot)
                )
            }
        }

        // 2x2 Grid of Mission Types
        descriptors.chunked(2).forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                row.forEach { desc ->
                    val isSelected = mission.missionKey == desc.key
                    val previewInstance = MissionEngine.createDefaultByKey(desc.key)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                if (isSelected) MissionColors.ElectricLime else MissionColors.SurfaceElevated
                            )
                            .border(
                                1.dp,
                                if (isSelected) MissionColors.ElectricLime else MissionColors.BorderHairline,
                                RoundedCornerShape(12.dp)
                            )
                            .clickable { onSelectType(desc.key) }
                            .padding(horizontal = 10.dp, vertical = 10.dp)
                    ) {
                        Icon(
                            imageVector = missionIconFor(previewInstance),
                            contentDescription = desc.title,
                            tint = if (isSelected) MissionColors.CanvasObsidian else MissionColors.ElectricLime,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = desc.shortName,
                            style = MissionTypography.HardwareBadge.copy(fontWeight = FontWeight.Bold),
                            color = if (isSelected) MissionColors.CanvasObsidian else MissionColors.TextPrimary
                        )
                    }
                }
            }
        }

        // Mission-specific configuration options
        when (mission) {
            is MissionConfig.MathMission -> {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "DIFFICULTY",
                            style = MissionTypography.SectionLabel,
                            color = MissionColors.TextMuted
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            MathDifficulty.entries.forEach { tier ->
                                PresetChip(tier.label, mission.difficulty == tier) {
                                    onUpdateConfig(mission.copy(difficulty = tier))
                                }
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "PROBLEMS",
                            style = MissionTypography.SectionLabel,
                            color = MissionColors.TextMuted
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(3, 4, 5).forEach { count ->
                                PresetChip("${count}x", mission.problemCount == count) {
                                    onUpdateConfig(mission.copy(problemCount = count))
                                }
                            }
                        }
                    }
                }
            }

            is MissionConfig.MemoryGridMission -> {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "GRID SIZE",
                            style = MissionTypography.SectionLabel,
                            color = MissionColors.TextMuted
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(3 to "3×3", 4 to "4×4").forEach { (size, label) ->
                                PresetChip(label, mission.gridSize == size) {
                                    onUpdateConfig(mission.copy(gridSize = size))
                                }
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "ROUNDS",
                            style = MissionTypography.SectionLabel,
                            color = MissionColors.TextMuted
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(2, 3).forEach { r ->
                                PresetChip("$r rds", mission.roundCount == r) {
                                    onUpdateConfig(mission.copy(roundCount = r))
                                }
                            }
                        }
                    }
                }
            }

            is MissionConfig.TypingMission -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "MODE",
                        style = MissionTypography.SectionLabel,
                        color = MissionColors.TextMuted
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        TypingMode.entries.forEach { mode ->
                            PresetChip(mode.label, mission.mode == mode) {
                                onUpdateConfig(mission.copy(mode = mode))
                            }
                        }
                    }
                }
            }

            is MissionConfig.StroopMission -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "ROUNDS",
                        style = MissionTypography.SectionLabel,
                        color = MissionColors.TextMuted
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(5, 6, 7, 8).forEach { count ->
                            PresetChip("$count", mission.roundCount == count) {
                                onUpdateConfig(mission.copy(roundCount = count))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PresetChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) MissionColors.ElectricLimeGlow else MissionColors.SurfaceElevated)
            .border(
                1.dp,
                if (selected) MissionColors.ElectricLime else MissionColors.BorderHairline,
                RoundedCornerShape(10.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        Text(
            text = label,
            style = MissionTypography.HardwareBadge,
            color = if (selected) MissionColors.ElectricLime else MissionColors.TextSecondary
        )
    }
}

@Composable
private fun MissionPreviewDialog(
    missions: List<MissionConfig>,
    onDismiss: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var previewCompleted by remember { mutableStateOf(false) }
    val previewController = remember {
        MissionChainController(
            scope = scope,
            onInteraction = {},
            onAllCompleted = { previewCompleted = true }
        )
    }
    LaunchedEffect(missions) {
        previewController.initializeIfNeeded(sessionId = "preview", missions = missions)
    }
    val chainState by previewController.state.collectAsStateWithLifecycle()

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MissionColors.CanvasObsidian)
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "MISSION SANDBOX PREVIEW",
                        style = MissionTypography.SectionLabel,
                        color = MissionColors.ElectricLime
                    )
                    Text(
                        text = "Mission ${chainState.currentMissionIndex + 1} of ${chainState.totalMissions} • ${chainState.currentStepDone}/${chainState.currentStepTotal} Solved",
                        style = MissionTypography.HardwareBadge,
                        color = MissionColors.TextSecondary
                    )
                }

                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close Preview",
                        tint = MissionColors.TextPrimary
                    )
                }
            }

            if (!previewCompleted) {
                MissionChainHost(
                    chainState = chainState,
                    controller = previewController,
                    modifier = Modifier.fillMaxWidth()
                )
            } else {
                TactileCard(
                    isActive = true,
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "PREVIEW PASSED",
                            style = MissionTypography.ClockCard.copy(fontSize = 26.sp),
                            color = MissionColors.ElectricLime
                        )
                        Text(
                            text = "This mission chain is ready for wake-up duty.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MissionColors.TextSecondary
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(MissionColors.ElectricLime)
                                .clickable(onClick = onDismiss)
                                .padding(vertical = 14.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "BACK TO EDITOR",
                                style = MissionTypography.HardwareBadge.copy(
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = MissionColors.CanvasObsidian
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}
