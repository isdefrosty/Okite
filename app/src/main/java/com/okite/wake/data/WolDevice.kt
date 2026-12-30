package com.okite.wake.data

import java.util.UUID

enum class DeviceIconType {
    DESKTOP,
    LAPTOP,
    SERVER,
    ROUTER,
    TV
}

enum class ViewMode {
    SIMPLE,
    STANDARD,
    DETAILED
}

data class WolDevice(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val ipAddress: String,
    val macAddress: String,
    val port: Int = 9,
    val iconType: DeviceIconType = DeviceIconType.DESKTOP,
    val lastWakeUpTime: String? = null
)