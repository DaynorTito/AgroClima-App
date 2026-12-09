package com.example.agroclima.data.mapper

import com.example.agroclima.data.local.db.entity.UserEntity
import com.example.agroclima.data.remote.dto.ProfileDto
import com.example.agroclima.domain.model.UserProfile

fun ProfileDto.toEntity(fetchedAt: Long): UserEntity =
    UserEntity(
        id = id,
        firstName = firstName,
        lastName = lastName,
        usernameEmail = usernameEmail,
        alerts = alerts,
        locationLatitude = locationLatitude,
        locationLongitude = locationLongitude,
        city = city,
        country = country,
        createdAt = createdAt,
        fetchedAt = fetchedAt
    )

fun UserEntity.toDomain(): UserProfile =
    UserProfile(
        id = id,
        firstName = firstName,
        lastName = lastName,
        usernameEmail = usernameEmail,
        alerts = alerts,
        locationLatitude = locationLatitude,
        locationLongitude = locationLongitude,
        city = city,
        country = country,
        createdAt = createdAt
    )
