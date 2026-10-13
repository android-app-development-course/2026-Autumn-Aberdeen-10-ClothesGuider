package cn.yizhuang.app.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import cn.yizhuang.app.R
import cn.yizhuang.app.data.*

@Composable fun InventoryScreen(state: LoadState<List<InventoryItem>>, images: ImageStore,
    retry: () -> Unit, savedCategory: String?, onSavedCategoryConsumed: () -> Unit, onAdd: () -> Unit, onEdit: (String) -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var categoryKey by rememberSaveable { mutableStateOf<String?>(null) }
    LaunchedEffect(savedCategory) {
        savedCategory?.let {
            tab = if (Category.valueOf(it).isBeauty) 1 else 0
            query = ""; categoryKey = null
            onSavedCategoryConsumed()
        }
    }
    Column(Modifier.fillMaxSize()) {
        PrimaryTabRow(selectedTabIndex = tab) {
            listOf(R.string.wardrobe, R.string.beauty_library).forEachIndexed { index, label ->
                Tab(selected = tab == index, onClick = { tab = index; categoryKey = null }, text = { Text(stringResource(label)) })
            }
        }
        OutlinedTextField(query, { query = it }, Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
            singleLine = true, label = { Text(stringResource(R.string.search_items)) })
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(categoryKey == null, { categoryKey = null }, label = { Text(stringResource(R.string.all_categories)) })
            Category.entries.filter { it.isBeauty == (tab == 1) }.forEach { category ->
                FilterChip(categoryKey == category.name, { categoryKey = category.name }, label = { Text(stringResource(category.label)) })
            }
        }
        when (state) {
            LoadState.Loading -> LoadingPanel(Modifier.weight(1f))
            LoadState.Failed -> ErrorPanel(retry)
            is LoadState.Ready -> {
                val filtered = filterItems(state.value, query, categoryKey?.let(Category::valueOf), tab == 1)
                LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    item {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(stringResource(R.string.item_count, filtered.size), style = MaterialTheme.typography.titleMedium)
                            FilledTonalButton(onClick = onAdd) { Icon(Icons.Outlined.Add, null); Text(stringResource(R.string.add_item)) }
                        }
                    }
                    if (filtered.isEmpty()) item {
                        Column(Modifier.fillMaxWidth().padding(vertical = 24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text(stringResource(if (query.isNotBlank() || categoryKey != null) R.string.no_search_results else R.string.empty_library_title),
                                style = MaterialTheme.typography.titleLarge)
                            Text(stringResource(if (query.isNotBlank() || categoryKey != null) R.string.no_search_results_body else R.string.empty_library_body))
                        }
                    }
                    items(filtered, key = { it.id }) { item ->
                        OutlinedCard(onClick = { onEdit(item.id) }) {
                            Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
                                ItemPhoto(images.resolve(item.imageRef), item.category, Modifier.size(80.dp))
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(item.name, style = MaterialTheme.typography.titleMedium)
                                    Text(listOf(stringResource(item.category.label), item.color).filter(String::isNotBlank).joinToString(" · "),
                                        style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    if (item.tags.isNotBlank()) Text(item.tags, style = MaterialTheme.typography.labelMedium)
                                    if (item.category.isBeauty && item.purpose.isNotBlank()) Text(item.purpose, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
