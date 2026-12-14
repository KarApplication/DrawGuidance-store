#include "Dialogs.h"

#include <QButtonGroup>
#include <QComboBox>
#include <QGridLayout>
#include <QHBoxLayout>
#include <QLabel>
#include <QLineEdit>
#include <QPainter>
#include <QPushButton>
#include <QScrollArea>
#include <QSlider>
#include <QSpinBox>
#include <QStackedWidget>
#include <QTimer>
#include <QToolButton>
#include <QVBoxLayout>

#include "I18n.h"
#include "Icons.h"
#include "NeuWidgets.h"
#include "Theme.h"
#include "Widgets2.h"

// ------------------------------------------------------------------ ortak denetimler

NeuSwitch::NeuSwitch(bool on) {
    setCheckable(true);
    setChecked(on);
    setCursor(Qt::PointingHandCursor);
    setFixedSize(56, 34);
}

void NeuSwitch::paintEvent(QPaintEvent *) {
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

QComboBox *combo(const QStringList &items, int index) {
    auto *c = new QComboBox;
    c->addItems(items);
    c->setCurrentIndex(index);
    c->setMinimumWidth(180);
    return c;
}

QWidget *chipRow(const QStringList &items, int sel, const QStringList &icons) {
    auto *w = new QWidget;
    auto *row = new QHBoxLayout(w);
    row->setContentsMargins(0, 0, 0, 0);
    row->setSpacing(8);
    auto *g = new QButtonGroup(w);
    for (int i = 0; i < items.size(); ++i) {
        auto *c = new NeuButton(items[i], icons.value(i), NeuButton::Chip);
        c->setCheckable(true);
        c->setChecked(i == sel);
        g->addButton(c);
        row->addWidget(c);
    }
    row->addStretch();
    return w;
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

QWidget *settingsCard(const QString &icon, const QString &title, const QString &desc, QWidget *trailing, const QList<QWidget *> &rows) {
    auto *card = new NeuSurface(nullptr, Theme::cardRadius);
    auto *v = new QVBoxLayout(card);
    v->setContentsMargins(18, 16, 18, 16);
    v->setSpacing(8);
    auto *head = new QHBoxLayout;
    head->setSpacing(12);
    head->addWidget(tintedCircle(icon, Theme::accent, 40, 22), 0, Qt::AlignTop);
    auto *tc = new QVBoxLayout;
    tc->setSpacing(1);
    tc->addWidget(label(title, 15, QFont::Medium, Theme::content));
    if (!desc.isEmpty()) {
        auto *d = label(desc, 12, QFont::Normal, Theme::contentMuted);
        d->setWordWrap(true);
        tc->addWidget(d);
    }
    head->addLayout(tc, 1);
    if (trailing) head->addWidget(trailing, 0, Qt::AlignVCenter);
    v->addLayout(head);
    for (QWidget *r : rows) v->addWidget(r);
    return card;
}

static QPushButton *pillButton(const QString &text, bool primary) {
    auto *b = new QPushButton(text);
    b->setCursor(Qt::PointingHandCursor);
    b->setMinimumHeight(42);
    b->setMinimumWidth(110);
    b->setFont(Theme::font(14, QFont::DemiBold));
    b->setStyleSheet(primary
        ? "QPushButton{color:white;border:none;border-radius:21px;padding:0 22px;"
          "background:qlineargradient(x1:0,y1:0,x2:1,y2:0,stop:0 #4F46E5,stop:1 #9333EA);}QPushButton:hover{background:#5A5BD8;}"
        : QString("QPushButton{color:%1;border:1px solid %2;border-radius:21px;padding:0 22px;background:transparent;}"
                  "QPushButton:hover{background:rgba(44,53,71,0.06);}").arg(Theme::hex(Theme::content), Theme::outlineStrong().name(QColor::HexArgb)));
    return b;
}

static QScrollArea *scrolled(QWidget *w) {
    auto *sa = new QScrollArea;
    sa->setWidget(w);
    sa->setWidgetResizable(true);
    sa->setFrameShape(QFrame::NoFrame);
    sa->setHorizontalScrollBarPolicy(Qt::ScrollBarAlwaysOff);
    sa->setStyleSheet("QScrollArea{background:transparent;} QScrollArea>QWidget>QWidget{background:transparent;}");
    return sa;
}

/** Düğmeyle yer tutucu pencere açan küçük hap. */
static NeuButton *openButton(QWidget *parent, const QString &text, const QString &icon, const QString &title) {
    auto *b = new NeuButton(text, icon, NeuButton::Chip);
    QObject::connect(b, &QAbstractButton::clicked, b, [parent, icon, title] { showPlaceholder(parent, icon, title); });
    return b;
}

// ------------------------------------------------------------------ Ayarlar

/** Dil seçimi: mobil uygulamanın dokuz dili; seçilince pencere kapanır ve arayüz yeni dille kurulur. */
static QComboBox *languageCombo(QDialog *d) {
    auto *c = new QComboBox;
    c->setProperty("dg_combo", true);  // dil adları çevrilmez
    c->addItems(I18n::nativeNames());
    c->setCurrentIndex(I18n::codes().indexOf(I18n::lang()));
    c->setMinimumWidth(180);
    QObject::connect(c, &QComboBox::currentIndexChanged, d, [d](int i) {
        I18n::setLang(I18n::codes().value(i));
        d->done(0);
        QTimer::singleShot(0, [] { if (I18n::restartUi) I18n::restartUi(); });
    });
    return c;
}

QStringList settingsTabNames() { return {"Genel", "Çizim", "Kalem ve fare", "Kaydetme", "Bağlantı", "Hesap", "Gelişmiş"}; }
QStringList settingsTabIcons() { return {"tune", "brush", "stylus_note", "download", "devices", "account_circle", "code"}; }

namespace {
QWidget *page(const QList<QWidget *> &cards) {
    auto *w = new QWidget;
    auto *v = new QVBoxLayout(w);
    v->setContentsMargins(4, 4, 12, 8);
    v->setSpacing(14);
    for (QWidget *c : cards) v->addWidget(c);
    v->addStretch();
    return scrolled(w);
}
}  // namespace

void showSettings(QWidget *parent, SettingsTab tab) {
    ThemedDialog d(parent, "settings", "Ayarlar", "Bütün uygulama ayarları. Değişiklikler hemen uygulanır (prototipte kaydedilmez).");
    d.resize(980, 720);
    auto *row = new QHBoxLayout;
    row->setSpacing(18);
    // sol: sekmeler (dikey, simge + ad)
    auto *tabs = new NeuSurface(nullptr, 22);
    tabs->setFixedWidth(190);
    auto *tv = new QVBoxLayout(tabs);
    tv->setContentsMargins(8, 10, 8, 10);
    tv->setSpacing(4);
    auto *g = new QButtonGroup(&d);
    const QStringList names = settingsTabNames(), icons = settingsTabIcons();
    for (int i = 0; i < names.size(); ++i) {
        auto *b = new NeuButton(names[i], icons[i], NeuButton::Chip);
        b->setCheckable(true);
        b->setChecked(i == int(tab));
        b->setHeightHint(42);
        g->addButton(b, i);
        tv->addWidget(b);
    }
    tv->addStretch();
    row->addWidget(tabs);
    auto *stack = new QStackedWidget;
    QWidget *dp = &d;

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
            t->setFixedHeight(54);
            t->setCursor(Qt::PointingHandCursor);
            t->setFont(Theme::font(13, QFont::DemiBold));
            t->setStyleSheet(QString("QPushButton{color:white;border-radius:16px;border:3px solid transparent;"
                                     "background:qlineargradient(x1:0,y1:0,x2:1,y2:0,stop:0 %1,stop:1 %2);}"
                                     "QPushButton:checked{border:3px solid #1E1B4B;}").arg(a, b));
            tgp->addButton(t);
            tl->addWidget(t);
        }
        stack->addWidget(page({
            settingsCard("dark_mode", "Tema", {}, nullptr, {chipRow({"Açık", "Koyu", "Sistem"}, 2, {"light_mode", "dark_mode", "contrast"})}),
            settingsCard("palette", "Renk teması", "Uygulamanın ana renkleri. Yazılar her temada okunaklı kalır.", nullptr, {themeCards}),
            settingsCard("language", "Dil", "İlk açılışta Windows'un diline göre seçildi.", languageCombo(&d)),
            settingsCard("text_fields", "Yazı boyutu", "Arayüz yazılarının büyüklüğü", nullptr, {chipRow({"Küçük", "Normal", "Büyük", "Çok büyük"}, 1)}),
            settingsCard("child_care", "Çocuk kilidi",
                         "Açıkken yalnız çocuk çizim modu görünür; öteki tuvallere erişilemez. Kapatmak için ebeveyn şifresi gerekir.", new NeuSwitch(false),
                         {settingRow("Ebeveyn şifresi", {}, openButton(dp, "Belirle", "lock", "Ebeveyn şifresi"))}),
            settingsCard("notifications", "Bildirimler", "Yeni sürüm ve duyurular (Windows bildirim merkezi)", new NeuSwitch(true)),
            settingsCard("rocket_launch", "Başlangıç", {}, nullptr,
                         {settingRow("Açılışta", {}, combo({"Ana sayfa", "Son tuval", "Yeni tuval"})),
                          settingRow("Windows açılınca başlat", {}, new NeuSwitch(false))}),
        }));
    }
    // Çizim
    stack->addWidget(page({
        settingsCard("draw", "Çizim ekranı", {}, nullptr,
                     {settingRow("Otomatik kaydet", "Kapalıyken değişiklikler Kaydet ile kaydedilir.", new NeuSwitch(true)),
                      settingRow("Panel yerlerini hatırla", "Taşınan paneller bir sonraki açılışta aynı yerde olur.", new NeuSwitch(true)),
                      settingRow("Araç adlarını göster", "Üst araç satırında simgelerin altında ad yazar.", new NeuSwitch(true)),
                      settingRow("Eğitimleri yeniden öner", {}, new NeuButton("Sıfırla", "history", NeuButton::Chip))}),
        settingsCard("auto_awesome", "Yapay zekâ önerileri", "Yeni tuvallerde varsayılan; her tuvalde ayrıca değiştirilebilir.", new NeuSwitch(true),
                     {settingRow("Çizim önerileri", "Çizip durunca düzeltme önerir", new NeuSwitch(true)),
                      settingRow("Şekil önerisi", {}, new NeuSwitch(true)), settingRow("Yazı önerisi", {}, new NeuSwitch(true)),
                      settingRow("Çizgi önerisi", {}, new NeuSwitch(true)), settingRow("Seçimde otomatik öneri", {}, new NeuSwitch(false)),
                      settingRow("3B şekil önerisi", {}, new NeuSwitch(true))}),
        settingsCard("grid_view", "Kılavuz ve ızgara", {}, nullptr,
                     {settingRow("Izgara aralığı", {}, combo({"8 px", "16 px", "32 px", "64 px"}, 2)),
                      settingRow("Mıknatıs (ızgaraya yapıştır)", {}, new NeuSwitch(false))}),
        settingsCard("fitness_center", "Alıştırmalar", "Masaüstünde bütün seviyeler açık; reklam yok.", nullptr,
                     {settingRow("İlerlemeyi sıfırla", {}, new NeuButton("Sıfırla", "history", NeuButton::Chip))}),
    }));
    // Kalem ve fare
    stack->addWidget(page({
        settingsCard("stylus_note", "Tablet kalemi", "Windows Ink ve Wintab kalemleri", nullptr,
                     {settingRow("Kalem sürücüsü", {}, chipRow({"Otomatik", "Windows Ink", "Wintab"}, 0)),
                      settingRow("Basınca duyarlı", "Bastırdıkça çizgi kalınlaşır ve koyulaşır", new NeuSwitch(true)),
                      settingRow("Basınç eğrisi", {}, openButton(dp, "Ayarla", "show_chart", "Basınç eğrisi")),
                      settingRow("Eğimle gölgeleme", {}, new NeuSwitch(true)), settingRow("Hareket tahmini", {}, new NeuSwitch(true)),
                      settingRow("Düşük gecikmeli çizim", {}, new NeuSwitch(true)),
                      settingRow("Yan tuş", {}, combo({"Silgi", "Damlalık", "Kaydır", "Kapalı"})),
                      settingRow("Kalem dışı dokunuşları yok say", {}, new NeuSwitch(true))}),
        settingsCard("mouse", "Fare", {}, nullptr,
                     {settingRow("Tekerlek", {}, combo({"Yakınlaştır", "Kaydır"})),
                      settingRow("Orta tuş", {}, combo({"Kaydır", "Döndür"}))}),
        settingsCard("keyboard", "Kısayollar", "Ctrl+Z geri al · Ctrl+Y yinele · Ctrl+S kaydet · Esc geri · Boşluk + sürükle kaydır", nullptr,
                     {settingRow("Kısayolları düzenle", {}, openButton(dp, "Aç", "keyboard", "Klavye kısayolları"))}),
    }));
    // Kaydetme
    stack->addWidget(page({
        settingsCard("download", "Resim kaydetme", "Kaydetme penceresinin varsayılanları", nullptr,
                     {settingRow("Kaydedilecek dizin", "C:\\Users\\…\\Pictures\\DrawGuidance", openButton(dp, "Değiştir", "folder", "Klasör seç")),
                      settingRow("Varsayılan biçim", {}, combo({"PNG", "JPEG", "WebP", "PDF", "SVG"})),
                      settingRow("Varsayılan çözünürlük (tuval boyutunun katı)", {}, combo({"1×", "2×", "3×", "4×"}, 1)),
                      settingRow("JPEG kalitesi", {}, combo({"%80", "%90", "%100"}, 1))}),
        settingsCard("movie", "Video ve animasyon", {}, nullptr,
                     {settingRow("Zaman atlamalı kayıt", "Çizerken kareleri biriktir", new NeuSwitch(true)),
                      settingRow("Video kalitesi", {}, combo({"720p", "1080p", "4K"}, 1))}),
        settingsCard("folder", "Depolama", "Tuvaller bu bilgisayarda saklanır.", nullptr,
                     {settingRow("Kullanılan alan", "7 tuval · 18 MB", openButton(dp, "Klasörü aç", "folder_open", "Tuval klasörü")),
                      settingRow("Yedekleme", "Haftalık yerel yedek", new NeuSwitch(true))}),
    }));
    // Bağlantı
    stack->addWidget(page({
        settingsCard("devices", "Mobil cihazlarla eşitleme", "Eşitleme yalnızca yerel ağda çalışır; buluta veri gönderilmez.", nullptr,
                     {settingRow("Yerel ağda görünür ol", "Aynı Wi-Fi ağındaki telefon ve tabletler bu bilgisayarı bulabilir.", new NeuSwitch(true)),
                      settingRow("Eşleşmiş cihazlar", "Eşleşmiş cihaz yok", openButton(dp, "Cihaz eşleştir", "add_link", "Cihaz eşleştir")),
                      settingRow("Otomatik eşitle", {}, new NeuSwitch(true)),
                      settingRow("Eşitlenecekler", {}, chipRow({"Tuvaller", "3B çizimler", "Ayarlar"}, 0))}),
        settingsCard("cast", "Canlı yayın", "Tuvali yerel ağdaki telefon ya da tablete yansıt.", nullptr,
                     {settingRow("Yayın kalitesi", {}, combo({"Otomatik", "Yüksek", "Düşük gecikme"})),
                      settingRow("İzleyici çizebilsin", {}, new NeuSwitch(false))}),
    }));
    // Hesap
    stack->addWidget(page({
        settingsCard("account_circle", "Profil", "Bu bilgisayardaki yerel profil", nullptr,
                     {settingRow("Görünen ad", {}, openButton(dp, "Değiştir", "edit", "Görünen ad")),
                      settingRow("Profil resmi", {}, openButton(dp, "Seç", "image", "Profil resmi"))}),
        settingsCard("workspace_premium", "Premium", "Bütün Premium özellikler açık.", nullptr,
                     {settingRow("Abonelik", "Masaüstü aboneliği", openButton(dp, "Yönet", "credit_card", "Abonelik"))}),
        settingsCard("lock", "Gizlilik", {}, nullptr,
                     {settingRow("Hata raporları", "Çökme raporlarını adsız gönder", new NeuSwitch(false)),
                      settingRow("Kullanım verileri", {}, new NeuSwitch(false)),
                      settingRow("Verilerimi dışa aktar", {}, openButton(dp, "Dışa aktar", "ios_share", "Verileri dışa aktar")),
                      settingRow("Yerel verileri sil", {}, openButton(dp, "Sil", "delete", "Yerel verileri sil"))}),
    }));
    // Gelişmiş
    stack->addWidget(page({
        settingsCard("sync", "Güncellemeler", "Yeni sürümler imzalı kurulum dosyasıyla gelir.", nullptr,
                     {settingRow("Otomatik denetle", {}, new NeuSwitch(true)),
                      settingRow("Şimdi denetle", "DrawGuidance Masaüstü 1.0.0 (prototip)", openButton(dp, "Denetle", "sync", "Güncellemeler"))}),
        settingsCard("memory", "Başarım", {}, nullptr,
                     {settingRow("Grafik", {}, combo({"Direct3D 11 (önerilen)", "Yazılım"})),
                      settingRow("Geri alma adımı", {}, combo({"50", "100", "200"}, 1)),
                      settingRow("Önbellek", "128 MB", openButton(dp, "Temizle", "delete_sweep", "Önbelleği temizle"))}),
        settingsCard("chat_bubble", "Geri bildirim", "Görüş ve önerilerini gönder", openButton(dp, "Gönder", "send", "Geri bildirim")),
        settingsCard("info", "Hakkında", "DrawGuidance Masaüstü 1.0.0 (prototip) · Qt 6.12 LTS (LGPLv3)", openButton(dp, "Lisanslar", "description", "Açık kaynak lisansları")),
    }));
    stack->setCurrentIndex(int(tab));
    QObject::connect(g, &QButtonGroup::idClicked, stack, &QStackedWidget::setCurrentIndex);
    row->addWidget(stack, 1);
    d.body()->addLayout(row, 1);
    auto *ok = pillButton("Kapat", true);
    QObject::connect(ok, &QPushButton::clicked, &d, &QDialog::accept);
    d.footer()->addWidget(ok);
    d.exec();
}

// ------------------------------------------------------------------ Yeni tuval

namespace {

QLineEdit *g_name = nullptr;

QWidget *nameField(const QString &ph) {
    auto *s = new NeuSurface(nullptr, Theme::fieldRadius);
    s->setInset(true);
    s->setFixedHeight(48);
    auto *fl = new QHBoxLayout(s);
    fl->setContentsMargins(14, 0, 14, 0);
    auto *e = new QLineEdit;
    e->setFrame(false);
    e->setPlaceholderText(ph);
    e->setFont(Theme::font(14));
    e->setStyleSheet("background:transparent;");
    fl->addWidget(e);
    g_name = e;
    return s;
}

/** Küçük resimli seçim kutucukları (şablon, desen). */
QWidget *thumbPicker(const QList<std::pair<QString, DemoArt::Kind>> &items, int w = 112, int h = 112, bool blankFirst = true) {
    auto *box = new QWidget;
    auto *grid = new QGridLayout(box);
    grid->setContentsMargins(0, 0, 0, 0);
    grid->setSpacing(10);
    auto *g = new QButtonGroup(box);
    const int perRow = 6;
    for (int i = 0; i < items.size(); ++i) {
        auto *b = new QToolButton;
        b->setCheckable(true);
        b->setChecked(i == 0);
        b->setFixedSize(w, h);
        b->setCursor(Qt::PointingHandCursor);
        b->setToolButtonStyle(Qt::ToolButtonTextUnderIcon);
        QPixmap pm(w - 20, h - 46);
        if (i == 0 && blankFirst) pm.fill(Qt::white);
        else pm = DemoArt::thumbnail(items[i].second, pm.size());
        b->setIcon(QIcon(pm));
        b->setIconSize(pm.size());
        b->setText(items[i].first);
        b->setFont(Theme::font(11));
        b->setStyleSheet("QToolButton{background:transparent;border:1px solid rgba(44,53,71,0.18);border-radius:14px;padding-top:6px;}"
                         "QToolButton:checked{border:2px solid #5A5BD8;background:rgba(90,91,216,0.08);color:#5A5BD8;}");
        g->addButton(b);
        grid->addWidget(b, i / perRow, i % perRow);
    }
    return box;
}

/** Çok sayıda seçenek: kaydırılan çok satırlı hap ızgarası. */
QWidget *chipGrid(const QStringList &items, int perRow, int sel = 0) {
    auto *box = new QWidget;
    auto *grid = new QGridLayout(box);
    grid->setContentsMargins(0, 0, 0, 0);
    grid->setSpacing(8);
    auto *g = new QButtonGroup(box);
    for (int i = 0; i < items.size(); ++i) {
        auto *c = new NeuButton(items[i], {}, NeuButton::Chip);
        c->setCheckable(true);
        c->setChecked(i == sel);
        g->addButton(c);
        grid->addWidget(c, i / perRow, i % perRow);
    }
    return box;
}

QWidget *sizeBlock(QWidget *dlg, const QStringList &presets, QSize def) {
    auto *w = new QWidget;
    auto *v = new QVBoxLayout(w);
    v->setContentsMargins(0, 0, 0, 0);
    v->setSpacing(10);
    v->addWidget(chipRow(presets, 0));
    auto *custom = new QHBoxLayout;
    custom->setSpacing(10);
    auto spin = [](int val) {
        auto *s = new QSpinBox;
        s->setRange(64, 16384);
        s->setValue(val);
        s->setSuffix(" px");
        s->setMinimumWidth(120);
        return s;
    };
    custom->addWidget(label("Genişlik", 13, QFont::Normal, Theme::contentMuted));
    custom->addWidget(spin(def.width()));
    custom->addWidget(label("Yükseklik", 13, QFont::Normal, Theme::contentMuted));
    custom->addWidget(spin(def.height()));
    custom->addWidget(new NeuIconButton("swap_horiz", "Yönü değiştir", nullptr, 38));
    custom->addStretch();
    v->addLayout(custom);
    Q_UNUSED(dlg);
    return w;
}

QWidget *colorBlock(QWidget *dlg, bool kids) {
    auto *w = new QWidget;
    auto *colors = new QHBoxLayout(w);
    colors->setContentsMargins(0, 0, 0, 0);
    colors->setSpacing(12);
    auto *cg = new QButtonGroup(w);
    const QStringList list = kids ? QStringList{"#FFFFFF", "#FFF7E6", "#FEF3C7", "#DCFCE7", "#E0F2FE", "#FCE7F3"}
                                  : QStringList{"#FFFFFF", "#FFF8E7", "#F3F4F6", "#E0F2FE", "#FCE7F3", "#1F2937"};
    for (const QString &hex : list) {
        auto *b = new QPushButton;
        b->setCheckable(true);
        b->setChecked(hex == "#FFFFFF");
        b->setFixedSize(40, 40);
        b->setCursor(Qt::PointingHandCursor);
        b->setToolTip(hex);
        b->setStyleSheet(QString("QPushButton{background:%1;border:1px solid rgba(44,53,71,0.24);border-radius:20px;}"
                                 "QPushButton:checked{border:3px solid #5A5BD8;}").arg(hex));
        cg->addButton(b);
        colors->addWidget(b);
    }
    auto *more = new NeuIconButton("colorize", "Başka renk", nullptr, 40);
    QObject::connect(more, &QAbstractButton::clicked, w, [dlg] { showPlaceholder(dlg, "palette", "Renk seçici"); });
    colors->addWidget(more);
    colors->addStretch();
    return w;
}

QWidget *pagesBlock(bool comic) {
    auto *w = new QWidget;
    auto *h = new QHBoxLayout(w);
    h->setContentsMargins(0, 0, 0, 0);
    h->setSpacing(14);
    h->addWidget(chipRow({"1", "2", "4", "8", "16"}, comic ? 2 : 0));
    if (comic) h->addWidget(settingRow("Kapak sayfası", "Tuvalin adı kapak başlığı olur", new NeuSwitch(true)));
    h->addStretch();
    return w;
}

const QStringList &artPatterns() {
    static const QStringList p = {"Düz", "Puantiye", "Küçük puantiye", "Çapraz şerit", "Yatay şerit", "Pötikare", "Ekose", "Zikzak", "Dalga",
                                  "Balık pulu", "Bal peteği", "Baklava", "Yıldızlar", "Kalpler", "Çiçekler", "Yapraklar", "Tuğla örgü", "Balıksırtı",
                                  "Hasır örgü", "Dama", "Konfeti", "Japon dalgası", "Üçgen mozaik", "Dörtyaprak", "Halka zinciri", "Yağmur damlaları",
                                  "Bulutlar", "Kar taneleri", "Ay ve yıldızlar", "Art deco yelpaze", "Mozaik taş"};
    return p;
}
const QStringList &notePapers() {
    static const QStringList p = {"Düz", "Geniş çizgili", "Dar çizgili", "Kenarsız çizgili", "Kareli (5 mm)", "Kareli (1 cm)", "Milimetrik", "Noktalı",
                                  "Sık noktalı", "İzometrik noktalı", "Üçgen ızgara", "Altıgen ızgara", "Cornell not düzeni", "Müzik portesi",
                                  "Güzel yazı (dört çizgi)", "Eğik yazı kılavuzu", "Yapılacaklar listesi", "Haftalık plan", "Günlük plan (saatli)",
                                  "Hikaye tahtası", "Resimli hikaye kağıdı", "Matematik defteri", "Mühendislik kağıdı", "Kutupsal ızgara",
                                  "Yarı logaritmik", "Artı noktalı", "Kesik çizgili", "İki sütunlu", "Sarı hukuk defteri", "Hat ızgarası (田)",
                                  "Kareli yazı (genkō)"};
    return p;
}

QWidget *section(QVBoxLayout *v, const QString &title, QWidget *content) {
    v->addWidget(sectionTitle(title));
    v->addWidget(content);
    return content;
}

/** Bir sekmenin içeriği. */
QWidget *kindPage(QWidget *dlg, int tab) {
    auto *content = new QWidget;
    auto *v = new QVBoxLayout(content);
    v->setContentsMargins(2, 4, 12, 8);
    v->setSpacing(10);
    auto bgImage = [dlg] {
        auto *b = new NeuButton("Resimden arka plan…", "image", NeuButton::Chip);
        QObject::connect(b, &QAbstractButton::clicked, b, [dlg] { showPlaceholder(dlg, "image", "Arka plan resmi", "Bilgisayardan bir resim seç."); });
        return b;
    };
    switch (tab) {
    case 0:  // Vektörel Çizim
        section(v, "Boyut", sizeBlock(dlg, {"A4 dikey", "A4 yatay", "A3", "Kare", "16:9", "4:3", "Instagram 4:5", "Ekran", "Özel"}, {1000, 1414}));
        section(v, "Arka plan rengi", colorBlock(dlg, false));
        section(v, "Desen", chipGrid(artPatterns(), 6));
        v->addWidget(bgImage(), 0, Qt::AlignLeft);
        break;
    case 1:  // Çizgi roman
        section(v, "Şablon", thumbPicker({{"Boş", DemoArt::Kind::Kids}, {"Boş sayfalar", DemoArt::Kind::Comic}, {"Manga sayfası", DemoArt::Kind::Comic},
                                          {"Webtoon", DemoArt::Kind::Comic}, {"Şerit", DemoArt::Kind::Comic}, {"Aksiyon", DemoArt::Kind::Comic},
                                          {"Manga hikâyesi", DemoArt::Kind::Comic}, {"Kovalamaca", DemoArt::Kind::Comic}, {"Şerit hikâye", DemoArt::Kind::Comic}}));
        section(v, "Sayfa boyutu", sizeBlock(dlg, {"A4 sayfa", "B5 manga", "Webtoon", "Yatay şerit", "Kare", "Özel"}, {1240, 1754}));
        section(v, "Sayfa sayısı", pagesBlock(true));
        section(v, "Arka plan rengi", colorBlock(dlg, false));
        section(v, "Desen", chipGrid(artPatterns().mid(0, 12), 6));
        break;
    case 2:  // Çizim (basit)
        section(v, "Boyut", sizeBlock(dlg, {"A4 dikey", "A4 yatay", "Kare", "16:9", "Ekran"}, {1000, 1414}));
        section(v, "Arka plan rengi", colorBlock(dlg, false));
        section(v, "Desen", chipGrid(artPatterns(), 6));
        v->addWidget(bgImage(), 0, Qt::AlignLeft);
        break;
    case 3:  // Çalışma / Not
        section(v, "Şablon", thumbPicker({{"Boş", DemoArt::Kind::Kids}, {"Cornell", DemoArt::Kind::Note}, {"Matematik", DemoArt::Kind::Note},
                                          {"Laboratuvar", DemoArt::Kind::Note}, {"Toplantı", DemoArt::Kind::Note}, {"Zihin haritası", DemoArt::Kind::Diagram},
                                          {"Kimya", DemoArt::Kind::Note}, {"Fizik", DemoArt::Kind::Note}, {"Kelime listesi", DemoArt::Kind::Note},
                                          {"Zaman çizelgesi", DemoArt::Kind::Diagram}, {"Ders planı", DemoArt::Kind::Note}, {"Yapılacaklar", DemoArt::Kind::Note},
                                          {"Haftalık", DemoArt::Kind::Note}, {"Okuma notu", DemoArt::Kind::Note}, {"Alışveriş", DemoArt::Kind::Note},
                                          {"Sınav", DemoArt::Kind::Note}}));
        section(v, "Kâğıt", chipGrid(notePapers(), 5, 1));
        section(v, "Sayfa boyutu", sizeBlock(dlg, {"A4", "A5", "Letter", "Defter", "Özel"}, {1240, 1754}));
        section(v, "Sayfa sayısı", pagesBlock(false));
        section(v, "Kâğıt rengi", colorBlock(dlg, false));
        break;
    case 4:  // Çocuk
        section(v, "Boyut", chipRow({"Yatay", "Dikey", "Kare"}, 0, {"crop_landscape", "crop_portrait", "crop_square"}));
        section(v, "Arka plan rengi", colorBlock(dlg, true));
        section(v, "Boyama sayfası", thumbPicker({{"Boş", DemoArt::Kind::Kids}, {"Dinozor", DemoArt::Kind::Kids}, {"Güneş", DemoArt::Kind::Kids},
                                                   {"Ev", DemoArt::Kind::Kids}, {"Balık", DemoArt::Kind::Kids}, {"Çiçek", DemoArt::Kind::Kids}}));
        break;
    default:  // 3B
        section(v, "Başlangıç düzlemi", chipRow({"Ön", "Yan", "Üst"}, 0, {"crop_free", "crop_free", "crop_free"}));
        section(v, "Görünüm", chipRow({"Yumuşak", "Çizgi film", "Çizgiler"}, 0));
        section(v, "Başlangıç modeli", chipRow({"Boş", "Küp", "Küre", "Silindir", "Örnek: Fincan"}, 0));
        section(v, "Arka plan", colorBlock(dlg, false));
    }
    if (tab != 4) v->addWidget(settingRow("Yapay zekâ kullanılsın", tab == 5 ? "3B şekil önerileri" : "Çizim, yazı ve şekil önerileri; seçime ve 3B şekillere öneri",
                                          new NeuSwitch(true)));
    v->addStretch();
    return scrolled(content);
}

}  // namespace

NewCanvasResult askNewCanvas(QWidget *parent, CanvasKind kind, bool is3d) {
    ThemedDialog d(parent, "add_circle", "Yeni Tuval Oluştur", "Türü seç; her türün kendi seçenekleri vardır.");
    d.resize(960, 780);
    NewCanvasResult res;
    const QList<CanvasKind> kinds = {CanvasKind::Art, CanvasKind::Comic, CanvasKind::SimpleArt, CanvasKind::Notes, CanvasKind::Kids};
    int start = is3d ? 5 : kinds.indexOf(kind);
    if (start < 0) start = 0;
    // sekmeler
    auto *tabs = new QHBoxLayout;
    tabs->setSpacing(8);
    auto *g = new QButtonGroup(&d);
    for (int i = 0; i < 6; ++i) {
        const QString name = i < 5 ? kindInfo(kinds[i]).name : QString("3B çizim");
        const QString icon = i < 5 ? kindInfo(kinds[i]).icon : QString("view_in_ar");
        auto *b = new NeuButton(name, icon, NeuButton::Chip);
        b->setCheckable(true);
        b->setChecked(i == start);
        b->setHeightHint(42);
        g->addButton(b, i);
        tabs->addWidget(b);
    }
    tabs->addStretch();
    d.body()->addLayout(tabs);
    auto *hint = label(start < 5 ? kindInfo(kinds[start]).hint : "Düzlemlere çiz, boya, döndür ve video al", 12, QFont::Normal, Theme::contentMuted);
    d.body()->addWidget(hint);
    d.body()->addWidget(sectionTitle("Tuval adı"));
    d.body()->addWidget(nameField("Örn. Manzara eskizi"));
    QLineEdit *nameEdit = g_name;
    auto *stack = new QStackedWidget;
    for (int i = 0; i < 6; ++i) stack->addWidget(kindPage(&d, i));
    stack->setCurrentIndex(start);
    QObject::connect(g, &QButtonGroup::idClicked, &d, [stack, hint, kinds](int i) {
        stack->setCurrentIndex(i);
        hint->setText(i < 5 ? kindInfo(kinds[i]).hint : "Düzlemlere çiz, boya, döndür ve video al");
    });
    d.body()->addWidget(stack, 1);
    auto *cancel = pillButton("İptal", false);
    auto *ok = pillButton("Oluştur", true);
    QObject::connect(cancel, &QPushButton::clicked, &d, &QDialog::reject);
    QObject::connect(ok, &QPushButton::clicked, &d, &QDialog::accept);
    d.footer()->addWidget(cancel);
    d.footer()->addWidget(ok);
    if (d.exec() != QDialog::Accepted) return res;
    const int t = stack->currentIndex();
    res.ok = true;
    res.is3d = t == 5;
    res.kind = t < 5 ? kinds[t] : CanvasKind::Art;
    res.name = nameEdit->text().isEmpty() ? (res.is3d ? "Yeni 3B çizim" : "Adsız tuval") : nameEdit->text();
    res.size = kindInfo(res.kind).size;
    return res;
}

// ------------------------------------------------------------------ Tuval aç

int askOpenCanvas(QWidget *parent) {
    ThemedDialog d(parent, "folder_open", "Tuval aç", "Tuvallerinden ya da 3B çizimlerinden birini seç. Bilgisayardaki bir dosyayı da içe aktarabilirsin.");
    d.resize(960, 680);
    auto *tools = new QHBoxLayout;
    auto *search = new QLineEdit;
    search->setPlaceholderText("Tuvallerde ara");
    search->setMinimumHeight(40);
    search->setStyleSheet("QLineEdit{border:1px solid rgba(44,53,71,0.24);border-radius:20px;padding:0 16px;background:transparent;}");
    tools->addWidget(search, 1);
    tools->addWidget(combo({"Son düzenlenen", "Ada göre", "Türe göre"}));
    auto *imp = new NeuButton("Dosyadan içe aktar…", "upload_file", NeuButton::Chip);
    QObject::connect(imp, &QAbstractButton::clicked, &d, [&d] { showPlaceholder(&d, "upload_file", "Dosyadan içe aktar", "PNG, JPEG, PSD, SVG, PDF ya da DrawGuidance (.dgc) dosyası seç."); });
    tools->addWidget(imp);
    d.body()->addLayout(tools);
    d.body()->addWidget(chipRow({"Tümü", "Vektörel Çizim", "Çizgi roman", "Çizim", "Çalışma / Not", "Çocuk", "3B Çizim"}, 0));
    auto *gridW = new QWidget;
    auto *grid = new FlowGrid(160, 14, gridW);
    auto *gl = new QVBoxLayout(gridW);
    gl->setContentsMargins(0, 0, 0, 0);
    gl->addWidget(grid);
    gl->addStretch();
    int chosen = -1;
    const QList<SampleCanvas> cs = sampleCanvases();
    for (int i = 0; i < cs.size(); ++i) {
        auto *t = new CanvasTile(cs[i].name, kindInfo(cs[i].kind).name + " · " + cs[i].leftAgo, cs[i].art);
        QObject::connect(t, &CanvasTile::clicked, &d, [&d, &chosen, i] { chosen = i; d.accept(); });
        grid->addCell(t);
    }
    const QStringList models = {"Uçan araba", "Ev", "Fincan"};
    for (int i = 0; i < models.size(); ++i) {
        auto *t = new CanvasTile(models[i], "3B Çizim", DemoArt::Kind::Sketch3D);
        QObject::connect(t, &CanvasTile::clicked, &d, [&d, &chosen, i] { chosen = -2 - i; d.accept(); });
        grid->addCell(t);
    }
    d.body()->addWidget(scrolled(gridW), 1);
    auto *cancel = pillButton("Vazgeç", false);
    QObject::connect(cancel, &QPushButton::clicked, &d, &QDialog::reject);
    d.footer()->addWidget(cancel);
    if (d.exec() != QDialog::Accepted) return -1;
    return chosen;
}

// ------------------------------------------------------------------ yer tutucu pencere

void showPlaceholder(QWidget *parent, const QString &icon, const QString &title, const QString &desc, const QStringList &items) {
    auto *d = new ThemedDialog(parent, icon, title, desc.isEmpty() ? "Bu pencere prototipte yer tutucudur; gerçek içerik sonraki aşamada bağlanacak." : desc);
    d->setAttribute(Qt::WA_DeleteOnClose);
    d->resize(620, 460);
    auto *note = new NeuSurface(nullptr, 18);
    note->setInset(true);
    auto *nl = new QHBoxLayout(note);
    nl->setContentsMargins(14, 10, 14, 10);
    nl->addWidget(iconLabel("construction", QColor(0xF5, 0x9E, 0x0B), 20));
    auto *nt = label("Yer tutucu · arka plan işlemleri henüz bağlı değil", 12, QFont::Medium, Theme::contentMuted);
    nl->addWidget(nt, 1);
    d->body()->addWidget(note);
    const QStringList list = items.isEmpty() ? QStringList{"Seçenek 1", "Seçenek 2", "Seçenek 3", "Seçenek 4", "Seçenek 5", "Seçenek 6"} : items;
    auto *grid = new QGridLayout;
    grid->setSpacing(10);
    auto *g = new QButtonGroup(d);
    for (int i = 0; i < list.size(); ++i) {
        auto *b = new NeuButton(list[i], {}, NeuButton::Chip);
        b->setCheckable(true);
        b->setChecked(i == 0);
        g->addButton(b);
        grid->addWidget(b, i / 3, i % 3);
    }
    d->body()->addLayout(grid);
    auto *s = new QSlider(Qt::Horizontal);
    s->setValue(50);
    d->body()->addWidget(settingRow("Değer", "Örnek ayar", nullptr));
    d->body()->addWidget(s);
    d->body()->addStretch();
    auto *cancel = pillButton("Vazgeç", false);
    auto *ok = pillButton("Uygula", true);
    QObject::connect(cancel, &QPushButton::clicked, d, &QDialog::reject);
    QObject::connect(ok, &QPushButton::clicked, d, &QDialog::accept);
    d->footer()->addWidget(cancel);
    d->footer()->addWidget(ok);
    d->setModal(true);
    d->show();
}
