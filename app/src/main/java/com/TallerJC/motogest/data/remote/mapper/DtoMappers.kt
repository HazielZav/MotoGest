package com.TallerJC.motogest.data.remote.mapper

import com.TallerJC.motogest.data.local.entity.ClientEntity
import com.TallerJC.motogest.data.local.entity.MotorcycleEntity
import com.TallerJC.motogest.data.local.entity.UserEntity
import com.TallerJC.motogest.data.local.entity.WorkOrderEntity
import com.TallerJC.motogest.data.remote.dto.ClientDto
import com.TallerJC.motogest.data.remote.dto.MotorcycleDto
import com.TallerJC.motogest.data.remote.dto.UserDto
import com.TallerJC.motogest.data.remote.dto.WorkOrderDto
import com.TallerJC.motogest.domain.model.enums.DeliveryType
import com.TallerJC.motogest.domain.model.enums.OrderStatus
import com.TallerJC.motogest.domain.model.enums.ServiceType

fun WorkOrderEntity.toDto() = WorkOrderDto(
    id = id,
    folio = folio,
    clientId = clientId,
    motorcycleId = motorcycleId,
    receivedByUserId = receivedByUserId,
    mechanicUserId = mechanicUserId,
    status = status,
    serviceType = serviceType,
    reportedFailure = reportedFailure,
    deliveryType = deliveryType,
    deliveryCost = deliveryCost,
    totalLaborCost = totalLaborCost,
    totalPartsCost = totalPartsCost,
    totalAmount = totalAmount,
    recommendations = recommendations,
    createdAt = createdAt,
    startedAt = startedAt,
    completedAt = completedAt,
    deliveredAt = deliveredAt,
    updatedAt = updatedAt,
    intakeDamageNotes = intakeDamageNotes,
    intakePhotos = intakePhotos
)

fun WorkOrderDto.toEntity(existing: WorkOrderEntity? = null): WorkOrderEntity {
    val ahora = System.currentTimeMillis()
    return WorkOrderEntity(
        id = id,
        folio = folio.orEmpty(),
        clientId = clientId,
        motorcycleId = motorcycleId,
        receivedByUserId = receivedByUserId.orEmpty(),
        mechanicUserId = mechanicUserId ?: existing?.mechanicUserId,
        status = status ?: OrderStatus.RECIBIDA.name,
        serviceType = serviceType ?: ServiceType.OTRO.name,
        reportedFailure = reportedFailure.orEmpty(),
        intakeDamageNotes = intakeDamageNotes ?: existing?.intakeDamageNotes,
        intakePhotos = intakePhotos ?: existing?.intakePhotos ?: emptyList(),
        deliveryType = deliveryType ?: DeliveryType.TALLER.name,
        deliveryCost = deliveryCost ?: 0.0,
        totalLaborCost = totalLaborCost ?: 0.0,
        totalPartsCost = totalPartsCost ?: 0.0,
        totalAmount = totalAmount ?: 0.0,
        recommendations = recommendations,
        createdAt = createdAt ?: ahora,
        startedAt = startedAt,
        completedAt = completedAt,
        deliveredAt = deliveredAt,
        updatedAt = updatedAt ?: ahora,
        isSynced = true
    )
}

fun ClientEntity.toDto() = ClientDto(
    id = id,
    name = name,
    phone = phone,
    address = address,
    defaultDeliveryCost = defaultDeliveryCost,
    createdAt = createdAt
)

fun ClientDto.toEntity() = ClientEntity(
    id = id,
    name = name.orEmpty(),
    phone = phone.orEmpty(),
    address = address,
    defaultDeliveryCost = defaultDeliveryCost ?: 0.0,
    createdAt = createdAt ?: System.currentTimeMillis(),
    isSynced = true
)

fun MotorcycleEntity.toDto() = MotorcycleDto(
    id = id,
    clientId = clientId,
    brand = brand,
    model = model,
    color = color,
    photoUrl = photoUrl,
    plate = plate,
    year = year,
    vin = vin,
    createdAt = createdAt
)

fun MotorcycleDto.toEntity() = MotorcycleEntity(
    id = id,
    clientId = clientId,
    brand = brand.orEmpty(),
    model = model.orEmpty(),
    color = color.orEmpty(),
    photoUrl = photoUrl.orEmpty(),
    plate = plate,
    year = year,
    vin = vin,
    createdAt = createdAt ?: System.currentTimeMillis(),
    isSynced = true
)

fun UserEntity.toDto() = UserDto(
    id = id,
    fullName = fullName,
    email = email,
    roles = roles,
    isActive = isActive,
    password = password,
    updatedAt = updatedAt
)

fun UserDto.toEntity() = UserEntity(
    id = id.orEmpty(),
    fullName = fullName.orEmpty(),
    email = email.orEmpty(),
    roles = roles.orEmpty(),
    isActive = isActive ?: true,
    password = password.orEmpty(),
    updatedAt = updatedAt ?: System.currentTimeMillis(),
    isSynced = true
)
