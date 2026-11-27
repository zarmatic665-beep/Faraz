package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.firebase.authStateFlow
import com.example.data.firebase.signOut
import com.example.data.model.UiState
import com.example.data.repository.StoreRepository
import com.example.ui.screens.AdminDashboardScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CartCheckoutScreen
import com.example.ui.screens.OrdersScreen
import com.example.ui.screens.ProductDetailScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.ShopHomeScreen
import com.example.ui.screens.WishlistScreen
import com.example.ui.theme.FarazFashionTheme
import com.example.ui.viewmodel.StoreViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

private object NavRoutes {
    const val HOME = "home"
    const val WISHLIST = "wishlist"
    const val BAG = "bag"
    const val ORDERS = "orders"
    const val PROFILE = "profile"
    const val DETAIL = "detail/{productId}"
    const val ADMIN = "admin"

    fun detailRoute(productId: String): String = "detail/$productId"
}

private data class TopLevelTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            FarazFashionTheme {
                AppRootNavigation()
            }
        }
    }
}

@Composable
fun AppRootNavigation() {
    val auth = Firebase.auth
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val user = currentUser

    if (user == null) {
        AuthScreen(onAuthSuccess = { /* AuthStateListener updates currentUser reactively */ })
    } else {
        val uid = user.uid
        key(uid) {
            AuthenticatedStoreApp(currentUser = user, currentUserId = uid)
        }
    }
}

@Composable
fun AuthenticatedStoreApp(
    currentUser: FirebaseUser,
    currentUserId: String
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: StoreViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                StoreViewModel(
                    repository = StoreRepository(db),
                    currentUserId = currentUserId,
                    currentUser = currentUser
                )
            }
        }
    )

    val productsState by viewModel.productsState.collectAsStateWithLifecycle()
    val filteredProducts by viewModel.filteredProducts.collectAsStateWithLifecycle()
    val filterState by viewModel.filterState.collectAsStateWithLifecycle()
    val storeConfig by viewModel.storeConfig.collectAsStateWithLifecycle()
    val coupons by viewModel.coupons.collectAsStateWithLifecycle()
    val appliedCouponCode by viewModel.appliedCouponCode.collectAsStateWithLifecycle()
    val userProfile by viewModel.userProfile.collectAsStateWithLifecycle()
    val wishlist by viewModel.wishlist.collectAsStateWithLifecycle()
    val cart by viewModel.cart.collectAsStateWithLifecycle()
    val buyNowItem by viewModel.buyNowItem.collectAsStateWithLifecycle()
    val customerOrdersState by viewModel.customerOrdersState.collectAsStateWithLifecycle()
    val adminOrdersState by viewModel.adminOrdersState.collectAsStateWithLifecycle()
    val isAdmin by viewModel.isAdmin.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val isShowcaseFallback by viewModel.isUsingShowcaseFallback.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(viewModel) {
        viewModel.snackbarEvents.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    val tabs = remember {
        listOf(
            TopLevelTab(NavRoutes.HOME, "Shop", Icons.Filled.Home, Icons.Outlined.Home),
            TopLevelTab(NavRoutes.WISHLIST, "Wishlist", Icons.Filled.Favorite, Icons.Outlined.FavoriteBorder),
            TopLevelTab(NavRoutes.BAG, "Bag", Icons.Filled.ShoppingBag, Icons.Outlined.ShoppingBag),
            TopLevelTab(NavRoutes.ORDERS, "Orders", Icons.Filled.LocalShipping, Icons.Outlined.LocalShipping),
            TopLevelTab(NavRoutes.PROFILE, "Account", Icons.Filled.Person, Icons.Outlined.Person)
        )
    }

    val showChrome = currentRoute in tabs.map { it.route }
    val totalBagCount = cart.sumOf { it.quantity }.toInt()

    fun navigateToTab(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = if (showChrome) androidx.compose.material3.ScaffoldDefaults.contentWindowInsets else WindowInsets(0, 0, 0, 0),
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (showChrome && !useRail) {
                    NavigationBar {
                        tabs.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateToTab(tab.route) },
                                icon = {
                                    if (tab.route == NavRoutes.BAG && totalBagCount > 0) {
                                        BadgedBox(badge = { Badge { Text("$totalBagCount") } }) {
                                            Icon(
                                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                contentDescription = tab.label
                                            )
                                        }
                                    } else {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label
                                        )
                                    }
                                },
                                label = { Text(tab.label, maxLines = 1) },
                                modifier = Modifier.testTag("nav_tab_${tab.route}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (showChrome && useRail) {
                    NavigationRail {
                        tabs.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateToTab(tab.route) },
                                icon = {
                                    if (tab.route == NavRoutes.BAG && totalBagCount > 0) {
                                        BadgedBox(badge = { Badge { Text("$totalBagCount") } }) {
                                            Icon(
                                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                contentDescription = tab.label
                                            )
                                        }
                                    } else {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label
                                        )
                                    }
                                },
                                label = { Text(tab.label) },
                                modifier = Modifier.testTag("rail_tab_${tab.route}")
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    NavHost(
                        navController = navController,
                        startDestination = NavRoutes.HOME
                    ) {
                        composable(NavRoutes.HOME) {
                            ShopHomeScreen(
                                productsState = productsState,
                                filteredProducts = filteredProducts,
                                filterState = filterState,
                                storeConfig = storeConfig,
                                coupons = coupons,
                                userProfile = userProfile,
                                wishlist = wishlist,
                                isShowcaseFallback = isShowcaseFallback,
                                onSearchChange = viewModel::updateSearchQuery,
                                onSelectCategory = viewModel::selectCategory,
                                onSelectSize = viewModel::selectSizeFilter,
                                onSelectColor = viewModel::selectColorFilter,
                                onSelectSort = viewModel::setSortOption,
                                onClearFilters = viewModel::clearFilters,
                                onApplyCoupon = { code ->
                                    viewModel.applyCouponCode(code)
                                },
                                onToggleWishlist = viewModel::toggleWishlist,
                                onProductClick = { prod ->
                                    navController.navigate(NavRoutes.detailRoute(prod.id))
                                },
                                onUpdatePinQuick = { newPin ->
                                    viewModel.saveCustomerProfile(
                                        displayName = userProfile?.displayName ?: currentUser.displayName ?: "Shopper",
                                        phoneNumber = userProfile?.phoneNumber ?: "",
                                        addressLine = userProfile?.addressLine ?: "",
                                        landmark = userProfile?.landmark ?: "",
                                        pinCode = newPin
                                    )
                                }
                            )
                        }

                        composable(
                            route = NavRoutes.DETAIL,
                            arguments = listOf(navArgument("productId") { type = NavType.StringType })
                        ) { entry ->
                            val productId = entry.arguments?.getString("productId").orEmpty()
                            val allProducts = (productsState as? UiState.Success)?.data ?: emptyList()
                            val product = allProducts.firstOrNull { it.id == productId }
                            if (product != null) {
                                val isWishlisted = wishlist.any { it.productId == product.id }
                                ProductDetailScreen(
                                    product = product,
                                    isWishlisted = isWishlisted,
                                    storeConfig = storeConfig,
                                    userProfile = userProfile,
                                    onBack = { navController.popBackStack() },
                                    onToggleWishlist = { viewModel.toggleWishlist(product) },
                                    onAddToCart = { size, color ->
                                        viewModel.clearBuyNow()
                                        viewModel.addToCart(product, size, color)
                                    },
                                    onBuyNow = { size, color ->
                                        viewModel.setBuyNowProduct(product, size, color)
                                        navController.navigate(NavRoutes.BAG)
                                    }
                                )
                            } else {
                                LaunchedEffect(Unit) { navController.popBackStack() }
                            }
                        }

                        composable(NavRoutes.WISHLIST) {
                            val allProducts = (productsState as? UiState.Success)?.data ?: emptyList()
                            WishlistScreen(
                                wishlist = wishlist,
                                products = allProducts,
                                onProductClick = { prod ->
                                    navController.navigate(NavRoutes.detailRoute(prod.id))
                                },
                                onMoveToBag = { prod ->
                                    viewModel.addToCart(
                                        product = prod,
                                        size = prod.sizes.firstOrNull() ?: "M",
                                        color = prod.colors.firstOrNull() ?: "Obsidian Black"
                                    )
                                },
                                onRemoveWishlist = viewModel::toggleWishlist
                            )
                        }

                        composable(NavRoutes.BAG) {
                            CartCheckoutScreen(
                                cartItems = cart,
                                buyNowItem = buyNowItem,
                                storeConfig = storeConfig,
                                coupons = coupons,
                                appliedCouponCode = appliedCouponCode,
                                userProfile = userProfile,
                                isBusy = isBusy,
                                onUpdateQuantity = viewModel::updateCartQuantity,
                                onRemoveCartItem = viewModel::removeFromCart,
                                onClearBuyNow = viewModel::clearBuyNow,
                                onApplyCoupon = viewModel::applyCouponCode,
                                onRemoveCoupon = viewModel::removeCoupon,
                                onPlaceOrder = { name, phone, address, pin, lat, lng, method, payStatus, ref ->
                                    viewModel.placeOrder(
                                        customerName = name,
                                        customerPhone = phone,
                                        deliveryAddress = address,
                                        pinCode = pin,
                                        lat = lat,
                                        lng = lng,
                                        paymentMethod = method,
                                        paymentStatus = payStatus,
                                        paymentReference = ref,
                                        onSuccess = {
                                            navigateToTab(NavRoutes.ORDERS)
                                        }
                                    )
                                },
                                onBrowseShop = { navigateToTab(NavRoutes.HOME) }
                            )
                        }

                        composable(NavRoutes.ORDERS) {
                            OrdersScreen(
                                ordersState = customerOrdersState,
                                onCancelOrder = viewModel::cancelOrder
                            )
                        }

                        composable(NavRoutes.PROFILE) {
                            ProfileScreen(
                                userEmail = currentUser.email.orEmpty(),
                                userProfile = userProfile,
                                storeConfig = storeConfig,
                                isAdmin = isAdmin,
                                onSaveProfile = { name, phone, addr, landmark, pin ->
                                    viewModel.saveCustomerProfile(name, phone, addr, landmark, pin)
                                },
                                onOpenAdminDashboard = {
                                    navController.navigate(NavRoutes.ADMIN)
                                },
                                onSignOut = {
                                    signOut(credentialManager, scope)
                                }
                            )
                        }

                        composable(NavRoutes.ADMIN) {
                            if (isAdmin) {
                                AdminDashboardScreen(
                                    productsState = productsState,
                                    ordersState = adminOrdersState,
                                    storeConfig = storeConfig,
                                    coupons = coupons,
                                    isShowcaseFallback = isShowcaseFallback,
                                    onBack = { navController.popBackStack() },
                                    onSeedCatalog = viewModel::seedCatalogNow,
                                    onSaveProduct = viewModel::saveProduct,
                                    onDeleteProduct = viewModel::deleteProduct,
                                    onUpdateOrderStatus = viewModel::updateOrderStatus,
                                    onSaveStoreConfig = viewModel::saveStoreConfig,
                                    onSaveCoupon = viewModel::saveCoupon,
                                    onDeleteCoupon = viewModel::deleteCoupon
                                )
                            } else {
                                LaunchedEffect(Unit) { navController.popBackStack() }
                            }
                        }
                    }
                }
            }
        }
    }
}
