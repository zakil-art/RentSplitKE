package com.example.rentsplitke.logic

import com.example.rentsplitke.model.Expense
import com.example.rentsplitke.model.Payment

data class Debt(
    val from: String,
    val to: String,
    val amount: Double
)

object FairnessEngine {
    fun calculateBalances(
        expenses: List<Expense>,
        payments: List<Payment>,
        members: List<String>
    ): Map<String, Double> {
        val balances = members.associateWith { 0.0 }.toMutableMap()

        for (expense in expenses) {
            val paidBy = expense.paidBy
            val amount = expense.amount
            val splitWith = expense.splitWith.ifEmpty { members }
            
            if (splitWith.isEmpty()) continue
            
            val share = amount / splitWith.size
            
            balances[paidBy] = (balances[paidBy] ?: 0.0) + amount
            
            for (userId in splitWith) {
                balances[userId] = (balances[userId] ?: 0.0) - share
            }
        }

        for (payment in payments) {
            balances[payment.from] = (balances[payment.from] ?: 0.0) + payment.amount
            balances[payment.to] = (balances[payment.to] ?: 0.0) - payment.amount
        }
        
        return balances
    }

    fun simplifyDebts(balances: Map<String, Double>): List<Debt> {
        val creditors = balances.filter { it.value > 0.01 }
            .map { it.key to it.value }
            .sortedByDescending { it.second }
            .toMutableList()
            
        val debtors = balances.filter { it.value < -0.01 }
            .map { it.key to -it.value }
            .sortedByDescending { it.second }
            .toMutableList()
        
        val debts = mutableListOf<Debt>()
        
        var i = 0
        var j = 0
        
        while (i < creditors.size && j < debtors.size) {
            val creditor = creditors[i]
            val debtor = debtors[j]
            
            val amount = minOf(creditor.second, debtor.second)
            debts.add(Debt(from = debtor.first, to = creditor.first, amount = amount))
            
            creditors[i] = creditor.first to (creditor.second - amount)
            debtors[j] = debtor.first to (debtor.second - amount)
            
            if (creditors[i].second < 0.01) i++
            if (debtors[j].second < 0.01) j++
        }
        
        return debts
    }
}
