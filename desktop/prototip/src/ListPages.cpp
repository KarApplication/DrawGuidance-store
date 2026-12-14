// Tuvallerim, Kaydedilenler ve 3B Çizimlerim: sekmeler ve dört listeleme görünümü
// (büyük kareler, küçük kareler, liste, ayrıntılar). Örnek veriyle.
#include <QButtonGroup>
#include <QGridLayout>
#include <QHBoxLayout>
#include <QLabel>
#include <QLineEdit>
#include <QPainter>
#include <QPainterPath>
#include <QVBoxLayout>

#include "Chrome.h"
#include "Dialogs.h"
#include "I18n.h"
#include "Icons.h"
#include "MainWindow.h"
#include "NeuWidgets.h"
#include "Pages.h"
#include "Theme.h"
#include "Widgets2.h"

namespace {

struct Item {
    QString name, kindName, size, when, spent, icon;
    QColor tint;
    DemoArt::Kind art;
    int group = 0;      // sekme / süzgeç anahtarı
    int order = 0;      // son düzenlenme sırası
    int minutes = 0;    // geçirilen süre
    std::function<void()> open;
};

QWidget *searchField(const QString &hint) {
    auto *s = new NeuSurface(nullptr, Theme::fieldRadius);
    s->setInset(true);
    s->setFixedHeight(46);
    auto *h = new QHBoxLayout(s);
    h->setContentsMargins(14, 0, 14, 0);
    h->setSpacing(12);
    h->addWidget(iconLabel("search", Theme::contentMuted, 20));
    auto *e = new QLineEdit;
    e->setPlaceholderText(hint);
    e->setFrame(false);
    e->setFont(Theme::font(14));
    e->setStyleSheet(QString("QLineEdit{background:transparent;color:%1;}").arg(Theme::hex(Theme::content)));
    h->addWidget(e, 1);
    return s;
}

/** Görünüm seçici: dört simgeli parça. */
QWidget *viewSwitch(MainWindow *w, int page, std::function<void(int)> &setChecked) {
    auto *box = new NeuSurface(nullptr, 23);
    box->setFixedHeight(46);
    auto *h = new QHBoxLayout(box);
    h->setContentsMargins(4, 4, 4, 4);
    h->setSpacing(2);
    auto *g = new QButtonGroup(box);
    const QStringList icons = {"grid_view", "apps", "view_list", "table_rows"};
    const QStringList tips = {"Büyük kareler", "Küçük kareler", "Liste", "Ayrıntılar"};
    for (int i = 0; i < 4; ++i) {
        auto *b = new NeuIconButton(icons[i], tips[i], nullptr, 38);
        b->setCheckable(true);
        b->setChecked(i == 0);
        g->addButton(b, i);
        h->addWidget(b);
    }
    QObject::connect(g, &QButtonGroup::idClicked, w, [w, page](int i) { w->setListView(page, i); });
    setChecked = [g](int i) { if (auto *b = g->button(i)) b->setChecked(true); };
    return box;
}

/** Liste satırı (liste görünümü). */
class ListRow : public QWidget {
public:
    ListRow(const Item &it, bool details) : m_it(it), m_details(details) {
        for (QString *s : {&m_it.name, &m_it.kindName, &m_it.size, &m_it.when, &m_it.spent}) *s = I18n::tr(*s);
        setCursor(Qt::PointingHandCursor);
        setAttribute(Qt::WA_Hover);
        setFixedHeight(details ? 52 : 72);
    }
protected:
    void paintEvent(QPaintEvent *) override {
        QPainter p(this);
        p.setRenderHint(QPainter::Antialiasing);
        const QRectF r = QRectF(rect()).adjusted(0.5, 0.5, -0.5, -0.5);
        if (m_details) {
            if (underMouse()) { p.setPen(Qt::NoPen); p.setBrush(Theme::withAlpha(Theme::accent, 0.08)); p.drawRoundedRect(r, 12, 12); }
            p.setPen(Theme::outline());
            p.drawLine(QPointF(12, r.bottom()), QPointF(r.right() - 12, r.bottom()));
        } else {
            Neu::Style s;
            s.selected = underMouse();
            Neu::paintSurface(p, r, 18, s);
        }
        const int th = m_details ? 36 : 52;
        const QRect thumb(14, (height() - th) / 2, int(th * 1.3), th);
        p.save();
        QPainterPath clip;
        clip.addRoundedRect(thumb, 8, 8);
        p.setClipPath(clip);
        p.fillRect(thumb, Qt::white);
        p.drawPixmap(thumb, DemoArt::thumbnail(m_it.art, thumb.size()));
        p.restore();
        p.setPen(Theme::outline());
        p.setBrush(Qt::NoBrush);
        p.drawRoundedRect(thumb, 8, 8);
        int x = thumb.right() + 16;
        const int W = width();
        if (m_details) {
            // Ad | Tür | Boyut | Değiştirilme | Süre
            const int cols[] = {int(W * 0.30), int(W * 0.18), int(W * 0.16), int(W * 0.18)};
            p.setPen(Theme::content);
            p.setFont(Theme::font(14, QFont::Medium));
            QFontMetrics fm(p.font());
            p.drawText(QRect(x, 0, cols[0] - x, height()), Qt::AlignVCenter, fm.elidedText(m_it.name, Qt::ElideRight, cols[0] - x - 8));
            p.setFont(Theme::font(13));
            p.setPen(Theme::contentMuted);
            int cx = cols[0];
            const QStringList vals = {m_it.kindName, m_it.size, m_it.when, m_it.spent};
            for (int i = 0; i < 4; ++i) {
                const int cw = i < 3 ? cols[i + 1] : W - cx - 50;
                if (i == 0) {
                    p.setPen(Qt::NoPen);
                    p.setBrush(Theme::withAlpha(m_it.tint, 0.16));
                    p.drawEllipse(QPointF(cx + 10, height() / 2.0), 10, 10);
                    p.drawPixmap(cx + 3, height() / 2 - 7, Icons::pixmap(m_it.icon, m_it.tint, 14));
                    p.setPen(Theme::contentMuted);
                    p.drawText(QRect(cx + 26, 0, cw - 30, height()), Qt::AlignVCenter, vals[i]);
                } else {
                    p.drawText(QRect(cx, 0, cw - 8, height()), Qt::AlignVCenter, vals[i]);
                }
                cx += cw;
            }
        } else {
            p.setPen(Theme::content);
            p.setFont(Theme::font(15, QFont::Medium));
            p.drawText(QRect(x, 12, W - x - 260, 24), Qt::AlignVCenter, m_it.name);
            p.setPen(Theme::contentMuted);
            p.setFont(Theme::font(12));
            p.drawText(QRect(x, 36, W - x - 260, 20), Qt::AlignVCenter, m_it.kindName + "  ·  " + m_it.size);
            p.drawText(QRect(W - 250, 0, 190, height()), Qt::AlignVCenter | Qt::AlignRight, m_it.when);
        }
        p.drawPixmap(W - 40, height() / 2 - 10, Icons::pixmap("more_vert", Theme::contentMuted, 20));
    }
    void enterEvent(QEnterEvent *) override { update(); }
    void leaveEvent(QEvent *) override { update(); }
    void mouseReleaseEvent(QMouseEvent *) override { if (m_it.open) m_it.open(); }
private:
    Item m_it;
    bool m_details;
};

/** Öğeleri seçili görünümde, süzülmüş ve sıralanmış gösterir. */
class Collection : public QWidget {
public:
    Collection(const QList<Item> &items, const QStringList &detailHeads) : m_items(items), m_heads(detailHeads) {
        m_layout = new QVBoxLayout(this);
        m_layout->setContentsMargins(0, 0, 0, 0);
        rebuild();
    }
    void setMode(int m) { m_mode = m; rebuild(); }
    void setSort(int s) { m_sort = s; rebuild(); }
    void setGroup(int g) { m_group = g; rebuild(); }
    int count(int group) const {
        int n = 0;
        for (const Item &i : m_items) if (group < 0 || i.group == group) ++n;
        return n;
    }
private:
    void rebuild() {
        if (m_body) { m_body->hide(); m_body->deleteLater(); }
        QList<Item> list;
        for (const Item &i : m_items) if (m_group < 0 || i.group == m_group) list << i;
        std::stable_sort(list.begin(), list.end(), [this](const Item &a, const Item &b) {
            switch (m_sort) {
            case 1: return a.minutes > b.minutes;
            case 2: return a.name.localeAwareCompare(b.name) < 0;
            case 3: return a.kindName.localeAwareCompare(b.kindName) < 0;
            case 4: return a.order > b.order;
            default: return a.order < b.order;
            }
        });
        m_body = new QWidget;
        auto *v = new QVBoxLayout(m_body);
        v->setContentsMargins(0, 0, 0, 0);
        v->setSpacing(m_mode == 3 ? 0 : 10);
        if (list.isEmpty()) {
            auto *e = label("Bu sekmede henüz bir şey yok.", 14, QFont::Normal, Theme::contentMuted);
            e->setContentsMargins(4, 30, 0, 30);
            v->addWidget(e);
        } else if (m_mode <= 1) {
            auto *grid = new FlowGrid(m_mode == 0 ? 200 : 132, m_mode == 0 ? 18 : 12);
            for (const Item &it : list) {
                auto *t = new CanvasTile(it.name, m_mode == 0 ? it.kindName + " · " + it.when : it.when, it.art);
                const auto open = it.open;
                QObject::connect(t, &CanvasTile::clicked, t, [open] { if (open) open(); });
                grid->addCell(t);
            }
            v->addWidget(grid);
        } else {
            if (m_mode == 3) {
                auto *head = new QWidget;
                head->setFixedHeight(34);
                auto *hl = new QHBoxLayout(head);
                hl->setContentsMargins(14, 0, 50, 0);
                hl->setSpacing(0);
                const QList<int> stretch = {30, 18, 16, 18, 18};
                for (int i = 0; i < m_heads.size(); ++i) {
                    auto *l = sectionTitle(m_heads[i]);
                    hl->addWidget(l, stretch.value(i, 10));
                }
                v->addWidget(head);
            }
            for (const Item &it : list) v->addWidget(new ListRow(it, m_mode == 3));
        }
        m_layout->addWidget(m_body);
    }
    QList<Item> m_items;
    QStringList m_heads;
    QVBoxLayout *m_layout;
    QWidget *m_body = nullptr;
    int m_mode = 0, m_sort = 0, m_group = -1;
};

/** Sekme kutucuğu: simge, sayı, ad; seçiliyken gömülü ve vurgulu. */
class TabTile : public QAbstractButton {
public:
    TabTile(const QString &icon, const QColor &tint, int n, const QString &name) : m_icon(icon), m_tint(tint), m_n(n) {
        setText(name);
        setCheckable(true);
        setCursor(Qt::PointingHandCursor);
        setAttribute(Qt::WA_Hover);
        setSizePolicy(QSizePolicy::Fixed, QSizePolicy::Fixed);
    }
    QSize sizeHint() const override { return {qMax(118, QFontMetrics(Theme::font(12, QFont::DemiBold)).horizontalAdvance(text()) + 34), 92}; }
protected:
    void paintEvent(QPaintEvent *) override {
        QPainter p(this);
        p.setRenderHint(QPainter::Antialiasing);
        const QRectF r = QRectF(rect()).adjusted(0.5, 0.5, -0.5, -0.5);
        Neu::Style s;
        s.selected = isChecked();
        s.inset = !isChecked() && underMouse();
        Neu::paintSurface(p, r, 20, s);
        p.setPen(Qt::NoPen);
        p.setBrush(Theme::withAlpha(m_tint, 0.16));
        p.drawEllipse(QRectF(14, 12, 30, 30));
        p.drawPixmap(21, 19, Icons::pixmap(m_icon, m_tint, 16));
        p.setPen(isChecked() ? Theme::accent : Theme::content);
        p.setFont(Theme::font(20, QFont::DemiBold));
        p.drawText(QRectF(14, 44, r.width() - 20, 26), Qt::AlignVCenter, QString::number(m_n));
        p.setPen(isChecked() ? Theme::accent : Theme::contentMuted);
        p.setFont(Theme::font(12, isChecked() ? QFont::DemiBold : QFont::Normal));
        p.drawText(QRectF(14, 68, r.width() - 20, 18), Qt::AlignVCenter, text());
    }
    void enterEvent(QEnterEvent *) override { update(); }
    void leaveEvent(QEvent *) override { update(); }
private:
    QString m_icon;
    QColor m_tint;
    int m_n;
};

QVBoxLayout *pageLayout(QWidget *content) {
    auto *v = new QVBoxLayout(content);
    v->setContentsMargins(24, 18, 20, 24);
    v->setSpacing(16);
    return v;
}

QHBoxLayout *header(QVBoxLayout *v, const QString &title, const QString &sub) {
    auto *row = new QHBoxLayout;
    row->setSpacing(12);
    auto *c = new QVBoxLayout;
    c->setSpacing(1);
    c->addWidget(label(title, 24, QFont::DemiBold, Theme::content));
    if (!sub.isEmpty()) c->addWidget(label(sub, 13, QFont::Normal, Theme::contentMuted));
    row->addLayout(c, 1);
    v->addLayout(row);
    return row;
}

/** Sayfa: başlık, (sekmeler), arama + görünüm seçici, koleksiyon. */
QWidget *collectionPage(MainWindow *w, int page, const QString &title, const QString &sub, const QString &searchHint, const QList<Item> &items,
                        const QList<std::tuple<QString, QString, QColor>> &tabs, const QStringList &detailHeads, QWidget *extraRight = nullptr) {
    auto *content = new QWidget;
    auto *v = pageLayout(content);
    auto *head = header(v, title, sub);
    if (extraRight) head->addWidget(extraRight);
    auto *coll = new Collection(items, detailHeads);
    if (!tabs.isEmpty()) {
        auto *row = new QHBoxLayout;
        row->setSpacing(10);
        auto *g = new QButtonGroup(content);
        for (int i = 0; i < tabs.size(); ++i) {
            const auto &[icon, name, tint] = tabs[i];
            auto *t = new TabTile(icon, tint, coll->count(i - 1), name);
            t->setChecked(i == 0);
            g->addButton(t, i);
            row->addWidget(t);
        }
        row->addStretch();
        QObject::connect(g, &QButtonGroup::idClicked, coll, [coll](int i) { coll->setGroup(i - 1); });
        v->addLayout(row);
    }
    auto *tools = new QHBoxLayout;
    tools->setSpacing(10);
    tools->addWidget(searchField(searchHint), 1);
    std::function<void(int)> setChecked;
    tools->addWidget(viewSwitch(w, page, setChecked));
    v->addLayout(tools);
    v->addWidget(coll);
    v->addStretch();
    w->onListView(page, [coll, setChecked](int m) { coll->setMode(m); setChecked(m); });
    w->onListSort(page, [coll](int s) { coll->setSort(s); });
    return scrollPage(content, 4000);
}

}  // namespace

QWidget *createCanvasesPage(MainWindow *w) {
    const QList<SampleCanvas> cs = sampleCanvases();
    const QList<CanvasKind> order = {CanvasKind::Art, CanvasKind::Comic, CanvasKind::SimpleArt, CanvasKind::Notes, CanvasKind::Kids};
    QList<Item> items;
    const QList<int> minutes = {134, 100, 58, 35, 27, 18, 12};
    for (int i = 0; i < cs.size(); ++i) {
        const SampleCanvas c = cs[i];
        const KindInfo k = kindInfo(c.kind);
        Item it;
        it.name = c.name;
        it.kindName = k.name + (c.pages > 1 ? QString(" · %1 sayfa").arg(c.pages) : QString());
        it.size = c.size;
        it.when = c.leftAgo;
        it.spent = c.timeSpent;
        it.icon = k.icon;
        it.tint = k.tint;
        it.art = c.art;
        it.group = order.indexOf(c.kind);
        it.order = i;
        it.minutes = minutes.value(i);
        it.open = [w, c] { w->openEditor(c.kind, c.name, c.art, c.size); };
        items << it;
    }
    QList<std::tuple<QString, QString, QColor>> tabs = {{"photo_library", "Tümü", Theme::accent}};
    for (CanvasKind k : order) tabs << std::make_tuple(kindInfo(k).icon, kindInfo(k).name, kindInfo(k).tint);
    return collectionPage(w, 1, "Tuvallerim", QString("%1 tuval · 2 klasör").arg(cs.size()), "Tuvallerde ara", items, tabs,
                          {"Ad", "Tür", "Boyut", "Değiştirilme", "Geçirilen süre"});
}

QWidget *createSavedPage(MainWindow *w) {
    QList<Item> items;
    const QList<std::tuple<QString, DemoArt::Kind, QString, QString, int>> files = {
        {"Gün batımı.png", DemoArt::Kind::Landscape, "PNG resim", "1,2 MB", 0}, {"Kahraman.pdf", DemoArt::Kind::Comic, "PDF belge", "3,4 MB", 1},
        {"Fen notu.png", DemoArt::Kind::Note, "PNG resim", "820 KB", 0},       {"Demlik.svg", DemoArt::Kind::Teapot, "SVG resim", "96 KB", 0},
        {"Uçan araba.mp4", DemoArt::Kind::Sketch3D, "MP4 video", "4,8 MB", 2}, {"Proje akışı.pdf", DemoArt::Kind::Diagram, "PDF belge", "410 KB", 1},
    };
    const QStringList whens = {"Bugün 21:40", "Bugün 18:12", "Dün", "2 gün önce", "4 gün önce", "1 hafta önce"};
    for (int i = 0; i < files.size(); ++i) {
        const auto &[name, art, type, size, group] = files[i];
        Item it;
        it.name = name;
        it.kindName = type;
        it.size = size;
        it.when = whens[i];
        it.spent = "C:\\…\\Pictures\\DrawGuidance";
        it.icon = group == 0 ? "image" : group == 1 ? "picture_as_pdf" : "movie";
        it.tint = group == 0 ? QColor(0x0E, 0xA5, 0xE9) : group == 1 ? QColor(0xEF, 0x44, 0x44) : QColor(0x8B, 0x5C, 0xF6);
        it.art = art;
        it.group = group;
        it.order = i;
        it.minutes = 100 - i;
        const QString n = name;
        it.open = [w, n] { showPlaceholder(w, "image", n, "Görüntüleyici prototipte yer tutucudur."); };
        items << it;
    }
    auto *loc = new QWidget;
    auto *ll = new QHBoxLayout(loc);
    ll->setContentsMargins(0, 0, 0, 0);
    ll->addWidget(chipRow({"Varsayılan klasör (6)", "Diğer konumlar (0)"}, 0, {"folder", "folder_open"}));
    return collectionPage(w, 2, "Kaydedilenler", "Kaydettiğin resimler, belgeler ve videolar", "Dosyalarda ara", items,
                          {{"folder", "Tümü", Theme::accent}, {"image", "Resimler", QColor(0x0E, 0xA5, 0xE9)},
                           {"picture_as_pdf", "Belgeler", QColor(0xEF, 0x44, 0x44)}, {"movie", "Videolar", QColor(0x8B, 0x5C, 0xF6)}},
                          {"Ad", "Tür", "Boyut", "Kaydedilme", "Konum"}, loc);
}

QWidget *createModelsPage(MainWindow *w) {
    QList<Item> items;
    const QList<std::tuple<QString, QString, int>> models = {{"Uçan araba", "4 gün önce", 0}, {"Ev", "1 hafta önce", 0}, {"Fincan", "Örnek çizim", 1}};
    for (int i = 0; i < models.size(); ++i) {
        const auto &[name, when, group] = models[i];
        Item it;
        it.name = name;
        it.kindName = group ? "Örnek 3B çizim" : "3B Çizim";
        it.size = QString("%1 düzlem").arg(3 - i);
        it.when = when;
        it.spent = QString("%1 dk").arg(40 - i * 12);
        it.icon = "view_in_ar";
        it.tint = QColor(0x10, 0xB9, 0x81);
        it.art = DemoArt::Kind::Sketch3D;
        it.group = group;
        it.order = i;
        const QString n = name;
        it.open = [w, n] { w->openSketch3D(n); };
        items << it;
    }
    return collectionPage(w, 3, "3B Çizimlerim", "3B çizimlerin burada. Sağ tıklayarak silebilirsin.", "3B çizimlerde ara", items,
                          {{"view_in_ar", "Tümü", QColor(0x10, 0xB9, 0x81)}, {"draw", "Benim çizimlerim", Theme::accent},
                           {"auto_awesome", "Örnekler", QColor(0xF5, 0x9E, 0x0B)}},
                          {"Ad", "Tür", "Düzlem", "Değiştirilme", "Geçirilen süre"});
}
