<div align="center">
  <img src="assets/okitelogo.png" width="160" alt="Okite logo">

  <h1>Okite</h1>
  <p>A simple Wake-on-LAN client for Android.</p>
</div>

Okite (起きて) — Japanese for "Wake up!"

Okite is a lightweight Android application that allows you to wake up your computers and other network devices remotely using Wake-on-LAN (WoL).

Manage up to **10 devices**, customize how they appear on your home screen, and send Wake-on-LAN Magic Packets with a single tap.

## Features

- **Wake-on-LAN:** Wake up compatible devices using Magic Packets.
- **Up to 10 devices:** Manage multiple network devices in one application.
- **Three display modes:** Choose how device cards appear on the home screen.
- **Device customization:** Set custom names, IP addresses, MAC addresses, ports, and icons.
- **Persistent storage:** Your device list and preferences are saved locally.
- **Material Design 3:** Modern interface with support for Android Dynamic Color.
- **Light and dark themes:** Automatically adapts to your system theme.
- **Multilingual interface:** English and Russian languages.
- **Android 10+:** Compatible with Android 10 and newer.

## Display Modes

Okite offers three ways to display your devices:

| Mode | Description |
|---|---|
| **Simple** | Device icon and power button. |
| **Standard** | Device icon, custom device name, and power button. |
| **Detailed** | Custom device name, device icon, last wake-up time, IP address, and MAC address. |

You can switch between display modes at any time through the application settings.

## Supported Device Types

Each device can have a dedicated icon:

- Desktop PC
- Laptop
- Server
- Router
- TV

## How It Works

Okite uses the Wake-on-LAN protocol to send a specially formatted Magic Packet to a device's MAC address.

The application:
1. Validates the configured IP address and MAC address.
2. Generates a Wake-on-LAN Magic Packet.
3. Sends the packet over the active Wi-Fi network.
4. Uses multiple broadcast destinations and repeated transmissions to improve delivery reliability.
5. Updates the device's last wake-up attempt time.

**Note:** Wake-on-LAN must be supported and enabled on the target device. The target device and network must also be configured to allow Wake-on-LAN traffic. Sending a Magic Packet does not guarantee that the device will wake up.

## Requirements

- Android 10 (API 29) or newer.
- Wi-Fi connection to the relevant local network.
- A target device with Wake-on-LAN support enabled.

## Technology Stack

- **Kotlin** — programming language.
- **Jetpack Compose** — declarative UI toolkit.
- **Material Design 3** — application design system.
- **SharedPreferences** — local device and settings storage.
- **Kotlin Coroutines** — asynchronous network operations.
- **UDP** — Wake-on-LAN Magic Packet transmission.

## Privacy

Okite stores device configurations locally on your Android device.

The application does not require an account or cloud synchronization to manage your devices.

## License

This project is licensed under the **MIT License**. See the [LICENSE](LICENSE) file for details.

---

