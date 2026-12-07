package com.karapp.drawguidance.data.billing

import android.content.Context

/**
 * v57 Huawei AppGallery derlemesi (`-PdgStore=huawei`): Google Play Faturalandırma kütüphanesi bu derlemeye girmez.
 * HMS In-App Purchases henüz açık değil; satın alma ekranı "bu mağazada henüz yok" der (asla satın alma uydurmaz).
 */
object StoreBilling {
    const val STORE = "huawei"
    @Suppress("UNUSED_PARAMETER")
    fun create(context: Context): BillingGateway = UnavailableBillingGateway()
}
