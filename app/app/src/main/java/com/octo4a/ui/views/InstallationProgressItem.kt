package com.octo4a.ui.views

import android.animation.LayoutTransition
import android.content.Context
import android.graphics.Typeface
import android.util.AttributeSet
import android.util.Log
import android.view.LayoutInflater
import androidx.constraintlayout.widget.ConstraintLayout
import androidx.core.view.isGone
import com.octo4a.R
import com.octo4a.databinding.ViewInstallationItemBinding
import com.octo4a.repository.ServerStatus
import com.octo4a.utils.animatedAlpha
import com.octo4a.utils.getArchString

class InstallationProgressItem @JvmOverloads
constructor(private val ctx: Context, private val attributeSet: AttributeSet? = null, private val defStyleAttr: Int = 0)
    : ConstraintLayout(ctx, attributeSet, defStyleAttr) {

        private var _binding: ViewInstallationItemBinding? = null
    private val binding get() = _binding!!

    init {
        _binding = ViewInstallationItemBinding.inflate(LayoutInflater.from(context), this)
        layoutTransition = LayoutTransition()
    }

    var status: ServerStatus
        get() = ServerStatus.Stopped
        set(value) {
            binding.contentTextView.text = when (value) {
                ServerStatus.DownloadingBootstrap -> resources.getString(R.string.installation_step_downloading, getArchString())
                ServerStatus.ExtractingBootstrap -> resources.getString(R.string.installation_step_extracting, getArchString())
                ServerStatus.BootingUp -> resources.getString(R.string.installation_step_bootup)
                ServerStatus.Running -> resources.getString(R.string.installation_step_done)
                ServerStatus.InstallationError -> resources.getString(R.string.installation_error)
                else -> "Unknown status"
            }
        }

    var statusText: String
        get() = binding.contentTextView.text.toString()
        set(value) {
            binding.contentTextView.text = value
        }
    var isLoading: Boolean
        get() = false
        set(value) {
            binding.spinnerView.isGone = !value
            binding.doneIconView.isGone = value
            if (!value) {
                binding.contentTextView.animatedAlpha = 0.4F
                binding.contentTextView.typeface = Typeface.DEFAULT
            } else {
                binding.contentTextView.animatedAlpha = 1F
                binding.contentTextView.typeface = Typeface.DEFAULT_BOLD
            }
        }

    fun setUpcoming() {
        binding.spinnerView.isGone = true
        binding.doneIconView.isGone = true
        binding.contentTextView.animatedAlpha = 0.4F
        binding.contentTextView.typeface = Typeface.DEFAULT
    }

}