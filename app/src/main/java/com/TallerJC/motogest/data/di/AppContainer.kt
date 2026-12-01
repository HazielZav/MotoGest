package com.TallerJC.motogest.data.di

import android.content.Context
import com.TallerJC.motogest.data.local.AppDatabase
import com.TallerJC.motogest.data.local.dao.MediaDao
import com.TallerJC.motogest.data.local.dao.NotificationDao
import com.TallerJC.motogest.data.local.dao.UserDao
import com.TallerJC.motogest.data.local.dao.WorkOrderDao
import com.TallerJC.motogest.data.local.preferences.AppPreferencesManager
import com.TallerJC.motogest.data.local.preferences.SharedPreferencesAppPreferencesManager
import com.TallerJC.motogest.data.local.session.SessionManager
import com.TallerJC.motogest.data.local.session.SharedPreferencesSessionManager
import com.TallerJC.motogest.data.local.storage.AndroidLocalImageStorage
import com.TallerJC.motogest.data.local.storage.LocalImageStorage
import com.TallerJC.motogest.data.remote.api.RetrofitClient
import com.TallerJC.motogest.data.remote.datasource.RemoteWorkOrderDataSource
import com.TallerJC.motogest.data.remote.datasource.RemoteWorkOrderDataSourceImpl
import com.TallerJC.motogest.data.repository.AuthRepository
import com.TallerJC.motogest.data.repository.AuthRepositoryImpl
import com.TallerJC.motogest.data.repository.GerenciaRepository
import com.TallerJC.motogest.data.repository.GerenciaRepositoryImpl
import com.TallerJC.motogest.data.repository.LocalMediaRepository
import com.TallerJC.motogest.data.repository.MediaRepository
import com.TallerJC.motogest.data.repository.OperacionesRepository
import com.TallerJC.motogest.data.sync.SharedPreferencesSyncCooldownStore
import com.TallerJC.motogest.data.sync.SyncCooldownStore
import com.TallerJC.motogest.data.sync.SyncScheduler
import com.TallerJC.motogest.data.sync.WorkManagerSyncScheduler

interface AppContainer {
    val database: AppDatabase
    val workOrderDao: WorkOrderDao
    val notificationDao: NotificationDao
    val mediaDao: MediaDao
    val userDao: UserDao
    val sessionManager: SessionManager
    val appPreferencesManager: AppPreferencesManager
    val localImageStorage: LocalImageStorage
    val mediaRepository: MediaRepository
    val remoteDataSource: RemoteWorkOrderDataSource
    val authRepository: AuthRepository
    val syncScheduler: SyncScheduler
    val syncCooldownStore: SyncCooldownStore
    val operacionesRepository: OperacionesRepository
    val gerenciaRepository: GerenciaRepository
}

class DefaultAppContainer(private val context: Context) : AppContainer {
    override val database: AppDatabase by lazy {
        AppDatabase.getDatabase(context)
    }

    override val workOrderDao: WorkOrderDao by lazy {
        database.workOrderDao()
    }

    override val notificationDao: NotificationDao by lazy {
        database.notificationDao()
    }

    override val mediaDao: MediaDao by lazy {
        database.mediaDao()
    }

    override val userDao: UserDao by lazy {
        database.userDao()
    }

    override val sessionManager: SessionManager by lazy {
        SharedPreferencesSessionManager(context)
    }

    override val appPreferencesManager: AppPreferencesManager by lazy {
        SharedPreferencesAppPreferencesManager(context.applicationContext)
    }

    override val localImageStorage: LocalImageStorage by lazy {
        AndroidLocalImageStorage(context.applicationContext)
    }

    override val mediaRepository: MediaRepository by lazy {
        LocalMediaRepository(mediaDao, localImageStorage)
    }

    override val remoteDataSource: RemoteWorkOrderDataSource by lazy {
        RemoteWorkOrderDataSourceImpl { RetrofitClient.apiService }
    }

    override val authRepository: AuthRepository by lazy {
        AuthRepositoryImpl(userDao, sessionManager, remoteDataSource, workOrderDao)
    }

    override val syncScheduler: SyncScheduler by lazy {
        WorkManagerSyncScheduler(context)
    }

    override val syncCooldownStore: SyncCooldownStore by lazy {
        SharedPreferencesSyncCooldownStore(context)
    }

    override val operacionesRepository: OperacionesRepository by lazy {
        OperacionesRepository(
            workOrderDao = workOrderDao,
            remoteDataSource = remoteDataSource,
            syncScheduler = syncScheduler,
            syncCooldownStore = syncCooldownStore
        )
    }

    override val gerenciaRepository: GerenciaRepository by lazy {
        GerenciaRepositoryImpl(workOrderDao, userDao, remoteDataSource, syncScheduler)
    }
}
