package com.karapp.drawguidance.platform

import com.karapp.drawguidance.diagnostics.AppErrors
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

/**
 * v64 arka plan işlerinde yakalanmayan hata uygulamayı kapatmaz: kaydedilir ve (izin varsa) raporlanır, yalnız o iş
 * durur. Ekran modelleri [safeScope] ile, uygulama ömürlü servisler [crashGuard] ile çalışır.
 */
val crashGuard = CoroutineExceptionHandler { _, error -> AppErrors.report("background", error) }

/** Ekran modelinin kapsamı (varsayılan viewModelScope ile aynı davranış + [crashGuard]). */
fun safeScope(): CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate + crashGuard)
