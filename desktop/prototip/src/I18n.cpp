#include "I18n.h"

#include <QAbstractButton>
#include <QAction>
#include <QApplication>
#include <QComboBox>
#include <QDialog>
#include <QEvent>
#include <QFile>
#include <QHash>
#include <QJsonDocument>
#include <QJsonObject>
#include <QLabel>
#include <QLineEdit>
#include <QLocale>
#include <QMenu>
#include <QRegularExpression>
#include <QSettings>

namespace I18n {

std::function<void()> restartUi;

namespace {
QString g_lang = "tr";
QHash<QString, QString> g_dict;    // kaynak → çeviri
QHash<QString, QString> g_lower;   // küçük harfli kaynak → çeviri

QString lowerTr(const QString &s) { return QLocale(QLocale::Turkish).toLower(s); }

void load(const QString &code) {
    g_dict.clear();
    g_lower.clear();
    if (code == "tr") return;
    QFile f(":/i18n/" + code + ".json");
    if (!f.open(QIODevice::ReadOnly)) return;
    const QJsonObject o = QJsonDocument::fromJson(f.readAll()).object();
    for (auto it = o.begin(); it != o.end(); ++it) {
        g_dict.insert(it.key(), it.value().toString());
        g_lower.insert(lowerTr(it.key()), it.value().toString());
    }
}

QString lookup(const QString &s) {
    auto it = g_dict.constFind(s);
    if (it != g_dict.constEnd()) return *it;
    auto lt = g_lower.constFind(lowerTr(s));
    if (lt != g_lower.constEnd()) {
        QString r = *lt;
        if (!r.isEmpty() && s.at(0).isUpper()) r[0] = r.at(0).toUpper();
        return r;
    }
    return {};
}

/** Tek parça: doğrudan, "…" / ":" ekiyle ya da sayılar %1, %2 kalıbıyla. */
QString one(const QString &s) {
    if (s.isEmpty()) return s;
    QString r = lookup(s);
    if (!r.isEmpty()) return r;
    for (const QString &suffix : {QStringLiteral("…"), QStringLiteral(":"), QStringLiteral("...")}) {
        if (s.endsWith(suffix)) {
            r = one(s.chopped(suffix.size()).trimmed());
            if (r != s.chopped(suffix.size()).trimmed()) return r + suffix;
        }
    }
    static const QRegularExpression num(QStringLiteral("\\d+(?:[.,]\\d+)?"));
    if (s.contains(num)) {
        QStringList nums;
        QString key;
        int last = 0, n = 0;
        auto itr = num.globalMatch(s);
        while (itr.hasNext()) {
            const auto m = itr.next();
            key += s.mid(last, m.capturedStart() - last) + "%" + QString::number(++n);
            nums << m.captured();
            last = m.capturedEnd();
        }
        key += s.mid(last);
        r = lookup(key);
        if (!r.isEmpty()) {
            for (int i = nums.size(); i >= 1; --i) r.replace("%" + QString::number(i), nums[i - 1]);
            return r;
        }
    }
    return s;
}
}  // namespace

QStringList codes() { return {"tr", "en", "ar", "hi", "ja", "kk", "ko", "ru", "zh"}; }
QStringList nativeNames() { return {"Türkçe", "English", "العربية", "हिन्दी", "日本語", "Қазақша", "한국어", "Русский", "中文"}; }
QString lang() { return g_lang; }
bool rtl() { return g_lang == "ar"; }

void setLang(const QString &code) {
    if (!codes().contains(code)) return;
    g_lang = code;
    QSettings().setValue("lang", code);
    load(code);
    qApp->setLayoutDirection(rtl() ? Qt::RightToLeft : Qt::LeftToRight);
}

QString tr(const QString &source) {
    if (g_lang == "tr" || source.trimmed().isEmpty()) return source;
    // baştaki / sondaki boşluklar korunur
    int a = 0, b = source.size();
    while (a < b && source.at(a).isSpace()) ++a;
    while (b > a && source.at(b - 1).isSpace()) --b;
    const QString core = source.mid(a, b - a);
    QString r = one(core);
    if (r == core) {
        // "Vektörel Çizim · 12 dakika önce" gibi birleşik metinler parça parça çevrilir
        static const QRegularExpression sep(QStringLiteral("(\\s+[·●—›|]\\s+|\\n)"));
        if (core.contains(sep)) {
            QString out;
            int last = 0;
            auto it = sep.globalMatch(core);
            while (it.hasNext()) {
                const auto m = it.next();
                out += one(core.mid(last, m.capturedStart() - last)) + m.captured();
                last = m.capturedEnd();
            }
            out += one(core.mid(last));
            r = out;
        }
    }
    return source.left(a) + r + source.mid(b);
}

namespace {
/** Bir özelliği kaynağını hatırlayarak çevirir; kaynak sonradan değişirse yeniden çevrilir. */
template <typename Get, typename Set>
void apply(QObject *o, const char *key, Get get, Set set, bool upper = false) {
    const QString cur = get();
    if (cur.isEmpty()) return;
    const QByteArray done = QByteArray("dg_done_") + key, src = QByteArray("dg_src_") + key;
    if (o->property(done).toString() == cur) return;  // zaten çevrildi
    QString source = cur;
    if (upper && o->property("dg_src").isValid()) source = o->property("dg_src").toString();
    QString t = tr(source);
    if (upper) t = QLocale().toUpper(t);
    o->setProperty(src, source);
    o->setProperty(done, t);
    if (t != cur) set(t);
}

void translateActions(QWidget *w) {
    for (QAction *a : w->actions()) {
        apply(a, "text", [a] { return a->text(); }, [a](const QString &t) { a->setText(t); });
        apply(a, "tip", [a] { return a->toolTip() == a->text() ? QString() : a->toolTip(); }, [a](const QString &t) { a->setToolTip(t); });
        if (QMenu *sub = a->menu()) translateActions(sub);
    }
}

void translate(QWidget *w) {
    if (g_lang == "tr") return;
    if (auto *l = qobject_cast<QLabel *>(w))
        apply(l, "text", [l] { return l->text(); }, [l](const QString &t) { l->setText(t); }, l->property("dg_upper").toBool());
    else if (auto *b = qobject_cast<QAbstractButton *>(w))
        apply(b, "text", [b] { return b->text(); }, [b](const QString &t) { b->setText(t); });
    else if (auto *e = qobject_cast<QLineEdit *>(w))
        apply(e, "ph", [e] { return e->placeholderText(); }, [e](const QString &t) { e->setPlaceholderText(t); });
    else if (auto *c = qobject_cast<QComboBox *>(w)) {
        if (!c->property("dg_combo").toBool()) {
            c->setProperty("dg_combo", true);
            for (int i = 0; i < c->count(); ++i) c->setItemText(i, tr(c->itemText(i)));
        }
    } else if (auto *m = qobject_cast<QMenu *>(w)) {
        translateActions(m);
        apply(m, "title", [m] { return m->title(); }, [m](const QString &t) { m->setTitle(t); });
    }
    apply(w, "tip", [w] { return w->toolTip(); }, [w](const QString &t) { w->setToolTip(t); });
    if (w->isWindow()) apply(w, "wt", [w] { return w->windowTitle(); }, [w](const QString &t) { w->setWindowTitle(t); });
}

class Filter : public QObject {
protected:
    bool eventFilter(QObject *o, QEvent *e) override {
        if ((e->type() == QEvent::Polish || e->type() == QEvent::Show) && o->isWidgetType()) {
            auto *w = static_cast<QWidget *>(o);
            translate(w);
            if (e->type() == QEvent::Show && (qobject_cast<QDialog *>(w) || w->isWindow()))
                for (QWidget *c : w->findChildren<QWidget *>()) translate(c);
        }
        return false;
    }
};
}  // namespace

void install(QApplication &app, const QString &forced) {
    QString code = forced;
    if (code.isEmpty()) code = QSettings().value("lang").toString();
    if (code.isEmpty()) {
        const QString sys = QLocale::system().name().left(2);
        code = codes().contains(sys) ? sys : "tr";
    }
    setLang(code);
    static Filter *f = nullptr;
    if (!f) {
        f = new Filter;
        app.installEventFilter(f);
    }
}

}  // namespace I18n
