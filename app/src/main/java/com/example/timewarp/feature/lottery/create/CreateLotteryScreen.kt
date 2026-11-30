
// Parts of this code were made with the assistance of Claude AI
// While no functionally was implemented wholly by the AI
// I prompted it with questions about how to do certain things in Kotlin/Android
// Or assistance in debugging

package com.example.timewarp.feature.lottery.create

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import androidx.navigation.compose.rememberNavController
import com.example.timewarp.navigation.Screen
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.timewarp.feature.lottery.form.LotteryForm
import com.example.timewarp.feature.navigation.NavigationScreen
import com.example.timewarp.ui.theme.PitchCream
import com.example.timewarp.ui.theme.TimewarpTheme

/*
 * UI for creating a lottery from a campsite. Load's owners campsites into the lottery form
 * saves the lottery upon clicking of submission button
 */

/**
 * Shows a loading spinner, an error, or the lottery form for creating a new lottery.
 * After the lottery is saved, returns to the previous screen.
 *
 * @param modifier Applied to the wrapper
 * @param campsiteId ID of the campsite the lottery is being created from
 * @param screen Gives the title and selected bottom nav item
 * @param navController Used to go back after the lottery is created
 * @param viewModel Given by Hilt; loads the campsites, holds the form, and saves the lottery
 */
@Composable
fun CreateLotteryScreen(
    modifier: Modifier = Modifier,
    campsiteId: String = "",
    screen: Screen = Screen.CreateLottery,
    navController: NavController = rememberNavController(),
    viewModel: CreateLotteryViewModel = hiltViewModel()
) {

    // State
    val state by viewModel.state.collectAsStateWithLifecycle()

    // State Interpretation & Navigation
    LaunchedEffect(campsiteId) {
        viewModel.observe(campsiteId)
    }

    // User Interface
    NavigationScreen(
        screen = screen,
        modifier = modifier,
        navController = navController,
    ) {
        Column(
            modifier = Modifier.fillMaxSize()
        ) {
            when (val currentState = state) {

                CreateLotteryState.Loading -> {
                    Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                        CircularProgressIndicator(
                            modifier = Modifier
                                .size(24.dp)
                                .align(Alignment.Center),
                            color = PitchCream,
                            trackColor = Color.Transparent,
                            strokeWidth = 4.dp,
                        )
                    }
                }
                is CreateLotteryState.Error -> Text("Error: ${currentState.message}")

                // Choose Campsites
                is CreateLotteryState.Content -> {
                    LotteryForm(
                        form = viewModel.form,
                        campsites = currentState.campsites,
                        isEditing = false,
                        onSubmit = { viewModel.createLotteryInDB { navController.popBackStack() }},
                        submitError = viewModel.createError,
                    )
                }
            }
        }
    }
}

// Design view preview of create lottery screen
@Preview(showBackground = true)
@Composable
fun CreateLotteryPreview() {
    TimewarpTheme() {
        CreateLotteryScreen(
            viewModel = hiltViewModel()
        )

    }
}