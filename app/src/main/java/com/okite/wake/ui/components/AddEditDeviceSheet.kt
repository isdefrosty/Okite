package com.okite.wake.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DesktopWindows
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.Laptop
import androidx.compose.material.icons.rounded.Router
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.okite.wake.R
import com.okite.wake.data.DeviceIconType
import com.okite.wake.data.WolDevice
import com.okite.wake.network.WolSender

@Composable
fun deviceIconVector(type: DeviceIconType): ImageVector = when (type) {
    DeviceIconType.DESKTOP -> Icons.Rounded.DesktopWindows
    DeviceIconType.LAPTOP -> Icons.Rounded.Laptop
    DeviceIconType.SERVER -> Icons.Rounded.Dns
    DeviceIconType.ROUTER -> Icons.Rounded.Router
    DeviceIconType.TV -> Icons.Rounded.Tv
}

@Composable
private fun deviceIconLabel(type: DeviceIconType): String = when (type) {
    DeviceIconType.DESKTOP -> stringResource(R.string.icon_desktop)
    DeviceIconType.LAPTOP -> stringResource(R.string.icon_laptop)
    DeviceIconType.SERVER -> stringResource(R.string.icon_server)
    DeviceIconType.ROUTER -> stringResource(R.string.icon_router)
    DeviceIconType.TV -> stringResource(R.string.icon_tv)
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddEditDeviceSheet(
    editingDevice: WolDevice?,
    onDismiss: () -> Unit,
    onSave: (WolDevice) -> Unit,
    onDelete: ((WolDevice) -> Unit)? = null
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var name by remember(editingDevice) { mutableStateOf(editingDevice?.name.orEmpty()) }
    var ip by remember(editingDevice) { mutableStateOf(editingDevice?.ipAddress.orEmpty()) }
    var mac by remember(editingDevice) { mutableStateOf(editingDevice?.macAddress.orEmpty()) }
    var port by remember(editingDevice) { mutableStateOf((editingDevice?.port ?: 9).toString()) }
    var selectedIcon by remember(editingDevice) {
        mutableStateOf(editingDevice?.iconType ?: DeviceIconType.DESKTOP)
    }

    var nameError by remember { mutableStateOf(false) }
    var ipError by remember { mutableStateOf(false) }
    var macError by remember { mutableStateOf(false) }

    val fieldShape = RoundedCornerShape(20.dp)
    val fieldColors = TextFieldDefaults.colors(
        focusedContainerColor = MaterialTheme.colorScheme.primaryContainer,
        unfocusedContainerColor = MaterialTheme.colorScheme.primaryContainer,
        errorContainerColor = MaterialTheme.colorScheme.errorContainer,
        focusedTextColor = MaterialTheme.colorScheme.onPrimaryContainer,
        unfocusedTextColor = MaterialTheme.colorScheme.onPrimaryContainer,
        errorTextColor = MaterialTheme.colorScheme.onErrorContainer,
        focusedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
        unfocusedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f),
        focusedIndicatorColor = Color.Transparent,
        unfocusedIndicatorColor = Color.Transparent,
        disabledIndicatorColor = Color.Transparent,
        errorIndicatorColor = Color.Transparent
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .navigationBarsPadding()
                .padding(bottom = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = stringResource(
                    if (editingDevice == null) R.string.new_device else R.string.edit_device
                ),
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface
            )

            Spacer(modifier = Modifier.height(20.dp))

            TextField(
                value = name,
                onValueChange = {
                    name = it
                    nameError = false
                },
                label = { Text(stringResource(R.string.device_name)) },
                singleLine = true,
                isError = nameError,
                supportingText = if (nameError) {
                    { Text(stringResource(R.string.error_name_empty)) }
                } else null,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                shape = fieldShape,
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(12.dp))

            TextField(
                value = ip,
                onValueChange = {
                    ip = it
                    ipError = false
                },
                label = { Text(stringResource(R.string.ip_address)) },
                placeholder = { Text("192.168.1.255") },
                singleLine = true,
                isError = ipError,
                supportingText = if (ipError) {
                    { Text(stringResource(R.string.error_invalid_ip)) }
                } else null,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                shape = fieldShape,
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(12.dp))

            TextField(
                value = mac,
                onValueChange = {
                    mac = it
                    macError = false
                },
                label = { Text(stringResource(R.string.mac_address)) },
                placeholder = { Text("AA:BB:CC:DD:EE:FF") },
                singleLine = true,
                isError = macError,
                supportingText = if (macError) {
                    { Text(stringResource(R.string.error_invalid_mac)) }
                } else null,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Characters,
                    keyboardType = KeyboardType.Ascii
                ),
                shape = fieldShape,
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(12.dp))

            TextField(
                value = port,
                onValueChange = { value ->
                    if (value.all { it.isDigit() } && value.length <= 5) {
                        port = value
                    }
                },
                label = { Text(stringResource(R.string.port)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                shape = fieldShape,
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = stringResource(R.string.icon_type),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.align(Alignment.Start)
            )

            Spacer(modifier = Modifier.height(8.dp))

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                DeviceIconType.entries.forEach { iconType ->
                    FilterChip(
                        selected = selectedIcon == iconType,
                        onClick = { selectedIcon = iconType },
                        label = { Text(deviceIconLabel(iconType)) },
                        leadingIcon = {
                            Icon(
                                imageVector = deviceIconVector(iconType),
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = if (editingDevice != null && onDelete != null) {
                    Arrangement.SpaceBetween
                } else {
                    Arrangement.Center
                },
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (editingDevice != null && onDelete != null) {
                    TextButton(onClick = { onDelete(editingDevice) }) {
                        Icon(
                            imageVector = Icons.Rounded.Delete,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = stringResource(R.string.delete),
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(start = 6.dp)
                        )
                    }
                }

                Button(
                    onClick = {
                        val trimmedName = name.trim()
                        val trimmedIp = ip.trim()
                        val normalizedMac = WolSender.normalizeMac(mac)

                        nameError = trimmedName.isEmpty()
                        ipError = !WolSender.isValidIpOrHost(trimmedIp)
                        macError = !WolSender.isValidMac(mac)

                        if (!nameError && !ipError && !macError) {
                            val parsedPort = port.toIntOrNull()?.coerceIn(1, 65535) ?: 9
                            val device = editingDevice?.copy(
                                name = trimmedName,
                                ipAddress = trimmedIp,
                                macAddress = normalizedMac,
                                port = parsedPort,
                                iconType = selectedIcon
                            ) ?: WolDevice(
                                name = trimmedName,
                                ipAddress = trimmedIp,
                                macAddress = normalizedMac,
                                port = parsedPort,
                                iconType = selectedIcon
                            )
                            onSave(device)
                        }
                    },
                    shape = RoundedCornerShape(28.dp),
                    modifier = Modifier.height(52.dp)
                ) {
                    Text(
                        text = stringResource(
                            if (editingDevice == null) R.string.add else R.string.save
                        ),
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }
            }
        }
    }
}