package com.karapp.drawguidance.data.billing

import android.content.Context

/**
 * v57 mağazaya göre ödeme: Google Play derlemesi (varsayılan, `-PdgStore=play`). Huawei derlemesi
 * (`-PdgStore=huawei`) aynı nesneyi `src/huawei` altından alır.
 */
object StoreBilling {
    const val STORE = "play"
    fun create(context: Context): BillingGateway = PlayBillingGateway(context)
}
