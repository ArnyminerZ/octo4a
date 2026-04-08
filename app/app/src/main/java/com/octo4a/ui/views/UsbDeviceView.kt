package com.octo4a.ui.views

import android.animation.LayoutTransition
import android.content.Context
import android.os.Build
import android.util.AttributeSet
import android.view.LayoutInflater
import android.widget.Toast
import androidx.constraintlayout.widget.ConstraintLayout
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.octo4a.R
import com.octo4a.databinding.SelectDriverBottomSheetBinding
import com.octo4a.databinding.ViewUsbDevicesItemBinding
import com.octo4a.serial.ConnectedUsbDevice
import com.octo4a.serial.SerialDriverClass
import com.octo4a.serial.VirtualSerialDriver
import com.octo4a.serial.getCustomPrinterProber

class UsbDeviceView @JvmOverloads
constructor(private val ctx: Context, private val vsp: VirtualSerialDriver, private val attributeSet: AttributeSet? = null, private val defStyleAttr: Int = 0)
    : ConstraintLayout(ctx, attributeSet, defStyleAttr) {

    private val prober by lazy { getCustomPrinterProber() }

    private var _binding: ViewUsbDevicesItemBinding? = null
    private val binding get() = _binding!!

    init {
        _binding = ViewUsbDevicesItemBinding.inflate(LayoutInflater.from(context), this)
        layoutTransition = LayoutTransition()
    }

    fun drawDriverInfo(usbDevice: ConnectedUsbDevice) {
        val driverText = when (usbDevice.driverClass) {
            SerialDriverClass.CDC -> "CDC"
            SerialDriverClass.CH341 -> "CH341"
            SerialDriverClass.PROLIFIC -> "Prolific"
            SerialDriverClass.FTDI -> "FTDI"
            SerialDriverClass.CP21XX -> "CP21xx"
            SerialDriverClass.UNKNOWN -> "Unknown"
        }

        binding.serialDriverText.text = driverText + " " + context.getString(R.string.serial_driver)
        if (!usbDevice.autoDetect) {
            binding.serialDriverText.text = binding.serialDriverText.text.toString() + context.getString(R.string.tap_to_select)
        }
    }

    fun setUsbDevice(usbDevice: ConnectedUsbDevice) {
        binding.vidPidText.text = "VID " + usbDevice.vendorId.toString(16) + " / PID " + usbDevice.productId.toString(16)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            binding.titleText.text = usbDevice.device.productName
        }

        drawDriverInfo(usbDevice)
        binding.selectCheckbox.isChecked = usbDevice.isSelected
        binding.selectCheckbox.setOnCheckedChangeListener { _, checked ->
            if (checked) {
                if (usbDevice.driverClass != SerialDriverClass.UNKNOWN) {
                    vsp.tryToSelectDevice(usbDevice)
                } else {
                    binding.selectCheckbox.isChecked = false
                    Toast.makeText(context, context.getString(R.string.requesting_usb_permission), Toast.LENGTH_LONG).show()
                }
            } else {
                binding.selectCheckbox.isChecked = true
            }
        }


        setOnClickListener {
            openBottomSheet(usbDevice)
        }
    }

    fun openBottomSheet(usbDevice: ConnectedUsbDevice) {
        if (usbDevice.autoDetect) {
            return
        }
        val bottomSheetDialog = BottomSheetDialog(context)
        val binding = SelectDriverBottomSheetBinding.inflate(LayoutInflater.from(context))
        bottomSheetDialog.setContentView(binding.root)


        binding.apply {
            ftdi.setOnClickListener {
                usbDevice.driverClass = SerialDriverClass.FTDI
                drawDriverInfo(usbDevice)
                vsp.tryToSelectDevice(usbDevice)
                bottomSheetDialog.dismiss()
            }

            cp21xx.setOnClickListener {
                usbDevice.driverClass = SerialDriverClass.CP21XX
                drawDriverInfo(usbDevice)
                vsp.tryToSelectDevice(usbDevice)
                bottomSheetDialog.dismiss()
            }

            prolific.setOnClickListener {
                usbDevice.driverClass = SerialDriverClass.PROLIFIC
                drawDriverInfo(usbDevice)
                vsp.tryToSelectDevice(usbDevice)
                bottomSheetDialog.dismiss()
            }

            cdcAcm.setOnClickListener {
                usbDevice.driverClass = SerialDriverClass.CDC
                drawDriverInfo(usbDevice)
                vsp.tryToSelectDevice(usbDevice)
                bottomSheetDialog.dismiss()
            }

            ch341.setOnClickListener {
                usbDevice.driverClass = SerialDriverClass.CH341
                drawDriverInfo(usbDevice)
                vsp.tryToSelectDevice(usbDevice)
                bottomSheetDialog.dismiss()
            }
        }
        bottomSheetDialog.show()
    }
}