package com.example.timewarp.feature.lottery.invite

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import androidx.navigation.compose.rememberNavController
import com.example.timewarp.domain.model.Lottery
import com.example.timewarp.feature.navigation.NavigationScreen
import com.example.timewarp.navigation.Screen
import com.example.timewarp.ui.component.BaseButton
import com.example.timewarp.ui.component.RemoteImage
import com.example.timewarp.ui.theme.TimewarpTheme

/*
 * UI for inviting editors to a lottery. Lists the other campsite owners and admins, and
 * lets the lottery's owner invite them as editors or revoke their access.
 */

/**
 * [InviteLotteryScreen]
 *
 * Displayed when a campsite owner clicks the "Invite editors" button on the LotteryDetailsScreen
 * which allows them to invite/revoke editors from the lottery.
 *
 * @param lotteryId - The lottery we are inviting people to edit
 * @param modifier - Modifiers
 * @param screen - Corresponding screen
 * @param navController - Used by the navigation layout
 * @param viewModel - For inviting/revoking
 */
@Composable
fun InviteLotteryScreen(
    lotteryId: String,
    modifier: Modifier = Modifier,
    screen: Screen = Screen.InviteLottery,
    navController: NavController = rememberNavController(),
    viewModel: InviteLotteryViewModel = hiltViewModel(),
) {
    // State
    val state by viewModel.state.collectAsStateWithLifecycle()

    // Launch when lotteryId changes
    LaunchedEffect(viewModel, lotteryId) {
        viewModel.observe(lotteryId)
    }

    // User Interface
    NavigationScreen(
        screen = screen,
        modifier = modifier,
        navController = navController,
    ) {
        InviteLotteryContent(
            state = state,
            onToggleEditor = viewModel::toggleEditor,
            onRetry = { viewModel.observe(lotteryId) },
        )
    }
}

/**
 * Screen content
 *
 * @param state - The state of the screen/view model
 * @param onToggleEditor - Action to be performed when clicking invite/revoke
 * @param onRetry - Refresh screen
 * @param modifier - Modifiers
 */
@Composable
fun InviteLotteryContent(
    state: InviteLotteryState,
    onToggleEditor: (String) -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    when (state) {
        InviteLotteryState.Loading -> {
            Column(
                modifier = modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                CircularProgressIndicator()
                Text("Loading lottery owners...")
            }
        }

        is InviteLotteryState.Error -> {
            Column(
                modifier = modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Text(
                    text = state.message,
                    color = MaterialTheme.colorScheme.error,
                )
                BaseButton(onClick = onRetry, text = "Retry")
            }
        }

        is InviteLotteryState.Content -> {
            Column(
                modifier = modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = "Invite editors",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = "Give campsite owners and admins permission to edit this lottery.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                state.errorMessage?.let { message ->
                    Text(
                        text = message,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.testTag("invite_lottery_error"),
                    )
                }

                if (state.candidates.isEmpty()) {
                    Box(
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "No other campsite owners or admins found.",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(
                            items = state.candidates,
                            key = InviteLotteryCandidate::userId,
                        ) { candidate ->
                            InviteLotteryCandidateCard(
                                candidate = candidate,
                                isSaving = state.savingUserId == candidate.userId,
                                canEdit = state.savingUserId == null,
                                onToggleEditor = { onToggleEditor(candidate.userId) },
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Cards to invite owners/admins
 *
 * @param candidate - Representing a profile
 * @param isSaving - True when the profile is being invited/revoked
 * @param canEdit - Whether we can currently toggle
 * @param onToggleEditor - Toggles invite
 */
@Composable
private fun InviteLotteryCandidateCard(
    candidate: InviteLotteryCandidate,
    isSaving: Boolean,
    canEdit: Boolean,
    onToggleEditor: () -> Unit,
) {
    val profileImage = candidate.profileImage?.takeIf { it.url.isNotBlank() }
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("lottery_editor_card_${candidate.userId}"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Profile picture
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center,
            ) {
                if (profileImage != null) {
                    RemoteImage(
                        image = profileImage,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape),
                    )
                } else {
                    Icon(
                        imageVector = Icons.Outlined.Person,
                        contentDescription = "Profile picture unavailable",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            // Name and role
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = candidate.name,
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    text = candidate.role,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            // Invite/revoke button
            OutlinedButton(
                onClick = onToggleEditor,
                enabled = canEdit,
                modifier = Modifier.testTag(
                    if (candidate.isEditor) {
                        "revoke_editor_${candidate.userId}"
                    } else {
                        "grant_editor_${candidate.userId}"
                    }
                ),
            ) {
                Text(
                    text = if (isSaving) {
                        "Saving..."
                    } else if (candidate.isEditor) {
                        "Revoke"
                    } else {
                        "Invite"
                    }
                )
            }
        }
    }
}

// Design view preview of invite lottery screen
@Preview(showBackground = true)
@Composable
private fun InviteLotteryPreview() {
    TimewarpTheme {
        InviteLotteryContent(
            state = InviteLotteryState.Content(
                lottery = Lottery(lotteryId = "lottery"),
                candidates = listOf(
                    InviteLotteryCandidate(
                        userId = "owner",
                        name = "Alex Doe",
                        role = "Campsite owner",
                        profileImage = null,
                        isEditor = false,
                    ),
                    InviteLotteryCandidate(
                        userId = "admin",
                        name = "Taylor Smith",
                        role = "Admin",
                        profileImage = null,
                        isEditor = true,
                    ),
                ),
            ),
            onToggleEditor = {},
            onRetry = {},
        )
    }
}
