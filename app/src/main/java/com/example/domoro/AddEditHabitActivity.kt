package com.example.domoro

import android.app.DatePickerDialog
import android.os.Bundle
import android.widget.ArrayAdapter
import androidx.appcompat.app.AppCompatActivity
import com.example.domoro.databinding.ActivityAddEditHabitBinding
import java.util.*

class AddEditHabitActivity : AppCompatActivity() {

    // View binding for the layout
    private lateinit var binding: ActivityAddEditHabitBinding
    // Shared preferences helper
    private lateinit var prefs: Prefs
    // Holds the habit ID if we are editing an existing one
    private var editingHabitId: String? = null
    // Holds the current habit object being edited
    private var currentHabit: Habit? = null
    // Calendar for start date
    private var startCal = Calendar.getInstance()
    // Calendar for end date (nullable)
    private var endCal: Calendar? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAddEditHabitBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Initialize shared preferences
        prefs = Prefs(this)
        // Get the habit ID passed through intent (if editing)
        editingHabitId = intent.getStringExtra("habitId")

        // If editing an existing habit
        if (editingHabitId != null) {
            title = getString(R.string.edit_habit)
            loadHabit(editingHabitId!!)
        } else {
            // If adding a new habit
            title = getString(R.string.add_habit)
            // Default frequency: Daily
            binding.toggleFrequency.check(R.id.btnDaily)
            // Default evaluation type: Yes/No
            binding.toggleEvaluation.check(R.id.btnYesNo)
        }

        // Setup UI components and listeners
        setupCategorySpinner()
        setupEvaluationButtons()
        setupDatePickers()
        setupSave()
        setupDeleteVisibility()
    }

    // Sets up the dropdown list (spinner) for habit categories
    private fun setupCategorySpinner() {
        val categories = listOf(
            getString(R.string.health),
            getString(R.string.personal_growth),
            getString(R.string.entertainment),
            getString(R.string.mindfulness)
        )

        // Adapter for spinner dropdown
        val adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, categories).apply {
            setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        }
        binding.spinnerCategory.adapter = adapter
    }

    // Loads an existing habit’s details for editing
    private fun loadHabit(id: String) {
        val list = prefs.loadHabits() // Load saved habits
        val h = list.find { it.id == id } ?: return // Find habit by ID
        currentHabit = h

        // Fill existing details into UI
        binding.etName.setText(h.name)

        // Select the right category in spinner
        val pos = (binding.spinnerCategory.adapter as ArrayAdapter<String>).getPosition(h.category)
        if (pos >= 0) binding.spinnerCategory.setSelection(pos)

        // Set start date
        startCal.timeInMillis = h.startDateMillis
        binding.tvStartDate.text = android.text.format.DateFormat.format("MMM dd, yyyy", startCal)

        // Enable/disable end date section
        binding.switchEndDate.isChecked = h.endDateEnabled
        if (h.endDateEnabled) {
            binding.layoutEndDate.visibility = android.view.View.VISIBLE
        }
        if (h.endDateMillis != null) {
            endCal = Calendar.getInstance().apply { timeInMillis = h.endDateMillis!! }
            binding.tvEndDate.text = android.text.format.DateFormat.format("MMM dd, yyyy", endCal)
        }

        // Select correct frequency button
        when (h.frequency) {
            Habit.Frequency.DAILY -> binding.toggleFrequency.check(R.id.btnDaily)
            Habit.Frequency.WEEKLY -> binding.toggleFrequency.check(R.id.btnWeekly)
            Habit.Frequency.MONTHLY -> binding.toggleFrequency.check(R.id.btnMonthly)
        }

        // Select correct evaluation type and show/hide numeric input
        when (h.evaluation) {
            Habit.EvaluationType.YES_NO -> {
                binding.toggleEvaluation.check(R.id.btnYesNo)
                binding.layoutNumericTarget.visibility = android.view.View.GONE
            }
            Habit.EvaluationType.NUMERIC -> {
                binding.toggleEvaluation.check(R.id.btnNumeric)
                binding.layoutNumericTarget.visibility = android.view.View.VISIBLE
            }
        }

        // Set numeric target if available
        binding.etNumericTarget.setText(h.numericTarget?.toString() ?: "")
    }

    // Handles toggle button changes for evaluation type (Yes/No or Numeric)
    private fun setupEvaluationButtons() {
        binding.toggleEvaluation.addOnButtonCheckedListener { group, checkedId, isChecked ->
            if (isChecked) {
                when (checkedId) {
                    R.id.btnYesNo -> {
                        // Hide numeric input
                        binding.layoutNumericTarget.visibility = android.view.View.GONE
                    }
                    R.id.btnNumeric -> {
                        // Show numeric input
                        binding.layoutNumericTarget.visibility = android.view.View.VISIBLE
                    }
                }
            }
        }
    }

    // Sets up start and end date pickers
    private fun setupDatePickers() {
        // Show calendar for start date
        binding.tvStartDate.setOnClickListener {
            showDatePicker(startCal) { updatedCal ->
                startCal.timeInMillis = updatedCal.timeInMillis
                binding.tvStartDate.text = android.text.format.DateFormat.format("MMM dd, yyyy", startCal)
            }
        }

        // Toggle for enabling/disabling end date
        binding.switchEndDate.setOnCheckedChangeListener { _, checked ->
            binding.layoutEndDate.visibility = if (checked) android.view.View.VISIBLE else android.view.View.GONE
            if (checked && endCal == null) {
                // Default end date = one month ahead
                endCal = Calendar.getInstance().apply {
                    add(Calendar.MONTH, 1)
                }
                binding.tvEndDate.text = android.text.format.DateFormat.format("MMM dd, yyyy", endCal)
            }
        }

        // Show calendar for end date
        binding.tvEndDate.setOnClickListener {
            val cal = endCal ?: Calendar.getInstance().apply { add(Calendar.MONTH, 1) }
            showDatePicker(cal) { updatedCal ->
                endCal = updatedCal
                binding.tvEndDate.text = android.text.format.DateFormat.format("MMM dd, yyyy", endCal)
            }
        }
    }

    // Generic date picker function
    private fun showDatePicker(initialDate: Calendar, onDateSelected: (Calendar) -> Unit) {
        DatePickerDialog(
            this,
            { _, year, month, day ->
                val selectedCal = Calendar.getInstance().apply {
                    set(year, month, day)
                }
                onDateSelected(selectedCal)
            },
            initialDate.get(Calendar.YEAR),
            initialDate.get(Calendar.MONTH),
            initialDate.get(Calendar.DAY_OF_MONTH)
        ).apply {
            datePicker.minDate = System.currentTimeMillis() - 1000 // Allows selecting past dates
            show()
        }
    }

    // Handles saving the habit (new or edited)
    private fun setupSave() {
        binding.btnSave.setOnClickListener {
            val name = binding.etName.text.toString().trim()
            if (name.isEmpty()) {
                binding.etName.error = "Habit name is required"
                return@setOnClickListener
            }

            val category = binding.spinnerCategory.selectedItem as? String ?: getString(R.string.health)

            // Determine selected frequency
            val freq = when (binding.toggleFrequency.checkedButtonId) {
                R.id.btnDaily -> Habit.Frequency.DAILY
                R.id.btnWeekly -> Habit.Frequency.WEEKLY
                R.id.btnMonthly -> Habit.Frequency.MONTHLY
                else -> Habit.Frequency.DAILY
            }

            // Determine selected evaluation type
            val eval = when (binding.toggleEvaluation.checkedButtonId) {
                R.id.btnYesNo -> Habit.EvaluationType.YES_NO
                R.id.btnNumeric -> Habit.EvaluationType.NUMERIC
                else -> Habit.EvaluationType.YES_NO
            }

            // Validate numeric target if numeric evaluation selected
            val numericTarget = if (eval == Habit.EvaluationType.NUMERIC) {
                val targetText = binding.etNumericTarget.text.toString()
                if (targetText.isBlank()) {
                    binding.etNumericTarget.error = "Daily goal is required for numeric evaluation"
                    return@setOnClickListener
                }
                targetText.toIntOrNull()?.takeIf { it > 0 } ?: run {
                    binding.etNumericTarget.error = "Please enter a valid number"
                    return@setOnClickListener
                }
            } else null

            // Load existing habits list
            val list = prefs.loadHabits()

            if (currentHabit != null) {
                // Update existing habit details
                currentHabit!!.apply {
                    this.name = name
                    this.category = category
                    this.startDateMillis = startCal.timeInMillis
                    this.endDateEnabled = binding.switchEndDate.isChecked
                    this.endDateMillis = if (binding.switchEndDate.isChecked) endCal?.timeInMillis else null
                    this.frequency = freq
                    this.evaluation = eval
                    this.numericTarget = numericTarget
                }

                // Replace old habit in list
                val idx = list.indexOfFirst { it.id == currentHabit!!.id }
                if (idx >= 0) list[idx] = currentHabit!!
            } else {
                // Create a new habit and add to list
                val newHabit = Habit(
                    name = name,
                    category = category,
                    startDateMillis = startCal.timeInMillis,
                    endDateEnabled = binding.switchEndDate.isChecked,
                    endDateMillis = if (binding.switchEndDate.isChecked) endCal?.timeInMillis else null,
                    frequency = freq,
                    evaluation = eval,
                    numericTarget = numericTarget
                )
                list.add(newHabit)
            }

            // Save updated list of habits
            prefs.saveHabits(list)
            finish() // Close activity
        }
    }

    // Handles showing/hiding and functionality of delete button
    private fun setupDeleteVisibility() {
        if (currentHabit != null) {
            // Show delete button if editing an existing habit
            binding.btnDelete.visibility = android.view.View.VISIBLE
            binding.btnDelete.setOnClickListener {
                val list = prefs.loadHabits()
                // Remove current habit by ID
                list.removeAll { it.id == currentHabit!!.id }
                prefs.saveHabits(list)
                finish()
            }
        } else {
            // Hide delete button when creating a new habit
            binding.btnDelete.visibility = android.view.View.GONE
        }
    }
}
