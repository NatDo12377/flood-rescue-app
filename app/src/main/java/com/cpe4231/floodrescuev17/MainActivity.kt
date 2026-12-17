package com.cpe4231.floodrescuev17

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.cpe4231.floodrescuev17.data.FloodRescueFirebase
import com.cpe4231.floodrescuev17.data.location.LocationProvider
import com.cpe4231.floodrescuev17.data.repository.RescueRepository
import com.cpe4231.floodrescuev17.ui.FirebaseSetupRequiredScreen
import com.cpe4231.floodrescuev17.ui.FloodRescueAppScreen
import com.cpe4231.floodrescuev17.ui.RescueViewModel
import com.cpe4231.floodrescuev17.ui.RescueViewModelFactory
import com.cpe4231.floodrescuev17.ui.theme.FloodRescueTheme

class MainActivity : ComponentActivity() {

    // สร้างเมื่อใช้งานครั้งแรกเท่านั้น (หลังตรวจแล้วว่า Firebase พร้อม)
    private val viewModel: RescueViewModel by viewModels {
        RescueViewModelFactory(
            repository = RescueRepository(FloodRescueFirebase.database),
            locationProvider = LocationProvider(applicationContext)
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val setupProblem = FloodRescueFirebase.setupProblem(this)
        setContent {
            FloodRescueTheme {
                if (setupProblem != null) {
                    FirebaseSetupRequiredScreen(reason = setupProblem)
                } else {
                    FloodRescueAppScreen(viewModel = viewModel)
                }
            }
        }
    }
}
