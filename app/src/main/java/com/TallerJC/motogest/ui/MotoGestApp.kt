package com.TallerJC.motogest.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.LockPerson
import androidx.compose.material.icons.filled.TwoWheeler
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.PermanentDrawerSheet
import androidx.compose.material3.PermanentNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.windowsizeclass.WindowHeightSizeClass
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.TallerJC.motogest.MotoGestApplication
import com.TallerJC.motogest.R
import com.TallerJC.motogest.data.di.AppContainer
import com.TallerJC.motogest.data.local.entity.UserEntity
import com.TallerJC.motogest.ui.auth.AuthViewModel
import com.TallerJC.motogest.ui.auth.EstadoSesion
import com.TallerJC.motogest.ui.auth.PantallaLogin
import com.TallerJC.motogest.ui.auth.PantallaSplash
import com.TallerJC.motogest.ui.entregas.EntregasViewModel
import com.TallerJC.motogest.ui.entregas.PantallaEntregas
import com.TallerJC.motogest.ui.gerencia.GerenciaViewModel
import com.TallerJC.motogest.ui.gerencia.PantallaGerencia
import com.TallerJC.motogest.ui.navigation.Ruta
import com.TallerJC.motogest.ui.recepcion.PantallaRecepcion
import com.TallerJC.motogest.ui.recepcion.RecepcionViewModel
import com.TallerJC.motogest.ui.taller.PantallaTaller
import com.TallerJC.motogest.ui.taller.TallerViewModel
import com.TallerJC.motogest.ui.util.LocalAdaptiveState
import com.TallerJC.motogest.ui.util.MotoGestAdaptiveState
import com.TallerJC.motogest.ui.util.MotoGestNavigationType

@Composable
fun MotoGestApp(
    appContainer: AppContainer = (LocalContext.current.applicationContext as MotoGestApplication).container,
    widthSizeClass: WindowWidthSizeClass = WindowWidthSizeClass.Compact,
    heightSizeClass: WindowHeightSizeClass = WindowHeightSizeClass.Medium
) {
    val adaptiveState = remember(widthSizeClass, heightSizeClass) {
        MotoGestAdaptiveState.fromWidthSizeClass(widthSizeClass, heightSizeClass)
    }
    val authViewModel: AuthViewModel = viewModel(
        factory = AuthViewModel.provideFactory(appContainer.authRepository)
    )
    val authState by authViewModel.estadoUi.collectAsStateWithLifecycle()

    CompositionLocalProvider(LocalAdaptiveState provides adaptiveState) {
        Surface(
            color = MaterialTheme.colorScheme.background,
            modifier = Modifier.fillMaxSize()
        ) {
            when (val sesion = authState.estadoSesion) {
                is EstadoSesion.CargandoSplash -> PantallaSplash()
                is EstadoSesion.SinSesion -> PantallaLogin(
                    estadoUi = authState,
                    onIdentificadorCambio = authViewModel::actualizarIdentificador,
                    onContrasenaCambio = authViewModel::actualizarContrasena,
                    onIniciarSesion = authViewModel::iniciarSesion
                )
                is EstadoSesion.Autenticado -> key(sesion.usuario.id) {
                    MotoGestContenidoAutenticado(
                        usuario = sesion.usuario,
                        appContainer = appContainer,
                        adaptiveState = adaptiveState,
                        onCerrarSesion = authViewModel::cerrarSesion
                    )
                }
            }
        }
    }
}

@Composable
private fun MotoGestContenidoAutenticado(
    usuario: UserEntity,
    appContainer: AppContainer,
    adaptiveState: MotoGestAdaptiveState,
    onCerrarSesion: () -> Unit
) {
    val rutasPermitidas = remember(usuario.roles) {
        Ruta.obtenerRutasPermitidas(usuario.roles)
    }
    var mostrarDialogoSalir by remember { mutableStateOf(false) }

    if (rutasPermitidas.isEmpty()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = Icons.Default.LockPerson,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(48.dp)
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = stringResource(R.string.auth_sesion_usuario, usuario.fullName),
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.auth_sin_permisos_mensaje),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(16.dp))
            Button(onClick = onCerrarSesion) {
                Text(stringResource(R.string.auth_btn_cerrar_sesion))
            }
        }
        return
    }

    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val rutaActual = navBackStackEntry?.destination?.route

    val navegarA: (Ruta) -> Unit = { destino ->
        navController.navigate(destino.ruta) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    LaunchedEffect(rutasPermitidas, rutaActual) {
        val rutasSet = rutasPermitidas.map { it.ruta }.toSet()
        if (rutaActual != null && rutaActual !in rutasSet) {
            navController.navigate(rutasPermitidas.first().ruta) {
                popUpTo(0) { inclusive = true }
                launchSingleTop = true
            }
        }
    }

    // Un solo statusBarsPadding() en la raíz evita doble margen con TopAppBar y NavigationRail
    // tanto en APIs anteriores como en edge-to-edge (API 35/36).
    Box(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
    ) {
        when (adaptiveState.navigationType) {
            MotoGestNavigationType.BOTTOM_NAVIGATION -> {
                Scaffold(
                    contentWindowInsets = WindowInsets(0, 0, 0, 0),
                    topBar = {
                        BarraSesionUsuario(
                            usuario = usuario,
                            onSolicitarCerrarSesion = { mostrarDialogoSalir = true }
                        )
                    },
                    bottomBar = {
                        if (rutasPermitidas.size > 1) {
                            NavigationBar(
                                containerColor = MaterialTheme.colorScheme.surface,
                                contentColor = MaterialTheme.colorScheme.onSurface
                            ) {
                                rutasPermitidas.forEach { destino ->
                                    NavigationBarItem(
                                        icon = { Icon(destino.icono, contentDescription = stringResource(destino.tituloRes)) },
                                        label = {
                                            Text(
                                                text = stringResource(destino.tituloRes),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        },
                                        selected = rutaActual == destino.ruta,
                                        onClick = { navegarA(destino) },
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = MaterialTheme.colorScheme.onPrimary,
                                            selectedTextColor = MaterialTheme.colorScheme.primary,
                                            indicatorColor = MaterialTheme.colorScheme.primary
                                        )
                                    )
                                }
                            }
                        }
                    }
                ) { paddingValues ->
                    MotoGestNavHost(
                        appContainer = appContainer,
                        navController = navController,
                        rutasPermitidas = rutasPermitidas,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(paddingValues)
                            .consumeWindowInsets(paddingValues)
                    )
                }
            }

            MotoGestNavigationType.NAVIGATION_RAIL -> {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .windowInsetsPadding(WindowInsets.navigationBars.only(WindowInsetsSides.Horizontal))
                ) {
                    NavigationRail(
                        modifier = Modifier.widthIn(min = 88.dp),
                        containerColor = MaterialTheme.colorScheme.surface,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        windowInsets = WindowInsets.displayCutout.only(WindowInsetsSides.Start)
                            .union(WindowInsets.navigationBars.only(WindowInsetsSides.Bottom)),
                        header = {
                            Icon(
                                imageVector = Icons.Default.TwoWheeler,
                                contentDescription = stringResource(R.string.app_name),
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .padding(vertical = if (adaptiveState.isCompactHeight) 4.dp else 12.dp)
                                    .size(if (adaptiveState.isCompactHeight) 24.dp else 30.dp)
                            )
                        }
                    ) {
                        if (!adaptiveState.isCompactHeight) {
                            Spacer(modifier = Modifier.height(8.dp))
                        }
                        rutasPermitidas.forEach { destino ->
                            NavigationRailItem(
                                selected = rutaActual == destino.ruta,
                                onClick = { navegarA(destino) },
                                icon = { Icon(destino.icono, contentDescription = stringResource(destino.tituloRes)) },
                                label = {
                                    Text(
                                        text = stringResource(destino.tituloRes),
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis,
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.onPrimary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primary
                                )
                            )
                        }
                        if (adaptiveState.isCompactHeight) {
                            IconButton(onClick = { mostrarDialogoSalir = true }) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Logout,
                                    contentDescription = stringResource(R.string.auth_btn_cerrar_sesion),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        } else {
                            Spacer(modifier = Modifier.weight(1f))
                            NavigationRailItem(
                                selected = false,
                                onClick = { mostrarDialogoSalir = true },
                                icon = {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.Logout,
                                        contentDescription = stringResource(R.string.auth_btn_cerrar_sesion)
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(R.string.auth_btn_cerrar_sesion),
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis,
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                }
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .windowInsetsPadding(WindowInsets.navigationBars.only(WindowInsetsSides.Bottom))
                    ) {
                        MotoGestNavHost(
                            appContainer = appContainer,
                            navController = navController,
                            rutasPermitidas = rutasPermitidas,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            }

            MotoGestNavigationType.PERMANENT_NAVIGATION_DRAWER -> {
                PermanentNavigationDrawer(
                    drawerContent = {
                        PermanentDrawerSheet(
                            modifier = Modifier.width(240.dp),
                            drawerContainerColor = MaterialTheme.colorScheme.surface,
                            windowInsets = WindowInsets.displayCutout.only(WindowInsetsSides.Start)
                                .union(WindowInsets.navigationBars.only(WindowInsetsSides.Bottom))
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .padding(horizontal = 12.dp, vertical = 16.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.TwoWheeler,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(30.dp)
                                    )
                                    Column {
                                        Text(
                                            text = stringResource(R.string.app_name),
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = stringResource(R.string.nav_drawer_subtitulo),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                                rutasPermitidas.forEach { destino ->
                                    NavigationDrawerItem(
                                        selected = rutaActual == destino.ruta,
                                        onClick = { navegarA(destino) },
                                        icon = { Icon(destino.icono, contentDescription = null) },
                                        label = { Text(stringResource(destino.tituloRes), fontWeight = FontWeight.SemiBold) },
                                        colors = NavigationDrawerItemDefaults.colors(
                                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                                            selectedIconColor = MaterialTheme.colorScheme.onPrimary,
                                            selectedTextColor = MaterialTheme.colorScheme.onPrimary
                                        )
                                    )
                                }
                                Spacer(modifier = Modifier.weight(1f))
                                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.AccountCircle,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = usuario.fullName,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = usuario.email,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                NavigationDrawerItem(
                                    selected = false,
                                    onClick = { mostrarDialogoSalir = true },
                                    icon = { Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null) },
                                    label = { Text(stringResource(R.string.auth_btn_cerrar_sesion)) }
                                )
                            }
                        }
                    }
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.background,
                        modifier = Modifier
                            .fillMaxSize()
                            .windowInsetsPadding(
                                WindowInsets.navigationBars.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom)
                            )
                    ) {
                        MotoGestNavHost(
                            appContainer = appContainer,
                            navController = navController,
                            rutasPermitidas = rutasPermitidas,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            }
        }
    }

    if (mostrarDialogoSalir) {
        AlertDialog(
            onDismissRequest = { mostrarDialogoSalir = false },
            icon = {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Logout,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            },
            title = {
                Text(stringResource(R.string.auth_dialog_salir_titulo), fontWeight = FontWeight.Bold)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = stringResource(R.string.auth_sesion_usuario, usuario.fullName),
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(stringResource(R.string.auth_dialog_salir_mensaje))
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        mostrarDialogoSalir = false
                        onCerrarSesion()
                    }
                ) {
                    Text(stringResource(R.string.auth_btn_cerrar_sesion), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { mostrarDialogoSalir = false }) {
                    Text(stringResource(R.string.btn_cancelar))
                }
            }
        )
    }
}

@Composable
private fun BarraSesionUsuario(
    usuario: UserEntity,
    onSolicitarCerrarSesion: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Default.AccountCircle,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Column {
                    Text(
                        text = stringResource(R.string.auth_sesion_usuario, usuario.fullName),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = usuario.email,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            TextButton(onClick = onSolicitarCerrarSesion) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Logout,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(stringResource(R.string.auth_btn_cerrar_sesion))
            }
        }
    }
}

@Composable
private fun MotoGestNavHost(
    appContainer: AppContainer,
    navController: NavHostController,
    rutasPermitidas: List<Ruta>,
    modifier: Modifier = Modifier
) {
    val operacionesRepository = appContainer.operacionesRepository
    val gerenciaRepository = appContainer.gerenciaRepository

    NavHost(
        navController = navController,
        startDestination = rutasPermitidas.first().ruta,
        modifier = modifier
    ) {
        if (Ruta.Recepcion in rutasPermitidas) {
            composable(Ruta.Recepcion.ruta) {
                val recepcionViewModel: RecepcionViewModel = viewModel(
                    factory = RecepcionViewModel.provideFactory(
                        repository = operacionesRepository,
                        mediaRepository = appContainer.mediaRepository,
                        imageStorage = appContainer.localImageStorage,
                        authRepository = appContainer.authRepository
                    )
                )
                PantallaRecepcion(viewModel = recepcionViewModel)
            }
        }

        if (Ruta.Taller in rutasPermitidas) {
            composable(Ruta.Taller.ruta) {
                val tallerViewModel: TallerViewModel = viewModel(
                    factory = TallerViewModel.provideFactory(
                        repository = operacionesRepository,
                        authRepository = appContainer.authRepository
                    )
                )
                PantallaTaller(viewModel = tallerViewModel)
            }
        }

        if (Ruta.Entregas in rutasPermitidas) {
            composable(Ruta.Entregas.ruta) {
                val entregasViewModel: EntregasViewModel = viewModel(
                    factory = EntregasViewModel.provideFactory(operacionesRepository)
                )
                PantallaEntregas(viewModel = entregasViewModel)
            }
        }

        if (Ruta.Gerencia in rutasPermitidas) {
            composable(Ruta.Gerencia.ruta) {
                val gerenciaViewModel: GerenciaViewModel = viewModel(
                    factory = GerenciaViewModel.provideFactory(gerenciaRepository)
                )
                PantallaGerencia(viewModel = gerenciaViewModel)
            }
        }
    }
}
