package com.example.autoclicker.presentation.dialog


import android.app.AlertDialog
import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.view.WindowManager
import android.widget.*
import com.example.autoclicker.R

fun showOverlaySettingsDialog(
    context: Context,
    onSave: (Int, String, String, String, Int) -> Unit
) {
    val inflater = LayoutInflater.from(context)
    val view = inflater.inflate(R.layout.setting_overlay , null)

    val editInterval = view.findViewById<EditText>(R.id.edit_interval)
    val spinnerUnit = view.findViewById<Spinner>(R.id.spinner_unit)

    val radioGroup = view.findViewById<RadioGroup>(R.id.radio_group)
    val editTimer = view.findViewById<EditText>(R.id.edit_timer)
    val editLoop = view.findViewById<EditText>(R.id.edit_loop)
    val layoutLoop = view.findViewById<View>(R.id.layout_loop)

    radioGroup.setOnCheckedChangeListener { _, checkedId ->
        editTimer.visibility = if (checkedId == R.id.radio_timer) View.VISIBLE else View.GONE
        layoutLoop.visibility = if (checkedId == R.id.radio_loop) View.VISIBLE else View.GONE
    }

    val dialog = AlertDialog.Builder(context)
        .setView(view)
        .setCancelable(true)
        .create()

    view.findViewById<Button>(R.id.button_cancel).setOnClickListener {
        dialog.dismiss()
    }

    view.findViewById<Button>(R.id.button_save).setOnClickListener {
        val interval = editInterval.text.toString().toIntOrNull() ?: 100
        val unit = spinnerUnit.selectedItem.toString()

        val selectedOption = when (radioGroup.checkedRadioButtonId) {
            R.id.radio_timer -> "Timer"
            R.id.radio_loop -> "Loop"
            else -> "Unlimited"
        }

        val countdown = editTimer.text.toString()
        val loopCount = editLoop.text.toString().toIntOrNull() ?: 100

        onSave(interval, unit, selectedOption, countdown, loopCount)
        dialog.dismiss()
    }

    dialog.window?.setType(WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY)
    dialog.show()
}
