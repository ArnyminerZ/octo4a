package com.octo4a.ui.fragments

import android.annotation.SuppressLint
import android.app.Dialog
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.os.Bundle
import android.os.IBinder
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.camera.core.Preview
import androidx.core.view.isGone
import androidx.fragment.app.DialogFragment
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.slider.Slider
import com.google.android.material.slider.Slider.OnSliderTouchListener
import com.octo4a.R
import com.octo4a.camera.CameraService
import com.octo4a.databinding.DialogCameraPreviewBinding
import com.octo4a.repository.LoggerRepository
import com.octo4a.utils.preferences.MainPreferences
import org.koin.android.ext.android.inject

class CameraPreviewDialogFragment : DialogFragment() {
    private var createdView: View? = null

    private var _cameraService: CameraService? = null
    private val mainPreferences: MainPreferences by inject()
    private val logger: LoggerRepository by inject()
    private var _cameraPreview: Preview? = null

    private var _binding: DialogCameraPreviewBinding? = null
    private val binding get() = _binding!!

    private val cameraServiceConnection = object : ServiceConnection {
        override fun onServiceConnected(className: ComponentName, service: IBinder) {
            val binder = service as CameraService.LocalBinder
            _cameraService = binder.getService()
            assert(createdView != null)
            initializeWithService()
        }

        override fun onServiceDisconnected(arg0: ComponentName) {
            _cameraService = null
        }
    }

    override fun getView(): View? {
        return createdView
    }

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val builder = MaterialAlertDialogBuilder(requireActivity())
        createdView = onCreateView(LayoutInflater.from(requireContext()), null, savedInstanceState)
        builder.setView(createdView)
        builder.setTitle(R.string.camera_preview)
        return builder.create()
    }

    override fun onStart() {
        super.onStart()
        val activity = requireActivity()
        Intent(activity, CameraService::class.java).also { intent ->
            activity.bindService(intent, cameraServiceConnection, Context.BIND_AUTO_CREATE)
        }
    }

    override fun onStop() {
        super.onStop()
        requireActivity().unbindService(cameraServiceConnection)
        _cameraService = null
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = DialogCameraPreviewBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private fun reinitPreview() {
       _cameraService?.updateCameraParameters()
    }

    private fun initializeWithService() {
        _cameraPreview = _cameraService!!.getPreview()
        _cameraService?.hookPreviewLifecycleObserver(this)
        logger.log { "init with service" }
        val minFocalLength = _cameraService?.getCameraMinFocalLength()
        val supportsManualFocus = minFocalLength != null && minFocalLength > 0f

        view?.apply {
            _cameraPreview?.setSurfaceProvider(binding.previewView.surfaceProvider)
            binding.manualFocusSlider.isGone = !(mainPreferences.manualAF && supportsManualFocus)
            binding.manualFocusCheckbox.isGone = !supportsManualFocus
            binding.manualFocusCheckbox.isChecked = supportsManualFocus && mainPreferences.manualAF
            binding.manualFocusCheckbox.setOnCheckedChangeListener { _, checked ->
                binding.manualFocusSlider.isGone = !checked
                mainPreferences.manualAF = checked
                reinitPreview()
            }

            if (supportsManualFocus) {
                binding.manualFocusSlider.valueTo = _cameraService!!.getCameraMinFocalLength() ?: 0f
                binding.manualFocusSlider.addOnChangeListener { _, value, fromUser ->
                    if (fromUser) {
                        mainPreferences.manualAFValue = value
                    }
                }

                binding.manualFocusSlider.addOnSliderTouchListener(object : OnSliderTouchListener {
                    @SuppressLint("RestrictedApi")
                    override fun onStartTrackingTouch(p0: Slider) {
                    }

                    @SuppressLint("RestrictedApi")
                    override fun onStopTrackingTouch(p0: Slider) {
                        // reset the preview
                        reinitPreview()
                    }
                })

                binding.manualFocusSlider.value = mainPreferences.manualAFValue

                // make the text also clickable
                binding.manualFocusText.setOnClickListener {
                    binding.manualFocusCheckbox.performClick()
                }
            }
        }
    }
}