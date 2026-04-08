package com.octo4a.ui.fragments

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import com.octo4a.R
import com.octo4a.databinding.FragmentAboutBinding
import com.octo4a.repository.BootstrapRepository
import org.koin.android.ext.android.inject
import androidx.core.net.toUri

class AboutFragment : Fragment() {
    private val bootstrapRepository: BootstrapRepository by inject()

    private var _binding: FragmentAboutBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?): View? {
        _binding = FragmentAboutBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val pInfo = requireContext().packageManager.getPackageInfo(requireContext().packageName, 0)
        val version = pInfo.versionName
        val bootstrapVersion = bootstrapRepository.bootstrapVersion

        binding.appVersionText.text = "octo4a build $version • $bootstrapVersion"

        binding.joinTelegramButton.setOnClickListener {
            openWebsite("https://t.me/octo4achat")
        }

        binding.donateButton.setOnClickListener {
            openWebsite("https://paypal.me/feelfreelinux")
        }

        binding.appProjectButton.setOnClickListener {
            openWebsite("https://github.com/feelfreelinux/octo4a")
        }
    }

    fun openWebsite(url: String) {
        val i = Intent(Intent.ACTION_VIEW)
        i.data = url.toUri()
        startActivity(i)
    }
}