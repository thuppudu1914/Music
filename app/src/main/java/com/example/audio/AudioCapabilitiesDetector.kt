package com.example.audio

import android.content.Context
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.media.MediaCodecList
import android.os.Build

import com.example.data.model.DeviceAudioCapabilities

object AudioCapabilitiesDetector {
    private const val MIME_EAC3_JOC = "audio/eac3-joc"

    fun detect(context: Context): DeviceAudioCapabilities {
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        val outputDevices = try {
            audioManager?.getDevices(AudioManager.GET_DEVICES_OUTPUTS) ?: emptyArray()
        } catch (_: Exception) {
            emptyArray()
        }

        val (outputLabel, isHeadphonesOrTheater) = resolveOutputDevice(outputDevices)
        val hasAtmosDecoder = hasDecoderForMime(MIME_EAC3_JOC)

        var hasSpatializerApi = false
        var spatializerAvailable = false
        var spatializerEnabled = false
        var immersiveLevelLabel = "Not Supported (API < 32)"

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S_V2) {
            hasSpatializerApi = true
            try {
                val spatializer = audioManager?.spatializer
                if (spatializer != null) {
                    spatializerAvailable = spatializer.isAvailable
                    spatializerEnabled = spatializer.isEnabled
                    immersiveLevelLabel = when (spatializer.immersiveAudioLevel) {
                        android.media.Spatializer.SPATIALIZER_IMMERSIVE_LEVEL_MULTICHANNEL -> "Multichannel Spatial"
                        android.media.Spatializer.SPATIALIZER_IMMERSIVE_LEVEL_NONE -> "None (Stereo Only)"
                        else -> "Spatial Ready"
                    }
                }
            } catch (_: Exception) {
                immersiveLevelLabel = "Unavailable on Device"
            }
        }

        return DeviceAudioCapabilities(
            hasSpatializerApi = hasSpatializerApi,
            spatializerAvailable = spatializerAvailable,
            spatializerEnabled = spatializerEnabled,
            immersiveAudioLevelLabel = immersiveLevelLabel,
            hasDolbyAtmosDecoder = hasAtmosDecoder,
            connectedOutputLabel = outputLabel,
            outputIsHeadphonesOrTheater = isHeadphonesOrTheater,
            androidVersionLabel = "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})"
        )
    }

    private fun hasDecoderForMime(mimeType: String): Boolean {
        return try {
            val codecList = MediaCodecList(MediaCodecList.REGULAR_CODECS)
            codecList.codecInfos.any { info ->
                !info.isEncoder && info.supportedTypes.any { it.equals(mimeType, ignoreCase = true) }
            }
        } catch (_: Exception) {
            false
        }
    }

    private fun resolveOutputDevice(devices: Array<AudioDeviceInfo>): Pair<String, Boolean> {
        var bestLabel = "Built-in Speaker"
        var spatialFriendly = false
        for (device in devices) {
            when (device.type) {
                AudioDeviceInfo.TYPE_BLUETOOTH_A2DP,
                AudioDeviceInfo.TYPE_BLE_HEADSET,
                AudioDeviceInfo.TYPE_BLE_SPEAKER -> {
                    bestLabel = "Bluetooth Audio (${device.productName})"
                    spatialFriendly = true
                }
                AudioDeviceInfo.TYPE_WIRED_HEADPHONES,
                AudioDeviceInfo.TYPE_WIRED_HEADSET -> {
                    bestLabel = "Wired Headphones"
                    spatialFriendly = true
                }
                AudioDeviceInfo.TYPE_USB_HEADSET,
                AudioDeviceInfo.TYPE_USB_DEVICE -> {
                    bestLabel = "USB Hi-Fi Audio (${device.productName})"
                    spatialFriendly = true
                }
                AudioDeviceInfo.TYPE_HDMI,
                AudioDeviceInfo.TYPE_HDMI_ARC,
                AudioDeviceInfo.TYPE_HDMI_EARC -> {
                    bestLabel = "HDMI Home Theatre"
                    spatialFriendly = true
                }
                else -> Unit
            }
        }
        return bestLabel to spatialFriendly
    }
}
