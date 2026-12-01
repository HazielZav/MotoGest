package com.TallerJC.motogest.data.repository

import com.TallerJC.motogest.data.local.dao.UserDao
import com.TallerJC.motogest.data.local.entity.UserEntity
import com.TallerJC.motogest.data.local.session.SessionManager
import com.TallerJC.motogest.data.remote.datasource.RemoteWorkOrderDataSource
import com.TallerJC.motogest.data.remote.dto.ClientDto
import com.TallerJC.motogest.data.remote.dto.MotorcycleDto
import com.TallerJC.motogest.data.remote.dto.UserDto
import com.TallerJC.motogest.data.remote.dto.WorkOrderDto
import com.TallerJC.motogest.data.remote.mapper.toEntity
import com.TallerJC.motogest.data.security.PasswordHasher
import com.TallerJC.motogest.domain.model.enums.UserRole
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AuthRepositoryTest {

    private class FakeUserDao : UserDao {
        private val users = mutableListOf<UserEntity>()
        private val flow = MutableStateFlow<List<UserEntity>>(emptyList())

        private fun emit() {
            flow.value = users.toList()
        }

        override fun getAllUsers(): Flow<List<UserEntity>> = flow

        override suspend fun getUserById(userId: String): UserEntity? = users.find { it.id == userId }

        override fun observeUserById(userId: String): Flow<UserEntity?> =
            flow.map { list -> list.find { it.id == userId } }

        override suspend fun getUserByEmail(email: String): UserEntity? =
            users.find { it.email.equals(email, ignoreCase = true) }

        override suspend fun getUserByFullName(fullName: String): UserEntity? =
            users.find { it.fullName.equals(fullName, ignoreCase = true) }

        override suspend fun insertUser(user: UserEntity) {
            users.removeAll { it.id == user.id }
            users.add(user)
            emit()
        }

        override suspend fun insertUsers(users: List<UserEntity>) {
            users.forEach { insertUser(it) }
        }

        override suspend fun updateUser(user: UserEntity) = insertUser(user)

        override suspend fun deleteUserById(userId: String) {
            users.removeAll { it.id == userId }
            emit()
        }

        override suspend fun getUnsyncedUsers(): List<UserEntity> = users.filter { !it.isSynced }

        override suspend fun markUserAsSynced(userId: String) {
            val idx = users.indexOfFirst { it.id == userId }
            if (idx != -1) {
                users[idx] = users[idx].copy(isSynced = true)
                emit()
            }
        }

        override suspend fun countUsers(): Int = users.size
    }

    private class FakeSessionManager(initialUserId: String? = null) : SessionManager {
        var userId: String? = initialUserId
        override fun guardarSesion(userId: String) { this.userId = userId }
        override fun obtenerUsuarioId(): String? = userId
        override fun limpiarSesion() { userId = null }
    }

    @Test
    fun testInicializarAdminYLoginPorCorreoOUsuario() = runBlocking {
        val userDao = FakeUserDao()
        val sessionManager = FakeSessionManager()
        val repo = AuthRepositoryImpl(userDao, sessionManager)

        val sesionInicial = repo.inicializarSesionYAdmin()
        assertNull(sesionInicial)

        val admin = userDao.getUserByEmail(AuthRepositoryImpl.ADMIN_EMAIL)
        assertNotNull(admin)
        assertEquals(AuthRepositoryImpl.ADMIN_NAME, admin?.fullName)
        assertEquals(UserRole.entries.map { it.name }.toSet(), admin?.roles?.toSet())

        // Login con correo
        val resCorreo = repo.iniciarSesion("admin@gmail.com", AuthRepositoryImpl.ADMIN_DEFAULT_PASSWORD)
        assertTrue(resCorreo is AuthResult.Exito)
        assertEquals(admin?.id, sessionManager.obtenerUsuarioId())
        assertEquals(admin?.id, repo.usuarioActual.first()?.id)

        repo.cerrarSesion()
        assertNull(sessionManager.obtenerUsuarioId())
        assertNull(repo.usuarioActual.first())

        // Login con nombre de usuario y contraseña incorrecta
        val resFallido = repo.iniciarSesion("admin", "incorrecta")
        assertTrue(resFallido is AuthResult.Error)

        val resNombre = repo.iniciarSesion("admin", AuthRepositoryImpl.ADMIN_DEFAULT_PASSWORD)
        assertTrue(resNombre is AuthResult.Exito)
    }

    @Test
    fun testPersistenciaSesionYBloqueoCuentaInactiva() = runBlocking {
        val userDao = FakeUserDao()
        val empleado = UserEntity(
            id = "u_mec",
            fullName = "Pedro Mecánico",
            email = "pedro@motogest.com",
            roles = listOf(UserRole.MECANICO.name),
            isActive = true,
            password = PasswordHasher.hash("clave123")
        )
        userDao.insertUser(empleado)

        // Simula reabrir app con sesión previa guardada
        val sessionManager = FakeSessionManager("u_mec")
        val repo = AuthRepositoryImpl(userDao, sessionManager)
        val restaurado = repo.inicializarSesionYAdmin()
        assertEquals("u_mec", restaurado?.id)

        // Si el gerente desactiva la cuenta, limpia sesión y bloquea acceso
        userDao.insertUser(empleado.copy(isActive = false))
        assertNull(repo.usuarioActual.first())
        val intento = repo.iniciarSesion("pedro@motogest.com", "clave123")
        assertTrue(intento is AuthResult.Error)
    }

    @Test
    fun testSincronizarUsuarioRemotoSinPasswordDeserializadoPorGsonNoLanzaNpe() = runBlocking {
        val jsonFirebase = """
            {
              "3b55346d-0a42-47b5-a740-16ef1e8b9dbb": {
                "email": "isela@gmail.com",
                "fullName": "Isela",
                "id": "3b55346d-0a42-47b5-a740-16ef1e8b9dbb",
                "isActive": true,
                "roles": ["RECEPCIONISTA"]
              }
            }
        """.trimIndent()
        val mapType = object : TypeToken<Map<String, UserDto>>() {}.type
        val usuariosRemotos = Gson().fromJson<Map<String, UserDto>>(jsonFirebase, mapType).values.toList()
        val motoRemota = Gson().fromJson(
            """{"id":"m1","clientId":"c1","brand":"Honda","model":"Cargo","color":"Rojo"}""",
            MotorcycleDto::class.java
        )

        assertEquals("", motoRemota.toEntity().photoUrl)

        val userDao = FakeUserDao()
        val remote = object : RemoteWorkOrderDataSource {
            override suspend fun fetchOrders(): Result<List<WorkOrderDto>> = Result.success(emptyList())
            override suspend fun uploadOrder(order: WorkOrderDto): Boolean = true
            override suspend fun deleteOrder(orderId: String): Boolean = true
            override suspend fun fetchClients(): Result<List<ClientDto>> = Result.success(emptyList())
            override suspend fun uploadClient(client: ClientDto): Boolean = true
            override suspend fun fetchMotorcycles(): Result<List<MotorcycleDto>> = Result.success(emptyList())
            override suspend fun uploadMotorcycle(moto: MotorcycleDto): Boolean = true
            override suspend fun fetchUsers(): Result<List<UserDto>> = Result.success(usuariosRemotos)
            override suspend fun uploadUser(user: UserDto): Boolean = true
            override suspend fun deleteUser(userId: String): Boolean = true
        }
        val repo = AuthRepositoryImpl(userDao, FakeSessionManager(), remote)

        val sesion = repo.inicializarSesionYAdmin()
        assertNull(sesion)

        val isela = userDao.getUserByEmail("isela@gmail.com")
        assertNotNull(isela)
        assertEquals("", isela?.password)
        assertEquals(listOf("RECEPCIONISTA"), isela?.roles)

        val loginIsela = repo.iniciarSesion("isela@gmail.com", "1234")
        assertTrue(loginIsela is AuthResult.Error)
    }

    @Test
    fun testInicializarActualizaUsuarioSincronizadoDesdeNubeSinPisarPendientes() = runBlocking {
        val userDao = FakeUserDao()
        val syncedLocal = UserEntity(
            id = "u_sync",
            fullName = "Juan Viejo",
            email = "juan@motogest.com",
            roles = listOf(UserRole.MECANICO.name),
            isActive = true,
            password = PasswordHasher.hash("old"),
            isSynced = true
        )
        val unsyncedLocal = UserEntity(
            id = "u_unsync",
            fullName = "Local Pendiente",
            email = "local@motogest.com",
            roles = listOf(UserRole.REPARTIDOR.name),
            isActive = true,
            password = PasswordHasher.hash("pend"),
            isSynced = false
        )
        userDao.insertUsers(listOf(syncedLocal, unsyncedLocal))

        val remote = object : RemoteWorkOrderDataSource {
            override suspend fun fetchOrders(): Result<List<WorkOrderDto>> = Result.success(emptyList())
            override suspend fun uploadOrder(order: WorkOrderDto): Boolean = true
            override suspend fun deleteOrder(orderId: String): Boolean = true
            override suspend fun fetchClients(): Result<List<ClientDto>> = Result.success(emptyList())
            override suspend fun uploadClient(client: ClientDto): Boolean = true
            override suspend fun fetchMotorcycles(): Result<List<MotorcycleDto>> = Result.success(emptyList())
            override suspend fun uploadMotorcycle(moto: MotorcycleDto): Boolean = true
            override suspend fun fetchUsers(): Result<List<UserDto>> = Result.success(
                listOf(
                    UserDto(
                        id = "u_sync",
                        fullName = "Juan Actualizado",
                        email = "juan@motogest.com",
                        roles = listOf(UserRole.MECANICO.name, UserRole.RECEPCIONISTA.name),
                        isActive = false,
                        password = PasswordHasher.hash("nueva")
                    ),
                    UserDto(
                        id = "u_unsync",
                        fullName = "Viejo Remoto",
                        email = "local@motogest.com",
                        roles = listOf(UserRole.REPARTIDOR.name),
                        isActive = true,
                        password = PasswordHasher.hash("rem")
                    )
                )
            )
            override suspend fun uploadUser(user: UserDto): Boolean = user.id != "u_unsync"
            override suspend fun deleteUser(userId: String): Boolean = true
        }
        val repo = AuthRepositoryImpl(userDao, FakeSessionManager("u_sync"), remote)

        val sesion = repo.inicializarSesionYAdmin()
        assertNull(sesion)

        val actualizado = userDao.getUserById("u_sync")!!
        assertEquals("Juan Actualizado", actualizado.fullName)
        assertEquals(listOf(UserRole.MECANICO.name, UserRole.RECEPCIONISTA.name), actualizado.roles)
        assertEquals(false, actualizado.isActive)

        val pendiente = userDao.getUserById("u_unsync")!!
        assertEquals("Local Pendiente", pendiente.fullName)
        assertEquals(false, pendiente.isSynced)
    }
}
