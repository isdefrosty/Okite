package com.okite.wake.ui

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.okite.wake.R
import com.okite.wake.data.DeviceRepository
import com.okite.wake.data.ViewMode
import com.okite.wake.data.WolDevice
import com.okite.wake.network.WolSender
import com.okite.wake.ui.components.AddEditDeviceSheet
import com.okite.wake.ui.components.deviceIconVector
import com.okite.wake.ui.screens.AboutScreen
import com.okite.wake.ui.screens.SettingsScreen
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val LOCAL_NETWORK_PERMISSION = "android.permission.ACCESS_LOCAL_NETWORK"
private const val MAX_DEVICES = 10

private fun needsLocalNetworkPermission(context: Context): Boolean {
    return Build.VERSION.SDK_INT >= 37 &&
            ContextCompat.checkSelfPermission(context, LOCAL_NETWORK_PERMISSION) !=
            PackageManager.PERMISSION_GRANTED
}

private enum class AppScreen(val depth: Int) {
    HOME(0),
    SETTINGS(1),
    ABOUT(2)
}

private enum class WakeButtonState {
    IDLE,
    SENDING,
    SUCCESS,
    ERROR
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OkiteApp() {
    val context = LocalContext.current
    val repository = remember { DeviceRepository(context) }
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val haptic = LocalHapticFeedback.current

    var currentScreen by remember { mutableStateOf(AppScreen.HOME) }
    var devices by remember { mutableStateOf(repository.loadDevices()) }
    var viewMode by remember { mutableStateOf(repository.loadViewMode()) }
    var showNameInSimple by remember { mutableStateOf(repository.loadShowNameInSimple()) }
    var showLastWakeInStandard by remember { mutableStateOf(repository.loadShowLastWakeInStandard()) }

    val wakeStates = remember { mutableStateMapOf<String, WakeButtonState>() }
    var pendingWakeDevice by remember { mutableStateOf<WolDevice?>(null) }

    var showAddEditSheet by remember { mutableStateOf(false) }
    var editingDevice by remember { mutableStateOf<WolDevice?>(null) }

    BackHandler(enabled = currentScreen != AppScreen.HOME) {
        currentScreen = when (currentScreen) {
            AppScreen.ABOUT -> AppScreen.SETTINGS
            AppScreen.SETTINGS -> AppScreen.HOME
            AppScreen.HOME -> AppScreen.HOME
        }
    }

    val sendWakePacket: (WolDevice) -> Unit = { device ->
        val currentState = wakeStates[device.id] ?: WakeButtonState.IDLE
        if (currentState != WakeButtonState.SENDING) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            scope.launch {
                wakeStates[device.id] = WakeButtonState.SENDING
                val result = WolSender.sendMagicPacket(context, device)
                result.onSuccess {
                    val timeNow = SimpleDateFormat("H:mm", Locale.getDefault()).format(Date())
                    val updated = devices.map {
                        if (it.id == device.id) it.copy(lastWakeUpTime = timeNow) else it
                    }
                    devices = updated
                    repository.saveDevices(updated)
                    wakeStates[device.id] = WakeButtonState.SUCCESS
                    delay(1400L)
                    wakeStates[device.id] = WakeButtonState.IDLE
                }.onFailure { error ->
                    wakeStates[device.id] = WakeButtonState.ERROR
                    snackbarHostState.showSnackbar(
                        context.getString(
                            R.string.wake_error,
                            error.localizedMessage ?: error.javaClass.simpleName
                        )
                    )
                    delay(1600L)
                    wakeStates[device.id] = WakeButtonState.IDLE
                }
            }
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        val target = pendingWakeDevice
        pendingWakeDevice = null
        if (granted && target != null) {
            sendWakePacket(target)
        } else if (!granted) {
            scope.launch {
                snackbarHostState.showSnackbar(
                    context.getString(R.string.error_local_network_denied)
                )
            }
        }
    }

    val wakeDevice: (WolDevice) -> Unit = { device ->
        if (needsLocalNetworkPermission(context)) {
            pendingWakeDevice = device
            permissionLauncher.launch(LOCAL_NETWORK_PERMISSION)
        } else {
            sendWakePacket(device)
        }
    }

    AnimatedContent(
        targetState = currentScreen,
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .clipToBounds(),
        transitionSpec = {
            val forward = targetState.depth > initialState.depth
            val animSpec = tween<androidx.compose.ui.unit.IntOffset>(
                durationMillis = 280,
                easing = FastOutSlowInEasing
            )
            if (forward) {
                ContentTransform(
                    targetContentEnter = slideInHorizontally(animSpec) { fullWidth -> fullWidth },
                    initialContentExit = slideOutHorizontally(animSpec) { fullWidth -> -fullWidth / 4 },
                    targetContentZIndex = 1f
                )
            } else {
                ContentTransform(
                    targetContentEnter = slideInHorizontally(animSpec) { fullWidth -> -fullWidth / 4 },
                    initialContentExit = slideOutHorizontally(animSpec) { fullWidth -> fullWidth },
                    targetContentZIndex = 0f
                )
            }
        },
        label = "screenTransition"
    ) { screen ->
        when (screen) {
            AppScreen.SETTINGS -> {
                SettingsScreen(
                    currentViewMode = viewMode,
                    showNameInSimple = showNameInSimple,
                    showLastWakeInStandard = showLastWakeInStandard,
                    onSelectViewMode = { mode ->
                        viewMode = mode
                        repository.saveViewMode(mode)
                    },
                    onToggleShowNameInSimple = { enabled ->
                        showNameInSimple = enabled
                        repository.saveShowNameInSimple(enabled)
                    },
                    onToggleShowLastWakeInStandard = { enabled ->
                        showLastWakeInStandard = enabled
                        repository.saveShowLastWakeInStandard(enabled)
                    },
                    onOpenAbout = { currentScreen = AppScreen.ABOUT },
                    onBack = { currentScreen = AppScreen.HOME }
                )
            }

            AppScreen.ABOUT -> {
                AboutScreen(
                    onBack = { currentScreen = AppScreen.SETTINGS }
                )
            }

            AppScreen.HOME -> {
                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    containerColor = MaterialTheme.colorScheme.background,
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    topBar = {
                        CenterAlignedTopAppBar(
                            title = {
                                Text(
                                    text = stringResource(R.string.app_name),
                                    style = MaterialTheme.typography.titleLarge
                                )
                            },
                            actions = {
                                IconButton(onClick = { currentScreen = AppScreen.SETTINGS }) {
                                    Icon(
                                        imageVector = Icons.Rounded.Settings,
                                        contentDescription = stringResource(R.string.settings)
                                    )
                                }
                            },
                            colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                                containerColor = MaterialTheme.colorScheme.background,
                                titleContentColor = MaterialTheme.colorScheme.onBackground
                            )
                        )
                    },
                    floatingActionButton = {
                        FloatingActionButton(
                            onClick = {
                                if (devices.size >= MAX_DEVICES) {
                                    scope.launch {
                                        snackbarHostState.showSnackbar(
                                            context.getString(R.string.error_max_devices, MAX_DEVICES)
                                        )
                                    }
                                } else {
                                    editingDevice = null
                                    showAddEditSheet = true
                                }
                            },
                            shape = RoundedCornerShape(18.dp),
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = stringResource(R.string.add_device_cd)
                            )
                        }
                    }
                ) { innerPadding ->
                    if (devices.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(innerPadding),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = stringResource(R.string.no_devices),
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                        }
                    } else {
                        when (viewMode) {
                            ViewMode.SIMPLE -> {
                                LazyColumn(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(innerPadding),
                                    verticalArrangement = Arrangement.spacedBy(24.dp, Alignment.CenterVertically),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    contentPadding = PaddingValues(horizontal = 24.dp, vertical = 24.dp)
                                ) {
                                    items(devices, key = { it.id }) { device ->
                                        SimpleDeviceItem(
                                            device = device,
                                            showName = showNameInSimple,
                                            state = wakeStates[device.id] ?: WakeButtonState.IDLE,
                                            onWake = { wakeDevice(device) },
                                            onEdit = {
                                                editingDevice = device
                                                showAddEditSheet = true
                                            }
                                        )
                                    }
                                }
                            }

                            ViewMode.STANDARD -> {
                                LazyColumn(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(innerPadding),
                                    verticalArrangement = Arrangement.spacedBy(20.dp, Alignment.CenterVertically),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    contentPadding = PaddingValues(horizontal = 24.dp, vertical = 24.dp)
                                ) {
                                    items(devices, key = { it.id }) { device ->
                                        StandardDeviceCard(
                                            device = device,
                                            showLastWake = showLastWakeInStandard,
                                            state = wakeStates[device.id] ?: WakeButtonState.IDLE,
                                            onWake = { wakeDevice(device) },
                                            onEdit = {
                                                editingDevice = device
                                                showAddEditSheet = true
                                            }
                                        )
                                    }
                                }
                            }

                            ViewMode.DETAILED -> {
                                LazyColumn(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(innerPadding),
                                    verticalArrangement = Arrangement.spacedBy(12.dp),
                                    contentPadding = PaddingValues(
                                        start = 16.dp,
                                        end = 16.dp,
                                        top = 12.dp,
                                        bottom = 96.dp
                                    )
                                ) {
                                    items(devices, key = { it.id }) { device ->
                                        DetailedDeviceCard(
                                            device = device,
                                            state = wakeStates[device.id] ?: WakeButtonState.IDLE,
                                            onWake = { wakeDevice(device) },
                                            onEdit = {
                                                editingDevice = device
                                                showAddEditSheet = true
                                            }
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

    if (showAddEditSheet) {
        AddEditDeviceSheet(
            editingDevice = editingDevice,
            onDismiss = { showAddEditSheet = false },
            onSave = { savedDevice ->
                if (editingDevice == null && devices.size >= MAX_DEVICES) {
                    showAddEditSheet = false
                    scope.launch {
                        snackbarHostState.showSnackbar(
                            context.getString(R.string.error_max_devices, MAX_DEVICES)
                        )
                    }
                } else {
                    val updated = if (editingDevice == null) {
                        devices + savedDevice
                    } else {
                        devices.map { if (it.id == savedDevice.id) savedDevice else it }
                    }
                    devices = updated
                    repository.saveDevices(updated)
                    showAddEditSheet = false
                }
            },
            onDelete = if (editingDevice != null) {
                { deviceToDelete ->
                    val updated = devices.filterNot { it.id == deviceToDelete.id }
                    devices = updated
                    repository.saveDevices(updated)
                    wakeStates.remove(deviceToDelete.id)
                    showAddEditSheet = false
                }
            } else null
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun WakeButton(
    deviceName: String,
    state: WakeButtonState,
    shape: Shape,
    iconSize: Dp,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val containerColor by animateColorAsState(
        targetValue = when (state) {
            WakeButtonState.IDLE -> MaterialTheme.colorScheme.primaryContainer
            WakeButtonState.SENDING -> MaterialTheme.colorScheme.secondaryContainer
            WakeButtonState.SUCCESS -> MaterialTheme.colorScheme.primary
            WakeButtonState.ERROR -> MaterialTheme.colorScheme.errorContainer
        },
        animationSpec = tween(durationMillis = 280),
        label = "wakeContainerColor"
    )

    val contentColor by animateColorAsState(
        targetValue = when (state) {
            WakeButtonState.IDLE -> MaterialTheme.colorScheme.onPrimaryContainer
            WakeButtonState.SENDING -> MaterialTheme.colorScheme.onSecondaryContainer
            WakeButtonState.SUCCESS -> MaterialTheme.colorScheme.onPrimary
            WakeButtonState.ERROR -> MaterialTheme.colorScheme.onErrorContainer
        },
        animationSpec = tween(durationMillis = 280),
        label = "wakeContentColor"
    )

    val scale by animateFloatAsState(
        targetValue = when (state) {
            WakeButtonState.IDLE -> 1f
            WakeButtonState.SENDING -> 0.94f
            WakeButtonState.SUCCESS -> 1.03f
            WakeButtonState.ERROR -> 0.97f
        },
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "wakeButtonScale"
    )

    Surface(
        shape = shape,
        color = containerColor,
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
    ) {
        Box(contentAlignment = Alignment.Center) {
            AnimatedContent(
                targetState = state,
                transitionSpec = {
                    (fadeIn(tween(200)) + scaleIn(tween(200), initialScale = 0.75f))
                        .togetherWith(fadeOut(tween(150)) + scaleOut(tween(150), targetScale = 0.75f))
                },
                label = "wakeIconTransition"
            ) { targetState ->
                when (targetState) {
                    WakeButtonState.IDLE -> Icon(
                        imageVector = Icons.Rounded.PowerSettingsNew,
                        contentDescription = stringResource(R.string.wake_cd, deviceName),
                        tint = contentColor,
                        modifier = Modifier.size(iconSize)
                    )

                    WakeButtonState.SENDING -> CircularProgressIndicator(
                        color = contentColor,
                        strokeWidth = 3.5.dp,
                        modifier = Modifier.size(iconSize * 0.65f)
                    )

                    WakeButtonState.SUCCESS -> Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = stringResource(R.string.wake_sent, deviceName),
                        tint = contentColor,
                        modifier = Modifier.size(iconSize)
                    )

                    WakeButtonState.ERROR -> Icon(
                        imageVector = Icons.Rounded.ErrorOutline,
                        contentDescription = null,
                        tint = contentColor,
                        modifier = Modifier.size(iconSize * 0.85f)
                    )
                }
            }
        }
    }
}

@Composable
private fun SimpleDeviceItem(
    device: WolDevice,
    showName: Boolean,
    state: WakeButtonState,
    onWake: () -> Unit,
    onEdit: () -> Unit
) {
    Column(
        modifier = Modifier.width(180.dp),
        horizontalAlignment = if (showName) Alignment.Start else Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        if (showName) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = deviceIconVector(device.iconType),
                    contentDescription = device.name,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(22.dp)
                )
                Text(
                    text = device.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        } else {
            Icon(
                imageVector = deviceIconVector(device.iconType),
                contentDescription = device.name,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(24.dp)
            )
        }

        WakeButton(
            deviceName = device.name,
            state = state,
            shape = RoundedCornerShape(36.dp),
            iconSize = 72.dp,
            onClick = onWake,
            onLongClick = onEdit,
            modifier = Modifier.size(180.dp)
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun StandardDeviceCard(
    device: WolDevice,
    showLastWake: Boolean,
    state: WakeButtonState,
    onWake: () -> Unit,
    onEdit: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier
            .width(240.dp)
            .clip(RoundedCornerShape(28.dp))
            .combinedClickable(
                onClick = onEdit,
                onLongClick = onEdit
            )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = deviceIconVector(device.iconType),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = device.name,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (showLastWake) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = if (device.lastWakeUpTime != null) {
                        stringResource(R.string.last_wake_up, device.lastWakeUpTime)
                    } else {
                        stringResource(R.string.never_woken)
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
            WakeButton(
                deviceName = device.name,
                state = state,
                shape = RoundedCornerShape(24.dp),
                iconSize = 64.dp,
                onClick = onWake,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp)
            )
        }
    }
}

@Composable
private fun DetailedDeviceCard(
    device: WolDevice,
    state: WakeButtonState,
    onWake: () -> Unit,
    onEdit: () -> Unit
) {
    Surface(
        onClick = onEdit,
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = device.name,
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Icon(
                        imageVector = deviceIconVector(device.iconType),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = if (device.lastWakeUpTime != null) {
                        stringResource(R.string.last_wake_up, device.lastWakeUpTime)
                    } else {
                        stringResource(R.string.never_woken)
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = stringResource(R.string.ip_label, device.ipAddress),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = stringResource(R.string.mac_label, device.macAddress),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            WakeButton(
                deviceName = device.name,
                state = state,
                shape = RoundedCornerShape(24.dp),
                iconSize = 52.dp,
                onClick = onWake,
                modifier = Modifier.size(116.dp)
            )
        }
    }
}