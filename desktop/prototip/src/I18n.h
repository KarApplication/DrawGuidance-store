// Dil desteği: mobil uygulamanın dilleri (tr, en, ar, hi, ja, kk, ko, ru, zh).
// Kaynak metinler Türkçedir; çeviriler :/i18n/<dil>.json sözlüklerinden gelir (mobilin strings.xml'lerinden
// ve masaüstüne özgü metinlerin çevirilerinden üretilir). Bileşenlerin yazıları uygulama genelindeki bir
// olay süzgeciyle (gösterilirken) çevrilir; kendisi çizen bileşenler I18n::tr() çağırır.
#pragma once
#include <QObject>
#include <QString>
#include <QStringList>
#include <functional>

class QApplication;

namespace I18n {
QStringList codes();         // tr, en, ar, hi, ja, kk, ko, ru, zh
QStringList nativeNames();   // Türkçe, English, العربية, ...
QString lang();
void setLang(const QString &code);   // kaydeder; arayüzü yeniden kurmak için restartUi() çağrılır
QString tr(const QString &source);
bool rtl();
/** Uygulamaya süzgeci kurar ve kayıtlı / sistem dilini seçer. */
void install(QApplication &app, const QString &forced = {});
/** Arayüzü yeni dille baştan kurar (main.cpp atar). */
extern std::function<void()> restartUi;
}  // namespace I18n
