package com.example.domoro

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView // import RecyclerView for displaying scrollable lists
import com.example.domoro.databinding.ItemMoodEntryBinding // import view binding class for individual list items (item_mood_entry.xml)
import java.text.SimpleDateFormat // import for formatting date/time into readable strings
import java.util.* // import for working with Date and Locale

class MoodAdapter(private val moods: MutableList<MoodEntry>) : // define MoodAdapter class extending RecyclerView.Adapter
    RecyclerView.Adapter<MoodAdapter.MoodViewHolder>() { // it uses an inner ViewHolder class to manage item views

    // Function to update the list of moods in the adapter
    fun updateEntries(newMoods: List<MoodEntry>) {
        moods.clear() // clear the current list
        moods.addAll(newMoods) // add all new mood entries to the list
        notifyDataSetChanged() // notify the RecyclerView to refresh and display updated data
    }

    // ViewHolder class that holds references to the item views for each mood entry
    inner class MoodViewHolder(val binding: ItemMoodEntryBinding) : // uses view binding for direct access to layout views
        RecyclerView.ViewHolder(binding.root) // passes the root view to the RecyclerView's base ViewHolder

    // Called when RecyclerView needs a new ViewHolder to display an item
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): MoodViewHolder {
        val binding = ItemMoodEntryBinding.inflate( // inflate the layout for each mood list item
            LayoutInflater.from(parent.context), // use LayoutInflater from parent context
            parent, // attach to parent (RecyclerView)
            false // don’t attach to parent immediately
        )
        return MoodViewHolder(binding) // return a new instance of MoodViewHolder with the inflated layout
    }

    // Called to bind data to a specific ViewHolder at a given position
    override fun onBindViewHolder(holder: MoodViewHolder, position: Int) {
        val entry = moods[position] // get the current MoodEntry at the given list position
        val moodType = entry.mood // extract the mood type (likely an enum or data class containing emoji, color, etc.)

        val timeFormat = SimpleDateFormat("hh:mm a", Locale.getDefault()) // create a formatter to show time in “hour:minute AM/PM” format
        val formattedTime = timeFormat.format(Date(entry.timestamp)) // convert the stored timestamp into a readable time string

        holder.binding.tvEmoji.text = moodType.emoji // set emoji text based on mood type
        holder.binding.tvTitle.text = moodType.displayName // set the mood’s display name (e.g., “Happy”, “Sad”)
        holder.binding.tvTime.text = formattedTime // show formatted time of mood entry

        // Set mood color indicator
        val moodColor = ContextCompat.getColor(holder.itemView.context, moodType.colorRes) // get color resource for the current mood
        holder.binding.moodIndicator.setBackgroundColor(moodColor) // apply mood color to the indicator view (e.g., a small circle or bar)

        // Show or hide the note depending on whether it’s empty
        if (entry.note.isNotEmpty()) { // if user added a note with the mood
            holder.binding.tvNote.text = entry.note // display the note text
            holder.binding.tvNote.visibility = View.VISIBLE // make the note TextView visible
        } else { // if there’s no note
            holder.binding.tvNote.visibility = View.GONE // hide the note TextView completely
        }
    }

    // Returns total number of mood entries in the list
    override fun getItemCount() = moods.size // RecyclerView uses this to know how many items to display
}
