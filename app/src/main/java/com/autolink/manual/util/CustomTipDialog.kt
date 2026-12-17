package com.autolink.manual.util

import android.app.Dialog
import android.content.Context
import android.os.Bundle
import android.view.*
import android.widget.Button
import android.widget.TextView
import androidx.fragment.app.DialogFragment
import com.autolink.multilanguage.R

class CustomTipDialog : DialogFragment() {

    private var message: String? = null
    private var leftText: String? = null
    private var rightText: String? = null

    private var leftCallback: (() -> Unit)? = null
    private var rightCallback: (() -> Unit)? = null

    companion object {
        fun newInstance(message: String,
                        leftText: String = "取消",
                        rightText: String = "确认"): CustomTipDialog {
            val d = CustomTipDialog()
            val args = Bundle()
            args.putString("message", message)
            args.putString("leftText", leftText)
            args.putString("rightText", rightText)
            d.arguments = args
            return d
        }
    }

    override fun onAttach(context: Context) {
        super.onAttach(context)
        arguments?.let {
            message = it.getString("message")
            leftText = it.getString("leftText")
            rightText = it.getString("rightText")
        }
    }

    fun setOnLeft(callback: (() -> Unit)?): CustomTipDialog {
        leftCallback = callback
        return this
    }

    fun setOnRight(callback: (() -> Unit)?): CustomTipDialog {
        rightCallback = callback
        return this
    }

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val builder = Dialog(requireContext(), theme)
        val inflater = requireActivity().layoutInflater
        val rootView = inflater.inflate(R.layout.dialog_custom_tip, null)

        val tvMessage = rootView.findViewById<TextView>(R.id.tv_message)
        val btnLeft = rootView.findViewById<Button>(R.id.btn_left)
        val btnRight = rootView.findViewById<Button>(R.id.btn_right)

        tvMessage.text = message
        btnLeft.text = leftText
        btnRight.text = rightText

        btnLeft.setOnClickListener {
            leftCallback?.invoke()
            dismissAllowingStateLoss()
        }
        btnRight.setOnClickListener {
            rightCallback?.invoke()
            dismissAllowingStateLoss()
        }

        builder.setContentView(rootView)
        builder.window?.setBackgroundDrawableResource(android.R.color.transparent)
        return builder
    }

    override fun onStart() {
        super.onStart()
        val window = dialog?.window ?: return
        window.setBackgroundDrawableResource(android.R.color.transparent)
        // 关键点：从资源文件获取宽高，确保适配不同模式
        val width = resources.getDimensionPixelSize(R.dimen.dialog_panel_w)
        val height = resources.getDimensionPixelSize(R.dimen.dialog_panel_h)
        window.setLayout(width, height)
    }
}