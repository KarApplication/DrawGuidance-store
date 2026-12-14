// Tuvallerim, Kaydedilenler, 3B Çizimlerim ve Ayarlar (mobil yatay düzene göre, örnek veriyle).
#include <QButtonGroup>
#include <QComboBox>
#include <QGridLayout>
#include <QHBoxLayout>
#include <QLineEdit>
#include <QPainter>
#include <QPushButton>
#include <QScrollArea>
#include <QStackedWidget>
#include <QVBoxLayout>

#include "Icons.h"
#include "MainWindow.h"
#include "NeuWidgets.h"
#include "Pages.h"
#include "Theme.h"
#include "Widgets2.h"

namespace {

/** Arama kutusu (NeuTextField). */
QWidget *searchField(const QString &hint) {
    auto *s = new NeuSurface(nullptr, Theme::fieldRadius);
    s->setInset(true);
    s->setFixedHeight(48);
    auto *h = new QHBoxLayout(s);
    h->setContentsMargins(14, 0, 14, 0);
    h->setSpacing(12);
    h->addWidget(iconLabel("search", Theme::contentMuted, 20));
    auto *e = new QLineEdit;
    e->setPlaceholderText(hint);
    e->setFrame(false);
    e->setFont(Theme::font(15));
    e->setStyleSheet(QString("QLineEdit{background:transparent;color:%1;}").arg(Theme::hex(Theme::content)));
    h->addWidget(e, 1);
    return s;
}

QVBoxLayout *pageLayout(QWidget *content) {
    auto *v = new QVBoxLayout(content);
    v->setContentsMargins(20, 12, 16, 24);
    v->setSpacing(16);
    return v;
}

/** Açma kapama anahtarı. */
class NeuSwitch : public QAbstractButton {
public:
    explicit NeuSwitch(bool on) { setCheckable(true); setChecked(on); setCursor(Qt::PointingHandCursor); setFixedSize(56, 34); }
protected:
    void paintEvent(QPaintEvent *) override {
        QPainter p(this);
        p.setRenderHint(QPainter::Antialiasing);
        const QRectF r(1, 2, 54, 30);
        p.setPen(QPen(isChecked() ? Theme::accent : Theme::outlineStrong(), 1));
        p.setBrush(isChecked() ? Theme::accent : Theme::withAlpha(Theme::content, 0.05));
        p.drawRoundedRect(r, 15, 15);
        const qreal x = isChecked() ? r.right() - 26 : r.left() + 4;
        p.setPen(isChecked() ? Qt::NoPen : QPen(Theme::outlineStrong(), 1));
        p.setBrush(isChecked() ? QColor(Qt::white) : Theme::background);
        p.drawEllipse(QRectF(x, r.top() + 4, 22, 22));
    }
};

QComboBox *combo(const QStringList &items, int index = 0) {
    auto *c = new QComboBox;
    c->addItems(items);
    c->setCurrentIndex(index);
    c->setMinimumWidth(180);
    return c;
}

QWidget *chipRow(const QStringList &items, int sel) {
    auto *w = new QWidget;
    auto *row = new QHBoxLayout(w);
    row->setContentsMargins(0, 0, 0, 0);
    row->setSpacing(8);
    auto *g = new QButtonGroup(w);
    for (int i = 0; i < items.size(); ++i) {
        auto *c = new NeuButton(items[i], {}, NeuButton::Chip);
        c->setCheckable(true);
        c->setChecked(i == sel);
        g->addButton(c);
        row->addWidget(c);
    }
    row->addStretch();
    return w;
}

/** Ayar kartı (mobil SettingsCard): simge dairesi, başlık, açıklama, altında satırlar. */
NeuSurface *settingsCard(const QString &icon, const QString &title, const QString &desc, QWidget *trailing, const QList<QWidget *> &rows = {}) {
    auto *card = new NeuSurface(nullptr, Theme::cardRadius);
    auto *v = new QVBoxLayout(card);
    v->setContentsMargins(18, 16, 18, 18);
    v->setSpacing(10);
    auto *head = new QHBoxLayout;
    head->setSpacing(12);
    head->addWidget(tintedCircle(icon, Theme::accent, 40, 22));
    auto *tc = new QVBoxLayout;
    tc->setSpacing(1);
    tc->addWidget(label(title, 16, QFont::Medium, Theme::content));
    if (!desc.isEmpty()) {
        auto *d = label(desc, 12, QFont::Normal, Theme::contentMuted);
        d->setWordWrap(true);
        tc->addWidget(d);
    }
    head->addLayout(tc, 1);
    if (trailing) head->addWidget(trailing, 0, Qt::AlignTop);
    v->addLayout(head);
    for (QWidget *r : rows) v->addWidget(r);
    return card;
}

QWidget *settingRow(const QString &title, const QString &hint, QWidget *control) {
    auto *w = new QWidget;
    auto *h = new QHBoxLayout(w);
    h->setContentsMargins(0, 4, 0, 4);
    h->setSpacing(14);
    auto *col = new QVBoxLayout;
    col->setSpacing(1);
    col->addWidget(label(title, 14, QFont::Normal, Theme::content));
    if (!hint.isEmpty()) {
        auto *d = label(hint, 12, QFont::Normal, Theme::contentMuted);
        d->setWordWrap(true);
        col->addWidget(d);
    }
    h->addLayout(col, 1);
    if (control) h->addWidget(control, 0, Qt::AlignVCenter);
    return w;
}

/** İstatistik kutucuğu (Tuvallerim üstü). */
NeuSurface *statTile(const QString &icon, const QColor &tint, int n, const QString &name) {
    auto *s = new NeuSurface(nullptr, 20);
    s->setFixedSize(92, 84);
    auto *v = new QVBoxLayout(s);
    v->setContentsMargins(12, 10, 8, 10);
    v->setSpacing(2);
    v->addWidget(tintedCircle(icon, tint, 26, 16), 0, Qt::AlignLeft);
    v->addWidget(label(QString::number(n), 16, QFont::DemiBold, Theme::content));
    v->addWidget(label(name, 11, QFont::Normal, Theme::contentMuted));
    return s;
}

/** Sayfa başlığı: (isteğe bağlı simge dairesi) + başlık + alt yazı, sağda düğmeler. */
QHBoxLayout *header(QVBoxLayout *v, const QString &title, const QString &sub, const QString &icon = {}) {
    auto *row = new QHBoxLayout;
    row->setSpacing(10);
    if (!icon.isEmpty()) {
        auto *b = new NeuIconButton(icon, title);
        b->setTint(Theme::accent);
        row->addWidget(b);
    }
    auto *c = new QVBoxLayout;
    c->setSpacing(0);
    c->addWidget(label(title, 22, QFont::Medium, Theme::content));
    if (!sub.isEmpty()) c->addWidget(label(sub, 12, QFont::Normal, Theme::contentMuted));
    row->addLayout(c, 1);
    v->addLayout(row);
    return row;
}

}  // namespace

QWidget *createCanvasesPage(MainWindow *w) {
    static const QList<SampleCanvas> canvases = sampleCanvases();
    auto *content = new QWidget;
    auto *v = pageLayout(content);
    auto *head = header(v, "Tuvallerim", QString("%1 tuval").arg(canvases.size()), "draw");
    auto *add = new NeuIconButton("add", "Yeni Tuval");
    add->setTint(Theme::accent);
    QObject::connect(add, &QAbstractButton::clicked, w, [w] { w->newCanvas(CanvasKind::Art); });
    auto *more = new NeuIconButton("more_vert", "Diğer seçenekler: sırala, görünüm, klasör");
    QObject::connect(more, &QAbstractButton::clicked, w, [w] { w->toast("Sırala · Galeri / liste görünümü · Yeni klasör (prototip)"); });
    head->addWidget(add);
    head->addWidget(more);
    v->addWidget(searchField("Tuvallerde ara"));

    int art = 0, notes = 0, comic = 0;
    for (const SampleCanvas &c : canvases) {
        if (c.kind == CanvasKind::Notes) ++notes;
        else if (c.kind == CanvasKind::Comic) ++comic;
        else ++art;
    }
    auto *stats = new QHBoxLayout;
    stats->setSpacing(10);
    stats->addWidget(statTile("photo_library", Theme::accent, canvases.size(), "Toplam"));
    stats->addWidget(statTile("brush", QColor(0x63, 0x66, 0xF1), art, "Resim"));
    stats->addWidget(statTile("edit_note", QColor(0x0E, 0xA5, 0xE9), notes, "Not"));
    stats->addWidget(statTile("auto_stories", QColor(0xF4, 0x3F, 0x5E), comic, "Çizgi roman"));
    stats->addWidget(statTile("history", QColor(0x0E, 0xA5, 0xE9), 4, "Bu hafta"));
    stats->addStretch();
    v->addLayout(stats);

    auto addGroup = [&](const QString &title, int from, int to) {
        auto *t = label(title, 13, QFont::Medium, Theme::contentMuted);
        t->setContentsMargins(4, 6, 0, 0);
        v->addWidget(t);
        auto *grid = new FlowGrid(176, 16);
        for (int i = from; i < to && i < canvases.size(); ++i) {
            const SampleCanvas &c = canvases[i];
            const KindInfo k = kindInfo(c.kind);
            auto *card = new CanvasTile(c.name, (c.kind == CanvasKind::Art ? QString() : k.name + " · ") + c.size.split(' ').join(""), c.art);
            QObject::connect(card, &CanvasTile::clicked, w, [w, &c] { w->openEditor(c.kind, c.name, c.art, c.size); });
            grid->addCell(card);
        }
        v->addWidget(grid);
    };
    addGroup("Bugün", 0, 2);
    addGroup("Bu hafta", 2, 6);
    addGroup("Daha eski", 6, 7);
    v->addStretch();
    return scrollPage(content, 4000);
}

QWidget *createSavedPage(MainWindow *w) {
    auto *content = new QWidget;
    auto *v = pageLayout(content);
    header(v, "Kaydedilenler", {});
    auto *tabs = new QHBoxLayout;
    tabs->setSpacing(10);
    auto *g = new QButtonGroup(content);
    for (auto [t, ic] : QList<QPair<QString, QString>>{{"Varsayılan klasör (6)", "folder"}, {"Diğer konumlar (0)", "folder_open"}}) {
        auto *b = new NeuButton(t, ic, NeuButton::Chip);
        b->setCheckable(true);
        b->setChecked(t.startsWith("Varsayılan"));
        g->addButton(b);
        tabs->addWidget(b, 1);
    }
    v->addLayout(tabs);
    auto *tools = new QHBoxLayout;
    tools->addWidget(label("6 dosya", 12, QFont::Normal, Theme::contentMuted), 1);
    tools->addWidget(combo({"Yeniden eskiye", "Eskiden yeniye", "Ada göre", "Boyuta göre"}));
    auto *folder = new NeuButton("Klasörde göster", "folder", NeuButton::Chip);
    QObject::connect(folder, &QAbstractButton::clicked, w, [w] { w->toast("Dosya Gezgini prototipte açılmaz"); });
    tools->addWidget(folder);
    v->addLayout(tools);
    auto *grid = new FlowGrid(176, 16);
    const QList<std::tuple<QString, DemoArt::Kind, QString>> items = {
        {"Gün batımı.png", DemoArt::Kind::Landscape, "1600×1200 px · 1,2 MB"}, {"Kahraman.pdf", DemoArt::Kind::Comic, "4 sayfa · 3,4 MB"},
        {"Fen notu.png", DemoArt::Kind::Note, "1240×1754 px · 820 KB"}, {"Demlik.svg", DemoArt::Kind::Teapot, "SVG · 96 KB"},
        {"Uçan araba.mp4", DemoArt::Kind::Sketch3D, "Video · 12 sn · 4,8 MB"}, {"Proje akışı.png", DemoArt::Kind::Diagram, "1240×1754 px · 410 KB"},
    };
    for (const auto &[name, art, line] : items) {
        auto *card = new CanvasTile(name, line, art);
        QObject::connect(card, &CanvasTile::clicked, w, [w, name] { w->toast(name + ": görüntüleyici prototipte açılmaz"); });
        grid->addCell(card);
    }
    v->addWidget(grid);
    v->addStretch();
    return scrollPage(content, 4000);
}

QWidget *createModelsPage(MainWindow *w) {
    auto *content = new QWidget;
    auto *v = pageLayout(content);
    auto *head = header(v, "3B Çizimlerim", "3B çizimleriniz burada. Sağ tıklayarak silebilirsiniz.");
    auto *nb = new NeuButton("Yeni 3B çizim", "add", NeuButton::Button);
    QObject::connect(nb, &QAbstractButton::clicked, w, [w] { w->new3D(); });
    head->addWidget(nb);
    v->addWidget(searchField("3B şekillerde ara"));
    auto *grid = new FlowGrid(176, 16);
    for (const auto &[name, when] : QList<QPair<QString, QString>>{{"Uçan araba", "4 gün önce"}, {"Ev", "1 hafta önce"}, {"Fincan", "Örnek çizim"}}) {
        auto *card = new CanvasTile(name, "3B Çizim · " + when, DemoArt::Kind::Sketch3D);
        QObject::connect(card, &CanvasTile::clicked, w, [w, name] { w->openSketch3D(name); });
        grid->addCell(card);
    }
    v->addWidget(grid);
    v->addStretch();
    return scrollPage(content, 4000);
}

QWidget *createSettingsPage(MainWindow *w) {
    auto *page = new QWidget;
    auto *outer = new QVBoxLayout(page);
    outer->setContentsMargins(20, 12, 0, 0);
    outer->setSpacing(10);
    outer->addWidget(label("Ayarlar", 22, QFont::Medium, Theme::content));

    auto *content = new QWidget;
    auto *v = new QVBoxLayout(content);
    v->setContentsMargins(0, 0, 16, 24);
    v->setSpacing(16);

    // Hesap kartı (beyaz zemin): giriş seçenekleri
    {
        auto *acc = new QWidget;
        acc->setObjectName("accountCard");
        acc->setAttribute(Qt::WA_StyledBackground);
        acc->setStyleSheet("#accountCard{background:white;border-radius:26px;}");
        auto *al = new QVBoxLayout(acc);
        al->setContentsMargins(0, 18, 0, 18);
        auto *inner = new QWidget;
        inner->setFixedWidth(640);
        auto *il = new QVBoxLayout(inner);
        il->setSpacing(12);
        auto *hr = new QHBoxLayout;
        hr->setSpacing(14);
        auto *avatar = tintedCircle("person", Theme::gradientEnd, 52, 28);
        hr->addWidget(avatar);
        auto *hc = new QVBoxLayout;
        hc->setSpacing(1);
        hc->addWidget(label("Hesap", 16, QFont::Medium, Theme::content));
        auto *d = label("Google ya da Apple hesabınla giriş yap; tuvallerin mobil cihazlarınla eşleşsin. Masaüstü Premium aboneliği yakında.", 12,
                        QFont::Normal, Theme::contentMuted);
        d->setWordWrap(true);
        hc->addWidget(d);
        hr->addLayout(hc, 1);
        il->addLayout(hr);
        auto pillBtn = [&](const QString &text, const QString &css, const QString &icon, const QColor &fg) {
            auto *b = new QPushButton(Icons::icon(icon, fg, 20), "  " + text);
            b->setCursor(Qt::PointingHandCursor);
            b->setFixedHeight(46);
            b->setFont(Theme::font(14, QFont::DemiBold));
            b->setStyleSheet(QString("QPushButton{%1border-radius:23px;color:%2;} QPushButton:hover{opacity:0.9;}").arg(css, fg.name()));
            QObject::connect(b, &QPushButton::clicked, w, [w] { w->toast("Giriş prototipte çalışmaz"); });
            il->addWidget(b);
        };
        pillBtn("Google ile giriş yap", "background:qlineargradient(x1:0,y1:0,x2:1,y2:0,stop:0 #4F46E5,stop:1 #9333EA);border:none;",
                "account_circle", Qt::white);
        pillBtn("Apple ile giriş yap", "background:black;border:none;", "person", Qt::white);
        pillBtn("E-posta ile giriş yap", QString("background:%1;border:1px solid rgba(44,53,71,0.2);").arg(Theme::hex(Theme::background)), "mail",
                Theme::content);
        al->addWidget(inner, 0, Qt::AlignHCenter);
        v->addWidget(acc);
    }

    // Sekmeler
    auto *tabs = new QHBoxLayout;
    tabs->setSpacing(8);
    auto *tg = new QButtonGroup(content);
    auto *stack = new QStackedWidget;
    const QList<QPair<QString, QString>> tabDefs = {{"Genel", "tune"}, {"Çizim", "brush"}, {"Kaydetme", "download"}, {"Bağlantı", "cloud"}, {"Gelişmiş", "code"}};
    for (int i = 0; i < tabDefs.size(); ++i) {
        auto *b = new NeuButton(tabDefs[i].first, tabDefs[i].second, NeuButton::Chip);
        b->setCheckable(true);
        b->setChecked(i == 0);
        tg->addButton(b, i);
        tabs->addWidget(b);
    }
    tabs->addStretch();
    QObject::connect(tg, &QButtonGroup::idClicked, stack, &QStackedWidget::setCurrentIndex);
    v->addLayout(tabs);

    auto column = [](const QList<QWidget *> &cards) {
        auto *wrap = new QWidget;
        auto *h = new QHBoxLayout(wrap);
        h->setContentsMargins(0, 0, 0, 0);
        auto *col = new QWidget;
        col->setMaximumWidth(640);
        auto *cv = new QVBoxLayout(col);
        cv->setContentsMargins(0, 0, 0, 0);
        cv->setSpacing(16);
        for (QWidget *c : cards) cv->addWidget(c);
        cv->addStretch();
        h->addStretch();
        h->addWidget(col, 100);
        h->addStretch();
        return wrap;
    };

    // Genel
    {
        auto *themeCards = new QWidget;
        auto *tl = new QHBoxLayout(themeCards);
        tl->setContentsMargins(0, 0, 0, 0);
        tl->setSpacing(10);
        auto *tgp = new QButtonGroup(themeCards);
        for (auto [name, a, b] : QList<std::tuple<QString, QString, QString>>{
                 {"Lavanta", "#4F46E5", "#9333EA"}, {"Okyanus", "#0F766E", "#0369A1"}, {"Gün batımı", "#C2410C", "#BE185D"}}) {
            auto *t = new QPushButton(name);
            t->setCheckable(true);
            t->setChecked(name == "Lavanta");
            t->setFixedHeight(60);
            t->setCursor(Qt::PointingHandCursor);
            t->setFont(Theme::font(13, QFont::DemiBold));
            t->setStyleSheet(QString("QPushButton{color:white;border-radius:18px;border:3px solid transparent;"
                                     "background:qlineargradient(x1:0,y1:0,x2:1,y2:0,stop:0 %1,stop:1 %2);}"
                                     "QPushButton:checked{border:3px solid #5A5BD8;}").arg(a, b));
            tgp->addButton(t);
            tl->addWidget(t);
        }
        stack->addWidget(column({
            settingsCard("child_care", "Çocuk kilidi",
                         "Açıkken uygulamada yalnız çocuk çizim modu görünür; öteki tuvallere ve tuval türlerine erişilemez. Kapatmak için ebeveyn şifresi gerekir.",
                         new NeuSwitch(false)),
            settingsCard("language", "Dil", "İlk açılışta Windows'un diline göre seçildi. Aşağıdan değiştirebilirsin.", nullptr,
                         {combo({"Türkçe", "English", "Deutsch", "Español", "Français", "العربية", "Русский", "日本語"})}),
            settingsCard("palette", "Renk teması", "Uygulamanın ana renkleri. Yazılar her temada okunaklı kalır.", nullptr, {themeCards}),
            settingsCard("dark_mode", "Tema", {}, nullptr, {chipRow({"Açık", "Koyu", "Sistem"}, 2)}),
            settingsCard("notifications", "Bildirimler", "Yeni sürüm ve duyuru bildirimleri (Windows bildirim merkezi).", new NeuSwitch(true)),
            settingsCard("workspace_premium", "DrawGuidance Premium",
                         "Masaüstü aboneliği mobilden ayrıdır ve yakında açılacak. Masaüstünde reklam yoktur; alıştırmaların hepsi açıktır.", soonBadge()),
        }));
    }
    // Çizim
    stack->addWidget(column({
        settingsCard("draw", "Çizim ekranı", {}, nullptr,
                     {settingRow("Otomatik kaydet", "Kapalıyken değişiklikler üstteki Kaydet ile kaydedilir.", new NeuSwitch(true)),
                      settingRow("Çizim önerileri", "Çizip durunca düzeltme önerir", new NeuSwitch(true)),
                      settingRow("Şekil önerisi", {}, new NeuSwitch(true)), settingRow("Yazı önerisi", {}, new NeuSwitch(true)),
                      settingRow("Çizgi önerisi", {}, new NeuSwitch(true)), settingRow("Seçimde otomatik öneri", {}, new NeuSwitch(false)),
                      settingRow("Eğitimleri yeniden öner", {}, new NeuButton("Sıfırla", "history", NeuButton::Chip))}),
        settingsCard("stylus_note", "Tablet kalemi", "Windows Ink ve Wintab kalemleri", nullptr,
                     {settingRow("Kalem tanıma", {}, chipRow({"Otomatik", "Her zaman açık", "Kapalı"}, 0)),
                      settingRow("Basınca duyarlı", "Bastırdıkça çizgi kalınlaşır; kurşun kalem, kömür, pastel ve yumuşak fırçalarda koyulaşır",
                                 new NeuSwitch(true)),
                      settingRow("Eğimle gölgeleme", {}, new NeuSwitch(true)), settingRow("Hareket tahmini", {}, new NeuSwitch(true)),
                      settingRow("Düşük gecikmeli çizim", {}, new NeuSwitch(true)),
                      settingRow("Kalemle çizerken fare kaydırsın", {}, new NeuSwitch(true)),
                      settingRow("Yan tuş silgi olsun", {}, new NeuSwitch(false))}),
        settingsCard("mouse", "Fare ve klavye", {}, nullptr,
                     {settingRow("Fare tekerleği", {}, combo({"Yakınlaştır", "Kaydır"})),
                      settingRow("Kısayollar", "Ctrl+Z geri al · Ctrl+Y yinele · Esc geri · Boşluk + sürükle kaydır", nullptr)}),
    }));
    // Kaydetme
    stack->addWidget(column({
        settingsCard("download", "Resim kaydetme", "Resimlerin kaydedileceği dizin ile kaydetme penceresinin varsayılan çözünürlüğü ve biçimi.", nullptr,
                     {settingRow("Kaydedilecek dizin", "C:\\Users\\…\\Pictures\\DrawGuidance", new NeuButton("Değiştir", "folder", NeuButton::Chip)),
                      settingRow("Varsayılan biçim", {}, combo({"PNG", "JPEG", "WebP", "PDF", "SVG"})),
                      settingRow("Varsayılan çözünürlük (tuval boyutunun katı)", {}, combo({"1×", "2×", "3×", "4×"}, 1))}),
        settingsCard("folder", "Depolama", "Tuvaller bu bilgisayarda saklanır.", nullptr,
                     {settingRow("Kullanılan alan", "7 tuval · 18 MB", new NeuButton("Klasörü aç", "folder_open", NeuButton::Chip))}),
    }));
    // Bağlantı
    stack->addWidget(column({
        settingsCard("devices", "Mobil cihazlarla eşitleme", "Eşitleme yalnızca yerel ağda çalışır; buluta veri gönderilmez.", nullptr,
                     {settingRow("Yerel ağda görünür ol", "Aynı Wi-Fi ağındaki telefon ve tabletler bu bilgisayarı bulabilir.", new NeuSwitch(true)),
                      settingRow("Eşleşmiş cihazlar", "Eşleşmiş cihaz yok", new NeuButton("Cihaz ekle", "add", NeuButton::Chip))}),
        settingsCard("cast", "Canlı yayın", "Çizim ekranındaki Yayınla düğmesiyle tuvali yerel ağdaki telefon ya da tablete yansıt.", nullptr,
                     {settingRow("Yayın kalitesi", {}, combo({"Otomatik", "Yüksek", "Düşük gecikme"}))}),
    }));
    // Gelişmiş
    stack->addWidget(column({
        settingsCard("sync", "Güncellemeler", "Yeni sürümler imzalı kurulum dosyasıyla gelir.", new NeuButton("Denetle", "sync", NeuButton::Chip)),
        settingsCard("bug_report", "Hata raporları", "Çökme raporlarını adsız gönder", new NeuSwitch(false)),
        settingsCard("chat_bubble", "Geri bildirim", "Görüş ve önerilerini gönder", new NeuButton("Gönder", "send", NeuButton::Chip)),
        settingsCard("lock", "Gizlilik seçenekleri", {}, new NeuButton("Aç", "open_in_new", NeuButton::Chip)),
        settingsCard("info", "Hakkında", "DrawGuidance Masaüstü 1.0.0 (prototip) · Qt 6.12 LTS (LGPLv3)", nullptr),
    }));
    v->addWidget(stack);
    v->addStretch();

    auto *sa = new QScrollArea;
    sa->setWidget(content);
    sa->setWidgetResizable(true);
    sa->setFrameShape(QFrame::NoFrame);
    sa->setHorizontalScrollBarPolicy(Qt::ScrollBarAlwaysOff);
    sa->setStyleSheet("QScrollArea{background:transparent;} QScrollArea>QWidget>QWidget{background:transparent;}");
    outer->addWidget(sa, 1);
    return page;
}
