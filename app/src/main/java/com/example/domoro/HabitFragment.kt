package com.example.domoro

// Import necessary Android and Kotlin libraries
import android.app.AlertDialog
import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.domoro.databinding.FragmentHabitsBinding
import com.google.android.material.button.MaterialButton
import com.google.android.material.progressindicator.CircularProgressIndicator
import java.text.SimpleDateFormat
import java.util.*

// Fragment that displays the list of habits and weekly progress
class HabitFragment : Fragment() {

    // Variables to store title mode, binding, shared preferences, and data
    private var titleMode: String? = null
    private var _binding: FragmentHabitsBinding? = null
    private val binding get() = _binding!!
    private lateinit var prefs: Prefs
    private lateinit var habits: MutableList<Habit>
    private lateinit var progressData: MutableMap<String, MutableMap<String, String>>

    // Currently selected date (defaults to today)
    private var selectedDate: Calendar = Calendar.getInstance()

    companion object {
        // Creates a new instance of this fragment with a mode argument
        fun newInstanceAs(mode: String) = HabitFragment().apply {
            arguments = Bundle().apply { putString("mode", mode) }
        }
    }

    // Called when fragment is created — retrieves mode and initializes preferences
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        titleMode = arguments?.getString("mode")
        prefs = Prefs(requireContext())
    }

    // Inflate the fragment layout using view binding
    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentHabitsBinding.inflate(inflater, container, false)
        return binding.root
    }

    // Called after the view is created — sets up UI components
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        habits = prefs.loadHabits() // Load saved habits
        progressData = prefs.loadProgress() // Load saved progress

        setupWeekRecycler() // Setup weekly date navigation
        setupHabitsRecycler() // Setup habits list
        setupFab() // Setup "Add Habit" button
        setupTodayButton() // Setup "Today" button
        updateStatsSummary() // Show summary stats
        updateSelectedDateText() // Show selected date label
    }

    // Floating Action Button to add a new habit
    private fun setupFab() {
        binding.fabAddHabit.setOnClickListener {
            val intent = Intent(requireContext(), AddEditHabitActivity::class.java)
            startActivity(intent)
        }
    }

    // Button that resets the selected date to today
    private fun setupTodayButton() {
        binding.btnToday.setOnClickListener {
            selectedDate = Calendar.getInstance()
            refreshHabitsList()
        }
    }

    // RecyclerView for displaying the days of the week horizontally
    private fun setupWeekRecycler() {
        val layout = LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false)
        binding.rvWeek.layoutManager = layout
        val adapter = WeekAdapter(selectedDate) { cal ->
            selectedDate.time = cal.time // Update selected date
            binding.rvWeek.adapter?.notifyDataSetChanged()
            refreshHabitsList() // Refresh list for that date
        }
        binding.rvWeek.adapter = adapter
    }

    // RecyclerView for displaying the list of habits
    private fun setupHabitsRecycler() {
        binding.rvHabits.layoutManager = LinearLayoutManager(requireContext())
        binding.rvHabits.adapter = HabitsAdapter(
            habits,
            onEdit = { habit ->
                // Open edit habit activity
                val i = Intent(requireContext(), AddEditHabitActivity::class.java)
                i.putExtra("habitId", habit.id)
                startActivity(i)
            },
            onDelete = { habit ->
                // Show confirmation before deleting habit
                AlertDialog.Builder(requireContext())
                    .setTitle("Delete Habit")
                    .setMessage("Delete '${habit.name}'?")
                    .setPositiveButton("Delete") { _, _ ->
                        habits.remove(habit)
                        prefs.saveHabits(habits)
                        refreshHabitsList()
                    }
                    .setNegativeButton("Cancel", null)
                    .show()
            },
            onInputProgress = { habit ->
                // Open progress input dialog for selected habit
                openProgressDialog(habit)
            }
        )
        refreshHabitsList() // Initial load
    }

    // Refresh the habits list, progress data, and UI stats
    private fun refreshHabitsList() {
        habits = prefs.loadHabits()
        progressData = prefs.loadProgress()
        (binding.rvHabits.adapter as HabitsAdapter).updateList(habits, getDateKey(selectedDate))
        updateStatsSummary()
        updateSelectedDateText()
        binding.rvWeek.adapter?.notifyDataSetChanged()
    }

    // Updates summary statistics (total habits, completed, and completion rate)
    private fun updateStatsSummary() {
        val dateKey = getDateKey(selectedDate)
        val progressMap = progressData[dateKey] ?: emptyMap()

        val totalHabits = habits.size
        val completedHabits = habits.count { habit ->
            when (habit.evaluation) {
                Habit.EvaluationType.YES_NO -> progressMap[habit.id] == "1"
                Habit.EvaluationType.NUMERIC -> {
                    val currentValue = progressMap[habit.id]?.toIntOrNull() ?: 0
                    val target = habit.numericTarget ?: 100
                    currentValue >= target
                }
            }
        }

        val completionRate = if (totalHabits > 0) (completedHabits * 100 / totalHabits) else 0

        // Update summary text views
        binding.tvTotalHabits.text = totalHabits.toString()
        binding.tvCompletedHabits.text = completedHabits.toString()
        binding.tvCompletionRate.text = "$completionRate%"
        binding.tvHabitsCount.text = "$totalHabits ${if (totalHabits == 1) "habit" else "habits"}"
    }

    // Updates the date text label (shows "Today's Progress" or formatted date)
    private fun updateSelectedDateText() {
        val today = Calendar.getInstance()
        val isToday = today.get(Calendar.YEAR) == selectedDate.get(Calendar.YEAR) &&
                today.get(Calendar.DAY_OF_YEAR) == selectedDate.get(Calendar.DAY_OF_YEAR)

        val dateFormat = if (isToday) {
            "Today's Progress"
        } else {
            SimpleDateFormat("EEE, MMM d", Locale.getDefault()).format(selectedDate.time)
        }

        binding.tvSelectedDate.text = dateFormat
    }

    // Refresh data when returning to fragment
    override fun onResume() {
        super.onResume()
        refreshHabitsList()
    }

    // Dialog for entering or marking progress for a specific habit
    private fun openProgressDialog(habit: Habit) {
        val dateKey = getDateKey(selectedDate)
        val currentMap = progressData.getOrPut(dateKey) { mutableMapOf() }
        val currentValue = currentMap[habit.id]

        if (habit.evaluation == Habit.EvaluationType.YES_NO) {
            // For yes/no habits, show simple confirmation dialog
            AlertDialog.Builder(requireContext())
                .setTitle("Track Progress")
                .setMessage("Mark '${habit.name}' done for ${prettyDate(selectedDate.time)}?")
                .setPositiveButton("Done") { _, _ ->
                    currentMap[habit.id] = "1"
                    progressData[dateKey] = currentMap
                    prefs.saveProgress(progressData)
                    refreshHabitsList()
                }
                .setNegativeButton("Not now") { _, _ ->
                    currentMap.remove(habit.id)
                    prefs.saveProgress(progressData)
                    refreshHabitsList()
                }
                .show()
        } else {
            // For numeric habits, allow number input
            val input = EditText(requireContext()).apply {
                hint = "Enter numeric value"
                inputType = android.text.InputType.TYPE_CLASS_NUMBER
                setText(currentValue ?: "")
            }
            AlertDialog.Builder(requireContext())
                .setTitle("Track Progress")
                .setView(input)
                .setPositiveButton("Save") { _, _ ->
                    val v = input.text.toString().takeIf { it.isNotBlank() } ?: run {
                        currentMap.remove(habit.id)
                        prefs.saveProgress(progressData)
                        refreshHabitsList()
                        return@setPositiveButton
                    }
                    currentMap[habit.id] = v
                    progressData[dateKey] = currentMap
                    prefs.saveProgress(progressData)
                    refreshHabitsList()
                }
                .setNegativeButton("Cancel", null)
                .show()
        }
    }

    // Converts calendar date to a key string format (yyyy-MM-dd)
    private fun getDateKey(cal: Calendar): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        return sdf.format(cal.time)
    }

    // Returns a nicely formatted date (e.g., "Mon, Oct 7")
    private fun prettyDate(date: Date): String {
        val sdf = SimpleDateFormat("EEE, MMM d", Locale.getDefault())
        return sdf.format(date)
    }

    // Clean up view binding when fragment view is destroyed
    override fun onDestroyView() {
        _binding = null
        super.onDestroyView()
    }
}


// week adapter

class WeekAdapter(
    private val selectedDate: Calendar,
    private val onDateSelected: (Calendar) -> Unit
) : RecyclerView.Adapter<WeekAdapter.DayVH>() {

    // Generate a list of dates for the current week
    private val weekDates = generateWeek(Calendar.getInstance())

    companion object {
        // Generates 7 days starting from Monday of the current week
        private fun generateWeek(center: Calendar): List<Calendar> {
            val c = center.clone() as Calendar
            c.firstDayOfWeek = Calendar.MONDAY
            val dayOfWeek = c.get(Calendar.DAY_OF_WEEK)
            val delta = if (dayOfWeek == Calendar.SUNDAY) -6 else Calendar.MONDAY - dayOfWeek
            c.add(Calendar.DATE, delta)
            return (0..6).map {
                val copy = c.clone() as Calendar
                copy.add(Calendar.DATE, it)
                copy
            }
        }
    }

    // Creates a new view for each day item
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): DayVH {
        val v = LayoutInflater.from(parent.context).inflate(R.layout.item_day, parent, false)
        return DayVH(v)
    }

    // Binds each day's data (name, number, selected state)
    override fun onBindViewHolder(holder: DayVH, position: Int) {
        val cal = weekDates[position]
        val dayName = SimpleDateFormat("EEE", Locale.getDefault()).format(cal.time)
        val dayNum = SimpleDateFormat("d", Locale.getDefault()).format(cal.time)
        holder.tvDayName.text = dayName
        holder.tvDayDate.text = dayNum

        val isSelected = cal.get(Calendar.YEAR) == selectedDate.get(Calendar.YEAR) &&
                cal.get(Calendar.DAY_OF_YEAR) == selectedDate.get(Calendar.DAY_OF_YEAR)

        holder.itemView.isSelected = isSelected

        // Highlight the selected day
        if (isSelected) {
            holder.tvDayDate.setBackgroundResource(R.drawable.day_circle_selector)
            holder.tvDayName.setTextColor(holder.itemView.context.getColor(R.color.secondary_color))
            holder.tvDayDate.setTextColor(holder.itemView.context.getColor(R.color.white))
        } else {
            holder.tvDayDate.background = null
            holder.tvDayName.setTextColor(holder.itemView.context.getColor(R.color.text_secondary))
            holder.tvDayDate.setTextColor(holder.itemView.context.getColor(R.color.white))
        }

        // Optionally show dots under days with tracked habits (currently hidden)
        updateDotContainer(holder, cal)

        // Handle day click
        holder.itemView.setOnClickListener {
            onDateSelected(cal)
        }
    }

    // Placeholder: could show progress dots under day numbers
    private fun updateDotContainer(holder: DayVH, cal: Calendar) {
        holder.dotContainer.visibility = View.GONE
    }

    override fun getItemCount(): Int = weekDates.size

    // ViewHolder class for each day cell
    class DayVH(view: View) : RecyclerView.ViewHolder(view) {
        val tvDayName: TextView = view.findViewById(R.id.tvDayName)
        val tvDayDate: TextView = view.findViewById(R.id.tvDayDate)
        val dotContainer: LinearLayout = view.findViewById(R.id.dotContainer)
    }
}


// Habits adapter

class HabitsAdapter(
    private var items: MutableList<Habit>,
    private val onEdit: (Habit) -> Unit,
    private val onDelete: (Habit) -> Unit,
    private val onInputProgress: (Habit) -> Unit
) : RecyclerView.Adapter<HabitsAdapter.HabitVH>() {

    private var dateKeyForProgress: String = ""

    // Updates the list of habits and refreshes RecyclerView
    fun updateList(newList: MutableList<Habit>, dateKey: String) {
        items = newList
        dateKeyForProgress = dateKey
        notifyDataSetChanged()
    }

    // Create habit card view
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): HabitVH {
        val v = LayoutInflater.from(parent.context).inflate(R.layout.item_habit, parent, false)
        return HabitVH(v)
    }

    // Bind habit details and progress data to each item view
    override fun onBindViewHolder(holder: HabitVH, position: Int) {
        val h = items[position]
        holder.tvName.text = h.name
        holder.tvSubtitle.text = "${h.category} • ${h.frequency.name.lowercase().replaceFirstChar { it.uppercase() }}"

        val prefs = Prefs(holder.itemView.context)
        val progressMap = prefs.loadProgress()
        val valMap = progressMap[dateKeyForProgress] ?: emptyMap()
        val value = valMap[h.id]

        // Update UI based on habit evaluation type
        when (h.evaluation) {
            Habit.EvaluationType.YES_NO -> {
                val percentage = if (value == "1") 100 else 0
                holder.progressIndicator.progress = percentage
                holder.tvProgress.text = if (value == "1") "✓" else "0%"
                holder.layoutGoal.visibility = View.GONE
            }
            Habit.EvaluationType.NUMERIC -> {
                val currentValue = value?.toIntOrNull() ?: 0
                val target = h.numericTarget ?: 100
                val percentage = if (target > 0) (currentValue * 100 / target).coerceIn(0, 100) else 0

                holder.progressIndicator.progress = percentage
                holder.tvProgress.text = "$currentValue"
                holder.tvGoal.text = "/$target"
                holder.layoutGoal.visibility = View.VISIBLE
            }
        }

        // Set click actions
        holder.itemView.setOnClickListener { onInputProgress(h) }
        holder.btnEdit.setOnClickListener { onEdit(h) }
        holder.btnDelete.setOnClickListener { onDelete(h) }
    }

    override fun getItemCount(): Int = items.size

    // ViewHolder for each habit card
    class HabitVH(v: View) : RecyclerView.ViewHolder(v) {
        val tvName: TextView = v.findViewById(R.id.tvHabitName)
        val tvSubtitle: TextView = v.findViewById(R.id.tvHabitSubtitle)
        val progressIndicator: CircularProgressIndicator = v.findViewById(R.id.progressIndicator)
        val tvProgress: TextView = v.findViewById(R.id.tvProgress)
        val tvGoal: TextView = v.findViewById(R.id.tvGoal)
        val layoutGoal: LinearLayout = v.findViewById(R.id.layoutGoal)
        val btnEdit: MaterialButton = v.findViewById(R.id.btnEdit)
        val btnDelete: MaterialButton = v.findViewById(R.id.btnDelete)
    }
}
