package com.karapp.drawguidance.ui.screens.account

import com.karapp.drawguidance.data.account.SignInMethod
import com.karapp.drawguidance.ui.theme.neuOutline

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Cake
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.ManageAccounts
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material.icons.filled.Verified
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Email
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import com.karapp.drawguidance.ui.i18n.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.karapp.drawguidance.R
import com.karapp.drawguidance.data.local.LocalUserEntity
import com.karapp.drawguidance.ui.components.BrandColors
import com.karapp.drawguidance.ui.components.NeuButton
import com.karapp.drawguidance.ui.components.NeuReadOnlyField
import com.karapp.drawguidance.ui.components.NeuIconButton
import com.karapp.drawguidance.ui.components.NeuSurface
import com.karapp.drawguidance.ui.components.NeuTextField
import com.karapp.drawguidance.ui.components.NeuTopBar
import com.karapp.drawguidance.ui.theme.NeuTheme
import java.text.DateFormat
import java.time.LocalDate
import java.util.Date
import java.util.Locale
import com.karapp.drawguidance.ui.components.NeuSheet

internal fun Context.findActivity(): Activity? = generateSequence(this) { (it as? ContextWrapper)?.baseContext }.filterIsInstance<Activity>().firstOrNull()

/** v33 profil fotoğrafı (Google'dan; yoksa adın baş harfleri). */
@Composable
fun ProfileAvatar(user: LocalUserEntity, size: Dp, modifier: Modifier = Modifier) {
    val colors = NeuTheme.colors
    val initials = AccountViewModel.nameOf(user).split(" ").filter { it.isNotBlank() }.take(2).joinToString("") { it.take(1).uppercase(Locale.forLanguageTag("tr")) }
    Box(modifier.size(size).clip(CircleShape).background(colors.accent.copy(alpha = 0.18f)).testTag("profile_avatar"), contentAlignment = Alignment.Center) {
        Text(initials.ifEmpty { "?" }, style = MaterialTheme.typography.titleSmall, color = colors.accent, fontWeight = FontWeight.Bold)
        if (!user.photoUrl.isNullOrBlank()) {
            coil.compose.AsyncImage(model = user.photoUrl, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize().clip(CircleShape))
        }
    }
}

/**
 * v33 Ayarlar'daki hesap kartı: yalnız internet bağlantısı varken görünür (yoksa uygulama giriş yapılmamış gibi
 * çalışır). Girişsiz: "Google ile giriş yap"; girişli: profil ve "Hesap ayarları".
 *
 * v36 Ayarlar'ın en üstünde, sekmelerin üzerinde ekran genişliğinde başlık olarak durur. Zemini beyazdır (koyu temada
 * yazıyı gizlememek için temanın açık yüzeyi); yazı renkleri zemine göre sabit seçilir, tasarımın nöromorfik gölgesi
 * alt kenarda kalır.
 */
@Composable
fun AccountHeader(vm: AccountViewModel, onOpenAccount: () -> Unit) {
    val colors = NeuTheme.colors
    val online by vm.online.collectAsState()
    val active by vm.active.collectAsState()
    val state by vm.state.collectAsState()
    val context = LocalContext.current
    if (!online) return
    // Açık temada beyaz zemin ve koyu mürekkep; koyu temada temanın açık yüzeyi ve açık yazı
    val surface = if (colors.isDark) colors.lightShadow else Color.White
    val ink = if (colors.isDark) colors.content else Color(0xFF1F2937)
    val muted = if (colors.isDark) colors.contentMuted else Color(0xFF5B6476)
    val shape = androidx.compose.foundation.shape.RoundedCornerShape(bottomStart = 26.dp, bottomEnd = 26.dp)
    Box(
        Modifier.fillMaxWidth()
            .neuOutline(colors, shape)
            .clip(shape)
            .background(surface)
            .testTag("account_card"),
    ) {
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 18.dp).wrapContentWidth(Alignment.CenterHorizontally).widthIn(max = 640.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            val u = active
            if (u == null) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    Box(
                        Modifier.size(52.dp).clip(CircleShape).background(Brush.linearGradient(listOf(colors.gradientStart, colors.gradientEnd))),
                        contentAlignment = Alignment.Center,
                    ) { Icon(Icons.Filled.Person, null, tint = Color.White, modifier = Modifier.size(30.dp)) }
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(R.string.account_title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = ink)
                        Text(stringResource(R.string.account_signin_text), style = MaterialTheme.typography.bodySmall, color = muted)
                    }
                }
                if (!vm.available) Text(stringResource(R.string.account_error_not_configured), style = MaterialTheme.typography.bodySmall, color = colors.danger)
                if (vm.googleAvailable || !vm.emailAvailable) GoogleSignInButton(
                    { context.findActivity()?.let { vm.signIn(it) } },
                    Modifier.fillMaxWidth().testTag("account_sign_in"), enabled = !state.busy && vm.available,
                )
                if (vm.appleAvailable) AppleSignInButton(
                    { context.findActivity()?.let { vm.signIn(it, SignInMethod.APPLE) } },
                    Modifier.fillMaxWidth().testTag("account_sign_in_apple"), enabled = !state.busy && vm.appleAvailable,
                )
                EmailSignInButton(vm, Modifier.fillMaxWidth().testTag("account_sign_in_email"), enabled = !state.busy)
                // Sonsuz dönen gösterge yerine yazı (ekran boşta kalabilsin)
                if (state.busy) Text(stringResource(R.string.account_busy), style = MaterialTheme.typography.bodySmall, color = colors.accent)
                state.message?.takeIf { it != R.string.birth_date_invalid }?.let {
                    Text(stringResource(it) + (state.detail?.let { d -> "\n" + com.karapp.drawguidance.i18n.I18n.tr(d) } ?: ""), style = MaterialTheme.typography.bodySmall, color = muted, modifier = Modifier.testTag("account_message"))
                }
            } else {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    RingAvatar(u, 56.dp, background = surface)
                    Column(Modifier.weight(1f)) {
                        Text(AccountViewModel.nameOf(u), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = ink, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.testTag("account_name"))
                        Text(u.email.orEmpty(), style = MaterialTheme.typography.bodySmall, color = muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Row(
                        Modifier.clip(CircleShape).background(colors.accent.copy(alpha = 0.12f))
                            .clickable(role = androidx.compose.ui.semantics.Role.Button, onClick = onOpenAccount)
                            .testTag("account_settings_open")
                            .padding(horizontal = 14.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(Icons.Filled.ManageAccounts, null, tint = colors.accent, modifier = Modifier.size(18.dp))
                        Text(stringResource(R.string.account_settings), style = MaterialTheme.typography.labelLarge, color = colors.accent, fontWeight = FontWeight.SemiBold, maxLines = 1)
                    }
                }
            }
        }
    }
    AccountDialogs(vm)
}

/** Ayarların en altında: giriş yapılmışsa (ve internet varsa) "Çıkış yap". */
@Composable
fun SignOutButton(vm: AccountViewModel) {
    val active by vm.active.collectAsState()
    if (active == null) return
    var ask by remember { mutableStateOf(false) }
    NeuButton(
        stringResource(R.string.account_sign_out), { ask = true }, Modifier.fillMaxWidth().testTag("account_sign_out"),
        icon = Icons.AutoMirrored.Filled.Logout, contentColor = NeuTheme.colors.danger,
    )
    if (ask) SignOutConfirm(vm) { ask = false }
}

/** Çıkış onayı (Ayarlar ve Hesap ayarları aynı pencereyi kullanır). */
@Composable
private fun SignOutConfirm(vm: AccountViewModel, close: () -> Unit) {
    AlertDialog(
        onDismissRequest = close,
        containerColor = NeuTheme.colors.background,
        title = { Text(stringResource(R.string.account_sign_out)) },
        text = { Text(stringResource(R.string.account_sign_out_text)) },
        confirmButton = { TextButton(onClick = { close(); vm.signOut() }, modifier = Modifier.testTag("account_sign_out_confirm")) { Text(stringResource(R.string.account_sign_out)) } },
        dismissButton = { TextButton(onClick = close) { Text(stringResource(R.string.cancel_button)) } },
    )
}

/**
 * v37 Hesap ayarları → Oturum: hesap silmenin üstünde, ondan belirgin biçimde ayrı kart. Çıkış geri alınabilir bir
 * işlem olduğu için nötr (vurgu) renkte; silme kartı ise kırmızı uyarıyla "Tehlikeli bölge" başlığının altında kalır.
 */
@Composable
private fun AccountSessionCard(vm: AccountViewModel, enabled: Boolean) {
    val colors = NeuTheme.colors
    var ask by remember { mutableStateOf(false) }
    NeuSurface(modifier = Modifier.fillMaxWidth().testTag("account_session_card"), elevation = 6.dp) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SectionHeader(Icons.AutoMirrored.Filled.Logout, stringResource(R.string.account_session_title))
            Text(stringResource(R.string.account_sign_out_hint), style = MaterialTheme.typography.bodySmall, color = colors.contentMuted)
            NeuButton(
                stringResource(R.string.account_sign_out), { ask = true }, Modifier.fillMaxWidth().testTag("account_screen_sign_out"),
                enabled = enabled, icon = Icons.AutoMirrored.Filled.Logout, contentColor = colors.accent,
            )
        }
    }
    if (ask) SignOutConfirm(vm) { ask = false }
}

/** İlk girişte doğum tarihi penceresi. */
@Composable
fun AccountDialogs(vm: AccountViewModel) {
    val state by vm.state.collectAsState()
    // v40 giriş başarılı/başarısız sonuç penceresi
    SignInResultHost(vm, state.signInOutcome)
    // v57 e-posta ve şifreyle giriş penceresi
    EmailAuthSheet(vm)
    // v59 K15 girişte çakışan yöntemi hesaba bağlama önerisi (sonuç penceresi kapandıktan sonra)
    val offer = state.linkOffer
    if (offer != null && state.signInOutcome == null) LinkOfferDialog(offer.method, vm::confirmLinkOffer, vm::declineLinkOffer)
    state.pendingBirth?.let { pending ->
        BirthDateDialog(
            title = stringResource(R.string.birth_date_title),
            text = stringResource(R.string.birth_date_text, pending.displayName ?: pending.email.orEmpty()),
            initial = null,
            error = state.message == R.string.birth_date_invalid,
            onConfirm = { vm.completeBirth(it, LegalTexts.VERSION) },
            onDismiss = vm::cancelBirth,
            // v36 hesap açılırken kullanım şartları ve KVKK aydınlatma metni onaylanır
            consent = true,
        )
    }
}

/**
 * Gün / ay / yıl alanlarıyla doğum tarihi (geçerli ve bugünden ileri olmayan tarih). Alttan açılan pencere: yazı
 * alanları klavyeyle birlikte rahat kullanılır.
 */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun BirthDateDialog(
    title: String, text: String, initial: LocalDate?, error: Boolean, onConfirm: (LocalDate) -> Unit, onDismiss: () -> Unit,
    /** v36 hesap açılışı: Kullanım Şartları ve KVKK Aydınlatma Metni onaylanmadan kaydedilemez. */
    consent: Boolean = false,
) {
    val colors = NeuTheme.colors
    var day by rememberSaveable { mutableStateOf(initial?.dayOfMonth?.toString().orEmpty()) }
    var month by rememberSaveable { mutableStateOf(initial?.monthValue?.toString().orEmpty()) }
    var year by rememberSaveable { mutableStateOf(initial?.year?.toString().orEmpty()) }
    var termsOk by rememberSaveable { mutableStateOf(false) }
    var kvkkOk by rememberSaveable { mutableStateOf(false) }
    var reading by rememberSaveable { mutableStateOf<LegalTexts.Doc?>(null) }
    val parsed = parseBirthDate(day, month, year)
    val accepted = !consent || (termsOk && kvkkOk)
    NeuSheet(onDismiss) {
        Column(
            Modifier.fillMaxWidth().navigationBarsPadding().verticalScroll(rememberScrollState())
                .padding(start = 22.dp, end = 22.dp, bottom = 24.dp).testTag("birth_date_dialog"),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(Icons.Filled.Cake, null, tint = colors.accent)
                Text(title, style = MaterialTheme.typography.headlineSmall)
            }
            Text(text, style = MaterialTheme.typography.bodyMedium, color = colors.contentMuted)
            BirthDateFields(day, month, year, { day = it }, { month = it }, { year = it })
            if (error || (year.length == 4 && parsed == null)) {
                Text(stringResource(R.string.birth_date_invalid), style = MaterialTheme.typography.bodySmall, color = colors.danger)
            }
            if (consent) {
                Column(Modifier.fillMaxWidth().testTag("consent_box"), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    ConsentRow(
                        termsOk, { termsOk = it }, stringResource(R.string.consent_terms_text), stringResource(R.string.consent_terms_link),
                        onOpen = { reading = LegalTexts.Doc.TERMS }, tag = "consent_terms",
                    )
                    ConsentRow(
                        kvkkOk, { kvkkOk = it }, stringResource(R.string.consent_kvkk_text), stringResource(R.string.consent_kvkk_link),
                        onOpen = { reading = LegalTexts.Doc.KVKK }, tag = "consent_kvkk",
                    )
                    if (!accepted) Text(stringResource(R.string.consent_required), style = MaterialTheme.typography.bodySmall, color = colors.contentMuted)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                NeuButton(stringResource(R.string.cancel_button), onDismiss, Modifier.weight(1f).testTag("birth_date_cancel"))
                NeuButton(
                    stringResource(if (consent) R.string.consent_create_account else R.string.save_button), { if (accepted) parsed?.let(onConfirm) },
                    Modifier.weight(1f).testTag("birth_date_ok"), primary = true, enabled = parsed != null && accepted,
                )
            }
        }
    }
    reading?.let { doc -> LegalTextSheet(doc) { reading = null } }
}

@Composable
private fun BirthDateFields(
    day: String, month: String, year: String, onDay: (String) -> Unit, onMonth: (String) -> Unit, onYear: (String) -> Unit,
    tagPrefix: String = "birth",
) {
    val numeric = KeyboardOptions(keyboardType = KeyboardType.Number)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        NeuTextField(day, { onDay(it.filter(Char::isDigit).take(2)) }, stringResource(R.string.birth_day), Modifier.weight(1f), keyboardOptions = numeric, fieldModifier = Modifier.testTag("${tagPrefix}_day"))
        NeuTextField(month, { onMonth(it.filter(Char::isDigit).take(2)) }, stringResource(R.string.birth_month), Modifier.weight(1f), keyboardOptions = numeric, fieldModifier = Modifier.testTag("${tagPrefix}_month"))
        NeuTextField(year, { onYear(it.filter(Char::isDigit).take(4)) }, stringResource(R.string.birth_year), Modifier.weight(1.4f), keyboardOptions = numeric, fieldModifier = Modifier.testTag("${tagPrefix}_year"))
    }
}

/** Geçerli doğum tarihi (1900'den bugüne) ya da null. */
fun parseBirthDate(day: String, month: String, year: String): LocalDate? = runCatching {
    val d = LocalDate.of(year.toInt(), month.toInt(), day.toInt())
    d.takeIf { it.year >= 1900 && !it.isAfter(LocalDate.now()) }
}.getOrNull()

/** v33 Ayarlar'da sunucu eşitleme durumu: bekleyen işler, katalog sürümü ve son denetim; "Şimdi eşitle". */
@Composable
fun SyncStatusCard(vm: AccountViewModel) {
    val colors = NeuTheme.colors
    val pending by vm.pendingCount.collectAsState()
    val online by vm.online.collectAsState()
    NeuSurface(modifier = Modifier.fillMaxWidth().testTag("sync_card"), elevation = 6.dp) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Icon(Icons.Filled.CloudSync, null, tint = colors.accent)
                Text(stringResource(R.string.sync_title), style = MaterialTheme.typography.titleMedium)
            }
            Text(stringResource(R.string.sync_text), style = MaterialTheme.typography.bodySmall, color = colors.contentMuted)
            Text(
                if (pending > 0) stringResource(R.string.sync_pending, pending) else stringResource(R.string.sync_nothing_pending),
                style = MaterialTheme.typography.bodyMedium, color = if (pending > 0) colors.accent else colors.contentMuted,
                modifier = Modifier.testTag("sync_pending"),
            )
            val last = vm.catalogLastCheck
            Text(
                stringResource(
                    R.string.sync_catalog, vm.catalogVersion,
                    if (last > 0) DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date(last)) else stringResource(R.string.sync_never),
                ),
                style = MaterialTheme.typography.bodySmall, color = colors.contentMuted,
            )
            if (!online) Text(stringResource(R.string.sync_offline), style = MaterialTheme.typography.bodySmall, color = colors.danger)
            // v43 elle eşitleme kaldırıldı: eşitleme her zaman kendiliğinden
        }
    }
}

/**
 * v33 Hesap ayarları; v34 düzen: profil başlığı, düzenlenebilir bilgiler (ad, soyad, doğum tarihi), Google'dan alınan
 * bilgiler yazı alanlarıyla aynı boyda salt okunur kutularda, Google'dan yenile ve en altta **Hesabı sil** (onay metni
 * yazılarak). Hesabı değiştir kaldırıldı. Yalnız internet varken kullanılır.
 */
@Composable
fun AccountSettingsScreen(onBack: () -> Unit, vm: AccountViewModel) {
    val colors = NeuTheme.colors
    val user by vm.user.collectAsState()
    val active by vm.active.collectAsState()
    val online by vm.online.collectAsState()
    val state by vm.state.collectAsState()
    val context = LocalContext.current
    val snackbar = remember { SnackbarHostState() }
    val messageText = state.message?.let { stringResource(it) }
    var deleteOpen by rememberSaveable { mutableStateOf(false) }
    // Silindiyse (ya da girişsizken) "hesabın silindi" paneli kalır
    var showDeleted by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(state.deleted) {
        if (state.deleted) { deleteOpen = false; showDeleted = true; vm.consumeDeleted() }
    }
    LaunchedEffect(state.message) {
        if (messageText != null) { snackbar.showSnackbar(messageText); vm.consumeMessage() }
    }
    // v59 C15 form kayıtlı bilgilerle; kaydedilmemiş değişiklik varken çıkışta uyarı
    val form by vm.form.collectAsState()
    val original by vm.formOriginal.collectAsState()
    LaunchedEffect(active?.id, active?.givenName, active?.familyName, active?.birthDate, active?.email) { vm.syncForm(active) }
    val dirty = active != null && com.karapp.drawguidance.data.account.AccountEdit.dirty(original, form)
    var leaveAsk by rememberSaveable { mutableStateOf(false) }
    val back: () -> Unit = { if (dirty) leaveAsk = true else onBack() }
    androidx.activity.compose.BackHandler(enabled = dirty) { leaveAsk = true }
    if (leaveAsk) {
        UnsavedChangesDialog(
            saving = state.busy,
            onSave = { vm.saveAll { ok -> if (ok) { leaveAsk = false; onBack() } else leaveAsk = false } },
            onLeave = { leaveAsk = false; vm.resetForm(); onBack() },
            onStay = { leaveAsk = false },
        )
    }
    Scaffold(
        containerColor = colors.background,
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            NeuTopBar(
                title = stringResource(R.string.account_settings),
                navigation = { NeuIconButton(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back), back) },
            )
        },
        bottomBar = {
            // v59 C15 değişiklik varken altta kaydet/vazgeç çubuğu
            if (dirty) SaveBar(saving = state.busy, enabled = online, onSave = { vm.saveAll() }, onDiscard = vm::resetForm)
        },
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(20.dp)
                .wrapContentWidth(Alignment.CenterHorizontally).widthIn(max = 640.dp).testTag("account_screen"),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            val u = active ?: user
            if (!online) {
                Text(stringResource(R.string.account_offline), style = MaterialTheme.typography.bodyMedium, color = colors.danger, modifier = Modifier.testTag("account_offline"))
            }
            if (u == null || active == null) {
                if (showDeleted) {
                    NeuSurface(modifier = Modifier.fillMaxWidth().testTag("account_deleted_panel"), elevation = 6.dp) {
                        Row(Modifier.padding(18.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                            Icon(Icons.Filled.CheckCircle, null, tint = colors.accent, modifier = Modifier.size(28.dp))
                            Column(Modifier.weight(1f)) {
                                Text(stringResource(R.string.account_deleted_title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                Text(stringResource(R.string.account_deleted_text), style = MaterialTheme.typography.bodySmall, color = colors.contentMuted)
                            }
                        }
                    }
                }
                // Hesap bağlı değil: Google hesabıyla giriş (hesap seçici açılır)
                Text(stringResource(R.string.account_signin_text), style = MaterialTheme.typography.bodyMedium, color = colors.contentMuted)
                if (vm.googleAvailable || !vm.emailAvailable) GoogleSignInButton(
                    { context.findActivity()?.let { vm.signIn(it) } },
                    Modifier.fillMaxWidth().testTag("account_screen_sign_in"), enabled = online && vm.available && !state.busy,
                )
                if (vm.appleAvailable) AppleSignInButton(
                    { context.findActivity()?.let { vm.signIn(it, SignInMethod.APPLE) } },
                    Modifier.fillMaxWidth().testTag("account_screen_sign_in_apple"), enabled = online && vm.appleAvailable && !state.busy,
                )
                EmailSignInButton(vm, Modifier.fillMaxWidth().testTag("account_screen_sign_in_email"), enabled = online && !state.busy)
                AccountDialogs(vm)
                return@Column
            }
            // v59 C15 profil başlığı: halkalı fotoğraf, ad, e-posta ve giriş yöntemi rozeti
            val method = remember(u.id) { vm.method() }
            NeuSurface(modifier = Modifier.fillMaxWidth().testTag("account_header"), elevation = 6.dp) {
                Row(Modifier.padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
                    RingAvatar(u, 64.dp)
                    Spacer(Modifier.width(16.dp))
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(AccountViewModel.nameOf(u), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(u.email.orEmpty(), style = MaterialTheme.typography.bodySmall, color = colors.contentMuted, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                            if (u.emailVerified) Icon(Icons.Filled.Verified, stringResource(R.string.account_email_verified), tint = colors.accent, modifier = Modifier.size(14.dp))
                        }
                        MethodBadge(method)
                    }
                }
            }
            // v57 e-posta/şifre hesabında doğrulanmamış e-posta (ilk girişte ve sonradan e-postayla doğrulama; Google ve
            // Apple girişlerinde yok)
            if (!u.emailVerified && !u.email.isNullOrBlank() && vm.isPasswordUser()) EmailVerifyCard(vm, enabled = online && !state.busy)
            // v59 C15 giriş yöntemine göre bilgi kartı
            ProviderInfoCard(u, method, vm, enabled = online && !state.busy)
            // v59 K15 bağlı giriş yöntemleri: Google, Apple ve e-posta/şifre aynı hesapta
            LinkedMethodsCard(vm, enabled = online && !state.busy)
            // v59 C15 düzenlenebilir bilgiler: tek "Değişiklikleri kaydet" ile toplu
            AccountFormCard(vm, passwordUser = method == SignInMethod.EMAIL || vm.isPasswordUser(), enabled = online && !state.busy)
            // v37 oturum: çıkış yap (geri alınabilir; silmeden ayrı kart)
            AccountSessionCard(vm, enabled = !state.busy)
            // Tehlikeli bölge: hesabı sil (çıkıştan geniş boşluk ve ayraçla ayrılır)
            Spacer(Modifier.size(14.dp))
            Row(Modifier.fillMaxWidth().testTag("account_danger_zone"), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(Modifier.weight(1f).height(1.dp).background(colors.danger.copy(alpha = 0.35f)))
                Text(stringResource(R.string.account_danger_zone), style = MaterialTheme.typography.labelMedium, color = colors.danger, fontWeight = FontWeight.SemiBold)
                Box(Modifier.weight(1f).height(1.dp).background(colors.danger.copy(alpha = 0.35f)))
            }
            NeuSurface(modifier = Modifier.fillMaxWidth(), elevation = 4.dp, inset = true) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(Icons.Filled.WarningAmber, null, tint = colors.danger)
                        Text(stringResource(R.string.account_delete), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = colors.danger)
                    }
                    Text(stringResource(R.string.account_delete_short), style = MaterialTheme.typography.bodySmall, color = colors.contentMuted)
                    NeuButton(
                        stringResource(R.string.account_delete), { deleteOpen = true },
                        Modifier.fillMaxWidth().testTag("account_delete"), enabled = online && !state.busy,
                        icon = Icons.Filled.DeleteForever, contentColor = colors.danger,
                    )
                }
            }
            AccountDialogs(vm)
        }
    }
    if (deleteOpen) {
        DeleteAccountSheet(
            deleting = state.deleting,
            askPassword = vm.isPasswordUser(),
            onDelete = { pw -> context.findActivity()?.let { vm.deleteAccount(it, pw) } },
            onDismiss = { if (!state.deleting) deleteOpen = false },
        )
    }
}

/** Uzun kimliklerin kısaltılmışı: baştan 6, sondan 4 karakter. */
internal fun shortId(id: String): String = if (id.length <= 14) id else id.take(6) + "…" + id.takeLast(4)

@Composable
private fun SectionHeader(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Icon(icon, null, tint = NeuTheme.colors.accent, modifier = Modifier.size(20.dp))
        Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun StatusPill(text: String, good: Boolean) {
    val colors = NeuTheme.colors
    val tint = if (good) Color(0xFF16A34A) else colors.danger
    Row(
        Modifier.clip(CircleShape).background(tint.copy(alpha = 0.12f)).padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Icon(if (good) Icons.Filled.Verified else Icons.Filled.ErrorOutline, null, tint = tint, modifier = Modifier.size(14.dp))
        Text(text, style = MaterialTheme.typography.labelSmall, color = tint, fontWeight = FontWeight.SemiBold)
    }
}

/** v34 onay metni [phrase] mi (baştaki/sondaki boşluklar ve büyük/küçük harf önemsiz; dile göre küçük harf). */
fun deletePhraseMatches(input: String, phrase: String, locale: Locale): Boolean {
    if (input.isBlank()) return false
    // Dilin küçük harf kuralı (ör. Türkçede I → ı) ve Türkçe kural: ikisinden biri tutarsa onaylanır
    return listOf(locale, Locale.forLanguageTag("tr"), Locale.ROOT).any { l ->
        fun norm(s: String) = s.trim().replace(Regex("\\s+"), " ").lowercase(l)
        norm(input) == norm(phrase)
    }
}

/**
 * v34 hesabı silme penceresi: neyin silineceği yazar; silme düğmesi yalnız onay metni ("hesabımı silmek istiyorum")
 * aynen yazılınca açılır. Silerken yazı (sonsuz dönen gösterge yok).
 */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun DeleteAccountSheet(deleting: Boolean, onDelete: (password: String?) -> Unit, onDismiss: () -> Unit, askPassword: Boolean = false) {
    val colors = NeuTheme.colors
    val phrase = stringResource(R.string.account_delete_phrase)
    var typed by rememberSaveable { mutableStateOf("") }
    val config = androidx.compose.ui.platform.LocalConfiguration.current
    val locale = androidx.core.os.ConfigurationCompat.getLocales(config)[0] ?: Locale.getDefault()
    // v57 e-posta/şifre hesabında şifre yeniden sorulur
    var password by rememberSaveable { mutableStateOf("") }
    val ok = deletePhraseMatches(typed, phrase, locale) && (!askPassword || password.isNotEmpty())
    NeuSheet(onDismiss) {
        Column(
            Modifier.fillMaxWidth().navigationBarsPadding().verticalScroll(rememberScrollState())
                .padding(start = 22.dp, end = 22.dp, bottom = 24.dp).testTag("account_delete_sheet"),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(Modifier.size(44.dp).clip(CircleShape).background(colors.danger.copy(alpha = 0.12f)), contentAlignment = Alignment.Center) {
                    Icon(Icons.Filled.DeleteForever, null, tint = colors.danger)
                }
                Text(stringResource(R.string.account_delete_title), style = MaterialTheme.typography.headlineSmall)
            }
            Text(stringResource(R.string.account_delete_text), style = MaterialTheme.typography.bodyMedium, color = colors.contentMuted)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(R.string.account_delete_item_server, R.string.account_delete_item_firebase, R.string.account_delete_item_device, R.string.account_delete_item_pending).forEach {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(Modifier.size(6.dp).clip(CircleShape).background(colors.danger))
                        Text(stringResource(it), style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
            Text(stringResource(R.string.account_delete_keeps), style = MaterialTheme.typography.bodySmall, color = colors.contentMuted)
            Text(stringResource(R.string.account_delete_type), style = MaterialTheme.typography.bodyMedium)
            NeuSurface(modifier = Modifier.fillMaxWidth(), elevation = 3.dp, inset = true) {
                Text(
                    phrase, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = colors.danger,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp).testTag("account_delete_phrase"),
                )
            }
            NeuTextField(
                typed, { typed = it.take(80) }, stringResource(R.string.account_delete_input_label), Modifier.fillMaxWidth(),
                placeholder = phrase, fieldModifier = Modifier.testTag("account_delete_input"),
                isError = typed.isNotBlank() && !ok,
                supportingText = if (typed.isNotBlank() && !ok) stringResource(R.string.account_delete_mismatch) else null,
            )
            if (askPassword) PasswordField(password, { password = it }, stringResource(R.string.v57_delete_password), "account_delete_password", Modifier.fillMaxWidth())
            if (deleting) {
                Text(stringResource(R.string.account_deleting), style = MaterialTheme.typography.bodyMedium, color = colors.danger, modifier = Modifier.testTag("account_deleting"))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                NeuButton(stringResource(R.string.cancel_button), onDismiss, Modifier.weight(1f).testTag("account_delete_cancel"), enabled = !deleting)
                NeuButton(
                    stringResource(R.string.account_delete_confirm), { onDelete(if (askPassword) password else null) }, Modifier.weight(1f).testTag("account_delete_confirm"),
                    enabled = ok && !deleting, icon = Icons.Filled.DeleteForever, contentColor = colors.danger,
                )
            }
        }
    }
}

/** v34 Google "G" işareti (kodla çizilir; dört renkli yay ve yatay çubuk). */
@Composable
fun GoogleMark(size: Dp, modifier: Modifier = Modifier) {
    androidx.compose.foundation.Canvas(modifier.size(size)) {
        val w = this.size.minDimension
        val stroke = w * 0.2f
        val inset = stroke / 2f
        val arc = androidx.compose.ui.geometry.Size(w - stroke, w - stroke)
        val tl = androidx.compose.ui.geometry.Offset(inset, inset)
        val style = androidx.compose.ui.graphics.drawscope.Stroke(stroke)
        drawArc(Color(0xFFEA4335), 198f, 119f, false, tl, arc, style = style)
        drawArc(Color(0xFFFBBC05), 143f, 58f, false, tl, arc, style = style)
        drawArc(Color(0xFF34A853), 42f, 104f, false, tl, arc, style = style)
        drawArc(Color(0xFF4285F4), -2f, 47f, false, tl, arc, style = style)
        drawRect(Color(0xFF4285F4), topLeft = androidx.compose.ui.geometry.Offset(w * 0.5f, w * 0.5f - stroke / 2f), size = androidx.compose.ui.geometry.Size(w * 0.5f, stroke))
    }
}

/** v34 Google ile giriş düğmesi: beyaz daire içinde G işareti ve yazı (birincil renk). */
@Composable
fun GoogleSignInButton(onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, text: String = stringResource(R.string.account_signin_google)) {
    val colors = NeuTheme.colors
    Row(
        modifier.clip(CircleShape)
            .background(if (enabled) Brush.linearGradient(listOf(colors.gradientStart, colors.gradientEnd)) else Brush.linearGradient(listOf(colors.contentMuted.copy(alpha = 0.35f), colors.contentMuted.copy(alpha = 0.35f))))
            .clickable(enabled = enabled, role = androidx.compose.ui.semantics.Role.Button, onClick = onClick)
            .padding(start = 6.dp, end = 18.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Box(Modifier.size(34.dp).clip(CircleShape).background(Color.White), contentAlignment = Alignment.Center) { GoogleMark(18.dp) }
        Spacer(Modifier.width(12.dp))
        Text(text, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/**
 * Apple ile giriş düğmesi: Apple'ın kurallarına uygun siyah zemin, beyaz Apple işareti ve "Apple ile giriş yap"
 * (Google düğmesiyle aynı boy ve köşe yuvarlaklığı).
 */
@Composable
fun AppleSignInButton(onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, text: String = stringResource(R.string.account_signin_apple)) {
    val colors = NeuTheme.colors
    Row(
        modifier.clip(CircleShape)
            .background(if (enabled) Color.Black else colors.contentMuted.copy(alpha = 0.35f))
            .clickable(enabled = enabled, role = androidx.compose.ui.semantics.Role.Button, onClick = onClick)
            .padding(start = 6.dp, end = 18.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Box(Modifier.size(34.dp), contentAlignment = Alignment.Center) { AppleMark(20.dp) }
        Spacer(Modifier.width(12.dp))
        Text(text, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** Apple işareti (beyaz, vektör; Apple'ın giriş düğmesi yönergelerindeki logo biçimi). */
@Composable
fun AppleMark(size: Dp, tint: Color = Color.White) {
    val path = remember {
        androidx.compose.ui.graphics.vector.PathParser().parsePathString(APPLE_LOGO_PATH).toPath()
    }
    androidx.compose.foundation.Canvas(Modifier.size(size)) {
        // Yol 0..24 kutusunda çizilmiştir
        val k = this.size.minDimension / 24f
        scale(k, k, pivot = androidx.compose.ui.geometry.Offset.Zero) { drawPath(path, tint) }
    }
}

// Apple işareti (Simple Icons, CC0; 24x24 kutu)
private const val APPLE_LOGO_PATH =
    "M12.152 6.896c-.948 0-2.415-1.078-3.96-1.04-2.04.027-3.91 1.183-4.961 3.014-2.117 3.675-.546 9.103 1.519 12.09 " +
    "1.013 1.454 2.208 3.09 3.792 3.039 1.52-.065 2.09-.987 3.935-.987 1.831 0 2.35.987 3.96.948 1.637-.026 2.676-1.48 " +
    "3.676-2.948 1.156-1.688 1.636-3.325 1.662-3.415-.039-.013-3.182-1.221-3.22-4.857-.026-3.04 2.48-4.494 2.597-4.559 " +
    "-1.429-2.09-3.623-2.324-4.39-2.376-2-.156-3.675 1.09-4.61 1.09zM15.53 3.83c.843-1.012 1.4-2.427 1.245-3.83 " +
    "-1.207.052-2.662.805-3.532 1.818-.78.896-1.454 2.338-1.273 3.714 1.338.104 2.715-.688 3.559-1.701"

/** v34 gradyan halkalı profil fotoğrafı (ana sayfa ve hesap ayarları). */
@Composable
fun RingAvatar(user: LocalUserEntity, size: Dp, modifier: Modifier = Modifier, background: Color = NeuTheme.colors.background) {
    val c = NeuTheme.colors
    val ring = Brush.sweepGradient(listOf(c.gradientStart, c.gradientEnd, BrandColors.Rose, BrandColors.Amber, c.gradientStart))
    Box(
        modifier.size(size).clip(CircleShape).background(ring).padding(2.5.dp).clip(CircleShape)
            .background(background).padding(2.5.dp),
        contentAlignment = Alignment.Center,
    ) {
        ProfileAvatar(user, size - 10.dp)
    }
}

/**
 * v34 ana sayfanın en üstünde giriş önerisi (internet varken ve giriş yapılmamışken): G işareti, kısa başlık ve metin,
 * dokununca doğrudan Google hesap seçici açılır; ilk girişte doğum tarihi sorulur.
 */
@Composable
fun SignInSuggestionCard(vm: AccountViewModel, modifier: Modifier = Modifier) {
    val colors = NeuTheme.colors
    val state by vm.state.collectAsState()
    val context = LocalContext.current
    NeuSurface(modifier = modifier.fillMaxWidth().testTag("home_sign_in_card"), elevation = 8.dp) {
        Box(Modifier.fillMaxWidth()) {
            // Köşede yumuşak marka parıltısı
            Box(
                Modifier.matchParentSize().background(
                    Brush.radialGradient(listOf(colors.gradientEnd.copy(alpha = 0.16f), Color.Transparent), center = androidx.compose.ui.geometry.Offset(40f, 30f), radius = 520f),
                ),
            )
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    // Profil simgesi marka gradyanında; G işareti düğmede
                    Box(
                        Modifier.size(48.dp).clip(CircleShape).background(Brush.linearGradient(listOf(colors.gradientStart, colors.gradientEnd))),
                        contentAlignment = Alignment.Center,
                    ) { Icon(Icons.Filled.Person, null, tint = Color.White, modifier = Modifier.size(28.dp)) }
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(R.string.home_signin_title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(stringResource(R.string.home_signin_text), style = MaterialTheme.typography.bodySmall, color = colors.contentMuted)
                    }
                }
                if (vm.googleAvailable || !vm.emailAvailable) GoogleSignInButton(
                    { context.findActivity()?.let { vm.signIn(it) } },
                    Modifier.fillMaxWidth().testTag("home_sign_in"), enabled = !state.busy && vm.available,
                    text = stringResource(R.string.home_signin_button),
                )
                if (vm.appleAvailable) AppleSignInButton(
                    { context.findActivity()?.let { vm.signIn(it, SignInMethod.APPLE) } },
                    Modifier.fillMaxWidth().testTag("home_sign_in_apple"), enabled = !state.busy && vm.appleAvailable,
                )
                EmailSignInButton(vm, Modifier.fillMaxWidth().testTag("home_sign_in_email"), enabled = !state.busy)
                if (state.busy) Text(stringResource(R.string.account_busy), style = MaterialTheme.typography.bodySmall, color = colors.accent)
                state.message?.takeIf { it != R.string.birth_date_invalid && it != R.string.account_signed_in }?.let {
                    Text(stringResource(it) + (state.detail?.let { d -> "\n" + com.karapp.drawguidance.i18n.I18n.tr(d) } ?: ""), style = MaterialTheme.typography.bodySmall, color = colors.contentMuted, modifier = Modifier.testTag("home_sign_in_message"))
                }
            }
        }
    }
    AccountDialogs(vm)
}

// ---------------------------------------------------------------- v59 C15 hesap ayarları

/** Giriş yöntemi rozeti (Google, Apple, e-posta). */
@Composable
private fun MethodBadge(method: SignInMethod?) {
    val colors = NeuTheme.colors
    val (label, tag) = when (method) {
        SignInMethod.GOOGLE -> R.string.v59_account_method_google to "google"
        SignInMethod.APPLE -> R.string.v59_account_method_apple to "apple"
        SignInMethod.EMAIL -> R.string.v59_account_method_email to "email"
        null -> return
    }
    Row(
        Modifier.background(colors.accent.copy(alpha = 0.12f), RoundedCornerShape(50)).padding(horizontal = 10.dp, vertical = 4.dp)
            .testTag("account_method_$tag"),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        when (method) {
            SignInMethod.GOOGLE -> GoogleMark(14.dp)
            SignInMethod.APPLE -> Box(Modifier.size(16.dp).background(Color.Black, CircleShape), contentAlignment = Alignment.Center) { AppleMark(10.dp) }
            SignInMethod.EMAIL -> Icon(Icons.Filled.Email, null, tint = colors.accent, modifier = Modifier.size(14.dp))
        }
        Text(stringResource(label), style = MaterialTheme.typography.labelMedium, color = colors.accent)
    }
}

/** Apple'ın gizli e-posta iletimi adresi mi. */
internal fun isApplePrivateRelay(email: String?): Boolean = email?.trim()?.lowercase()?.endsWith("@privaterelay.appleid.com") == true

/** Giriş yöntemine göre bilgi kartı: Google hesabı, Apple Kimliği ya da e-posta hesabı. Salt okunur. */
@Composable
private fun ProviderInfoCard(u: LocalUserEntity, method: SignInMethod?, vm: AccountViewModel, enabled: Boolean) {
    val colors = NeuTheme.colors
    val created = u.accountCreatedAt?.let { DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date(it)) } ?: "—"
    NeuSurface(modifier = Modifier.fillMaxWidth().testTag("account_provider_card"), elevation = 5.dp) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                when (method) {
                    SignInMethod.APPLE -> Box(Modifier.size(22.dp).background(Color.Black, CircleShape), contentAlignment = Alignment.Center) { AppleMark(13.dp) }
                    SignInMethod.EMAIL -> Icon(Icons.Filled.Email, null, tint = colors.accent, modifier = Modifier.size(22.dp))
                    else -> GoogleMark(20.dp)
                }
                Text(
                    stringResource(
                        when (method) {
                            SignInMethod.APPLE -> R.string.v59_account_apple_info
                            SignInMethod.EMAIL -> R.string.v59_account_email_info
                            else -> R.string.account_google_info
                        },
                    ),
                    style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold,
                )
            }
            Text(
                stringResource(
                    when (method) {
                        SignInMethod.APPLE -> R.string.v59_account_apple_info_hint
                        SignInMethod.EMAIL -> R.string.v59_account_email_info_hint
                        else -> R.string.account_google_info_hint
                    },
                ),
                style = MaterialTheme.typography.bodySmall, color = colors.contentMuted,
            )
            val email = u.email.orEmpty()
            NeuReadOnlyField(
                stringResource(R.string.account_email),
                if (method == SignInMethod.APPLE && isApplePrivateRelay(email)) stringResource(R.string.v59_account_apple_private_email) + "\n" + email else email.ifEmpty { "—" },
                Modifier.fillMaxWidth().testTag("account_info_email"),
                trailing = {
                    StatusPill(stringResource(if (u.emailVerified) R.string.account_email_verified else R.string.account_email_unverified), good = u.emailVerified)
                },
            )
            if (method == SignInMethod.GOOGLE || method == null) {
                NeuReadOnlyField(
                    stringResource(R.string.account_photo), stringResource(if (u.photoUrl.isNullOrBlank()) R.string.account_photo_none else R.string.account_photo_google),
                    Modifier.fillMaxWidth().testTag("account_info_photo"),
                    leading = { ProfileAvatar(u, 26.dp) },
                )
            }
            NeuReadOnlyField(stringResource(R.string.account_created), created, Modifier.fillMaxWidth().testTag("account_info_created"))
            if (method == SignInMethod.GOOGLE || method == null) {
                NeuButton(stringResource(R.string.account_refresh), vm::refreshFromGoogle, Modifier.fillMaxWidth().testTag("account_refresh"), enabled = enabled, icon = Icons.Filled.Refresh)
            }
        }
    }
}

/** Düzenlenebilir bilgiler: ad, soyad, doğum tarihi; e-posta hesabında e-posta, yeni şifre ve mevcut şifre. */
@Composable
private fun AccountFormCard(vm: AccountViewModel, passwordUser: Boolean, enabled: Boolean) {
    val colors = NeuTheme.colors
    val form by vm.form.collectAsState()
    val original by vm.formOriginal.collectAsState()
    val error by vm.formError.collectAsState()
    NeuSurface(modifier = Modifier.fillMaxWidth().testTag("account_form_card"), elevation = 5.dp) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            SectionHeader(Icons.Filled.Badge, stringResource(R.string.account_personal_title))
            NeuTextField(form.given, { v -> vm.updateForm { it.copy(given = v.take(100)) } }, stringResource(R.string.account_given_name), Modifier.fillMaxWidth(), fieldModifier = Modifier.testTag("account_given"))
            NeuTextField(form.family, { v -> vm.updateForm { it.copy(family = v.take(100)) } }, stringResource(R.string.account_family_name), Modifier.fillMaxWidth(), fieldModifier = Modifier.testTag("account_family"))
            Text(stringResource(R.string.birth_date_label), style = MaterialTheme.typography.labelMedium, color = colors.contentMuted)
            BirthDateFields(form.day, form.month, form.year, { v -> vm.updateForm { it.copy(day = v) } }, { v -> vm.updateForm { it.copy(month = v) } }, { v -> vm.updateForm { it.copy(year = v) } }, tagPrefix = "account_birth")
            if (form.year.length == 4 && com.karapp.drawguidance.data.account.AccountEdit.parseBirth(form.day, form.month, form.year) == null) {
                Text(stringResource(R.string.birth_date_invalid), style = MaterialTheme.typography.bodySmall, color = colors.danger)
            }
            if (passwordUser) {
                Spacer(Modifier.size(4.dp))
                SectionHeader(Icons.Filled.Lock, stringResource(R.string.v59_account_security))
                NeuTextField(form.email, { v -> vm.updateForm { it.copy(email = v.trim().take(200)) } }, stringResource(R.string.account_email), Modifier.fillMaxWidth(), fieldModifier = Modifier.testTag("account_email_field"))
                PasswordField(form.newPassword, { v -> vm.updateForm { it.copy(newPassword = v) } }, stringResource(R.string.v59_account_new_password), "account_new_password")
                PasswordField(form.confirmPassword, { v -> vm.updateForm { it.copy(confirmPassword = v) } }, stringResource(R.string.v59_account_confirm_password), "account_confirm_password")
                Text(stringResource(R.string.v59_account_password_hint), style = MaterialTheme.typography.bodySmall, color = colors.contentMuted)
                val needs = form.email.trim().lowercase() != original.email.trim().lowercase() || form.newPassword.isNotEmpty() || form.confirmPassword.isNotEmpty()
                if (needs) PasswordField(form.currentPassword, { v -> vm.updateForm { it.copy(currentPassword = v) } }, stringResource(R.string.v59_account_current_password), "account_current_password")
            }
            error?.let { Text(stringResource(it), style = MaterialTheme.typography.bodySmall, color = colors.danger, modifier = Modifier.testTag("account_form_error")) }
            val dirty = com.karapp.drawguidance.data.account.AccountEdit.dirty(original, form)
            NeuButton(
                stringResource(R.string.v59_account_save_changes), { vm.saveAll() },
                Modifier.fillMaxWidth().testTag("account_save"), primary = true, enabled = enabled && dirty,
            )
        }
    }
}

@Composable
private fun PasswordField(value: String, onChange: (String) -> Unit, label: String, tag: String) {
    var visible by rememberSaveable(tag) { mutableStateOf(false) }
    NeuTextField(
        value, { onChange(it.take(128)) }, label, Modifier.fillMaxWidth(), fieldModifier = Modifier.testTag(tag),
        visualTransformation = if (visible) androidx.compose.ui.text.input.VisualTransformation.None else androidx.compose.ui.text.input.PasswordVisualTransformation(),
        trailing = { NeuIconButton(if (visible) Icons.Filled.VisibilityOff else Icons.Filled.Visibility, label, { visible = !visible }) },
    )
}

/** Değişiklik varken altta duran kaydet/vazgeç çubuğu. */
@Composable
private fun SaveBar(saving: Boolean, enabled: Boolean, onSave: () -> Unit, onDiscard: () -> Unit) {
    val colors = NeuTheme.colors
    NeuSurface(modifier = Modifier.fillMaxWidth().navigationBarsPadding().testTag("account_save_bar"), elevation = 10.dp) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.v59_account_unsaved_badge), style = MaterialTheme.typography.labelMedium, color = colors.contentMuted)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                NeuButton(stringResource(R.string.v59_account_discard), onDiscard, Modifier.weight(1f).testTag("account_discard"), enabled = !saving)
                NeuButton(stringResource(R.string.v59_account_save_changes), onSave, Modifier.weight(1f).testTag("account_save_bar_save"), primary = true, enabled = enabled && !saving)
            }
        }
    }
}

/** Kaydedilmemiş değişiklikle çıkışta uyarı. */
@Composable
private fun UnsavedChangesDialog(saving: Boolean, onSave: () -> Unit, onLeave: () -> Unit, onStay: () -> Unit) {
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onStay,
        containerColor = NeuTheme.colors.background,
        modifier = Modifier.testTag("account_unsaved_dialog"),
        title = { Text(stringResource(R.string.v59_account_unsaved_title)) },
        text = { Text(stringResource(R.string.v59_account_unsaved_text)) },
        confirmButton = {
            androidx.compose.material3.TextButton(onSave, enabled = !saving, modifier = Modifier.testTag("account_unsaved_save")) { Text(stringResource(R.string.v59_account_unsaved_save)) }
        },
        dismissButton = {
            Row {
                androidx.compose.material3.TextButton(onLeave, enabled = !saving, modifier = Modifier.testTag("account_unsaved_leave")) { Text(stringResource(R.string.v59_account_unsaved_leave)) }
                androidx.compose.material3.TextButton(onStay, modifier = Modifier.testTag("account_unsaved_stay")) { Text(stringResource(R.string.v59_account_unsaved_stay)) }
            }
        },
    )
}

/** v59 K15 yöntemin adı. */
@Composable
internal fun methodLabel(m: SignInMethod): String = stringResource(
    when (m) {
        SignInMethod.GOOGLE -> R.string.v59_account_method_google
        SignInMethod.APPLE -> R.string.v59_account_method_apple
        SignInMethod.EMAIL -> R.string.v59_account_method_email
    },
)

@Composable
private fun MethodMark(m: SignInMethod, size: Dp) {
    when (m) {
        SignInMethod.GOOGLE -> GoogleMark(size)
        SignInMethod.APPLE -> Box(Modifier.size(size + 2.dp).background(Color.Black, CircleShape), contentAlignment = Alignment.Center) { AppleMark(size * 0.62f) }
        SignInMethod.EMAIL -> Icon(Icons.Filled.Email, null, tint = NeuTheme.colors.accent, modifier = Modifier.size(size))
    }
}

/**
 * v59 K15 "Giriş yöntemleri" kartı: bağlı yöntemler (kaldırılabilir, son yöntem hariç) ve eklenebilecekler (Google,
 * Apple, şifre). Hangi yolla girilirse girilsin aynı hesap, aynı çizimler ve aynı Premium.
 */
@Composable
private fun LinkedMethodsCard(vm: AccountViewModel, enabled: Boolean) {
    val colors = NeuTheme.colors
    val context = LocalContext.current
    val st by vm.links.collectAsState()
    LaunchedEffect(Unit) { vm.refreshLinks() }
    var confirmUnlink by remember { mutableStateOf<SignInMethod?>(null) }
    NeuSurface(modifier = Modifier.fillMaxWidth().testTag("account_links_card"), elevation = 5.dp) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SectionHeader(Icons.Filled.Lock, stringResource(R.string.v59_links_title))
            Text(stringResource(R.string.v59_links_hint), style = MaterialTheme.typography.bodySmall, color = colors.contentMuted)
            val rows = SignInMethod.entries.filter { it in st.linked || it in st.available }
            rows.forEach { m ->
                val linked = m in st.linked
                Row(Modifier.fillMaxWidth().testTag("account_link_row_${m.name.lowercase()}"), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    MethodMark(m, 20.dp)
                    Column(Modifier.weight(1f)) {
                        Text(methodLabel(m), style = MaterialTheme.typography.bodyLarge)
                        Text(
                            stringResource(if (linked) R.string.v59_links_linked else R.string.v59_links_not_linked),
                            style = MaterialTheme.typography.labelSmall, color = if (linked) colors.accent else colors.contentMuted,
                            modifier = Modifier.testTag("account_link_state_${m.name.lowercase()}"),
                        )
                    }
                    if (st.busy == m) {
                        androidx.compose.material3.CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                    } else if (linked) {
                        if (com.karapp.drawguidance.data.account.AccountLinks.canUnlink(st.linked, m)) {
                            TextButton({ confirmUnlink = m }, enabled = enabled && st.busy == null, modifier = Modifier.testTag("account_unlink_${m.name.lowercase()}")) {
                                Text(stringResource(R.string.v59_links_remove), color = colors.danger)
                            }
                        }
                    } else {
                        NeuButton(
                            stringResource(if (m == SignInMethod.EMAIL) R.string.v59_links_add_password else R.string.v59_links_connect),
                            {
                                if (m == SignInMethod.EMAIL) vm.openPassword() else context.findActivity()?.let { vm.link(it, m) }
                            },
                            Modifier.testTag("account_link_${m.name.lowercase()}"), enabled = enabled && st.busy == null,
                        )
                    }
                }
            }
            if (st.passwordOpen) AddPasswordInline(vm, st)
            st.error?.let { Text(stringResource(it), style = MaterialTheme.typography.bodySmall, color = colors.danger, modifier = Modifier.testTag("account_links_error")) }
            st.info?.let { Text(stringResource(it), style = MaterialTheme.typography.bodySmall, color = colors.accent, modifier = Modifier.testTag("account_links_info")) }
        }
    }
    confirmUnlink?.let { m ->
        AlertDialog(
            onDismissRequest = { confirmUnlink = null },
            containerColor = colors.background,
            modifier = Modifier.testTag("account_unlink_dialog"),
            title = { Text(stringResource(R.string.v59_unlink_title, methodLabel(m))) },
            text = { Text(stringResource(R.string.v59_unlink_text)) },
            confirmButton = { TextButton({ confirmUnlink = null; vm.unlink(m) }, modifier = Modifier.testTag("account_unlink_confirm")) { Text(stringResource(R.string.v59_links_remove), color = colors.danger) } },
            dismissButton = { TextButton({ confirmUnlink = null }) { Text(stringResource(R.string.cancel_button)) } },
        )
    }
}

/** v59 K15 hesaba şifre ekleme (kartın içinde açılan alan): hesabın e-postasıyla e-posta/şifre girişi açılır. */
@Composable
private fun AddPasswordInline(vm: AccountViewModel, st: LinksUiState) {
    val colors = NeuTheme.colors
    var pw by remember { mutableStateOf("") }
    var pw2 by remember { mutableStateOf("") }
    Column(
        Modifier.fillMaxWidth().background(colors.accent.copy(alpha = 0.06f), RoundedCornerShape(14.dp)).padding(12.dp).testTag("account_add_password"),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(stringResource(R.string.v59_add_password_hint, vm.user.value?.email.orEmpty()), style = MaterialTheme.typography.bodySmall, color = colors.contentMuted)
        PasswordField(pw, { pw = it }, stringResource(R.string.v57_password_label), "account_add_password_1")
        PasswordField(pw2, { pw2 = it }, stringResource(R.string.v57_password_confirm), "account_add_password_2")
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            NeuButton(stringResource(R.string.cancel_button), vm::closePassword, Modifier.weight(1f).testTag("account_add_password_cancel"), enabled = st.busy == null)
            NeuButton(stringResource(R.string.v59_links_add_password), { vm.linkPassword(pw, pw2) }, Modifier.weight(1f).testTag("account_add_password_ok"), primary = true, enabled = st.busy == null)
        }
    }
}

/** v59 K15 girişte çakışan yöntemi bu hesaba bağlama önerisi (onay şart). */
@Composable
private fun LinkOfferDialog(method: SignInMethod, onConfirm: () -> Unit, onDecline: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDecline,
        containerColor = NeuTheme.colors.background,
        modifier = Modifier.testTag("account_link_offer"),
        icon = { MethodMark(method, 24.dp) },
        title = { Text(stringResource(R.string.v59_link_offer_title, methodLabel(method))) },
        text = { Text(stringResource(R.string.v59_link_offer_text, methodLabel(method))) },
        confirmButton = { TextButton(onConfirm, modifier = Modifier.testTag("account_link_offer_ok")) { Text(stringResource(R.string.v59_links_connect)) } },
        dismissButton = { TextButton(onDecline, modifier = Modifier.testTag("account_link_offer_no")) { Text(stringResource(R.string.v59_link_offer_no)) } },
    )
}
