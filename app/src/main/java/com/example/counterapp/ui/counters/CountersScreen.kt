package com.example.counterapp.ui.counters

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.counterapp.R
import com.example.counterapp.data.MoveDirection
import com.example.counterapp.data.local.PageEntity
import com.example.counterapp.data.local.SoundInfo
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

@Composable
fun CountersScreen(viewModel: CountersViewModel, modifier: Modifier = Modifier) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    Surface(modifier.fillMaxSize()) {
        // Waiting for the pages lets the pager restore the right one after a rotation.
        if (state.pages.isNotEmpty()) PagedCounters(state.pages, state.customSounds, viewModel)
    }
}

@Composable
private fun PagedCounters(
    pages: List<PageContent>,
    customSounds: List<SoundInfo>,
    viewModel: CountersViewModel,
) {
    val currentPages by rememberUpdatedState(pages)
    val pagerState = rememberPagerState { currentPages.size }
    // The pager may still point after the last page just after a deletion.
    val pageIndex = pagerState.currentPage.coerceAtMost(pages.lastIndex)
    val content = pages[pageIndex]

    var isReordering by rememberSaveable { mutableStateOf(false) }
    // Saved separately so that an open dialog survives a screen rotation.
    var dialog by rememberSaveable { mutableStateOf<ScreenDialog?>(null) }
    var dialogTargetId by rememberSaveable { mutableStateOf<Long?>(null) }

    fun open(newDialog: ScreenDialog, targetId: Long? = null) {
        dialogTargetId = targetId
        dialog = newDialog
    }

    BackHandler(enabled = isReordering) { isReordering = false }

    val snackbarHostState = remember { SnackbarHostState() }
    val resources = LocalResources.current
    LaunchedEffect(viewModel, resources) {
        viewModel.messages.collect { snackbarHostState.showSnackbar(resources.getString(it)) }
    }
    LaunchedEffect(viewModel, pagerState) {
        viewModel.createdPages.collect { id ->
            // The new page reaches the list a little after its creation.
            val index = snapshotFlow { currentPages.indexOfFirst { it.page.id == id } }
                .first { it >= 0 }
            pagerState.animateScrollToPage(index)
        }
    }

    Scaffold(
        topBar = {
            Column {
                CountersTopBar(
                    pages = pages,
                    pageIndex = pageIndex,
                    isReordering = isReordering,
                    onReorderingChange = { isReordering = it },
                    viewModel = viewModel,
                    openDialog = ::open,
                )
                PageTabs(
                    pages = pages.map { it.page },
                    selectedIndex = pageIndex,
                    onSelect = { pagerState.animateScrollToPage(it) },
                )
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            if (!isReordering) {
                FloatingActionButton(onClick = { open(ScreenDialog.CREATE_COUNTER) }) {
                    Icon(painterResource(R.drawable.ic_add), stringResource(R.string.new_counter))
                }
            }
        },
    ) { innerPadding ->
        HorizontalPager(
            state = pagerState,
            // Following ids keeps the same page on screen when the order changes.
            key = { pages.getOrNull(it)?.page?.id ?: -it },
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) { index ->
            pages.getOrNull(index)?.let {
                CounterList(
                    content = it,
                    isReordering = isReordering,
                    viewModel = viewModel,
                    openDialog = ::open,
                )
            }
        }
    }

    ImportConfirmation(viewModel)
    dialog?.let { current ->
        ScreenDialogs(
            dialog = current,
            targetId = dialogTargetId,
            pages = pages,
            currentPage = content,
            customSounds = customSounds,
            viewModel = viewModel,
            onDismiss = { dialog = null },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CountersTopBar(
    pages: List<PageContent>,
    pageIndex: Int,
    isReordering: Boolean,
    onReorderingChange: (Boolean) -> Unit,
    viewModel: CountersViewModel,
    openDialog: (ScreenDialog, Long?) -> Unit,
) {
    val content = pages[pageIndex]
    val pageId = content.page.id
    TopAppBar(
        title = {
            Text(
                stringResource(R.string.counters_title),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        actions = {
            if (isReordering) {
                if (pages.size > 1) {
                    IconButton(
                        onClick = { viewModel.movePage(pageId, MoveDirection.UP) },
                        enabled = pageIndex > 0,
                    ) {
                        Icon(
                            painterResource(R.drawable.ic_move_left),
                            stringResource(R.string.move_page_left),
                        )
                    }
                    IconButton(
                        onClick = { viewModel.movePage(pageId, MoveDirection.DOWN) },
                        enabled = pageIndex < pages.lastIndex,
                    ) {
                        Icon(
                            painterResource(R.drawable.ic_move_right),
                            stringResource(R.string.move_page_right),
                        )
                    }
                }
                TextButton(onClick = { onReorderingChange(false) }) {
                    Text(stringResource(R.string.reorder_done))
                }
                return@TopAppBar
            }
            if (content.sections.isNotEmpty() || pages.size > 1) {
                IconButton(onClick = { onReorderingChange(true) }) {
                    Icon(painterResource(R.drawable.ic_reorder), stringResource(R.string.reorder))
                }
            }
            IconButton(onClick = { openDialog(ScreenDialog.CREATE_GROUP, null) }) {
                Icon(painterResource(R.drawable.ic_new_group), stringResource(R.string.new_group))
            }
            TopMenu(
                viewModel = viewModel,
                pageOptions = buildList {
                    add(MenuOption(R.string.new_page) { openDialog(ScreenDialog.CREATE_PAGE, null) })
                    add(
                        MenuOption(R.string.rename_page) {
                            openDialog(ScreenDialog.RENAME_PAGE, pageId)
                        },
                    )
                    add(
                        MenuOption(R.string.page_sound) {
                            openDialog(ScreenDialog.PAGE_SOUND, pageId)
                        },
                    )
                    // There must always be one page left.
                    if (pages.size > 1) {
                        add(
                            MenuOption(R.string.delete_page) {
                                openDialog(ScreenDialog.DELETE_PAGE, pageId)
                            },
                        )
                    }
                    add(MenuOption(R.string.my_sounds) { openDialog(ScreenDialog.CUSTOM_SOUNDS, null) })
                },
            )
        },
    )
}

private val MinFixedTabWidth = 120.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PageTabs(
    pages: List<PageEntity>,
    selectedIndex: Int,
    onSelect: suspend (Int) -> Unit,
) {
    val scope = rememberCoroutineScope()
    val tabs = @Composable {
        pages.forEachIndexed { index, page ->
            Tab(
                selected = index == selectedIndex,
                onClick = { scope.launch { onSelect(index) } },
                text = { Text(page.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                unselectedContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
    BoxWithConstraints {
        // Scrollable tabs are always left-aligned, so only use them when space runs out.
        if (maxWidth / pages.size >= MinFixedTabWidth) {
            PrimaryTabRow(selectedTabIndex = selectedIndex, tabs = tabs)
        } else {
            PrimaryScrollableTabRow(selectedTabIndex = selectedIndex, tabs = tabs)
        }
    }
}
