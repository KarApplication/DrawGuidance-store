// Tuvallerim, Kaydedilenler ve 3B Çizimlerim (mobil yatay düzene göre, örnek veriyle).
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
