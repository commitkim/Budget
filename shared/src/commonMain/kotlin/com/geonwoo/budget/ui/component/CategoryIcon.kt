package com.geonwoo.budget.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.automirrored.outlined.Help
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Chair
import androidx.compose.material.icons.filled.Checkroom
import androidx.compose.material.icons.filled.ChildCare
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.DeliveryDining
import androidx.compose.material.icons.filled.DirectionsBus
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Flight
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.HomeWork
import androidx.compose.material.icons.filled.LocalBar
import androidx.compose.material.icons.filled.LocalCafe
import androidx.compose.material.icons.filled.LocalConvenienceStore
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Sell
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Subscriptions
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp

val iconKeys: List<String> = listOf(
    "restaurant",
    "delivery",
    "cafe",
    "bar",
    "grocery",
    "store",
    "shopping",
    "clothes",
    "furniture",
    "transport",
    "car",
    "home",
    "utility",
    "wifi",
    "phone",
    "subscription",
    "shield",
    "health",
    "fitness",
    "movie",
    "music",
    "game",
    "book",
    "school",
    "pets",
    "flight",
    "gift",
    "group",
    "spa",
    "child",
    "tax",
    "card",
    "bank",
    "wallet",
    "savings",
    "sell",
    "star",
    "trending",
    "money",
    "favorite",
    "more"
)

@Composable
fun CategoryIcon(
    iconKey: String,
    color: Color,
    modifier: Modifier = Modifier,
    size: Int = 40
) {
    Box(
        modifier = modifier
            .size(size.dp)
            .background(color.copy(alpha = 0.14f), CircleShape)
            .border(1.dp, color.copy(alpha = 0.25f), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = iconFor(iconKey),
            contentDescription = null,
            modifier = Modifier.size((size * 0.54f).dp),
            tint = color
        )
    }
}

fun iconFor(key: String): ImageVector = when (key) {
    "restaurant" -> Icons.Filled.Restaurant
    "delivery" -> Icons.Filled.DeliveryDining
    "cafe" -> Icons.Filled.LocalCafe
    "bar" -> Icons.Filled.LocalBar
    "grocery" -> Icons.Filled.ShoppingCart
    "store" -> Icons.Filled.LocalConvenienceStore
    "shopping" -> Icons.Filled.ShoppingBag
    "clothes" -> Icons.Filled.Checkroom
    "furniture" -> Icons.Filled.Chair
    "transport" -> Icons.Filled.DirectionsBus
    "car" -> Icons.Filled.DirectionsCar
    "home" -> Icons.Filled.HomeWork
    "utility" -> Icons.Filled.Bolt
    "wifi" -> Icons.Filled.Wifi
    "phone" -> Icons.Filled.PhoneAndroid
    "subscription" -> Icons.Filled.Subscriptions
    "shield" -> Icons.Filled.VerifiedUser
    "health" -> Icons.Filled.LocalHospital
    "fitness" -> Icons.Filled.FitnessCenter
    "movie" -> Icons.Filled.Movie
    "music" -> Icons.Filled.MusicNote
    "game" -> Icons.Filled.SportsEsports
    "book" -> Icons.Filled.Book
    "school" -> Icons.Filled.School
    "pets" -> Icons.Filled.Pets
    "flight" -> Icons.Filled.Flight
    "gift" -> Icons.Filled.CardGiftcard
    "group" -> Icons.Filled.Groups
    "spa" -> Icons.Filled.Spa
    "child" -> Icons.Filled.ChildCare
    "tax" -> Icons.AutoMirrored.Filled.ReceiptLong
    "card" -> Icons.Filled.CreditCard
    "bank" -> Icons.Filled.AccountBalance
    "wallet" -> Icons.Filled.AccountBalanceWallet
    "savings" -> Icons.Filled.Savings
    "sell" -> Icons.Filled.Sell
    "star" -> Icons.Filled.Star
    "trending" -> Icons.AutoMirrored.Filled.TrendingUp
    "money" -> Icons.Filled.AttachMoney
    "favorite" -> Icons.Filled.Favorite
    "more" -> Icons.Filled.MoreHoriz
    else -> Icons.AutoMirrored.Outlined.Help
}
