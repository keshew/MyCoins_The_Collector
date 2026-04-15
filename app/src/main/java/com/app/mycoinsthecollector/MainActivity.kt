package com.app.mycoinsthecollector

import android.app.Application
import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.AndroidViewModel
import com.app.mycoinsthecollector.ui.theme.MyCoinsTheCollectorTheme
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

class MainActivity : ComponentActivity() {
    private val viewModel: CoinCollectionViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyCoinsTheCollectorTheme {
                CoinCollectorApp(viewModel = viewModel)
            }
        }
    }
}

enum class AppTab(val title: String) {
    CATALOG("Catalog"),
    COLLECTION("Collection"),
    WISHLIST("Wishlist"),
    STATS("Stats"),
    ACHIEVEMENTS("Achievements"),
    SETTINGS("Settings")
}

data class Coin(
    val country: String,
    val denomination: String,
    val year: Int,
    val material: String,
    val marketPrice: Double,
    val imageName: String? = null,
    val description: String,
    val purchasePlace: String,
    val condition: String,
    val id: String = UUID.randomUUID().toString()
)

class CoinCollectionViewModel(application: Application) : AndroidViewModel(application) {
    private val prefs = application.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    val catalog = mutableStateListOf<Coin>()
    val collection = mutableStateListOf<Coin>()
    val wishlist = mutableStateListOf<Coin>()

    var notificationsEnabled by mutableStateOf(prefs.getBoolean(NOTIFICATIONS_KEY, true))
        private set

    init {
        catalog.addAll(sampleCatalog())
        collection.addAll(loadCoins(COLLECTION_KEY))
        wishlist.addAll(loadCoins(WISHLIST_KEY))
    }

    fun setNotifications(enabled: Boolean) {
        notificationsEnabled = enabled
        prefs.edit().putBoolean(NOTIFICATIONS_KEY, enabled).apply()
    }

    fun addToCollection(coin: Coin) {
        if (collection.none { it.id == coin.id }) {
            collection.add(coin)
            saveCoins(COLLECTION_KEY, collection)
        }
    }

    fun removeFromCollection(coin: Coin) {
        collection.removeAll { it.id == coin.id }
        saveCoins(COLLECTION_KEY, collection)
    }

    fun addToWishlist(coin: Coin) {
        if (wishlist.none { it.id == coin.id }) {
            wishlist.add(coin)
            saveCoins(WISHLIST_KEY, wishlist)
        }
    }

    fun removeFromWishlist(coin: Coin) {
        wishlist.removeAll { it.id == coin.id }
        saveCoins(WISHLIST_KEY, wishlist)
    }

    fun addCustomCoin(
        country: String,
        denomination: String,
        year: Int,
        material: String,
        marketPrice: Double,
        description: String,
        purchasePlace: String,
        condition: String
    ) {
        val coin = Coin(
            country = country,
            denomination = denomination,
            year = year,
            material = material,
            marketPrice = marketPrice,
            imageName = null,
            description = description,
            purchasePlace = purchasePlace,
            condition = condition
        )
        addToCollection(coin)
    }

    fun totalMarketPrice(): Double = collection.sumOf { it.marketPrice }

    fun uniqueCountriesCount(): Int = collection.map { it.country }.toSet().size

    private fun saveCoins(key: String, coins: List<Coin>) {
        val json = JSONArray()
        coins.forEach { coin -> json.put(coin.toJson()) }
        prefs.edit().putString(key, json.toString()).apply()
    }

    private fun loadCoins(key: String): List<Coin> {
        val raw = prefs.getString(key, null) ?: return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            buildList {
                for (index in 0 until array.length()) {
                    val obj = array.optJSONObject(index) ?: continue
                    add(obj.toCoin())
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun Coin.toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("country", country)
        put("denomination", denomination)
        put("year", year)
        put("material", material)
        put("marketPrice", marketPrice)
        put("imageName", imageName)
        put("description", description)
        put("purchasePlace", purchasePlace)
        put("condition", condition)
    }

    private fun JSONObject.toCoin(): Coin {
        return Coin(
            id = optString("id", UUID.randomUUID().toString()),
            country = optString("country", "Unknown"),
            denomination = optString("denomination", "Unknown"),
            year = optInt("year", 0),
            material = optString("material", "Unknown"),
            marketPrice = optDouble("marketPrice", 0.0),
            imageName = optString("imageName").ifBlank { null },
            description = optString("description", ""),
            purchasePlace = optString("purchasePlace", ""),
            condition = optString("condition", "")
        )
    }

    companion object {
        private const val PREFS_NAME = "coin_collection_prefs"
        private const val COLLECTION_KEY = "coin_collection"
        private const val WISHLIST_KEY = "coin_wishlist"
        private const val NOTIFICATIONS_KEY = "notifications_enabled"

        private fun sampleCatalog(): List<Coin> {
            return listOf(
                Coin(
                    country = "France",
                    denomination = "10 Euro",
                    year = 2014,
                    material = "Silver 333",
                    marketPrice = 68.5,
                    imageName = "france_2014_gallic_rooster",
                    description = "The Gallic Rooster is a symbol of France.",
                    purchasePlace = "Paris Mint",
                    condition = "UNC"
                ),
                Coin("USA", "1 Dollar", 1921, "Silver", 35.0, "usa_1_dollar", "Morgan Dollar", "eBay", "Good"),
                Coin("Russia", "5 Kopeks", 1899, "Copper", 15.0, "russia_5_kopeks", "Nicholas II", "Antique Store", "Very Good"),
                Coin("Canada", "2 Dollars", 1996, "Nickel", 7.5, "canada_2_dollars", "Toonie", "Coin Show", "Excellent"),
                Coin("UK", "1 Pound", 1983, "Nickel-Brass", 12.0, "uk_1_pound", "Queen Elizabeth", "Collector", "Fine"),
                Coin("Germany", "50 Pfennig", 1950, "Cupro-Nickel", 5.0, "germany_50_pfennig", "Post-war", "Market", "Good"),
                Coin("France", "5 Francs", 1925, "Silver", 20.0, "france_5_francs", "Rooster Design", "Online", "VG"),
                Coin("Italy", "10 Lire", 1954, "Aluminum", 3.0, "italy_10_lire", "Post-war", "Show", "Good"),
                Coin("Japan", "10 Yen", 1964, "Bronze", 1.5, "japan_10_yen", "Tokyo Olympics", "Shop", "Excellent"),
                Coin("Brazil", "1000 Reis", 1900, "Copper", 25.0, "brazil_1000_reis", "Old Coin", "Auction", "Fine"),
                Coin("Australia", "50 Cents", 1966, "Cupro-Nickel", 10.0, "australia_50_cents", "Emu Design", "Collector", "Good"),
                Coin("Mexico", "5 Pesos", 1970, "Silver", 18.0, "mexico_5_pesos", "Commemorative", "eBay", "VG"),
                Coin("India", "10 Rupees", 1991, "Nickel-Brass", 7.0, "india_10_rupees", "Economic Reform", "Market", "Good"),
                Coin("China", "1 Yuan", 1987, "Copper", 2.0, "china_1_yuan", "Dragon Design", "Shop", "Excellent"),
                Coin("South Africa", "1 Rand", 1961, "Nickel", 6.0, "southafrica_1_rand", "Springbok", "Collector", "Good"),
                Coin("Sweden", "1 Krona", 1965, "Cupro-Nickel", 4.5, "sweden_1_krona", "King Gustaf", "Auction", "Fine"),
                Coin("Norway", "5 Kroner", 1948, "Silver", 30.0, "norway_5_kroner", "Post-war Design", "Market", "VG"),
                Coin("Netherlands", "1 Gulden", 1975, "Nickel", 7.0, "netherlands_1_gulden", "Wilhelmina", "Shop", "Good"),
                Coin("Poland", "10 Zloty", 1939, "Silver", 22.0, "poland_10_zloty", "Pre-war Coin", "Collector", "Fine"),
                Coin("Czech Republic", "5 Korun", 2000, "NiBrAl", 3.5, "czech_5_korun", "Millennium Coin", "Online", "Excellent"),
                Coin("Belgium", "50 Centimes", 1960, "Copper", 5.0, "belgium_50_centimes", "King Baudouin", "Show", "Good")
            )
        }
    }
}

@Composable
fun CoinCollectorApp(viewModel: CoinCollectionViewModel) {
    var currentTab by rememberSaveable { mutableStateOf(AppTab.CATALOG.name) }
    var selectedCoin by remember { mutableStateOf<Coin?>(null) }
    var showAddCoinDialog by remember { mutableStateOf(false) }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        floatingActionButton = {
            if (AppTab.valueOf(currentTab) == AppTab.COLLECTION) {
                FloatingActionButton(onClick = { showAddCoinDialog = true }) {
                    Icon(Icons.Default.Add, contentDescription = "Add coin")
                }
            }
        },
        bottomBar = {
            NavigationBar {
                AppTab.entries.forEach { tab ->
                    NavigationBarItem(
                        selected = currentTab == tab.name,
                        onClick = { currentTab = tab.name },
                        icon = {
                            Icon(
                                imageVector = tab.icon(),
                                contentDescription = tab.title
                            )
                        },
                        label = { Text(tab.title) }
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(Color(0xFFF6F8FD))
        ) {
            when (AppTab.valueOf(currentTab)) {
                AppTab.CATALOG -> CoinListScreen(
                    title = "Catalog",
                    coins = viewModel.catalog,
                    onCoinClick = { selectedCoin = it },
                    emptyText = "Catalog is empty"
                )

                AppTab.COLLECTION -> CoinListScreen(
                    title = "My Collection",
                    coins = viewModel.collection,
                    onCoinClick = { selectedCoin = it },
                    onDeleteCoin = { viewModel.removeFromCollection(it) },
                    footer = "Total Price: $${"%.2f".format(viewModel.totalMarketPrice())}",
                    emptyText = "Add your first coin using the + button"
                )

                AppTab.WISHLIST -> CoinListScreen(
                    title = "Wishlist",
                    coins = viewModel.wishlist,
                    onCoinClick = { selectedCoin = it },
                    onDeleteCoin = { viewModel.removeFromWishlist(it) },
                    emptyText = "Wishlist is empty"
                )

                AppTab.STATS -> StatsScreen(viewModel)
                AppTab.ACHIEVEMENTS -> AchievementsScreen(viewModel)
                AppTab.SETTINGS -> SettingsScreen(viewModel)
            }
        }
    }

    selectedCoin?.let { coin ->
        CoinDetailsDialog(
            coin = coin,
            inCollection = viewModel.collection.any { it.id == coin.id },
            inWishlist = viewModel.wishlist.any { it.id == coin.id },
            onDismiss = { selectedCoin = null },
            onToggleCollection = {
                if (viewModel.collection.any { it.id == coin.id }) {
                    viewModel.removeFromCollection(coin)
                } else {
                    viewModel.addToCollection(coin)
                }
            },
            onToggleWishlist = {
                if (viewModel.wishlist.any { it.id == coin.id }) {
                    viewModel.removeFromWishlist(coin)
                } else {
                    viewModel.addToWishlist(coin)
                }
            }
        )
    }

    if (showAddCoinDialog) {
        AddCoinDialog(
            onDismiss = { showAddCoinDialog = false },
            onSave = { country, denomination, year, material, price, description, purchasePlace, condition ->
                viewModel.addCustomCoin(
                    country = country,
                    denomination = denomination,
                    year = year,
                    material = material,
                    marketPrice = price,
                    description = description,
                    purchasePlace = purchasePlace,
                    condition = condition
                )
                showAddCoinDialog = false
            }
        )
    }
}

private fun AppTab.icon() = when (this) {
    AppTab.CATALOG -> Icons.Default.Book
    AppTab.COLLECTION -> Icons.Default.ShoppingCart
    AppTab.WISHLIST -> Icons.Default.Favorite
    AppTab.STATS -> Icons.Default.BarChart
    AppTab.ACHIEVEMENTS -> Icons.Default.Star
    AppTab.SETTINGS -> Icons.Default.Settings
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CoinListScreen(
    title: String,
    coins: List<Coin>,
    onCoinClick: (Coin) -> Unit,
    onDeleteCoin: ((Coin) -> Unit)? = null,
    footer: String? = null,
    emptyText: String
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Text(
            text = title,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(16.dp)
        )

        if (coins.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Text(emptyText, color = Color.Gray)
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(coins, key = { it.id }) { coin ->
                    CoinCard(
                        coin = coin,
                        onClick = { onCoinClick(coin) },
                        onDelete = onDeleteCoin?.let { delete -> { delete(coin) } }
                    )
                }
            }
        }

        footer?.let {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFE5EEFF))
            ) {
                Text(
                    text = it,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(16.dp)
                )
            }
        }
    }
}

@Composable
fun CoinCard(
    coin: Coin,
    onClick: () -> Unit,
    onDelete: (() -> Unit)? = null
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CoinImage(coin = coin, size = 80)

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${coin.country} • ${coin.year}",
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${coin.denomination} • $${"%.2f".format(coin.marketPrice)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.Gray
                )
                Text(
                    text = coin.material,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFF6A6A6A)
                )
            }

            onDelete?.let {
                IconButton(onClick = it) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Delete",
                        tint = Color(0xFFB23A48)
                    )
                }
            }
        }
    }
}

@Composable
fun CoinImage(coin: Coin, size: Int) {
    val context = LocalContext.current
    val imageResId = remember(coin.imageName) {
        if (coin.imageName.isNullOrBlank()) 0 else {
            context.resources.getIdentifier(coin.imageName, "drawable", context.packageName)
        }
    }

    if (imageResId != 0) {
        Image(
            painter = painterResource(id = imageResId),
            contentDescription = coin.country,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(size.dp)
                .background(Color(0xFFF2F4FA), RoundedCornerShape(14.dp))
        )
    } else {
        Box(
            modifier = Modifier
                .size(size.dp)
                .background(Color(0xFFF2F4FA), RoundedCornerShape(14.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.Info,
                contentDescription = null,
                tint = Color(0xFF7582A0)
            )
        }
    }
}

@Composable
fun CoinDetailsDialog(
    coin: Coin,
    inCollection: Boolean,
    inWishlist: Boolean,
    onDismiss: () -> Unit,
    onToggleCollection: () -> Unit,
    onToggleWishlist: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Coin Details") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CoinImage(coin = coin, size = 120)
                DetailRow("Country", coin.country)
                DetailRow("Denomination", coin.denomination)
                DetailRow("Year", coin.year.toString())
                DetailRow("Material", coin.material)
                DetailRow("Price", "$${"%.2f".format(coin.marketPrice)}")
                DetailRow("Condition", coin.condition)
                DetailRow("Purchase Place", coin.purchasePlace)
                DetailRow("Description", coin.description)
            }
        },
        confirmButton = {
            Column(horizontalAlignment = Alignment.End) {
                TextButton(onClick = onToggleCollection) {
                    Text(if (inCollection) "Remove from Collection" else "Add to Collection")
                }
                TextButton(onClick = onToggleWishlist) {
                    Text(if (inWishlist) "Remove from Wishlist" else "Add to Wishlist")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Close")
            }
        }
    )
}

@Composable
fun DetailRow(title: String, value: String) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            color = Color(0xFF4E5A77)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium
        )
        HorizontalDivider(modifier = Modifier.padding(top = 6.dp))
    }
}

@Composable
fun StatsScreen(viewModel: CoinCollectionViewModel) {
    val rows = listOf(
        "Collected Coins" to viewModel.collection.size.toString(),
        "Coins in Wishlist" to viewModel.wishlist.size.toString(),
        "Total Market Price" to "$${"%.2f".format(viewModel.totalMarketPrice())}",
        "Unique Countries" to viewModel.uniqueCountriesCount().toString()
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Statistics", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
        rows.forEach { (title, value) ->
            Card(
                colors = CardDefaults.cardColors(containerColor = Color.White),
                shape = RoundedCornerShape(14.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(title, modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                    Text(value, style = MaterialTheme.typography.bodyLarge, color = Color(0xFF4E5A77))
                }
            }
        }
    }
}

@Composable
fun AchievementsScreen(viewModel: CoinCollectionViewModel) {
    val achievements = listOf(
        "First 5 coins collected" to (viewModel.collection.size >= 5),
        "10 coins collected" to (viewModel.collection.size >= 10),
        "20 coins in wishlist" to (viewModel.wishlist.size >= 20),
        "Collected coins from 3+ countries" to (viewModel.uniqueCountriesCount() >= 3),
        "Total market value over $1000" to (viewModel.totalMarketPrice() >= 1000)
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text("Achievements", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
        achievements.forEach { (title, achieved) ->
            Card(colors = CardDefaults.cardColors(containerColor = Color.White)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (achieved) Icons.Default.Star else Icons.Default.StarOutline,
                        contentDescription = null,
                        tint = if (achieved) Color(0xFF2E7D32) else Color.Gray
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(title, color = if (achieved) Color.Black else Color(0xFF777777))
                }
            }
        }
    }
}

@Composable
fun SettingsScreen(viewModel: CoinCollectionViewModel) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("Settings", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)

        Card(colors = CardDefaults.cardColors(containerColor = Color.White)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Enable Notifications", modifier = Modifier.weight(1f))
                Switch(
                    checked = viewModel.notificationsEnabled,
                    onCheckedChange = { viewModel.setNotifications(it) }
                )
            }
        }
    }
}

@Composable
fun AddCoinDialog(
    onDismiss: () -> Unit,
    onSave: (String, String, Int, String, Double, String, String, String) -> Unit
) {
    var country by remember { mutableStateOf("") }
    var denomination by remember { mutableStateOf("") }
    var yearText by remember { mutableStateOf("") }
    var material by remember { mutableStateOf("") }
    var priceText by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var purchasePlace by remember { mutableStateOf("") }
    var condition by remember { mutableStateOf("") }

    val isValid = country.isNotBlank() &&
        denomination.isNotBlank() &&
        material.isNotBlank() &&
        yearText.toIntOrNull() != null &&
        priceText.toDoubleOrNull() != null

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add New Coin") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(value = country, onValueChange = { country = it }, label = { Text("Country") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = denomination, onValueChange = { denomination = it }, label = { Text("Denomination") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = yearText, onValueChange = { yearText = it }, label = { Text("Year") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = material, onValueChange = { material = it }, label = { Text("Material") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = priceText, onValueChange = { priceText = it }, label = { Text("Market Price") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = condition, onValueChange = { condition = it }, label = { Text("Condition") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = purchasePlace, onValueChange = { purchasePlace = it }, label = { Text("Purchase Place") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Description") }, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val year = yearText.toIntOrNull() ?: return@Button
                    val price = priceText.toDoubleOrNull() ?: return@Button
                    onSave(country, denomination, year, material, price, description, purchasePlace, condition)
                },
                enabled = isValid
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
