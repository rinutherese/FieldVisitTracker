package com.rinu.fieldvisittracker

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.room.Room
import com.rinu.fieldvisittracker.data.FakeVisitApi
import com.rinu.fieldvisittracker.data.VisitDatabase
import com.rinu.fieldvisittracker.data.VisitRepository
import com.rinu.fieldvisittracker.ui.VisitTrackerApp
import com.rinu.fieldvisittracker.ui.theme.FieldVisitTrackerTheme
import com.rinu.fieldvisittracker.viewmodel.VisitViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val database = Room.databaseBuilder(
            applicationContext,
            VisitDatabase::class.java,
            "field-visits.db",
        ).build()
        val repository = VisitRepository(database.visitDao(), FakeVisitApi())
        val viewModel = ViewModelProvider(
            this,
            VisitViewModelFactory(repository),
        )[VisitViewModel::class.java]

        setContent {
            FieldVisitTrackerTheme {
                VisitTrackerApp(viewModel)
            }
        }
    }
}

private class VisitViewModelFactory(
    private val repository: VisitRepository,
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        require(modelClass.isAssignableFrom(VisitViewModel::class.java))
        return VisitViewModel(repository) as T
    }
}
