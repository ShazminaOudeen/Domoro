package com.example.domoro // Defines the package this fragment belongs to

// Import required Android and Kotlin classes
import android.content.Context
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.domoro.databinding.FragmentMoodJournalBinding
import com.example.domoro.databinding.ItemCalendarDayBinding
import java.text.SimpleDateFormat
import java.util.*

// Fragment that manages the Mood Journal screen
class MoodJournalFragment : Fragment() {

    private var _binding: FragmentMoodJournalBinding? = null // holds the view binding object for this fragment (nullable to handle lifecycle)
    private val binding get() = _binding!! // non-null access to binding (safe since only accessed after onCreateView)
    private lateinit var prefs: Prefs // used for saving and loading mood entries from shared preferences
    private val moodEntries = mutableListOf<MoodEntry>() // list to hold all saved mood entries
    private var selectedMood: MoodType? = null // keeps track of which mood button is currently selected
    private lateinit var adapter: MoodAdapter // adapter for displaying list of moods in RecyclerView
    private lateinit var calendarAdapter: CalendarAdapter // adapter for displaying the mini calendar
    private var selectedDate: Calendar = Calendar.getInstance() // stores the date currently selected in the calendar

    override fun onAttach(context: Context) { // called when the fragment is attached to its parent activity
        super.onAttach(context)
        prefs = Prefs(context) // initialize Prefs helper with app context
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _binding = FragmentMoodJournalBinding.inflate(inflater, container, false) // inflate layout using view binding
        return binding.root // return the root view to display
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) { // called after view is created
        super.onViewCreated(view, savedInstanceState)

        moodEntries.clear() // clear existing list to avoid duplicates
        moodEntries.addAll(prefs.loadMoodEntries()) // load all previously saved mood entries from preferences

        setupEmojiButtons() // initialize emoji mood buttons
        setupRecycler() // setup RecyclerView for mood list
        setupCalendar() // setup the mini calendar
        updateEntryListForDay(System.currentTimeMillis()) // show moods for today

        binding.btnSave.setOnClickListener { saveCurrentMood() } // save button saves current mood entry
        updateMonthLabel() // set the current month label in the UI

        selectedDate = Calendar.getInstance() // default selected date = today
    }

    private fun setupEmojiButtons() { // configure mood emoji buttons with click listeners
        val moodButtons = listOf( // pairs each button with a MoodType
            binding.btnHappy to MoodType.HAPPY,
            binding.btnSad to MoodType.SAD,
            binding.btnAngry to MoodType.ANGRY,
            binding.btnExcited to MoodType.EXCITED,
            binding.btnNeutral to MoodType.NEUTRAL,

        )

        moodButtons.forEach { (cardView, mood) -> // iterate over each button
            cardView.setOnClickListener { // handle click event
                selectedMood = mood // set selected mood
                highlightSelectedMood(cardView, mood) // visually highlight the selected mood
            }
        }
    }

    private fun highlightSelectedMood(selectedCard: View, mood: MoodType) {
        // Deselect all cards first
        listOf(binding.btnHappy, binding.btnSad, binding.btnAngry, binding.btnExcited, binding.btnNeutral).forEach { card ->
            card.isSelected = false
        }

        selectedCard.isSelected = true // highlight the selected mood card

        // Display selected mood name and emoji
        binding.tvSelectedMood.text = "Selected: ${mood.emoji} ${mood.displayName}"
        binding.tvSelectedMood.visibility = View.VISIBLE

        updateNoteHint(mood) // change note input hint based on mood
    }

    private fun updateNoteHint(mood: MoodType) { // changes the note input hint according to mood
        val hints = mapOf( // map moods to hint texts
            MoodType.HAPPY to "What made you happy today?",
            MoodType.EXCITED to "What are you excited about?",
            MoodType.NEUTRAL to "How was your day?",
            MoodType.SAD to "What's on your mind?",
            MoodType.ANGRY to "What happened?",

        )
        binding.tilNote.hint = hints[mood] ?: "How are you feeling?" // set the hint text in TextInputLayout
    }

    private fun setupRecycler() { // configure RecyclerView for mood entries
        adapter = MoodAdapter(mutableListOf()) // initialize MoodAdapter with empty list
        binding.recyclerEntries.layoutManager = LinearLayoutManager(requireContext()) // display items vertically
        binding.recyclerEntries.adapter = adapter // attach adapter to RecyclerView

        // add dividers between list items
        binding.recyclerEntries.addItemDecoration(
            androidx.recyclerview.widget.DividerItemDecoration(
                requireContext(),
                LinearLayoutManager.VERTICAL
            )
        )
    }

    private fun setupCalendar() { // configure mini calendar
        calendarAdapter = CalendarAdapter { calendar -> // define click behavior for each date
            selectedDate.timeInMillis = calendar.timeInMillis // update selected date
            updateEntryListForDay(calendar.timeInMillis) // refresh mood entries for selected date
        }

        binding.calendarRecycler.layoutManager = GridLayoutManager(requireContext(), 7) // display days in 7 columns (week view)
        binding.calendarRecycler.adapter = calendarAdapter // attach adapter

        // navigate to previous month
        binding.btnPrevMonth.setOnClickListener {
            selectedDate.add(Calendar.MONTH, -1)
            updateCalendar()
            updateMonthLabel()
        }

        // navigate to next month
        binding.btnNextMonth.setOnClickListener {
            selectedDate.add(Calendar.MONTH, 1)
            updateCalendar()
            updateMonthLabel()
        }

        updateCalendar() // initialize calendar
    }

    private fun updateCalendar() { // refresh the calendar UI for current selected month
        calendarAdapter.updateCalendar(selectedDate)
    }

    private fun updateMonthLabel() { // show current month and year
        val fmt = SimpleDateFormat("MMMM yyyy", Locale.getDefault())
        binding.tvCurrentMonth.text = fmt.format(selectedDate.time)
    }

    private fun saveCurrentMood() { // saves current mood entry
        val mood = selectedMood
        if (mood == null) { // if user hasn’t picked a mood
            Toast.makeText(requireContext(), "Please select a mood first", Toast.LENGTH_SHORT).show()
            return
        }

        val note = binding.etNote.text.toString().trim() // read note text
        val now = System.currentTimeMillis() // current time for timestamp
        val entry = MoodEntry(mood = mood, timestamp = now, note = note) // create new entry object
        prefs.addMoodEntry(entry) // save to preferences
        moodEntries.add(entry) // add to list in memory

        updateCalendar() // refresh calendar icons
        updateEntryListForDay(now) // refresh list below calendar

        Toast.makeText(requireContext(), "Mood saved!", Toast.LENGTH_SHORT).show()

        resetForm() // clear selections after saving
    }

    private fun resetForm() { // resets form UI after saving
        selectedMood = null // clear selected mood
        binding.tvSelectedMood.visibility = View.GONE // hide mood display text
        binding.etNote.text?.clear() // clear note input
        listOf(binding.btnHappy, binding.btnSad, binding.btnAngry, binding.btnExcited, binding.btnNeutral).forEach { card ->
            card.isSelected = false
        }
        binding.tilNote.hint = "How are you feeling? (optional)" // reset hint
    }

    private fun updateEntryListForDay(timestamp: Long) { // updates list of moods for a specific day
        val cal = Calendar.getInstance().apply { timeInMillis = timestamp }
        val startOfDay = getStartOfDay(cal) // start of the day (00:00)
        val endOfDay = startOfDay + 24 * 60 * 60 * 1000 - 1 // end of the day (23:59)

        val entriesForDay = moodEntries // filter only entries for that day
            .filter { it.timestamp in startOfDay..endOfDay }
            .sortedByDescending { it.timestamp }

        adapter.updateEntries(entriesForDay.toMutableList()) // update adapter with filtered list

        val fmt = SimpleDateFormat("MMMM d, yyyy", Locale.getDefault())
        val isToday = isToday(cal)
        binding.tvEntriesDate.text = if (isToday) {
            "Today's Entries"
        } else {
            "Entries for ${fmt.format(Date(startOfDay))}"
        }

        // toggle visibility based on data
        if (entriesForDay.isEmpty()) {
            binding.emptyState.visibility = View.VISIBLE
            binding.recyclerEntries.visibility = View.GONE
        } else {
            binding.emptyState.visibility = View.GONE
            binding.recyclerEntries.visibility = View.VISIBLE
        }
    }

    private fun getStartOfDay(calendar: Calendar): Long { // returns timestamp for 00:00 of given day
        val cal = calendar.clone() as Calendar
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return cal.timeInMillis
    }

    private fun isToday(calendar: Calendar): Boolean { // checks if given date is today
        val today = Calendar.getInstance()
        return calendar.get(Calendar.YEAR) == today.get(Calendar.YEAR) &&
                calendar.get(Calendar.MONTH) == today.get(Calendar.MONTH) &&
                calendar.get(Calendar.DAY_OF_MONTH) == today.get(Calendar.DAY_OF_MONTH)
    }

    override fun onDestroyView() { // clean up binding to avoid memory leaks
        super.onDestroyView()
        _binding = null
    }


    // INNER CALENDAR


    inner class CalendarAdapter(private val onDateClick: (Calendar) -> Unit) :
        RecyclerView.Adapter<CalendarAdapter.CalendarViewHolder>() {

        private val days = mutableListOf<CalendarDay>() // holds days of the current month

        fun updateCalendar(month: Calendar) { // builds days for given month
            days.clear()

            val firstDay = month.clone() as Calendar
            firstDay.set(Calendar.DAY_OF_MONTH, 1) // set to first of month
            val firstDayOfWeek = firstDay.get(Calendar.DAY_OF_WEEK)

            // Add blank placeholders before first day to align week start
            val emptyDays = if (firstDayOfWeek == Calendar.SUNDAY) 6 else firstDayOfWeek - 2
            for (i in 0..emptyDays) {
                days.add(CalendarDay(null, false))
            }

            val daysInMonth = firstDay.getActualMaximum(Calendar.DAY_OF_MONTH)
            val today = Calendar.getInstance()

            for (day in 1..daysInMonth) { // for each day, create a CalendarDay
                val date = month.clone() as Calendar
                date.set(Calendar.DAY_OF_MONTH, day)
                val isToday = isSameDay(date, today)
                days.add(CalendarDay(date, isToday))
            }

            notifyDataSetChanged() // refresh UI
        }

        private fun isSameDay(cal1: Calendar, cal2: Calendar): Boolean { // compare two dates
            return cal1.get(Calendar.YEAR) == cal2.get(Calendar.YEAR) &&
                    cal1.get(Calendar.MONTH) == cal2.get(Calendar.MONTH) &&
                    cal1.get(Calendar.DAY_OF_MONTH) == cal2.get(Calendar.DAY_OF_MONTH)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): CalendarViewHolder {
            val binding = ItemCalendarDayBinding.inflate( // inflate layout for each calendar day
                LayoutInflater.from(parent.context), parent, false
            )
            return CalendarViewHolder(binding)
        }

        override fun onBindViewHolder(holder: CalendarViewHolder, position: Int) {
            holder.bind(days[position]) // bind day data to view
        }

        override fun getItemCount(): Int = days.size // total number of calendar cells

        inner class CalendarViewHolder(private val binding: ItemCalendarDayBinding) :
            RecyclerView.ViewHolder(binding.root) {

            fun bind(day: CalendarDay) {
                if (day.date != null) { // if valid date
                    binding.tvDay.text = day.date.get(Calendar.DAY_OF_MONTH).toString()
                    binding.tvDay.visibility = View.VISIBLE

                    // Check if any mood entry exists for this date
                    val startOfDay = getStartOfDay(day.date)
                    val endOfDay = startOfDay + 24 * 60 * 60 * 1000 - 1
                    val entry = moodEntries
                        .filter { it.timestamp in startOfDay..endOfDay }
                        .maxByOrNull { it.timestamp } // get most recent entry of the day

                    if (entry != null) { // if entry exists, show emoji and color
                        binding.tvEmoji.visibility = View.VISIBLE
                        binding.tvEmoji.text = entry.mood.emoji
                        val moodColor = ContextCompat.getColor(binding.root.context, entry.mood.colorRes)
                        binding.moodIndicator.setBackgroundColor(moodColor)
                    } else { // no entry: hide emoji and clear color
                        binding.tvEmoji.visibility = View.INVISIBLE
                        binding.moodIndicator.setBackgroundColor(
                            ContextCompat.getColor(binding.root.context, android.R.color.transparent)
                        )
                    }

                    // highlight selected day
                    val isSelected = isSameDay(day.date, selectedDate)
                    binding.root.isSelected = isSelected

                    // handle date click
                    binding.root.setOnClickListener {
                        onDateClick(day.date)
                    }
                } else { // empty placeholder (padding cell)
                    binding.tvDay.visibility = View.INVISIBLE
                    binding.tvEmoji.visibility = View.INVISIBLE
                    binding.moodIndicator.setBackgroundColor(
                        ContextCompat.getColor(binding.root.context, android.R.color.transparent)
                    )
                    binding.root.isSelected = false
                    binding.root.setOnClickListener(null)
                }
            }
        }
    }

    data class CalendarDay(val date: Calendar?, val isToday: Boolean = false) // simple model for one calendar cell
}
