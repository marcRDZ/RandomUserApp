package es.marcrdz.ui.composables

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.twotone.Face
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import es.marcrdz.domain.models.Fail
import es.marcrdz.presentation.models.BackgroundState
import es.marcrdz.ui.R

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UsersScaffold(
    backgroundState: BackgroundState,
    failState: Fail?,
    modifier: Modifier = Modifier,
    onFailure: (Fail) -> Unit = {},
    content: @Composable (PaddingValues) -> Unit
) {
    val snackBarHostState: SnackbarHostState = remember { SnackbarHostState() }
    val currentOnFailure by rememberUpdatedState(onFailure)
    val context = LocalContext.current

    LaunchedEffect(failState) {
        failState?.let { fail ->
            val state = snackBarHostState.showSnackbar(
                message = context.getString(R.string.something_went_wrong),
                actionLabel = context.getString(R.string.retry)
            )

            if (state == SnackbarResult.ActionPerformed) {
                currentOnFailure(fail)
            }
        }
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.TwoTone.Face,
                            contentDescription = "home icon"
                        )
                        Spacer(Modifier.width(16.dp))
                        Text(stringResource(id = R.string.app_name))
                    }

                },
                colors = TopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    scrolledContainerColor = MaterialTheme.colorScheme.primary,
                    navigationIconContentColor = MaterialTheme.colorScheme.secondary,
                    titleContentColor = MaterialTheme.colorScheme.secondary,
                    actionIconContentColor = MaterialTheme.colorScheme.secondary
                )
            )
        },
        snackbarHost = { SnackbarHost(snackBarHostState) },
    ) {
        content(it)
        SimpleLoadingDialog(state = backgroundState)
    }

}
