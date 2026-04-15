package com.example.tiffinapp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import android.os.Bundle
import android.app.Activity
import android.content.Context
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.razorpay.Checkout
import com.razorpay.PaymentResultListener
import org.json.JSONObject
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.outlined.AccessTime
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material3.RadioButton
import androidx.compose.foundation.Image
import androidx.compose.ui.res.painterResource
class MainActivity : ComponentActivity(), PaymentResultListener {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Checkout.preload(applicationContext)
        setContent {
            MaterialTheme(
                colorScheme = lightColorScheme()
            ) {
                TiffinApp()
            }
        }
    }

    override fun onPaymentSuccess(razorpayPaymentId: String?) {
        Toast.makeText(this, "Payment Successful: $razorpayPaymentId", Toast.LENGTH_LONG).show()
        // Here you would typically notify your TiffinApp to clear cart / show success
    }

    override fun onPaymentError(code: Int, response: String?) {
        Toast.makeText(this, "Payment Failed: $response", Toast.LENGTH_LONG).show()
    }
}

data class TiffinItem(
    val id: Int,
    val name: String,
    val category: String,
    val description: String,
    val price: Int,
    val oldPrice: Int? = null,
    val rating: Double,
    val time: String,
    val imageRes: Int   // 👈 ADD THIS
)
data class OrderItem(
    val name: String = "",
    val quantity: Int = 0,
    val price: Int = 0
)
data class CartItem(
    val item: TiffinItem,
    val quantity: Int
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TiffinApp() {
    val context = LocalContext.current
    val sharedPref = remember { context.getSharedPreferences("TiffinAppPrefs", Context.MODE_PRIVATE) }
    val db = FirebaseFirestore.getInstance()
    val items = remember {
            listOf(
                TiffinItem(1, "Mini Veg Tiffin", "Veg", "2 roti, sabzi, dal, rice", 70, 90, 4.3, "20 min", R.drawable.veg),
                TiffinItem(2, "Regular Tiffin", "Best Seller", "4 roti, 2 sabzi, dal, rice, salad", 120, 150, 4.7, "25 min", R.drawable.thali1),
                TiffinItem(3, "Healthy Diet Tiffin", "Healthy", "Low oil sabzi, brown rice, salad", 140, 170, 4.6, "30 min", R.drawable.thali2),
                TiffinItem(4, "Maharashtrian Special", "Special", "Bhaji, poli, amti, rice, sweet", 160, 190, 4.8, "35 min", R.drawable.thali3),
                TiffinItem(5, "Student Budget Tiffin", "Budget", "3 roti, sabzi, dal", 80, 100, 4.2, "18 min", R.drawable.veg),
                TiffinItem(6, "Sunday Paneer Tiffin", "Premium", "Paneer sabzi, pulao, roti, sweet", 180, 220, 4.9, "40 min", R.drawable.paneer)
            )
        }
    val cartItems = remember { mutableStateListOf<CartItem>() }

    var isLoggedIn by remember { mutableStateOf(sharedPref.getBoolean("isLoggedIn", false)) }
    var showRegister by remember { mutableStateOf(false) }

    var registeredName by remember { mutableStateOf(sharedPref.getString("userName", "") ?: "") }
    var registeredEmail by remember { mutableStateOf(sharedPref.getString("userEmail", "") ?: "") }
    var registeredPassword by remember { mutableStateOf(sharedPref.getString("userPass", "") ?: "") }

    var currentUserName by remember { mutableStateOf(sharedPref.getString("userName", "Guest") ?: "Guest") }

    var selectedTab by remember { mutableStateOf("home") }
    var searchText by remember { mutableStateOf("") }
    var showCheckout by remember { mutableStateOf(false) }

    fun saveLoginStatus(loggedIn: Boolean, name: String, email: String, pass: String) {
        sharedPref.edit().apply {
            putBoolean("isLoggedIn", loggedIn)
            putString("userName", name)
            putString("userEmail", email)
            putString("userPass", pass)
            apply()
        }
    }

    fun getQuantity(itemId: Int): Int {
        return cartItems.find { it.item.id == itemId }?.quantity ?: 0
    }

    fun addToCart(item: TiffinItem) {
        val existingIndex = cartItems.indexOfFirst { it.item.id == item.id }
        if (existingIndex >= 0) {
            val existing = cartItems[existingIndex]
            cartItems[existingIndex] = existing.copy(quantity = existing.quantity + 1)
        } else {
            cartItems.add(CartItem(item, 1))
        }
    }

    fun increaseQty(item: TiffinItem) {
        val index = cartItems.indexOfFirst { it.item.id == item.id }
        if (index >= 0) {
            val cartItem = cartItems[index]
            cartItems[index] = cartItem.copy(quantity = cartItem.quantity + 1)
        }
    }

    fun decreaseQty(item: TiffinItem) {
        val index = cartItems.indexOfFirst { it.item.id == item.id }
        if (index >= 0) {
            val cartItem = cartItems[index]
            if (cartItem.quantity > 1) {
                cartItems[index] = cartItem.copy(quantity = cartItem.quantity - 1)
            } else {
                cartItems.removeAt(index)
            }
        }
    }

    val filteredItems = items.filter {
        it.name.contains(searchText, ignoreCase = true) ||
                it.category.contains(searchText, ignoreCase = true)
    }

    if (!isLoggedIn) {
        if (showRegister) {
            RegisterScreen(
                onBackToLogin = { showRegister = false },
                onRegister = { name, email, password ->
                    if (name.isBlank() || email.isBlank() || password.isBlank()) {
                        Toast.makeText(context, "Please fill all fields", Toast.LENGTH_SHORT).show()
                    } else {
                        registeredName = name
                        registeredEmail = email
                        registeredPassword = password
                        saveLoginStatus(false, name, email, password)
                        Toast.makeText(context, "Registration successful", Toast.LENGTH_SHORT).show()
                        showRegister = false
                    }
                }
            )
        } else {
            LoginScreen(
                onLogin = { email, password ->
                    if (email.isBlank() || password.isBlank()) {
                        Toast.makeText(context, "Please fill all fields", Toast.LENGTH_SHORT).show()
                    } else if (email == registeredEmail && password == registeredPassword) {
                        currentUserName = registeredName
                        isLoggedIn = true
                        saveLoginStatus(true, registeredName, registeredEmail, registeredPassword)
                        Toast.makeText(context, "Login successful", Toast.LENGTH_SHORT).show()
                    } else {
                        Toast.makeText(context, "Invalid email or password", Toast.LENGTH_SHORT).show()
                    }
                },
                onGoToRegister = {
                    showRegister = true
                }
            )
        }
    } else {
    if (showCheckout) {
        CheckoutScreen(
            cartItems = cartItems,
            onBack = { showCheckout = false },
            onPlaceOrder = { name, phone, address, paymentMethod ->
                val subtotal = cartItems.sumOf { it.item.price * it.quantity }
                val deliveryCharge = if (cartItems.isEmpty()) 0 else 30
                val total = subtotal + deliveryCharge

                if (paymentMethod == "Cash on Delivery") {
                    placeOrderInFirestore(db, context, name, phone, address, paymentMethod, cartItems, subtotal, deliveryCharge, total) {
                        showCheckout = false
                        selectedTab = "home"
                        cartItems.clear()
                    }
                } else {
                    // Start Razorpay Payment
                    val checkout = Checkout()
                    checkout.setKeyID("rzp_test_Scx8rKu9QIdMLz") // Replace with your Key
                    
                    try {
                        val options = JSONObject()
                        options.put("name", "Tiffin App")
                        options.put("description", "Order Payment")
                        options.put("theme.color", "#FFA726")
                        options.put("currency", "INR")
                        options.put("amount", total * 100) // Amount in paise
                        options.put("prefill.email", registeredEmail)
                        options.put("prefill.contact", phone)
                        
                        checkout.open(context as Activity, options)
                        
                        // Note: In a real app, you should only place the order in Firestore 
                        // AFTER onPaymentSuccess is called in the Activity.
                        // For now, we are just opening the gateway.
                    } catch (e: Exception) {
                        Toast.makeText(context, "Error in payment: ${e.message}", Toast.LENGTH_LONG).show()
                    }
                }
            }
        )
    } else {
            Scaffold(
                topBar = {
                    TopAppBar(
                        title = {
                            Column {
                                Text(
                                    text = "Home Tiffin Service",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 20.sp
                                )
                                Text(
                                    text = "Fresh ghar jaisa khana",
                                    fontSize = 12.sp,
                                    color = Color.Gray
                                )
                            }
                        }
                    )
                },
                bottomBar = {
                    NavigationBar {
                        NavigationBarItem(
                            selected = selectedTab == "home",
                            onClick = { selectedTab = "home" },
                            icon = {
                                Icon(Icons.Default.Home, contentDescription = "Home")
                            },
                            label = { Text("Home") }
                        )

                        NavigationBarItem(
                            selected = selectedTab == "cart",
                            onClick = { selectedTab = "cart" },
                            icon = {
                                val totalCount = cartItems.sumOf { it.quantity }
                                BadgedBox(
                                    badge = {
                                        if (totalCount > 0) {
                                            Badge {
                                                Text(totalCount.toString())
                                            }
                                        }
                                    }
                                ) {
                                    Icon(Icons.Default.ShoppingCart, contentDescription = "Cart")
                                }
                            },
                            label = { Text("Cart") }
                        )

                        NavigationBarItem(
                            selected = selectedTab == "profile",
                            onClick = { selectedTab = "profile" },
                            icon = {
                                Icon(Icons.Default.Person, contentDescription = "Profile")
                            },
                            label = { Text("Profile") }
                        )
                    }
                }
            ) { innerPadding ->
                when (selectedTab) {
                    "home" -> {
                        HomeScreen(
                            paddingValues = innerPadding,
                            searchText = searchText,
                            onSearchChange = { searchText = it },
                            items = filteredItems,
                            getQuantity = { getQuantity(it) },
                            onAdd = { item ->
                                addToCart(item)
                                Toast.makeText(context, "${item.name} added", Toast.LENGTH_SHORT).show()
                            },
                            onIncrease = { increaseQty(it) },
                            onDecrease = { decreaseQty(it) }
                        )
                    }

                    "cart" -> {
                        CartScreen(
                            paddingValues = innerPadding,
                            cartItems = cartItems,
                            onIncrease = { increaseQty(it) },
                            onDecrease = { decreaseQty(it) },
                            onCheckout = {
                                if (cartItems.isNotEmpty()) {
                                    showCheckout = true
                                } else {
                                    Toast.makeText(context, "Cart is empty", Toast.LENGTH_SHORT).show()
                                }
                            }
                        )
                    }

                    "profile" -> {
                        ProfileScreen(
                            paddingValues = innerPadding,
                            userName = currentUserName,
                            onLogout = {
                                isLoggedIn = false
                                saveLoginStatus(false, registeredName, registeredEmail, registeredPassword)
                                selectedTab = "home"
                                cartItems.clear()
                                Toast.makeText(context, "Logged out", Toast.LENGTH_SHORT).show()
                            }
                        )
                    }
                }
            }
        }
    }
}

fun placeOrderInFirestore(
    db: FirebaseFirestore,
    context: android.content.Context,
    name: String,
    phone: String,
    address: String,
    paymentMethod: String,
    cartItems: List<CartItem>,
    subtotal: Int,
    deliveryCharge: Int,
    total: Int,
    onSuccess: () -> Unit
) {
    val formatter = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault())
    val readableDateTime = formatter.format(Date())

    val orderItems = cartItems.map {
        hashMapOf(
            "name" to it.item.name,
            "quantity" to it.quantity,
            "price" to it.item.price
        )
    }

    val orderData = hashMapOf(
        "customerName" to name,
        "phone" to phone,
        "address" to address,
        "paymentMethod" to paymentMethod,
        "items" to orderItems,
        "subtotal" to subtotal,
        "deliveryCharge" to deliveryCharge,
        "total" to total,
        "orderStatus" to "Placed",
        "orderDateTimeText" to readableDateTime,
        "createdAt" to FieldValue.serverTimestamp()
    )

    db.collection("orders")
        .add(orderData)
        .addOnSuccessListener {
            Toast.makeText(context, "Order placed successfully", Toast.LENGTH_SHORT).show()
            onSuccess()
        }
        .addOnFailureListener { e ->
            Toast.makeText(context, "Failed: ${e.message}", Toast.LENGTH_LONG).show()
        }
}

@Composable
fun LoginScreen(
    onLogin: (String, String) -> Unit,
    onGoToRegister: () -> Unit
) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF8F8F8)),
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
                .verticalScroll(rememberScrollState()),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Welcome Back",
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = "Login to continue",
                    color = Color.Gray
                )

                Spacer(modifier = Modifier.height(20.dp))

                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("Email") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                )

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text("Password") },
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                )

                Spacer(modifier = Modifier.height(20.dp))

                Button(
                    onClick = { onLogin(email, password) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("Login")
                }

                Spacer(modifier = Modifier.height(12.dp))

                TextButton(onClick = onGoToRegister) {
                    Text("Don't have an account? Register")
                }
            }
        }
    }
}

@Composable
fun RegisterScreen(
    onBackToLogin: () -> Unit,
    onRegister: (String, String, String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF8F8F8)),
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
                .verticalScroll(rememberScrollState()),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Create Account",
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = "Register to continue",
                    color = Color.Gray
                )

                Spacer(modifier = Modifier.height(20.dp))

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Full Name") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                )

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("Email") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                )

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text("Password") },
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                )

                Spacer(modifier = Modifier.height(20.dp))

                Button(
                    onClick = { onRegister(name, email, password) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("Register")
                }

                Spacer(modifier = Modifier.height(12.dp))

                TextButton(onClick = onBackToLogin) {
                    Text("Already have an account? Login")
                }
            }
        }
    }
}

@Composable
fun HomeScreen(
    paddingValues: PaddingValues,
    searchText: String,
    onSearchChange: (String) -> Unit,
    items: List<TiffinItem>,
    getQuantity: (Int) -> Int,
    onAdd: (TiffinItem) -> Unit,
    onIncrease: (TiffinItem) -> Unit,
    onDecrease: (TiffinItem) -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(paddingValues)
            .background(Color(0xFFF8F8F8)),
        contentPadding = PaddingValues(bottom = 100.dp)
    ) {
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(Color(0xFFFFA726), Color(0xFFFF7043))
                        )
                    )
                    .padding(18.dp)
            ) {
                Column {
                    Text(
                        text = "Fresh Homemade Meals",
                        color = Color.White,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Daily tiffin at your doorstep",
                        color = Color.White,
                        fontSize = 14.sp
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.LocationOn,
                            contentDescription = null,
                            tint = Color.White
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Available in your area", color = Color.White)
                    }
                }
            }
        }

        item {
            OutlinedTextField(
                value = searchText,
                onValueChange = onSearchChange,
                label = { Text("Search tiffin") },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                shape = RoundedCornerShape(16.dp)
            )
        }

        item {
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "Today's Menu",
                modifier = Modifier.padding(horizontal = 16.dp),
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(8.dp))
        }

        items(items) { item ->
            TiffinCard(
                item = item,
                quantity = getQuantity(item.id),
                onAdd = { onAdd(item) },
                onIncrease = { onIncrease(item) },
                onDecrease = { onDecrease(item) }
            )
        }
    }
}

@Composable
fun TiffinCard(
    item: TiffinItem,
    quantity: Int,
    onAdd: () -> Unit,
    onIncrease: () -> Unit,
    onDecrease: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 5.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Image(
                painter = painterResource(id = item.imageRes),
                contentDescription = item.name,
                modifier = Modifier
                    .size(88.dp)
                    .clip(RoundedCornerShape(18.dp))
            )

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.name,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = item.description,
                    fontSize = 13.sp,
                    color = Color.Gray
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "₹${item.price}",
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp,
                        color = Color(0xFF2E7D32)
                    )
                    item.oldPrice?.let {
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "₹$it",
                            color = Color.Gray,
                            fontSize = 13.sp,
                            textDecoration = TextDecoration.LineThrough
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(text = "⭐ ${item.rating}", fontSize = 13.sp)
                    Spacer(modifier = Modifier.width(12.dp))
                    Icon(
                        imageVector = Icons.Outlined.AccessTime,
                        contentDescription = null,
                        tint = Color.Gray,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(text = item.time, fontSize = 13.sp, color = Color.Gray)
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            if (quantity == 0) {
                Button(
                    onClick = onAdd,
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("Add")
                }
            } else {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xFFF1F8E9))
                        .padding(horizontal = 6.dp, vertical = 4.dp)
                ) {
                    IconButton(onClick = onDecrease, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Default.Remove, contentDescription = "Minus")
                    }
                    Text(
                        text = quantity.toString(),
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 6.dp)
                    )
                    IconButton(onClick = onIncrease, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Default.Add, contentDescription = "Plus")
                    }
                }
            }
        }
    }
}

@Composable
fun CartScreen(
    paddingValues: PaddingValues,
    cartItems: List<CartItem>,
    onIncrease: (TiffinItem) -> Unit,
    onDecrease: (TiffinItem) -> Unit,
    onCheckout: () -> Unit
) {
    val subtotal = cartItems.sumOf { it.item.price * it.quantity }
    val deliveryCharge = if (cartItems.isEmpty()) 0 else 30
    val total = subtotal + deliveryCharge

    if (cartItems.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "Your cart is empty",
                fontSize = 20.sp,
                fontWeight = FontWeight.Medium,
                color = Color.Gray
            )
        }
    } else {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(16.dp)
        ) {
            Text(
                text = "Your Cart",
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(12.dp))

            LazyColumn(
                modifier = Modifier.weight(1f)
            ) {
                items(cartItems) { cartItem ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(70.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(Color(0xFFFFF3E0)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = cartItem.item.category,
                                    color = Color(0xFFE65100),
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            Spacer(modifier = Modifier.width(12.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = cartItem.item.name,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "₹${cartItem.item.price} x ${cartItem.quantity}",
                                    color = Color.Gray
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "₹${cartItem.item.price * cartItem.quantity}",
                                    color = Color(0xFF2E7D32),
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color(0xFFF5F5F5))
                            ) {
                                IconButton(onClick = { onDecrease(cartItem.item) }) {
                                    Icon(Icons.Default.Remove, contentDescription = null)
                                }
                                Text(
                                    text = cartItem.quantity.toString(),
                                    fontWeight = FontWeight.Bold
                                )
                                IconButton(onClick = { onIncrease(cartItem.item) }) {
                                    Icon(Icons.Default.Add, contentDescription = null)
                                }
                            }
                        }
                    }
                }
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Subtotal")
                        Text("₹$subtotal")
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Delivery")
                        Text("₹$deliveryCharge")
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    HorizontalDivider()
                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            "Total",
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp
                        )
                        Text(
                            "₹$total",
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            color = Color(0xFF2E7D32)
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Button(
                        onClick = onCheckout,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Text("Proceed to Checkout")
                    }
                }
            }
        }
    }
}

    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    fun CheckoutScreen(
        cartItems: List<CartItem>,
        onBack: () -> Unit,
        onPlaceOrder: (String, String, String, String) -> Unit
    ) {
        var name by remember { mutableStateOf("") }
        var mobile by remember { mutableStateOf("") }
        var address by remember { mutableStateOf("") }
        var paymentMethod by remember { mutableStateOf("Cash on Delivery") }

        val subtotal = cartItems.sumOf { it.item.price * it.quantity }
        val deliveryCharge = if (cartItems.isEmpty()) 0 else 30
        val total = subtotal + deliveryCharge

        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text("Checkout") },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                        }
                    }
                )
            }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(16.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Full Name") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                )

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = mobile,
                    onValueChange = { mobile = it },
                    label = { Text("Mobile Number") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                )

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it },
                    label = { Text("Delivery Address") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    minLines = 3
                )

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = "Payment Method",
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp
                )

                Spacer(modifier = Modifier.height(8.dp))

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Column(modifier = Modifier.padding(8.dp)) {

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { paymentMethod = "Cash on Delivery" }
                                .padding(vertical = 4.dp, horizontal = 8.dp)
                        ) {
                            RadioButton(
                                selected = paymentMethod == "Cash on Delivery",
                                onClick = { paymentMethod = "Cash on Delivery" }
                            )
                            Text("Cash on Delivery")
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { paymentMethod = "UPI" }
                                .padding(vertical = 4.dp, horizontal = 8.dp)
                        ) {
                            RadioButton(
                                selected = paymentMethod == "UPI",
                                onClick = { paymentMethod = "UPI" }
                            )
                            Text("UPI")
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { paymentMethod = "Card on Delivery" }
                                .padding(vertical = 4.dp, horizontal = 8.dp)
                        ) {
                            RadioButton(
                                selected = paymentMethod == "Card on Delivery",
                                onClick = { paymentMethod = "Card on Delivery" }
                            )
                            Text("Card on Delivery")
                        }
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "Order Summary",
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        cartItems.forEach {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("${it.item.name} x ${it.quantity}")
                                Text("₹${it.item.price * it.quantity}")
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        HorizontalDivider()
                        Spacer(modifier = Modifier.height(8.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Delivery")
                            Text("₹$deliveryCharge")
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Payment")
                            Text(paymentMethod, fontWeight = FontWeight.Medium)
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Total Amount", fontWeight = FontWeight.Bold)
                            Text(
                                "₹$total",
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF2E7D32)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                Button(
                    onClick = {
                        if (name.isNotBlank() && mobile.isNotBlank() && address.isNotBlank()) {
                            onPlaceOrder(name, mobile, address, paymentMethod)
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Text("Place Order")
                }
            }
        }
    }

@Composable
fun ProfileScreen(
    paddingValues: PaddingValues,
    userName: String,
    onLogout: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(paddingValues)
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(30.dp))

        Box(
            modifier = Modifier
                .size(100.dp)
                .clip(CircleShape)
                .background(Color(0xFFFFCC80)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = userName.firstOrNull()?.uppercase() ?: "U",
                fontSize = 38.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        Text(
            text = userName,
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold
        )

        Text(
            text = "Daily Tiffin Customer",
            color = Color.Gray
        )

        Spacer(modifier = Modifier.height(24.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("My Subscription", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                Spacer(modifier = Modifier.height(8.dp))
                Text("Plan: Monthly Veg Tiffin")
                Text("Status: Active")
                Text("Delivery Time: 1:00 PM")
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("Support", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                Spacer(modifier = Modifier.height(8.dp))
                Text("Call: 9876543210")
                Text("Email: support@hometiffin.com")
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        Button(
            onClick = onLogout,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp)
        ) {
            Text("Logout")
        }
    }
}