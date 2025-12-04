package com.example.davidmesquita_csc371_individual_project_3

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.example.davidmesquita_csc371_individual_project_3.ui.AppScreen
import com.example.davidmesquita_csc371_individual_project_3.ui.Screen
import com.example.davidmesquita_csc371_individual_project_3.ui.theme.Davidmesquita_csc371_individual_project_3Theme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val activity = this
        setContent {
            Davidmesquita_csc371_individual_project_3Theme {
                Surface(color = MaterialTheme.colorScheme.background) {
                    var currentScreen by remember { mutableStateOf<Screen>(Screen.RoleSelect) }
                    var currentParentId by remember { mutableStateOf<String?>(null) }
                    var currentChildId by remember { mutableStateOf<String?>(null) }

                    AppScreen(
                        context = activity,
                        currentScreen = currentScreen,
                        onNavigate = { currentScreen = it },
                        currentParentId = currentParentId,
                        onParentChanged = { currentParentId = it },
                        currentChildId = currentChildId,
                        onChildChanged = { currentChildId = it }
                    )
                }
            }
        }
    }
}
