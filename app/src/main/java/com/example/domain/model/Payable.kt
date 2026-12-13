package com.example.domain.model

/**
 * Payable contract implemented by all bookable Event subclasses.
 * Covers Lab Topic: Interfaces & Polymorphism.
 */
interface Payable {
    fun calculateTicketPrice(quantity: Int, applyEarlyBird: Boolean = false): Double

    fun serviceFee(subtotal: Double): Double

    fun paymentSummary(quantity: Int, applyEarlyBird: Boolean = false): PaymentBreakdown
}

data class PaymentBreakdown(
    val unitPrice: Double,
    val quantity: Int,
    val subtotal: Double,
    val serviceFee: Double,
    val discount: Double,
    val total: Double
)
