package com.example.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.R
import com.example.auth.signOut
import com.example.data.remote.SaseRepository
import com.example.ui.auth.AuthScreen
import com.example.ui.screens.EpcCatalogScreen
import com.example.ui.screens.GarageScreen
import com.example.ui.screens.QuotesScreen
import com.example.ui.screens.VinLookupScreen
import com.example.ui.viewmodel.SaseViewModel
import com.example.ui.viewmodel.UiState
import com.example.ui.viewmodel.VinLookupUiState
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

object NavRoutes {
    const val VIN_LOOKUP = "vin_lookup"
    const val EPC_CATALOG = "epc_catalog"
    const val GARAGE = "garage"
    const val QUOTES = "quotes"
}

private data class NavDestination(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val bottomDestinations = listOf(
    NavDestination(
        route = NavRoutes.VIN_LOOKUP,
        label = "Şase Sorgu",
        selectedIcon = Icons.Filled.QrCodeScanner,
        unselectedIcon = Icons.Outlined.QrCodeScanner,
        testTag = "nav_vin_lookup"
    ),
    NavDestination(
        route = NavRoutes.EPC_CATALOG,
        label = "Katalog",
        selectedIcon = Icons.Filled.Build,
        unselectedIcon = Icons.Outlined.Build,
        testTag = "nav_epc_catalog"
    ),
    NavDestination(
        route = NavRoutes.GARAGE,
        label = "Garajım",
        selectedIcon = Icons.Filled.DirectionsCar,
        unselectedIcon = Icons.Outlined.DirectionsCar,
        testTag = "nav_garage"
    ),
    NavDestination(
        route = NavRoutes.QUOTES,
        label = "Teklifler",
        selectedIcon = Icons.Filled.ReceiptLong,
        unselectedIcon = Icons.Outlined.ReceiptLong,
        testTag = "nav_quotes"
    )
)

@Composable
fun AppNavigation(auth: FirebaseAuth = Firebase.auth) {
    var currentUser by remember { mutableStateOf(auth.currentUser) }

    DisposableEffect(auth) {
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            currentUser = firebaseAuth.currentUser
        }
        auth.addAuthStateListener(listener)
        onDispose { auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(
            onAuthSuccess = { currentUser = auth.currentUser }
        )
    } else {
        key(user.uid) {
            val viewModel: SaseViewModel = viewModel(
                key = user.uid,
                factory = viewModelFactory {
                    initializer {
                        val app = checkNotNull(this[APPLICATION_KEY]) {
                            "APPLICATION_KEY missing from CreationExtras"
                        }
                        val databaseId = app.getString(R.string.firestore_database_id)
                        val db = FirebaseFirestore.getInstance(databaseId)
                        SaseViewModel(SaseRepository(db), user.uid)
                    }
                }
            )
            MainSaseScaffold(
                userEmail = user.email ?: user.displayName ?: "Kullanıcı",
                viewModel = viewModel
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MainSaseScaffold(
    userEmail: String,
    viewModel: SaseViewModel
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: NavRoutes.VIN_LOOKUP

    val snackbarHostState = remember { SnackbarHostState() }

    val vinInput by viewModel.vinInput.collectAsStateWithLifecycle()
    val vinLookupState by viewModel.vinLookupState.collectAsStateWithLifecycle()
    val selectedBrandGroup by viewModel.selectedBrandGroup.collectAsStateWithLifecycle()
    val selectedCategory by viewModel.selectedCategory.collectAsStateWithLifecycle()
    val epcSearchQuery by viewModel.epcSearchQuery.collectAsStateWithLifecycle()
    val highlightedCallout by viewModel.highlightedCallout.collectAsStateWithLifecycle()
    val vehiclesState by viewModel.vehiclesState.collectAsStateWithLifecycle()
    val quotesState by viewModel.quotesState.collectAsStateWithLifecycle()
    val selectedQuoteId by viewModel.selectedQuoteId.collectAsStateWithLifecycle()
    val selectedQuoteItemsState by viewModel.selectedQuoteItemsState.collectAsStateWithLifecycle()
    val actionMessage by viewModel.actionMessage.collectAsStateWithLifecycle()

    LaunchedEffect(actionMessage) {
        val msg = actionMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearActionMessage()
    }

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
        val useNavRail = maxWidth >= 840.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            contentWindowInsets = WindowInsets.statusBars,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                        titleContentColor = MaterialTheme.colorScheme.onSurface
                    ),
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer,
                                shape = MaterialTheme.shapes.small
                            ) {
                                Text(
                                    text = "ŞASE TR",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = bottomDestinations.firstOrNull { it.route == currentRoute }?.label
                                        ?: "Şase TR",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = userEmail,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = { signOut(credentialManager, scope) },
                            modifier = Modifier.testTag("sign_out_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Logout,
                                contentDescription = "Oturumu kapat",
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                )
            },
            bottomBar = {
                if (!useNavRail) {
                    NavigationBar(
                        windowInsets = WindowInsets.navigationBars,
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        bottomDestinations.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateToTab(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.label
                                    )
                                },
                                label = { Text(dest.label, maxLines = 1) },
                                modifier = Modifier.testTag(dest.testTag)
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
                if (useNavRail) {
                    NavigationRail(
                        modifier = Modifier.fillMaxHeight(),
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        Spacer(modifier = Modifier.size(12.dp))
                        bottomDestinations.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateToTab(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.label
                                    )
                                },
                                label = { Text(dest.label) },
                                modifier = Modifier.testTag(dest.testTag)
                            )
                        }
                    }
                }

                val activeVehicle = (vinLookupState as? VinLookupUiState.Decoded)?.vehicle
                val quotesList = (quotesState as? UiState.Success)?.data ?: emptyList()

                NavHost(
                    navController = navController,
                    startDestination = NavRoutes.VIN_LOOKUP,
                    modifier = Modifier.weight(1f)
                ) {
                    composable(NavRoutes.VIN_LOOKUP) {
                        VinLookupScreen(
                            vinInput = vinInput,
                            lookupState = vinLookupState,
                            onVinInputChange = viewModel::onVinInputChange,
                            onDecodeClick = { viewModel.decodeVin() },
                            onQuickSampleClick = { sampleVin -> viewModel.decodeVin(sampleVin) },
                            onSaveToGarage = viewModel::saveCurrentVehicleToGarage,
                            onOpenEpcCatalog = { navigateToTab(NavRoutes.EPC_CATALOG) },
                            onCreateQuoteForVin = { customerName, phone, vin, vehicleTitle, margin ->
                                viewModel.createQuote(customerName, phone, vin, vehicleTitle, margin) {
                                    navigateToTab(NavRoutes.QUOTES)
                                }
                            }
                        )
                    }

                    composable(NavRoutes.EPC_CATALOG) {
                        EpcCatalogScreen(
                            activeVehicle = activeVehicle,
                            selectedBrandGroup = selectedBrandGroup,
                            selectedCategory = selectedCategory,
                            searchQuery = epcSearchQuery,
                            highlightedCallout = highlightedCallout,
                            quotes = quotesList,
                            onSelectBrandGroup = viewModel::selectBrandGroup,
                            onSelectCategory = viewModel::selectCategory,
                            onSearchQueryChange = viewModel::onEpcSearchQueryChange,
                            onSelectCallout = viewModel::selectCallout,
                            onCopyOemCode = { code ->
                                viewModel.showMessage("OEM kodu kopyalandı: $code")
                            },
                            onAddPartToQuote = viewModel::addPartToQuote,
                            onCreateQuoteWithPart = { customerName, vin, vehicleTitle, oemCode, partName, brand, qty, price ->
                                viewModel.createQuote(customerName, null, vin, vehicleTitle, 20L) { newQuoteId ->
                                    viewModel.addPartToQuote(newQuoteId, oemCode, partName, brand, qty, price)
                                    navigateToTab(NavRoutes.QUOTES)
                                }
                            }
                        )
                    }

                    composable(NavRoutes.GARAGE) {
                        GarageScreen(
                            vehiclesState = vehiclesState,
                            onGoToVinLookup = { navigateToTab(NavRoutes.VIN_LOOKUP) },
                            onOpenCatalogForVehicle = { vehicle ->
                                viewModel.loadSavedVehicleIntoCatalog(vehicle)
                                navigateToTab(NavRoutes.EPC_CATALOG)
                            },
                            onUpdateVehicleNotes = viewModel::updateVehicleNotes,
                            onDeleteVehicle = viewModel::deleteVehicle,
                            onCreateQuoteForVehicle = { customerName, phone, vin, title, margin ->
                                viewModel.createQuote(customerName, phone, vin, title, margin) {
                                    navigateToTab(NavRoutes.QUOTES)
                                }
                            }
                        )
                    }

                    composable(NavRoutes.QUOTES) {
                        val defaultVin = activeVehicle?.vin ?: "WVWZZZ1KZAW123456"
                        val defaultTitle = if (activeVehicle != null) {
                            "${activeVehicle.modelYear} ${activeVehicle.make} ${activeVehicle.model}"
                        } else {
                            selectedBrandGroup.displayName
                        }
                        QuotesScreen(
                            quotesState = quotesState,
                            selectedQuoteId = selectedQuoteId,
                            selectedQuoteItemsState = selectedQuoteItemsState,
                            defaultVinForNewQuote = defaultVin,
                            defaultVehicleTitleForNewQuote = defaultTitle,
                            onSelectQuote = viewModel::selectQuote,
                            onCreateQuote = { customerName, phone, vin, title, margin ->
                                viewModel.createQuote(customerName, phone, vin, title, margin)
                            },
                            onAddCustomPart = viewModel::addPartToQuote,
                            onUpdateItemQty = viewModel::updateQuoteItemQuantity,
                            onRemoveItem = viewModel::removeQuoteItem,
                            onUpdateQuoteMeta = viewModel::updateQuoteMeta,
                            onDeleteQuote = viewModel::deleteQuote
                        )
                    }
                }
            }
        }
    }
}
