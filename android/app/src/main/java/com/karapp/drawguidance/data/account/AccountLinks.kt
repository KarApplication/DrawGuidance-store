package com.karapp.drawguidance.data.account

/**
 * v59 K15 hesap bağlama kuralları (saf; Swift `AccountLinks`). Aynı Firebase kullanıcısına birden çok giriş yöntemi
 * (Google, Apple, e-posta/şifre) bağlanır: hangi yolla girilirse girilsin aynı kullanıcı kimliği (uid), aynı çizimler ve
 * aynı Premium. Sunucu uid ile çalıştığından değişmez.
 *
 * Girişte çakışma (bu e-posta başka yöntemle kayıtlı) olursa denenen yöntemin kimliği bir süre bekletilir
 * ([PendingLink]); kullanıcı eski yöntemiyle girince, aynı e-postaysa ve onaylarsa yeni yöntem hesaba bağlanır.
 * Onay şarttır: ortak cihazda başkasının denediği bir yöntem hesaba sessizce eklenmesin.
 */
object AccountLinks {
    /** Bekleyen bağlantının geçerlilik süresi. */
    const val PENDING_TTL_MS = 10 * 60 * 1000L

    /** Firebase sağlayıcı kimliği. */
    fun providerId(m: SignInMethod): String = when (m) {
        SignInMethod.GOOGLE -> "google.com"
        SignInMethod.APPLE -> "apple.com"
        SignInMethod.EMAIL -> "password"
    }

    fun methodOf(providerId: String): SignInMethod? = when (providerId) {
        "google.com" -> SignInMethod.GOOGLE
        "apple.com" -> SignInMethod.APPLE
        "password" -> SignInMethod.EMAIL
        else -> null
    }

    /** Sağlayıcı kimliklerinden bağlı yöntemler (sıra: Google, Apple, e-posta). */
    fun linked(providerIds: Collection<String>): List<SignInMethod> =
        SignInMethod.entries.filter { providerId(it) in providerIds }

    /** Hesaba eklenebilecek yöntemler: bu cihazda açık olup henüz bağlı olmayanlar. */
    fun linkable(linked: Collection<SignInMethod>, available: Collection<SignInMethod>): List<SignInMethod> =
        SignInMethod.entries.filter { it in available && it !in linked }

    /** Bir yöntem kaldırılabilir mi: bağlı ve hesapta başka yöntem kalıyor (son yöntem kaldırılırsa hesaba girilemez). */
    fun canUnlink(linked: Collection<SignInMethod>, m: SignInMethod): Boolean = m in linked && linked.size > 1

    /** Çakışmada kullanıcıya önerilen yöntemler: denenen dışındaki açık yöntemler. */
    fun alternatives(attempted: SignInMethod, available: Collection<SignInMethod>): List<SignInMethod> =
        SignInMethod.entries.filter { it != attempted && it in available }

    /** Bekleyen bağlantı (yalnız bellekte; kimlik bilgisi sağlayıcıda tutulur). */
    data class PendingLink(val method: SignInMethod, val email: String?, val createdAt: Long) {
        fun expired(now: Long): Boolean = now - createdAt > PENDING_TTL_MS || now < createdAt

        /**
         * Açık oturuma bağlanabilir mi: süresi dolmamış, yöntem zaten bağlı değil ve e-postalar (biliniyorsa) aynı.
         * Apple'ın gizli iletim adresi gibi farklı e-postada bağlantı önerilmez.
         */
        fun applicable(currentEmail: String?, linked: Collection<SignInMethod>, now: Long): Boolean =
            !expired(now) && method !in linked &&
                (email == null || currentEmail == null || email.trim().equals(currentEmail.trim(), ignoreCase = true))
    }
}
