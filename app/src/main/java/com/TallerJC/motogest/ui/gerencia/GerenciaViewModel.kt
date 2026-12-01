package com.TallerJC.motogest.ui.gerencia

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.TallerJC.motogest.R
import com.TallerJC.motogest.data.local.entity.UserEntity
import com.TallerJC.motogest.data.local.model.WorkOrderWithDetails
import com.TallerJC.motogest.data.repository.GerenciaRepository
import com.TallerJC.motogest.domain.model.enums.OrderStatus
import com.TallerJC.motogest.domain.model.enums.ServiceType
import com.TallerJC.motogest.domain.model.enums.UserRole
import com.TallerJC.motogest.ui.util.UiText
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.util.UUID

class GerenciaViewModel(
    private val repository: GerenciaRepository,
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default
) : ViewModel() {

    private val _estadoUi = MutableStateFlow(GerenciaUiState(isLoading = true))
    val estadoUi: StateFlow<GerenciaUiState> = _estadoUi.asStateFlow()

    private var todasLasOrdenesEntregadas: List<WorkOrderWithDetails> = emptyList()
    private var todasLasOrdenesSistema: List<WorkOrderWithDetails> = emptyList()
    private var todosLosEmpleados: List<UserEntity> = emptyList()

    init {
        cargarDatos()
    }

    fun cargarDatos() {
        viewModelScope.launch(dispatcher) {
            _estadoUi.update { it.copy(isLoading = true, error = null) }

            // Observamos todas las órdenes entregadas (para finanzas)
            launch {
                repository.obtenerOrdenesEntregadas()
                    .catch { ex ->
                        _estadoUi.update {
                            it.copy(
                                isLoading = false,
                                error = UiText.StringResource(
                                    R.string.gerencia_error_consultar,
                                    ex.message.orEmpty()
                                )
                            )
                        }
                    }
                    .collect { ordenes ->
                        todasLasOrdenesEntregadas = ordenes
                        recalcularMetricasYFiltros()
                    }
            }

            // Observamos todo el sistema (para historial de unidades y directorio)
            launch {
                repository.obtenerTodasLasOrdenes()
                    .catch { /* error ignorado */ }
                    .collect { todas ->
                        todasLasOrdenesSistema = todas
                        _estadoUi.update { actual ->
                            actual.copy(todasLasOrdenes = todas)
                        }
                        aplicarFiltroDirectorio()
                    }
            }

            launch {
                repository.obtenerEmpleados()
                    .catch { /* error ignorado */ }
                    .collect { listaEmpleados ->
                        todosLosEmpleados = listaEmpleados
                        _estadoUi.update { actual ->
                            actual.copy(empleados = listaEmpleados)
                        }
                        aplicarFiltroEmpleados()
                    }
            }
        }
    }

    fun cambiarPestana(indice: Int) {
        _estadoUi.update { it.copy(pestanaSeleccionada = indice) }
    }

    fun cambiarPeriodo(nuevoPeriodo: PeriodoFiltro) {
        if (nuevoPeriodo == PeriodoFiltro.PERSONALIZADO) {
            _estadoUi.update {
                it.copy(
                    periodoSeleccionado = nuevoPeriodo,
                    mostrarDialogoFecha = true
                )
            }
        } else {
            _estadoUi.update { it.copy(periodoSeleccionado = nuevoPeriodo) }
            recalcularMetricasYFiltros()
        }
    }

    fun establecerRangoPersonalizado(inicioMs: Long, finMs: Long) {
        _estadoUi.update {
            it.copy(
                periodoSeleccionado = PeriodoFiltro.PERSONALIZADO,
                fechaInicioPersonalizada = inicioMs,
                fechaFinPersonalizada = finMs,
                mostrarDialogoFecha = false
            )
        }
        recalcularMetricasYFiltros()
    }

    fun cerrarDialogoFecha() {
        _estadoUi.update { it.copy(mostrarDialogoFecha = false) }
    }

    fun toggleExcluirRefacciones() {
        _estadoUi.update { it.copy(excluirRefacciones = !it.excluirRefacciones) }
        recalcularMetricasYFiltros()
    }

    fun actualizarBusqueda(texto: String) {
        _estadoUi.update { it.copy(textoBusqueda = texto) }
        aplicarFiltroBusqueda()
    }

    fun actualizarBusquedaDirectorio(texto: String) {
        _estadoUi.update { it.copy(textoBusquedaDirectorio = texto) }
        aplicarFiltroDirectorio()
    }

    fun abrirDetalleOrden(orden: WorkOrderWithDetails) {
        _estadoUi.update {
            it.copy(
                ordenSeleccionadaDetalle = orden,
                mostrarModalDetalleOrden = true
            )
        }
    }

    fun cerrarDetalleOrden() {
        _estadoUi.update {
            it.copy(
                ordenSeleccionadaDetalle = null,
                mostrarModalDetalleOrden = false
            )
        }
    }

    fun verHistorialMoto(motoId: String) {
        viewModelScope.launch(dispatcher) {
            repository.obtenerHistorialMoto(motoId)
                .catch { /* error ignorado */ }
                .collect { historial ->
                    _estadoUi.update {
                        it.copy(
                            historialMotoSeleccionada = historial,
                            mostrarModalHistorialMoto = true
                        )
                    }
                }
        }
    }

    fun cerrarModalHistorialMoto() {
        _estadoUi.update { it.copy(mostrarModalHistorialMoto = false) }
    }

    // --- GESTIÓN DE PERSONAL Y ROLES ---

    fun actualizarBusquedaEmpleados(texto: String) {
        _estadoUi.update { it.copy(textoBusquedaEmpleados = texto) }
        aplicarFiltroEmpleados()
    }

    fun cambiarFiltroRolEmpleado(rol: UserRole?) {
        _estadoUi.update { it.copy(filtroRolEmpleado = rol) }
        aplicarFiltroEmpleados()
    }

    fun abrirDialogoNuevoEmpleado() {
        _estadoUi.update {
            it.copy(
                mostrarDialogoEmpleado = true,
                empleadoEnEdicion = null,
                formEmpleadoNombre = "",
                formEmpleadoCorreo = "",
                formEmpleadoContrasena = "",
                formEmpleadoRoles = setOf(UserRole.MECANICO),
                formEmpleadoActivo = true,
                errorFormularioEmpleado = null,
                mensajePersonal = null
            )
        }
    }

    fun abrirDialogoEditarEmpleado(empleado: UserEntity) {
        _estadoUi.update {
            it.copy(
                mostrarDialogoEmpleado = true,
                empleadoEnEdicion = empleado,
                formEmpleadoNombre = empleado.fullName,
                formEmpleadoCorreo = empleado.email,
                formEmpleadoContrasena = "",
                formEmpleadoRoles = parseRoles(empleado.roles),
                formEmpleadoActivo = empleado.isActive,
                errorFormularioEmpleado = null,
                mensajePersonal = null
            )
        }
    }

    fun cerrarDialogoEmpleado() {
        _estadoUi.update {
            it.copy(
                mostrarDialogoEmpleado = false,
                empleadoEnEdicion = null,
                formEmpleadoContrasena = "",
                errorFormularioEmpleado = null
            )
        }
    }

    fun actualizarFormEmpleadoNombre(nombre: String) {
        _estadoUi.update { it.copy(formEmpleadoNombre = nombre, errorFormularioEmpleado = null) }
    }

    fun actualizarFormEmpleadoCorreo(correo: String) {
        _estadoUi.update { it.copy(formEmpleadoCorreo = correo, errorFormularioEmpleado = null) }
    }

    fun actualizarFormEmpleadoContrasena(contrasena: String) {
        _estadoUi.update { it.copy(formEmpleadoContrasena = contrasena, errorFormularioEmpleado = null) }
    }

    fun toggleFormEmpleadoRol(rol: UserRole) {
        _estadoUi.update { actual ->
            actual.copy(
                formEmpleadoRoles = alternarRolEnConjunto(actual.formEmpleadoRoles, rol),
                errorFormularioEmpleado = null
            )
        }
    }

    fun actualizarFormEmpleadoActivo(activo: Boolean) {
        _estadoUi.update { it.copy(formEmpleadoActivo = activo) }
    }

    fun guardarEmpleadoFormulario() {
        val estado = _estadoUi.value
        val nombre = estado.formEmpleadoNombre.trim()
        val correo = estado.formEmpleadoCorreo.trim()
        val contrasena = estado.formEmpleadoContrasena.trim()
        val esAdminPrincipal = estado.empleadoEnEdicion?.email.equals(ADMIN_EMAIL, ignoreCase = true)
        val roles = estado.formEmpleadoRoles

        val errorValidacion = when {
            nombre.isBlank() -> UiText.StringResource(R.string.gerencia_personal_error_nombre)
            correo.isBlank() -> UiText.StringResource(R.string.gerencia_personal_error_correo_vacio)
            !EMAIL_REGEX.matches(correo) -> UiText.StringResource(R.string.gerencia_personal_error_correo_invalido)
            todosLosEmpleados.any {
                it.id != estado.empleadoEnEdicion?.id && it.email.equals(correo, ignoreCase = true)
            } -> UiText.StringResource(R.string.gerencia_personal_error_correo_duplicado)
            estado.empleadoEnEdicion == null && contrasena.length < 4 ->
                UiText.StringResource(R.string.gerencia_personal_error_contrasena_corta)
            estado.empleadoEnEdicion != null && contrasena.isNotEmpty() && contrasena.length < 4 ->
                UiText.StringResource(R.string.gerencia_personal_error_contrasena_corta)
            roles.isEmpty() -> UiText.StringResource(R.string.gerencia_personal_error_rol_requerido)
            else -> null
        }

        if (errorValidacion != null) {
            _estadoUi.update { it.copy(errorFormularioEmpleado = errorValidacion) }
            return
        }

        val rolesFinales = if (esAdminPrincipal) {
            UserRole.entries.map { it.name }
        } else {
            serializeRoles(roles)
        }
        val activoFinal = if (esAdminPrincipal) true else estado.formEmpleadoActivo

        val empleadoGuardar = if (estado.empleadoEnEdicion != null) {
            estado.empleadoEnEdicion.copy(
                fullName = nombre,
                email = if (esAdminPrincipal) ADMIN_EMAIL else correo,
                roles = rolesFinales,
                isActive = activoFinal
            )
        } else {
            UserEntity(
                id = UUID.randomUUID().toString(),
                fullName = nombre,
                email = correo,
                roles = rolesFinales,
                isActive = activoFinal
            )
        }

        val esEdicion = estado.empleadoEnEdicion != null
        viewModelScope.launch(dispatcher) {
            try {
                repository.guardarEmpleado(empleadoGuardar, contrasena.ifBlank { null })
                _estadoUi.update {
                    it.copy(
                        mostrarDialogoEmpleado = false,
                        empleadoEnEdicion = null,
                        formEmpleadoContrasena = "",
                        errorFormularioEmpleado = null,
                        mensajePersonal = UiText.StringResource(
                            if (esEdicion) R.string.gerencia_personal_msg_actualizado
                            else R.string.gerencia_personal_msg_registrado,
                            empleadoGuardar.fullName
                        )
                    )
                }
            } catch (ex: Exception) {
                _estadoUi.update {
                    it.copy(
                        errorFormularioEmpleado = UiText.StringResource(
                            R.string.gerencia_personal_error_guardar,
                            ex.message.orEmpty()
                        )
                    )
                }
            }
        }
    }

    fun abrirGestionRoles(empleado: UserEntity) {
        _estadoUi.update {
            it.copy(
                empleadoGestionRoles = empleado,
                rolesTemporalesSeleccionados = parseRoles(empleado.roles),
                errorGestionRoles = null,
                mensajePersonal = null
            )
        }
    }

    fun cerrarGestionRoles() {
        _estadoUi.update {
            it.copy(
                empleadoGestionRoles = null,
                rolesTemporalesSeleccionados = emptySet(),
                errorGestionRoles = null
            )
        }
    }

    fun toggleRolTemporal(rol: UserRole) {
        _estadoUi.update { actual ->
            actual.copy(
                rolesTemporalesSeleccionados = alternarRolEnConjunto(actual.rolesTemporalesSeleccionados, rol),
                errorGestionRoles = null
            )
        }
    }

    private fun alternarRolEnConjunto(actuales: Set<UserRole>, rol: UserRole): Set<UserRole> {
        return if (rol in actuales) actuales - rol else actuales + rol
    }

    fun guardarRolesEmpleado() {
        val estado = _estadoUi.value
        val empleado = estado.empleadoGestionRoles ?: return
        val roles = estado.rolesTemporalesSeleccionados

        if (roles.isEmpty()) {
            _estadoUi.update {
                it.copy(errorGestionRoles = UiText.StringResource(R.string.gerencia_personal_error_rol_minimo))
            }
            return
        }

        val empleadoActualizado = empleado.copy(roles = serializeRoles(roles))

        viewModelScope.launch(dispatcher) {
            try {
                repository.guardarEmpleado(empleadoActualizado)
                _estadoUi.update {
                    it.copy(
                        empleadoGestionRoles = null,
                        rolesTemporalesSeleccionados = emptySet(),
                        errorGestionRoles = null,
                        mensajePersonal = UiText.StringResource(
                            R.string.gerencia_personal_msg_roles_actualizados,
                            empleado.fullName
                        )
                    )
                }
            } catch (ex: Exception) {
                _estadoUi.update {
                    it.copy(
                        errorGestionRoles = UiText.StringResource(
                            R.string.gerencia_personal_error_roles,
                            ex.message.orEmpty()
                        )
                    )
                }
            }
        }
    }

    private fun parseRoles(roles: List<String>): Set<UserRole> {
        return roles.mapNotNull { nombre ->
            runCatching { UserRole.valueOf(nombre) }.getOrNull()
        }.toSet()
    }

    private fun serializeRoles(roles: Set<UserRole>): List<String> {
        return UserRole.entries.filter { it in roles }.map { it.name }
    }

    fun toggleEstadoActivoEmpleado(empleado: UserEntity) {
        if (empleado.email.equals(ADMIN_EMAIL, ignoreCase = true)) {
            _estadoUi.update {
                it.copy(mensajePersonal = UiText.StringResource(R.string.gerencia_personal_msg_admin_no_desactivar))
            }
            return
        }
        val actualizado = empleado.copy(isActive = !empleado.isActive)
        viewModelScope.launch(dispatcher) {
            try {
                repository.guardarEmpleado(actualizado)
                _estadoUi.update {
                    it.copy(
                        mensajePersonal = UiText.StringResource(
                            if (actualizado.isActive) R.string.gerencia_personal_msg_activado
                            else R.string.gerencia_personal_msg_desactivado,
                            actualizado.fullName
                        )
                    )
                }
            } catch (ex: Exception) {
                _estadoUi.update {
                    it.copy(
                        mensajePersonal = UiText.StringResource(
                            R.string.gerencia_personal_error_estado,
                            ex.message.orEmpty()
                        )
                    )
                }
            }
        }
    }

    fun solicitarEliminarEmpleado(empleado: UserEntity) {
        if (empleado.email.equals(ADMIN_EMAIL, ignoreCase = true)) {
            _estadoUi.update {
                it.copy(mensajePersonal = UiText.StringResource(R.string.gerencia_personal_msg_admin_no_eliminar))
            }
            return
        }
        _estadoUi.update { it.copy(empleadoAEliminar = empleado, mensajePersonal = null) }
    }

    fun cancelarEliminarEmpleado() {
        _estadoUi.update { it.copy(empleadoAEliminar = null) }
    }

    fun confirmarEliminarEmpleado() {
        val empleado = _estadoUi.value.empleadoAEliminar ?: return
        viewModelScope.launch(dispatcher) {
            try {
                repository.eliminarEmpleado(empleado.id)
                _estadoUi.update {
                    it.copy(
                        empleadoAEliminar = null,
                        mensajePersonal = UiText.StringResource(
                            R.string.gerencia_personal_msg_eliminado,
                            empleado.fullName
                        )
                    )
                }
            } catch (ex: Exception) {
                _estadoUi.update {
                    it.copy(
                        empleadoAEliminar = null,
                        mensajePersonal = UiText.StringResource(
                            R.string.gerencia_personal_error_eliminar,
                            ex.message.orEmpty()
                        )
                    )
                }
            }
        }
    }

    fun sincronizarEmpleadosNube() {
        if (_estadoUi.value.sincronizandoPersonal) return
        viewModelScope.launch(dispatcher) {
            _estadoUi.update { it.copy(sincronizandoPersonal = true) }
            val ok = try {
                repository.sincronizarEmpleados()
            } finally {
                _estadoUi.update { it.copy(sincronizandoPersonal = false) }
            }
            _estadoUi.update {
                it.copy(
                    mensajePersonal = UiText.StringResource(
                        if (ok) R.string.gerencia_personal_sync_ok
                        else R.string.gerencia_personal_sync_local
                    )
                )
            }
        }
    }

    fun limpiarMensajePersonal() {
        _estadoUi.update { it.copy(mensajePersonal = null) }
    }

    private fun aplicarFiltroEmpleados() {
        val estado = _estadoUi.value
        val query = estado.textoBusquedaEmpleados.trim()
        val filtroRol = estado.filtroRolEmpleado

        val filtrados = todosLosEmpleados.filter { empleado ->
            val coincideBusqueda = query.isEmpty() ||
                empleado.fullName.contains(query, ignoreCase = true) ||
                empleado.email.contains(query, ignoreCase = true)
            val coincideRol = filtroRol == null || filtroRol.name in empleado.roles
            coincideBusqueda && coincideRol
        }

        _estadoUi.update { it.copy(empleadosFiltrados = filtrados) }
    }

    private fun recalcularMetricasYFiltros() {
        val estadoActual = _estadoUi.value
        val (inicioMs, finMs) = obtenerRangoMilisegundos(
            periodo = estadoActual.periodoSeleccionado,
            inicioPersonalizado = estadoActual.fechaInicioPersonalizada,
            finPersonalizado = estadoActual.fechaFinPersonalizada
        )

        // Filtrar órdenes entregadas en el periodo
        val ordenesPeriodo = todasLasOrdenesEntregadas.filter { item ->
            val fechaOrden = item.order.deliveredAt ?: item.order.completedAt ?: item.order.createdAt
            val enRango = fechaOrden in inicioMs..finMs
            val esEntregada = item.order.status == OrderStatus.ENTREGADA.name
            enRango && esEntregada
        }

        // Cálculos Financieros
        var sumaIngresos = 0.0
        var sumaRefacciones = 0.0
        var sumaManoObra = 0.0

        for (item in ordenesPeriodo) {
            val totalParts = item.order.totalPartsCost
            val totalLabor = item.order.totalLaborCost
            val totalOrder = item.order.totalAmount

            sumaRefacciones += totalParts
            sumaManoObra += totalLabor

            if (estadoActual.excluirRefacciones) {
                val gananciaReal = maxOf(0.0, totalOrder - totalParts)
                sumaIngresos += gananciaReal
            } else {
                sumaIngresos += totalOrder
            }
        }

        val totalMotos = ordenesPeriodo.size
        val ticketPromedio = if (totalMotos > 0) sumaIngresos / totalMotos else 0.0

        // Distribución Operativa de Servicios (etiqueta localizada en UI vía EnumLocalization)
        val distribucion = ServiceType.values().map { tipo ->
            val cantidad = ordenesPeriodo.count { it.order.serviceType == tipo.name }
            val porcentaje = if (totalMotos > 0) cantidad.toFloat() / totalMotos.toFloat() else 0f
            DistribucionServicio(
                tipo = tipo,
                cantidad = cantidad,
                porcentaje = porcentaje
            )
        }

        _estadoUi.update {
            it.copy(
                isLoading = false,
                ingresosTotales = sumaIngresos,
                totalRefaccionesCosto = sumaRefacciones,
                totalManoObraCosto = sumaManoObra,
                motosAtendidas = totalMotos,
                ticketPromedio = ticketPromedio,
                distribucionServicios = distribucion,
                ordenesHistorial = ordenesPeriodo
            )
        }

        aplicarFiltroBusqueda()
    }

    private fun aplicarFiltroBusqueda() {
        val query = _estadoUi.value.textoBusqueda.trim()
        val historial = _estadoUi.value.ordenesHistorial

        val filtradas = if (query.isEmpty()) {
            historial
        } else {
            historial.filter { item ->
                item.client.name.contains(query, ignoreCase = true) ||
                        item.motorcycle.model.contains(query, ignoreCase = true) ||
                        item.motorcycle.brand.contains(query, ignoreCase = true) ||
                        item.motorcycle.plate?.contains(query, ignoreCase = true) == true ||
                        item.order.folio.contains(query, ignoreCase = true)
            }
        }

        _estadoUi.update { it.copy(ordenesFiltradas = filtradas) }
    }

    private fun aplicarFiltroDirectorio() {
        val query = _estadoUi.value.textoBusquedaDirectorio.trim()
        val todas = todasLasOrdenesSistema

        val filtradas = if (query.isEmpty()) {
            todas
        } else {
            todas.filter { item ->
                item.client.name.contains(query, ignoreCase = true) ||
                        item.client.phone.contains(query) ||
                        item.motorcycle.model.contains(query, ignoreCase = true) ||
                        item.motorcycle.brand.contains(query, ignoreCase = true) ||
                        item.motorcycle.plate?.contains(query, ignoreCase = true) == true ||
                        item.motorcycle.vin?.contains(query, ignoreCase = true) == true
            }
        }

        _estadoUi.update { it.copy(ordenesDirectorioFiltradas = filtradas) }
    }

    private fun obtenerRangoMilisegundos(
        periodo: PeriodoFiltro,
        inicioPersonalizado: Long?,
        finPersonalizado: Long?
    ): Pair<Long, Long> {
        val zone = ZoneId.systemDefault()
        val hoy = LocalDate.now(zone)

        return when (periodo) {
            PeriodoFiltro.HOY -> {
                val inicio = hoy.atStartOfDay(zone).toInstant().toEpochMilli()
                val fin = hoy.atTime(LocalTime.MAX).atZone(zone).toInstant().toEpochMilli()
                inicio to fin
            }
            PeriodoFiltro.ESTA_SEMANA -> {
                val haceSieteDias = hoy.minusDays(6)
                val inicio = haceSieteDias.atStartOfDay(zone).toInstant().toEpochMilli()
                val fin = hoy.atTime(LocalTime.MAX).atZone(zone).toInstant().toEpochMilli()
                inicio to fin
            }
            PeriodoFiltro.ESTE_MES -> {
                val primerDia = hoy.withDayOfMonth(1)
                val ultimoDia = hoy.withDayOfMonth(hoy.lengthOfMonth())
                val inicio = primerDia.atStartOfDay(zone).toInstant().toEpochMilli()
                val fin = ultimoDia.atTime(LocalTime.MAX).atZone(zone).toInstant().toEpochMilli()
                inicio to fin
            }
            PeriodoFiltro.PERSONALIZADO -> {
                val inicio = inicioPersonalizado
                    ?: hoy.minusDays(30).atStartOfDay(zone).toInstant().toEpochMilli()
                val fin = finPersonalizado
                    ?: hoy.atTime(LocalTime.MAX).atZone(zone).toInstant().toEpochMilli()
                inicio to fin
            }
        }
    }

    companion object {
        private const val ADMIN_EMAIL = "admin@gmail.com"
        private val EMAIL_REGEX = Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")

        fun provideFactory(
            repository: GerenciaRepository,
            dispatcher: CoroutineDispatcher = Dispatchers.Default
        ): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return GerenciaViewModel(repository, dispatcher) as T
                }
            }
    }
}
