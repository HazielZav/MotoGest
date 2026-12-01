package com.TallerJC.motogest.ui.gerencia

import android.content.res.Configuration
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.TallerJC.motogest.R
import com.TallerJC.motogest.data.local.entity.ClientEntity
import com.TallerJC.motogest.data.local.entity.MotorcycleEntity
import com.TallerJC.motogest.data.local.entity.WorkOrderEntity
import com.TallerJC.motogest.data.local.model.WorkOrderWithDetails
import com.TallerJC.motogest.domain.model.enums.DeliveryType
import com.TallerJC.motogest.domain.model.enums.OrderStatus
import com.TallerJC.motogest.domain.model.enums.ServiceType
import com.TallerJC.motogest.ui.components.MotoThumbnail
import com.TallerJC.motogest.ui.theme.MotoGestTheme
import com.TallerJC.motogest.ui.util.AdaptiveEmptyDetailPane
import com.TallerJC.motogest.ui.util.LocalAdaptiveState
import com.TallerJC.motogest.ui.util.MotoGestTopBar
import com.TallerJC.motogest.ui.util.getLabelRes
import com.TallerJC.motogest.ui.util.localizedOrderStatus
import com.TallerJC.motogest.ui.util.rememberCurrencyFormatter
import java.text.NumberFormat
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

@Composable
fun PantallaGerencia(
    viewModel: GerenciaViewModel,
    modifier: Modifier = Modifier
) {
    val estadoUi by viewModel.estadoUi.collectAsStateWithLifecycle()
    PantallaGerencia(
        estadoUi = estadoUi,
        onPestanaCambio = viewModel::cambiarPestana,
        onPeriodoSeleccionado = viewModel::cambiarPeriodo,
        onExcluirRefaccionesToggle = viewModel::toggleExcluirRefacciones,
        onBuscarCambio = viewModel::actualizarBusqueda,
        onBuscarDirectorioCambio = viewModel::actualizarBusquedaDirectorio,
        onRangoPersonalizadoSeleccionado = viewModel::establecerRangoPersonalizado,
        onCerrarDialogoFecha = viewModel::cerrarDialogoFecha,
        onReintentar = viewModel::cargarDatos,
        onAbrirDetalleOrden = viewModel::abrirDetalleOrden,
        onCerrarDetalleOrden = viewModel::cerrarDetalleOrden,
        onVerHistorialMoto = viewModel::verHistorialMoto,
        onCerrarHistorialMoto = viewModel::cerrarModalHistorialMoto,
        onBuscarEmpleadosCambio = viewModel::actualizarBusquedaEmpleados,
        onFiltroRolCambio = viewModel::cambiarFiltroRolEmpleado,
        onAbrirNuevoEmpleado = viewModel::abrirDialogoNuevoEmpleado,
        onAbrirEditarEmpleado = viewModel::abrirDialogoEditarEmpleado,
        onCerrarDialogoEmpleado = viewModel::cerrarDialogoEmpleado,
        onFormNombreCambio = viewModel::actualizarFormEmpleadoNombre,
        onFormCorreoCambio = viewModel::actualizarFormEmpleadoCorreo,
        onFormContrasenaCambio = viewModel::actualizarFormEmpleadoContrasena,
        onFormToggleRol = viewModel::toggleFormEmpleadoRol,
        onFormActivoCambio = viewModel::actualizarFormEmpleadoActivo,
        onGuardarEmpleado = viewModel::guardarEmpleadoFormulario,
        onAbrirGestionRoles = viewModel::abrirGestionRoles,
        onCerrarGestionRoles = viewModel::cerrarGestionRoles,
        onToggleRolTemporal = viewModel::toggleRolTemporal,
        onGuardarRoles = viewModel::guardarRolesEmpleado,
        onToggleActivoEmpleado = viewModel::toggleEstadoActivoEmpleado,
        onSolicitarEliminarEmpleado = viewModel::solicitarEliminarEmpleado,
        onCancelarEliminarEmpleado = viewModel::cancelarEliminarEmpleado,
        onConfirmarEliminarEmpleado = viewModel::confirmarEliminarEmpleado,
        onSincronizarPersonal = viewModel::sincronizarEmpleadosNube,
        onLimpiarMensajePersonal = viewModel::limpiarMensajePersonal,
        modifier = modifier
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PantallaGerencia(
    estadoUi: GerenciaUiState,
    onPeriodoSeleccionado: (PeriodoFiltro) -> Unit,
    onExcluirRefaccionesToggle: () -> Unit,
    onBuscarCambio: (String) -> Unit,
    onRangoPersonalizadoSeleccionado: (Long, Long) -> Unit,
    onCerrarDialogoFecha: () -> Unit,
    onReintentar: () -> Unit,
    onPestanaCambio: (Int) -> Unit = {},
    onBuscarDirectorioCambio: (String) -> Unit = {},
    onAbrirDetalleOrden: (WorkOrderWithDetails) -> Unit = {},
    onCerrarDetalleOrden: () -> Unit = {},
    onVerHistorialMoto: (String) -> Unit = {},
    onCerrarHistorialMoto: () -> Unit = {},
    onBuscarEmpleadosCambio: (String) -> Unit = {},
    onFiltroRolCambio: (com.TallerJC.motogest.domain.model.enums.UserRole?) -> Unit = {},
    onAbrirNuevoEmpleado: () -> Unit = {},
    onAbrirEditarEmpleado: (com.TallerJC.motogest.data.local.entity.UserEntity) -> Unit = {},
    onCerrarDialogoEmpleado: () -> Unit = {},
    onFormNombreCambio: (String) -> Unit = {},
    onFormCorreoCambio: (String) -> Unit = {},
    onFormContrasenaCambio: (String) -> Unit = {},
    onFormToggleRol: (com.TallerJC.motogest.domain.model.enums.UserRole) -> Unit = {},
    onFormActivoCambio: (Boolean) -> Unit = {},
    onGuardarEmpleado: () -> Unit = {},
    onAbrirGestionRoles: (com.TallerJC.motogest.data.local.entity.UserEntity) -> Unit = {},
    onCerrarGestionRoles: () -> Unit = {},
    onToggleRolTemporal: (com.TallerJC.motogest.domain.model.enums.UserRole) -> Unit = {},
    onGuardarRoles: () -> Unit = {},
    onToggleActivoEmpleado: (com.TallerJC.motogest.data.local.entity.UserEntity) -> Unit = {},
    onSolicitarEliminarEmpleado: (com.TallerJC.motogest.data.local.entity.UserEntity) -> Unit = {},
    onCancelarEliminarEmpleado: () -> Unit = {},
    onConfirmarEliminarEmpleado: () -> Unit = {},
    onSincronizarPersonal: () -> Unit = {},
    onLimpiarMensajePersonal: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val currencyFormatter = rememberCurrencyFormatter()
    val adaptive = LocalAdaptiveState.current
    val activeLocale = Locale.getDefault()
    val dateFormatter = remember(activeLocale) {
        DateTimeFormatter.ofLocalizedDateTime(FormatStyle.SHORT).withLocale(activeLocale)
    }
    val shortDateFormatter = remember(activeLocale) {
        DateTimeFormatter.ofLocalizedDate(FormatStyle.SHORT).withLocale(activeLocale)
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            MotoGestTopBar(
                title = stringResource(R.string.gerencia_titulo),
                subtitle = stringResource(R.string.gerencia_subtitulo)
            )
        },
        modifier = modifier
    ) { paddingValues ->
        if (estadoUi.isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            }
        } else if (estadoUi.error != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .padding(16.dp),
                contentAlignment = Alignment.Center
            ) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Text(
                            text = estadoUi.error.asString(),
                            color = MaterialTheme.colorScheme.error,
                            fontWeight = FontWeight.Medium
                        )
                        Button(onClick = onReintentar) {
                            Text(stringResource(R.string.btn_reintentar))
                        }
                    }
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
            ) {
                // PESTAÑAS: 0 = Métricas y Finanzas, 1 = Directorio e Historial, 2 = Personal y Roles
                PrimaryTabRow(
                    selectedTabIndex = estadoUi.pestanaSeleccionada,
                    containerColor = MaterialTheme.colorScheme.background,
                    contentColor = MaterialTheme.colorScheme.primary,
                    divider = {
                        HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (adaptive.isCompactHeight) {
                        Tab(
                            selected = estadoUi.pestanaSeleccionada == 0,
                            onClick = { onPestanaCambio(0) },
                            selectedContentColor = MaterialTheme.colorScheme.primary,
                            unselectedContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.height(40.dp),
                            text = {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(Icons.Default.MonetizationOn, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Text(stringResource(R.string.gerencia_tab_metricas), fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        )
                        Tab(
                            selected = estadoUi.pestanaSeleccionada == 1,
                            onClick = { onPestanaCambio(1) },
                            selectedContentColor = MaterialTheme.colorScheme.primary,
                            unselectedContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.height(40.dp),
                            text = {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(Icons.Default.TwoWheeler, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Text(stringResource(R.string.gerencia_tab_directorio), fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        )
                        Tab(
                            selected = estadoUi.pestanaSeleccionada == 2,
                            onClick = { onPestanaCambio(2) },
                            selectedContentColor = MaterialTheme.colorScheme.primary,
                            unselectedContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.height(40.dp),
                            text = {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(Icons.Default.ManageAccounts, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Text(stringResource(R.string.gerencia_tab_personal), fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        )
                    } else {
                        Tab(
                            selected = estadoUi.pestanaSeleccionada == 0,
                            onClick = { onPestanaCambio(0) },
                            selectedContentColor = MaterialTheme.colorScheme.primary,
                            unselectedContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            text = { Text(stringResource(R.string.gerencia_tab_metricas), fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            icon = { Icon(Icons.Default.MonetizationOn, contentDescription = null) }
                        )
                        Tab(
                            selected = estadoUi.pestanaSeleccionada == 1,
                            onClick = { onPestanaCambio(1) },
                            selectedContentColor = MaterialTheme.colorScheme.primary,
                            unselectedContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            text = { Text(stringResource(R.string.gerencia_tab_directorio), fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            icon = { Icon(Icons.Default.TwoWheeler, contentDescription = null) }
                        )
                        Tab(
                            selected = estadoUi.pestanaSeleccionada == 2,
                            onClick = { onPestanaCambio(2) },
                            selectedContentColor = MaterialTheme.colorScheme.primary,
                            unselectedContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            text = { Text(stringResource(R.string.gerencia_tab_personal), fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            icon = { Icon(Icons.Default.ManageAccounts, contentDescription = null) }
                        )
                    }
                }

                when (estadoUi.pestanaSeleccionada) {
                    0 -> {
                    // TAB 0: MÉTRICAS Y FINANZAS
                    val bloqueMetricas: @Composable () -> Unit = {
                        // FILTROS TEMPORALES
                        Column {
                            Text(
                                text = stringResource(R.string.gerencia_periodo_titulo),
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                items(PeriodoFiltro.values()) { periodo ->
                                    FilterChip(
                                        selected = estadoUi.periodoSeleccionado == periodo,
                                        onClick = { onPeriodoSeleccionado(periodo) },
                                        label = { Text(stringResource(periodo.getLabelRes()), fontWeight = FontWeight.SemiBold) },
                                        leadingIcon = if (periodo == PeriodoFiltro.PERSONALIZADO) {
                                            {
                                                Icon(
                                                    Icons.Filled.CalendarMonth,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        } else null,
                                        modifier = Modifier.height(if (adaptive.isCompactHeight) 36.dp else 48.dp),
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                                        )
                                    )
                                }
                            }

                            if (estadoUi.periodoSeleccionado == PeriodoFiltro.PERSONALIZADO &&
                                estadoUi.fechaInicioPersonalizada != null &&
                                estadoUi.fechaFinPersonalizada != null
                            ) {
                                val inicioStr = LocalDateTime.ofInstant(
                                    Instant.ofEpochMilli(estadoUi.fechaInicioPersonalizada),
                                    ZoneId.systemDefault()
                                ).format(shortDateFormatter)

                                val finStr = LocalDateTime.ofInstant(
                                    Instant.ofEpochMilli(estadoUi.fechaFinPersonalizada),
                                    ZoneId.systemDefault()
                                ).format(shortDateFormatter)

                                Spacer(modifier = Modifier.height(8.dp))
                                SuggestionChip(
                                    onClick = { onPeriodoSeleccionado(PeriodoFiltro.PERSONALIZADO) },
                                    label = { Text(stringResource(R.string.gerencia_rango_activo, inicioStr, finStr)) }
                                )
                            }
                        }

                        // UTILIDAD NETA (EXCLUIR REFACCIONES)
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceVariant
                            ),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                                    Text(
                                        text = stringResource(R.string.gerencia_toggle_excluir_refacciones),
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = if (estadoUi.excluirRefacciones)
                                            stringResource(R.string.gerencia_toggle_desc_ganancia_real)
                                        else
                                            stringResource(R.string.gerencia_toggle_desc_ingreso_bruto),
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(
                                    checked = estadoUi.excluirRefacciones,
                                    onCheckedChange = { onExcluirRefaccionesToggle() },
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                                        checkedTrackColor = MaterialTheme.colorScheme.primary
                                    )
                                )
                            }
                        }

                        // TARJETAS DE RESUMEN FINANCIERO
                        Column {
                            Text(
                                text = stringResource(R.string.gerencia_metricas_titulo),
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                            Spacer(modifier = Modifier.height(8.dp))

                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                                shape = RoundedCornerShape(16.dp)
                            ) {
                                Column(modifier = Modifier.padding(20.dp)) {
                                    Text(
                                        text = if (estadoUi.excluirRefacciones)
                                            stringResource(R.string.gerencia_kpi_ganancia_neta)
                                        else
                                            stringResource(R.string.gerencia_kpi_ingresos_brutos),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = currencyFormatter.format(estadoUi.ingresosTotales),
                                        style = MaterialTheme.typography.headlineLarge,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                    if (estadoUi.excluirRefacciones && estadoUi.totalRefaccionesCosto > 0) {
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = stringResource(
                                                R.string.gerencia_kpi_refacciones_descontadas,
                                                currencyFormatter.format(estadoUi.totalRefaccionesCosto)
                                            ),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f)
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Card(
                                    modifier = Modifier.weight(1f),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Column(modifier = Modifier.padding(14.dp)) {
                                        Text(
                                            text = stringResource(R.string.gerencia_kpi_motos_atendidas_label),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = "${estadoUi.motosAtendidas}",
                                            style = MaterialTheme.typography.headlineMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = stringResource(R.string.gerencia_kpi_motos_subtitulo),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }

                                Card(
                                    modifier = Modifier.weight(1f),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Column(modifier = Modifier.padding(14.dp)) {
                                        Text(
                                            text = stringResource(R.string.gerencia_kpi_ticket_promedio_label),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = currencyFormatter.format(estadoUi.ticketPromedio),
                                            style = MaterialTheme.typography.headlineSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = stringResource(R.string.gerencia_kpi_ticket_subtitulo),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }

                        // DISTRIBUCIÓN OPERATIVA DE SERVICIOS
                        Column {
                            Text(
                                text = stringResource(R.string.gerencia_distribucion_titulo),
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                            Text(
                                text = stringResource(R.string.gerencia_distribucion_subtitulo),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(8.dp))

                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                shape = RoundedCornerShape(16.dp),
                                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    val serviciosConDatos = estadoUi.distribucionServicios.filter { it.cantidad > 0 }
                                    if (serviciosConDatos.isEmpty()) {
                                        Text(
                                            text = stringResource(R.string.gerencia_distribucion_sin_datos),
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    } else {
                                        serviciosConDatos.forEach { itemServicio ->
                                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween
                                                ) {
                                                    Text(stringResource(itemServicio.tipo.getLabelRes()), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                                    Text("${itemServicio.cantidad} (${(itemServicio.porcentaje * 100).toInt()}%)", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                                                }
                                                LinearProgressIndicator(
                                                    progress = { itemServicio.porcentaje },
                                                    modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                                                    color = MaterialTheme.colorScheme.primary,
                                                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    val tarjetaHistorialFinalizada: @Composable (WorkOrderWithDetails) -> Unit = { item ->
                        val fechaStr = remember(item.order.deliveredAt, activeLocale) {
                            val fechaEpoch = item.order.deliveredAt ?: item.order.completedAt ?: item.order.createdAt
                            LocalDateTime.ofInstant(Instant.ofEpochMilli(fechaEpoch), ZoneId.systemDefault()).format(dateFormatter)
                        }
                        val seleccionada = adaptive.isDualPane && estadoUi.ordenSeleccionadaDetalle?.order?.id == item.order.id

                        Card(
                            onClick = { onAbrirDetalleOrden(item) },
                            modifier = Modifier.fillMaxWidth(),
                            border = if (seleccionada) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null,
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            shape = RoundedCornerShape(14.dp),
                            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(item.order.folio, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp, color = MaterialTheme.colorScheme.primary)
                                    Text(fechaStr, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    MotoThumbnail(
                                        photoUrl = item.motorcycle.photoUrl,
                                        size = 52.dp,
                                        cornerRadius = 8.dp
                                    )
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Icon(Icons.Filled.Person, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(16.dp))
                                            Text(item.client.name, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                        }
                                        val placa = item.motorcycle.plate?.let { " ($it)" } ?: ""
                                        Text(
                                            text = "${item.motorcycle.brand} ${item.motorcycle.model}$placa • ${item.motorcycle.color}",
                                            fontSize = 13.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }

                                HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    val servEnum = runCatching { ServiceType.valueOf(item.order.serviceType) }.getOrNull()
                                    val servLabel = servEnum?.let { stringResource(it.getLabelRes()) } ?: item.order.serviceType
                                    Text(servLabel, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(
                                        text = currencyFormatter.format(item.order.totalAmount),
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 16.sp,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }

                    val tarjetaHistorialVacio: @Composable () -> Unit = {
                        Card(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(32.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Icon(Icons.Filled.AssignmentTurnedIn, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(52.dp))
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    text = if (estadoUi.textoBusqueda.isNotEmpty())
                                        stringResource(R.string.gerencia_vacio_busqueda, estadoUi.textoBusqueda)
                                    else
                                        stringResource(R.string.gerencia_vacio_titulo),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = stringResource(R.string.gerencia_vacio_sugerencia),
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    if (adaptive.isDualPane) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .weight(0.46f)
                                    .fillMaxHeight()
                                    .verticalScroll(rememberScrollState())
                                    .padding(vertical = 16.dp),
                                verticalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                bloqueMetricas()
                            }

                            VerticalDivider(color = MaterialTheme.colorScheme.surfaceVariant)

                            Column(
                                modifier = Modifier
                                    .weight(0.54f)
                                    .fillMaxHeight()
                                    .padding(top = 16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                val detalleActual = estadoUi.ordenSeleccionadaDetalle
                                if (estadoUi.mostrarModalDetalleOrden && detalleActual != null) {
                                    Surface(
                                        color = MaterialTheme.colorScheme.surface,
                                        shape = RoundedCornerShape(16.dp),
                                        tonalElevation = 1.dp,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(bottom = 16.dp)
                                    ) {
                                        ContenidoDetalleOrdenGerencia(
                                            ordenDetalle = detalleActual,
                                            currencyFormatter = currencyFormatter,
                                            onVerHistorialMoto = { onVerHistorialMoto(detalleActual.motorcycle.id) },
                                            onCerrar = onCerrarDetalleOrden,
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .padding(16.dp)
                                        )
                                    }
                                } else {
                                    Text(
                                        text = stringResource(R.string.gerencia_historial_titulo),
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp
                                    )
                                    OutlinedTextField(
                                        value = estadoUi.textoBusqueda,
                                        onValueChange = onBuscarCambio,
                                        placeholder = { Text(stringResource(R.string.gerencia_buscar_placeholder)) },
                                        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                                        trailingIcon = {
                                            if (estadoUi.textoBusqueda.isNotEmpty()) {
                                                IconButton(onClick = { onBuscarCambio("") }) {
                                                    Icon(Icons.Filled.Clear, contentDescription = stringResource(R.string.btn_limpiar))
                                                }
                                            }
                                        },
                                        modifier = Modifier.fillMaxWidth(),
                                        singleLine = true,
                                        shape = RoundedCornerShape(12.dp)
                                    )
                                    if (estadoUi.ordenesFiltradas.isEmpty()) {
                                        tarjetaHistorialVacio()
                                    } else {
                                        LazyColumn(
                                            verticalArrangement = Arrangement.spacedBy(12.dp),
                                            contentPadding = PaddingValues(bottom = 24.dp),
                                            modifier = Modifier.fillMaxSize()
                                        ) {
                                            items(estadoUi.ordenesFiltradas, key = { it.order.id }) { item ->
                                                tarjetaHistorialFinalizada(item)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                            contentPadding = PaddingValues(vertical = 16.dp)
                        ) {
                            item {
                                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                                    bloqueMetricas()
                                }
                            }

                            // HISTORIAL DE ÓRDENES FINALIZADAS
                            item {
                                Text(
                                    text = stringResource(R.string.gerencia_historial_titulo),
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                OutlinedTextField(
                                    value = estadoUi.textoBusqueda,
                                    onValueChange = onBuscarCambio,
                                    placeholder = { Text(stringResource(R.string.gerencia_buscar_placeholder)) },
                                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                                    trailingIcon = {
                                        if (estadoUi.textoBusqueda.isNotEmpty()) {
                                            IconButton(onClick = { onBuscarCambio("") }) {
                                                Icon(Icons.Filled.Clear, contentDescription = stringResource(R.string.btn_limpiar))
                                            }
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp)
                                )
                            }

                            // ESTADO VACÍO O LISTA DE ÓRDENES
                            if (estadoUi.ordenesFiltradas.isEmpty()) {
                                item { tarjetaHistorialVacio() }
                            } else {
                                items(estadoUi.ordenesFiltradas, key = { it.order.id }) { item ->
                                    tarjetaHistorialFinalizada(item)
                                }
                            }
                        }
                    }
                    }
                    1 -> {
                    // TAB 1: DIRECTORIO E HISTORIAL COMPLETO
                    val listaDirectorio: @Composable (Modifier) -> Unit = { panelModifier ->
                        Column(modifier = panelModifier) {
                            Spacer(modifier = Modifier.height(12.dp))
                            OutlinedTextField(
                                value = estadoUi.textoBusquedaDirectorio,
                                onValueChange = onBuscarDirectorioCambio,
                                placeholder = { Text(stringResource(R.string.gerencia_directorio_buscar)) },
                                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            )

                            Spacer(modifier = Modifier.height(12.dp))

                            if (estadoUi.ordenesDirectorioFiltradas.isEmpty()) {
                                Box(
                                    modifier = Modifier.fillMaxSize().padding(24.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = stringResource(R.string.gerencia_directorio_vacio),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                }
                            } else {
                                LazyColumn(
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                    contentPadding = PaddingValues(bottom = 24.dp)
                                ) {
                                    items(estadoUi.ordenesDirectorioFiltradas, key = { it.order.id }) { ordenDetalle ->
                                        val seleccionada = adaptive.isDualPane && estadoUi.ordenSeleccionadaDetalle?.order?.id == ordenDetalle.order.id
                                        Card(
                                            onClick = { onAbrirDetalleOrden(ordenDetalle) },
                                            modifier = Modifier.fillMaxWidth(),
                                            border = if (seleccionada) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null,
                                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                            shape = RoundedCornerShape(12.dp)
                                        ) {
                                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text(ordenDetalle.order.folio, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                                    Badge { Text(localizedOrderStatus(ordenDetalle.order.status)) }
                                                }
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                                ) {
                                                    MotoThumbnail(
                                                        photoUrl = ordenDetalle.motorcycle.photoUrl,
                                                        size = 52.dp,
                                                        cornerRadius = 8.dp
                                                    )
                                                    Column(
                                                        modifier = Modifier.weight(1f),
                                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                                    ) {
                                                        Text(
                                                            text = "${ordenDetalle.client.name} • ${stringResource(R.string.label_telefono_corto, ordenDetalle.client.phone)}",
                                                            style = MaterialTheme.typography.bodyMedium,
                                                            fontWeight = FontWeight.SemiBold
                                                        )
                                                        Text(
                                                            text = stringResource(
                                                                R.string.label_moto_con_color,
                                                                ordenDetalle.motorcycle.brand,
                                                                ordenDetalle.motorcycle.model,
                                                                ordenDetalle.motorcycle.color
                                                            ),
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                                        )
                                                    }
                                                }
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text(
                                                        text = stringResource(R.string.label_cobro, currencyFormatter.format(ordenDetalle.order.totalAmount)),
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                    TextButton(onClick = { onVerHistorialMoto(ordenDetalle.motorcycle.id) }) {
                                                        Text(stringResource(R.string.recepcion_btn_ver_historial), fontSize = 12.sp)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    if (adaptive.isDualPane) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            listaDirectorio(Modifier.weight(0.46f).fillMaxHeight())
                            VerticalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
                            Box(
                                modifier = Modifier
                                    .weight(0.54f)
                                    .fillMaxHeight()
                                    .padding(vertical = 12.dp)
                            ) {
                                val detalleActual = estadoUi.ordenSeleccionadaDetalle
                                if (detalleActual != null) {
                                    Surface(
                                        color = MaterialTheme.colorScheme.surface,
                                        shape = RoundedCornerShape(16.dp),
                                        tonalElevation = 1.dp,
                                        modifier = Modifier.fillMaxSize()
                                    ) {
                                        ContenidoDetalleOrdenGerencia(
                                            ordenDetalle = detalleActual,
                                            currencyFormatter = currencyFormatter,
                                            onVerHistorialMoto = { onVerHistorialMoto(detalleActual.motorcycle.id) },
                                            onCerrar = onCerrarDetalleOrden,
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .padding(16.dp)
                                        )
                                    }
                                } else {
                                    AdaptiveEmptyDetailPane(
                                        icon = Icons.AutoMirrored.Filled.ReceiptLong,
                                        title = stringResource(R.string.gerencia_panel_detalle_vacio_titulo),
                                        subtitle = stringResource(R.string.gerencia_panel_detalle_vacio_subtitulo)
                                    )
                                }
                            }
                        }
                    } else {
                        listaDirectorio(
                            Modifier
                                .fillMaxSize()
                                .padding(horizontal = 16.dp)
                        )
                    }
                    }
                    else -> {
                        // TAB 2: GESTIÓN DE PERSONAL Y ROLES
                        SeccionPersonalGerencia(
                            estadoUi = estadoUi,
                            onBuscarEmpleadosCambio = onBuscarEmpleadosCambio,
                            onFiltroRolCambio = onFiltroRolCambio,
                            onAbrirNuevoEmpleado = onAbrirNuevoEmpleado,
                            onAbrirEditarEmpleado = onAbrirEditarEmpleado,
                            onAbrirGestionRoles = onAbrirGestionRoles,
                            onToggleActivoEmpleado = onToggleActivoEmpleado,
                            onSolicitarEliminarEmpleado = onSolicitarEliminarEmpleado,
                            onSincronizarPersonal = onSincronizarPersonal,
                            onLimpiarMensajePersonal = onLimpiarMensajePersonal
                        )
                    }
                }
            }
        }

        // MODAL DE DETALLE DE ORDEN (en Compact; en Medium/Expanded se muestra integrado en el panel derecho)
        if (!adaptive.isDualPane && estadoUi.mostrarModalDetalleOrden && estadoUi.ordenSeleccionadaDetalle != null) {
            val orden = estadoUi.ordenSeleccionadaDetalle.order
            val moto = estadoUi.ordenSeleccionadaDetalle.motorcycle

            AlertDialog(
                onDismissRequest = onCerrarDetalleOrden,
                icon = { Icon(Icons.AutoMirrored.Filled.ReceiptLong, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(36.dp)) },
                title = { Text(stringResource(R.string.gerencia_dialog_detalle_titulo, orden.folio), fontWeight = FontWeight.Bold) },
                text = {
                    ContenidoDetalleOrdenGerencia(
                        ordenDetalle = estadoUi.ordenSeleccionadaDetalle,
                        currencyFormatter = currencyFormatter,
                        onVerHistorialMoto = null,
                        onCerrar = null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 420.dp)
                    )
                },
                confirmButton = {
                    Button(onClick = onCerrarDetalleOrden) {
                        Text(stringResource(R.string.btn_cerrar))
                    }
                },
                dismissButton = {
                    OutlinedButton(onClick = {
                        onCerrarDetalleOrden()
                        onVerHistorialMoto(moto.id)
                    }) {
                        Text(stringResource(R.string.recepcion_btn_ver_historial))
                    }
                }
            )
        }

        // MODAL DE HISTORIAL COMPLETO DE MOTO
        if (estadoUi.mostrarModalHistorialMoto) {
            AlertDialog(
                onDismissRequest = onCerrarHistorialMoto,
                icon = { Icon(Icons.Default.History, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(36.dp)) },
                title = { Text(stringResource(R.string.gerencia_dialog_historial_unidad), fontWeight = FontWeight.Bold) },
                text = {
                    Column(modifier = Modifier.fillMaxWidth().heightIn(max = 380.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (estadoUi.historialMotoSeleccionada.isEmpty()) {
                            Text(stringResource(R.string.recepcion_historial_sin_ordenes), style = MaterialTheme.typography.bodyMedium)
                        } else {
                            estadoUi.historialMotoSeleccionada.forEach { detalle ->
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                                ) {
                                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                                            Text(detalle.order.folio, fontWeight = FontWeight.Bold)
                                            Badge { Text(localizedOrderStatus(detalle.order.status)) }
                                        }
                                        Text(stringResource(R.string.label_motivo, detalle.order.reportedFailure), style = MaterialTheme.typography.bodySmall)
                                        Text(stringResource(R.string.label_total, currencyFormatter.format(detalle.order.totalAmount)), fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
                                        detalle.order.recommendations?.let {
                                            Text(stringResource(R.string.label_recs, it), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                }
                            }
                        }
                    }
                },
                confirmButton = {
                    Button(onClick = onCerrarHistorialMoto) {
                        Text(stringResource(R.string.btn_cerrar))
                    }
                }
            )
        }

        // MODAL CREAR / MODIFICAR EMPLEADO
        if (estadoUi.mostrarDialogoEmpleado) {
            DialogoFormularioEmpleado(
                estadoUi = estadoUi,
                onNombreCambio = onFormNombreCambio,
                onCorreoCambio = onFormCorreoCambio,
                onContrasenaCambio = onFormContrasenaCambio,
                onToggleRol = onFormToggleRol,
                onActivoCambio = onFormActivoCambio,
                onGuardar = onGuardarEmpleado,
                onCerrar = onCerrarDialogoEmpleado
            )
        }

        // MODAL GESTIÓN RÁPIDA DE ROLES
        estadoUi.empleadoGestionRoles?.let { empleado ->
            DialogoGestionRoles(
                empleado = empleado,
                rolesSeleccionados = estadoUi.rolesTemporalesSeleccionados,
                error = estadoUi.errorGestionRoles,
                onToggleRol = onToggleRolTemporal,
                onGuardar = onGuardarRoles,
                onCerrar = onCerrarGestionRoles
            )
        }

        // CONFIRMACIÓN ELIMINAR EMPLEADO
        estadoUi.empleadoAEliminar?.let { empleado ->
            AlertDialog(
                onDismissRequest = onCancelarEliminarEmpleado,
                icon = {
                    Icon(
                        Icons.Default.Warning,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(32.dp)
                    )
                },
                title = {
                    Text(stringResource(R.string.gerencia_personal_dialog_eliminar_titulo), fontWeight = FontWeight.Bold)
                },
                text = {
                    Text(stringResource(R.string.gerencia_personal_dialog_eliminar_mensaje, empleado.fullName, empleado.email))
                },
                confirmButton = {
                    Button(
                        onClick = onConfirmarEliminarEmpleado,
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                    ) {
                        Text(stringResource(R.string.gerencia_personal_btn_eliminar), fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = onCancelarEliminarEmpleado) {
                        Text(stringResource(R.string.btn_cancelar))
                    }
                }
            )
        }
    }
}

@Composable
fun ContenidoDetalleOrdenGerencia(
    ordenDetalle: WorkOrderWithDetails,
    currencyFormatter: NumberFormat,
    onVerHistorialMoto: (() -> Unit)?,
    onCerrar: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    val orden = ordenDetalle.order
    val cliente = ordenDetalle.client
    val moto = ordenDetalle.motorcycle
    val workItems = ordenDetalle.workItems
    val spareParts = ordenDetalle.spareParts

    Column(
        modifier = modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (onCerrar != null) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.gerencia_dialog_detalle_titulo, orden.folio),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onCerrar) {
                    Icon(Icons.Default.Close, contentDescription = stringResource(R.string.btn_cerrar))
                }
            }
            HorizontalDivider()
        }
        Text(stringResource(R.string.label_cliente, cliente.name), fontWeight = FontWeight.Bold)
        Text("${stringResource(R.string.label_telefono_valor, cliente.phone)} • ${cliente.address ?: stringResource(R.string.entregas_sin_direccion)}")
        HorizontalDivider()
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            MotoThumbnail(
                photoUrl = moto.photoUrl,
                size = 56.dp,
                cornerRadius = 8.dp
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(stringResource(R.string.label_vehiculo, moto.brand, moto.model, moto.color), fontWeight = FontWeight.Bold)
                moto.plate?.let { Text(stringResource(R.string.label_placa, it), style = MaterialTheme.typography.bodySmall) }
                moto.vin?.let { Text(stringResource(R.string.label_vin, it), style = MaterialTheme.typography.bodySmall) }
            }
        }
        HorizontalDivider()
        Text(stringResource(R.string.gerencia_detalle_mano_obra), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
        if (workItems.isEmpty()) {
            Text(stringResource(R.string.gerencia_detalle_total_mo, currencyFormatter.format(orden.totalLaborCost)), style = MaterialTheme.typography.bodySmall)
        } else {
            workItems.forEach { item ->
                Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                    Text("• ${item.description}", style = MaterialTheme.typography.bodySmall)
                    Text(currencyFormatter.format(item.cost), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                }
            }
        }
        Text(stringResource(R.string.gerencia_detalle_refacciones), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
        if (spareParts.isEmpty()) {
            Text(stringResource(R.string.gerencia_detalle_total_refacciones, currencyFormatter.format(orden.totalPartsCost)), style = MaterialTheme.typography.bodySmall)
        } else {
            spareParts.forEach { part ->
                Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                    Text("• ${part.partName}", style = MaterialTheme.typography.bodySmall)
                    Text(currencyFormatter.format(part.cost), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                }
            }
        }
        if (orden.deliveryCost > 0.0) {
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                Text(stringResource(R.string.gerencia_detalle_envio), fontWeight = FontWeight.Bold)
                Text(currencyFormatter.format(orden.deliveryCost), fontWeight = FontWeight.Bold)
            }
        }
        HorizontalDivider()
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
            Text(stringResource(R.string.gerencia_detalle_total_facturado), fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
            Text(currencyFormatter.format(orden.totalAmount), fontWeight = FontWeight.ExtraBold, fontSize = 16.sp, color = MaterialTheme.colorScheme.primary)
        }
        orden.recommendations?.let {
            Spacer(Modifier.height(4.dp))
            Text(stringResource(R.string.gerencia_detalle_recomendaciones), fontWeight = FontWeight.Bold)
            Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (onVerHistorialMoto != null) {
            Spacer(Modifier.height(8.dp))
            OutlinedButton(
                onClick = onVerHistorialMoto,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.History, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.recepcion_btn_ver_historial))
            }
        }
    }
}

@Preview(
    name = "Gerencia - Modo Oscuro",
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES
)
@Composable
fun PantallaGerenciaPreview() {
    val clienteEjemplo = ClientEntity(
        id = "c1",
        name = "Juan Carlos Pérez",
        phone = "4451234567"
    )
    val motoEjemplo = MotorcycleEntity(
        id = "m1",
        clientId = "c1",
        brand = "Italika",
        model = "FT150",
        color = "Rojo",
        photoUrl = "",
        plate = "ABC-12"
    )
    val ordenEjemplo = WorkOrderEntity(
        id = "o1",
        folio = "ORD-001",
        clientId = "c1",
        motorcycleId = "m1",
        receivedByUserId = "u1",
        status = OrderStatus.ENTREGADA.name,
        serviceType = ServiceType.SERVICIO_GENERAL.name,
        reportedFailure = "Mantenimiento preventivo",
        deliveryType = DeliveryType.TALLER.name,
        totalLaborCost = 350.0,
        totalPartsCost = 450.0,
        totalAmount = 800.0
    )

    val estadoEjemplo = GerenciaUiState(
        periodoSeleccionado = PeriodoFiltro.ESTE_MES,
        excluirRefacciones = true,
        ingresosTotales = 7850.0,
        totalRefaccionesCosto = 3450.0,
        motosAtendidas = 8,
        ticketPromedio = 981.25,
        distribucionServicios = listOf(
            DistribucionServicio(ServiceType.SERVICIO_GENERAL, "Servicio General / Afinación", 4, 0.5f),
            DistribucionServicio(ServiceType.FRENOS, "Sistema de Frenos", 2, 0.25f),
            DistribucionServicio(ServiceType.REPARACION, "Reparación General", 1, 0.125f),
            DistribucionServicio(ServiceType.AJUSTE_MOTOR, "Ajuste de Motor", 1, 0.125f),
            DistribucionServicio(ServiceType.OTRO, "Otros Servicios", 0, 0f)
        ),
        ordenesFiltradas = listOf(
            WorkOrderWithDetails(
                order = ordenEjemplo,
                client = clienteEjemplo,
                motorcycle = motoEjemplo,
                workItems = emptyList(),
                spareParts = emptyList()
            )
        )
    )

    MotoGestTheme {
        PantallaGerencia(
            estadoUi = estadoEjemplo,
            onPeriodoSeleccionado = {},
            onExcluirRefaccionesToggle = {},
            onBuscarCambio = {},
            onRangoPersonalizadoSeleccionado = { _, _ -> },
            onCerrarDialogoFecha = {},
            onReintentar = {}
        )
    }
}
