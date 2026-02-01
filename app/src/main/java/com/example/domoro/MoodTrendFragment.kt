package com.example.domoro

import android.content.Context
import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.domoro.databinding.FragmentMoodTrendBinding
import com.github.mikephil.charting.components.XAxis
import com.github.mikephil.charting.components.YAxis
import com.github.mikephil.charting.data.Entry
import com.github.mikephil.charting.data.LineData
import com.github.mikephil.charting.data.LineDataSet
import com.github.mikephil.charting.formatter.ValueFormatter
import java.text.SimpleDateFormat
import java.util.*

class MoodTrendFragment : Fragment() {

    // View binding for the layout
    private var _binding: FragmentMoodTrendBinding? = null
    private val binding get() = _binding!!

    // Shared preferences helper class
    private lateinit var prefs: Prefs

    // Adapter for showing recent mood entries in RecyclerView
    private lateinit var recentAdapter: MoodAdapter

    companion object {
        fun newInstance() = MoodTrendFragment() // Factory method to create new instance
    }

    // When fragment is attached to activity, initialize Prefs
    override fun onAttach(context: Context) {
        super.onAttach(context)
        prefs = Prefs(context)
    }

    // Inflate the layout for the fragment
    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _binding = FragmentMoodTrendBinding.inflate(inflater, container, false)
        return binding.root
    }

    // Called when the view is ready
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setupChart()          // Prepare chart visuals
        setupRecentEntries()  // Setup RecyclerView for recent moods
        drawWeekTrend()       // Draw mood line chart
        updateStats()         // Show mood statistics
    }

    // Configures the appearance and behavior of the mood trend line chart
    private fun setupChart() {
        binding.lineChart.setBackgroundColor(ContextCompat.getColor(requireContext(), R.color.card_bg))
        binding.lineChart.setDrawGridBackground(false)
        binding.lineChart.setDrawBorders(false)
        binding.lineChart.description.isEnabled = false   // Remove default description text
        binding.lineChart.legend.isEnabled = false         // Hide legend

        // Enable touch and zoom gestures
        binding.lineChart.setTouchEnabled(true)
        binding.lineChart.isDragEnabled = true
        binding.lineChart.setScaleEnabled(true)
        binding.lineChart.setPinchZoom(true)

        // Configure X-axis (bottom horizontal)
        val xAxis = binding.lineChart.xAxis
        xAxis.position = XAxis.XAxisPosition.BOTTOM
        xAxis.setDrawGridLines(false)
        xAxis.setDrawAxisLine(true)
        xAxis.axisLineColor = Color.WHITE
        xAxis.textColor = Color.WHITE
        xAxis.textSize = 11f
        xAxis.valueFormatter = XAxisDaysFormatter() // Format X-axis labels as days (Mon, Tue…)

        // Configure left Y-axis (vertical scale)
        val leftAxis = binding.lineChart.axisLeft
        leftAxis.setDrawGridLines(true)
        leftAxis.gridColor = Color.parseColor("#334D4D4D") // Light transparent grid lines
        leftAxis.axisLineColor = Color.WHITE
        leftAxis.textColor = Color.WHITE
        leftAxis.axisMinimum = 0f
        leftAxis.axisMaximum = 5f
        leftAxis.setLabelCount(6, true)
        leftAxis.valueFormatter = YAxisValueFormatter() // Display emojis for moods

        // Disable right Y-axis
        val rightAxis = binding.lineChart.axisRight
        rightAxis.isEnabled = false

        // Add entry animation
        binding.lineChart.animateXY(1000, 1000)
    }

    // Sets up RecyclerView for recent mood entries
    private fun setupRecentEntries() {
        recentAdapter = MoodAdapter(mutableListOf())
        binding.recyclerRecentEntries.layoutManager = LinearLayoutManager(requireContext())
        binding.recyclerRecentEntries.adapter = recentAdapter

        // Load entries from the past week
        updateRecentEntries()
    }

    // Loads and filters recent mood entries
    private fun updateRecentEntries() {
        val entries = prefs.loadMoodEntries() // Get all stored mood entries

        // Calculate time for 7 days ago
        val calendar = Calendar.getInstance()
        calendar.add(Calendar.DAY_OF_YEAR, -7)
        val oneWeekAgo = calendar.timeInMillis

        // Get only entries from the last 7 days, sorted newest first, limit to 10
        val recentEntries = entries
            .filter { it.timestamp >= oneWeekAgo }
            .sortedByDescending { it.timestamp }
            .take(10)

        // Update RecyclerView data
        recentAdapter.updateEntries(recentEntries.toMutableList())

        // Show or hide “empty state” message
        if (recentEntries.isEmpty()) {
            binding.recentEmptyState.visibility = View.VISIBLE
            binding.recyclerRecentEntries.visibility = View.GONE
        } else {
            binding.recentEmptyState.visibility = View.GONE
            binding.recyclerRecentEntries.visibility = View.VISIBLE
        }
    }

    // Draws line chart for last 7 days of mood averages
    private fun drawWeekTrend() {
        val entries = prefs.loadMoodEntries() // Get all mood logs

        // Normalize current date to midnight (start of today)
        val calendar = Calendar.getInstance()
        calendar.set(Calendar.HOUR_OF_DAY, 0)
        calendar.set(Calendar.MINUTE, 0)
        calendar.set(Calendar.SECOND, 0)
        calendar.set(Calendar.MILLISECOND, 0)

        // Map to hold moods grouped by day (0–6 for 7 days)
        val dayToValues = mutableMapOf<Int, MutableList<Int>>()
        for (i in 0..6) dayToValues[i] = mutableListOf()

        // Group each mood entry into the correct day bucket
        entries.forEach { entry ->
            val entryCal = Calendar.getInstance().apply { timeInMillis = entry.timestamp }
            entryCal.set(Calendar.HOUR_OF_DAY, 0)
            entryCal.set(Calendar.MINUTE, 0)
            entryCal.set(Calendar.SECOND, 0)
            entryCal.set(Calendar.MILLISECOND, 0)

            val diff = ((calendar.timeInMillis - entryCal.timeInMillis) / (24 * 60 * 60 * 1000)).toInt()

            // Only include last 7 days (0 = today, 6 = 6 days ago)
            if (diff in 0..6) {
                dayToValues[6 - diff]?.add(entry.mood.value) // Reverse to plot oldest → newest
            }
        }

        // Create chart points (Entry objects) with average mood per day
        val chartEntries = mutableListOf<Entry>()
        for (i in 0..6) {
            val list = dayToValues[i] ?: emptyList()
            val avg = if (list.isNotEmpty()) list.average().toFloat() else 0f
            chartEntries.add(Entry(i.toFloat(), avg))
        }

        // Only draw chart if there’s data
        if (chartEntries.any { it.y > 0 }) {
            val dataSet = LineDataSet(chartEntries, "Mood Trend")

            // Style the line
            dataSet.color = ContextCompat.getColor(requireContext(), R.color.secondary_color)
            dataSet.setCircleColor(ContextCompat.getColor(requireContext(), R.color.secondary_color))
            dataSet.lineWidth = 3f
            dataSet.circleRadius = 6f
            dataSet.setDrawValues(true)
            dataSet.valueTextColor = Color.WHITE
            dataSet.valueTextSize = 10f
            dataSet.mode = LineDataSet.Mode.CUBIC_BEZIER // Smooth curves
            dataSet.circleHoleColor = ContextCompat.getColor(requireContext(), R.color.secondary_color)
            dataSet.circleHoleRadius = 3f
            dataSet.setDrawCircleHole(true)

            // Gradient fill under line
            dataSet.setDrawFilled(true)
            dataSet.fillDrawable = ContextCompat.getDrawable(requireContext(), R.drawable.chart_gradient)

            // Assign dataset to chart
            val lineData = LineData(dataSet)
            binding.lineChart.data = lineData
            binding.lineChart.invalidate() // Refresh chart

            // Show chart and hide “no data” message
            binding.lineChart.visibility = View.VISIBLE
            binding.emptyState.visibility = View.GONE
        } else {
            // No data available → show empty message
            binding.lineChart.visibility = View.GONE
            binding.emptyState.visibility = View.VISIBLE
        }
    }

    // Calculates and displays mood statistics
    private fun updateStats() {
        val entries = prefs.loadMoodEntries()
        val recentEntries = entries.takeLast(7) // Only use last 7 recorded moods

        if (recentEntries.isNotEmpty()) {
            // Average mood (1–5 scale)
            val avgMood = recentEntries.map { it.mood.value }.average()
            // Most frequent mood type in recent entries
            val mostFrequentMood = recentEntries.groupBy { it.mood }.maxByOrNull { it.value.size }?.key

            // Display stats on screen
            binding.tvAverageMood.text = String.format("%.1f", avgMood)
            binding.tvMostFrequentMood.text = mostFrequentMood?.displayName ?: "N/A"
            binding.tvTotalEntries.text = entries.size.toString()

            binding.statsContainer.visibility = View.VISIBLE
        } else {
            binding.statsContainer.visibility = View.GONE
        }
    }

    // Refresh data when fragment resumes
    override fun onResume() {
        super.onResume()
        drawWeekTrend()
        updateStats()
        updateRecentEntries()
    }

    // Clear binding to prevent memory leaks
    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    // Formats X-axis labels to show short day names (e.g., Mon, Tue)
    class XAxisDaysFormatter : ValueFormatter() {
        private val calendar = Calendar.getInstance()
        private val dateFormat = SimpleDateFormat("EEE", Locale.getDefault())

        override fun getFormattedValue(value: Float): String {
            calendar.time = Date()
            calendar.add(Calendar.DAY_OF_YEAR, value.toInt() - 6) // Last 7 days
            return dateFormat.format(calendar.time)
        }
    }

    // Formats Y-axis labels as mood emojis instead of numbers
    class YAxisValueFormatter : ValueFormatter() {
        private val moodLabels = arrayOf("", "😠", "😢", "😐", "😊", "🤩")

        override fun getFormattedValue(value: Float): String {
            val index = value.toInt()
            return if (index in 1..5) moodLabels[index] else ""
        }
    }
}
