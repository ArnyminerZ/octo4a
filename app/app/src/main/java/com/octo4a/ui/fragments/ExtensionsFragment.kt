package com.octo4a.ui.fragments

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.lifecycle.asLiveData
import com.octo4a.databinding.FragmentExtensionsBinding
import com.octo4a.repository.ExtensionsRepository
import com.octo4a.repository.OctoPrintHandlerRepository
import com.octo4a.ui.views.ExtensionView
import org.koin.android.ext.android.inject
import androidx.core.net.toUri

class ExtensionsFragment : Fragment() {
    val octoPrintHandlerRepository: OctoPrintHandlerRepository by inject()
    val extensionsRepository: ExtensionsRepository by inject()

    private var _binding: FragmentExtensionsBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?): View {
        _binding = FragmentExtensionsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        extensionsRepository.getValidExtensions()
        extensionsRepository.extensionsState.asLiveData().observe(viewLifecycleOwner) {
            binding.extensionsList.removeAllViews()
            it.forEach {
                val extensionView = ExtensionView(requireContext(), extensionsRepository)
                binding.extensionsList.addView(extensionView)
                extensionView.setExtensionDescription(it)
            }
        }

        binding.extensionsCard.setOnClickListener {
            val i = Intent(Intent.ACTION_VIEW)
            i.data = "https://github.com/feelfreelinux/octo4a/wiki/Extensions-system".toUri()
            startActivity(i)
        }
    }
}