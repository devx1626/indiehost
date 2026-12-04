package com.indiehost.launcher

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

/**
 * The Apps overlay: an alphabetical list with its own header and autofocused
 * search. It deliberately hides the dock so the list gets the full height and
 * Back has one obvious meaning.
 */
@Composable
internal fun AppsScreen(
    apps: List<LauncherApp>,
    loading: Boolean,
    onBack: () -> Unit,
    onLaunch: (LauncherApp) -> Unit,
    onAppInfo: (LauncherApp) -> Unit,
    initialQuery: String = "",
) {
    var query by rememberSaveable { mutableStateOf(initialQuery) }
    val searchFocus = remember { FocusRequester() }
    val sections = remember(apps, query) { appSections(apps, query) }

    LaunchedEffect(Unit) {
        runCatching { searchFocus.requestFocus() }
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(Indie.Base),
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .background(Indie.Base.copy(alpha = 0.92f))
                .drawBehind {
                    drawLine(
                        color = Indie.Hairline,
                        start = Offset(0f, size.height),
                        end = Offset(size.width, size.height),
                        strokeWidth = 1.dp.toPx(),
                    )
                }
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack, modifier = Modifier.size(40.dp)) {
                Icon(
                    painterResource(R.drawable.ic_arrow_back),
                    contentDescription = stringResource(R.string.back),
                    modifier = Modifier.size(20.dp),
                    tint = Indie.Text,
                )
            }
            Spacer(Modifier.width(4.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    stringResource(R.string.apps),
                    style = MaterialTheme.typography.titleLarge,
                )
                Text(
                    pluralStringResource(R.plurals.apps_count, apps.size, apps.size),
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            item {
                SearchField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = stringResource(R.string.search_apps),
                    modifier = Modifier.focusRequester(searchFocus),
                )
            }

            when {
                loading -> item {
                    StateCard(
                        title = stringResource(R.string.loading_apps),
                        progress = true,
                    )
                }

                apps.isEmpty() -> item {
                    StateCard(title = stringResource(R.string.no_apps))
                }

                sections.isEmpty() -> item {
                    StateCard(
                        title = stringResource(R.string.no_app_matches, query),
                        detail = stringResource(R.string.search_hint),
                        actionLabel = stringResource(R.string.clear_search),
                        onAction = { query = "" },
                    )
                }

                else -> sections.forEach { section ->
                    if (section.key.isNotEmpty()) {
                        item(key = "header:${section.key}") {
                            Spacer(Modifier.height(6.dp))
                            Text(
                                section.key,
                                style = MaterialTheme.typography.labelMedium,
                                color = Indie.TextMuted,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                            )
                        }
                    }
                    items(section.apps, key = { it.packageName }) { app ->
                        AppRow(
                            app = app,
                            onClick = { onLaunch(app) },
                            onLongClick = { onAppInfo(app) },
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AppRow(
    app: LauncherApp,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clip(CardShape)
            .combinedClickable(
                role = Role.Button,
                onClick = onClick,
                onLongClick = onLongClick,
            )
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AppIcon(app, size = 36.dp, corner = 8.dp)
        Spacer(Modifier.width(12.dp))
        Text(
            app.label,
            style = MaterialTheme.typography.titleMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
    }
}
