package com.example.timewarp.feature.moderate

import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import androidx.navigation.compose.rememberNavController
import com.example.timewarp.feature.moderate.admin.AdminSelectTab
import com.example.timewarp.feature.navigation.NavigationScreen
import com.example.timewarp.navigation.Screen
import com.example.timewarp.ui.theme.TimewarpTheme

/*
 * UI for the Moderate tab, used by admins. Wraps the admin moderation tabs (Profiles,
 * Images, Messages) in the shared navigation layout.
 */

/**
 * Responsible for the Moderate screen: shows the admin tab bar and the selected
 * moderation list inside the app's navigation layout.
 *
 * @param modifier Applied to the wrapper
 * @param screen Gives the title and selected bottom nav item
 * @param navController Used by the shared navigation layout
 * @param viewModel Given by Hilt; holds the moderate screen state
 */
@Composable
fun ModerateScreen(
    modifier: Modifier = Modifier,
    screen: Screen = Screen.Moderate,
    navController: NavController = rememberNavController(),
    viewModel: ModerateViewModel = hiltViewModel(),
) {
    // State
    val state by viewModel.state.collectAsStateWithLifecycle()
    val scrollState = rememberScrollState()

    // State Interpretation & Navigation
    LaunchedEffect(state) {

    }

    // User Interface
    NavigationScreen(
        screen = screen,
        modifier = modifier,
        navController = navController,
    ) {
        AdminSelectTab()


    }
}

@Preview(showBackground = true)
@Composable
fun ModerateScreenPreview() {
    TimewarpTheme() {
        ModerateScreen()
    }
}