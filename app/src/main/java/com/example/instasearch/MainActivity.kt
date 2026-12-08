package com.example.instasearch

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    primary = Color(0xFFE1306C),
                    secondary = Color(0xFFF77737),
                    surface = Color(0xFF121212),
                    background = Color(0xFF0A0A0A)
                )
            ) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    InstaSearchScreen()
                }
            }
        }
    }
}

enum class SearchFilterType(val label: String, val sitePrefix: String) {
    ALL("All Instagram", "site:instagram.com"),
    POSTS("Posts Only", "site:instagram.com/p/"),
    REELS("Reels Only", "site:instagram.com/reel/"),
    HASHTAG("Hashtag", "site:instagram.com #")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InstaSearchScreen() {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current

    var queryText by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf(SearchFilterType.ALL) }
    var exactMatch by remember { mutableStateOf(false) }
    var targetUsername by remember { mutableStateOf("") }
    var excludeKeywords by remember { mutableStateOf("") }
    var showAdvancedOptions by remember { mutableStateOf(false) }

    val recentSearches = remember {
        mutableStateListOf(
            "site:instagram.com/reel/ موشن گرافیک",
            "site:instagram.com \"کشنده کامل P9\"",
            "site:instagram.com #طراحی_گرافیک"
        )
    }

    val generatedQuery by remember(queryText, selectedFilter, exactMatch, targetUsername, excludeKeywords) {
        derivedStateOf {
            buildGoogleInstagramQuery(
                keyword = queryText,
                filterType = selectedFilter,
                exactMatch = exactMatch,
                username = targetUsername,
                excludeWords = excludeKeywords
            )
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.TravelExplore,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("InstaSearch Pro", fontWeight = FontWeight.Bold)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                OutlinedTextField(
                    value = queryText,
                    onValueChange = { queryText = it },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("Enter keyword, topic, or phrase...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search") },
                    trailingIcon = {
                        if (queryText.isNotEmpty()) {
                            IconButton(onClick = { queryText = "" }) {
                                Icon(Icons.Default.Clear, contentDescription = "Clear")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = {
                        focusManager.clearFocus()
                        if (queryText.isNotBlank()) {
                            if (!recentSearches.contains(generatedQuery)) {
                                recentSearches.add(0, generatedQuery)
                            }
                            launchGoogleSearch(context, generatedQuery)
                        }
                    })
                )
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Content Type",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.Gray
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(SearchFilterType.entries) { filter ->
                            FilterChip(
                                selected = selectedFilter == filter,
                                onClick = { selectedFilter = filter },
                                label = { Text(filter.label) },
                                leadingIcon = if (selectedFilter == filter) {
                                    {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                } else null
                            )
                        }
                    }
                }
            }

            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                    )
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Default.FormatQuote,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Exact Phrase Match (\" \")")
                            }
                            Switch(
                                checked = exactMatch,
                                onCheckedChange = { exactMatch = it }
                            )
                        }

                        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showAdvancedOptions = !showAdvancedOptions }
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "Advanced Filters (Page / Exclusions)",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium
                            )
                            Icon(
                                imageVector = if (showAdvancedOptions) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                contentDescription = null
                            )
                        }

                        if (showAdvancedOptions) {
                            Spacer(modifier = Modifier.height(12.dp))
                            OutlinedTextField(
                                value = targetUsername,
                                onValueChange = { targetUsername = it.trim() },
                                modifier = Modifier.fillMaxWidth(),
                                label = { Text("Specific Page Username (Optional)") },
                                placeholder = { Text("e.g. kameldiesel") },
                                prefix = { Text("@") },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp)
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            OutlinedTextField(
                                value = excludeKeywords,
                                onValueChange = { excludeKeywords = it },
                                modifier = Modifier.fillMaxWidth(),
                                label = { Text("Exclude Words (Comma separated)") },
                                placeholder = { Text("e.g. تبلیغ, فروش") },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp)
                            )
                        }
                    }
                }
            }

            item {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFF1E1E1E),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = "Generated Google Query:",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.Gray
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = generatedQuery,
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xFF8AB4F8)
                        )
                    }
                }
            }

            item {
                Button(
                    onClick = {
                        focusManager.clearFocus()
                        if (queryText.isNotBlank() || targetUsername.isNotBlank()) {
                            if (!recentSearches.contains(generatedQuery)) {
                                recentSearches.add(0, generatedQuery)
                            }
                            launchGoogleSearch(context, generatedQuery)
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp),
                    shape = RoundedCornerShape(16.dp),
                    enabled = queryText.isNotBlank() || targetUsername.isNotBlank()
                ) {
                    Icon(Icons.Default.OpenInBrowser, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Search on Google", style = MaterialTheme.typography.titleMedium)
                }
            }

            if (recentSearches.isNotEmpty()) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Recent Searches",
                            style = MaterialTheme.typography.titleSmall,
                            color = Color.Gray
                        )
                        TextButton(onClick = { recentSearches.clear() }) {
                            Text("Clear All", color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }

                items(recentSearches) { historyItem ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { launchGoogleSearch(context, historyItem) },
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .padding(horizontal = 14.dp, vertical = 12.dp)
                                .fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    Icons.Default.History,
                                    contentDescription = null,
                                    tint = Color.Gray,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = historyItem,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                            Icon(
                                Icons.Default.NorthWest,
                                contentDescription = "Run search",
                                tint = Color.Gray,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(24.dp)) }
        }
    }
}

fun buildGoogleInstagramQuery(
    keyword: String,
    filterType: SearchFilterType,
    exactMatch: Boolean,
    username: String,
    excludeWords: String
): String {
    val sb = StringBuilder()

    if (username.isNotBlank()) {
        val cleanUser = username.removePrefix("@").trim()
        sb.append("site:instagram.com/$cleanUser")
    } else {
        sb.append(filterType.sitePrefix)
    }

    val cleanKeyword = keyword.trim()
    if (cleanKeyword.isNotEmpty()) {
        if (filterType == SearchFilterType.HASHTAG && username.isBlank()) {
            sb.append(cleanKeyword.removePrefix("#").replace(" ", "_"))
        } else {
            sb.append(" ")
            if (exactMatch) {
                sb.append("\"$cleanKeyword\"")
            } else {
                sb.append(cleanKeyword)
            }
        }
    }

    if (excludeWords.isNotBlank()) {
        excludeWords.split(",")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .forEach { word ->
                sb.append(" -$word")
            }
    }

    return sb.toString()
}

fun launchGoogleSearch(context: Context, fullQuery: String) {
    val encodedQuery = Uri.encode(fullQuery)
    val searchUri = Uri.parse("https://www.google.com/search?q=$encodedQuery")
    val intent = Intent(Intent.ACTION_VIEW, searchUri)
    context.startActivity(intent)
}
