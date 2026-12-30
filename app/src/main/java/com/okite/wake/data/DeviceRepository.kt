package com.okite.wake.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

class DeviceRepository(context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun loadDevices(): List<WolDevice> {
        val raw = prefs.getString(KEY_DEVICES, null) ?: return emptyList()
        return try {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    val iconName = obj.optString("iconType", DeviceIconType.DESKTOP.name)
                    val icon = DeviceIconType.entries.firstOrNull { it.name == iconName }
                        ?: DeviceIconType.DESKTOP
                    val lastWake = if (obj.has("lastWakeUpTime") && !obj.isNull("lastWakeUpTime")) {
                        obj.getString("lastWakeUpTime")
                    } else {
                        null
                    }
                    add(
                        WolDevice(
                            id = obj.getString("id"),
                            name = obj.getString("name"),
                            ipAddress = obj.getString("ipAddress"),
                            macAddress = obj.getString("macAddress"),
                            port = obj.optInt("port", 9),
                            iconType = icon,
                            lastWakeUpTime = lastWake
                        )
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun saveDevices(devices: List<WolDevice>) {
        val array = JSONArray()
        devices.forEach { device ->
            val obj = JSONObject().apply {
                put("id", device.id)
                put("name", device.name)
                put("ipAddress", device.ipAddress)
                put("macAddress", device.macAddress)
                put("port", device.port)
                put("iconType", device.iconType.name)
                put("lastWakeUpTime", device.lastWakeUpTime ?: JSONObject.NULL)
            }
            array.put(obj)
        }
        prefs.edit().putString(KEY_DEVICES, array.toString()).apply()
    }

    fun loadViewMode(): ViewMode {
        val saved = prefs.getString(KEY_VIEW_MODE, ViewMode.DETAILED.name)
        return ViewMode.entries.firstOrNull { it.name == saved } ?: ViewMode.DETAILED
    }

    fun saveViewMode(mode: ViewMode) {
        prefs.edit().putString(KEY_VIEW_MODE, mode.name).apply()
    }

    fun loadShowNameInSimple(): Boolean {
        return prefs.getBoolean(KEY_SHOW_NAME_IN_SIMPLE, false)
    }

    fun saveShowNameInSimple(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_SHOW_NAME_IN_SIMPLE, enabled).apply()
    }

    fun loadShowLastWakeInStandard(): Boolean {
        return prefs.getBoolean(KEY_SHOW_LAST_WAKE_IN_STANDARD, false)
    }

    fun saveShowLastWakeInStandard(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_SHOW_LAST_WAKE_IN_STANDARD, enabled).apply()
    }

    private companion object {
        const val PREFS_NAME = "okite_prefs"
        const val KEY_DEVICES = "devices_json"
        const val KEY_VIEW_MODE = "view_mode"
        const val KEY_SHOW_NAME_IN_SIMPLE = "show_name_in_simple"
        const val KEY_SHOW_LAST_WAKE_IN_STANDARD = "show_last_wake_in_standard"
    }
}