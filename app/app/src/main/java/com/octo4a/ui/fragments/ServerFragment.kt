package com.octo4a.ui.fragments

import android.app.ActivityManager
import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.content.Intent.FLAG_ACTIVITY_NEW_TASK
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.camera.core.Preview
import androidx.core.view.isGone
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.asLiveData
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.octo4a.R
import com.octo4a.camera.CameraService
import com.octo4a.databinding.FragmentServerBinding
import com.octo4a.repository.GithubRelease
import com.octo4a.repository.LoggerRepository
import com.octo4a.repository.ServerStatus
import com.octo4a.serial.VirtualSerialDriver
import com.octo4a.ui.InitialActivity
import com.octo4a.ui.WebinterfaceActivity
import com.octo4a.ui.views.UsbDeviceView
import com.octo4a.utils.ManualLifecycleOwner
import com.octo4a.utils.preferences.MainPreferences
import com.octo4a.viewmodel.IPAddressType
import com.octo4a.viewmodel.NetworkStatusViewModel
import com.octo4a.viewmodel.StatusViewModel
import org.koin.android.ext.android.inject
import androidx.core.net.toUri
import org.koin.androidx.viewmodel.ext.android.viewModel


class ServerFragment : Fragment() {
    class PreviewViewModel : ViewModel() {
        var visible: Boolean = false
        var preview: Preview? = null
        var lifecycle: ManualLifecycleOwner? = null
    }

    private val statusViewModel: StatusViewModel by viewModel()
    private val networkStatusViewModel: NetworkStatusViewModel by viewModel()
    private var _cameraService: CameraService? = null
    private lateinit var _previewViewModel: PreviewViewModel // needed to handle screen rotation while preview window up
    private val vspDriver: VirtualSerialDriver by inject()
    private val mainPreferences: MainPreferences by inject()
    private val logger: LoggerRepository by inject()

    private var _binding: FragmentServerBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        _binding = FragmentServerBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onStart() {
        super.onStart()
        networkStatusViewModel.scanIPAddresses()
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        statusViewModel.updateAvailable.observe(viewLifecycleOwner) {
            logger.log(this) { "Update available" }
            showUpdateDialog(it)
        }

        _previewViewModel = ViewModelProvider(this).get(PreviewViewModel::class.java)
        if (_previewViewModel.visible) {
            showPreviewDialog()
        }

        vspDriver.connectedDevices.asLiveData().observe(viewLifecycleOwner) { devices ->
            binding.usbDevicesList.removeAllViews()
            devices.forEach {
                val usbDeviceView = UsbDeviceView(requireContext(), vspDriver)
                binding.usbDevicesList.addView(usbDeviceView)
                usbDeviceView.setUsbDevice(it)
            }
        }

        statusViewModel.usbStatus.observe(viewLifecycleOwner) {
            if (it.isAttached) {
                binding.connectionStatus.title = getString(R.string.connection_connected)
                binding.connectionStatus.subtitle = it.port
            } else {
                binding.connectionStatus.title = getString(R.string.connection_not_connected)
                binding.connectionStatus.subtitle = getString(R.string.connection_otg_cable)
            }
        }

        binding.camServerStatus.setOnClickListener {
            if (statusViewModel.cameraStatus.value == true) {
                showPreviewDialog()
            }
        }

        binding.serverStatus.setOnClickListener {
            if (statusViewModel.serverStatus.value == ServerStatus.Running) {
                openWebInterface()
            }
        }

        statusViewModel.cameraStatus.observe(viewLifecycleOwner) {
            if (it) {
                binding.camServerStatus.title = getString(R.string.camserver_running)
                binding.camServerStatus.subtitle = getString(R.string.camserver_status_tap)
            } else {
                binding.camServerStatus.title = getString(R.string.camserver_disabled)
                binding.camServerStatus.subtitle = getString(R.string.camserver_enable)
            }
        }

        statusViewModel.serverStatus.observe(viewLifecycleOwner) {
            when (it) {
                ServerStatus.Running -> {
                    binding.serverStatus.setDrawableAndColor(
                        R.drawable.ic_stop_24px,
                        android.R.color.holo_red_light
                    )
                    binding.serverStatus.title = resources.getString(R.string.status_running)
                    binding.serverStatus.onActionClicked = {
                        statusViewModel.stopServer()
                    }
//                    serverStatus.subtitle = statusViewModel.getServerAddress()
                    binding.serverStatus.showIpAddresses = true
                }

                ServerStatus.BootingUp -> {
                    binding.serverStatus.title = resources.getString(R.string.status_starting)
                    binding.serverStatus.subtitle = resources.getString(R.string.status_starting_subtitle)
                    binding.serverStatus.showIpAddresses = false
                }

                ServerStatus.ShuttingDown -> {
                    binding.serverStatus.title = resources.getString(R.string.status_shutting_down)
                    binding.serverStatus.subtitle =
                        resources.getString(R.string.status_shutting_down_subtitle)
                    binding.serverStatus.showIpAddresses = false
                }

                ServerStatus.Stopped -> {
                    binding.serverStatus.setDrawableAndColor(
                        R.drawable.ic_play_arrow_24px,
                        R.color.iconGreen
                    )
                    binding.serverStatus.title = resources.getString(R.string.status_stopped)
                    binding.serverStatus.subtitle = resources.getString(R.string.status_stopped_start)
                    binding.serverStatus.onActionClicked = {
                        statusViewModel.startServer()
                    }
                    binding.serverStatus.showIpAddresses = false
                }

                ServerStatus.Corrupted -> {
                    binding.serverStatus.setDrawableAndColor(
                        R.drawable.ic_baseline_heart_broken_24,
                        android.R.color.holo_red_light
                    )
                    binding.serverStatus.title = getString(R.string.installation_corrupt)
                    binding.serverStatus.subtitle = getString(R.string.tap_to_reinstall)
                    binding.serverStatus.onActionClicked = {
                        clearDataAndRestartApp()
                    }
                    binding.serverStatus.showIpAddresses = false
                }

                else -> {}
            }
            binding.serverStatus.actionProgressbar?.isGone = !it.progress
            binding.serverStatus.actionButton?.isGone = it.progress
            if (it == ServerStatus.Running) {
                binding.serverStatus.setOnClickListener {
                    openWebInterface()
                }
            } else {
                binding.serverStatus.setOnClickListener(null)
            }
        }

        networkStatusViewModel.ipAddresses.observe(viewLifecycleOwner) {
            Log.d("ServerFragment", "IP addresses: ${it.joinToString(", ") { it.address }} }}")
            binding.serverStatus.ipAddresses = it.map { it.copy(port = "5000") }.toTypedArray()
            val hasNoLocalNetwork = it.isEmpty() || it.all { it.type == IPAddressType.Cellular }
            if (hasNoLocalNetwork) {
                binding.serverStatus.warning = getString(R.string.no_local_network)
            } else {
                binding.serverStatus.warning = ""
            }
        }

        // Fetch autoupdater
        statusViewModel.checkUpdateAvailable()
    }


    private fun showUpdateDialog(update: GithubRelease) {
        if (update.tagName != mainPreferences.updateDismissed) {
            MaterialAlertDialogBuilder(requireContext())
                .setTitle(getString(R.string.update_available))
                .setMessage(getString(R.string.update_available_message).format(update.tagName))
                .setPositiveButton(getString(R.string.action_download)) { dialog, _ ->
                    val i = Intent(Intent.ACTION_VIEW)
                    i.data = update.htmlUrl.toUri()
                    startActivity(i)
                    dialog.dismiss()
                }
                .setNegativeButton(getString(R.string.action_later)) { dialog, _ ->
                    dialog.dismiss()
                    mainPreferences.updateDismissed = update.tagName
                }
                .show()
        }
    }

    private fun openWebInterface() {
        startActivity(Intent(context, WebinterfaceActivity::class.java))
    }

    private fun showPreviewDialog() {
        logger.log(this) { "showPreviewDialog" }
        CameraPreviewDialogFragment().show(childFragmentManager, "CameraPreviewDialogFragment")
    }

    private fun clearDataAndRestartApp() {
        val builder = AlertDialog.Builder(context)
        builder.apply {
            setTitle(getString(R.string.reinstall_dialog_title))
            setMessage(R.string.app_will_restart_to_clear)
            setNegativeButton(getString(R.string.reinstall_dialog_dismiss)) { dialog, id ->

            }
            setPositiveButton(getString(R.string.reinstall_dialog_continue)) { dialog, id ->
                try {
                    // clearing app data
                    val packageName = requireActivity().applicationContext.packageName
                    val runtime = Runtime.getRuntime()
                    runtime.exec("pm clear $packageName")

                    // restart the app
                    val intent = Intent(context, InitialActivity::class.java)
                    intent.addFlags(FLAG_ACTIVITY_NEW_TASK)
                    requireActivity().startActivity(intent)

                    Runtime.getRuntime().exit(0)
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
        }
        val dialog = builder.create()
        dialog.show()

    }
}