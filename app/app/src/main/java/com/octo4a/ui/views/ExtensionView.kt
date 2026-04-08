package com.octo4a.ui.views

import android.content.Context
import android.util.AttributeSet
import android.view.LayoutInflater
import androidx.constraintlayout.widget.ConstraintLayout
import com.octo4a.databinding.ExtensionViewBinding
import com.octo4a.repository.ExtensionStatus
import com.octo4a.repository.ExtensionsRepository
import com.octo4a.repository.RegisteredExtension

class ExtensionView @JvmOverloads
constructor(private val ctx: Context, private val extensionsRepository: ExtensionsRepository, private val attributeSet: AttributeSet? = null, private val defStyleAttr: Int = 0)
    : ConstraintLayout(ctx, attributeSet, defStyleAttr) {

    var onActionClicked: () -> Unit = {}

    private var _binding: ExtensionViewBinding? = null
    private val binding get() = _binding!!

    init {
        _binding = ExtensionViewBinding.inflate(LayoutInflater.from(context), this)
    }

    fun setExtensionDescription(extensionInfo: RegisteredExtension) {
        binding.titleText.text = extensionInfo.title

        val status = when (extensionInfo.status) {
            ExtensionStatus.Stopped -> " (stopped)"
            ExtensionStatus.Running -> " (running)"
            else -> " (crashed)"
        }

        binding.subtitleText.text = extensionInfo.description + status


        binding.extensionEnabled.isChecked = extensionsRepository.getExtensionSettings(extensionInfo.name)?.enabled ?: false
        binding.extensionEnabled.setOnCheckedChangeListener { _, checked ->
            extensionsRepository.modifyExtensionSetting(extensionInfo.name, checked)
        }
    }
}