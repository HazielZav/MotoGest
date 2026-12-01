package com.TallerJC.motogest.ui.recepcion

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.TallerJC.motogest.R
import com.TallerJC.motogest.data.local.entity.ClientEntity
import com.TallerJC.motogest.data.local.entity.MediaEntity
import com.TallerJC.motogest.data.local.entity.MotorcycleEntity
import com.TallerJC.motogest.data.local.entity.WorkOrderEntity
import com.TallerJC.motogest.data.local.model.WorkOrderWithDetails
import com.TallerJC.motogest.data.local.storage.LocalImageStorage
import com.TallerJC.motogest.data.local.storage.StoredImageFile
import com.TallerJC.motogest.data.repository.AuthRepository
import com.TallerJC.motogest.data.repository.MediaRepository
import com.TallerJC.motogest.data.repository.OperacionesRepository
import com.TallerJC.motogest.data.sync.SyncState
import com.TallerJC.motogest.domain.model.enums.DeliveryType
import com.TallerJC.motogest.domain.model.enums.MediaSyncStatus
import com.TallerJC.motogest.domain.model.enums.MediaTag
import com.TallerJC.motogest.domain.model.enums.OrderStatus
import com.TallerJC.motogest.domain.model.enums.ServiceType
import com.TallerJC.motogest.ui.util.SpeechRecognizerHelper
import com.TallerJC.motogest.ui.util.UiText
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

class RecepcionViewModel(
    private val repository: OperacionesRepository,
    private val dispatcher: CoroutineDispatcher = Dispatchers.Main,
    private val mediaRepository: MediaRepository? = null,
    private val imageStorage: LocalImageStorage? = null,
    private val authRepository: AuthRepository? = null
) : ViewModel() {

    private val _estadoUi = MutableStateFlow(RecepcionUiState())
    val estadoUi: StateFlow<RecepcionUiState> = _estadoUi.asStateFlow()

    init {
        observarOrdenesListasParaEntrega()
        observarClientesRegistrados()
        observarEstadoSincronizacion()
    }

    private fun observarEstadoSincronizacion() {
        viewModelScope.launch(dispatcher) {
            repository.estadoSincronizacion
                .catch { /* ignorar */ }
                .collect { estadoSync ->
                    _estadoUi.update { actual ->
                        actual.copy(
                            estadoSincronizacion = estadoSync,
                            sincronizandoNube = actual.sincronizandoManual || estadoSync == SyncState.SYNCING
                        )
                    }
                }
        }
    }

    private fun observarOrdenesListasParaEntrega() {
        viewModelScope.launch(dispatcher) {
            repository.obtenerTodasLasOrdenes()
                .catch { ex ->
                    _estadoUi.update {
                        it.copy(
                            mensajeError = UiText.StringResource(
                                R.string.recepcion_error_sync_ordenes,
                                ex.message.orEmpty()
                            )
                        )
                    }
                }
                .collect { todasLasOrdenes ->
                    val listas = todasLasOrdenes.filter { it.order.status == OrderStatus.LISTA_ENTREGA.name }
                    _estadoUi.update { actual ->
                        actual.copy(ordenesListasParaEntrega = listas)
                    }
                    aplicarFiltrosEntrega()
                }
        }
    }

    private fun observarClientesRegistrados() {
        viewModelScope.launch(dispatcher) {
            repository.obtenerClientes()
                .catch { /* ignorar o registrar */ }
                .collect { listaClientes ->
                    _estadoUi.update { actual ->
                        actual.copy(clientesRegistrados = listaClientes)
                    }
                }
        }
    }

    // --- NAVEGACIÓN ENTRE PESTAÑAS ---
    fun cambiarPestana(indice: Int) {
        _estadoUi.update { it.copy(pestanaSeleccionada = indice, mensajeError = null) }
    }

    // --- GESTIÓN DE CLIENTES (BÚSQUEDA / SELECCIÓN / ALTA) ---

    fun actualizarBusquedaCliente(query: String) {
        _estadoUi.update { actual ->
            val queryLimpia = query.trim()
            val sugerencias = if (actual.clienteSeleccionado == null && queryLimpia.isNotEmpty()) {
                actual.clientesRegistrados.filter {
                    it.name.contains(queryLimpia, ignoreCase = true) ||
                    it.phone.contains(queryLimpia)
                }.take(6)
            } else {
                emptyList()
            }
            actual.copy(
                textoBusquedaCliente = query,
                nombreCliente = query,
                mensajeError = null,
                clientesSugeridos = sugerencias,
                mostrarSugerenciasClientes = sugerencias.isNotEmpty()
            )
        }
    }

    fun actualizarNombreCliente(nuevoNombre: String) {
        actualizarBusquedaCliente(nuevoNombre)
    }

    fun actualizarTelefonoCliente(nuevoTelefono: String) {
        _estadoUi.update { actual ->
            val sugerencias = if (actual.clienteSeleccionado == null && nuevoTelefono.trim().length >= 3) {
                actual.clientesRegistrados.filter {
                    it.phone.contains(nuevoTelefono)
                }.take(5)
            } else {
                emptyList()
            }
            actual.copy(
                telefonoCliente = nuevoTelefono,
                mensajeError = null,
                clientesSugeridos = sugerencias,
                mostrarSugerenciasClientes = sugerencias.isNotEmpty()
            )
        }
    }

    fun actualizarDireccionCliente(valor: String) = _estadoUi.update { it.copy(direccionCliente = valor) }

    fun abrirDialogoNuevoCliente() {
        _estadoUi.update {
            it.copy(
                mostrarDialogoNuevoCliente = true,
                nuevoClienteNombre = it.textoBusquedaCliente.ifBlank { "" },
                nuevoClienteTelefono = "",
                nuevoClienteDireccion = "",
                errorNuevoCliente = null
            )
        }
    }

    fun cerrarDialogoNuevoCliente() {
        _estadoUi.update { it.copy(mostrarDialogoNuevoCliente = false, errorNuevoCliente = null) }
    }

    fun actualizarNuevoClienteNombre(valor: String) = _estadoUi.update { it.copy(nuevoClienteNombre = valor, errorNuevoCliente = null) }
    fun actualizarNuevoClienteTelefono(valor: String) = _estadoUi.update { it.copy(nuevoClienteTelefono = valor.filter { c -> c.isDigit() }.take(10), errorNuevoCliente = null) }
    fun actualizarNuevoClienteDireccion(valor: String) = _estadoUi.update { it.copy(nuevoClienteDireccion = valor) }

    fun guardarYSeleccionarNuevoCliente() {
        val actual = _estadoUi.value
        val nombre = actual.nuevoClienteNombre.trim()
        val telefono = actual.nuevoClienteTelefono.trim()
        val direccion = actual.nuevoClienteDireccion.trim().ifBlank { null }

        if (nombre.isBlank()) {
            _estadoUi.update { it.copy(errorNuevoCliente = UiText.StringResource(R.string.recepcion_error_nombre_obligatorio)) }
            return
        }
        if (telefono.length < 10) {
            _estadoUi.update { it.copy(errorNuevoCliente = UiText.StringResource(R.string.recepcion_error_telefono_digitos)) }
            return
        }

        viewModelScope.launch(dispatcher) {
            val nuevoCliente = ClientEntity(
                id = UUID.randomUUID().toString(),
                name = nombre,
                phone = telefono,
                address = direccion,
                defaultDeliveryCost = 0.0,
                createdAt = System.currentTimeMillis(),
                isSynced = false
            )
            repository.registrarCliente(nuevoCliente)
            seleccionarCliente(nuevoCliente)
            _estadoUi.update {
                it.copy(
                    mostrarDialogoNuevoCliente = false,
                    errorNuevoCliente = null,
                    textoBusquedaCliente = "",
                    mostrarSugerenciasClientes = false
                )
            }
        }
    }

    fun seleccionarCliente(cliente: ClientEntity) {
        _estadoUi.update { actual ->
            actual.copy(
                clienteSeleccionado = cliente,
                nombreCliente = cliente.name,
                telefonoCliente = cliente.phone,
                direccionCliente = cliente.address ?: "",
                mostrarSugerenciasClientes = false,
                textoBusquedaCliente = "",
                clientesSugeridos = emptyList(),
                motoSeleccionada = null,
                marcaMoto = "",
                modeloMoto = "",
                colorMoto = "",
                placaOpcional = "",
                anioOpcional = "",
                vinOpcional = ""
            )
        }
        // Cargamos las motocicletas asociadas a este cliente
        viewModelScope.launch(dispatcher) {
            repository.obtenerMotosDeCliente(cliente.id)
                .catch { /* error ignorado */ }
                .collect { motos ->
                    _estadoUi.update { actual ->
                        actual.copy(
                            motosClienteSeleccionado = motos,
                            motoSeleccionada = actual.motoSeleccionada?.let { mSel ->
                                motos.find { it.id == mSel.id }
                            }
                        )
                    }
                }
        }
    }

    fun deseleccionarCliente() {
        _estadoUi.update { actual ->
            actual.copy(
                clienteSeleccionado = null,
                nombreCliente = "",
                telefonoCliente = "",
                direccionCliente = "",
                motosClienteSeleccionado = emptyList(),
                motoSeleccionada = null,
                marcaMoto = "",
                modeloMoto = "",
                colorMoto = "",
                placaOpcional = "",
                anioOpcional = "",
                vinOpcional = "",
                mostrarSugerenciasClientes = false,
                textoBusquedaCliente = ""
            )
        }
    }

    // --- GESTIÓN DE MOTOCICLETAS (SELECCIÓN / ALTA / EDICIÓN VÍA MODAL) ---

    fun abrirDialogoNuevaMoto() {
        _estadoUi.update {
            it.copy(
                mostrarDialogoNuevaMoto = true,
                motoEnEdicion = null,
                nuevaMotoMarca = "",
                nuevaMotoModelo = "",
                nuevaMotoColor = "",
                nuevaMotoPlaca = "",
                nuevaMotoAnio = "",
                nuevaMotoVin = "",
                nuevaMotoFotoUri = "",
                nuevaMotoFoto = null,
                errorNuevaMoto = null
            )
        }
    }

    fun abrirDialogoEditarMoto(moto: MotorcycleEntity) {
        val fotoActualValida = moto.photoUrl.takeIf { it.isNotBlank() && !it.startsWith("local://") }.orEmpty()
        _estadoUi.update {
            it.copy(
                mostrarDialogoNuevaMoto = true,
                motoEnEdicion = moto,
                nuevaMotoMarca = moto.brand,
                nuevaMotoModelo = moto.model,
                nuevaMotoColor = moto.color,
                nuevaMotoPlaca = moto.plate ?: "",
                nuevaMotoAnio = moto.year?.toString() ?: "",
                nuevaMotoVin = moto.vin ?: "",
                nuevaMotoFotoUri = fotoActualValida,
                nuevaMotoFoto = null,
                errorNuevaMoto = null
            )
        }
    }

    fun cerrarDialogoNuevaMoto() {
        val fotoPendiente = _estadoUi.value.nuevaMotoFoto
        if (fotoPendiente != null) {
            imageStorage?.deleteLocalFile(fotoPendiente.localPath)
        }
        _estadoUi.update {
            it.copy(
                mostrarDialogoNuevaMoto = false,
                motoEnEdicion = null,
                nuevaMotoFoto = null,
                nuevaMotoFotoUri = "",
                errorNuevaMoto = null
            )
        }
    }

    fun actualizarNuevaMotoMarca(valor: String) = _estadoUi.update { it.copy(nuevaMotoMarca = valor, errorNuevaMoto = null) }
    fun actualizarNuevaMotoModelo(valor: String) = _estadoUi.update { it.copy(nuevaMotoModelo = valor, errorNuevaMoto = null) }
    fun actualizarNuevaMotoColor(valor: String) = _estadoUi.update { it.copy(nuevaMotoColor = valor, errorNuevaMoto = null) }
    fun actualizarNuevaMotoPlaca(valor: String) = _estadoUi.update { it.copy(nuevaMotoPlaca = valor) }
    fun actualizarNuevaMotoAnio(valor: String) = _estadoUi.update { it.copy(nuevaMotoAnio = valor.filter { c -> c.isDigit() }.take(4)) }
    fun actualizarNuevaMotoVin(valor: String) = _estadoUi.update { it.copy(nuevaMotoVin = valor) }
    fun actualizarNuevaMotoFoto(fotoUri: String) = _estadoUi.update { it.copy(nuevaMotoFotoUri = fotoUri) }

    fun guardarYSeleccionarNuevaMoto() {
        val actual = _estadoUi.value
        val cliente = actual.clienteSeleccionado
        if (cliente == null) {
            _estadoUi.update { it.copy(errorNuevaMoto = UiText.StringResource(R.string.recepcion_error_seleccionar_cliente)) }
            return
        }
        val marca = actual.nuevaMotoMarca.trim()
        val modelo = actual.nuevaMotoModelo.trim()
        val color = actual.nuevaMotoColor.trim()

        if (marca.isBlank() || modelo.isBlank() || color.isBlank()) {
            _estadoUi.update { it.copy(errorNuevaMoto = UiText.StringResource(R.string.recepcion_error_moto_campos_obligatorios)) }
            return
        }

        viewModelScope.launch(dispatcher) {
            val motoEditando = actual.motoEnEdicion
            val fotoMoto = actual.nuevaMotoFoto
            val photoUrlFinal = fotoMoto?.localUri ?: actual.nuevaMotoFotoUri
            val ahora = System.currentTimeMillis()

            val motoGuardada = if (motoEditando != null) {
                val actualizada = motoEditando.copy(
                    brand = marca,
                    model = modelo,
                    color = color,
                    photoUrl = photoUrlFinal,
                    plate = actual.nuevaMotoPlaca.trim().ifBlank { null },
                    year = actual.nuevaMotoAnio.toIntOrNull(),
                    vin = actual.nuevaMotoVin.trim().ifBlank { null },
                    isSynced = false
                )
                repository.actualizarMoto(actualizada)

                val seEliminoOReemplazoFoto = fotoMoto != null ||
                    (actual.nuevaMotoFotoUri.isBlank() && motoEditando.photoUrl.isNotBlank())
                if (seEliminoOReemplazoFoto) {
                    mediaRepository?.deleteMotorcycleProfileImages(actualizada.id)
                }
                if (fotoMoto != null) {
                    mediaRepository?.saveImageMetadata(
                        MediaEntity(
                            orderId = null,
                            motorcycleId = actualizada.id,
                            localUri = fotoMoto.localUri,
                            localPath = fotoMoto.localPath,
                            fileName = fotoMoto.fileName,
                            mimeType = fotoMoto.mimeType,
                            fileSizeBytes = fotoMoto.fileSizeBytes,
                            mediaType = "IMAGE",
                            tag = MediaTag.MOTO_PROFILE.name,
                            syncStatus = MediaSyncStatus.PENDING.name,
                            remoteUrl = null,
                            createdAt = ahora,
                            updatedAt = ahora
                        )
                    )
                }
                actualizada
            } else {
                val nuevaMoto = MotorcycleEntity(
                    id = UUID.randomUUID().toString(),
                    clientId = cliente.id,
                    brand = marca,
                    model = modelo,
                    color = color,
                    photoUrl = photoUrlFinal,
                    plate = actual.nuevaMotoPlaca.trim().ifBlank { null },
                    year = actual.nuevaMotoAnio.toIntOrNull(),
                    vin = actual.nuevaMotoVin.trim().ifBlank { null },
                    createdAt = ahora,
                    isSynced = false
                )
                repository.registrarMoto(nuevaMoto)
                if (fotoMoto != null) {
                    mediaRepository?.saveImageMetadata(
                        MediaEntity(
                            orderId = null,
                            motorcycleId = nuevaMoto.id,
                            localUri = fotoMoto.localUri,
                            localPath = fotoMoto.localPath,
                            fileName = fotoMoto.fileName,
                            mimeType = fotoMoto.mimeType,
                            fileSizeBytes = fotoMoto.fileSizeBytes,
                            mediaType = "IMAGE",
                            tag = MediaTag.MOTO_PROFILE.name,
                            syncStatus = MediaSyncStatus.PENDING.name,
                            remoteUrl = null,
                            createdAt = ahora,
                            updatedAt = ahora
                        )
                    )
                }
                nuevaMoto
            }

            seleccionarMoto(motoGuardada)
            _estadoUi.update {
                val motosActualizadas = if (motoEditando != null) {
                    it.motosClienteSeleccionado.map { m -> if (m.id == motoGuardada.id) motoGuardada else m }
                } else {
                    it.motosClienteSeleccionado
                }
                it.copy(
                    mostrarDialogoNuevaMoto = false,
                    motoEnEdicion = null,
                    nuevaMotoFoto = null,
                    nuevaMotoFotoUri = "",
                    errorNuevaMoto = null,
                    motosClienteSeleccionado = motosActualizadas
                )
            }
        }
    }

    fun seleccionarMoto(moto: MotorcycleEntity) {
        _estadoUi.update { actual ->
            actual.copy(
                motoSeleccionada = moto,
                marcaMoto = moto.brand,
                modeloMoto = moto.model,
                colorMoto = moto.color,
                placaOpcional = moto.plate ?: "",
                anioOpcional = moto.year?.toString() ?: "",
                vinOpcional = moto.vin ?: "",
                fotoMotoUri = moto.photoUrl
            )
        }
    }

    fun deseleccionarMoto() {
        _estadoUi.update { actual ->
            actual.copy(
                motoSeleccionada = null,
                marcaMoto = "",
                modeloMoto = "",
                colorMoto = "",
                placaOpcional = "",
                anioOpcional = "",
                vinOpcional = "",
                fotoMotoUri = ""
            )
        }
    }

    fun registrarNuevaMotoParaCliente() {
        abrirDialogoNuevaMoto()
    }

    fun verHistorialMoto(moto: MotorcycleEntity) {
        viewModelScope.launch(dispatcher) {
            repository.obtenerHistorialMoto(moto.id)
                .catch { /* error ignorado */ }
                .collect { ordenes ->
                    _estadoUi.update {
                        it.copy(
                            historialMotoSeleccionada = ordenes,
                            mostrarModalHistorial = true
                        )
                    }
                }
        }
    }

    fun cerrarModalHistorial() {
        _estadoUi.update { it.copy(mostrarModalHistorial = false) }
    }

    // --- FORMULARIO DE ORDEN DE SERVICIO ---
    fun actualizarMarcaMoto(valor: String) = _estadoUi.update { it.copy(marcaMoto = valor, mensajeError = null) }
    fun actualizarModeloMoto(valor: String) = _estadoUi.update { it.copy(modeloMoto = valor, mensajeError = null) }
    fun actualizarColorMoto(valor: String) = _estadoUi.update { it.copy(colorMoto = valor, mensajeError = null) }
    fun actualizarPlaca(valor: String) = _estadoUi.update { it.copy(placaOpcional = valor) }
    fun actualizarAnio(valor: String) = _estadoUi.update { it.copy(anioOpcional = valor.filter { c -> c.isDigit() }.take(4)) }
    fun actualizarVin(valor: String) = _estadoUi.update { it.copy(vinOpcional = valor) }
    fun actualizarFotoMoto(fotoUri: String) = _estadoUi.update { it.copy(fotoMotoUri = fotoUri) }

    fun seleccionarServicio(servicio: ServiceType) = _estadoUi.update { it.copy(servicioSeleccionado = servicio) }
    fun actualizarFallaReportada(valor: String) = _estadoUi.update { it.copy(fallaReportada = valor, mensajeError = null) }
    fun actualizarNotasDanos(valor: String) = _estadoUi.update { it.copy(notasDanosPrevios = valor) }

    // --- DICTADO POR VOZ NATIVO ---
    fun aplicarTextoDictado(campo: CampoDictado, textoTranscrito: String?) {
        val limpio = textoTranscrito?.trim().orEmpty()
        if (limpio.isEmpty()) return
        _estadoUi.update { actual ->
            when (campo) {
                CampoDictado.FALLA_REPORTADA -> actual.copy(
                    fallaReportada = SpeechRecognizerHelper.combineWithExistingText(actual.fallaReportada, limpio),
                    mensajeError = null,
                    mensajeDictado = null
                )
                CampoDictado.NOTAS_DANOS -> actual.copy(
                    notasDanosPrevios = SpeechRecognizerHelper.combineWithExistingText(actual.notasDanosPrevios, limpio),
                    mensajeDictado = null
                )
            }
        }
    }

    fun reportarErrorDictado(mensaje: UiText) = _estadoUi.update { it.copy(mensajeDictado = mensaje) }
    fun consumirMensajeDictado() = _estadoUi.update { it.copy(mensajeDictado = null) }

    fun cambiarModalidadEntrega(modalidad: DeliveryType) {
        _estadoUi.update { actual ->
            val requiereAlerta = modalidad == DeliveryType.DOMICILIO && actual.direccionCliente.isBlank()
            actual.copy(
                modalidadEntrega = modalidad,
                mostrarAlertaSinDomicilio = requiereAlerta
            )
        }
    }

    // --- GESTIÓN LOCAL DE IMÁGENES (CÁMARA NATIVA + PHOTO PICKER -> filesDir/images) ---

    fun prepararDestinoCamara(prefix: String): StoredImageFile? {
        return try {
            imageStorage?.createCameraImageDestination(prefix)
        } catch (_: Exception) {
            _estadoUi.update { it.copy(mensajeError = UiText.StringResource(R.string.recepcion_error_preparar_camara)) }
            null
        }
    }

    fun cancelarCapturaCamara(localPath: String?) {
        if (!localPath.isNullOrBlank()) {
            imageStorage?.deleteLocalFile(localPath)
        }
    }

    fun reportarErrorCamara(mensaje: UiText) {
        _estadoUi.update { it.copy(mensajeError = mensaje) }
    }

    fun confirmarFotoCamaraMoto(destino: StoredImageFile) {
        val finalizada = imageStorage?.finalizeCameraImage(destino) ?: destino
        establecerFotoNuevaMoto(finalizada)
    }

    fun procesarFotoGaleriaMoto(sourceUri: Uri) {
        val storage = imageStorage ?: return
        viewModelScope.launch(dispatcher) {
            _estadoUi.update { it.copy(procesandoImagen = true, errorNuevaMoto = null) }
            val copiada = storage.copyPickedImageToInternalStorage(sourceUri, prefix = "moto")
            _estadoUi.update { it.copy(procesandoImagen = false) }
            if (copiada != null) {
                establecerFotoNuevaMoto(copiada)
            } else {
                _estadoUi.update { it.copy(errorNuevaMoto = UiText.StringResource(R.string.recepcion_error_guardar_imagen)) }
            }
        }
    }

    private fun establecerFotoNuevaMoto(nuevaFoto: StoredImageFile) {
        val anterior = _estadoUi.value.nuevaMotoFoto
        if (anterior != null && anterior.localPath != nuevaFoto.localPath) {
            imageStorage?.deleteLocalFile(anterior.localPath)
        }
        _estadoUi.update {
            it.copy(
                nuevaMotoFoto = nuevaFoto,
                nuevaMotoFotoUri = nuevaFoto.localUri,
                errorNuevaMoto = null
            )
        }
    }

    fun quitarFotoNuevaMoto() {
        val anterior = _estadoUi.value.nuevaMotoFoto
        if (anterior != null) {
            imageStorage?.deleteLocalFile(anterior.localPath)
        }
        _estadoUi.update {
            it.copy(
                nuevaMotoFoto = null,
                nuevaMotoFotoUri = ""
            )
        }
    }

    fun confirmarFotoCamaraEvidencia(destino: StoredImageFile) {
        val finalizada = imageStorage?.finalizeCameraImage(destino) ?: destino
        agregarFotoEvidencia(finalizada)
    }

    fun procesarFotoGaleriaEvidencia(sourceUri: Uri) {
        val storage = imageStorage ?: return
        if (_estadoUi.value.fotosEvidenciaCapturadas.size >= MAX_FOTOS_EVIDENCIA) return
        viewModelScope.launch(dispatcher) {
            _estadoUi.update { it.copy(procesandoImagen = true, mensajeError = null) }
            val copiada = storage.copyPickedImageToInternalStorage(sourceUri, prefix = "evidencia")
            _estadoUi.update { it.copy(procesandoImagen = false) }
            if (copiada != null) {
                agregarFotoEvidencia(copiada)
            } else {
                _estadoUi.update { it.copy(mensajeError = UiText.StringResource(R.string.recepcion_error_copiar_galeria)) }
            }
        }
    }

    fun agregarFotoEvidencia(foto: StoredImageFile) {
        _estadoUi.update { actual ->
            if (actual.fotosEvidenciaCapturadas.size < MAX_FOTOS_EVIDENCIA) {
                val nuevaLista = actual.fotosEvidenciaCapturadas + foto
                actual.copy(
                    fotosEvidenciaCapturadas = nuevaLista,
                    fotosEvidencia = nuevaLista.map { it.localUri },
                    mensajeError = null
                )
            } else {
                imageStorage?.deleteLocalFile(foto.localPath)
                actual
            }
        }
    }

    fun eliminarFotoEvidencia(index: Int) {
        _estadoUi.update { actual ->
            if (index !in actual.fotosEvidenciaCapturadas.indices) return@update actual
            val eliminada = actual.fotosEvidenciaCapturadas[index]
            imageStorage?.deleteLocalFile(eliminada.localPath)
            val nuevaLista = actual.fotosEvidenciaCapturadas.filterIndexed { i, _ -> i != index }
            actual.copy(
                fotosEvidenciaCapturadas = nuevaLista,
                fotosEvidencia = nuevaLista.map { it.localUri }
            )
        }
    }

    fun descartarAlertaDomicilio() = _estadoUi.update { it.copy(mostrarAlertaSinDomicilio = false) }
    fun consumirMensajeExito() = _estadoUi.update { it.copy(ordenGuardadaConExito = false) }
    fun consumirMensajeNube() = _estadoUi.update { it.copy(mensajeNube = null) }

    fun sincronizarConNube() {
        viewModelScope.launch(dispatcher) {
            _estadoUi.update {
                it.copy(
                    sincronizandoManual = true,
                    sincronizandoNube = true,
                    mensajeNube = null
                )
            }
            val exito = try {
                repository.sincronizarConNube()
            } finally {
                _estadoUi.update {
                    it.copy(
                        sincronizandoManual = false,
                        sincronizandoNube = it.estadoSincronizacion == SyncState.SYNCING
                    )
                }
            }
            _estadoUi.update {
                it.copy(
                    mensajeNube = UiText.StringResource(
                        if (exito) R.string.recepcion_nube_exito else R.string.recepcion_nube_error
                    )
                )
            }
        }
    }

    fun guardarOrden() {
        val actual = _estadoUi.value

        // Validación de cliente
        val clienteEntity = if (actual.clienteSeleccionado != null) {
            val nuevoNombre = actual.nombreCliente.trim().ifBlank { actual.clienteSeleccionado.name }
            val nuevoTelefono = actual.telefonoCliente.trim().ifBlank { actual.clienteSeleccionado.phone }
            val nuevaDireccion = actual.direccionCliente.trim().ifBlank { actual.clienteSeleccionado.address }
            val huboCambios = nuevoNombre != actual.clienteSeleccionado.name ||
                nuevoTelefono != actual.clienteSeleccionado.phone ||
                nuevaDireccion != actual.clienteSeleccionado.address
            actual.clienteSeleccionado.copy(
                name = nuevoNombre,
                phone = nuevoTelefono,
                address = nuevaDireccion,
                isSynced = if (huboCambios) false else actual.clienteSeleccionado.isSynced
            )
        } else {
            if (actual.nombreCliente.isBlank() || actual.telefonoCliente.length < 10) {
                _estadoUi.update { it.copy(mensajeError = UiText.StringResource(R.string.recepcion_error_cliente_invalido)) }
                return
            }
            ClientEntity(
                id = UUID.randomUUID().toString(),
                name = actual.nombreCliente.trim(),
                phone = actual.telefonoCliente.trim(),
                address = actual.direccionCliente.trim().ifBlank { null },
                defaultDeliveryCost = 0.0,
                createdAt = System.currentTimeMillis(),
                isSynced = false
            )
        }

        // Validación de motocicleta
        val motoEntity = if (actual.motoSeleccionada != null) {
            val nuevaMarca = actual.marcaMoto.trim().ifBlank { actual.motoSeleccionada.brand }
            val nuevoModelo = actual.modeloMoto.trim().ifBlank { actual.motoSeleccionada.model }
            val nuevoColor = actual.colorMoto.trim().ifBlank { actual.motoSeleccionada.color }
            val nuevaPlaca = actual.placaOpcional.trim().ifBlank { actual.motoSeleccionada.plate }
            val nuevoAnio = actual.anioOpcional.toIntOrNull() ?: actual.motoSeleccionada.year
            val nuevoVin = actual.vinOpcional.trim().ifBlank { actual.motoSeleccionada.vin }
            val huboCambios = nuevaMarca != actual.motoSeleccionada.brand ||
                nuevoModelo != actual.motoSeleccionada.model ||
                nuevoColor != actual.motoSeleccionada.color ||
                actual.fotoMotoUri != actual.motoSeleccionada.photoUrl ||
                nuevaPlaca != actual.motoSeleccionada.plate ||
                nuevoAnio != actual.motoSeleccionada.year ||
                nuevoVin != actual.motoSeleccionada.vin
            actual.motoSeleccionada.copy(
                brand = nuevaMarca,
                model = nuevoModelo,
                color = nuevoColor,
                photoUrl = actual.fotoMotoUri,
                plate = nuevaPlaca,
                year = nuevoAnio,
                vin = nuevoVin,
                isSynced = if (huboCambios) false else actual.motoSeleccionada.isSynced
            )
        } else {
            if (actual.marcaMoto.isBlank() || actual.modeloMoto.isBlank() || actual.colorMoto.isBlank()) {
                _estadoUi.update { it.copy(mensajeError = UiText.StringResource(R.string.recepcion_error_moto_invalida)) }
                return
            }
            MotorcycleEntity(
                id = UUID.randomUUID().toString(),
                clientId = clienteEntity.id,
                brand = actual.marcaMoto.trim(),
                model = actual.modeloMoto.trim(),
                color = actual.colorMoto.trim(),
                photoUrl = actual.fotoMotoUri,
                plate = actual.placaOpcional.trim().ifBlank { null },
                year = actual.anioOpcional.toIntOrNull(),
                vin = actual.vinOpcional.trim().ifBlank { null },
                createdAt = System.currentTimeMillis(),
                isSynced = false
            )
        }

        if (actual.fallaReportada.isBlank()) {
            _estadoUi.update { it.copy(mensajeError = UiText.StringResource(R.string.recepcion_error_falla_obligatoria)) }
            return
        }

        val usuarioId = authRepository?.obtenerIdUsuarioActual()
        if (usuarioId.isNullOrBlank()) {
            _estadoUi.update { it.copy(mensajeError = UiText.StringResource(R.string.recepcion_error_sin_sesion)) }
            return
        }

        viewModelScope.launch(dispatcher) {
            val ahora = System.currentTimeMillis()
            val idOrden = UUID.randomUUID().toString()
            val ordenEntity = WorkOrderEntity(
                id = idOrden,
                folio = "ORD-${ahora.toString().takeLast(5)}",
                clientId = clienteEntity.id,
                motorcycleId = motoEntity.id,
                receivedByUserId = usuarioId,
                mechanicUserId = null,
                status = OrderStatus.RECIBIDA.name,
                serviceType = actual.servicioSeleccionado.name,
                reportedFailure = actual.fallaReportada.trim(),
                intakeDamageNotes = actual.notasDanosPrevios.trim().ifBlank { null },
                intakePhotos = actual.fotosEvidencia,
                deliveryType = actual.modalidadEntrega.name,
                deliveryCost = 0.0,
                totalLaborCost = 0.0,
                totalPartsCost = 0.0,
                totalAmount = 0.0,
                recommendations = null,
                createdAt = ahora,
                startedAt = null,
                completedAt = null,
                deliveredAt = null,
                updatedAt = ahora,
                isSynced = false
            )

            repository.registrarNuevaOrden(clienteEntity, motoEntity, ordenEntity)

            if (actual.fotosEvidenciaCapturadas.isNotEmpty()) {
                val mediaEntities = actual.fotosEvidenciaCapturadas.map { foto ->
                    MediaEntity(
                        orderId = ordenEntity.id,
                        motorcycleId = motoEntity.id,
                        localUri = foto.localUri,
                        localPath = foto.localPath,
                        fileName = foto.fileName,
                        mimeType = foto.mimeType,
                        fileSizeBytes = foto.fileSizeBytes,
                        mediaType = "IMAGE",
                        tag = MediaTag.INTAKE_EVIDENCE.name,
                        syncStatus = MediaSyncStatus.PENDING.name,
                        remoteUrl = null,
                        createdAt = ahora,
                        updatedAt = ahora
                    )
                }
                mediaRepository?.saveImagesMetadata(mediaEntities)
            }

            // Reiniciamos el formulario manteniendo listas
            _estadoUi.update {
                RecepcionUiState(
                    pestanaSeleccionada = it.pestanaSeleccionada,
                    ordenGuardadaConExito = true,
                    clientesRegistrados = it.clientesRegistrados,
                    ordenesListasParaEntrega = it.ordenesListasParaEntrega,
                    ordenesFiltradasEntrega = it.ordenesFiltradasEntrega,
                    estadoSincronizacion = it.estadoSincronizacion,
                    sincronizandoNube = it.sincronizandoNube,
                    sincronizandoManual = it.sincronizandoManual,
                    mensajeNube = it.mensajeNube
                )
            }
        }
    }

    // --- MÓDULO DE ENTREGA EN TALLER ---

    fun actualizarBusquedaEntrega(texto: String) {
        _estadoUi.update { it.copy(textoBusquedaEntrega = texto) }
        aplicarFiltrosEntrega()
    }

    fun cambiarFiltroModalidadEntrega(modalidad: DeliveryType?) {
        _estadoUi.update { it.copy(filtroModalidadEntrega = modalidad) }
        aplicarFiltrosEntrega()
    }

    fun solicitarEntregaEnTaller(ordenDetalle: WorkOrderWithDetails) {
        _estadoUi.update {
            it.copy(
                ordenAEntregar = ordenDetalle,
                mostrarDialogoConfirmarEntrega = true
            )
        }
    }

    fun descartarDialogoConfirmarEntrega() {
        _estadoUi.update {
            it.copy(
                ordenAEntregar = null,
                mostrarDialogoConfirmarEntrega = false
            )
        }
    }

    fun confirmarEntregaEnTaller() {
        val ordenDetalle = _estadoUi.value.ordenAEntregar ?: return
        viewModelScope.launch(dispatcher) {
            try {
                repository.marcarOrdenEntregada(
                    ordenActual = ordenDetalle.order,
                    clienteActual = ordenDetalle.client,
                    costoEnvioFinal = 0.0,
                    modalidadFinal = DeliveryType.TALLER
                )
                _estadoUi.update {
                    it.copy(
                        ordenAEntregar = null,
                        mostrarDialogoConfirmarEntrega = false,
                        mensajeEntregaExitosa = UiText.StringResource(
                            R.string.recepcion_entrega_exitosa,
                            ordenDetalle.order.folio
                        )
                    )
                }
            } catch (ex: Exception) {
                _estadoUi.update {
                    it.copy(
                        mensajeError = UiText.StringResource(
                            R.string.recepcion_error_registrar_entrega,
                            ex.message.orEmpty()
                        )
                    )
                }
            }
        }
    }

    fun consumirMensajeEntregaExitosa() {
        _estadoUi.update { it.copy(mensajeEntregaExitosa = null) }
    }

    private fun aplicarFiltrosEntrega() {
        val estadoActual = _estadoUi.value
        val busqueda = estadoActual.textoBusquedaEntrega.trim().lowercase()
        val filtroMod = estadoActual.filtroModalidadEntrega

        val filtradas = estadoActual.ordenesListasParaEntrega.filter { detalle ->
            val coincideModalidad = (filtroMod == null) || (detalle.order.deliveryType == filtroMod.name)
            val coincideTexto = busqueda.isEmpty() ||
                    detalle.client.name.lowercase().contains(busqueda) ||
                    detalle.client.phone.contains(busqueda) ||
                    detalle.motorcycle.brand.lowercase().contains(busqueda) ||
                    detalle.motorcycle.model.lowercase().contains(busqueda) ||
                    (detalle.motorcycle.plate?.lowercase()?.contains(busqueda) == true) ||
                    detalle.order.folio.lowercase().contains(busqueda)

            coincideModalidad && coincideTexto
        }

        _estadoUi.update { it.copy(ordenesFiltradasEntrega = filtradas) }
    }

    companion object {
        const val MAX_FOTOS_EVIDENCIA = 5

        fun provideFactory(
            repository: OperacionesRepository,
            mediaRepository: MediaRepository? = null,
            imageStorage: LocalImageStorage? = null,
            authRepository: AuthRepository? = null,
            dispatcher: CoroutineDispatcher = Dispatchers.Main
        ): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return RecepcionViewModel(
                        repository = repository,
                        dispatcher = dispatcher,
                        mediaRepository = mediaRepository,
                        imageStorage = imageStorage,
                        authRepository = authRepository
                    ) as T
                }
            }
    }
}
