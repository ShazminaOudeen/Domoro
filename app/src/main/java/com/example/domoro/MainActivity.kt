package com.example.domoro // declares the package name for this file

import android.os.Bundle // imports Bundle, used for saving and restoring activity state
import androidx.appcompat.app.AppCompatActivity // imports base class for activities that use the support library action bar features
import com.example.domoro.databinding.ActivityMainBinding // imports view binding class for the activity_main.xml layout

class MainActivity : AppCompatActivity() { // defines MainActivity which extends AppCompatActivity to support modern Android features
    private lateinit var binding: ActivityMainBinding // declares a late-initialized variable for view binding (to access views safely)
    private var currentMenuItemId: Int = R.id.nav_habits // stores the currently selected bottom navigation item, defaulting to "habits"

    override fun onCreate(savedInstanceState: Bundle?) { // called when the activity is first created
        super.onCreate(savedInstanceState) // calls the parent class implementation to perform setup
        binding = ActivityMainBinding.inflate(layoutInflater) // inflates the layout using view binding
        setContentView(binding.root) // sets the inflated layout as the activity’s UI

        // Set initial fragment only if savedInstanceState is null (means activity is being created for the first time)
        if (savedInstanceState == null) {
            replaceFragment(HabitFragment()) // display the HabitFragment as the initial screen
        }

        setupBottomNavigation() // initialize bottom navigation setup and listener
    }

    // Function to handle bottom navigation bar behavior
    private fun setupBottomNavigation() {
        // Set the initial selected tab on the bottom navigation bar
        binding.bottomNav.selectedItemId = R.id.nav_habits

        // Listen for navigation item selection events
        binding.bottomNav.setOnItemSelectedListener { item ->
            // Prevent reloading the same fragment if the user taps the already selected item
            if (item.itemId == currentMenuItemId) {
                return@setOnItemSelectedListener true // do nothing and return true to consume the event
            }

            // Handle navigation item selection using 'when' expression
            when (item.itemId) {
                R.id.nav_habits -> { // if "Habits" is selected
                    replaceFragment(HabitFragment()) // load HabitFragment
                    currentMenuItemId = R.id.nav_habits // update current menu ID
                    true // return true to indicate event handled
                }
                R.id.nav_hydration -> { // if "Hydration" is selected
                    replaceFragment(HydrationFragment()) // load HydrationFragment (make sure it exists)
                    currentMenuItemId = R.id.nav_hydration // update current menu ID
                    true
                }
                R.id.nav_mood -> { // if "Mood" is selected
                    replaceFragment(MoodJournalFragment()) // load MoodJournalFragment (make sure it exists)
                    currentMenuItemId = R.id.nav_mood // update current menu ID
                    true
                }
                R.id.nav_trends -> { // if "Trends" is selected
                    replaceFragment(MoodTrendFragment()) // load MoodTrendFragment (make sure it exists)
                    currentMenuItemId = R.id.nav_trends // update current menu ID
                    true
                }
                else -> false // if no matching item is found, return false
            }
        }
    }

    // Helper function to replace the current fragment with the provided one
    private fun replaceFragment(fragment: androidx.fragment.app.Fragment) {
        supportFragmentManager.beginTransaction() // start a fragment transaction using the support fragment manager
            .replace(R.id.fragment_container, fragment) // replace the current fragment in the container with the new one
            .setReorderingAllowed(true) // allows optimized reordering of fragment state changes for better performance
            .commit() // finalize and apply the fragment transaction
    }
}

