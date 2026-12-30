package com.mochyy.mochymusic.widget.studio

import android.annotation.SuppressLint
import android.bluetooth.BluetoothClass
import android.bluetooth.BluetoothManager
import android.content.Context
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Build
import com.mochyy.mochymusic.playback.audio.AudioOutputs

/** A car and a pair of headphones can both advertise A2DP. Never infer the class from a product name. */
@SuppressLint("MissingPermission")
internal fun hasHeadset(context: Context, outputs: List<AudioOutputs.Device>): Boolean {
    if (outputs.any { it.type == AudioDeviceInfo.TYPE_WIRED_HEADPHONES ||
            it.type == AudioDeviceInfo.TYPE_WIRED_HEADSET || it.type == AudioDeviceInfo.TYPE_USB_HEADSET ||
            it.type == AudioDeviceInfo.TYPE_BLE_HEADSET || it.type == AudioDeviceInfo.TYPE_HEARING_AID }) return true
    if (Build.VERSION.SDK_INT < 28 || outputs.none { it.kind == AudioOutputs.Kind.BLUETOOTH }) return false
    // Bluetooth details are optional. Without permission keep the generic output icon.
    return runCatching {
        val adapter = context.getSystemService(BluetoothManager::class.java)?.adapter ?: return false
        val sinks = context.getSystemService(AudioManager::class.java)?.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
            ?: return false
        sinks.filter { it.type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP ||
            it.type == AudioDeviceInfo.TYPE_BLUETOOTH_SCO }.any {
            val address = it.address
            android.bluetooth.BluetoothAdapter.checkBluetoothAddress(address) &&
                when (adapter.getRemoteDevice(address).bluetoothClass?.deviceClass) {
                    BluetoothClass.Device.AUDIO_VIDEO_HEADPHONES,
                    BluetoothClass.Device.AUDIO_VIDEO_WEARABLE_HEADSET,
                    BluetoothClass.Device.AUDIO_VIDEO_HANDSFREE -> true
                    else -> false
                }
        }
    }.getOrDefault(false)
}
