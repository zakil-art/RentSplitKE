package com.example.rentsplitke.data

import com.example.rentsplitke.model.Expense
import com.example.rentsplitke.model.House
import com.example.rentsplitke.model.Payment
import com.example.rentsplitke.model.User
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class RentSplitRepository {
    private val auth = FirebaseAuth.getInstance()
    private val database = FirebaseDatabase.getInstance().reference

    init {
        // Enable offline persistence to help with connectivity issues
        try {
            FirebaseDatabase.getInstance().setPersistenceEnabled(true)
        } catch (e: Exception) {
            // Persistence can only be set once
        }
    }

    val currentUser = auth.currentUser

    fun observeUser(uid: String): Flow<User?> = callbackFlow {
        val ref = database.child("users").child(uid)
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                trySend(snapshot.getValue(User::class.java))
            }
            override fun onCancelled(error: DatabaseError) {
                close(error.toException())
            }
        }
        ref.addValueEventListener(listener)
        awaitClose { ref.removeEventListener(listener) }
    }

    fun observeHouse(houseId: String): Flow<House?> = callbackFlow {
        val ref = database.child("houses").child(houseId)
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                trySend(snapshot.getValue(House::class.java))
            }
            override fun onCancelled(error: DatabaseError) {
                close(error.toException())
            }
        }
        ref.addValueEventListener(listener)
        awaitClose { ref.removeEventListener(listener) }
    }

    fun observeExpenses(houseId: String): Flow<List<Expense>> = callbackFlow {
        val ref = database.child("expenses").child(houseId)
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val expenses = snapshot.children.mapNotNull { it.getValue(Expense::class.java) }
                trySend(expenses.sortedByDescending { it.timestamp })
            }
            override fun onCancelled(error: DatabaseError) {
                close(error.toException())
            }
        }
        ref.addValueEventListener(listener)
        awaitClose { ref.removeEventListener(listener) }
    }

    fun observePayments(houseId: String): Flow<List<Payment>> = callbackFlow {
        val ref = database.child("payments").child(houseId)
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val payments = snapshot.children.mapNotNull { it.getValue(Payment::class.java) }
                trySend(payments)
            }
            override fun onCancelled(error: DatabaseError) {
                close(error.toException())
            }
        }
        ref.addValueEventListener(listener)
        awaitClose { ref.removeEventListener(listener) }
    }

    suspend fun addExpense(houseId: String, expense: Expense) {
        val ref = database.child("expenses").child(houseId).push()
        val newExpense = expense.copy(id = ref.key ?: "")
        ref.setValue(newExpense).await()
    }

    suspend fun addPayment(houseId: String, payment: Payment) {
        val ref = database.child("payments").child(houseId).push()
        val newPayment = payment.copy(id = ref.key ?: "")
        ref.setValue(newPayment).await()
    }

    suspend fun createHouse(name: String, creatorId: String): String {
        try {
            val houseId = database.child("houses").push().key ?: ""
            val inviteCode = (100000..999999).random().toString()
            val house = House(id = houseId, name = name, inviteCode = inviteCode, members = mapOf(creatorId to true))
            
            database.child("houses").child(houseId).setValue(house).await()
            database.child("users").child(creatorId).child("houseId").setValue(houseId).await()
            
            return houseId
        } catch (e: Exception) {
            android.util.Log.e("RentSplit", "Error creating house", e)
            throw e
        }
    }

    suspend fun joinHouse(inviteCode: String, userId: String): Boolean {
        // This is a bit inefficient for Realtime DB without indexing, but for a demo it's fine
        val snapshot = database.child("houses").get().await()
        for (houseSnapshot in snapshot.children) {
            val house = houseSnapshot.getValue(House::class.java)
            if (house?.inviteCode == inviteCode) {
                val houseId = house.id
                database.child("houses").child(houseId).child("members").child(userId).setValue(true).await()
                database.child("users").child(userId).child("houseId").setValue(houseId).await()
                return true
            }
        }
        return false
    }
}
