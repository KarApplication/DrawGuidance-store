// Tuval düzenleyici: mobil yatay düzen (üst başlık + araç hapları, solda mod seçici, ortada tuval,
// sağda Elemanlar / Katmanlar / Özellikler rayı ve açılır panel). Çizim yalnız bellekte, fareyle/kalemle.
#include <QButtonGroup>
#include <QGridLayout>
#include <QHBoxLayout>
#include <QMouseEvent>
#include <QPainter>
#include <QPainterPath>
#include <QPushButton>
#include <QScrollArea>
#include <QSlider>
#include <QStackedLayout>
#include <QVBoxLayout>

#include "Icons.h"
#include "MainWindow.h"
#include "NeuWidgets.h"
#include "Pages.h"
#include "Theme.h"
#include "Widgets2.h"

namespace {

QSize parseSize(const QString &s) {
    const QStringList p = s.split(QChar(0x00D7));
    return p.size() == 2 ? QSize(p[0].trimmed().toInt(), p[1].trimmed().toInt()) : QSize(1000, 1414);
}

/** Tuval alanı: gri zemin üstünde kâğıt, örnek çizim ve fareyle serbest çizim. */
class CanvasView : public QWidget {
public:
    CanvasView(DemoArt::Kind art, QSize page, bool kids) : m_art(art), m_page(page), m_kids(kids) {
        setMouseTracking(true);
        setCursor(Qt::CrossCursor);
        setMinimumSize(300, 300);
        setAttribute(Qt::WA_OpaquePaintEvent);
    }
    void setZoom(double z) { m_zoom = z; update(); }
    double zoom() const { return m_zoom; }
    QColor ink = QColor(0x5A, 0x5B, 0xD8);
    qreal penWidth = 6;

protected:
    QRectF pageRect() const {
        const QRectF area = QRectF(rect()).adjusted(40, 34, -40, -60);
        const double s = qMin(area.width() / m_page.width(), area.height() / m_page.height()) * m_zoom;
        const QSizeF sz(m_page.width() * s, m_page.height() * s);
        return QRectF(area.center().x() - sz.width() / 2, area.center().y() - sz.height() / 2, sz.width(), sz.height());
    }
    void paintEvent(QPaintEvent *) override {
        QPainter p(this);
        p.setRenderHint(QPainter::Antialiasing);
        p.fillRect(rect(), m_kids ? QColor(0xFF, 0xF7, 0xE6) : QColor(0xDA, 0xE0, 0xEA));
        // ince nokta ızgarası (tuval zemini)
        p.setPen(QPen(Theme::withAlpha(Theme::content, 0.07), 1.6, Qt::SolidLine, Qt::RoundCap));
        for (int y = 12; y < height(); y += 24)
            for (int x = 12; x < width(); x += 24) p.drawPoint(x, y);
        const QRectF pr = pageRect();
        // kâğıt gölgesi yerine çizgi (v40 sade nöromorfik: gölge yok)
        p.setPen(QPen(Theme::outlineStrong(), 1));
        p.setBrush(Qt::white);
        p.drawRect(pr);
        p.save();
        p.setClipRect(pr);
        DemoArt::paint(p, pr, m_art);
        p.restore();
        // kullanıcı çizgileri (sayfa koordinatında 0..1)
        p.save();
        p.setClipRect(pr);
        for (const Stroke &s : m_strokes) drawStroke(p, s, pr);
        p.restore();
    }
    struct Stroke { QPolygonF pts; QColor c; qreal w; };
    void drawStroke(QPainter &p, const Stroke &s, const QRectF &pr) {
        QPainterPath path;
        for (int i = 0; i < s.pts.size(); ++i) {
            const QPointF q(pr.left() + s.pts[i].x() * pr.width(), pr.top() + s.pts[i].y() * pr.height());
            if (i == 0) path.moveTo(q); else path.lineTo(q);
        }
        p.setPen(QPen(s.c, s.w * pr.width() / 1000.0, Qt::SolidLine, Qt::RoundCap, Qt::RoundJoin));
        p.setBrush(Qt::NoBrush);
        p.drawPath(path);
    }
    QPointF toPage(const QPointF &pt) const {
        const QRectF pr = pageRect();
        return {(pt.x() - pr.left()) / pr.width(), (pt.y() - pr.top()) / pr.height()};
    }
    void mousePressEvent(QMouseEvent *e) override {
        if (e->button() != Qt::LeftButton) return;
        m_strokes.append({QPolygonF{toPage(e->position())}, ink, penWidth});
        update();
    }
    void mouseMoveEvent(QMouseEvent *e) override {
        if (!(e->buttons() & Qt::LeftButton) || m_strokes.isEmpty()) return;
        m_strokes.last().pts << toPage(e->position());
        update();
    }
    void wheelEvent(QWheelEvent *e) override {
        if (e->modifiers() & Qt::ControlModifier || true) {
            m_zoom = qBound(0.25, m_zoom * (e->angleDelta().y() > 0 ? 1.1 : 1 / 1.1), 6.0);
            update();
            if (onZoom) onZoom(m_zoom);
        }
    }

public:
    std::function<void(double)> onZoom;
    void undo() { if (!m_strokes.isEmpty()) { m_redo << m_strokes.takeLast(); update(); } }
    void redo() { if (!m_redo.isEmpty()) { m_strokes << m_redo.takeLast(); update(); } }

private:
    DemoArt::Kind m_art;
    QSize m_page;
    bool m_kids;
    double m_zoom = 1.0;
    QList<Stroke> m_strokes, m_redo;
};

/** Düz (çerçevesiz) simge + etiket düğmesi: sağ panel rayı ve mod seçici öğeleri. */
class RailButton : public QAbstractButton {
public:
    RailButton(const QString &icon, const QString &text, int w = 72, int h = 62) : m_icon(icon) {
        setText(text);
        setCheckable(true);
        setFixedSize(w, h);
        setCursor(Qt::PointingHandCursor);
        setToolTip(text);
    }
    QColor tint = Theme::accent;
protected:
    void paintEvent(QPaintEvent *) override {
        QPainter p(this);
        p.setRenderHint(QPainter::Antialiasing);
        const QRectF r = QRectF(rect()).adjusted(4, 3, -4, -3);
        if (isChecked()) {
            Neu::Style st;
            st.selected = true;
            Neu::paintSurface(p, r, 18, st);
        } else if (underMouse()) {
            p.setPen(Qt::NoPen);
            p.setBrush(Theme::withAlpha(Theme::content, 0.05));
            p.drawRoundedRect(r, 18, 18);
        }
        const QColor c = isChecked() ? tint : Theme::content;
        p.drawPixmap((width() - 22) / 2, int(r.top()) + 9, Icons::pixmap(m_icon, c, 22));
        p.setPen(isChecked() ? tint : Theme::contentMuted);
        p.setFont(Theme::font(11, isChecked() ? QFont::DemiBold : QFont::Medium));
        p.drawText(QRectF(r.left(), r.top() + 34, r.width(), 18), Qt::AlignHCenter | Qt::AlignVCenter, text());
    }
    void enterEvent(QEnterEvent *) override { update(); }
    void leaveEvent(QEvent *) override { update(); }
private:
    QString m_icon;
};

struct Chip { QString icon, text; bool premium = false; };

QList<Chip> chipsFor(CanvasKind k, int mode) {
    const bool simple = kindInfo(k).simple;
    if (k == CanvasKind::Kids)
        return {{"brush", "Boya kalemi"}, {"format_color_fill", "Boya kovası"}, {"ink_eraser", "Silgi"}, {"interests", "Şekiller"},
                {"child_care", "Karakterler"}, {"star", "Çıkartma"}, {"fitness_center", "Çizim görevi"}, {"undo", "Geri al"}};
    if (simple) {
        QList<Chip> c = {{"ink_pen", "Kalem"}, {"brush", "Fırça"}, {"ink_eraser", "Silgi"}, {"format_color_fill", "Dolgu"},
                         {"colorize", "Damlalık"}, {"shapes", "Şekil"}, {"text_fields", "Yazı"}, {"add_photo_alternate", "Resim"}};
        if (k == CanvasKind::Notes) c << Chip{"schema", "Diyagram"} << Chip{"functions", "Formül"} << Chip{"table", "Tablo"};
        c << Chip{"straighten", "Cetvel"} << Chip{"select", "Seç"} << Chip{"fitness_center", "Alıştırmalar"};
        return c;
    }
    switch (mode) {
    case 0:  // Seç
        return {{"select", "Kement"}, {"crop_free", "Dikdörtgen"}, {"select_all", "Tümünü seç"}, {"deselect", "Seçimi kaldır"},
                {"content_copy", "Kopyala"}, {"flip", "Çevir"}, {"auto_awesome", "Seçime öneri"}};
    case 2:  // Ekle
        if (k == CanvasKind::Comic)
            return {{"crop_free", "Panel"}, {"chat_bubble", "Balon"}, {"bolt", "Efekt yazısı"}, {"person", "Karakterler", true},
                    {"image", "Arka planlar", true}, {"dashboard", "Şablonlar", true}, {"shapes", "Şekil"}, {"text_fields", "Yazı"},
                    {"add_photo_alternate", "Resim"}, {"view_in_ar", "3B şekil"}};
        return {{"shapes", "Şekil"}, {"text_fields", "Yazı"}, {"add_photo_alternate", "Resim"}, {"schema", "Diyagram"},
                {"functions", "Formül"}, {"table", "Tablo"}, {"view_in_ar", "3B şekil"}, {"auto_fix_high", "Gelişmiş şekiller", true}};
    case 3:  // Düzenle
        return {{"open_with", "Taşı"}, {"rotate_right", "Döndür"}, {"transform", "Ölçekle"}, {"crop", "Kırp"}, {"filter_center_focus", "Perspektif"},
                {"tune", "Renk ayarları"}, {"blur_on", "Gelişmiş efektler", true}, {"auto_fix_high", "Arka plan silme", true}};
    default:  // Çiz
        return {{"ink_pen", "Kalem"}, {"brush", "Fırça"}, {"ink_eraser", "Silgi"}, {"format_color_fill", "Dolgu"}, {"colorize", "Damlalık"},
                {"palette", "Renk"}, {"straighten", "Cetvel"}, {"grid_view", "Kılavuz"}, {"dashboard", "Şablon"}, {"image", "Arka plan"},
                {"fitness_center", "Alıştırmalar"}};
    }
}

QWidget *vline() {
    auto *l = new QFrame;
    l->setFixedWidth(1);
    l->setStyleSheet(QString("background:%1;").arg(Theme::withAlpha(Theme::content, 0.14).name(QColor::HexArgb)));
    return l;
}

/** Panel içeriği: Özellikler (fırça), Elemanlar, Katmanlar. */
QWidget *panelContent(int tab, CanvasKind kind, CanvasView *view) {
    auto *w = new QWidget;
    auto *v = new QVBoxLayout(w);
    v->setContentsMargins(16, 6, 16, 16);
    v->setSpacing(12);
    if (tab == 0) {
        v->addWidget(sectionTitle("Fırça"));
        auto *brushes = new QGridLayout;
        brushes->setSpacing(8);
        const QStringList names = {"Kalem", "Kurşun kalem", "Mürekkep", "Fosforlu", "Kömür", "Pastel", "Suluboya", "Sprey", "Yağlı boya"};
        const QStringList icons = {"ink_pen", "edit", "border_color", "format_paint", "draw", "gesture", "water_drop", "blur_on", "brush"};
        for (int i = 0; i < names.size(); ++i) {
            auto *b = new NeuButton(names[i], icons[i], NeuButton::Chip);
            b->setCheckable(true);
            b->setChecked(i == 0);
            brushes->addWidget(b, i / 3, i % 3);
        }
        v->addLayout(brushes);
        auto slider = [&](const QString &name, int val, std::function<void(int)> f) {
            auto *row = new QHBoxLayout;
            row->addWidget(label(name, 13, QFont::Medium, Theme::content));
            row->addStretch();
            auto *num = label(QString::number(val), 13, QFont::DemiBold, Theme::accent);
            row->addWidget(num);
            v->addLayout(row);
            auto *s = new QSlider(Qt::Horizontal);
            s->setRange(1, 100);
            s->setValue(val);
            QObject::connect(s, &QSlider::valueChanged, num, [num, f](int x) { num->setText(QString::number(x)); if (f) f(x); });
            v->addWidget(s);
        };
        slider("Boyut", 6, [view](int x) { view->penWidth = x; });
        slider("Opaklık", 100, nullptr);
        slider("Yumuşaklık", 30, nullptr);
        v->addWidget(sectionTitle("Renk"));
        auto *grid = new QGridLayout;
        grid->setSpacing(8);
        const QList<QColor> cols = {0x2C3547, 0x5A5BD8, 0xE0457B, 0xEF4444, 0xF59E0B, 0xFACC15, 0x10B981, 0x0EA5E9, 0x8B5CF6, 0x9333EA, 0x78350F, 0xFFFFFF};
        for (int i = 0; i < cols.size(); ++i) {
            auto *b = new QPushButton;
            b->setFixedSize(34, 34);
            b->setCursor(Qt::PointingHandCursor);
            b->setStyleSheet(QString("QPushButton{background:%1;border:1px solid rgba(44,53,71,0.24);border-radius:17px;}"
                                     "QPushButton:hover{border:2px solid #5A5BD8;}").arg(cols[i].name()));
            const QColor c = cols[i];
            QObject::connect(b, &QPushButton::clicked, b, [view, c] { view->ink = c; });
            grid->addWidget(b, i / 6, i % 6);
        }
        v->addLayout(grid);
        auto *sym = new NeuButton("Simetri", "flip", NeuButton::Chip);
        sym->setCheckable(true);
        auto *stab = new NeuButton("Sabitleme", "show_chart", NeuButton::Chip);
        stab->setCheckable(true);
        auto *r = new QHBoxLayout;
        r->addWidget(sym);
        r->addWidget(stab);
        r->addStretch();
        v->addLayout(r);
    } else if (tab == 1) {
        v->addWidget(sectionTitle("Tuvaldeki elemanlar"));
        const QList<QPair<QString, QString>> items = kind == CanvasKind::Comic
            ? QList<QPair<QString, QString>>{{"crop_free", "Panel 1"}, {"crop_free", "Panel 2"}, {"chat_bubble", "Balon: \"Haydi!\""},
                                              {"bolt", "Efekt yazısı: BUM!"}, {"gesture", "Çizgiler (24)"}}
            : kind == CanvasKind::Notes
            ? QList<QPair<QString, QString>>{{"title", "Başlık: Fotosentez"}, {"functions", "Formül"}, {"schema", "Diyagram"},
                                              {"text_fields", "Yazı (3)"}, {"gesture", "Çizgiler (12)"}}
            : QList<QPair<QString, QString>>{{"image", "Gökyüzü"}, {"pentagon", "Dağlar"}, {"shapes", "Güneş"}, {"gesture", "Çizgiler (38)"},
                                              {"text_fields", "Yazı"}};
        for (const auto &[ic, name] : items) {
            auto *s = new NeuSurface(nullptr, 16);
            s->setClickable(true);
            auto *h = new QHBoxLayout(s);
            h->setContentsMargins(12, 10, 12, 10);
            h->addWidget(iconLabel(ic, Theme::accent, 20));
            h->addWidget(label(name, 13, QFont::Medium, Theme::content), 1);
            h->addWidget(iconLabel("visibility", Theme::contentMuted, 18));
            h->addWidget(iconLabel("lock", Theme::withAlpha(Theme::contentMuted, 0.5), 18));
            v->addWidget(s);
        }
    } else {
        auto *head = new QHBoxLayout;
        head->addWidget(sectionTitle("Katmanlar"), 1);
        head->addWidget(new NeuIconButton("add", "Katman ekle", nullptr, 34));
        v->addLayout(head);
        const QStringList layers = {"Çizim", "Şekiller", "Arka plan"};
        for (int i = 0; i < layers.size(); ++i) {
            auto *s = new NeuSurface(nullptr, 16);
            s->setClickable(true);
            s->setSelected(i == 0);
            auto *h = new QHBoxLayout(s);
            h->setContentsMargins(10, 8, 12, 8);
            h->setSpacing(10);
            auto *th = new QLabel;
            th->setFixedSize(54, 40);
            th->setPixmap(DemoArt::thumbnail(DemoArt::Kind::Landscape, {54, 40}));
            th->setStyleSheet("border:1px solid rgba(44,53,71,0.14);border-radius:6px;background:white;");
            h->addWidget(th);
            auto *c = new QVBoxLayout;
            c->setSpacing(0);
            c->addWidget(label(layers[i], 13, QFont::DemiBold, Theme::content));
            c->addWidget(label(i == 2 ? "Kilitli · %100" : "Normal · %100", 11, QFont::Normal, Theme::contentMuted));
            h->addLayout(c, 1);
            h->addWidget(iconLabel("visibility", Theme::contentMuted, 18));
            h->addWidget(iconLabel("drag_indicator", Theme::contentMuted, 18));
            v->addWidget(s);
        }
        v->addWidget(sectionTitle("Karışım"));
        auto *mix = new QHBoxLayout;
        for (QString n : {"Normal", "Çarp", "Ekran", "Kaplama"}) {
            auto *b = new NeuButton(n, {}, NeuButton::Chip);
            b->setCheckable(true);
            b->setChecked(n == "Normal");
            mix->addWidget(b);
        }
        mix->addStretch();
        v->addLayout(mix);
    }
    v->addStretch();
    auto *sa = new QScrollArea;
    sa->setWidget(w);
    sa->setWidgetResizable(true);
    sa->setFrameShape(QFrame::NoFrame);
    sa->setStyleSheet("QScrollArea{background:transparent;} QScrollArea>QWidget>QWidget{background:transparent;}");
    return sa;
}

}  // namespace

EditorPage::EditorPage(MainWindow *w) : m_win(w) {
    auto *l = new QVBoxLayout(this);
    l->setContentsMargins(0, 0, 0, 0);
}

void EditorPage::open(CanvasKind kind, const QString &name, DemoArt::Kind art, const QString &size) {
    m_kind = kind;
    m_name = name;
    m_art = art;
    m_size = size;
    m_mode = 1;
    m_panel = -1;
    m_addMenu = m_brushPicker = false;
    rebuild();
}

void EditorPage::showPanel(int tab) { m_panel = tab; rebuild(); }
void EditorPage::setMode(int mode) { m_mode = mode; rebuild(); }
void EditorPage::showAddMenu(bool on) { m_addMenu = on; rebuild(); }
void EditorPage::showBrushPicker(bool on) { m_brushPicker = on; rebuild(); }

void EditorPage::rebuild() {
    if (m_body) { m_body->hide(); m_body->deleteLater(); }
    m_body = new QWidget(this);
    layout()->addWidget(m_body);
    const KindInfo info = kindInfo(m_kind);
    const bool simple = info.simple;
    const bool kids = m_kind == CanvasKind::Kids;

    auto *root = new QVBoxLayout(m_body);
    root->setContentsMargins(0, 0, 0, 0);
    root->setSpacing(0);

    // --- Üst başlık
    auto *header = new QWidget;
    header->setFixedHeight(64);
    auto *hh = new QHBoxLayout(header);
    hh->setContentsMargins(14, 8, 14, 4);
    hh->setSpacing(10);
    auto *back = new NeuIconButton("arrow_back", "Geri");
    connect(back, &QAbstractButton::clicked, m_win, [this] { m_win->backToMain(); });
    hh->addWidget(back);
    hh->addWidget(tintedCircle(info.icon, info.tint, 34, 18));
    auto *titleCol = new QVBoxLayout;
    titleCol->setSpacing(0);
    titleCol->addWidget(label(m_name, 16, QFont::DemiBold, Theme::content));
    const QString sub = m_size + "  ●  " + info.name + (m_kind == CanvasKind::Notes || m_kind == CanvasKind::Comic ? "  ●  Roboto 45" : "");
    titleCol->addWidget(label(sub, 11, QFont::Normal, Theme::contentMuted));
    hh->addLayout(titleCol);
    hh->addStretch();
    auto *view = new CanvasView(m_art, parseSize(m_size), kids);
    auto *undo = new NeuIconButton("undo", "Geri al (Ctrl+Z)");
    auto *redo = new NeuIconButton("redo", "Yinele (Ctrl+Y)");
    connect(undo, &QAbstractButton::clicked, view, [view] { view->undo(); });
    connect(redo, &QAbstractButton::clicked, view, [view] { view->redo(); });
    hh->addWidget(undo);
    hh->addWidget(redo);
    hh->addSpacing(6);
    auto *cast = new NeuButton("Yayınla", "cast", NeuButton::Chip);
    cast->setToolTip("Tuvali yerel ağdaki telefon ya da tablete yansıt");
    connect(cast, &QAbstractButton::clicked, m_win, [this] { m_win->toast("Yerel ağ yayını prototipte çalışmaz"); });
    hh->addWidget(cast);
    auto *share = new NeuIconButton("share", "Paylaş");
    hh->addWidget(share);
    auto *more = new NeuIconButton("more_vert", "Diğer");
    connect(more, &QAbstractButton::clicked, m_win, [this] { m_win->toast("Tuval ayarları, sayfa ayarları, dışa aktar…"); });
    hh->addWidget(more);
    auto *save = new NeuButton("Kaydet", "download", NeuButton::Primary);
    connect(save, &QAbstractButton::clicked, m_win, [this] { m_win->toast("Kaydetme penceresi: PNG, JPEG, PDF, SVG (prototip)"); });
    hh->addWidget(save);
    root->addWidget(header);

    // --- Araç hapları (tek satır, kayar)
    {
        auto *row = new QHBoxLayout;
        row->setSpacing(8);
        auto *group = new QButtonGroup(m_body);
        const QList<Chip> chips = chipsFor(m_kind, m_mode);
        for (int i = 0; i < chips.size(); ++i) {
            auto *b = new NeuButton(chips[i].text, chips[i].icon, NeuButton::Chip);
            if (chips[i].premium) {
                b->setBadge("Yakında");
                b->setToolTip("Premium özellik · Premium abonelik masaüstünde yakında açılacak");
                connect(b, &QAbstractButton::clicked, m_win, [this] { m_win->toast("Premium özellik · masaüstü aboneliği yakında"); });
            } else {
                b->setCheckable(true);
                group->addButton(b);
                if (i == 0) b->setChecked(true);
            }
            row->addWidget(b);
        }
        row->addStretch();
        auto *sc = hScroll(row);
        auto *wrap = new QWidget;
        auto *wl = new QHBoxLayout(wrap);
        wl->setContentsMargins(14, 2, 14, 2);
        wl->addWidget(sc);
        root->addWidget(wrap);
    }

    // --- Orta: mod seçici | tuval | panel | panel rayı
    auto *mid = new QHBoxLayout;
    mid->setContentsMargins(12, 4, 12, 12);
    mid->setSpacing(10);

    if (!simple) {
        auto *modes = new NeuSurface(nullptr, 26);
        modes->setFixedWidth(80);
        auto *mv = new QVBoxLayout(modes);
        mv->setContentsMargins(0, 8, 0, 8);
        mv->setSpacing(4);
        auto *mg = new QButtonGroup(modes);
        const QStringList names = {"Seç", "Çiz", "Ekle", "Düzenle"};
        const QStringList icons = {"arrow_selector_tool", "draw", "add_circle", "tune"};
        for (int i = 0; i < 4; ++i) {
            auto *b = new RailButton(icons[i], names[i], 80, 64);
            b->setChecked(i == m_mode);
            mg->addButton(b, i);
            mv->addWidget(b, 0, Qt::AlignHCenter);
            connect(b, &QAbstractButton::clicked, this, [this, i] { if (m_mode != i) setMode(i); });
        }
        mv->addStretch();
        auto *modeCol = new QVBoxLayout;
        modeCol->addWidget(modes);
        modeCol->addStretch();
        mid->addLayout(modeCol);
    }

    // tuval kutusu
    auto *canvasBox = new QWidget;
    auto *stack = new QGridLayout(canvasBox);
    stack->setContentsMargins(0, 0, 0, 0);
    auto *frame = new NeuSurface(nullptr, 22);
    auto *fl = new QVBoxLayout(frame);
    fl->setContentsMargins(1, 1, 1, 1);
    fl->addWidget(view);
    frame->setStyleSheet("");
    stack->addWidget(frame, 0, 0);
    // alt bilgi: yakınlaştırma ve sayfa şeridi
    auto *overlay = new QWidget;
    overlay->setAttribute(Qt::WA_TransparentForMouseEvents, false);
    auto *ol = new QHBoxLayout(overlay);
    ol->setContentsMargins(14, 0, 14, 12);
    auto *zoom = new NeuButton("%100", "zoom_in", NeuButton::Chip);
    zoom->setToolTip("Yakınlaştırma (fare tekerleği)");
    view->onZoom = [zoom](double z) { zoom->setText(QString("%%1").arg(qRound(z * 100))); };
    connect(zoom, &QAbstractButton::clicked, view, [view, zoom] { view->setZoom(1.0); zoom->setText("%100"); });
    ol->addWidget(zoom, 0, Qt::AlignBottom);
    ol->addStretch();
    const int pages = m_kind == CanvasKind::Comic ? 4 : m_kind == CanvasKind::Notes ? 3 : 1;
    auto *pageChip = new NeuButton(QString("1 / %1").arg(pages), "pages", NeuButton::Chip);
    ol->addWidget(pageChip, 0, Qt::AlignBottom);
    if (pages > 1) {
        auto *addPage = new NeuIconButton("add", "Sayfa ekle", nullptr, 38);
        ol->addWidget(addPage, 0, Qt::AlignBottom);
    }
    ol->addStretch();
    auto *live = new NeuButton("Yayın kapalı", "cast", NeuButton::Chip);
    live->setEnabled(false);
    ol->addWidget(live, 0, Qt::AlignBottom);
    stack->addWidget(overlay, 0, 0, Qt::AlignBottom);
    if (kids) {
        // çocuk modu: büyük palet şeridi
        auto *pal = new NeuSurface(nullptr, 26);
        auto *pl = new QHBoxLayout(pal);
        pl->setContentsMargins(12, 8, 12, 8);
        pl->setSpacing(10);
        const QList<QColor> cols = {0xEF4444, 0xF97316, 0xFACC15, 0x22C55E, 0x0EA5E9, 0x6366F1, 0xA855F7, 0xEC4899, 0x78350F, 0x111827};
        for (const QColor &c : cols) {
            auto *b = new QPushButton;
            b->setFixedSize(42, 42);
            b->setCursor(Qt::PointingHandCursor);
            b->setStyleSheet(QString("QPushButton{background:%1;border:3px solid white;border-radius:21px;}QPushButton:hover{border-color:#5A5BD8;}").arg(c.name()));
            connect(b, &QPushButton::clicked, view, [view, c] { view->ink = c; view->penWidth = 18; });
            pl->addWidget(b);
        }
        stack->addWidget(pal, 0, 0, Qt::AlignTop | Qt::AlignHCenter);
        view->penWidth = 18;
    }
    mid->addWidget(canvasBox, 1);

    // sağ panel
    if (m_panel >= 0 && !kids) {
        auto *panel = new NeuSurface(nullptr, 22);
        panel->setFixedWidth(330);
        auto *pv = new QVBoxLayout(panel);
        pv->setContentsMargins(0, 12, 0, 0);
        auto *ph = new QHBoxLayout;
        ph->setContentsMargins(16, 0, 10, 0);
        const QStringList titles = {"Özellikler", "Elemanlar", "Katmanlar"};
        ph->addWidget(label(titles[m_panel], 17, QFont::DemiBold, Theme::content), 1);
        auto *close = new NeuIconButton("close", "Kapat", nullptr, 34);
        connect(close, &QAbstractButton::clicked, this, [this] { showPanel(-1); });
        ph->addWidget(close);
        pv->addLayout(ph);
        pv->addWidget(panelContent(m_panel, m_kind, view), 1);
        mid->addWidget(panel);
    }

    if (!kids) {
        auto *rail = new NeuSurface(nullptr, 26);
        rail->setFixedWidth(80);
        auto *rv = new QVBoxLayout(rail);
        rv->setContentsMargins(0, 8, 0, 8);
        rv->setSpacing(4);
        const QStringList names = {"Özellikler", "Elemanlar", "Katmanlar"};
        const QStringList icons = {"tune", "category", "layers"};
        for (int i = 0; i < 3; ++i) {
            auto *b = new RailButton(icons[i], names[i], 80, 64);
            b->setChecked(i == m_panel);
            rv->addWidget(b, 0, Qt::AlignHCenter);
            connect(b, &QAbstractButton::clicked, this, [this, i] { showPanel(m_panel == i ? -1 : i); });
        }
        rv->addStretch();
        auto *railCol = new QVBoxLayout;
        railCol->addWidget(rail);
        railCol->addStretch();
        mid->addLayout(railCol);
    }
    root->addLayout(mid, 1);
    m_body->show();
}
