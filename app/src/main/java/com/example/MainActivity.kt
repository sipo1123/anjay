package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.ui.CameraViewModel
import com.example.ui.screens.CameraScreen
import com.example.ui.screens.GalleryScreen
import com.example.ui.theme.SifaKameraTheme
import kotlinx.serialization.Serializable

@Serializable
data object CameraRoute

@Serializable
data object GalleryRoute

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent {
            SifaKameraTheme {
                val navController = rememberNavController()
                val cameraViewModel: CameraViewModel = viewModel()

                NavHost(
                    navController = navController,
                    startDestination = CameraRoute
                ) {
                    composable<CameraRoute> {
                        CameraScreen(
                            viewModel = cameraViewModel,
                            onNavigateToGallery = {
                                navController.navigate(GalleryRoute)
                            }
                        )
                    }
                    composable<GalleryRoute> {
                        GalleryScreen(
                            viewModel = cameraViewModel,
                            onBack = {
                                navController.popBackStack()
                            }
                        )
                    }
                }
            }
        }
    }
}
