package com.octo4a.camera

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.ImageFormat
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import androidx.camera.core.CameraSelector
import androidx.core.app.ActivityCompat
import androidx.lifecycle.MutableLiveData

data class CameraSize(val width: Int, val height: Int)

data class CameraDescription(val id: String, val megapixels: Int, val lensFacing: Int, val sizes: List<CameraSize>, val frameRates: List<Int>)

fun CameraSize.readableString(): String {
    return "${width}x${height}"
}

fun CameraDescription.getRecommendedSize(): CameraSize? {
    return sizes.sortedBy { it.width }.firstOrNull { it.width >= 1000 }
}

val CameraDescription.isBackFacing: Boolean
    get() = lensFacing == CameraSelector.LENS_FACING_BACK

fun CameraDescription.describeString(): String{
    return (if (isBackFacing) "Back" else "Front") + " camera, $megapixels MP"
}


class CameraEnumerationRepository(val context: Context) {
    val enumeratedCameras = MutableLiveData<List<CameraDescription>>()
    var camerasEnumerated = false

    fun cameraWithId(id: String): CameraDescription? {
        return enumeratedCameras.value?.firstOrNull { it.id == id }
    }

    fun enumerateCameras() {
        if (ActivityCompat.checkSelfPermission(context, Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            return
        }

        if (!camerasEnumerated) {
            val manager = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
            val cams = manager.cameraIdList.map {
                val characteristics = manager.getCameraCharacteristics(it)
                val sensorInfoPixelArraySize = characteristics.get(CameraCharacteristics.SENSOR_INFO_PIXEL_ARRAY_SIZE)!!
                val megapixels = (sensorInfoPixelArraySize.width * sensorInfoPixelArraySize.height) / 1000000
                val facing = characteristics.get(CameraCharacteristics.LENS_FACING)!!
                val configs = characteristics.get(
                    CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP
                )
                val fpsRanges = characteristics.get(CameraCharacteristics.CONTROL_AE_AVAILABLE_TARGET_FPS_RANGES)
                val frameRates = fpsRanges?.map { it.upper }?.distinct()?.sorted() ?: emptyList()
                val sizes = configs?.getOutputSizes(ImageFormat.YUV_420_888)
                    ?.map { size -> CameraSize(size.width, size.height) }
                CameraDescription(it, megapixels, facing, sizes ?: emptyList(), frameRates)
            }.toMutableList()

            enumeratedCameras.postValue(cams)
            camerasEnumerated = true
        }
    }
}