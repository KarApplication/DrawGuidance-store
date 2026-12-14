// Tuval düzenleyici: mobil yatay düzenin uyarlaması.
// Üstte başlık (geri, ad, "1000 × 1414 ● Roboto 45", sağda Yayınla / Diğer / Kaydet), altında araç satırı
// (yuvarlak simge + alt yazı). Tuval alanının üstünde yüzen parçalar: solda mod seçici (Seç, Çiz, Ekle, Düzenle),
// sağda Elemanlar / Katmanlar / Özellikler rayı ve sağa yaslanan panel, sağ üstte yakınlaştırma, altta ipucu ve
// sayfa şeridi. Çizim yalnız bellekte tutulur (fare ya da kalemle); kaydetme, öneri, yapay zekâ yok.
#include <QButtonGroup>
#include <QGridLayout>
#include <QHBoxLayout>
#include <QMouseEvent>
#include <QPainter>
#include <QPainterPath>
#include <QPushButton>
#include <QScrollArea>
#include <QSlider>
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

// ---------------------------------------------------------------- tuval

class CanvasView : public QWidget {
public:
    CanvasView(DemoArt::Kind art, QSize page) : m_art(art), m_page(page) {
        setCursor(Qt::CrossCursor);
        setAttribute(Qt::WA_OpaquePaintEvent);
    }
    QColor ink = QColor(0x2C, 0x35, 0x47);
    qreal penWidth = 6;
    std::function<void(double)> onZoom;
    void setZoom(double z) { m_zoom = z; update(); if (onZoom) onZoom(z); }
    void undo() { if (!m_strokes.isEmpty()) { m_redo << m_strokes.takeLast(); update(); } }
    void redo() { if (!m_redo.isEmpty()) { m_strokes << m_redo.takeLast(); update(); } }
    int bottomReserve = 40;

protected:
    QRectF pageRect() const {
        const QRectF area = QRectF(rect()).adjusted(110, 22, -110, -bottomReserve);
        const double s = qMin(area.width() / m_page.width(), area.height() / m_page.height()) * m_zoom;
        const QSizeF sz(m_page.width() * s, m_page.height() * s);
        return QRectF(area.center().x() - sz.width() / 2 + m_pan.x(), area.center().y() - sz.height() / 2 + m_pan.y(), sz.width(), sz.height());
    }
    void paintEvent(QPaintEvent *) override {
        QPainter p(this);
        p.setRenderHint(QPainter::Antialiasing);
        p.fillRect(rect(), Theme::background);
        const QRectF pr = pageRect();
        // kâğıdın yumuşak gölgesi (mobildeki tuval yüksekliği)
        for (int i = 14; i >= 1; --i) {
            p.setPen(Qt::NoPen);
            p.setBrush(QColor(0x60, 0x70, 0x90, int(5 + (14 - i) * 0.9)));
            p.drawRoundedRect(pr.adjusted(-i * 0.6 + 2, -i * 0.6 + 4, i * 0.6 + 2, i * 0.6 + 6), 8 + i * 0.5, 8 + i * 0.5);
        }
        QPainterPath paper;
        paper.addRoundedRect(pr, 6, 6);
        p.fillPath(paper, Qt::white);
        p.save();
        p.setClipPath(paper);
        DemoArt::paint(p, pr, m_art);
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
        p.setPen(QPen(s.c, qMax(1.0, s.w * pr.width() / 1000.0), Qt::SolidLine, Qt::RoundCap, Qt::RoundJoin));
        p.setBrush(Qt::NoBrush);
        p.drawPath(path);
    }
    QPointF toPage(const QPointF &pt) const {
        const QRectF pr = pageRect();
        return {(pt.x() - pr.left()) / pr.width(), (pt.y() - pr.top()) / pr.height()};
    }
    void mousePressEvent(QMouseEvent *e) override {
        if (e->button() == Qt::MiddleButton || (e->button() == Qt::LeftButton && e->modifiers() & Qt::ShiftModifier)) {
            m_panning = true;
            m_last = e->position();
            setCursor(Qt::ClosedHandCursor);
            return;
        }
        if (e->button() != Qt::LeftButton) return;
        m_redo.clear();
        m_strokes.append({QPolygonF{toPage(e->position())}, ink, penWidth});
        update();
    }
    void mouseMoveEvent(QMouseEvent *e) override {
        if (m_panning) { m_pan += e->position() - m_last; m_last = e->position(); update(); return; }
        if (!(e->buttons() & Qt::LeftButton) || m_strokes.isEmpty()) return;
        m_strokes.last().pts << toPage(e->position());
        update();
    }
    void mouseReleaseEvent(QMouseEvent *) override { if (m_panning) { m_panning = false; setCursor(Qt::CrossCursor); } }
    void wheelEvent(QWheelEvent *e) override {
        setZoom(qBound(0.25, m_zoom * (e->angleDelta().y() > 0 ? 1.1 : 1 / 1.1), 6.0));
    }

private:
    DemoArt::Kind m_art;
    QSize m_page;
    double m_zoom = 1.0;
    QPointF m_pan, m_last;
    bool m_panning = false;
    QList<Stroke> m_strokes, m_redo;
};

// ---------------------------------------------------------------- araç satırı

/** Araç düğmesi: 38 px yuvarlak simge, altında kısa ad (mobil üst menü düğmesi). */
class ToolTile : public QAbstractButton {
public:
    ToolTile(const QString &icon, const QString &text, bool premium = false) : m_icon(icon), m_premium(premium) {
        setText(text);
        setCursor(Qt::PointingHandCursor);
        setToolTip(premium ? text + " · Premium özellik, masaüstünde yakında" : text);
        setAttribute(Qt::WA_Hover);
        const int tw = QFontMetrics(Theme::font(11)).horizontalAdvance(text);
        setFixedSize(qMax(46, tw + 10), 58);
    }
protected:
    void paintEvent(QPaintEvent *) override {
        QPainter p(this);
        p.setRenderHint(QPainter::Antialiasing);
        const bool sel = isCheckable() && isChecked();
        const bool on = isEnabled();
        const QRectF c((width() - 38) / 2.0, 1.5, 37, 37);
        p.setPen(QPen(sel ? Theme::accent : Theme::outline(), sel ? 2 : 1));
        p.setBrush(underMouse() && on ? Theme::withAlpha(Theme::content, 0.06) : Theme::withAlpha(Theme::content, sel ? 0.03 : 0.0));
        p.drawEllipse(c);
        const QColor fg = !on ? Theme::withAlpha(Theme::contentMuted, 0.45) : sel ? Theme::accent : Theme::content;
        p.drawPixmap(QPointF(c.center().x() - 10, c.center().y() - 10), Icons::pixmap(m_icon, fg, 20));
        p.setPen(!on ? Theme::withAlpha(Theme::contentMuted, 0.55) : sel ? Theme::accent : Theme::contentMuted);
        p.setFont(Theme::font(11, sel ? QFont::DemiBold : QFont::Normal));
        p.drawText(QRect(0, 41, width(), 16), Qt::AlignCenter, text());
        if (m_premium) {
            // Premium rozeti (abonelik açılana kadar "yakında")
            const QRectF b(c.right() - 14, c.top() - 2, 26, 13);
            p.setPen(Qt::NoPen);
            p.setBrush(QColor(0xF5, 0x9E, 0x0B));
            p.drawRoundedRect(b, 6.5, 6.5);
            p.setPen(Qt::white);
            p.setFont(Theme::font(8, QFont::Bold));
            p.drawText(b, Qt::AlignCenter, "Pro");
        }
    }
private:
    QString m_icon;
    bool m_premium;
};

/** Sürükleme tutamağı (⋮⋮): mobilde menüler taşınabilir; prototipte görsel. */
QLabel *dragHandle() {
    auto *l = iconLabel("drag_indicator", Theme::contentMuted, 22);
    l->setToolTip("Taşımak için sürükle");
    l->setFixedWidth(30);
    return l;
}

struct Tool { QString icon, text; bool disabled = false; bool premium = false; };

QList<Tool> toolsFor(CanvasKind k, int mode) {
    QList<Tool> t = {{"undo", "Geri al"}, {"redo", "Yinele"}};
    if (k == CanvasKind::SimpleArt) {
        t += QList<Tool>{{"edit", "Fırça Seç"}, {"ink_eraser", "Silgi"}, {"select", "Seç"}, {"open_with", "Taşı", true}, {"palette", "Renk"},
                         {"shapes", "Şekil ekle"}, {"fitness_center", "Alıştırmalar"}, {"grid_view", "Kompozisyon"},
                         {"accessibility_new", "Çizim yardımcısı"}, {"format_color_fill", "Boya kutusu"}, {"image", "Arka plan"}};
        return t;
    }
    if (k == CanvasKind::Notes) {
        t += QList<Tool>{{"short_text", "Yazı kutusu"}, {"text_fields", "Yazı ekle"}, {"schema", "Diyagram ekle"}, {"functions", "Formül ekle"},
                         {"edit", "Fırça Seç"}, {"ink_eraser", "Silgi"}, {"palette", "Renk"}, {"shapes", "Şekil ekle"}, {"table", "Tablo ekle"},
                         {"select", "Seç"}, {"add_photo_alternate", "Resim ekle"}, {"straighten", "Cetvel"}, {"image", "Sayfa düzeni"}};
        return t;
    }
    switch (mode) {
    case 0:
        t += QList<Tool>{{"select", "Dikdörtgen seçim"}, {"gesture", "Serbest seçim"}, {"colorize", "Damlalık"}, {"auto_fix_high", "Sihirli değnek"},
                         {"format_color_fill", "Kement dolgu"}, {"content_copy", "Kopyala", true}, {"content_cut", "Kes", true},
                         {"file_copy", "Panoya al", true}, {"content_paste", "Yapıştır", true}, {"visibility_off", "Gizle", true},
                         {"delete", "Sil", true}};
        break;
    case 2:
        if (k == CanvasKind::Comic)
            t += QList<Tool>{{"shapes", "Şekil ekle"}, {"text_fields", "Yazı ekle"}, {"chat_bubble", "Konuşma balonu"},
                             {"dashboard", "Şablonlar", false, true}, {"accessibility_new", "Karakterler", false, true},
                             {"landscape", "Mekân arka planı", false, true}, {"inventory_2", "Nesneler"}, {"bolt", "Efektler", false, true},
                             {"filter_center_focus", "Odak çizgileri"}, {"texture", "Desenler"}, {"blur_on", "Ekran tonları"},
                             {"grid_view", "Kılavuz çizgileri"}, {"view_in_ar", "3B şekil ekle"}, {"architecture", "Perspektif çizgileri"},
                             {"add_photo_alternate", "Resim ekle"}};
        else
            t += QList<Tool>{{"shapes", "Şekil ekle"}, {"text_fields", "Yazı ekle"}, {"grid_view", "Kılavuz çizgileri"}, {"view_in_ar", "3B şekil ekle"},
                             {"architecture", "Perspektif çizgileri"}, {"add_photo_alternate", "Resim ekle"}};
        break;
    case 3:
        t += QList<Tool>{{"scatter_plot", "Nokta düzenle"}, {"show_chart", "Çizgi düzenle"}, {"format_color_fill", "Alan boya"},
                         {"rotate_right", "Döndür", true}, {"open_in_full", "Ölçekle", true}, {"crop", "Kırp"}, {"open_with", "Taşı", true},
                         {"aspect_ratio", "Genişlet"}, {"transform", "Dönüştür", true}, {"flip", "Yansıma", true}, {"waves", "Sıvılaştır"},
                         {"apps", "Desen yap", true}, {"tune", "Renk ayarları", true}, {"category", "Nesne", true},
                         {"content_copy", "Bağlı kopya", true}, {"opacity", "Opaklık maskesi", true}, {"contrast", "Arka planla uyumla"},
                         {"blur_on", "Gelişmiş efektler", false, true}, {"auto_fix_high", "Arka plan silme", false, true}};
        break;
    default:
        t += QList<Tool>{{"edit", "Fırça Seç"}, {"ink_eraser", "Silgi"}, {"palette", "Renk"}, {"colorize", "Damlalık"}, {"gesture", "Kalem aracı"},
                         {"straighten", "Cetvel"}, {"pentagon", "Şekil kalıbı"}, {"fitness_center", "Alıştırmalar"},
                         {"accessibility_new", "Çizim yardımcısı"}, {"auto_awesome", "Parıltı fırçası"}, {"dark_mode", "Gölge katmanı"},
                         {"light_mode", "Işık katmanı"}, {"texture", "Doku"}, {"format_color_fill", "Boya kutusu"}, {"image", "Arka plan"}};
    }
    return t;
}

// ---------------------------------------------------------------- yüzen parçalar

/** Dikey hap (mod seçici, panel rayı): yuvarlak kenarlı kart. */
class Pill : public QWidget {
public:
    explicit Pill(int radius = 30) : m_r(radius) {}
protected:
    void paintEvent(QPaintEvent *) override {
        QPainter p(this);
        p.setRenderHint(QPainter::Antialiasing);
        Neu::Style s;
        Neu::paintSurface(p, QRectF(rect()).adjusted(0.5, 0.5, -0.5, -0.5), qMin<qreal>(m_r, width() / 2.0), s);
    }
private:
    int m_r;
};

/** Mod seçici öğesi: seçiliyken gömülü daire içinde simge ve ad, değilken yalnız simge. */
class ModeButton : public QAbstractButton {
public:
    ModeButton(const QString &icon, const QString &text) : m_icon(icon) {
        setText(text);
        setCheckable(true);
        setCursor(Qt::PointingHandCursor);
        setToolTip(text);
        setAttribute(Qt::WA_Hover);
    }
protected:
    void paintEvent(QPaintEvent *) override {
        QPainter p(this);
        p.setRenderHint(QPainter::Antialiasing);
        const QRectF c = QRectF(rect()).adjusted(1, 1, -1, -1);
        if (isChecked()) {
            Neu::Style s;
            s.inset = true;
            Neu::paintSurface(p, c, c.height() / 2, s);
            p.drawPixmap(QPointF(c.center().x() - 10, c.top() + 8), Icons::pixmap(m_icon, Theme::accent, 20));
            p.setPen(Theme::accent);
            p.setFont(Theme::font(11, QFont::DemiBold));
            p.drawText(QRectF(c.left() - 6, c.top() + 29, c.width() + 12, 14), Qt::AlignCenter, text());
        } else {
            if (underMouse()) { p.setPen(Qt::NoPen); p.setBrush(Theme::withAlpha(Theme::content, 0.06)); p.drawEllipse(c); }
            p.drawPixmap(QPointF(c.center().x() - 10, c.center().y() - 10), Icons::pixmap(m_icon, Theme::contentMuted, 20));
        }
    }
private:
    QString m_icon;
};

/** Panel rayı öğesi: simge + ad. */
class RailTile : public QAbstractButton {
public:
    RailTile(const QString &icon, const QString &text) : m_icon(icon) {
        setText(text);
        setCheckable(true);
        setCursor(Qt::PointingHandCursor);
        setAttribute(Qt::WA_Hover);
        setFixedSize(72, 52);
    }
protected:
    void paintEvent(QPaintEvent *) override {
        QPainter p(this);
        p.setRenderHint(QPainter::Antialiasing);
        const QRectF r = QRectF(rect()).adjusted(3, 1, -3, -1);
        if (isChecked()) { Neu::Style s; s.inset = true; Neu::paintSurface(p, r, 24, s); }
        else if (underMouse()) { p.setPen(Qt::NoPen); p.setBrush(Theme::withAlpha(Theme::content, 0.05)); p.drawRoundedRect(r, 24, 24); }
        const QColor fg = isChecked() ? Theme::accent : Theme::contentMuted;
        p.drawPixmap(QPointF(width() / 2.0 - 10, 7), Icons::pixmap(m_icon, fg, 20));
        p.setPen(fg);
        p.setFont(Theme::font(11, isChecked() ? QFont::DemiBold : QFont::Normal));
        p.drawText(QRect(0, 30, width(), 16), Qt::AlignCenter, text());
    }
private:
    QString m_icon;
};

/** Küçük hap etiketi (yakınlaştırma, ipucu, fırça bilgisi). */
class InfoPill : public QWidget {
public:
    InfoPill(const QString &icon, const QString &text, int px = 13, const QColor &dot = QColor(), const QString &tail = {})
        : m_icon(icon), m_text(text), m_px(px), m_dot(dot), m_tail(tail) {
        resizeToFit();
        setFixedHeight(px >= 13 ? 34 : 30);
    }
    void setText(const QString &t) { m_text = t; resizeToFit(); update(); }
protected:
    void resizeToFit() {
        QFontMetrics fm(Theme::font(m_px, QFont::Medium));
        int w = 14 + (m_icon.isEmpty() ? 0 : 24) + fm.horizontalAdvance(m_text) + 16;
        if (m_dot.isValid()) w += 16 + QFontMetrics(Theme::font(11)).horizontalAdvance(m_tail) + 6;
        setFixedWidth(w);
    }
    void paintEvent(QPaintEvent *) override {
        QPainter p(this);
        p.setRenderHint(QPainter::Antialiasing);
        Neu::Style s;
        Neu::paintSurface(p, QRectF(rect()).adjusted(0.5, 0.5, -0.5, -0.5), height() / 2.0, s);
        int x = 14;
        if (!m_icon.isEmpty()) { p.drawPixmap(x, (height() - 18) / 2, Icons::pixmap(m_icon, Theme::accent, 18)); x += 24; }
        p.setPen(Theme::content);
        p.setFont(Theme::font(m_px, QFont::Medium));
        const int tw = QFontMetrics(p.font()).horizontalAdvance(m_text);
        p.drawText(QRect(x, 0, tw + 2, height()), Qt::AlignVCenter, m_text);
        x += tw + 14;
        if (m_dot.isValid()) {
            p.setPen(Qt::NoPen);
            p.setBrush(m_dot);
            p.drawEllipse(QPointF(x + 2, height() / 2.0), 6, 6);
            p.setPen(Theme::contentMuted);
            p.setFont(Theme::font(11));
            p.drawText(QRect(x + 14, 0, 60, height()), Qt::AlignVCenter, m_tail);
        }
    }
private:
    QString m_icon, m_text;
    int m_px;
    QColor m_dot;
    QString m_tail;
};

/** Seçili fırçanın göstergesi (tuvalin sol üstü): halka içinde kalem. */
class BrushRing : public QWidget {
public:
    BrushRing() { setFixedSize(52, 56); setToolTip("Seçili fırça: Kalem · 6 px"); }
protected:
    void paintEvent(QPaintEvent *) override {
        QPainter p(this);
        p.setRenderHint(QPainter::Antialiasing);
        p.setPen(QPen(Theme::content, 2));
        p.setBrush(Theme::background);
        p.drawEllipse(QRectF(4, 4, 42, 42));
        p.drawPixmap(15, 15, Icons::pixmap("edit", Theme::accent, 20));
        p.setPen(Qt::NoPen);
        p.setBrush(Theme::content);
        p.drawEllipse(QPointF(25, 51), 1.6, 1.6);
    }
};

/** Çocuk modunun renkli araç kutucukları. */
class KidsTile : public QAbstractButton {
public:
    KidsTile(const QString &icon, const QString &text, QColor bg, bool dim = false) : m_icon(icon), m_bg(bg), m_dim(dim) {
        setText(text);
        setCheckable(!dim);
        setCursor(Qt::PointingHandCursor);
        setFixedSize(70, 70);
    }
protected:
    void paintEvent(QPaintEvent *) override {
        QPainter p(this);
        p.setRenderHint(QPainter::Antialiasing);
        const QRectF r = QRectF(rect()).adjusted(2, 2, -2, -2);
        p.setPen(isChecked() ? QPen(Theme::gradientDeep, 3) : QPen(Qt::white, 2));
        p.setBrush(m_dim ? m_bg.lighter(112) : m_bg);
        p.drawRoundedRect(r, 14, 14);
        const QColor fg = m_dim ? Theme::withAlpha(Theme::content, 0.4) : Theme::gradientDeep;
        p.drawPixmap(QPointF(r.center().x() - 13, r.top() + 10), Icons::pixmap(m_icon, fg, 26));
        p.setPen(fg);
        p.setFont(Theme::font(12, QFont::Bold));
        p.drawText(QRectF(r.left(), r.top() + 40, r.width(), 20), Qt::AlignCenter, text());
    }
private:
    QString m_icon;
    QColor m_bg;
    bool m_dim;
};

/** Çocuk modunun maskotu (sağ altta). */
class Mascot : public QWidget {
public:
    Mascot() { setFixedSize(60, 60); setToolTip("Merhaba! Birlikte çizelim."); }
protected:
    void paintEvent(QPaintEvent *) override {
        QPainter p(this);
        p.setRenderHint(QPainter::Antialiasing);
        QRadialGradient g(QPointF(24, 22), 34);
        g.setColorAt(0, QColor(0xFF, 0xD5, 0x80));
        g.setColorAt(1, QColor(0xF5, 0x8B, 0x3B));
        p.setPen(QPen(QColor(0xE0, 0x6A, 0x2A), 1.5));
        p.setBrush(g);
        p.drawEllipse(QRectF(4, 6, 52, 52));
        p.setPen(Qt::NoPen);
        p.setBrush(QColor(0x7C, 0x3A, 0xED));
        p.drawChord(QRectF(8, 2, 44, 24), 0, 180 * 16);
        for (int x : {22, 38}) {
            p.setBrush(Qt::white);
            p.drawEllipse(QPointF(x, 30), 6, 6);
            p.setBrush(QColor(0x1E, 0x1B, 0x4B));
            p.drawEllipse(QPointF(x + 1, 31), 3, 3);
        }
        p.setPen(QPen(QColor(0x9A, 0x34, 0x12), 2, Qt::SolidLine, Qt::RoundCap));
        p.drawArc(QRectF(22, 34, 16, 10), 200 * 16, 140 * 16);
    }
};

/** Sayfa şeridi (not alma ve çizgi roman): "1 / n", sayfa düğmeleri, sağda +. */
class PageStrip : public QWidget {
public:
    explicit PageStrip(int pages) {
        setFixedHeight(48);
        auto *h = new QHBoxLayout(this);
        h->setContentsMargins(10, 6, 10, 6);
        h->setSpacing(8);
        h->addWidget(label(QString("1 / %1").arg(pages), 12, QFont::Normal, Theme::contentMuted));
        auto *g = new QButtonGroup(this);
        for (int i = 1; i <= pages; ++i) {
            auto *b = new NeuButton(QString::number(i), {}, NeuButton::Chip);
            b->setCheckable(true);
            b->setChecked(i == 1);
            b->setHeightHint(32);
            g->addButton(b);
            h->addWidget(b);
        }
        h->addStretch();
        auto *add = new NeuIconButton("add", "Sayfa ekle", nullptr, 34);
        add->setTint(Theme::accent);
        h->addWidget(add);
    }
protected:
    void paintEvent(QPaintEvent *) override {
        QPainter p(this);
        p.setRenderHint(QPainter::Antialiasing);
        Neu::Style s;
        Neu::paintSurface(p, QRectF(rect()).adjusted(0.5, 0.5, -0.5, -0.5), 24, s);
    }
};

/** Tuval alanı: tuval + yüzen parçaların yerleşimi. */
class Workspace : public QWidget {
public:
    CanvasView *view = nullptr;
    QWidget *modes = nullptr, *modesHandle = nullptr, *rail = nullptr, *panel = nullptr, *zoom = nullptr, *brush = nullptr, *hint = nullptr,
            *pages = nullptr, *mascot = nullptr;
    void place() {
        const int W = width(), H = height();
        const int bottom = pages ? 60 : 0;
        if (view) view->setGeometry(0, 0, W, H);
        if (pages) pages->setGeometry(modes ? 86 : 12, H - 54, W - (modes ? 98 : 24), 48);
        const int panelW = 336;
        if (panel) panel->setGeometry(W - panelW - 12, 8, panelW, H - 16 - bottom);
        if (modes) {
            const QSize s = modes->sizeHint();
            const int y = qMax(60, (H - bottom - s.height()) / 2 + 40);
            modes->setGeometry(12, y, 62, s.height());
            if (modesHandle) modesHandle->setGeometry(28, y - 56, 30, 30);
        }
        if (rail) {
            const QSize s = rail->sizeHint();
            const int x = panel ? W - panelW - 12 - 8 - 82 : W - 82 - 10;
            rail->setGeometry(x, (H - bottom - s.height()) / 2 + 20, 82, s.height());
        }
        if (zoom) zoom->move((panel ? W - 336 - 24 : W - 16) - zoom->width(), 6);
        if (brush) brush->move(modes ? 74 : 12, 4);
        if (hint) hint->move((W - hint->width()) / 2, H - bottom - hint->height() - 14);
        if (mascot) mascot->move(W - mascot->width() - 10, H - mascot->height() - 10);
        for (QWidget *w : {pages, panel, modes, modesHandle, rail, zoom, brush, hint, mascot})
            if (w) w->raise();
    }
protected:
    void resizeEvent(QResizeEvent *) override { place(); }
    void showEvent(QShowEvent *) override { place(); }
};

QWidget *sliderBlock(const QString &title, const QString &value, const QString &hint, int v, std::function<void(int)> f = nullptr) {
    auto *w = new QWidget;
    auto *l = new QVBoxLayout(w);
    l->setContentsMargins(0, 4, 0, 4);
    l->setSpacing(2);
    auto *row = new QHBoxLayout;
    row->addWidget(label(title, 14, QFont::Medium, Theme::content));
    row->addStretch();
    const bool px = value.endsWith("px");
    auto *num = label(value, 12, QFont::Normal, px ? Theme::accent : Theme::contentMuted);
    row->addWidget(num);
    l->addLayout(row);
    if (!hint.isEmpty()) {
        auto *h = label(hint, 11, QFont::Normal, Theme::contentMuted);
        h->setWordWrap(true);
        l->addWidget(h);
    }
    auto *s = new QSlider(Qt::Horizontal);
    s->setRange(1, 100);
    s->setValue(v);
    QObject::connect(s, &QSlider::valueChanged, num, [num, f, px](int x) {
        num->setText(px ? QString("%1 px").arg(x) : QString("%%1").arg(x));
        if (f) f(x);
    });
    l->addWidget(s);
    return w;
}

QWidget *panelBody(int tab, CanvasKind kind, CanvasView *view) {
    auto *w = new QWidget;
    auto *v = new QVBoxLayout(w);
    v->setContentsMargins(16, 4, 16, 16);
    v->setSpacing(10);
    if (tab == 2) {  // Özellikler
        auto *brush = new NeuSurface(nullptr, 26);
        brush->setClickable(true);
        brush->setFixedHeight(58);
        auto *bh = new QHBoxLayout(brush);
        bh->setContentsMargins(16, 0, 16, 0);
        bh->setSpacing(12);
        bh->addWidget(iconLabel("edit", Theme::accent, 24));
        auto *bc = new QVBoxLayout;
        bc->setSpacing(0);
        bc->addWidget(label("Kalem", 14, QFont::Medium, Theme::content));
        bc->addWidget(label("Fırçayı değiştirmek için tıkla", 11, QFont::Normal, Theme::contentMuted));
        bh->addLayout(bc, 1);
        v->addWidget(brush);
        auto *preview = new QLabel;
        preview->setFixedHeight(48);
        preview->setStyleSheet("background:white;border:2px solid rgba(44,53,71,0.18);border-radius:14px;");
        QPixmap pm(300, 44);
        pm.fill(Qt::white);
        {
            QPainter pp(&pm);
            pp.setRenderHint(QPainter::Antialiasing);
            QPainterPath path;
            path.moveTo(12, 28);
            path.cubicTo(50, 46, 70, 4, 120, 18);
            pp.setPen(QPen(Theme::content, 2.2, Qt::SolidLine, Qt::RoundCap));
            pp.drawPath(path);
        }
        preview->setPixmap(pm);
        v->addWidget(preview);
        v->addWidget(sliderBlock("Fırça Boyutu", "6 px", {}, 6, [view](int x) { view->penWidth = x; }));
        v->addWidget(label("1–380 px", 11, QFont::Normal, Theme::contentMuted));
        v->addWidget(sliderBlock("Opaklık", "%100", {}, 100));
        v->addWidget(sliderBlock("Akışkanlık", "%100", "Her geçişte bırakılan boya; düşükte üst üste geçtikçe koyulaşır", 100));
        v->addWidget(sliderBlock("Çizim Gücü", "%100", "Bastırma kuvveti: iz kalınlığı, koyuluğu ve dokunun doluluğu", 100));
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
    } else if (tab == 1) {  // Katmanlar
        auto *hint = label("Yeni elemanlar etkin katmana eklenir. Gizli katman çizilmez; kilitli katmandakiler seçilemez ve silinmez.", 12,
                           QFont::Normal, Theme::contentMuted);
        hint->setWordWrap(true);
        v->addWidget(hint);
        auto *anim = new QHBoxLayout;
        auto *ac = new QVBoxLayout;
        ac->setSpacing(0);
        ac->addWidget(label("Animasyon yardımcısı", 14, QFont::Medium, Theme::content));
        auto *ah = label("Her katman bir kare olur; önceki ve sonraki kareler soluk görünür.", 11, QFont::Normal, Theme::contentMuted);
        ah->setWordWrap(true);
        ac->addWidget(ah);
        anim->addLayout(ac, 1);
        auto *sw = new NeuButton("Kapalı", {}, NeuButton::Chip);
        sw->setCheckable(true);
        QObject::connect(sw, &QAbstractButton::toggled, sw, [sw](bool on) { sw->setText(on ? "Açık" : "Kapalı"); });
        anim->addWidget(sw);
        v->addLayout(anim);
        v->addWidget(new NeuButton("Yeni katman", "add", NeuButton::Button));
        auto *card = new NeuSurface(nullptr, 22);
        card->setInset(true);
        auto *cv = new QVBoxLayout(card);
        cv->setContentsMargins(10, 10, 10, 12);
        cv->setSpacing(6);
        auto *top = new QHBoxLayout;
        top->setSpacing(2);
        auto *tc = new QVBoxLayout;
        tc->setSpacing(0);
        tc->addWidget(label("Katman 1", 14, QFont::Medium, Theme::accent));
        tc->addWidget(label("3 eleman · etkin", 11, QFont::Normal, Theme::contentMuted));
        top->addLayout(tc, 1);
        for (QString ic : {"expand_less", "expand_more", "visibility", "lock_open", "more_vert"}) top->addWidget(new NeuIconButton(ic, ic, nullptr, 30));
        cv->addLayout(top);
        cv->addWidget(sliderBlock("Opaklık", "%100", {}, 100));
        for (QString b : {"Karışım modu: Normal", "Alfa kilidi", "Maske ekle"}) cv->addWidget(new NeuButton(b, {}, NeuButton::Chip), 0, Qt::AlignLeft);
        v->addWidget(card);
    } else {  // Elemanlar
        auto *hint = label("Tuvaldeki elemanlar. Seçmek için tıkla; sürükleyerek sırayı değiştir.", 12, QFont::Normal, Theme::contentMuted);
        hint->setWordWrap(true);
        v->addWidget(hint);
        const QList<QPair<QString, QString>> items = kind == CanvasKind::Comic
            ? QList<QPair<QString, QString>>{{"crop_free", "Panel 1"}, {"crop_free", "Panel 2"}, {"chat_bubble", "Konuşma balonu"},
                                              {"bolt", "Efekt yazısı"}, {"gesture", "Çizgi (3)"}}
            : kind == CanvasKind::Notes
            ? QList<QPair<QString, QString>>{{"title", "Başlık"}, {"functions", "Formül"}, {"schema", "Diyagram"}, {"text_fields", "Yazı (3)"},
                                              {"gesture", "Çizgi (3)"}}
            : QList<QPair<QString, QString>>{{"gesture", "Çizgi"}, {"gesture", "Çizgi"}, {"gesture", "Çizgi"}, {"shapes", "Şekil: Güneş"},
                                              {"image", "Arka plan"}};
        for (const auto &[ic, name] : items) {
            auto *s = new NeuSurface(nullptr, 18);
            s->setClickable(true);
            auto *h = new QHBoxLayout(s);
            h->setContentsMargins(12, 8, 8, 8);
            h->setSpacing(10);
            h->addWidget(tintedCircle(ic, Theme::accent, 32, 18));
            h->addWidget(label(name, 13, QFont::Medium, Theme::content), 1);
            h->addWidget(new NeuIconButton("visibility", "Gizle", nullptr, 30));
            h->addWidget(iconLabel("drag_indicator", Theme::contentMuted, 18));
            v->addWidget(s);
        }
    }
    v->addStretch();
    auto *sa = new QScrollArea;
    sa->setWidget(w);
    sa->setWidgetResizable(true);
    sa->setFrameShape(QFrame::NoFrame);
    sa->setHorizontalScrollBarPolicy(Qt::ScrollBarAlwaysOff);
    sa->setStyleSheet("QScrollArea{background:transparent;} QScrollArea>QWidget>QWidget{background:transparent;}");
    return sa;
}

/** Başlıktaki altı yazılı yuvarlak düğme ("Diğer", "Resmi kaydet"). */
NeuIconButton *headerAction(const QString &icon, const QString &text, bool accent = false) {
    auto *b = new NeuIconButton(icon, text);
    b->setLabel(text);
    if (accent) b->setTint(Theme::accent);
    b->setFixedSize(QFontMetrics(Theme::font(11)).horizontalAdvance(text) + 14, 60);
    return b;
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
    const bool kids = m_kind == CanvasKind::Kids;
    const bool hasModes = m_kind == CanvasKind::Art || m_kind == CanvasKind::Comic;
    const bool multiPage = m_kind == CanvasKind::Notes || m_kind == CanvasKind::Comic;

    auto *root = new QVBoxLayout(m_body);
    root->setContentsMargins(0, 0, 0, 0);
    root->setSpacing(0);

    // --- başlık
    auto *header = new QWidget;
    auto *hh = new QHBoxLayout(header);
    hh->setContentsMargins(16, 12, 16, 0);
    hh->setSpacing(8);
    auto *back = new NeuIconButton("arrow_back", "Geri (Esc)");
    connect(back, &QAbstractButton::clicked, m_win, [this] { m_win->backToMain(); });
    hh->addWidget(back, 0, Qt::AlignTop);
    auto *titleCol = new QVBoxLayout;
    titleCol->setSpacing(1);
    titleCol->setContentsMargins(4, 4, 0, 0);
    titleCol->addWidget(label(m_name, 17, QFont::Medium, Theme::content));
    auto *sub = new QHBoxLayout;
    sub->setSpacing(6);
    sub->addWidget(label(m_size, 11, QFont::Normal, Theme::contentMuted));
    auto *dot = new QLabel;
    dot->setFixedSize(9, 9);
    dot->setStyleSheet(QString("background:%1;border-radius:4px;").arg(Theme::hex(Theme::content)));
    sub->addWidget(dot);
    sub->addWidget(label("Roboto 45", 11, QFont::Normal, Theme::contentMuted));
    sub->addStretch();
    titleCol->addLayout(sub);
    hh->addLayout(titleCol);
    hh->addStretch();
    auto *view = new CanvasView(m_art, parseSize(m_size));
    auto *cast = headerAction("cast", "Yayınla");
    cast->setToolTip("Tuvali yerel ağdaki telefon ya da tablete yansıt");
    connect(cast, &QAbstractButton::clicked, m_win, [this] { m_win->toast("Yerel ağ yayını prototipte çalışmaz"); });
    hh->addWidget(cast, 0, Qt::AlignTop);
    auto *more = headerAction("more_vert", "Diğer");
    connect(more, &QAbstractButton::clicked, m_win, [this] { m_win->toast("Tuval ayarları, sayfa ayarları, dışa aktar… (prototip)"); });
    hh->addWidget(more, 0, Qt::AlignTop);
    auto *save = headerAction("download", multiPage ? "Kaydet" : "Resmi kaydet", true);
    connect(save, &QAbstractButton::clicked, m_win, [this] { m_win->toast("Kaydetme penceresi: PNG, JPEG, PDF, SVG (prototip)"); });
    hh->addWidget(save, 0, Qt::AlignTop);
    root->addWidget(header);

    // --- araç satırı
    auto *toolsRow = new QWidget;
    auto *tr = new QHBoxLayout(toolsRow);
    tr->setContentsMargins(12, 4, 12, 2);
    tr->setSpacing(4);
    tr->addWidget(dragHandle(), 0, Qt::AlignVCenter);
    if (kids) {
        auto *box = new QWidget;
        box->setObjectName("kidsbox");
        box->setAttribute(Qt::WA_StyledBackground);
        box->setStyleSheet("#kidsbox{border:2px solid #F7B955;border-radius:22px;"
                           "background:qlineargradient(x1:0,y1:0,x2:1,y2:0,stop:0 #FFF4DB,stop:1 #F3E8FF);}");
        auto *bl = new QHBoxLayout(box);
        bl->setContentsMargins(6, 4, 6, 4);
        bl->setSpacing(6);
        auto *g = new QButtonGroup(box);
        const QList<std::tuple<QString, QString, QColor, bool>> tiles = {
            {"undo", "Geri al", QColor(0xFE, 0xE7, 0xB0), true}, {"redo", "İleri al", QColor(0xFE, 0xE7, 0xB0), true},
            {"edit", "Kalem", QColor(0x93, 0xC5, 0xFD), false}, {"ink_eraser", "Silgi", QColor(0xF9, 0xA8, 0xD4), false},
            {"brush", "Boya", QColor(0xFD, 0xBA, 0x74), false}, {"format_color_fill", "Kova", QColor(0xFD, 0xE0, 0x47), false},
            {"shapes", "Şekiller", QColor(0x7D, 0xD3, 0xFC), false}, {"emoji_events", "Görev", QColor(0xFC, 0xD3, 0x4D), false}};
        for (const auto &[ic, tx, bg, dim] : tiles) {
            auto *t = new KidsTile(ic, tx, bg, dim);
            if (!dim) { g->addButton(t); if (tx == "Kalem") t->setChecked(true); }
            if (tx == "Geri al") connect(t, &QAbstractButton::clicked, view, [view] { view->undo(); });
            if (tx == "İleri al") connect(t, &QAbstractButton::clicked, view, [view] { view->redo(); });
            if (tx == "Görev") connect(t, &QAbstractButton::clicked, m_win, [this] { m_win->toast("Çizim görevi: masaüstünde bütün seviyeler açık"); });
            bl->addWidget(t);
        }
        tr->addWidget(box);
        tr->addStretch();
        view->penWidth = 14;
    } else {
        auto *row = new QHBoxLayout;
        row->setSpacing(4);
        auto *g = new QButtonGroup(m_body);
        const QList<Tool> tools = toolsFor(m_kind, hasModes ? m_mode : 1);
        bool first = true;
        for (const Tool &t : tools) {
            auto *b = new ToolTile(t.icon, t.text, t.premium);
            if (t.text == "Geri al") {
                connect(b, &QAbstractButton::clicked, view, [view] { view->undo(); });
            } else if (t.text == "Yinele") {
                connect(b, &QAbstractButton::clicked, view, [view] { view->redo(); });
            } else if (t.premium) {
                connect(b, &QAbstractButton::clicked, m_win, [this] { m_win->toast("Premium özellik · masaüstü aboneliği yakında açılacak"); });
            } else if (t.disabled) {
                b->setEnabled(false);
            } else {
                b->setCheckable(true);
                g->addButton(b);
                if (first && !hasModes && t.text == "Fırça Seç") { b->setChecked(true); first = false; }
            }
            row->addWidget(b);
        }
        row->addStretch();
        tr->addWidget(hScroll(row), 1);
    }
    root->addWidget(toolsRow);

    // --- çalışma alanı
    auto *ws = new Workspace;
    view->setParent(ws);
    ws->view = view;
    view->bottomReserve = multiPage ? 90 : 28;
    if (hasModes) {
        auto *pill = new Pill(32);
        pill->setParent(ws);
        auto *pv = new QVBoxLayout(pill);
        pv->setContentsMargins(5, 6, 5, 6);
        pv->setSpacing(4);
        auto *mg = new QButtonGroup(pill);
        const QStringList names = {"Seç", "Çiz", "Ekle", "Düzenle"};
        const QStringList icons = {"select", "draw", "add_circle", "edit"};
        for (int i = 0; i < 4; ++i) {
            auto *b = new ModeButton(icons[i], names[i]);
            b->setChecked(i == m_mode);
            b->setFixedSize(52, i == m_mode ? 52 : 40);
            mg->addButton(b, i);
            pv->addWidget(b, 0, Qt::AlignHCenter);
            connect(b, &QAbstractButton::clicked, this, [this, i] { if (m_mode != i) setMode(i); });
        }
        ws->modes = pill;
        ws->modesHandle = dragHandle();
        ws->modesHandle->setParent(ws);
    }
    {
        auto *pill = new Pill(36);
        pill->setParent(ws);
        auto *rv = new QVBoxLayout(pill);
        rv->setContentsMargins(5, 10, 5, 10);
        rv->setSpacing(4);
        const QStringList names = {"Elemanlar", "Katmanlar", "Özellikler"};
        const QStringList icons = {"widgets", "layers", "tune"};
        for (int i = 0; i < 3; ++i) {
            auto *b = new RailTile(icons[i], names[i]);
            b->setChecked(i == m_panel);
            rv->addWidget(b, 0, Qt::AlignHCenter);
            connect(b, &QAbstractButton::clicked, this, [this, i] { showPanel(m_panel == i ? -1 : i); });
        }
        ws->rail = pill;
    }
    if (m_panel >= 0) {
        auto *panel = new NeuSurface(nullptr, 22);
        panel->setParent(ws);
        auto *pv = new QVBoxLayout(panel);
        pv->setContentsMargins(0, 14, 0, 4);
        pv->setSpacing(8);
        auto *ph = new QHBoxLayout;
        ph->setContentsMargins(16, 0, 14, 0);
        const QStringList titles = {"Elemanlar", "Katmanlar", "Özellikler"};
        ph->addWidget(label(titles[m_panel], 16, QFont::Medium, Theme::content), 1);
        auto *close = new NeuIconButton("close", "Kapat", nullptr, 38);
        connect(close, &QAbstractButton::clicked, this, [this] { showPanel(-1); });
        ph->addWidget(close);
        pv->addLayout(ph);
        pv->addWidget(panelBody(m_panel, m_kind, view), 1);
        ws->panel = panel;
    }
    auto *zoom = new InfoPill("zoom_in", "%100", 12);
    zoom->setParent(ws);
    zoom->setToolTip("Yakınlaştırma: fare tekerleği · kaydırma: Shift + sürükle ya da orta tuş");
    view->onZoom = [zoom](double z) { zoom->setText(QString("%%1").arg(qRound(z * 100))); };
    ws->zoom = zoom;
    if (m_kind == CanvasKind::Art || m_kind == CanvasKind::SimpleArt) {
        if (m_mode == 1 || !hasModes) { ws->brush = new BrushRing; ws->brush->setParent(ws); }
    } else if (m_kind != CanvasKind::Comic || m_mode == 1) {
        ws->brush = new InfoPill("edit", kids ? "Kalem" : "Tükenmez Kalem", 14, Theme::content, kids ? "14px" : "5px");
        ws->brush->setParent(ws);
    }
    if (hasModes && m_mode != 1) {
        const QStringList hints = {"Elemana tıklayarak seç · boş yerde kaydır", "", "Eklemek istediğin yere tıkla", "Düzenlemek istediğin elemana tıkla"};
        const QStringList hicons = {"touch_app", "", "add_circle", "edit"};
        ws->hint = new InfoPill(hicons[m_mode], hints[m_mode], 14);
        ws->hint->setParent(ws);
    }
    if (multiPage) { ws->pages = new PageStrip(m_kind == CanvasKind::Comic ? 4 : 3); ws->pages->setParent(ws); }
    if (kids) { ws->mascot = new Mascot; ws->mascot->setParent(ws); }
    root->addWidget(ws, 1);
    m_body->show();
    ws->place();
}
