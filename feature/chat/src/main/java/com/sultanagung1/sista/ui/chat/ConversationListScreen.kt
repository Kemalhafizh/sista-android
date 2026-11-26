package com.sultanagung1.sista.ui.chat

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.outlined.AddComment
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sultanagung1.sista.core.haptics.rememberHapticFeedbackHelper
import com.sultanagung1.sista.core.ui.R as CoreUiR
import com.sultanagung1.sista.core.ui.component.Avatar
import com.sultanagung1.sista.core.ui.component.ButtonVariant
import com.sultanagung1.sista.core.ui.component.CardVariant
import com.sultanagung1.sista.core.ui.component.EmptyState
import com.sultanagung1.sista.core.ui.component.ErrorState
import com.sultanagung1.sista.core.ui.component.FilterChipFlowRow
import com.sultanagung1.sista.core.ui.component.InlineBanner
import com.sultanagung1.sista.core.ui.component.SistaButton
import com.sultanagung1.sista.core.ui.component.SistaCard
import com.sultanagung1.sista.core.ui.component.SistaTextField
import com.sultanagung1.sista.core.ui.component.SistaTopBar
import com.sultanagung1.sista.core.ui.component.SkeletonList
import com.sultanagung1.sista.core.ui.theme.ShellTheme
import com.sultanagung1.sista.core.ui.theme.SistaTheme
import com.sultanagung1.sista.core.ui.theme.Spacing
import com.sultanagung1.sista.core.ui.theme.StatusTone
import com.sultanagung1.sista.core.ui.theme.tabular
import com.sultanagung1.sista.data.model.ConversationItem
import com.sultanagung1.sista.data.model.ParentChildItem
import com.sultanagung1.sista.data.model.TeacherDirectoryItem
import com.sultanagung1.sista.feature.chat.R

enum class ConversationCategory(@param:StringRes val labelRes: Int) {
    ALL(R.string.chat_cat_all),
    HOMEROOM(R.string.chat_cat_homeroom),
    COUNSELING(R.string.chat_cat_counseling),
    ISLAMIC(R.string.chat_cat_islamic),
    ADMINISTRATION(R.string.chat_cat_admin),
}

@Composable
fun ConversationListScreen(
    viewModel: ChatViewModel,
    onNavigateToChatRoom: (String) -> Unit,
    onNavigateBack: () -> Unit,
) {
    val uiState by viewModel.uiState.collectAsState()
    val haptics = rememberHapticFeedbackHelper()
    var showNewConsultationDialog by remember { mutableStateOf(false) }

    // A new consultation's ConversationItem only gets a real (numeric-backed)
    // id once its first message round-trips through the backend - navigate
    // to the chat room only once that resolution actually happens, instead of
    // passing a placeholder id the destination screen could never look up.
    var pendingNewConsultation by remember { mutableStateOf(false) }
    LaunchedEffect(uiState.activeConversation, uiState.errorMessage) {
        val active = uiState.activeConversation
        if (pendingNewConsultation) {
            if (active != null && active.studentId.isNotBlank()) {
                pendingNewConsultation = false
                onNavigateToChatRoom(active.id)
            } else if (uiState.errorMessage != null) {
                pendingNewConsultation = false
            }
        }
    }

    ConversationListContent(
        conversations = uiState.conversations,
        isLoading = uiState.isLoading,
        isParentRole = uiState.isParentRole,
        errorMessage = uiState.errorMessage,
        onRetry = viewModel::loadConversations,
        onOpenConversation = { conv ->
            haptics.tapLight()
            viewModel.openConversation(conv.id)
            onNavigateToChatRoom(conv.id)
        },
        onNewConsultation = {
            haptics.tapMedium()
            showNewConsultationDialog = true
        },
        onNavigateBack = onNavigateBack,
    )

    if (showNewConsultationDialog) {
        LaunchedEffect(Unit) {
            viewModel.loadTeacherDirectory()
            viewModel.loadChildrenForConsultation()
        }
        NewConsultationModal(
            teachers = uiState.availableTeachers,
            isLoadingTeachers = uiState.isLoadingTeachers,
            children = uiState.availableChildren,
            isLoadingChildren = uiState.isLoadingChildren,
            onDismiss = { showNewConsultationDialog = false },
            onStartConsultation = { teacher, child, initialMessage ->
                haptics.success()
                pendingNewConsultation = true
                viewModel.startConsultationWith(teacher, child)
                viewModel.sendMessage(initialMessage)
                showNewConsultationDialog = false
            },
        )
    }
}

/** Stateless conversation list for previews and screenshot tests. */
@Composable
fun ConversationListContent(
    conversations: List<ConversationItem>,
    isLoading: Boolean,
    isParentRole: Boolean,
    errorMessage: String?,
    onRetry: () -> Unit,
    onOpenConversation: (ConversationItem) -> Unit,
    onNewConsultation: () -> Unit,
    onNavigateBack: (() -> Unit)? = null,
    initialSearchQuery: String = "",
    initialCategory: ConversationCategory = ConversationCategory.ALL,
) {
    var searchQuery by rememberSaveable { mutableStateOf(initialSearchQuery) }
    var selectedCategory by rememberSaveable { mutableStateOf(initialCategory) }

    val filteredConversations = remember(conversations, searchQuery, selectedCategory) {
        conversations.filter { item ->
            val matchesQuery = searchQuery.isBlank() ||
                item.recipientName.contains(searchQuery, ignoreCase = true) ||
                item.recipientRole.contains(searchQuery, ignoreCase = true)

            val matchesCategory = when (selectedCategory) {
                ConversationCategory.HOMEROOM ->
                    item.recipientRole.contains("Wali Kelas", ignoreCase = true)
                ConversationCategory.COUNSELING ->
                    item.recipientRole.contains("BK", ignoreCase = true) ||
                        item.recipientRole.contains("Konseling", ignoreCase = true)
                ConversationCategory.ISLAMIC ->
                    item.recipientRole.contains("Tahfidz", ignoreCase = true) ||
                        item.recipientRole.contains("Tahsin", ignoreCase = true) ||
                        item.recipientRole.contains("Arab", ignoreCase = true)
                ConversationCategory.ADMINISTRATION ->
                    item.recipientRole.contains("Tata Usaha", ignoreCase = true) ||
                        item.recipientRole.contains("Keuangan", ignoreCase = true)
                ConversationCategory.ALL -> true
            }

            matchesQuery && matchesCategory
        }
    }

    // The list scrolls beneath a translucent top bar; its divider appears once scrolled.
    val listState = rememberLazyListState()
    val listScrolled by remember {
        derivedStateOf {
            listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 0
        }
    }

    ShellTheme {
        Scaffold(
            topBar = {
                SistaTopBar(
                    title = stringResource(R.string.chat_list_title),
                    subtitle = stringResource(R.string.chat_list_subtitle),
                    onBack = onNavigateBack,
                    translucent = true,
                    showDivider = listScrolled,
                )
            },
            floatingActionButton = {
                // Starting a new consultation picks both a teacher and a child
                // (parent/children is parent-only), so teachers/counsellors only
                // reply to existing threads.
                if (isParentRole) {
                    ExtendedFloatingActionButton(
                        onClick = onNewConsultation,
                        containerColor = SistaTheme.colors.primary,
                        contentColor = SistaTheme.colors.onPrimary,
                        shape = SistaTheme.shapes.large,
                        elevation = FloatingActionButtonDefaults.elevation(0.dp),
                        icon = {
                            Icon(
                                imageVector = Icons.Outlined.AddComment,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                        },
                        text = {
                            Text(
                                text = stringResource(R.string.chat_new_consultation),
                                style = SistaTheme.typography.labelLarge,
                            )
                        },
                    )
                }
            },
            containerColor = SistaTheme.colors.background,
        ) { paddingValues ->
            val categoryLabels = ConversationCategory.entries.associateWith { stringResource(it.labelRes) }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = paddingValues.calculateBottomPadding()),
            ) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = Spacing.screen,
                        end = Spacing.screen,
                        top = paddingValues.calculateTopPadding() + Spacing.sm,
                        bottom = 88.dp,
                    ),
                    verticalArrangement = Arrangement.spacedBy(Spacing.md),
                ) {
                    if (errorMessage != null && conversations.isNotEmpty()) {
                        item(key = "error_banner") {
                            InlineBanner(
                                message = errorMessage,
                                tone = StatusTone.Warning,
                                actionLabel = stringResource(CoreUiR.string.core_reload),
                                onAction = onRetry,
                            )
                        }
                    }

                    item(key = "filters") {
                        Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                            SistaTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                label = stringResource(R.string.chat_search_label),
                                placeholder = stringResource(R.string.chat_search_placeholder),
                                leadingIcon = Icons.Outlined.Search,
                                trailingIcon = if (searchQuery.isNotBlank()) {
                                    {
                                        IconButton(onClick = { searchQuery = "" }) {
                                            Icon(
                                                imageVector = Icons.Outlined.Close,
                                                contentDescription = stringResource(R.string.chat_clear_search),
                                            )
                                        }
                                    }
                                } else null,
                            )

                            FilterChipFlowRow(
                                options = ConversationCategory.entries,
                                selected = selectedCategory,
                                onSelect = { selectedCategory = it },
                                label = { categoryLabels.getValue(it) },
                                contentPadding = PaddingValues(0.dp),
                            )
                        }
                    }

                    when {
                        conversations.isEmpty() && isLoading -> {
                            item(key = "loading") {
                                SkeletonList(rows = 5)
                            }
                        }

                        conversations.isEmpty() && errorMessage != null -> {
                            item(key = "error") {
                                ErrorState(
                                    title = stringResource(R.string.chat_error_title),
                                    body = errorMessage,
                                    onRetry = onRetry,
                                )
                            }
                        }

                        conversations.isEmpty() -> {
                            item(key = "empty") {
                                EmptyState(
                                    title = stringResource(R.string.chat_empty_title),
                                    body = stringResource(
                                        if (isParentRole) R.string.chat_empty_body_parent
                                        else R.string.chat_empty_body_teacher,
                                    ),
                                    icon = Icons.AutoMirrored.Outlined.Chat,
                                )
                            }
                        }

                        else -> {
                            item(key = "count_header") {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = Spacing.xs),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = stringResource(R.string.chat_section_open),
                                        style = SistaTheme.typography.titleMedium,
                                        color = SistaTheme.colors.onSurface,
                                    )
                                    Text(
                                        text = stringResource(R.string.chat_contact_count, filteredConversations.size),
                                        style = SistaTheme.typography.labelMedium.tabular(),
                                        color = SistaTheme.colors.onSurfaceVariant,
                                    )
                                }
                            }

                            if (filteredConversations.isEmpty()) {
                                item(key = "no_match") {
                                    EmptyState(
                                        title = stringResource(R.string.chat_no_match_title),
                                        body = stringResource(R.string.chat_no_match_body),
                                        icon = Icons.Outlined.SearchOff,
                                    )
                                }
                            } else {
                                items(filteredConversations, key = { it.id }) { conv ->
                                    ConversationCard(
                                        item = conv,
                                        onClick = { onOpenConversation(conv) },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ConversationCard(
    item: ConversationItem,
    onClick: () -> Unit,
) {
    val hasUnread = item.unreadCount > 0
    SistaCard(
        modifier = Modifier.fillMaxWidth(),
        onClick = onClick,
        contentPadding = PaddingValues(Spacing.md),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.md),
        ) {
            Box(contentAlignment = Alignment.BottomEnd) {
                Avatar(name = item.recipientName, size = 48.dp)
                if (item.isOnline) {
                    Box(
                        modifier = Modifier
                            .size(13.dp)
                            .clip(CircleShape)
                            .background(SistaTheme.colors.primary)
                            .border(2.dp, SistaTheme.colors.surfaceContainerLowest, CircleShape),
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(Spacing.xxs),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = item.recipientName,
                        style = SistaTheme.typography.titleSmall.copy(
                            fontWeight = if (hasUnread) FontWeight.SemiBold else FontWeight.Medium,
                        ),
                        color = SistaTheme.colors.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(modifier = Modifier.width(Spacing.sm))
                    Text(
                        text = item.lastMessageTime,
                        style = SistaTheme.typography.labelSmall.tabular(),
                        color = if (hasUnread) SistaTheme.colors.primary else SistaTheme.colors.onSurfaceVariant,
                    )
                }

                Text(
                    text = item.recipientRole,
                    style = SistaTheme.typography.labelMedium,
                    color = SistaTheme.colors.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                ) {
                    Text(
                        text = item.lastMessage,
                        style = SistaTheme.typography.bodySmall,
                        color = if (hasUnread) SistaTheme.colors.onSurface else SistaTheme.colors.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    if (hasUnread) {
                        Surface(
                            shape = CircleShape,
                            color = SistaTheme.colors.primary,
                            contentColor = SistaTheme.colors.onPrimary,
                        ) {
                            Text(
                                text = item.unreadCount.toString(),
                                style = SistaTheme.typography.labelSmall.tabular(),
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NewConsultationModal(
    teachers: List<TeacherDirectoryItem>,
    isLoadingTeachers: Boolean,
    children: List<ParentChildItem>,
    isLoadingChildren: Boolean,
    onDismiss: () -> Unit,
    onStartConsultation: (TeacherDirectoryItem, ParentChildItem, String) -> Unit,
) {
    val haptics = rememberHapticFeedbackHelper()
    val defaultMessage = stringResource(R.string.chat_modal_default_message)
    var selectedTeacher by remember(teachers) { mutableStateOf(teachers.firstOrNull()) }
    var selectedChild by remember(children) { mutableStateOf(children.firstOrNull()) }
    var messageText by remember { mutableStateOf(defaultMessage) }

    ShellTheme {
        AlertDialog(
            onDismissRequest = onDismiss,
            shape = SistaTheme.shapes.extraLarge,
            containerColor = SistaTheme.colors.surfaceContainerLowest,
            icon = {
                Icon(
                    imageVector = Icons.Outlined.Forum,
                    contentDescription = null,
                    tint = SistaTheme.colors.primary,
                )
            },
            title = {
                Text(
                    text = stringResource(R.string.chat_modal_title),
                    style = SistaTheme.typography.titleMedium,
                    color = SistaTheme.colors.onSurface,
                )
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(Spacing.md),
                ) {
                    Text(
                        text = stringResource(R.string.chat_modal_pick_teacher),
                        style = SistaTheme.typography.labelLarge,
                        color = SistaTheme.colors.onSurfaceVariant,
                    )

                    when {
                        isLoadingTeachers -> Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = Spacing.md),
                            contentAlignment = Alignment.Center,
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(24.dp),
                                color = SistaTheme.colors.primary,
                            )
                        }

                        teachers.isEmpty() -> Text(
                            text = stringResource(R.string.chat_modal_teachers_empty),
                            style = SistaTheme.typography.bodySmall,
                            color = SistaTheme.colors.onSurfaceVariant,
                        )

                        else -> Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                            teachers.take(6).forEach { teacher ->
                                val isSelected = selectedTeacher?.id == teacher.id
                                SistaCard(
                                    variant = if (isSelected) CardVariant.Highlighted else CardVariant.Outlined,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp),
                                    onClick = {
                                        haptics.tapLight()
                                        selectedTeacher = teacher
                                    },
                                    contentPadding = PaddingValues(horizontal = Spacing.md, vertical = Spacing.sm),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                                    ) {
                                        Icon(
                                            imageVector = if (isSelected) Icons.Outlined.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                                            contentDescription = null,
                                            tint = if (isSelected) SistaTheme.colors.primary else SistaTheme.colors.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = teacher.name,
                                                style = SistaTheme.typography.titleSmall,
                                                color = SistaTheme.colors.onSurface,
                                            )
                                            Text(
                                                text = teacher.subject,
                                                style = SistaTheme.typography.bodySmall,
                                                color = if (isSelected) SistaTheme.colors.onPrimaryContainer else SistaTheme.colors.onSurfaceVariant,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Text(
                        text = stringResource(R.string.chat_modal_pick_child),
                        style = SistaTheme.typography.labelLarge,
                        color = SistaTheme.colors.onSurfaceVariant,
                    )

                    when {
                        isLoadingChildren -> Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = Spacing.sm),
                            contentAlignment = Alignment.Center,
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = SistaTheme.colors.primary,
                            )
                        }

                        children.isEmpty() -> Text(
                            text = stringResource(R.string.chat_modal_children_empty),
                            style = SistaTheme.typography.bodySmall,
                            color = SistaTheme.colors.onSurfaceVariant,
                        )

                        else -> FilterChipFlowRow(
                            options = children,
                            selected = selectedChild ?: children.first(),
                            onSelect = { child ->
                                haptics.tapLight()
                                selectedChild = child
                            },
                            label = { child ->
                                listOfNotNull(child.name, child.classroom).joinToString(" · ")
                            },
                            contentPadding = PaddingValues(0.dp),
                        )
                    }

                    SistaTextField(
                        value = messageText,
                        onValueChange = { messageText = it },
                        label = stringResource(R.string.chat_modal_message_label),
                        singleLine = false,
                        minLines = 2,
                    )
                }
            },
            confirmButton = {
                SistaButton(
                    text = stringResource(R.string.chat_modal_start),
                    onClick = {
                        val teacher = selectedTeacher
                        val child = selectedChild
                        if (messageText.isNotBlank() && teacher != null && child != null) {
                            onStartConsultation(teacher, child, messageText)
                        }
                    },
                    enabled = selectedTeacher != null && selectedChild != null && messageText.isNotBlank(),
                )
            },
            dismissButton = {
                SistaButton(
                    text = stringResource(R.string.chat_modal_cancel),
                    onClick = onDismiss,
                    variant = ButtonVariant.Text,
                )
            },
        )
    }
}
