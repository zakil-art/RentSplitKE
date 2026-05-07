package com.example.rentsplitke.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.rentsplitke.data.RentSplitRepository
import com.example.rentsplitke.logic.Debt
import com.example.rentsplitke.logic.FairnessEngine
import com.example.rentsplitke.model.Expense
import com.example.rentsplitke.model.House
import com.example.rentsplitke.model.Payment
import com.example.rentsplitke.model.User
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class RentSplitViewModel(private val repository: RentSplitRepository = RentSplitRepository()) : ViewModel() {
    
    private val auth = FirebaseAuth.getInstance()
    
    private val _user = MutableStateFlow<User?>(null)
    val user: StateFlow<User?> = _user.asStateFlow()

    private val _house = MutableStateFlow<House?>(null)
    val house: StateFlow<House?> = _house.asStateFlow()

    private val _expenses = MutableStateFlow<List<Expense>>(emptyList())
    val expenses: StateFlow<List<Expense>> = _expenses.asStateFlow()

    private val _payments = MutableStateFlow<List<Payment>>(emptyList())
    val payments: StateFlow<List<Payment>> = _payments.asStateFlow()

    private val _debts = MutableStateFlow<List<Debt>>(emptyList())
    val debts: StateFlow<List<Debt>> = _debts.asStateFlow()

    private val _houseMembers = MutableStateFlow<Map<String, User>>(emptyMap())
    val houseMembers: StateFlow<Map<String, User>> = _houseMembers.asStateFlow()

    private var observationJob: Job? = null

    init {
        // Listen for auth changes to reload data
        viewModelScope.launch {
            callbackFlow {
                val listener = FirebaseAuth.AuthStateListener { trySend(it.currentUser) }
                auth.addAuthStateListener(listener)
                awaitClose { auth.removeAuthStateListener(listener) }
            }.collect { firebaseUser ->
                observationJob?.cancel()
                if (firebaseUser != null) {
                    startObserving(firebaseUser.uid)
                } else {
                    clearData()
                }
            }
        }
    }

    private fun startObserving(uid: String) {
        observationJob = viewModelScope.launch {
            repository.observeUser(uid).collect { user ->
                _user.value = user
                user?.houseId?.let { houseId ->
                    observeHouseData(houseId)
                }
            }
        }
    }

    private fun clearData() {
        _user.value = null
        _house.value = null
        _expenses.value = emptyList()
        _payments.value = emptyList()
        _debts.value = emptyList()
        _houseMembers.value = emptyMap()
    }

    private fun observeHouseData(houseId: String) {
        viewModelScope.launch {
            repository.observeHouse(houseId).collect { house ->
                _house.value = house
                recalculateDebts()
                house?.members?.keys?.forEach { memberId ->
                    launch {
                        repository.observeUser(memberId).collect { memberUser ->
                            if (memberUser != null) {
                                val current = _houseMembers.value.toMutableMap()
                                current[memberId] = memberUser
                                _houseMembers.value = current
                            }
                        }
                    }
                }
            }
        }
        viewModelScope.launch {
            repository.observeExpenses(houseId).collect { expenseList ->
                _expenses.value = expenseList
                recalculateDebts()
            }
        }
        viewModelScope.launch {
            repository.observePayments(houseId).collect { paymentList ->
                _payments.value = paymentList
                recalculateDebts()
            }
        }
    }

    private fun recalculateDebts() {
        val members = _house.value?.members?.keys?.toList() ?: return
        val balances = FairnessEngine.calculateBalances(_expenses.value, _payments.value, members)
        _debts.value = FairnessEngine.simplifyDebts(balances)
    }

    fun logout() {
        auth.signOut()
    }

    fun addExpense(title: String, amount: Double, category: String, billNumber: String? = null, tillNumber: String? = null) {
        val houseId = _user.value?.houseId ?: return
        val userId = auth.currentUser?.uid ?: return
        viewModelScope.launch {
            val expense = Expense(
                title = title,
                amount = amount,
                category = category,
                paidBy = userId,
                billNumber = billNumber,
                tillNumber = tillNumber
            )
            repository.addExpense(houseId, expense)
        }
    }

    fun settleDebt(toUserId: String, amount: Double) {
        val houseId = _user.value?.houseId ?: return
        val fromUserId = auth.currentUser?.uid ?: return
        viewModelScope.launch {
            val payment = Payment(
                from = fromUserId,
                to = toUserId,
                amount = amount
            )
            repository.addPayment(houseId, payment)
        }
    }

    fun createHouse(name: String) {
        val userId = auth.currentUser?.uid ?: return
        viewModelScope.launch {
            repository.createHouse(name, userId)
        }
    }

    fun joinHouse(inviteCode: String) {
        val userId = auth.currentUser?.uid ?: return
        viewModelScope.launch {
            repository.joinHouse(inviteCode, userId)
        }
    }
}
