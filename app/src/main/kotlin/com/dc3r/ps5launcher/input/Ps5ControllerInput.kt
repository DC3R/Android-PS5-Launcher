package com.dc3r.ps5launcher.input

import android.view.InputDevice
import android.view.KeyEvent

enum class Ps5InputAction {
    MOVE_LEFT,
    MOVE_RIGHT,
    MOVE_UP,
    MOVE_DOWN,
    PREV_TAB,
    NEXT_TAB,
    CONFIRM,
    BACK,
    OPTIONS,
    SEARCH,
    CONTROL_CENTER
}

data class ConnectedControllerInfo(
    val isConnected: Boolean = false,
    val name: String = "",
    val isPlayStationController: Boolean = false
)

/**
 * Maps DualSense, Backbone, Xbox, Bluetooth gamepad, and hardware keyboard events
 * into semantic PS5 console navigation actions.
 */
object Ps5ControllerInput {

    private const val SONY_VENDOR_ID = 0x054C

    fun mapKeyCode(keyCode: Int, isSearchFieldFocused: Boolean = false): Ps5InputAction? {
        if (isSearchFieldFocused) {
            return when (keyCode) {
                KeyEvent.KEYCODE_BUTTON_B,
                KeyEvent.KEYCODE_ESCAPE,
                KeyEvent.KEYCODE_BACK -> Ps5InputAction.BACK
                KeyEvent.KEYCODE_DPAD_DOWN -> Ps5InputAction.MOVE_DOWN
                KeyEvent.KEYCODE_DPAD_UP -> Ps5InputAction.MOVE_UP
                KeyEvent.KEYCODE_BUTTON_A -> Ps5InputAction.CONFIRM
                else -> null
            }
        }

        return when (keyCode) {
            KeyEvent.KEYCODE_DPAD_LEFT -> Ps5InputAction.MOVE_LEFT
            KeyEvent.KEYCODE_DPAD_RIGHT -> Ps5InputAction.MOVE_RIGHT
            KeyEvent.KEYCODE_DPAD_UP -> Ps5InputAction.MOVE_UP
            KeyEvent.KEYCODE_DPAD_DOWN -> Ps5InputAction.MOVE_DOWN

            KeyEvent.KEYCODE_BUTTON_L1,
            KeyEvent.KEYCODE_PAGE_UP,
            KeyEvent.KEYCODE_LEFT_BRACKET -> Ps5InputAction.PREV_TAB

            KeyEvent.KEYCODE_BUTTON_R1,
            KeyEvent.KEYCODE_PAGE_DOWN,
            KeyEvent.KEYCODE_RIGHT_BRACKET -> Ps5InputAction.NEXT_TAB

            KeyEvent.KEYCODE_BUTTON_A,
            KeyEvent.KEYCODE_DPAD_CENTER,
            KeyEvent.KEYCODE_ENTER,
            KeyEvent.KEYCODE_NUMPAD_ENTER -> Ps5InputAction.CONFIRM

            KeyEvent.KEYCODE_BUTTON_B,
            KeyEvent.KEYCODE_ESCAPE,
            KeyEvent.KEYCODE_BACK -> Ps5InputAction.BACK

            KeyEvent.KEYCODE_BUTTON_X,
            KeyEvent.KEYCODE_MENU -> Ps5InputAction.OPTIONS

            KeyEvent.KEYCODE_BUTTON_Y,
            KeyEvent.KEYCODE_SEARCH -> Ps5InputAction.SEARCH

            KeyEvent.KEYCODE_BUTTON_MODE,
            KeyEvent.KEYCODE_BUTTON_START -> Ps5InputAction.CONTROL_CENTER

            else -> null
        }
    }

    fun detectConnectedController(): ConnectedControllerInfo {
        return runCatching {
            val ids = InputDevice.getDeviceIds()
            for (id in ids) {
                val device = InputDevice.getDevice(id) ?: continue
                val sources = device.sources
                val isGamepad = (sources and InputDevice.SOURCE_GAMEPAD) == InputDevice.SOURCE_GAMEPAD ||
                    (sources and InputDevice.SOURCE_JOYSTICK) == InputDevice.SOURCE_JOYSTICK
                if (isGamepad) {
                    val devName = device.name ?: "Wireless Controller"
                    val isPs = device.vendorId == SONY_VENDOR_ID ||
                        devName.contains("DualSense", ignoreCase = true) ||
                        devName.contains("DualShock", ignoreCase = true) ||
                        devName.contains("PlayStation", ignoreCase = true) ||
                        devName.contains("PS5", ignoreCase = true) ||
                        devName.contains("Backbone", ignoreCase = true)
                    return ConnectedControllerInfo(
                        isConnected = true,
                        name = devName,
                        isPlayStationController = isPs
                    )
                }
            }
            ConnectedControllerInfo()
        }.getOrDefault(ConnectedControllerInfo())
    }
}
