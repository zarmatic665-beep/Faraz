package com.example.util

import com.example.data.model.StoreConfig
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

data class DeliveryEligibility(
    val isServiceable: Boolean,
    val distanceKm: Double,
    val deliveryFee: Double,
    val isFreeDelivery: Boolean,
    val amountForFreeDelivery: Double,
    val estimatedTime: String,
    val statusMessage: String
)

object DeliveryCalculator {

    fun haversineKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val earthRadiusKm = 6371.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2).pow(2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
            sin(dLon / 2).pow(2)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return earthRadiusKm * c
    }

    fun evaluateDelivery(
        config: StoreConfig,
        pinCode: String,
        subtotal: Double,
        customerLat: Double? = null,
        customerLng: Double? = null
    ): DeliveryEligibility {
        val cleanPin = pinCode.trim()
        val pinRegex = Regex("^[0-9]{6}$")
        val hasGps = customerLat != null && customerLng != null

        val distanceKm = when {
            hasGps -> haversineKm(config.shopLat, config.shopLng, customerLat!!, customerLng!!)
            cleanPin == config.shopPinCode -> 1.2
            config.serviceablePinCodes.contains(cleanPin) -> {
                val idx = config.serviceablePinCodes.indexOf(cleanPin).coerceAtLeast(1)
                (1.5 + idx * 0.9).coerceAtMost(config.deliveryRadiusKm - 0.5)
            }
            pinRegex.matches(cleanPin) -> {
                val shopNum = config.shopPinCode.toIntOrNull() ?: 400001
                val custNum = cleanPin.toIntOrNull() ?: 400001
                val delta = kotlin.math.abs(custNum - shopNum)
                if (delta <= 10) (delta * 0.8 + 1.0) else (12.0 + (delta % 20))
            }
            else -> 0.0
        }

        val roundedDist = ((distanceKm * 10.0).toInt()) / 10.0
        val pinValid = pinRegex.matches(cleanPin)
        val pinInZone = config.serviceablePinCodes.contains(cleanPin) || cleanPin == config.shopPinCode
        val withinRadius = if (hasGps) {
            roundedDist <= config.deliveryRadiusKm
        } else {
            pinValid && (pinInZone || roundedDist <= config.deliveryRadiusKm)
        }

        val isFree = subtotal >= config.freeDeliveryMinOrder && config.freeDeliveryMinOrder >= 0.0
        val fee = if (!withinRadius) config.baseDeliveryFee else if (isFree) 0.0 else config.baseDeliveryFee
        val remainingForFree = (config.freeDeliveryMinOrder - subtotal).coerceAtLeast(0.0)

        val eta = if (withinRadius && roundedDist > 0.0) {
            val minMins = (20 + (roundedDist * 3.5).toInt()).coerceIn(25, 65)
            val maxMins = minMins + 15
            "$minMins - $maxMins mins"
        } else {
            config.estimatedDeliveryTime
        }

        val message = when {
            !pinValid -> "Enter a valid 6-digit PIN code to verify local delivery."
            !withinRadius -> "PIN $cleanPin (~${roundedDist} km) is outside our ${config.deliveryRadiusKm.toInt()} km local delivery zone."
            isFree -> "Free Express Local Delivery (${roundedDist} km away) • Est. $eta"
            else -> "Local Delivery Available (${roundedDist} km away) • Est. $eta"
        }

        return DeliveryEligibility(
            isServiceable = pinValid && withinRadius,
            distanceKm = roundedDist,
            deliveryFee = fee,
            isFreeDelivery = isFree,
            amountForFreeDelivery = remainingForFree,
            estimatedTime = eta,
            statusMessage = message
        )
    }

    fun formatInr(amount: Double): String {
        val rounded = amount.toLong()
        return if (amount == rounded.toDouble()) {
            "₹%,d".format(rounded)
        } else {
            "₹%,.0f".format(amount)
        }
    }
}
