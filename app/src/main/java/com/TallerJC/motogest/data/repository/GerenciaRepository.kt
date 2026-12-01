package com.TallerJC.motogest.data.repository

import com.TallerJC.motogest.data.local.dao.UserDao
import com.TallerJC.motogest.data.local.dao.WorkOrderDao
import com.TallerJC.motogest.data.local.entity.PendingDeletionEntity
import com.TallerJC.motogest.data.local.entity.UserEntity
import com.TallerJC.motogest.data.local.model.WorkOrderWithDetails
import com.TallerJC.motogest.data.remote.datasource.RemoteWorkOrderDataSource
import com.TallerJC.motogest.data.remote.mapper.toDto
import com.TallerJC.motogest.data.security.PasswordHasher
import com.TallerJC.motogest.data.sync.SyncScheduler
import com.TallerJC.motogest.domain.model.enums.OrderStatus
import kotlinx.coroutines.flow.Flow

interface GerenciaRepository {
    fun obtenerOrdenesEntregadas(): Flow<List<WorkOrderWithDetails>>
    fun obtenerTodasLasOrdenes(): Flow<List<WorkOrderWithDetails>>
    fun obtenerHistorialMoto(motorcycleId: String): Flow<List<WorkOrderWithDetails>>
    fun obtenerHistorialCliente(clientId: String): Flow<List<WorkOrderWithDetails>>
    fun obtenerEmpleados(): Flow<List<UserEntity>>
    suspend fun guardarEmpleado(empleado: UserEntity, nuevaContrasena: String? = null)
    suspend fun eliminarEmpleado(userId: String)
    suspend fun sincronizarEmpleados(): Boolean
}

class GerenciaRepositoryImpl(
    private val workOrderDao: WorkOrderDao,
    private val userDao: UserDao,
    private val remoteDataSource: RemoteWorkOrderDataSource? = null,
    private val syncScheduler: SyncScheduler? = null,
    private val ahoraProvider: () -> Long = { System.currentTimeMillis() }
) : GerenciaRepository {

    override fun obtenerOrdenesEntregadas(): Flow<List<WorkOrderWithDetails>> {
        return workOrderDao.getOrdersByStatusWithDetails(OrderStatus.ENTREGADA.name)
    }

    override fun obtenerTodasLasOrdenes(): Flow<List<WorkOrderWithDetails>> {
        return workOrderDao.getAllOrdersWithDetails()
    }

    override fun obtenerHistorialMoto(motorcycleId: String): Flow<List<WorkOrderWithDetails>> {
        return workOrderDao.getOrdersByMotorcycleId(motorcycleId)
    }

    override fun obtenerHistorialCliente(clientId: String): Flow<List<WorkOrderWithDetails>> {
        return workOrderDao.getOrdersByClientId(clientId)
    }

    override fun obtenerEmpleados(): Flow<List<UserEntity>> {
        return userDao.getAllUsers()
    }

    override suspend fun guardarEmpleado(empleado: UserEntity, nuevaContrasena: String?) {
        val passwordFinal = if (!nuevaContrasena.isNullOrBlank()) {
            PasswordHasher.hash(nuevaContrasena)
        } else {
            empleado.password
        }
        val ahora = ahoraProvider()
        val empleadoFinal = empleado.copy(
            password = passwordFinal,
            updatedAt = ahora,
            isSynced = false
        )
        userDao.insertUser(empleadoFinal)

        // Si falla la subida inmediata, queda marcado isSynced = false para que WorkManager reintente
        val subido = remoteDataSource?.uploadUser(empleadoFinal.toDto()) ?: true
        if (subido) {
            if (remoteDataSource != null) {
                userDao.markUserAsSynced(empleadoFinal.id)
            }
        } else {
            syncScheduler?.programarSincronizacionCambios()
        }
    }

    override suspend fun eliminarEmpleado(userId: String) {
        userDao.deleteUserById(userId)
        val eliminado = remoteDataSource?.deleteUser(userId) ?: true
        if (eliminado) {
            workOrderDao.deletePendingDeletion(userId)
        } else {
            workOrderDao.insertPendingDeletion(
                PendingDeletionEntity(
                    entityId = userId,
                    entityType = PendingDeletionEntity.TYPE_USER,
                    deletedAt = ahoraProvider()
                )
            )
            syncScheduler?.programarSincronizacionCambios()
        }
    }

    override suspend fun sincronizarEmpleados(): Boolean {
        return UserSyncCoordinator.sincronizar(
            userDao = userDao,
            workOrderDao = workOrderDao,
            remoteDataSource = remoteDataSource
        )
    }
}
