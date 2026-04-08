package com.octo4a.ui.views

import android.content.Context
import android.graphics.PorterDuff
import android.util.AttributeSet
import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.ProgressBar
import androidx.annotation.ColorInt
import androidx.annotation.ColorRes
import androidx.annotation.DrawableRes
import androidx.constraintlayout.widget.ConstraintLayout
import androidx.core.content.ContextCompat
import androidx.core.content.withStyledAttributes
import androidx.core.view.setPadding
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.octo4a.R
import com.octo4a.databinding.ViewStatusCardBinding
import com.octo4a.repository.ServerStatus
import com.octo4a.viewmodel.IPAddress

class IPAddressListAdapter(private val dataSet: Array<IPAddress>) :
    RecyclerView.Adapter<IPAddressListAdapter.ViewHolder>() {
    class ViewHolder(val ipAddressView: IPAddressView) : RecyclerView.ViewHolder(ipAddressView) {}

    override fun onCreateViewHolder(viewGroup: ViewGroup, viewType: Int): ViewHolder {
        val view = IPAddressView(viewGroup.context)
        return ViewHolder(view)
    }

    override fun getItemCount(): Int {
        return dataSet.size
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.ipAddressView.ipAddress = dataSet[position]
    }
}

class StatusView @JvmOverloads
constructor(
    private val ctx: Context,
    private val attributeSet: AttributeSet? = null,
    private val defStyleAttr: Int = 0
) : ConstraintLayout(ctx, attributeSet, defStyleAttr) {

    var onActionClicked: () -> Unit = {}

    private var _binding: ViewStatusCardBinding? = null
    private val binding get() = _binding!!

    val actionProgressbar: ProgressBar? get() = _binding?.actionProgressbar
    val actionButton: ImageButton? get() = _binding?.actionButton

    init {
        _binding = ViewStatusCardBinding.inflate(LayoutInflater.from(context), this)
        setPadding(12)
        attributeSet?.apply {
            val styledAttributes =
                context.obtainStyledAttributes(this, R.styleable.StatusView, 0, 0)
            val titleValue = styledAttributes.getString(R.styleable.StatusView_title)
            val subtitleValue = styledAttributes.getString(R.styleable.StatusView_subtitle)
            val icon = styledAttributes.getDrawable(R.styleable.StatusView_icon)
            val iconColor = styledAttributes.getColor(R.styleable.StatusView_iconColor, 0)

            val backgroundDrawable = ContextCompat.getDrawable(context, R.drawable.circle_drawable)
            backgroundDrawable!!.setColorFilter(iconColor, PorterDuff.Mode.SRC_ATOP)
            binding.iconCircle.background = backgroundDrawable

            binding.iconView.setImageDrawable(icon)
            binding.titleText.text = titleValue
            binding.subtitleText.text = subtitleValue
            styledAttributes.recycle()
            binding.ipAddressList.adapter = IPAddressListAdapter(arrayOf())
            binding.ipAddressList.layoutManager = LinearLayoutManager(context)
        }

        binding.actionButton.setOnClickListener {
            onActionClicked()
        }
    }

    fun setDrawableAndColor(@DrawableRes resource: Int, @ColorRes colorRes: Int) {
        val backgroundDrawable = ContextCompat.getDrawable(context, resource)
        val color = ContextCompat.getColor(context, colorRes);
        backgroundDrawable!!.setColorFilter(color, PorterDuff.Mode.SRC_ATOP)
        binding.actionButton.background = backgroundDrawable
    }

    var title: String
        get() = ""
        set(value) {
            binding.titleText.text = value
        }

    var subtitle: String
        get() = ""
        set(value) {
            binding.subtitleText.text = value
        }
    var showIpAddresses: Boolean
        get() = false
        set(value) {
            if (value) {
                binding.ipAddressList.visibility = VISIBLE
                binding.subtitleText.visibility = GONE
                binding.warningText.visibility = if (binding.warningText.text.isEmpty()) GONE else VISIBLE
            } else {
                binding.ipAddressList.visibility = GONE
                binding.subtitleText.visibility = VISIBLE
                binding.warningText.visibility = GONE
            }
        }

    var ipAddresses: Array<IPAddress>
        get() = arrayOf()
        set(value) {
            binding.ipAddressList.adapter = IPAddressListAdapter(value)
        }
    var warning: String
        get() = ""
        set(value) {
            binding.warningText.text = value
            binding.warningText.visibility = if (value.isEmpty() || binding.ipAddressList.visibility != VISIBLE) GONE else VISIBLE
        }
}


