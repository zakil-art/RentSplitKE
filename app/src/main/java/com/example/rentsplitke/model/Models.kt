package com.example.rentsplitke.model

data class User(
    val uid: String = "",
    val name: String = "",
    val email: String = "",
    val houseId: String? = null
)

data class House(
    val id: String = "",
    val name: String = "",
    val inviteCode: String = "",
    val members: Map<String, Boolean> = emptyMap() // userId -> true
)

data class Expense(
    val id: String = "",
    val title: String = "",
    val amount: Double = 0.0,
    val category: String = "Other",
    val paidBy: String = "",
    val timestamp: Long = System.currentTimeMillis(),
    val splitWith: List<String> = emptyList(), // List of user IDs
    val billNumber: String? = null, // e.g., Paybill or Account Number
    val tillNumber: String? = null
)

data class Payment(
    val id: String = "",
    val from: String = "",
    val to: String = "",
    val amount: Double = 0.0,
    val timestamp: Long = System.currentTimeMillis()
)

enum class ExpenseCategory(val displayName: String, val icon: String) {
    RENT("🏠 Rent", "house"),
    TOKENS("⚡ Tokens", "bolt"),
    WIFI("📶 WiFi", "wifi"),
    SHOPPING("🍲 Shopping", "shopping_cart"),
    OTHER("⚙️ Other", "category")
}
