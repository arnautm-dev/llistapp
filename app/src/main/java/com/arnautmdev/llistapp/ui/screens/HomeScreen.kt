package com.arnautmdev.llistapp.ui.screens

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowOutward
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.arnautmdev.llistapp.R
import com.arnautmdev.llistapp.data.model.ShoppingList
import com.arnautmdev.llistapp.ui.components.AppBottomNavBar
import com.arnautmdev.llistapp.ui.theme.parseHexColor
import com.arnautmdev.llistapp.ui.viewmodel.ListViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HomeScreen(
    listViewModel: ListViewModel,
    onOpenList: (String) -> Unit,
    onNavigateNewList: () -> Unit,
    onNavigateBottomNav: (String) -> Unit
) {
    val lists by listViewModel.lists.collectAsState()
    val formattedDate = remember {
        val sdf = SimpleDateFormat("EEEE, d 'DE' MMMM", Locale.getDefault())
        sdf.format(Date()).uppercase()
    }

    Scaffold(
        bottomBar = {
            AppBottomNavBar(
                currentRoute = "home",
                onNavigate = onNavigateBottomNav
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onNavigateNewList,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                shape = CircleShape,
                modifier = Modifier.padding(bottom = 8.dp, end = 8.dp)
            ) {
                Icon(Icons.Default.Add, contentDescription = stringResource(R.string.home_new_list))
            }
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 20.dp)
        ) {
            Spacer(modifier = Modifier.height(16.dp))

            // Top Header
            Text(
                text = formattedDate,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.2.sp
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = stringResource(R.string.home_title),
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 28.sp,
                    lineHeight = 34.sp
                ),
                color = MaterialTheme.colorScheme.onBackground
            )

            Spacer(modifier = Modifier.height(24.dp))

            Text(
                text = stringResource(R.string.home_section_title),
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp
                ),
                color = MaterialTheme.colorScheme.onBackground
            )

            Spacer(modifier = Modifier.height(12.dp))

            if (lists.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(24.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.ShoppingBag,
                            contentDescription = null,
                            modifier = Modifier.size(64.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = stringResource(R.string.no_lists_title),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = stringResource(R.string.no_lists_subtitle),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                var draggedItemId by remember { mutableStateOf<String?>(null) }
                var dragOffsetY by remember { mutableFloatStateOf(0f) }
                val lazyListState = rememberLazyListState()

                LazyColumn(
                    state = lazyListState,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    itemsIndexed(
                        items = lists,
                        key = { _, item -> item.id }
                    ) { index, item ->
                        val isDragging = draggedItemId == item.id
                        val elevation by animateDpAsState(
                            targetValue = if (isDragging) 10.dp else 2.dp,
                            label = "dragElevation"
                        )

                        ListCardItem(
                            shoppingList = item,
                            elevation = elevation,
                            modifier = Modifier
                                .zIndex(if (isDragging) 1f else 0f)
                                .graphicsLayer {
                                    translationY = if (isDragging) dragOffsetY else 0f
                                }
                                .pointerInput(lists.size, item.id) {
                                    detectDragGesturesAfterLongPress(
                                        onDragStart = {
                                            draggedItemId = item.id
                                            dragOffsetY = 0f
                                        },
                                        onDrag = { change, dragAmount ->
                                            change.consume()
                                            dragOffsetY += dragAmount.y

                                            val currentIdx = lists.indexOfFirst { it.id == draggedItemId }
                                            if (currentIdx == -1) return@detectDragGesturesAfterLongPress

                                            val itemInfo = lazyListState.layoutInfo.visibleItemsInfo
                                                .firstOrNull { it.key == draggedItemId } ?: return@detectDragGesturesAfterLongPress

                                            val itemCenter = itemInfo.offset + dragOffsetY + itemInfo.size / 2f

                                            val targetInfo = lazyListState.layoutInfo.visibleItemsInfo
                                                .firstOrNull {
                                                    it.key != draggedItemId &&
                                                        it.index in lists.indices &&
                                                        itemCenter >= it.offset &&
                                                        itemCenter <= it.offset + it.size
                                                }

                                            if (targetInfo != null) {
                                                val targetIdx = targetInfo.index
                                                if (targetIdx != currentIdx) {
                                                    val mutable = lists.toMutableList()
                                                    val moved = mutable.removeAt(currentIdx)
                                                    mutable.add(targetIdx, moved)
                                                    dragOffsetY -= (targetInfo.offset - itemInfo.offset)
                                                    listViewModel.reorderLists(mutable)
                                                }
                                            }
                                        },
                                        onDragEnd = {
                                            draggedItemId = null
                                            dragOffsetY = 0f
                                        },
                                        onDragCancel = {
                                            draggedItemId = null
                                            dragOffsetY = 0f
                                        }
                                    )
                                },
                            onClick = { onOpenList(item.id) }
                        )
                    }

                    item {
                        Spacer(modifier = Modifier.height(80.dp))
                    }
                }
            }
        }
    }
}

@Composable
fun ListCardItem(
    shoppingList: ShoppingList,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    elevation: androidx.compose.ui.unit.Dp = 2.dp
) {
    val listColor = remember(shoppingList.color) {
        parseHexColor(shoppingList.color)
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = elevation)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Color indicator bar/circle
            Box(
                modifier = Modifier
                    .size(14.dp, 44.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(listColor)
            )

            Spacer(modifier = Modifier.width(16.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = shoppingList.name,
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp
                    ),
                    color = MaterialTheme.colorScheme.onSurface
                )

                Spacer(modifier = Modifier.height(4.dp))

                val pendingText = if (shoppingList.pendingCount == 1) {
                    stringResource(R.string.pending_items_one)
                } else {
                    stringResource(R.string.pending_items_fmt, shoppingList.pendingCount)
                }

                Text(
                    text = pendingText,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                val total = shoppingList.pendingCount + shoppingList.inCartCount
                val cartText = stringResource(
                    R.string.cart_ratio_fmt,
                    shoppingList.inCartCount,
                    total
                )

                Text(
                    text = cartText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                )
            }

            Icon(
                imageVector = Icons.Default.ArrowOutward,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}
