package com.karapp.drawguidance.data.account

import java.time.LocalDate

/**
 * v59 C15 hesap ayarları formu: ad, soyad, doğum tarihi (gün/ay/yıl) ve e-posta hesabında e-posta, yeni şifre (iki kez)
 * ve değişiklik için mevcut şifre. iOS `AccountEdit` ile aynı kurallar.
 */
data class AccountForm(
    val given: String = "",
    val family: String = "",
    val day: String = "",
    val month: String = "",
    val year: String = "",
    val email: String = "",
    val newPassword: String = "",
    val confirmPassword: String = "",
    val currentPassword: String = "",
)

/** v59 C15 formun kaydedilecek değişiklikleri ve doğrulanması (saf: Android ve iOS testleri aynı). */
object AccountEdit {
    const val MIN_PASSWORD = 8

    enum class Error { BIRTH_INVALID, EMAIL_INVALID, PASSWORD_SHORT, PASSWORD_MISMATCH, CURRENT_PASSWORD_REQUIRED }

    /** Uygulanacaklar: profil (ad, soyad, doğum), yeni e-posta, yeni şifre (null: değişmiyor). */
    data class Plan(val profile: Boolean, val birth: LocalDate?, val email: String?, val password: String?) {
        val empty: Boolean get() = !profile && email == null && password == null
        /** Firebase yeniden doğrulaması gerekiyor mu. */
        val needsReauth: Boolean get() = email != null || password != null
    }

    /** Kullanıcının kayıtlı bilgilerinden formun başlangıcı. */
    fun initial(given: String?, family: String?, birthDate: String?, email: String?): AccountForm {
        val b = birthDate?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
        return AccountForm(
            given = given.orEmpty(), family = family.orEmpty(),
            day = b?.dayOfMonth?.toString().orEmpty(), month = b?.monthValue?.toString().orEmpty(), year = b?.year?.toString().orEmpty(),
            email = email.orEmpty(),
        )
    }

    fun parseBirth(day: String, month: String, year: String, today: LocalDate = LocalDate.now()): LocalDate? = runCatching {
        val d = LocalDate.of(year.trim().toInt(), month.trim().toInt(), day.trim().toInt())
        d.takeIf { !it.isAfter(today) && it.year >= 1900 }
    }.getOrNull()

    fun isValidEmail(s: String): Boolean = Regex("^[^@\\s]+@[^@\\s]+\\.[^@\\s]{2,}$").matches(s.trim())

    /** Kaydedilmemiş değişiklik var mı (mevcut şifre alanı tek başına değişiklik sayılmaz). */
    fun dirty(original: AccountForm, form: AccountForm): Boolean =
        form.copy(currentPassword = "") != original.copy(currentPassword = "")

    /**
     * Formdan uygulanacaklar ya da ilk hata. [passwordUser]: e-posta/şifre hesabı (yalnız onda e-posta ve şifre
     * değişir; Google ve Apple hesabında bu alanlar yok sayılır).
     */
    fun plan(original: AccountForm, form: AccountForm, passwordUser: Boolean, today: LocalDate = LocalDate.now()): Pair<Plan?, Error?> {
        val birthChanged = form.day.trim() != original.day.trim() || form.month.trim() != original.month.trim() || form.year.trim() != original.year.trim()
        val birth = parseBirth(form.day, form.month, form.year, today)
        if (birthChanged && birth == null) return null to Error.BIRTH_INVALID
        val profile = form.given.trim() != original.given.trim() || form.family.trim() != original.family.trim() || birthChanged
        var email: String? = null
        var password: String? = null
        if (passwordUser) {
            if (form.email.trim().lowercase() != original.email.trim().lowercase()) {
                if (!isValidEmail(form.email)) return null to Error.EMAIL_INVALID
                email = form.email.trim()
            }
            if (form.newPassword.isNotEmpty() || form.confirmPassword.isNotEmpty()) {
                if (form.newPassword.length < MIN_PASSWORD) return null to Error.PASSWORD_SHORT
                if (form.newPassword != form.confirmPassword) return null to Error.PASSWORD_MISMATCH
                password = form.newPassword
            }
            if ((email != null || password != null) && form.currentPassword.isEmpty()) return null to Error.CURRENT_PASSWORD_REQUIRED
        }
        return Plan(profile, if (birthChanged) birth else null, email, password) to null
    }
}
