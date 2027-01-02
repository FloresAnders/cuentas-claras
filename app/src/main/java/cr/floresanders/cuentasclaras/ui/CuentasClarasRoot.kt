package cr.floresanders.cuentasclaras.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.People
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import cr.floresanders.cuentasclaras.ui.components.PersonFormDialog
import cr.floresanders.cuentasclaras.ui.screens.DebtDetailScreen
import cr.floresanders.cuentasclaras.ui.screens.DebtEditScreen
import cr.floresanders.cuentasclaras.ui.screens.DebtsScreen
import cr.floresanders.cuentasclaras.ui.screens.HomeScreen
import cr.floresanders.cuentasclaras.ui.screens.PersonDetailScreen
import cr.floresanders.cuentasclaras.ui.screens.PersonsScreen
import cr.floresanders.cuentasclaras.ui.screens.SettingsScreen
import cr.floresanders.cuentasclaras.ui.screens.SharedExpenseDetailScreen
import cr.floresanders.cuentasclaras.ui.screens.SharedExpenseEditScreen
import cr.floresanders.cuentasclaras.ui.theme.CuentasClarasTheme

private object Routes {
    const val HOME = "inicio"
    const val DEBTS = "deudas"
    const val PERSONS = "personas"
    const val SETTINGS = "ajustes"
    const val DEBT_DETAIL = "detalle-deuda/{debtId}"
    const val DEBT_EDIT = "editar-deuda?debtId={debtId}&personId={personId}&type={type}"
    const val PERSON_DETAIL = "detalle-persona/{personId}"
    const val EXPENSE_DETAIL = "gasto-compartido/{expenseId}"
    const val EXPENSE_EDIT = "editar-gasto?expenseId={expenseId}"

    fun debtDetail(id: Long) = "detalle-deuda/$id"
    fun debtEdit(debtId: Long = -1L, personId: Long = -1L, type: String = "") =
        "editar-deuda?debtId=$debtId&personId=$personId&type=$type"
    fun personDetail(id: Long) = "detalle-persona/$id"
    fun expenseDetail(id: Long) = "gasto-compartido/$id"
    fun expenseEdit(expenseId: Long = -1L) = "editar-gasto?expenseId=$expenseId"
}

private data class TopDestination(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val topDestinations = listOf(
    TopDestination(Routes.HOME, "Inicio", Icons.Rounded.Home, Icons.Outlined.Home),
    TopDestination(Routes.DEBTS, "Deudas", Icons.Rounded.ReceiptLong, Icons.Outlined.ReceiptLong),
    TopDestination(Routes.PERSONS, "Personas", Icons.Rounded.People, Icons.Outlined.People),
    TopDestination(Routes.SETTINGS, "Ajustes", Icons.Rounded.Settings, Icons.Outlined.Settings)
)

private val fabShape = RoundedCornerShape(16.dp)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CuentasClarasRoot(vm: AppViewModel = viewModel()) {
    val state by vm.uiState.collectAsStateWithLifecycle()

    CuentasClarasTheme(themeMode = state.settings.themeMode) {
        val navController = rememberNavController()
        val snackbarHostState = remember { SnackbarHostState() }
        var showNewPerson by remember { mutableStateOf(false) }
        var showAddMenu by remember { mutableStateOf(false) }

        LaunchedEffect(Unit) {
            vm.messages.collect { message ->
                snackbarHostState.showSnackbar(message)
            }
        }

        val backStackEntry by navController.currentBackStackEntryAsState()
        val route = backStackEntry?.destination?.route
        val isTopLevel = topDestinations.any { it.route == route }

        Scaffold(
            contentWindowInsets = WindowInsets.navigationBars,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (isTopLevel) {
                    NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainer) {
                        topDestinations.forEach { destination ->
                            val selected = route == destination.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    if (!selected) {
                                        navController.navigate(destination.route) {
                                            popUpTo(navController.graph.findStartDestination().id) {
                                                saveState = true
                                            }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    }
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) destination.selectedIcon else destination.unselectedIcon,
                                        contentDescription = destination.label
                                    )
                                },
                                label = { Text(destination.label) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                    selectedTextColor = MaterialTheme.colorScheme.onSurface,
                                    indicatorColor = MaterialTheme.colorScheme.secondaryContainer,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            )
                        }
                    }
                }
            },
            floatingActionButton = {
                when (route) {
                    Routes.HOME, Routes.DEBTS -> {
                        Box {
                            ExtendedFloatingActionButton(
                                onClick = { showAddMenu = true },
                                icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                                text = { Text("Agregar") },
                                shape = fabShape,
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            )
                            DropdownMenu(
                                expanded = showAddMenu,
                                onDismissRequest = { showAddMenu = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Nueva deuda") },
                                    onClick = {
                                        showAddMenu = false
                                        navController.navigate(Routes.debtEdit())
                                    },
                                    leadingIcon = {
                                        Icon(Icons.Rounded.ReceiptLong, contentDescription = null)
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Gasto compartido") },
                                    onClick = {
                                        showAddMenu = false
                                        navController.navigate(Routes.expenseEdit())
                                    },
                                    leadingIcon = {
                                        Icon(Icons.Rounded.Groups, contentDescription = null)
                                    }
                                )
                            }
                        }
                    }
                    Routes.PERSONS -> {
                        ExtendedFloatingActionButton(
                            onClick = { showNewPerson = true },
                            icon = { Icon(Icons.Rounded.PersonAdd, contentDescription = null) },
                            text = { Text("Nueva persona") },
                            shape = fabShape,
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                    Routes.PERSON_DETAIL -> {
                        val personId = backStackEntry?.arguments?.getLong("personId") ?: -1L
                        ExtendedFloatingActionButton(
                            onClick = { navController.navigate(Routes.debtEdit(personId = personId)) },
                            icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                            text = { Text("Nueva deuda") },
                            shape = fabShape,
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                }
            }
        ) { innerPadding ->
            NavHost(
                navController = navController,
                startDestination = Routes.HOME,
                modifier = Modifier.padding(innerPadding)
            ) {
                composable(Routes.HOME) {
                    HomeScreen(
                        state = state,
                        onAddDebt = { navController.navigate(Routes.debtEdit()) },
                        onDebtClick = { id -> navController.navigate(Routes.debtDetail(id)) },
                        onExpenseClick = { id -> navController.navigate(Routes.expenseDetail(id)) },
                        onSeeAllDebts = {
                            navController.navigate(Routes.DEBTS) {
                                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    )
                }

                composable(Routes.DEBTS) {
                    DebtsScreen(
                        state = state,
                        onDebtClick = { id -> navController.navigate(Routes.debtDetail(id)) },
                        onExpenseClick = { id -> navController.navigate(Routes.expenseDetail(id)) }
                    )
                }

                composable(Routes.PERSONS) {
                    PersonsScreen(
                        state = state,
                        onPersonClick = { id -> navController.navigate(Routes.personDetail(id)) }
                    )
                }

                composable(Routes.SETTINGS) {
                    SettingsScreen(
                        settings = state.settings,
                        onThemeMode = vm::setThemeMode,
                        onMainCurrency = vm::setMainCurrency,
                        onRate = vm::setRate
                    )
                }

                composable(
                    route = Routes.DEBT_DETAIL,
                    arguments = listOf(navArgument("debtId") { type = NavType.LongType })
                ) { entry ->
                    val debtId = entry.arguments?.getLong("debtId") ?: -1L
                    val record = state.debts.firstOrNull { it.debt.id == debtId }
                    val expenseId = record?.debt?.sharedExpenseId
                    DebtDetailScreen(
                        record = record,
                        payments = state.paymentsByDebt[debtId].orEmpty(),
                        settings = state.settings,
                        isShare = expenseId != null,
                        onBack = { navController.popBackStack() },
                        onEdit = {
                            if (expenseId != null) {
                                navController.navigate(Routes.expenseEdit(expenseId))
                            } else {
                                navController.navigate(Routes.debtEdit(debtId = debtId))
                            }
                        },
                        onDelete = {
                            if (record != null) vm.deleteDebt(record.debt)
                            navController.popBackStack()
                        },
                        onOpenExpense = {
                            if (expenseId != null) navController.navigate(Routes.expenseDetail(expenseId))
                        },
                        onAddPayment = { amount, date, note ->
                            vm.addPayment(debtId, amount, date, note)
                        },
                        onDeletePayment = { payment -> vm.deletePayment(payment) },
                        onMarkPaid = { if (record != null) vm.markPaid(record) }
                    )
                }

                composable(
                    route = Routes.DEBT_EDIT,
                    arguments = listOf(
                        navArgument("debtId") {
                            type = NavType.LongType
                            defaultValue = -1L
                        },
                        navArgument("personId") {
                            type = NavType.LongType
                            defaultValue = -1L
                        },
                        navArgument("type") {
                            type = NavType.StringType
                            defaultValue = ""
                        }
                    )
                ) { entry ->
                    DebtEditScreen(
                        state = state,
                        debtId = entry.arguments?.getLong("debtId") ?: -1L,
                        personIdArg = entry.arguments?.getLong("personId") ?: -1L,
                        typeArg = entry.arguments?.getString("type") ?: "",
                        onBack = { navController.popBackStack() },
                        onSave = { debt ->
                            vm.saveDebt(debt)
                            navController.popBackStack()
                        },
                        onCreatePerson = { name, phone, note, onCreated ->
                            vm.createPerson(name, phone, note, onCreated)
                        }
                    )
                }

                composable(
                    route = Routes.EXPENSE_DETAIL,
                    arguments = listOf(navArgument("expenseId") { type = NavType.LongType })
                ) { entry ->
                    val expenseId = entry.arguments?.getLong("expenseId") ?: -1L
                    val expense = state.expenses.firstOrNull { it.id == expenseId }
                    SharedExpenseDetailScreen(
                        expense = expense,
                        shares = state.debts.filter { it.debt.sharedExpenseId == expenseId },
                        settings = state.settings,
                        onBack = { navController.popBackStack() },
                        onEdit = { navController.navigate(Routes.expenseEdit(expenseId)) },
                        onDelete = {
                            if (expense != null) vm.deleteSharedExpense(expense)
                            navController.popBackStack()
                        },
                        onShareClick = { id -> navController.navigate(Routes.debtDetail(id)) },
                        onMarkSharePaid = { record -> vm.markPaid(record) }
                    )
                }

                composable(
                    route = Routes.EXPENSE_EDIT,
                    arguments = listOf(
                        navArgument("expenseId") {
                            type = NavType.LongType
                            defaultValue = -1L
                        }
                    )
                ) { entry ->
                    SharedExpenseEditScreen(
                        state = state,
                        expenseId = entry.arguments?.getLong("expenseId") ?: -1L,
                        onBack = { navController.popBackStack() },
                        onSave = { expense, participantIds ->
                            vm.saveSharedExpense(expense, participantIds)
                            navController.popBackStack()
                        },
                        onCreatePerson = { name, phone, note, onCreated ->
                            vm.createPerson(name, phone, note, onCreated)
                        }
                    )
                }

                composable(
                    route = Routes.PERSON_DETAIL,
                    arguments = listOf(navArgument("personId") { type = NavType.LongType })
                ) { entry ->
                    val personId = entry.arguments?.getLong("personId") ?: -1L
                    val person = state.persons.firstOrNull { it.id == personId }
                    var editPerson by remember { mutableStateOf(false) }
                    PersonDetailScreen(
                        person = person,
                        state = state,
                        onBack = { navController.popBackStack() },
                        onEdit = { editPerson = true },
                        onDelete = {
                            if (person != null) vm.deletePerson(person)
                            navController.popBackStack()
                        },
                        onDebtClick = { id -> navController.navigate(Routes.debtDetail(id)) }
                    )
                    if (editPerson && person != null) {
                        PersonFormDialog(
                            person = person,
                            onDismiss = { editPerson = false },
                            onSave = { name, phone, note ->
                                vm.savePerson(person, name, phone, note)
                                editPerson = false
                            }
                        )
                    }
                }
            }
        }

        if (showNewPerson) {
            PersonFormDialog(
                person = null,
                onDismiss = { showNewPerson = false },
                onSave = { name, phone, note ->
                    vm.savePerson(null, name, phone, note)
                    showNewPerson = false
                }
            )
        }
    }
}
