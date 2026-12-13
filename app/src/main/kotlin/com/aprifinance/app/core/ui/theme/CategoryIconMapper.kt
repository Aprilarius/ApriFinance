package com.aprifinance.app.core.ui.theme

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AttachMoney
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Laptop
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.Subscriptions
import androidx.compose.ui.graphics.vector.ImageVector

object CategoryIconMapper {
  fun iconFor(key: String): ImageVector = when (key.lowercase()) {
    "groceries" -> Icons.Rounded.ShoppingCart
    "cafe" -> Icons.Rounded.Restaurant
    "transport" -> Icons.Rounded.DirectionsCar
    "housing" -> Icons.Rounded.Home
    "health" -> Icons.Rounded.Favorite
    "shopping" -> Icons.Rounded.ShoppingBag
    "subscriptions" -> Icons.Rounded.Subscriptions
    "entertainment" -> Icons.Rounded.Movie
    "salary" -> Icons.Rounded.Payments
    "freelance" -> Icons.Rounded.Laptop
    "gift" -> Icons.Rounded.CardGiftcard
    "card" -> Icons.Rounded.CreditCard
    "cash" -> Icons.Rounded.AttachMoney
    "savings" -> Icons.Rounded.Savings
    "wallet" -> Icons.Rounded.AccountBalanceWallet
    else -> Icons.Rounded.Category
  }
}
