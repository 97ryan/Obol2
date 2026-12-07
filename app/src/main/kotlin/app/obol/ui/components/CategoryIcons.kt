package app.obol.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Celebration
import androidx.compose.material.icons.rounded.Checkroom
import androidx.compose.material.icons.rounded.ChildCare
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Flight
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LocalCafe
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.LocalGroceryStore
import androidx.compose.material.icons.rounded.LocalHospital
import androidx.compose.material.icons.rounded.LocalMall
import androidx.compose.material.icons.rounded.Medication
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Train
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.Work
import androidx.compose.ui.graphics.vector.ImageVector

/**
 * Curated Material icons for categories. Categories store the stable string
 * key (not the icon itself) so the database never depends on icon class names.
 */
object CategoryIcons {
    val all: List<Pair<String, ImageVector>> = listOf(
        "home" to Icons.Rounded.Home,
        "car" to Icons.Rounded.DirectionsCar,
        "food" to Icons.Rounded.Restaurant,
        "receipt" to Icons.AutoMirrored.Rounded.ReceiptLong,
        "bolt" to Icons.Rounded.Bolt,
        "bag" to Icons.Rounded.LocalMall,
        "savings" to Icons.Rounded.Savings,
        "health" to Icons.Rounded.Medication,
        "groceries" to Icons.Rounded.LocalGroceryStore,
        "coffee" to Icons.Rounded.LocalCafe,
        "fitness" to Icons.Rounded.FitnessCenter,
        "pets" to Icons.Rounded.Pets,
        "school" to Icons.Rounded.School,
        "flight" to Icons.Rounded.Flight,
        "train" to Icons.Rounded.Train,
        "fuel" to Icons.Rounded.LocalGasStation,
        "phone" to Icons.Rounded.PhoneAndroid,
        "internet" to Icons.Rounded.Wifi,
        "movie" to Icons.Rounded.Movie,
        "games" to Icons.Rounded.SportsEsports,
        "music" to Icons.Rounded.MusicNote,
        "clothing" to Icons.Rounded.Checkroom,
        "kids" to Icons.Rounded.ChildCare,
        "love" to Icons.Rounded.Favorite,
        "gift" to Icons.Rounded.CardGiftcard,
        "repairs" to Icons.Rounded.Build,
        "wellness" to Icons.Rounded.Spa,
        "medical" to Icons.Rounded.LocalHospital,
        "party" to Icons.Rounded.Celebration,
        "work" to Icons.Rounded.Work,
        "bank" to Icons.Rounded.AccountBalance,
        "category" to Icons.Rounded.Category,
    )

    private val byKey = all.toMap()

    fun forKey(key: String?): ImageVector = byKey[key] ?: Icons.Rounded.Category
}
