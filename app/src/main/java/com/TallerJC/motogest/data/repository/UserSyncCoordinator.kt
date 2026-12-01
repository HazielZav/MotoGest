package com.TallerJC.motogest.data.repository

import com.TallerJC.motogest.data.local.dao.UserDao
import com.TallerJC.motogest.data.local.dao.WorkOrderDao
import com.TallerJC.motogest.data.local.entity.PendingDeletionEntity
import com.TallerJC.motogest.data.remote.datasource.RemoteWorkOrderDataSource
import com.TallerJC.motogest.data.remote.mapper.toDto
import com.TallerJC.motogest.data.remote.mapper.toEntity
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

internal object UserSyncCoordinator {

    private val syncMutex = Mutex()

    suspend fun sincronizar(
        userDao: UserDao,
        workOrderDao: WorkOrderDao? = null,
        remoteDataSource: RemoteWorkOrderDataSource? = null,
        adminUserId: String = AuthRepositoryImpl.ADMIN_ID
    ): Boolean = syncMutex.withLock {
        val remote = remoteDataSource ?: return@withLock true

        return@withLock try {
            var todoExitoso = true
            val idsPendientesEliminar = mutableSetOf<String>()

            if (workOrderDao != null) {
                for (eliminacion in workOrderDao.getPendingDeletions()) {
                    if (eliminacion.entityType == PendingDeletionEntity.TYPE_USER) {
                        if (remote.deleteUser(eliminacion.entityId)) {
                            workOrderDao.deletePendingDeletion(eliminacion.entityId)
                        } else {
                            idsPendientesEliminar.add(eliminacion.entityId)
                            todoExitoso = false
                        }
                    }
                }
            }

            // Sube altas/ediciones pendientes antes del pull para evitar sobrescribir cambios locales
            val subidosEnEstaPasada = mutableSetOf<String>()
            for (usuario in userDao.getUnsyncedUsers()) {
                if (remote.uploadUser(usuario.toDto())) {
                    userDao.markUserAsSynced(usuario.id)
                    subidosEnEstaPasada.add(usuario.id)
                } else {
                    todoExitoso = false
                }
            }

            remote.fetchUsers().fold(
                onSuccess = { remotos ->
                    val validos = remotos.filter { !it.id.isNullOrBlank() }
                    val idsLocalesSinSincronizar = userDao.getUnsyncedUsers().map { it.id }.toSet()
                    val paraGuardar = validos
                        .filter { it.id !in idsLocalesSinSincronizar && it.id !in idsPendientesEliminar }
                        .map { it.toEntity() }
                    if (paraGuardar.isNotEmpty()) {
                        userDao.insertUsers(paraGuardar)
                    }

                    // Si el servidor devolvió usuarios y alguno ya sincronizado desapareció allá, se depura localmente
                    if (validos.isNotEmpty()) {
                        val idsRemotos = validos.mapNotNull { it.id }.toSet()
                        val actuales = userDao.getAllUsers().first()
                        for (local in actuales) {
                            if (local.isSynced &&
                                local.id != adminUserId &&
                                local.id !in idsRemotos &&
                                local.id !in idsLocalesSinSincronizar &&
                                local.id !in subidosEnEstaPasada
                            ) {
                                userDao.deleteUserById(local.id)
                            }
                        }
                    }
                    todoExitoso
                },
                onFailure = { false }
            )
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            false
        }
    }
}
