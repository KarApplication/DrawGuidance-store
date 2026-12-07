package com.karapp.drawguidance.ui.screens.account

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.MarkEmailUnread
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.karapp.drawguidance.R
import com.karapp.drawguidance.ui.components.NeuButton
import com.karapp.drawguidance.ui.components.NeuSheet
import com.karapp.drawguidance.ui.components.NeuSurface
import com.karapp.drawguidance.ui.components.NeuTextField
import com.karapp.drawguidance.ui.i18n.Text
import com.karapp.drawguidance.ui.theme.NeuTheme

/** v57 "E-posta ile giriş yap" düğmesi (Google ve Apple düğmelerinin altında); e-posta penceresini açar. */
@Composable
fun EmailSignInButton(vm: AccountViewModel, modifier: Modifier = Modifier, enabled: Boolean = true) {
    if (!vm.emailAvailable) return
    NeuButton(stringResource(R.string.v57_email_sign_in), vm::openEmail, modifier, enabled = enabled, icon = Icons.Filled.Email)
}

/** v57 şifre alanı: göster/gizle düğmeli. */
@Composable
fun PasswordField(value: String, onChange: (String) -> Unit, label: String, tag: String, modifier: Modifier = Modifier, error: Boolean = false, supporting: String? = null) {
    var visible by rememberSaveable { mutableStateOf(false) }
    NeuTextField(
        value, { onChange(it.take(128)) }, label, modifier,
        isError = error, supportingText = supporting,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
        fieldModifier = Modifier.testTag(tag),
        visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
        trailing = {
            IconButton({ visible = !visible }, Modifier.size(36.dp).testTag("${tag}_toggle")) {
                Icon(
                    if (visible) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                    stringResource(if (visible) R.string.v57_password_hide else R.string.v57_password_show),
                    tint = NeuTheme.colors.contentMuted,
                )
            }
        },
    )
}

/**
 * v57 e-posta ve şifreyle giriş penceresi: "Giriş yap" / "Hesap oluştur" sekmeleri, e-posta, şifre (en az 8 karakter,
 * göster/gizle), hesap oluştururken şifre tekrarı, "Şifremi unuttum" (Firebase sıfırlama e-postası). Kayıt, şifre
 * saklama ve doğrulama Firebase Authentication'dadır; şifre sunucumuza hiç gelmez.
 */
@Composable
fun EmailAuthSheet(vm: AccountViewModel) {
    val state by vm.email.collectAsState()
    if (!state.open) return
    val colors = NeuTheme.colors
    var create by rememberSaveable { mutableStateOf(false) }
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var confirm by rememberSaveable { mutableStateOf("") }
    NeuSheet(vm::closeEmail) {
        Column(
            Modifier.fillMaxWidth().navigationBarsPadding().verticalScroll(rememberScrollState())
                .padding(start = 22.dp, end = 22.dp, bottom = 24.dp).testTag("email_sheet"),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(Modifier.size(44.dp).clip(RoundedCornerShape(22.dp)).background(colors.accent.copy(alpha = 0.12f)), contentAlignment = Alignment.Center) {
                    Icon(Icons.Filled.Email, null, tint = colors.accent)
                }
                Text(stringResource(R.string.v57_email_title), style = MaterialTheme.typography.headlineSmall)
            }
            // Sekmeler
            NeuSurface(modifier = Modifier.fillMaxWidth(), elevation = 3.dp, inset = true) {
                Row(Modifier.padding(4.dp)) {
                    listOf(false to R.string.v57_email_tab_sign_in, true to R.string.v57_email_tab_create).forEach { (c, label) ->
                        val sel = create == c
                        Box(
                            Modifier.weight(1f).clip(RoundedCornerShape(12.dp))
                                .background(if (sel) colors.accent.copy(alpha = 0.16f) else androidx.compose.ui.graphics.Color.Transparent)
                                .clickable(enabled = !state.busy) { create = c }
                                .testTag(if (c) "email_tab_create" else "email_tab_sign_in")
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(stringResource(label), style = MaterialTheme.typography.labelLarge, fontWeight = if (sel) FontWeight.SemiBold else FontWeight.Normal, color = if (sel) colors.accent else colors.contentMuted)
                        }
                    }
                }
            }
            NeuTextField(
                email, { email = it.take(254) }, stringResource(R.string.v57_email_label), Modifier.fillMaxWidth(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
                fieldModifier = Modifier.testTag("email_input"),
            )
            PasswordField(
                password, { password = it }, stringResource(R.string.v57_password_label), "email_password", Modifier.fillMaxWidth(),
                supporting = if (create) stringResource(R.string.v57_password_rule) else null,
            )
            if (create) {
                PasswordField(
                    confirm, { confirm = it }, stringResource(R.string.v57_password_confirm), "email_password_confirm", Modifier.fillMaxWidth(),
                    error = confirm.isNotEmpty() && confirm != password,
                    supporting = if (confirm.isNotEmpty() && confirm != password) stringResource(R.string.v57_password_mismatch) else null,
                )
                Text(stringResource(R.string.v57_create_hint), style = MaterialTheme.typography.bodySmall, color = colors.contentMuted)
            }
            state.error?.let {
                Text(
                    stringResource(it) + (state.detail?.let { d -> "\n" + com.karapp.drawguidance.i18n.I18n.tr(d) } ?: ""),
                    style = MaterialTheme.typography.bodySmall, color = colors.danger, modifier = Modifier.testTag("email_error"),
                )
            }
            state.info?.let {
                Text(stringResource(it, state.infoArg.orEmpty()), style = MaterialTheme.typography.bodySmall, color = colors.accent, modifier = Modifier.testTag("email_info"))
            }
            if (state.busy) Text(stringResource(R.string.account_busy), style = MaterialTheme.typography.bodySmall, color = colors.accent)
            NeuButton(
                stringResource(if (create) R.string.v57_email_submit_create else R.string.v57_email_submit_sign_in),
                { vm.emailSubmit(email, password, if (create) confirm else null, create) },
                Modifier.fillMaxWidth().testTag("email_submit"), primary = true, enabled = !state.busy && email.isNotBlank() && password.isNotEmpty(),
            )
            if (!create) {
                TextButton({ vm.sendPasswordReset(email) }, Modifier.align(Alignment.CenterHorizontally).testTag("email_forgot"), enabled = !state.busy) {
                    Text(stringResource(R.string.v57_forgot_password))
                }
            }
        }
    }
}

/**
 * v57 hesap ayarlarında: e-posta/şifre hesabının e-postası doğrulanmadıysa uyarı kartı (abonelik satın alma için
 * doğrulama gerekir). "Yeniden gönder" ve "Doğruladım" (Firebase'ten güncel durum).
 */
@Composable
fun EmailVerifyCard(vm: AccountViewModel, enabled: Boolean) {
    val colors = NeuTheme.colors
    NeuSurface(modifier = Modifier.fillMaxWidth().testTag("email_verify_card"), elevation = 6.dp) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(Icons.Filled.MarkEmailUnread, null, tint = colors.accent)
                Text(stringResource(R.string.v57_verify_title), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            }
            Text(stringResource(R.string.v57_verify_text), style = MaterialTheme.typography.bodySmall, color = colors.contentMuted)
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                NeuButton(stringResource(R.string.v57_verify_resend), vm::resendVerification, Modifier.weight(1f).testTag("email_verify_resend"), enabled = enabled)
                NeuButton(stringResource(R.string.v57_verify_done), vm::checkVerified, Modifier.weight(1f).testTag("email_verify_check"), enabled = enabled, primary = true)
            }
        }
    }
}
