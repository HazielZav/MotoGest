package com.TallerJC.motogest.data.repository

import com.TallerJC.motogest.R
import com.TallerJC.motogest.data.local.dao.UserDao
import com.TallerJC.motogest.data.local.dao.WorkOrderDao
import com.TallerJC.motogest.data.local.entity.UserEntity
import com.TallerJC.motogest.data.local.session.SessionManager
import com.TallerJC.motogest.data.remote.datasource.RemoteWorkOrderDataSource
import com.TallerJC.motogest.data.remote.mapper.toDto
import com.TallerJC.motogest.data.security.PasswordHasher
import com.TallerJC.motogest.domain.model.enums.UserRole
import com.TallerJC.motogest.ui.util.UiText
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withTimeoutOrNull

sealed interface AuthResult {
    data class Exito(val usuario: UserEntity) : AuthResult
    data class Error(val mensaje: UiText) : AuthResult
}

interface AuthRepository {
    val usuarioActual: Flow<UserEntity?>
    suspend fun inicializarSesionYAdmin(): UserEntity?
    suspend fun iniciarSesion(identificador: String, contrasena: String): AuthResult
    fun cerrarSesion()
    fun obtenerIdUsuarioActual(): String?
}

class AuthRepositoryImpl(
    private val userDao: UserDao,
    private val sessionManager: SessionManager,
    private val remoteDataSource: RemoteWorkOrderDataSource? = null,
    private val workOrderDao: WorkOrderDao? = null
) : AuthRepository {

    private val _usuarioIdActivo = MutableStateFlow(sessionManager.obtenerUsuarioId())

    @OptIn(ExperimentalCoroutinesApi::class)
    override val usuarioActual: Flow<UserEntity?> = _usuarioIdActivo.flatMapLatest { id ->
        if (id == null) {
            flowOf(null)
        } else {
            userDao.observeUserById(id).map { user ->
                if (user != null && user.isActive) user else null
            }
        }
    }

    override suspend fun inicializarSesionYAdmin(): UserEntity? {
        sincronizarUsuariosFaltantes(STARTUP_SYNC_TIMEOUT_MS)
        asegurarUsuarioAdmin()

        val idGuardado = sessionManager.obtenerUsuarioId() ?: return null
        val usuarioGuardado = userDao.getUserById(idGuardado)
        if (usuarioGuardado != null && usuarioGuardado.isActive) {
            _usuarioIdActivo.value = usuarioGuardado.id
            return usuarioGuardado
        }

        cerrarSesion()
        return null
    }

    override suspend fun iniciarSesion(identificador: String, contrasena: String): AuthResult {
        val query = identificador.trim()
        if (query.isBlank() || contrasena.isBlank()) {
            return AuthResult.Error(UiText.StringResource(R.string.auth_error_campos_vacios))
        }

        var usuario = buscarUsuarioPorIdentificador(query)
        if (usuario == null) {
            sincronizarUsuariosFaltantes(LOGIN_SYNC_TIMEOUT_MS)
            usuario = buscarUsuarioPorIdentificador(query)
        }

        if (usuario == null) {
            return AuthResult.Error(UiText.StringResource(R.string.auth_error_credenciales))
        }
        if (!usuario.isActive) {
            return AuthResult.Error(UiText.StringResource(R.string.auth_error_cuenta_desactivada))
        }
        if (usuario.password.isBlank()) {
            return AuthResult.Error(UiText.StringResource(R.string.auth_error_sin_contrasena))
        }
        if (!PasswordHasher.matches(contrasena, usuario.password)) {
            return AuthResult.Error(UiText.StringResource(R.string.auth_error_credenciales))
        }

        sessionManager.guardarSesion(usuario.id)
        _usuarioIdActivo.value = usuario.id
        return AuthResult.Exito(usuario)
    }

    override fun cerrarSesion() {
        sessionManager.limpiarSesion()
        _usuarioIdActivo.value = null
    }

    override fun obtenerIdUsuarioActual(): String? {
        return _usuarioIdActivo.value ?: sessionManager.obtenerUsuarioId()
    }

    private suspend fun buscarUsuarioPorIdentificador(query: String): UserEntity? {
        return userDao.getUserByEmail(query) ?: userDao.getUserByFullName(query)
    }

    private suspend fun sincronizarUsuariosFaltantes(timeoutMs: Long) {
        if (remoteDataSource == null) return
        try {
            withTimeoutOrNull(timeoutMs) {
                UserSyncCoordinator.sincronizar(
                    userDao = userDao,
                    workOrderDao = workOrderDao,
                    remoteDataSource = remoteDataSource
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
        }
    }

    private suspend fun asegurarUsuarioAdmin() {
        val todosLosRoles = UserRole.entries.map { it.name }
        val adminExistente = userDao.getUserByEmail(ADMIN_EMAIL)

        val adminFinal = if (adminExistente == null) {
            UserEntity(
                id = ADMIN_ID,
                fullName = ADMIN_NAME,
                email = ADMIN_EMAIL,
                roles = todosLosRoles,
                isActive = true,
                password = PasswordHasher.hash(ADMIN_DEFAULT_PASSWORD),
                isSynced = false
            )
        } else {
            val requiereActualizacion = !adminExistente.isActive ||
                adminExistente.roles.toSet() != todosLosRoles.toSet() ||
                adminExistente.password.isBlank()
            if (!requiereActualizacion) return

            adminExistente.copy(
                roles = todosLosRoles,
                isActive = true,
                password = adminExistente.password.ifBlank { PasswordHasher.hash(ADMIN_DEFAULT_PASSWORD) },
                isSynced = false
            )
        }

        userDao.insertUser(adminFinal)
        try {
            val subido = withTimeoutOrNull(STARTUP_SYNC_TIMEOUT_MS) {
                remoteDataSource?.uploadUser(adminFinal.toDto())
            } ?: false
            if (subido) {
                userDao.markUserAsSynced(adminFinal.id)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
        }
    }

    companion object {
        const val ADMIN_ID = "admin-motogest"
        const val ADMIN_NAME = "admin"
        const val ADMIN_EMAIL = "admin@gmail.com"
        const val ADMIN_DEFAULT_PASSWORD = "admin123"
        private const val STARTUP_SYNC_TIMEOUT_MS = 3_500L
        private const val LOGIN_SYNC_TIMEOUT_MS = 10_000L
    }
}
