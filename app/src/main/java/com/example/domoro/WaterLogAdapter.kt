package com.example.domoro // Package name

import android.view.LayoutInflater // Used to inflate XML layouts
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import java.text.SimpleDateFormat
import java.util.*

// Adapter class to display a list of water logs in a RecyclerView
class WaterLogAdapter(private var items: List<WaterLog>) : RecyclerView.Adapter<WaterLogAdapter.VH>() {

    // Formatter for displaying the timestamp in "yyyy-MM-dd · HH:mm" format
    private val timeFmt = SimpleDateFormat("yyyy-MM-dd · HH:mm", Locale.getDefault())

    // Called to create a new ViewHolder when needed
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        // Inflate the item_water_log.xml layout
        val v = LayoutInflater.from(parent.context).inflate(R.layout.item_water_log, parent, false)
        return VH(v) // Return a new ViewHolder instance
    }

    // Called to bind data to a ViewHolder at a given position
    override fun onBindViewHolder(holder: VH, position: Int) {
        val log = items[position] // Get the WaterLog object at this position
        holder.amount.text = "${log.amountMl} ml" // Set the water amount text
        holder.time.text = timeFmt.format(Date(log.timestamp)) // Format and set the timestamp
    }

    // Returns the number of items in the list
    override fun getItemCount(): Int = items.size

    // Update the list of items and refresh the RecyclerView
    fun update(newItems: List<WaterLog>) {
        items = newItems // Replace the old list with the new list
        notifyDataSetChanged() // Notify RecyclerView to redraw all items
    }

    // ViewHolder class holds references to the views in each item
    class VH(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val amount: TextView = itemView.findViewById(R.id.tvAmount) // TextView for water amount
        val time: TextView = itemView.findViewById(R.id.tvTime) // TextView for timestamp
    }
}
