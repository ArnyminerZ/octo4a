package com.octo4a.ui

import android.Manifest
import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityOptionsCompat
import androidx.core.content.ContextCompat
import com.octo4a.R
import com.octo4a.camera.CameraEnumerationRepository
import com.octo4a.databinding.ActivityLandingBinding
import com.octo4a.databinding.BootstrapSpinnerViewBinding
import com.octo4a.repository.BootstrapRepository
import com.octo4a.service.OctoPrintService
import com.octo4a.utils.getOutputAsString
import com.octo4a.utils.isServiceRunning
import com.octo4a.utils.preferences.MainPreferences
import com.octo4a.viewmodel.BootstrapItem
import com.octo4a.viewmodel.InstallationViewModel
import org.koin.android.ext.android.inject
import org.koin.androidx.viewmodel.ext.android.viewModel
import java.io.File

class BootstrapSpinnerAdapter(context: Context, private val releases: List<BootstrapItem>):
    ArrayAdapter<BootstrapItem>(context, R.layout.bootstrap_spinner_view, releases) {
    override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
        return createViewFromResource(position, convertView, parent)
    }

    override fun getDropDownView(position: Int, convertView: View?, parent: ViewGroup): View {
        return createViewFromResource(position, convertView, parent)
    }

    private fun createViewFromResource(position: Int, convertView: View?, parent: ViewGroup): View {
        val binding = BootstrapSpinnerViewBinding.inflate(LayoutInflater.from(context), parent, false)
        val release = releases[position]
        binding.octoprintVersion.text = release.title

        var bootstrapVersionText = release.bootstrapVersion

        if (release.recommended) {
            bootstrapVersionText += " • recommended"
        } else if (release.prerelease) {
            bootstrapVersionText += " • prerelease"
        }
        binding.bootstrapVersion.text = bootstrapVersionText
        return binding.root
    }
}

class InitialActivity: AppCompatActivity() {
    private val bootstrapRepository: BootstrapRepository by inject()
    private val prefs: MainPreferences by inject()
    private val cameraEnumerationRepository: CameraEnumerationRepository by inject()
    private val installationViewModel: InstallationViewModel by viewModel()
    private val spinnerArrayAdapter: BootstrapSpinnerAdapter by lazy { BootstrapSpinnerAdapter(this, mutableListOf()) }

    private val directorySelectorLauncher = registerForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) {
            // Persist permission
            contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
            prefs.bootstrapDirectory = uri.toString()
            startApp()
        }
    }

    private var _binding: ActivityLandingBinding? = null
    private val binding get() = _binding!!

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        _binding = ActivityLandingBinding.inflate(layoutInflater)
        setContentView(binding.root)

        if (prefs.currentRelease.isNullOrBlank()) {
            prefs.currentRelease = "1.0.1"
        }

        supportActionBar?.hide()

        installationViewModel.bootstrapReleases.observe(this) {
            updateBootstrapSpinnerItems(it)
        }

        // Setup spinner's adapter
        spinnerArrayAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        binding.bootstrapVersionSpinner.adapter = spinnerArrayAdapter
        binding.bootstrapVersionSpinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener{
            override fun onNothingSelected(parent: AdapterView<*>?) {}
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                installationViewModel.selectBootstrapRelease(spinnerArrayAdapter.getItem(position)!!)
            }
        }

        prepareBootstrap()
    }

    private fun updateBootstrapSpinnerItems(releases: List<BootstrapItem>) {
        spinnerArrayAdapter.clear()
        spinnerArrayAdapter.addAll(releases)
        spinnerArrayAdapter.notifyDataSetChanged()

        val recommendedItem = releases.indexOfFirst { it.recommended }

        if (recommendedItem > -1) {
            binding.bootstrapVersionSpinner.setSelection(recommendedItem)
        }
    }

    private fun prepareBootstrap() {
        if (bootstrapRepository.isBootstrapInstalled) {
            checkWritePermissionAndRun()
        }

        cameraEnumerationRepository.enumerateCameras()
        binding.installButton.setOnClickListener {
            if (!isNetworkConnected()) {
                Toast.makeText(this, getString(R.string.missing_network), Toast.LENGTH_LONG).show()
            } else {
                checkWritePermissionAndRun()
            }
        }

        installationViewModel.fetchBootstrapReleases()
    }

    private fun checkWritePermissionAndRun() {
        if (prefs.bootstrapDirectory == null) {
            directorySelectorLauncher.launch(null)
            Toast.makeText(this, getString(R.string.select_directory), Toast.LENGTH_LONG).show()
        } else {
            startApp()
        }
    }

    private fun startApp() {
        if (!bootstrapRepository.isBootstrapInstalled) {
            if (!bootstrapRepository.isBootstrapInstallItemSelected) {
                Toast.makeText(this, getString(R.string.bootstrap_not_selected), Toast.LENGTH_LONG).show()
            } else {
                startOctoService()
                val intent = Intent(this, InstallationActivity::class.java)
                startActivity(intent)
                finish()
            }
        } else {
            startOctoService()
            val intent = Intent(this, MainActivity::class.java)
            startActivity(intent)
            finish()
        }
    }

    private fun isNetworkConnected(): Boolean {
        val cm = getSystemService(CONNECTIVITY_SERVICE) as ConnectivityManager
        return cm.activeNetworkInfo != null && cm.activeNetworkInfo?.isConnected == true
    }

    private fun startOctoService() {
        if (!isServiceRunning(OctoPrintService::class.java)) {
            val intent = Intent(this, OctoPrintService::class.java)
            startService(intent)
        }
    }
}