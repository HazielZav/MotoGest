package com.TallerJC.motogest.data.repository

import com.TallerJC.motogest.data.local.dao.UserDao
import com.TallerJC.motogest.data.local.entity.PendingDeletionEntity
import com.TallerJC.motogest.data.local.entity.UserEntity
import com.TallerJC.motogest.data.remote.datasource.RemoteWorkOrderDataSource
import com.TallerJC.motogest.data.remote.dto.ClientDto
import com.TallerJC.motogest.data.remote.dto.MotorcycleDto
import com.TallerJC.motogest.data.remote.dto.UserDto
import com.TallerJC.motogest.data.remote.dto.WorkOrderDto
import com.TallerJC.motogest.data.security.PasswordHasher
import com.TallerJC.motogest.data.sync.SyncScheduler
import com.TallerJC.motogest.data.sync.SyncState
import com.TallerJC.motogest.domain.model.enums.UserRole
import com.TallerJC.motogest.fake.FakeWorkOrderDao
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

class GerenciaRepositoryTest {

    private class FakeUserDao : UserDao {
        private val users = mutableListOf<UserEntity>()
        private val flow = MutableStateFlow<List<UserEntity>>(emptyList())

        private fun emit() {
            flow.value = users.sortedWith(compareByDescending<UserEntity> { it.isActive }.thenBy { it.fullName })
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
            val idx = users.indexOfFirst { it.id == user.id }
            if (idx != -1) users[idx] = user else users.add(user)
            emit()
        }

        override suspend fun insertUsers(users: List<UserEntity>) {
            users.forEach { insertUser(it) }
        }

        override suspend fun updateUser(user: UserEntity) {
            insertUser(user)
        }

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

    private class FakeRemoteDataSource(
        private val remoteUsers: MutableList<UserDto> = mutableListOf(),
        var online: Boolean = true
    ) : RemoteWorkOrderDataSource {
        override suspend fun fetchOrders(): Result<List<WorkOrderDto>> = Result.success(emptyList())
        override suspend fun uploadOrder(order: WorkOrderDto): Boolean = online
        override suspend fun deleteOrder(orderId: String): Boolean = online
        override suspend fun fetchClients(): Result<List<ClientDto>> = Result.success(emptyList())
        override suspend fun uploadClient(client: ClientDto): Boolean = online
        override suspend fun fetchMotorcycles(): Result<List<MotorcycleDto>> = Result.success(emptyList())
        override suspend fun uploadMotorcycle(moto: MotorcycleDto): Boolean = online
        override suspend fun fetchUsers(): Result<List<UserDto>> =
            if (online) Result.success(remoteUsers.toList()) else Result.failure(IOException("Sin red"))
        override suspend fun uploadUser(user: UserDto): Boolean {
            if (!online) return false
            val idx = remoteUsers.indexOfFirst { it.id == user.id }
            if (idx != -1) remoteUsers[idx] = user else remoteUsers.add(user)
            return true
        }
        override suspend fun deleteUser(userId: String): Boolean {
            if (!online) return false
            remoteUsers.removeAll { it.id == userId }
            return true
        }
    }

    @Test
    fun testGuardarModificarEliminarYSincronizarEmpleados() = runBlocking {
        val remote = FakeRemoteDataSource(
            mutableListOf(
                UserDto("u_remoto", "María Gerente", "maria@motogest.com", listOf(UserRole.GERENTE.name), true)
            )
        )
        val repo = GerenciaRepositoryImpl(FakeWorkOrderDao(), FakeUserDao(), remote)

        // Sincronizar desde la nube
        assertTrue(repo.sincronizarEmpleados())
        assertEquals(1, repo.obtenerEmpleados().first().size)

        // Guardar nuevo empleado con contraseña
        val nuevo = UserEntity("u_local", "Jorge Mecánico", "jorge@motogest.com", listOf(UserRole.MECANICO.name), true)
        repo.guardarEmpleado(nuevo, "clave123")
        assertEquals(2, repo.obtenerEmpleados().first().size)
        assertEquals(2, remote.fetchUsers().getOrThrow().size)
        val guardado = repo.obtenerEmpleados().first().first { it.id == "u_local" }
        assertTrue(PasswordHasher.matches("clave123", guardado.password))

        // Modificar roles preservando contraseña
        repo.guardarEmpleado(guardado.copy(roles = listOf(UserRole.MECANICO.name, UserRole.REPARTIDOR.name)))
        val actualizado = repo.obtenerEmpleados().first().first { it.id == "u_local" }
        assertEquals(2, actualizado.roles.size)
        assertTrue(PasswordHasher.matches("clave123", actualizado.password))

        // Eliminar empleado
        repo.eliminarEmpleado("u_local")
        assertEquals(1, repo.obtenerEmpleados().first().size)
        assertEquals(1, remote.fetchUsers().getOrThrow().size)
    }

    @Test
    fun testSincronizacionOfflineEmpleadosSubePendientesYDepuraRemotos() = runBlocking {
        val scheduler = object : SyncScheduler {
            override val estadoSincronizacion: Flow<SyncState> = MutableStateFlow(SyncState.IDLE)
            var programadas = 0
            override fun programarSincronizacionCambios() { programadas++ }
            override fun programarSincronizacionEnPrimerPlano() {}
            override fun programarSincronizacionPeriodica() {}
        }
        val remote = FakeRemoteDataSource(
            mutableListOf(
                UserDto("u_remoto_1", "María Gerente", "maria@motogest.com", listOf(UserRole.GERENTE.name), true),
                UserDto("u_borrar", "Pepe Repartidor", "pepe@motogest.com", listOf(UserRole.REPARTIDOR.name), true),
                UserDto("u_remoto_eliminado", "Otro User", "otro@motogest.com", listOf(UserRole.RECEPCIONISTA.name), true)
            ),
            online = true
        )
        val workOrderDao = FakeWorkOrderDao()
        val userDao = FakeUserDao()
        val repo = GerenciaRepositoryImpl(workOrderDao, userDao, remote, scheduler)

        assertTrue(repo.sincronizarEmpleados())
        assertEquals(3, repo.obtenerEmpleados().first().size)

        remote.online = false
        val nuevoOffline = UserEntity("u_offline", "Cesar Taller", "cesar@motogest.com", listOf(UserRole.MECANICO.name, UserRole.RECEPCIONISTA.name), true)
        repo.guardarEmpleado(nuevoOffline, "abcd")
        repo.eliminarEmpleado("u_borrar")

        assertFalse(userDao.getUserById("u_offline")!!.isSynced)
        assertEquals(1, workOrderDao.getPendingDeletions().count { it.entityType == PendingDeletionEntity.TYPE_USER })
        assertEquals(2, scheduler.programadas)

        remote.online = true
        val remotosEditados = listOf(
            UserDto("u_remoto_1", "María Gerente", "maria@motogest.com", listOf(UserRole.GERENTE.name, UserRole.RECEPCIONISTA.name), true),
            UserDto("u_borrar", "Pepe Repartidor", "pepe@motogest.com", listOf(UserRole.REPARTIDOR.name), true)
        )
        val remoteSync = FakeRemoteDataSource(remotosEditados.toMutableList(), online = true)
        val repoSync = GerenciaRepositoryImpl(workOrderDao, userDao, remoteSync, scheduler)

        assertTrue(repoSync.sincronizarEmpleados())
        assertTrue(workOrderDao.getPendingDeletions().isEmpty())
        assertTrue(userDao.getUserById("u_offline")!!.isSynced)
        assertNull(userDao.getUserById("u_borrar"))
        assertNull(userDao.getUserById("u_remoto_eliminado"))
        assertEquals(listOf(UserRole.GERENTE.name, UserRole.RECEPCIONISTA.name), userDao.getUserById("u_remoto_1")!!.roles)
        assertNull(remoteSync.fetchUsers().getOrThrow().find { it.id == "u_borrar" })
    }
}
