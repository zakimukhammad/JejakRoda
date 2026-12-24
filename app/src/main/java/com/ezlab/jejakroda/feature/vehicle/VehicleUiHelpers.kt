package com.ezlab.jejakroda.feature.vehicle

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.PedalBike
import androidx.compose.material.icons.rounded.TwoWheeler
import androidx.compose.ui.graphics.vector.ImageVector
import com.ezlab.jejakroda.domain.model.VehicleType

fun VehicleType.displayLabel(): String = when (this) {
    VehicleType.CAR -> "Mobil"
    VehicleType.MOTORCYCLE -> "Motor"
    VehicleType.BICYCLE -> "Sepeda"
}

fun VehicleType.icon(): ImageVector = when (this) {
    VehicleType.CAR -> Icons.Rounded.DirectionsCar
    VehicleType.MOTORCYCLE -> Icons.Rounded.TwoWheeler
    VehicleType.BICYCLE -> Icons.Rounded.PedalBike
}
