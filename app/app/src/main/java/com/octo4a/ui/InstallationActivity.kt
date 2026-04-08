package com.octo4a.ui

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.View
import android.view.WindowManager
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.res.ResourcesCompat
import com.octo4a.R
import com.octo4a.databinding.ActivityInstallationProgressBinding
import com.octo4a.service.OctoPrintService
import com.octo4a.repository.ServerStatus
import com.octo4a.repository.getInstallationProgress
import com.octo4a.ui.fragments.TerminalSheetDialog
import com.octo4a.ui.views.InstallationProgressItem
import com.octo4a.viewmodel.InstallationViewModel
import org.koin.androidx.viewmodel.ext.android.viewModel

class InstallationActivity : AppCompatActivity() {
    private val installationViewModel: InstallationViewModel by viewModel()

    private lateinit var binding: ActivityInstallationProgressBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Inflate the layout
        binding = ActivityInstallationProgressBinding.inflate(layoutInflater)
        setContentView(binding.root)

        supportActionBar?.hide()

        setContentView(R.layout.activity_installation_progress)
        window.setFlags(
            WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS
        )

        installationViewModel.serverStatus.observe(this) {
            if(it == ServerStatus.InstallationError) {
                binding.progressTextView.text = "FATAL ERROR"
                binding.progressTextView.textSize = 32.0f
            } else {
                binding.progressTextView.text = "${it.getInstallationProgress()}%"
            }
            setItemsState(it)
            //continueButton.isEnabled = it == ServerStatus.Running
        }

        installationViewModel.installErrorDescription.observe(this) {
            binding.errorContentsTextView.text = it
        }

        installationViewModel.bootstrapDownloadProgress.observe(this) {
            binding.bootstrapItem.statusText = resources.getString(R.string.installation_step_downloading, "$it%")
        }

        binding.continueButton.setOnClickListener {
            stopService(Intent(this, OctoPrintService::class.java))
            val intent = Intent(this, InitialActivity::class.java)
            startActivity(intent)
        }

        binding.logsButton.setOnClickListener {
            val logsFragment = TerminalSheetDialog()
            logsFragment.show(supportFragmentManager, logsFragment.tag)
        }
        binding.seeLogsButton.setOnClickListener {
            val logsFragment = TerminalSheetDialog()
            logsFragment.show(supportFragmentManager, logsFragment.tag)
        }
        binding.clearDataAndRestart.setOnClickListener{
            try {
                // clearing app data
                val packageName = applicationContext.packageName
                val runtime = Runtime.getRuntime()
                runtime.exec("pm clear $packageName")

                Runtime.getRuntime().exit(0)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    private fun setItemsState(status: ServerStatus) {
        if(status == ServerStatus.InstallationError) {
            binding.progressList.visibility = View.GONE
            binding.errorWrapper.visibility = View.VISIBLE
            binding.mainInstallationLayout.background = ResourcesCompat.getDrawable(resources, R.drawable.red_gradient, theme)
        } else {
            binding.progressList.visibility = View.VISIBLE
            binding.errorWrapper.visibility = View.GONE
            binding.mainInstallationLayout.background = ResourcesCompat.getDrawable(resources, R.drawable.green_gradient, theme)
        }
        binding.bootstrapItem.setStatus(status, ServerStatus.DownloadingBootstrap)
        binding.extractingItem.setStatus(status, ServerStatus.ExtractingBootstrap)
        binding.bootingOctoprintItem.setStatus(status, ServerStatus.BootingUp)
        binding.installationCompleteItem.setStatus(status, ServerStatus.Running)
    }

    private fun InstallationProgressItem.setStatus(currentStatus: ServerStatus, requiredStatus: ServerStatus) {
        status = requiredStatus
        isLoading = currentStatus.value <= requiredStatus.value
        if (currentStatus.value < requiredStatus.value) {
            setUpcoming()
        }

        if (currentStatus == ServerStatus.Running) {
            isLoading = false
        }
    }
}