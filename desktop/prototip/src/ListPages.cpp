// Tuvallerim, Kaydedilenler, 3B Çizim ve Ayarlar sayfaları (örnek veriyle).
#include <QButtonGroup>
#include <QComboBox>
#include <QGridLayout>
#include <QHBoxLayout>
#include <QLineEdit>
#include <QPainter>
#include <QScrollArea>
#include <QVBoxLayout>

#include "Icons.h"
#include "MainWindow.h"
#include "NeuWidgets.h"
#include "Pages.h"
#include "Theme.h"
#include "Widgets2.h"

namespace {

/** Arama kutusu (NeuTextField, alan şekli 16). */
QWidget *searchField(const QString &hint) {
    auto *s = new NeuSurface(nullptr, Theme::fieldRadius);
    s->setInset(true);
    s->setFixedHeight(48);
    auto *h = new QHBoxLayout(s);
    h->setContentsMargins(14, 0, 14, 0);
    h->setSpacing(10);
    h->addWidget(iconLabel("search", Theme::contentMuted, 20));
    auto *e = new QLineEdit;
    e->setPlaceholderText(hint);
    e->setFrame(false);
    e->setFont(Theme::font(14));
    e->setStyleSheet(QString("QLineEdit{background:transparent;color:%1;} ").arg(Theme::hex(Theme::content)));
    h->addWidget(e, 1);
    return s;
}

/** Sayfa başlığı: büyük ad + alt yazı + sağda düğmeler. */
QHBoxLayout *pageHeader(const QString &title, const QString &sub, QVBoxLayout *into) {
    auto *row = new QHBoxLayout;
    row->setSpacing(10);
    auto *col = new QVBoxLayout;
    col->setSpacing(2);
    col->addWidget(label(title, 26, QFont::Bold, Theme::content));
    if (!sub.isEmpty()) col->addWidget(label(sub, 13, QFont::Normal, Theme::contentMuted));
    row->addLayout(col, 1);
    into->addLayout(row);
    return row;
}

/** Seçilebilir haplardan oluşan grup. */
QHBoxLayout *chipGroup(const QStringList &items, int selected, const QStringList &icons = {}) {
    auto *row = new QHBoxLayout;
    row->setSpacing(8);
    auto *g = new QButtonGroup(row);
    for (int i = 0; i < items.size(); ++i) {
        auto *c = new NeuButton(items[i], icons.value(i), NeuButton::Chip);
        c->setCheckable(true);
        c->setChecked(i == selected);
        g->addButton(c);
        row->addWidget(c);
    }
    row->addStretch();
    return row;
}

/** Açma kapama anahtarı. */
class NeuSwitch : public QAbstractButton {
public:
    explicit NeuSwitch(bool on) { setCheckable(true); setChecked(on); setCursor(Qt::PointingHandCursor); setFixedSize(50, 30); }
protected:
    void paintEvent(QPaintEvent *) override {
        QPainter p(this);
        p.setRenderHint(QPainter::Antialiasing);
        const QRectF r(1, 3, 48, 24);
        p.setPen(QPen(isChecked() ? Theme::accent : Theme::outlineStrong(), 1));
        p.setBrush(isChecked() ? Theme::accent : Theme::withAlpha(Theme::content, 0.06));
        p.drawRoundedRect(r, 12, 12);
        const qreal x = isChecked() ? r.right() - 21 : r.left() + 3;
        p.setPen(Qt::NoPen);
        p.setBrush(Qt::white);
        p.drawEllipse(QRectF(x, r.top() + 3, 18, 18));
    }
};

/** Ayar satırı: başlık, açıklama, sağda denetim. */
QWidget *settingRow(const QString &title, const QString &hint, QWidget *control, bool premium = false) {
    auto *w = new QWidget;
    auto *h = new QHBoxLayout(w);
    h->setContentsMargins(4, 8, 4, 8);
    h->setSpacing(14);
    auto *col = new QVBoxLayout;
    col->setSpacing(2);
    auto *t = new QHBoxLayout;
    t->setSpacing(8);
    t->addWidget(label(title, 14, QFont::Medium, Theme::content));
    if (premium) t->addWidget(soonBadge());
    t->addStretch();
    col->addLayout(t);
    if (!hint.isEmpty()) {
        auto *d = label(hint, 12, QFont::Normal, Theme::contentMuted);
        d->setWordWrap(true);
        col->addWidget(d);
    }
    h->addLayout(col, 1);
    if (control) h->addWidget(control, 0, Qt::AlignVCenter);
    return w;
}

/** Ayar kartı: simge + başlık, altında satırlar. */
NeuSurface *settingsCard(const QString &icon, const QString &title, const QList<QWidget *> &rows, const QString &desc = {}) {
    auto *card = new NeuSurface(nullptr, Theme::cardRadius);
    auto *v = new QVBoxLayout(card);
    v->setContentsMargins(18, 16, 18, 12);
    v->setSpacing(4);
    auto *head = new QHBoxLayout;
    head->setSpacing(10);
    head->addWidget(iconLabel(icon, Theme::accent, 22));
    head->addWidget(label(title, 16, QFont::DemiBold, Theme::content), 1);
    v->addLayout(head);
    if (!desc.isEmpty()) {
        auto *d = label(desc, 12, QFont::Normal, Theme::contentMuted);
        d->setWordWrap(true);
        v->addWidget(d);
    }
    v->addSpacing(4);
    for (QWidget *r : rows) v->addWidget(r);
    return card;
}

QComboBox *combo(const QStringList &items, int index = 0) {
    auto *c = new QComboBox;
    c->addItems(items);
    c->setCurrentIndex(index);
    c->setMinimumWidth(170);
    return c;
}

QWidget *chipsWidget(const QStringList &items, int sel) {
    auto *w = new QWidget;
    auto *l = chipGroup(items, sel);
    l->setContentsMargins(0, 0, 0, 0);
    w->setLayout(l);
    return w;
}

}  // namespace

QWidget *createCanvasesPage(MainWindow *w) {
    static const QList<SampleCanvas> canvases = sampleCanvases();
    auto *content = new QWidget;
    auto *v = new QVBoxLayout(content);
    v->setContentsMargins(28, 24, 28, 32);
    v->setSpacing(18);
    auto *head = pageHeader("Tuvallerim", QString("%1 tuval").arg(canvases.size()), v);
    auto *folderBtn = new NeuButton("Yeni klasör", "folder", NeuButton::Button);
    auto *newBtn = new NeuButton("Yeni Tuval", "add", NeuButton::Primary);
    head->addWidget(folderBtn);
    head->addWidget(newBtn);
    QObject::connect(newBtn, &QAbstractButton::clicked, w, [w] { w->newCanvas(CanvasKind::Art); });
    QObject::connect(folderBtn, &QAbstractButton::clicked, w, [w] { w->toast("Klasör oluşturma prototipte çalışmaz"); });

    auto *tools = new QHBoxLayout;
    tools->setSpacing(10);
    tools->addWidget(searchField("Tuvallerde ara"), 1);
    auto *sort = combo({"Son düzenlenen", "En yeni", "Ada göre"});
    tools->addWidget(sort);
    auto *gridBtn = new NeuIconButton("grid_view", "Galeri görünümü");
    auto *listBtn = new NeuIconButton("view_list", "Liste görünümü");
    tools->addWidget(gridBtn);
    tools->addWidget(listBtn);
    v->addLayout(tools);

    auto *filters = chipGroup({"Tümü", "Vektörel Çizim", "Çizgi roman", "Çizim", "Çalışma / Not", "Çocuk"}, 0,
                              {"apps", "brush", "auto_stories", "gesture", "edit_note", "child_care"});
    v->addLayout(filters);

    v->addWidget(sectionTitle("Klasörler"));
    auto *folders = new QHBoxLayout;
    folders->setSpacing(12);
    for (auto [name, count] : QList<QPair<QString, int>>{{"Manzaralar", 1}, {"Okul", 2}}) {
        auto *f = new NeuSurface(nullptr, 18);
        f->setClickable(true);
        f->setFixedSize(210, 64);
        auto *h = new QHBoxLayout(f);
        h->setContentsMargins(14, 0, 14, 0);
        h->addWidget(tintedCircle("folder", Theme::accent, 36, 20));
        auto *c = new QVBoxLayout;
        c->setSpacing(0);
        c->addWidget(label(name, 14, QFont::DemiBold, Theme::content));
        c->addWidget(label(QString("%1 tuval").arg(count), 11, QFont::Normal, Theme::contentMuted));
        h->addLayout(c, 1);
        folders->addWidget(f);
    }
    folders->addStretch();
    v->addLayout(folders);

    v->addWidget(sectionTitle("Tuvaller"));
    auto *grid = new FlowGrid(210, 16);
    for (const SampleCanvas &c : canvases) {
        const KindInfo k = kindInfo(c.kind);
        auto *card = new CanvasGridCard(c.name, k.name + (c.pages > 1 ? QString(" · %1 sayfa").arg(c.pages) : QString()),
                                        c.size + " · " + c.leftAgo, c.art, k.icon, k.tint);
        card->setMinimumHeight(290);
        QObject::connect(card, &CanvasGridCard::clicked, w, [w, &c] { w->openEditor(c.kind, c.name, c.art, c.size); });
        grid->addCell(card);
    }
    v->addWidget(grid);
    v->addStretch();
    return scrollPage(content, 1240);
}

QWidget *createSavedPage(MainWindow *w) {
    auto *content = new QWidget;
    auto *v = new QVBoxLayout(content);
    v->setContentsMargins(28, 24, 28, 32);
    v->setSpacing(18);
    auto *head = pageHeader("Kaydedilenler", "6 dosya", v);
    auto *openFolder = new NeuButton("Klasörde göster", "folder", NeuButton::Button);
    head->addWidget(openFolder);
    QObject::connect(openFolder, &QAbstractButton::clicked, w, [w] { w->toast("Dosya Gezgini prototipte açılmaz"); });
    v->addLayout(chipGroup({"Varsayılan klasör", "Diğer konumlar"}, 0));
    auto *tools = new QHBoxLayout;
    tools->addWidget(sectionTitle("Resimler · Belgeler"), 1);
    tools->addWidget(combo({"Yeniden eskiye", "Eskiden yeniye", "Ada göre", "Boyuta göre"}));
    tools->addWidget(new NeuIconButton("grid_view", "Galeri görünümü"));
    tools->addWidget(new NeuIconButton("view_list", "Liste görünümü"));
    v->addLayout(tools);
    auto *grid = new FlowGrid(210, 16);
    const QList<std::tuple<QString, DemoArt::Kind, QString>> items = {
        {"Gün batımı.png", DemoArt::Kind::Landscape, "1600×1200 px · 1,2 MB"},
        {"Kahraman.pdf", DemoArt::Kind::Comic, "4 sayfa · PDF · 3,4 MB"},
        {"Fen notu.png", DemoArt::Kind::Note, "1240×1754 px · 820 KB"},
        {"Demlik.svg", DemoArt::Kind::Teapot, "SVG · 96 KB"},
        {"Uçan araba.mp4", DemoArt::Kind::Sketch3D, "Video · 12 sn · 4,8 MB"},
        {"Proje akışı.png", DemoArt::Kind::Diagram, "1240×1754 px · 410 KB"},
    };
    for (const auto &[name, art, line] : items) {
        auto *card = new CanvasGridCard(name, line, "Bugün", art, name.endsWith(".pdf") ? "description" : name.endsWith(".mp4") ? "movie" : "image",
                                        Theme::accent);
        QObject::connect(card, &CanvasGridCard::clicked, w, [w, name] { w->toast(name + ": görüntüleyici prototipte açılmaz"); });
        grid->addCell(card);
    }
    v->addWidget(grid);
    v->addStretch();
    return scrollPage(content, 1240);
}

QWidget *createModelsPage(MainWindow *w) {
    auto *content = new QWidget;
    auto *v = new QVBoxLayout(content);
    v->setContentsMargins(28, 24, 28, 32);
    v->setSpacing(18);
    auto *head = pageHeader("3B Çizimlerim", "3B çizimleriniz burada. Sağ tıklayarak silebilirsiniz.", v);
    auto *nb = new NeuButton("Yeni 3B çizim", "add", NeuButton::Primary);
    head->addWidget(nb);
    QObject::connect(nb, &QAbstractButton::clicked, w, [w] { w->new3D(); });
    v->addWidget(searchField("3B şekillerde ara"));
    auto *grid = new FlowGrid(210, 16);
    const QList<QPair<QString, QString>> items = {{"Uçan araba", "4 gün önce"}, {"Ev", "1 hafta önce"}, {"Örnek: Fincan", "Örnek çizim"}};
    for (const auto &[name, when] : items) {
        auto *card = new CanvasGridCard(name, "3B Çizim", when, DemoArt::Kind::Sketch3D, "view_in_ar", QColor(0x10, 0xB9, 0x81));
        QObject::connect(card, &CanvasGridCard::clicked, w, [w, name] { w->openSketch3D(name); });
        grid->addCell(card);
    }
    v->addWidget(grid);
    v->addStretch();
    return scrollPage(content, 1240);
}

QWidget *createSettingsPage(MainWindow *w) {
    auto *content = new QWidget;
    auto *v = new QVBoxLayout(content);
    v->setContentsMargins(28, 24, 28, 32);
    v->setSpacing(18);
    pageHeader("Ayarlar", "DrawGuidance Masaüstü · 1.0.0 (prototip)", v);

    // İki sütun: solda hesap ve görünüm, sağda çizim ayarları
    auto *cols = new QHBoxLayout;
    cols->setSpacing(18);
    auto *left = new QVBoxLayout;
    auto *right = new QVBoxLayout;
    left->setSpacing(18);
    right->setSpacing(18);
    cols->addLayout(left, 1);
    cols->addLayout(right, 1);
    v->addLayout(cols);

    {
        auto *acc = new QWidget;
        auto *h = new QHBoxLayout(acc);
        h->setContentsMargins(4, 6, 4, 6);
        h->setSpacing(12);
        h->addWidget(tintedCircle("person", Theme::accent, 48, 26));
        auto *c = new QVBoxLayout;
        c->setSpacing(1);
        c->addWidget(label("Giriş yapılmadı", 15, QFont::DemiBold, Theme::content));
        auto *d = label("Google ile giriş yaparak tuvallerini telefon ve tablete taşıyabilirsin.", 12, QFont::Normal, Theme::contentMuted);
        d->setWordWrap(true);
        c->addWidget(d);
        h->addLayout(c, 1);
        auto *g = new NeuButton("Google ile giriş", "account_circle", NeuButton::Primary);
        QObject::connect(g, &QAbstractButton::clicked, w, [w] { w->toast("Giriş prototipte çalışmaz"); });
        h->addWidget(g);
        auto *prem = new NeuButton("Abonelik", "workspace_premium", NeuButton::Button);
        prem->setBadge("Yakında");
        prem->setEnabled(false);
        left->addWidget(settingsCard("account_circle", "Hesap",
                                     {acc, settingRow("DrawGuidance Premium", "Masaüstü aboneliği ayrıdır ve yakında açılacak. Masaüstünde reklam yoktur.",
                                                      prem, true)}));
    }
    left->addWidget(settingsCard("palette", "Görünüm",
                                 {settingRow("Tema", {}, chipsWidget({"Açık", "Koyu", "Sistem"}, 2)),
                                  settingRow("Renk teması", "Uygulamanın ana renkleri. Yazılar her temada okunaklı kalır.",
                                             combo({"Lavanta", "Okyanus", "Gün batımı"})),
                                  settingRow("Dil", {}, combo({"Türkçe", "English", "Deutsch", "Español", "Français", "العربية", "Русский", "日本語"}))}));
    left->addWidget(settingsCard("devices", "Mobil cihazlarla eşitleme ve yayın",
                                 {settingRow("Yerel ağda görünür ol", "Aynı Wi-Fi ağındaki telefon ve tabletler bu bilgisayarı bulabilir.", new NeuSwitch(true)),
                                  settingRow("Eşleşmiş cihazlar", "Eşleşmiş cihaz yok", new NeuButton("Cihaz ekle", "add", NeuButton::Chip)),
                                  settingRow("Canlı yayın", "Çizim ekranındaki yayın düğmesiyle tuvali mobil cihaza yansıt.", nullptr)},
                                 "Eşitleme ve yayın yalnızca yerel ağda çalışır; buluta veri gönderilmez."));
    left->addWidget(settingsCard("info", "Hakkında",
                                 {settingRow("Güncellemeler", "Yeni sürümler imzalı kurulum dosyasıyla gelir.",
                                             new NeuButton("Denetle", "sync", NeuButton::Chip)),
                                  settingRow("Hata raporları", "Çökme raporlarını adsız gönder", new NeuSwitch(false)),
                                  settingRow("Geri bildirim", {}, new NeuButton("Gönder", "chat_bubble", NeuButton::Chip)),
                                  settingRow("Gizlilik seçenekleri", {}, new NeuButton("Aç", "lock", NeuButton::Chip))}));
    left->addStretch();

    right->addWidget(settingsCard("draw", "Çizim ekranı",
                                  {settingRow("Otomatik kaydet", "Kapalıyken değişiklikler üstteki Kaydet ile kaydedilir.", new NeuSwitch(true)),
                                   settingRow("Çizim önerileri", "Çizip durunca düzeltme önerir", new NeuSwitch(true)),
                                   settingRow("Şekil önerisi", {}, new NeuSwitch(true)),
                                   settingRow("Yazı önerisi", {}, new NeuSwitch(true)),
                                   settingRow("Çizgi önerisi", {}, new NeuSwitch(true)),
                                   settingRow("Seçimde otomatik öneri", {}, new NeuSwitch(false)),
                                   settingRow("Eğitimleri yeniden öner", {}, new NeuButton("Sıfırla", "history", NeuButton::Chip))}));
    right->addWidget(settingsCard("stylus_note", "Tablet kalemi ve fare",
                                  {settingRow("Kalem tanıma", "Windows Ink ve Wintab kalemleri", chipsWidget({"Otomatik", "Her zaman açık", "Kapalı"}, 0)),
                                   settingRow("Basınca duyarlı", "Bastırdıkça çizgi kalınlaşır; kurşun kalem, kömür, pastel ve yumuşak fırçalarda koyulaşır",
                                              new NeuSwitch(true)),
                                   settingRow("Eğimle gölgeleme", {}, new NeuSwitch(true)),
                                   settingRow("Hareket tahmini", {}, new NeuSwitch(true)),
                                   settingRow("Düşük gecikmeli çizim", {}, new NeuSwitch(true)),
                                   settingRow("Yan tuş silgi olsun", {}, new NeuSwitch(false)),
                                   settingRow("Fare tekerleği", {}, combo({"Yakınlaştır", "Kaydır"}))}));
    right->addWidget(settingsCard("download", "Resim kaydetme",
                                  {settingRow("Kaydedilecek dizin", "C:\\Users\\…\\Pictures\\DrawGuidance", new NeuButton("Değiştir", "folder", NeuButton::Chip)),
                                   settingRow("Varsayılan biçim", {}, combo({"PNG", "JPEG", "WebP", "PDF", "SVG"})),
                                   settingRow("Varsayılan çözünürlük (tuval boyutunun katı)", {}, combo({"1×", "2×", "3×", "4×"}, 1))},
                                  "Resimlerin kaydedileceği dizin ile kaydetme penceresinin varsayılan çözünürlüğü ve biçimi."));
    right->addStretch();
    return scrollPage(content, 1240);
}
