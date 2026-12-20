package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.HelplineMessage
import com.example.data.model.HelplineStatus
import com.example.data.model.HelplineTicket
import com.example.data.model.Order
import com.example.data.model.UiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.flow.Flow

@Composable
fun HelplineStatusChip(status: HelplineStatus) {
    val (bg, fg) = when (status) {
        HelplineStatus.OPEN -> MaterialTheme.colorScheme.tertiaryContainer to MaterialTheme.colorScheme.onTertiaryContainer
        HelplineStatus.IN_PROGRESS -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
        HelplineStatus.RESOLVED -> MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer
    }
    Surface(color = bg, shape = RoundedCornerShape(50.dp)) {
        Text(
            text = status.label,
            style = MaterialTheme.typography.labelSmall,
            color = fg,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

private fun formatHelplineTime(seconds: Long?): String {
    if (seconds == null || seconds <= 0L) return "Just now"
    return SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()).format(Date(seconds * 1000L))
}

private fun dialOrCopyPhone(context: Context, phone: String) {
    try {
        context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phone")))
    } catch (_: Exception) {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        cm?.setPrimaryClip(ClipData.newPlainText("Phone", phone))
        Toast.makeText(context, "Phone copied", Toast.LENGTH_SHORT).show()
    }
}

private fun copyHelplineText(context: Context, label: String, value: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    cm?.setPrimaryClip(ClipData.newPlainText(label, value))
    Toast.makeText(context, "$label copied", Toast.LENGTH_SHORT).show()
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomerHelplineSheet(
    ticketsState: UiState<List<HelplineTicket>>,
    userName: String,
    userPhone: String?,
    initialOrder: Order? = null,
    isBusy: Boolean,
    observeMessages: (String) -> Flow<UiState<List<HelplineMessage>>>,
    onMarkRead: (String) -> Unit,
    onCreateTicket: (
        subject: String,
        message: String,
        orderId: String?,
        billNumber: String?,
        onCreated: (String) -> Unit
    ) -> Unit,
    onSendReply: (ticket: HelplineTicket, message: String, onSent: () -> Unit) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val tickets = (ticketsState as? UiState.Success)?.data.orEmpty()

    var selectedTicketId by remember { mutableStateOf<String?>(null) }
    var isComposingNew by remember { mutableStateOf(false) }

    LaunchedEffect(initialOrder?.id, tickets.size) {
        if (initialOrder != null) {
            val matching = tickets.firstOrNull { it.orderId == initialOrder.id }
            if (matching != null) {
                selectedTicketId = matching.id
                isComposingNew = false
            } else {
                selectedTicketId = null
                isComposingNew = true
            }
        }
    }

    val activeTicket = selectedTicketId?.let { id -> tickets.firstOrNull { it.id == id } }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
                .navigationBarsPadding()
                .imePadding()
                .padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    if (activeTicket != null || (isComposingNew && tickets.isNotEmpty())) {
                        IconButton(
                            onClick = {
                                selectedTicketId = null
                                isComposingNew = false
                            },
                            modifier = Modifier.testTag("helpline_back_to_list_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Back to tickets"
                            )
                        }
                    } else {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = CircleShape,
                            modifier = Modifier.size(40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.SupportAgent,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                    }
                    Column {
                        Text(
                            text = when {
                                activeTicket != null -> activeTicket.subject
                                isComposingNew -> "Message NB Shop Helpline"
                                else -> "NB Shop Helpline"
                            },
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = when {
                                activeTicket != null -> activeTicket.billNumber?.let { "Linked Bill: $it · ${activeTicket.parsedStatus.label}" }
                                    ?: "Status: ${activeTicket.parsedStatus.label}"
                                isComposingNew -> "Direct message support with NB Admin team"
                                else -> "Live message support for orders, cancellations & returns"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                if (activeTicket == null && !isComposingNew) {
                    OutlinedButton(
                        onClick = { isComposingNew = true },
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("helpline_new_ticket_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("New Chat")
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            when {
                activeTicket != null -> {
                    HelplineConversationThread(
                        ticket = activeTicket,
                        viewerIsAdmin = false,
                        isBusy = isBusy,
                        observeMessages = observeMessages,
                        onMarkRead = onMarkRead,
                        onSendReply = onSendReply
                    )
                }

                isComposingNew || (ticketsState is UiState.Success && tickets.isEmpty()) -> {
                    val quickTopics = listOf(
                        "Order Cancellation Help",
                        "Return / Refund Query",
                        "Delivery Partner Update",
                        "Bill / Price Issue",
                        "Product Question"
                    )
                    var subjectInput by remember(initialOrder?.id) {
                        mutableStateOf(
                            initialOrder?.let { "Help with ${it.effectiveBillNumber}" } ?: ""
                        )
                    }
                    var messageInput by remember { mutableStateOf("") }
                    var errorText by remember { mutableStateOf<String?>(null) }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (initialOrder != null) {
                            Surface(
                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                                shape = MaterialTheme.shapes.medium,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = "Linked Order: ${initialOrder.effectiveBillNumber} (${initialOrder.parsedStatus.label})",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = "${initialOrder.items.size} item(s) · ${formatCurrency(initialOrder.totalAmount)} · ${com.example.data.model.sanitizeStoreName(initialOrder.sellerName)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                }
                            }
                        }

                        Text(
                            text = "Quick Topics",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(quickTopics) { topic ->
                                FilterChip(
                                    selected = subjectInput.equals(topic, ignoreCase = true),
                                    onClick = {
                                        subjectInput = if (initialOrder != null) {
                                            "$topic (${initialOrder.effectiveBillNumber})"
                                        } else {
                                            topic
                                        }
                                        errorText = null
                                    },
                                    label = { Text(topic) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                                    )
                                )
                            }
                        }

                        OutlinedTextField(
                            value = subjectInput,
                            onValueChange = { subjectInput = it; errorText = null },
                            label = { Text("Subject") },
                            placeholder = { Text("e.g., Need help with return / order") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("helpline_subject_input")
                        )

                        OutlinedTextField(
                            value = messageInput,
                            onValueChange = { messageInput = it; errorText = null },
                            label = { Text("Your Message") },
                            placeholder = { Text("Write your question or issue for NB Shop Admin…") },
                            minLines = 3,
                            maxLines = 5,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("helpline_first_message_input")
                        )

                        if (!userPhone.isNullOrBlank()) {
                            Text(
                                text = "NB Admin can also reach you on $userName ($userPhone).",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        if (errorText != null) {
                            Text(
                                text = errorText ?: "",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }

                        Button(
                            onClick = {
                                when {
                                    subjectInput.trim().length < 3 ->
                                        errorText = "Please enter a subject (at least 3 characters)."
                                    messageInput.trim().isEmpty() ->
                                        errorText = "Please enter your message."
                                    else -> onCreateTicket(
                                        subjectInput.trim(),
                                        messageInput.trim(),
                                        initialOrder?.id,
                                        initialOrder?.effectiveBillNumber
                                    ) { newTicketId ->
                                        isComposingNew = false
                                        selectedTicketId = newTicketId
                                    }
                                }
                            },
                            enabled = !isBusy,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("helpline_create_ticket_button")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(if (isBusy) "Sending…" else "Send Message to NB Shop")
                        }
                    }
                }

                ticketsState is UiState.Loading -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(220.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                }

                ticketsState is UiState.Error -> {
                    Text(
                        text = ticketsState.message,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(16.dp)
                    )
                }

                else -> {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 440.dp),
                        contentPadding = PaddingValues(vertical = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(tickets, key = { it.id }) { ticket ->
                            Card(
                                onClick = { selectedTicketId = ticket.id },
                                shape = MaterialTheme.shapes.large,
                                colors = CardDefaults.cardColors(
                                    containerColor = if (ticket.unreadByUser) {
                                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainerLow
                                    }
                                ),
                                modifier = Modifier.testTag("helpline_ticket_card_${ticket.id}")
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            modifier = Modifier.weight(1f).padding(end = 8.dp)
                                        ) {
                                            if (ticket.unreadByUser) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(9.dp)
                                                        .clip(CircleShape)
                                                        .background(MaterialTheme.colorScheme.primary)
                                                )
                                            }
                                            Text(
                                                text = ticket.subject,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        HelplineStatusChip(status = ticket.parsedStatus)
                                    }

                                    if (!ticket.billNumber.isNullOrBlank()) {
                                        Text(
                                            text = "Order Bill: ${ticket.billNumber}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.secondary
                                        )
                                    }

                                    Text(
                                        text = if (ticket.lastSenderRole == "ADMIN") {
                                            "NB Admin: ${ticket.lastMessage}"
                                        } else {
                                            "You: ${ticket.lastMessage}"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )

                                    Text(
                                        text = formatHelplineTime(ticket.updatedAt?.seconds ?: ticket.createdAt?.seconds),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminHelplineInboxSheet(
    ticketsState: UiState<List<HelplineTicket>>,
    isBusy: Boolean,
    observeMessages: (String) -> Flow<UiState<List<HelplineMessage>>>,
    onMarkRead: (String) -> Unit,
    onSendReply: (ticket: HelplineTicket, message: String, onSent: () -> Unit) -> Unit,
    onUpdateTicketStatus: (ticketId: String, status: HelplineStatus) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val tickets = (ticketsState as? UiState.Success)?.data.orEmpty()

    var selectedFilter by remember { mutableStateOf("All") }
    var selectedTicketId by remember { mutableStateOf<String?>(null) }
    val activeTicket = selectedTicketId?.let { id -> tickets.firstOrNull { it.id == id } }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
                .navigationBarsPadding()
                .imePadding()
                .padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    if (activeTicket != null) {
                        IconButton(
                            onClick = { selectedTicketId = null },
                            modifier = Modifier.testTag("admin_helpline_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Back to Helpline Inbox"
                            )
                        }
                    } else {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = CircleShape,
                            modifier = Modifier.size(40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.SupportAgent,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                    }
                    Column {
                        Text(
                            text = activeTicket?.subject ?: "NB Admin Helpline Inbox",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (activeTicket != null) {
                                "${activeTicket.userName} · ${activeTicket.userEmail}"
                            } else {
                                "${tickets.count { it.unreadByAdmin }} unread · ${tickets.size} total customer messages"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                if (activeTicket != null) {
                    HelplineStatusChip(status = activeTicket.parsedStatus)
                }
            }

            if (activeTicket != null) {
                // Buyer Contact & Order Strip + Status Switcher
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = buildString {
                                        append(activeTicket.userName)
                                        if (!activeTicket.userPhone.isNullOrBlank()) {
                                            append(" · ${activeTicket.userPhone}")
                                        }
                                    },
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold
                                )
                                if (!activeTicket.billNumber.isNullOrBlank()) {
                                    Text(
                                        text = "Order Bill: ${activeTicket.billNumber}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                            if (!activeTicket.userPhone.isNullOrBlank()) {
                                Row {
                                    IconButton(onClick = { dialOrCopyPhone(context, activeTicket.userPhone) }) {
                                        Icon(
                                            Icons.Rounded.Call,
                                            contentDescription = "Call customer",
                                            tint = MaterialTheme.colorScheme.secondary
                                        )
                                    }
                                    IconButton(onClick = { copyHelplineText(context, "Phone", activeTicket.userPhone) }) {
                                        Icon(
                                            Icons.Rounded.ContentCopy,
                                            contentDescription = "Copy customer phone"
                                        )
                                    }
                                }
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            HelplineStatus.entries.forEach { statusOption ->
                                FilterChip(
                                    selected = activeTicket.parsedStatus == statusOption,
                                    onClick = { onUpdateTicketStatus(activeTicket.id, statusOption) },
                                    label = { Text(statusOption.label) },
                                    leadingIcon = if (activeTicket.parsedStatus == statusOption) {
                                        { Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                    } else {
                                        null
                                    }
                                )
                            }
                        }
                    }
                }

                HelplineConversationThread(
                    ticket = activeTicket,
                    viewerIsAdmin = true,
                    isBusy = isBusy,
                    observeMessages = observeMessages,
                    onMarkRead = onMarkRead,
                    onSendReply = onSendReply
                )
            } else {
                val filterOptions = remember { listOf("All", "Unread", "Open", "In Progress", "Resolved") }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(filterOptions) { option ->
                        FilterChip(
                            selected = selectedFilter == option,
                            onClick = { selectedFilter = option },
                            label = {
                                val label = when (option) {
                                    "Unread" -> "Unread (${tickets.count { it.unreadByAdmin }})"
                                    else -> option
                                }
                                Text(label)
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                            )
                        )
                    }
                }

                when (ticketsState) {
                    is UiState.Loading -> Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(220.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                    is UiState.Error -> Text(
                        text = ticketsState.message,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(12.dp)
                    )
                    is UiState.Success -> {
                        val filtered = tickets.filter { ticket ->
                            when (selectedFilter) {
                                "Unread" -> ticket.unreadByAdmin
                                "Open" -> ticket.parsedStatus == HelplineStatus.OPEN
                                "In Progress" -> ticket.parsedStatus == HelplineStatus.IN_PROGRESS
                                "Resolved" -> ticket.parsedStatus == HelplineStatus.RESOLVED
                                else -> true
                            }
                        }
                        if (filtered.isEmpty()) {
                            Card(
                                shape = MaterialTheme.shapes.large,
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
                            ) {
                                Text(
                                    text = "No customer helpline messages under \"$selectedFilter\".",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(18.dp)
                                )
                            }
                        } else {
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 460.dp),
                                contentPadding = PaddingValues(vertical = 4.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                items(filtered, key = { it.id }) { ticket ->
                                    Card(
                                        onClick = { selectedTicketId = ticket.id },
                                        shape = MaterialTheme.shapes.large,
                                        colors = CardDefaults.cardColors(
                                            containerColor = if (ticket.unreadByAdmin) {
                                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                                            } else {
                                                MaterialTheme.colorScheme.surfaceContainerLow
                                            }
                                        ),
                                        modifier = Modifier.testTag("admin_helpline_ticket_${ticket.id}")
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(14.dp),
                                            verticalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                    modifier = Modifier.weight(1f).padding(end = 8.dp)
                                                ) {
                                                    if (ticket.unreadByAdmin) {
                                                        Box(
                                                            modifier = Modifier
                                                                .size(9.dp)
                                                                .clip(CircleShape)
                                                                .background(MaterialTheme.colorScheme.primary)
                                                        )
                                                    }
                                                    Text(
                                                        text = ticket.userName,
                                                        style = MaterialTheme.typography.titleSmall,
                                                        fontWeight = FontWeight.Bold,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                                HelplineStatusChip(status = ticket.parsedStatus)
                                            }
                                            Text(
                                                text = ticket.subject + (ticket.billNumber?.let { " · $it" } ?: ""),
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.primary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = ticket.lastMessage,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "${ticket.userPhone ?: ticket.userEmail} · ${formatHelplineTime(ticket.updatedAt?.seconds ?: ticket.createdAt?.seconds)}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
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
    }
}

@Composable
private fun HelplineConversationThread(
    ticket: HelplineTicket,
    viewerIsAdmin: Boolean,
    isBusy: Boolean,
    observeMessages: (String) -> Flow<UiState<List<HelplineMessage>>>,
    onMarkRead: (String) -> Unit,
    onSendReply: (ticket: HelplineTicket, message: String, onSent: () -> Unit) -> Unit
) {
    val messagesFlow = remember(ticket.id) { observeMessages(ticket.id) }
    val messagesState by messagesFlow.collectAsStateWithLifecycle(initialValue = UiState.Loading)
    val listState = rememberLazyListState()
    var replyDraft by remember(ticket.id) { mutableStateOf("") }

    val shouldMarkRead = if (viewerIsAdmin) ticket.unreadByAdmin else ticket.unreadByUser
    LaunchedEffect(ticket.id, shouldMarkRead) {
        if (shouldMarkRead) {
            onMarkRead(ticket.id)
        }
    }

    val messages = (messagesState as? UiState.Success)?.data.orEmpty()
    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            shape = MaterialTheme.shapes.large,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 200.dp, max = 330.dp)
        ) {
            when (val state = messagesState) {
                is UiState.Loading -> Box(
                    modifier = Modifier.fillMaxWidth().height(200.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
                is UiState.Error -> Box(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(state.message, color = MaterialTheme.colorScheme.error)
                }
                is UiState.Success -> {
                    if (state.data.isEmpty()) {
                        Box(
                            modifier = Modifier.fillMaxWidth().height(200.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "No messages yet. Start the conversation below.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        LazyColumn(
                            state = listState,
                            contentPadding = PaddingValues(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(state.data, key = { it.id }) { msg ->
                                val isMine = if (viewerIsAdmin) {
                                    msg.senderRole.equals("ADMIN", ignoreCase = true)
                                } else {
                                    !msg.senderRole.equals("ADMIN", ignoreCase = true)
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = if (isMine) Arrangement.End else Arrangement.Start
                                ) {
                                    Surface(
                                        color = if (isMine) {
                                            MaterialTheme.colorScheme.primaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.secondaryContainer
                                        },
                                        shape = RoundedCornerShape(
                                            topStart = 14.dp,
                                            topEnd = 14.dp,
                                            bottomStart = if (isMine) 14.dp else 4.dp,
                                            bottomEnd = if (isMine) 4.dp else 14.dp
                                        ),
                                        modifier = Modifier.widthIn(max = 280.dp)
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                            verticalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            Text(
                                                text = msg.senderName.ifBlank {
                                                    if (msg.senderRole.equals("ADMIN", ignoreCase = true)) "NB Admin" else "Customer"
                                                },
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = if (isMine) {
                                                    MaterialTheme.colorScheme.onPrimaryContainer
                                                } else {
                                                    MaterialTheme.colorScheme.onSecondaryContainer
                                                }
                                            )
                                            Text(
                                                text = msg.message,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = if (isMine) {
                                                    MaterialTheme.colorScheme.onPrimaryContainer
                                                } else {
                                                    MaterialTheme.colorScheme.onSecondaryContainer
                                                }
                                            )
                                            Text(
                                                text = formatHelplineTime(msg.createdAt?.seconds),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (isMine) {
                                                    MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.72f)
                                                } else {
                                                    MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.72f)
                                                }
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

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = replyDraft,
                onValueChange = { replyDraft = it },
                placeholder = {
                    Text(if (viewerIsAdmin) "Reply to ${ticket.userName}…" else "Type a reply to NB Shop…")
                },
                maxLines = 3,
                modifier = Modifier
                    .weight(1f)
                    .testTag("helpline_reply_input")
            )
            IconButton(
                onClick = {
                    val text = replyDraft.trim()
                    if (text.isNotEmpty()) {
                        onSendReply(ticket, text) {
                            replyDraft = ""
                        }
                    }
                },
                enabled = !isBusy && replyDraft.trim().isNotEmpty(),
                colors = IconButtonDefaults.filledIconButtonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier
                    .size(48.dp)
                    .testTag("helpline_send_reply_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Send,
                    contentDescription = "Send helpline message"
                )
            }
        }
    }
}
