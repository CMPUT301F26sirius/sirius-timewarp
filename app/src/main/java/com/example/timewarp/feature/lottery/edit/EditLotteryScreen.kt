package com.example.timewarp.feature.lottery.edit

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import androidx.navigation.compose.rememberNavController
import com.example.timewarp.feature.lottery.form.LotteryForm
import com.example.timewarp.navigation.Screen
import com.example.timewarp.feature.navigation.NavigationScreen
import com.example.timewarp.ui.theme.PitchCream
import com.example.timewarp.ui.theme.TimewarpTheme

/*
 * UI for editing an existing lottery. Loads the lottery into the same form. Saves
 * the changes once submission button is clicked.
 */

/**
 * Shows a loading spinner, an error, or the lottery form filled in with the lottery's
 * current details. After the changes are saved, returns to the previous screen.
 *
 * @param lotteryId ID of the lottery to edit
 * @param modifier Applied to the wrapper
 * @param screen Gives the title and selected bottom nav item
 * @param navController Used to go back after the lottery is saved
 * @param viewModel Given by Hilt; loads the lottery, holds the form, and saves the changes
 */
@Composable
fun EditLotteryScreen(
    lotteryId: String,
    modifier: Modifier = Modifier,
    screen: Screen = Screen.EditLottery,
    navController: NavController = rememberNavController(),
    viewModel: EditLotteryViewModel = hiltViewModel()
) {
    // State
    val state by viewModel.state.collectAsStateWithLifecycle()
    val scrollState = rememberScrollState()

    // State Interpretation & Navigation
    LaunchedEffect(lotteryId) {
        viewModel.observe(lotteryId)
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

                EditLotteryState.Loading -> {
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
                is EditLotteryState.Error -> Text("Error: ${currentState.message}")

                // Choose Campsites
                is EditLotteryState.Content -> {
                    LotteryForm(
                        form = viewModel.form,
                        campsites = currentState.campsites,
                        isEditing = true,
                        onSubmit = { viewModel.updateLotteryInDB { navController.popBackStack() }},
                        submitError = viewModel.saveError,
                    )
                }
            }
        }
    }
}

// Design view preview of edit lottery screen
@Preview(showBackground = true)
@Composable
fun EditLotteryPreview() {
    TimewarpTheme() {
        EditLotteryScreen(
            lotteryId = "0",
            viewModel = hiltViewModel()
        )
    }
}