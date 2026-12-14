// Tuval ekranı (2B türler ve 3B çizim).
// Başlık çubuğu araç çubuğuna dönüşür: Geri, tuval adı | Yeni, Kaydet, Düzen, Tuval/Sahne, Sayfa, Görünüm,
// Yapay zekâ, Yayınla, (Video al), Ayarlar | Mobil cihazlar, Hesap.
// Çalışma alanındaki bütün parçalar taşınabilir panellerdir: üstte modun araçları, solda Elemanlar / Katmanlar /
// Özellikler rayı ve paneli, sağda mod seçici (Seç, Çiz, Ekle, Düzenle), altta sayfa şeridi ve seçim paneli.
// Pencere açan araçlar yer tutucu pencere, seçim paneli açanlar alt panel gösterir. Arka plan işlemi yoktur.
#include <QButtonGroup>
#include <QGridLayout>
#include <QHBoxLayout>
#include <QLabel>
#include <QMap>
#include <QMenu>
#include <QMouseEvent>
#include <QPainter>
#include <QPainterPath>
#include <QPushButton>
#include <QScrollArea>
#include <QSet>
#include <QSlider>
#include <QToolButton>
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

QMap<QString, QPoint> g_panelPos;  // taşınan panellerin yerleri (oturum boyunca)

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
    QMargins reserve{120, 100, 100, 40};
    void setZoom(double z) { m_zoom = qBound(0.25, z, 6.0); update(); if (onZoom) onZoom(m_zoom); }
    double zoom() const { return m_zoom; }
    void fit() { m_pan = {}; setZoom(1.0); }
    void undo() { if (!m_strokes.isEmpty()) { m_redo << m_strokes.takeLast(); update(); } }
    void redo() { if (!m_redo.isEmpty()) { m_strokes << m_redo.takeLast(); update(); } }

protected:
    QRectF pageRect() const {
        const QRectF area = QRectF(rect()).adjusted(reserve.left(), reserve.top(), -reserve.right(), -reserve.bottom());
        const double s = qMin(area.width() / m_page.width(), area.height() / m_page.height()) * m_zoom;
        const QSizeF sz(m_page.width() * s, m_page.height() * s);
        return QRectF(area.center().x() - sz.width() / 2 + m_pan.x(), area.center().y() - sz.height() / 2 + m_pan.y(), sz.width(), sz.height());
    }
    void paintEvent(QPaintEvent *) override {
        QPainter p(this);
        p.setRenderHint(QPainter::Antialiasing);
        p.fillRect(rect(), Theme::background);
        const QRectF pr = pageRect();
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
        for (const Stroke &s : m_strokes) {
            QPainterPath path;
            for (int i = 0; i < s.pts.size(); ++i) {
                const QPointF q(pr.left() + s.pts[i].x() * pr.width(), pr.top() + s.pts[i].y() * pr.height());
                if (i == 0) path.moveTo(q); else path.lineTo(q);
            }
            p.setPen(QPen(s.c, qMax(1.0, s.w * pr.width() / 1000.0), Qt::SolidLine, Qt::RoundCap, Qt::RoundJoin));
            p.setBrush(Qt::NoBrush);
            p.drawPath(path);
        }
        p.restore();
    }
    struct Stroke { QPolygonF pts; QColor c; qreal w; };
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
    void wheelEvent(QWheelEvent *e) override { setZoom(m_zoom * (e->angleDelta().y() > 0 ? 1.1 : 1 / 1.1)); }

private:
    DemoArt::Kind m_art;
    QSize m_page;
    double m_zoom = 1.0;
    QPointF m_pan, m_last;
    bool m_panning = false;
    QList<Stroke> m_strokes, m_redo;
};

// ---------------------------------------------------------------- araçlar

enum class ToolType { Select, Sheet, Window, Action };
struct Tool { QString icon, text; ToolType type = ToolType::Select; };

const QSet<QString> &windowTools() {
    static const QSet<QString> s = {"Renk", "Alıştırmalar", "Arka plan", "Resim ekle", "Şablonlar", "Formül ekle", "Tablo ekle", "Renk ayarları",
                                    "Gelişmiş efektler", "Arka plan silme", "Görev", "Resim", "Model içe aktar", "Arka plan rengi", "Yazı"};
    return s;
}
const QSet<QString> &sheetTools() {
    static const QSet<QString> s = {"Fırça Seç", "Cetvel", "Şekil kalıbı", "Çizim yardımcısı", "Parıltı fırçası", "Gölge katmanı", "Işık katmanı", "Doku",
                                    "Şekil ekle", "Kılavuz çizgileri", "3B şekil ekle", "Perspektif çizgileri", "Konuşma balonu", "Karakterler",
                                    "Mekân arka planı", "Nesneler", "Efektler", "Odak çizgileri", "Desenler", "Ekran tonları", "Sıvılaştır", "Desen yap",
                                    "Opaklık maskesi", "Sihirli değnek", "Diyagram ekle", "Kompozisyon", "Şekiller", "Boya", "Sayfa düzeni", "Fırça ayarları",
                                    "Kılavuzlar", "Boya ayarları", "Işık", "Nesne", "Yazı kutusu"};
    return s;
}
const QSet<QString> &actionTools() {
    static const QSet<QString> s = {"Geri al", "Yinele", "İleri al", "Kopyala", "Kes", "Panoya al", "Yapıştır", "Gizle", "Sil", "Çizgileri sil",
                                    "Kamera sıfırla", "Düzlemi sil", "Düzlemi gizle", "Grupla"};
    return s;
}

Tool tool(const QString &icon, const QString &text) {
    ToolType t = ToolType::Select;
    if (windowTools().contains(text)) t = ToolType::Window;
    else if (sheetTools().contains(text)) t = ToolType::Sheet;
    else if (actionTools().contains(text)) t = ToolType::Action;
    return {icon, text, t};
}

QList<Tool> toolsFor(CanvasKind k, bool is3d, int mode) {
    QList<Tool> t = {tool("undo", "Geri al"), tool("redo", "Yinele")};
    auto add = [&](std::initializer_list<std::pair<const char *, const char *>> list) {
        for (auto &[i, n] : list) t << tool(QString::fromUtf8(i), QString::fromUtf8(n));
    };
    if (is3d) {
        switch (mode) {
        case 1: add({{"crop_free", "Ön düzlem"}, {"crop_free", "Yan düzlem"}, {"crop_free", "Üst düzlem"}, {"rotate_90_degrees_ccw", "Düzlemi döndür"},
                     {"open_with", "Düzlemi taşı"}, {"add_box", "Yeni düzlem"}, {"texture", "Eğik düzlem"}, {"visibility_off", "Düzlemi gizle"},
                     {"delete", "Düzlemi sil"}}); break;
        case 2: add({{"select", "Seç"}, {"open_with", "Taşı"}, {"rotate_right", "Döndür"}, {"open_in_full", "Ölçekle"}, {"content_copy", "Kopyala"},
                     {"flip", "Ayna"}, {"category", "Grupla"}, {"delete", "Sil"}}); break;
        case 3: add({{"check_box_outline_blank", "Küp"}, {"circle", "Küre"}, {"database", "Silindir"}, {"change_history", "Koni"},
                     {"donut_large", "Torus"}, {"filter_hdr", "Piramit"}, {"crop_square", "Düzlem"}, {"image", "Resim"}, {"text_fields", "Yazı"},
                     {"upload_file", "Model içe aktar"}}); break;
        case 4: add({{"blur_on", "Yumuşak"}, {"animation", "Çizgi film"}, {"gesture", "Çizgiler"}, {"light_mode", "Işık"},
                     {"format_color_fill", "Arka plan rengi"}, {"grid_on", "Izgara"}, {"3d_rotation", "Eksenler"}, {"center_focus_strong", "Kamera sıfırla"},
                     {"autorenew", "Döner tabla"}}); break;
        default: add({{"edit", "Kalem"}, {"draw", "Kara kalem"}, {"ink_pen", "Tükenmez"}, {"tune", "Fırça ayarları"}, {"grid_view", "Kılavuzlar"},
                      {"format_color_fill", "Doldur"}, {"ink_eraser", "Silgi"}, {"gesture", "Leke"}, {"format_paint", "Modele boya"},
                      {"tune", "Boya ayarları"}, {"palette", "Renk"}, {"flip", "Simetri"}, {"delete_sweep", "Çizgileri sil"}});
        }
        return t;
    }
    if (k == CanvasKind::SimpleArt) {
        add({{"edit", "Fırça Seç"}, {"ink_eraser", "Silgi"}, {"select", "Seç"}, {"open_with", "Taşı"}, {"palette", "Renk"}, {"shapes", "Şekil ekle"},
             {"fitness_center", "Alıştırmalar"}, {"grid_view", "Kompozisyon"}, {"accessibility_new", "Çizim yardımcısı"},
             {"format_color_fill", "Boya kutusu"}, {"image", "Arka plan"}});
        return t;
    }
    if (k == CanvasKind::Notes) {
        add({{"short_text", "Yazı kutusu"}, {"text_fields", "Yazı ekle"}, {"schema", "Diyagram ekle"}, {"functions", "Formül ekle"}, {"edit", "Fırça Seç"},
             {"ink_eraser", "Silgi"}, {"palette", "Renk"}, {"shapes", "Şekil ekle"}, {"table", "Tablo ekle"}, {"select", "Seç"},
             {"add_photo_alternate", "Resim ekle"}, {"straighten", "Cetvel"}, {"auto_stories", "Sayfa düzeni"}});
        return t;
    }
    switch (mode) {
    case 0:
        add({{"select", "Dikdörtgen seçim"}, {"gesture", "Serbest seçim"}, {"colorize", "Damlalık"}, {"auto_fix_high", "Sihirli değnek"},
             {"format_color_fill", "Kement dolgu"}, {"content_copy", "Kopyala"}, {"content_cut", "Kes"}, {"file_copy", "Panoya al"},
             {"content_paste", "Yapıştır"}, {"visibility_off", "Gizle"}, {"delete", "Sil"}});
        break;
    case 2:
        if (k == CanvasKind::Comic)
            add({{"shapes", "Şekil ekle"}, {"text_fields", "Yazı ekle"}, {"chat_bubble", "Konuşma balonu"}, {"dashboard", "Şablonlar"},
                 {"accessibility_new", "Karakterler"}, {"landscape", "Mekân arka planı"}, {"inventory_2", "Nesneler"}, {"bolt", "Efektler"},
                 {"filter_center_focus", "Odak çizgileri"}, {"texture", "Desenler"}, {"blur_on", "Ekran tonları"}, {"grid_view", "Kılavuz çizgileri"},
                 {"view_in_ar", "3B şekil ekle"}, {"architecture", "Perspektif çizgileri"}, {"add_photo_alternate", "Resim ekle"}});
        else
            add({{"shapes", "Şekil ekle"}, {"text_fields", "Yazı ekle"}, {"grid_view", "Kılavuz çizgileri"}, {"view_in_ar", "3B şekil ekle"},
                 {"architecture", "Perspektif çizgileri"}, {"add_photo_alternate", "Resim ekle"}, {"dashboard", "Şablonlar"}});
        break;
    case 3:
        add({{"scatter_plot", "Nokta düzenle"}, {"show_chart", "Çizgi düzenle"}, {"format_color_fill", "Alan boya"}, {"rotate_right", "Döndür"},
             {"open_in_full", "Ölçekle"}, {"crop", "Kırp"}, {"open_with", "Taşı"}, {"aspect_ratio", "Genişlet"}, {"transform", "Dönüştür"},
             {"flip", "Yansıma"}, {"waves", "Sıvılaştır"}, {"apps", "Desen yap"}, {"tune", "Renk ayarları"}, {"category", "Nesne"},
             {"content_copy", "Bağlı kopya"}, {"opacity", "Opaklık maskesi"}, {"contrast", "Arka planla uyumla"}, {"blur_on", "Gelişmiş efektler"},
             {"auto_fix_high", "Arka plan silme"}});
        break;
    default:
        add({{"edit", "Fırça Seç"}, {"ink_eraser", "Silgi"}, {"palette", "Renk"}, {"colorize", "Damlalık"}, {"gesture", "Kalem aracı"},
             {"straighten", "Cetvel"}, {"pentagon", "Şekil kalıbı"}, {"fitness_center", "Alıştırmalar"}, {"accessibility_new", "Çizim yardımcısı"},
             {"auto_awesome", "Parıltı fırçası"}, {"dark_mode", "Gölge katmanı"}, {"light_mode", "Işık katmanı"}, {"texture", "Doku"},
             {"format_color_fill", "Boya kutusu"}, {"image", "Arka plan"}});
    }
    return t;
}

QStringList sheetItems(const QString &title) {
    static const QMap<QString, QStringList> m = {
        {"Fırça Seç", {"Kalem", "Kurşun kalem", "Tükenmez", "Mürekkep", "Fosforlu", "Kömür", "Pastel", "Suluboya", "Sprey", "Yağlı boya", "Hava fırçası", "Kaligrafi"}},
        {"Şekil ekle", {"Dikdörtgen", "Daire", "Üçgen", "Yıldız", "Ok", "Kalp", "Çokgen", "Çizgi", "Bulut", "Konuşma"}},
        {"Şekiller", {"Daire", "Kare", "Yıldız", "Kalp", "Güneş", "Bulut", "Çiçek", "Balık"}},
        {"Konuşma balonu", {"Konuşma", "Düşünce", "Bağırma", "Fısıltı", "Anlatıcı kutusu", "Telsiz"}},
        {"Karakterler", {"Kahraman", "Kötü adam", "Çocuk", "Robot", "Kedi", "Köpek", "Yaşlı", "Öğretmen"}},
        {"Mekân arka planı", {"Şehir", "Orman", "Okul", "Uzay", "Ev içi", "Deniz", "Çöl", "Kale"}},
        {"Efektler", {"BUM!", "POW!", "Hız çizgileri", "Parlama", "Duman", "Patlama", "Yağmur", "Kar"}},
        {"Cetvel", {"Düz", "Daire", "Elips", "Perspektif (1 nokta)", "Perspektif (2 nokta)", "İzometrik"}},
        {"Kılavuz çizgileri", {"Izgara", "Üçte bir", "Altın oran", "Köşegen", "Merkez", "Simetri ekseni"}},
        {"3B şekil ekle", {"Küp", "Küre", "Silindir", "Koni", "Torus", "Piramit", "Demlik", "Fincan"}},
        {"Diyagram ekle", {"Akış şeması", "Zihin haritası", "Zaman çizelgesi", "Venn", "Döngü", "Hiyerarşi"}},
        {"Doku", {"Kâğıt", "Tuval", "Gren", "Kum", "Kumaş", "Ahşap"}},
        {"Boya", {"Pastel boya", "Keçeli kalem", "Sulu boya", "Parmak boya", "Simli kalem", "Sprey"}},
    };
    return m.value(title, {"Seçenek 1", "Seçenek 2", "Seçenek 3", "Seçenek 4", "Seçenek 5", "Seçenek 6", "Seçenek 7", "Seçenek 8"});
}

// ---------------------------------------------------------------- küçük bileşenler

/** Araç düğmesi: 38 px yuvarlak simge, altında kısa ad. */
class ToolTile : public QAbstractButton {
public:
    ToolTile(const QString &icon, const QString &text, ToolType type) : m_icon(icon), m_type(type) {
        setText(text);
        setCursor(Qt::PointingHandCursor);
        setAttribute(Qt::WA_Hover);
        setToolTip(type == ToolType::Window ? text + " · pencere açar" : type == ToolType::Sheet ? text + " · seçim paneli açar" : text);
        setSizePolicy(QSizePolicy::Fixed, QSizePolicy::Fixed);
    }
    QSize sizeHint() const override { return {qMax(46, QFontMetrics(Theme::font(11)).horizontalAdvance(text()) + 10), 58}; }
protected:
    void paintEvent(QPaintEvent *) override {
        QPainter p(this);
        p.setRenderHint(QPainter::Antialiasing);
        const bool sel = isCheckable() && isChecked();
        const QRectF c((width() - 38) / 2.0, 1.5, 37, 37);
        p.setPen(QPen(sel ? Theme::accent : Theme::outline(), sel ? 2 : 1));
        p.setBrush(underMouse() ? Theme::withAlpha(Theme::content, 0.06) : Qt::transparent);
        p.drawEllipse(c);
        const QColor fg = sel ? Theme::accent : Theme::content;
        p.drawPixmap(QPointF(c.center().x() - 10, c.center().y() - 10), Icons::pixmap(m_icon, fg, 20));
        if (m_type == ToolType::Window || m_type == ToolType::Sheet) {  // küçük işaret: pencere / alt panel
            p.setPen(Qt::NoPen);
            p.setBrush(Theme::background);
            p.drawEllipse(QPointF(c.right() - 3, c.bottom() - 3), 7, 7);
            p.drawPixmap(QPointF(c.right() - 9, c.bottom() - 9), Icons::pixmap(m_type == ToolType::Window ? "open_in_new" : "expand_less", Theme::contentMuted, 12));
        }
        p.setPen(sel ? Theme::accent : Theme::contentMuted);
        p.setFont(Theme::font(11, sel ? QFont::DemiBold : QFont::Normal));
        p.drawText(QRect(0, 41, width(), 16), Qt::AlignCenter, text());
    }
    void enterEvent(QEnterEvent *) override { update(); }
    void leaveEvent(QEvent *) override { update(); }
private:
    QString m_icon;
    ToolType m_type;
};

/** Mod seçici öğesi. */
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
            Neu::paintSurface(p, c, qMin(c.width(), c.height()) / 2, s);
            p.drawPixmap(QPointF(c.center().x() - 10, c.top() + 8), Icons::pixmap(m_icon, Theme::accent, 20));
            p.setPen(Theme::accent);
            p.setFont(Theme::font(11, QFont::DemiBold));
            p.drawText(QRectF(c.left() - 6, c.top() + 29, c.width() + 12, 14), Qt::AlignCenter, text());
        } else {
            if (underMouse()) { p.setPen(Qt::NoPen); p.setBrush(Theme::withAlpha(Theme::content, 0.06)); p.drawEllipse(c); }
            p.drawPixmap(QPointF(c.center().x() - 10, c.center().y() - 10), Icons::pixmap(m_icon, Theme::contentMuted, 20));
        }
    }
    void enterEvent(QEnterEvent *) override { update(); }
    void leaveEvent(QEvent *) override { update(); }
private:
    QString m_icon;
};

/** Ray öğesi: simge + ad. */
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
        p.drawText(QRect(0, 30, width(), 16), Qt::AlignCenter, QFontMetrics(p.font()).elidedText(text(), Qt::ElideRight, width() - 4));
    }
    void enterEvent(QEnterEvent *) override { update(); }
    void leaveEvent(QEvent *) override { update(); }
private:
    QString m_icon;
};

/** Küçük hap etiketi. */
class InfoPill : public QWidget {
public:
    InfoPill(const QString &icon, const QString &text, int px = 13, const QColor &dot = QColor(), const QString &tail = {})
        : m_icon(icon), m_text(I18n::tr(text)), m_px(px), m_dot(dot), m_tail(tail) { fit(); setFixedHeight(34); }
    void setText(const QString &t) { m_text = I18n::tr(t); fit(); update(); }
protected:
    void fit() {
        int w = 14 + (m_icon.isEmpty() ? 0 : 24) + QFontMetrics(Theme::font(m_px, QFont::Medium)).horizontalAdvance(m_text) + 16;
        if (m_dot.isValid()) w += 22 + QFontMetrics(Theme::font(11)).horizontalAdvance(m_tail);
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

/** Çocuk modunun renkli araç kutucukları. */
class KidsTile : public QAbstractButton {
public:
    KidsTile(const QString &icon, const QString &text, QColor bg) : m_icon(icon), m_bg(bg) {
        setText(text);
        setCursor(Qt::PointingHandCursor);
        setFixedSize(70, 66);
    }
protected:
    void paintEvent(QPaintEvent *) override {
        QPainter p(this);
        p.setRenderHint(QPainter::Antialiasing);
        const QRectF r = QRectF(rect()).adjusted(2, 2, -2, -2);
        p.setPen(isChecked() ? QPen(Theme::gradientDeep, 3) : QPen(Qt::white, 2));
        p.setBrush(m_bg);
        p.drawRoundedRect(r, 14, 14);
        p.drawPixmap(QPointF(r.center().x() - 13, r.top() + 8), Icons::pixmap(m_icon, Theme::gradientDeep, 26));
        p.setPen(Theme::gradientDeep);
        p.setFont(Theme::font(12, QFont::Bold));
        p.drawText(QRectF(r.left(), r.top() + 38, r.width(), 20), Qt::AlignCenter, text());
    }
private:
    QString m_icon;
    QColor m_bg;
};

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

QWidget *scrollWrap(QWidget *w) {
    auto *sa = new QScrollArea;
    sa->setWidget(w);
    sa->setWidgetResizable(true);
    sa->setFrameShape(QFrame::NoFrame);
    sa->setHorizontalScrollBarPolicy(Qt::ScrollBarAlwaysOff);
    sa->setStyleSheet("QScrollArea{background:transparent;} QScrollArea>QWidget>QWidget{background:transparent;}");
    return sa;
}

QWidget *panelBody(int tab, CanvasKind kind, bool is3d, CanvasView *view, QWidget *dlgParent) {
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
        QObject::connect(brush, &NeuSurface::clicked, brush, [dlgParent] { showPlaceholder(dlgParent, "brush", "Fırça kitaplığı"); });
        v->addWidget(brush);
        v->addWidget(sliderBlock("Fırça Boyutu", "6 px", {}, 6, [view](int x) { if (view) view->penWidth = x; }));
        v->addWidget(sliderBlock("Opaklık", "%100", {}, 100));
        v->addWidget(sliderBlock("Akışkanlık", "%100", "Her geçişte bırakılan boya; düşükte üst üste geçtikçe koyulaşır", 100));
        v->addWidget(sliderBlock("Çizim Gücü", "%100", "Bastırma kuvveti: iz kalınlığı, koyuluğu ve dokunun doluluğu", 100));
        v->addWidget(sliderBlock("Yumuşatma", "%30", "Titrek çizgileri düzeltir", 30));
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
            QObject::connect(b, &QPushButton::clicked, b, [view, c] { if (view) view->ink = c; });
            grid->addWidget(b, i / 6, i % 6);
        }
        v->addLayout(grid);
        auto *more = new NeuButton("Renk seçici…", "palette", NeuButton::Chip);
        QObject::connect(more, &QAbstractButton::clicked, more, [dlgParent] { showPlaceholder(dlgParent, "palette", "Renk seçici"); });
        v->addWidget(more, 0, Qt::AlignLeft);
    } else if (tab == 1) {  // Katmanlar
        auto *hint = label("Yeni elemanlar etkin katmana eklenir. Gizli katman çizilmez; kilitli katmandakiler seçilemez ve silinmez.", 12,
                           QFont::Normal, Theme::contentMuted);
        hint->setWordWrap(true);
        v->addWidget(hint);
        if (!is3d) v->addWidget(settingRow("Animasyon yardımcısı", "Her katman bir kare olur; önceki ve sonraki kareler soluk görünür.", new NeuSwitch(false)));
        auto *btns = new QHBoxLayout;
        btns->addWidget(new NeuButton("Yeni katman", "add", NeuButton::Chip));
        btns->addWidget(new NeuButton("Grup", "create_new_folder", NeuButton::Chip));
        btns->addStretch();
        v->addLayout(btns);
        const QStringList layers = is3d ? QStringList{"Gövde", "Tekerlekler", "Kılavuz düzlemi"} : QStringList{"Çizim", "Şekiller", "Arka plan"};
        for (int i = 0; i < layers.size(); ++i) {
            auto *card = new NeuSurface(nullptr, 20);
            card->setInset(i == 0);
            auto *cv = new QVBoxLayout(card);
            cv->setContentsMargins(10, 8, 6, 8);
            cv->setSpacing(4);
            auto *top = new QHBoxLayout;
            top->setSpacing(2);
            auto *tc = new QVBoxLayout;
            tc->setSpacing(0);
            tc->addWidget(label(layers[i], 14, QFont::Medium, i == 0 ? Theme::accent : Theme::content));
            tc->addWidget(label(i == 0 ? "3 eleman · etkin" : i == 2 ? "kilitli" : "2 eleman", 11, QFont::Normal, Theme::contentMuted));
            top->addLayout(tc, 1);
            for (QString ic : {"visibility", i == 2 ? "lock" : "lock_open", "more_vert"}) top->addWidget(new NeuIconButton(ic, ic, nullptr, 30));
            cv->addLayout(top);
            if (i == 0) {
                cv->addWidget(sliderBlock("Opaklık", "%100", {}, 100));
                auto *opts = new QHBoxLayout;
                opts->setSpacing(6);
                for (QString b : {"Karışım: Normal", "Alfa kilidi", "Maske"}) opts->addWidget(new NeuButton(b, {}, NeuButton::Chip));
                opts->addStretch();
                cv->addLayout(opts);
            }
            v->addWidget(card);
        }
    } else {  // Elemanlar / Nesneler
        auto *hint = label(is3d ? "Sahnedeki nesneler. Seçmek için tıkla." : "Tuvaldeki elemanlar. Seçmek için tıkla; sürükleyerek sırayı değiştir.", 12,
                           QFont::Normal, Theme::contentMuted);
        hint->setWordWrap(true);
        v->addWidget(hint);
        const QList<QPair<QString, QString>> items = is3d
            ? QList<QPair<QString, QString>>{{"crop_free", "Ön düzlem"}, {"gesture", "Çizgiler (24)"}, {"circle", "Tekerlek 1"}, {"circle", "Tekerlek 2"},
                                              {"check_box_outline_blank", "Küp"}}
            : kind == CanvasKind::Comic
            ? QList<QPair<QString, QString>>{{"crop_free", "Panel 1"}, {"crop_free", "Panel 2"}, {"chat_bubble", "Konuşma balonu"},
                                              {"bolt", "Efekt yazısı"}, {"gesture", "Çizgi (3)"}}
            : kind == CanvasKind::Notes
            ? QList<QPair<QString, QString>>{{"title", "Başlık"}, {"functions", "Formül"}, {"schema", "Diyagram"}, {"text_fields", "Yazı (3)"},
                                              {"gesture", "Çizgi (3)"}}
            : QList<QPair<QString, QString>>{{"gesture", "Çizgi"}, {"gesture", "Çizgi"}, {"shapes", "Şekil: Güneş"}, {"text_fields", "Yazı"},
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
    return scrollWrap(w);
}

QFrame *vsep() {
    auto *l = new QFrame;
    l->setFixedSize(1, 40);
    l->setStyleSheet(QString("background:%1;").arg(Theme::outline().name(QColor::HexArgb)));
    return l;
}

/** Çalışma alanı: tuval + taşınabilir panellerin varsayılan yerleşimi. */
class Workspace : public QWidget {
public:
    QWidget *view = nullptr;
    FloatPanel *tools = nullptr, *rail = nullptr, *panel = nullptr, *modes = nullptr, *pages = nullptr, *sheet = nullptr;
    QWidget *zoom = nullptr, *brush = nullptr, *hint = nullptr, *mascot = nullptr;
    std::function<void()> onLayout;
    CanvasView *canvas = nullptr;
    void place() {
        const int W = width(), H = height();
        const int gap = 10;
        const int toolsH = tools ? tools->sizeHint().height() : 0;
        const int top = 8 + toolsH + gap;                 // araç satırının altı
        const int bottom = pages ? 8 + 48 + gap : 8;      // sayfa şeridinin üstü (alttan)
        if (view) view->setGeometry(0, 0, W, H);
        if (tools) tools->placeDefault(QRect(12, 8, W - 24, toolsH));
        // sol sütun: mod seçici
        const int leftW = modes ? 66 : 0;
        const int leftEdge = 12 + (modes ? leftW + gap : 0);
        if (modes) {
            const int mh = qMin(modes->sizeHint().height(), H - top - bottom);
            modes->placeDefault(QRect(12, top + qMax(0, (H - top - bottom - mh) / 2), leftW, mh));
        }
        // sağ sütun: ray ve solunda panel
        const int railW = 86;
        const int railX = W - 12 - railW;
        if (rail) {
            const int rh = qMin(rail->sizeHint().height(), H - top - bottom);
            rail->placeDefault(QRect(railX, top + qMax(0, (H - top - bottom - rh) / 2), railW, rh));
        }
        const int panelW = 340;
        const int panelX = railX - gap - panelW;
        if (panel) panel->placeDefault(QRect(panelX, top, panelW, H - top - bottom));
        const int rightEdge = (panel ? panelX : railX) - gap;   // ortadaki serbest alanın sağı
        // alt: sayfa şeridi (sol sütundan sağ sütuna kadar)
        if (pages) pages->placeDefault(QRect(leftEdge, H - 8 - 48, (rail ? railX - gap : W - 12) - leftEdge, 48));
        // yakınlaştırma: serbest alanın sağ altı
        int freeBottom = H - bottom;
        if (zoom) {
            zoom->move(rightEdge - zoom->width(), freeBottom - zoom->height());
            freeBottom -= zoom->height() + gap;
        }
        // seçim paneli: serbest alanın altında, yakınlaştırmanın üstünde
        if (sheet) {
            const int sw = qMin(980, rightEdge - leftEdge);
            sheet->placeDefault(QRect(leftEdge + (rightEdge - leftEdge - sw) / 2, freeBottom - 216, sw, 216));
            freeBottom -= 216 + gap;
        }
        if (hint) hint->move(leftEdge + (rightEdge - leftEdge - hint->width()) / 2, freeBottom - hint->height());
        if (brush) brush->move(leftEdge, top);
        if (mascot) mascot->move(rightEdge - mascot->width(), freeBottom - mascot->height() - (zoom ? 0 : 0));
        if (canvas) canvas->reserve = QMargins(leftEdge + 8, top + (brush ? 44 : 8), W - rightEdge + 8, H - freeBottom + 8);
        if (canvas) canvas->update();
        for (QWidget *w : QList<QWidget *>{zoom, brush, hint, pages, rail, panel, modes, sheet, tools, mascot})
            if (w) w->raise();
    }
protected:
    void resizeEvent(QResizeEvent *) override { place(); }
    void showEvent(QShowEvent *) override { place(); }
};

/** Panelin yerini oturum boyunca hatırlar. */
void remember(FloatPanel *p, const QString &key) {
    p->setObjectName(key);
    if (g_panelPos.contains(key)) p->restore(g_panelPos.value(key));
    QObject::connect(p, &FloatPanel::dragged, p, [p, key] {
        if (p->moved()) g_panelPos.insert(key, p->pos());
        else g_panelPos.remove(key);
        if (auto *ws = dynamic_cast<Workspace *>(p->parentWidget())) ws->place();
    });
}

}  // namespace

// ================================================================== EditorPage

EditorPage::EditorPage(MainWindow *w) : m_win(w) {
    auto *l = new QVBoxLayout(this);
    l->setContentsMargins(0, 0, 0, 0);
}

void EditorPage::open(CanvasKind kind, const QString &name, DemoArt::Kind art, const QString &size) {
    m_3d = false;
    m_kind = kind;
    m_name = name;
    m_art = art;
    m_size = size;
    m_mode = 1;
    m_panel = -1;
    m_sheetTitle.clear();
    buildToolbar();
    rebuild();
}

void EditorPage::open3D(const QString &name, bool sample) {
    m_3d = true;
    m_sample3d = sample;
    m_kind = CanvasKind::Art;
    m_name = name;
    m_size = "3B Çizim";
    m_mode = 0;
    m_panel = -1;
    m_sheetTitle.clear();
    buildToolbar();
    rebuild();
}

void EditorPage::showPanel(int tab) { m_panel = tab; rebuild(); }
void EditorPage::setMode(int mode) {
    m_mode = mode;
    m_sheetTitle.clear();
    buildToolbar();
    m_win->setTitleContent(m_toolbar);
    rebuild();
}
void EditorPage::openSheet(const QString &icon, const QString &title) { m_sheetIcon = icon; m_sheetTitle = title; rebuild(); }
void EditorPage::closeSheet() { m_sheetTitle.clear(); rebuild(); }

QWidget *EditorPage::toolbarTile(const QString &text) const {
    if (!m_toolbar) return nullptr;
    for (TopTile *t : m_toolbar->findChildren<TopTile *>()) if (t->text() == text) return t;
    return nullptr;
}

void EditorPage::toolClicked(const QString &icon, const QString &text) {
    const Tool t = tool(icon, text);
    switch (t.type) {
    case ToolType::Window:
        showPlaceholder(m_win, icon, text);
        break;
    case ToolType::Sheet:
        if (m_sheetTitle == text) closeSheet();
        else openSheet(icon, text);
        break;
    case ToolType::Action:
        if (text != "Geri al" && text != "Yinele" && text != "İleri al") m_win->toast(text + " · prototipte seçili eleman yok");
        break;
    case ToolType::Select:
        break;
    }
}

void EditorPage::buildToolbar() {
    if (m_toolbar) { m_toolbar->hide(); m_toolbar->deleteLater(); }
    m_toolbar = new QWidget;
    auto *h = new QHBoxLayout(m_toolbar);
    h->setContentsMargins(0, 0, 0, 0);
    h->setSpacing(2);
    MainWindow *win = m_win;
    auto ph = [win](const QString &icon, const QString &title, const QString &desc = {}, const QStringList &items = {}) {
        return [=] { showPlaceholder(win, icon, title, desc, items); };
    };
    auto toast = [win](const QString &t) { return [=] { win->toast(t); }; };
    const bool multiPage = !m_3d && (m_kind == CanvasKind::Notes || m_kind == CanvasKind::Comic);
    const bool kids = !m_3d && m_kind == CanvasKind::Kids;

    auto *back = new NeuIconButton("arrow_back", "Geri (Esc)");
    connect(back, &QAbstractButton::clicked, win, [win] { win->backToMain(); });
    h->addWidget(back, 0, Qt::AlignVCenter);
    h->addSpacing(14);
    const KindInfo info = kindInfo(m_kind);
    h->addWidget(tintedCircle(m_3d ? "view_in_ar" : info.icon, m_3d ? QColor(0x10, 0xB9, 0x81) : info.tint, 40, 22), 0, Qt::AlignVCenter);
    h->addSpacing(12);
    auto *nameBox = new QWidget;
    nameBox->setAttribute(Qt::WA_TransparentForMouseEvents);
    auto *tc = new QVBoxLayout(nameBox);
    tc->setContentsMargins(0, 0, 0, 0);
    tc->setSpacing(2);
    tc->addStretch();
    auto *nameL = label(m_name, 15, QFont::DemiBold, Theme::content);
    nameL->setMaximumWidth(200);
    tc->addWidget(nameL);
    tc->addWidget(label(m_3d ? "3B Çizim · Ön düzlem" : info.name + " · " + m_size, 11, QFont::Normal, Theme::contentMuted));
    tc->addStretch();
    h->addWidget(nameBox);
    h->addSpacing(28);
    h->addWidget(vsep());
    h->addSpacing(10);

    auto tile = [&](const QString &icon, const QString &text, QMenu *menu) {
        auto *t = new TopTile(icon, text);
        if (menu) t->setMenu(menu);
        h->addWidget(t);
        return t;
    };
    // Yeni
    tile("add_circle", "Yeni", win->newMenu(m_toolbar));
    // Kaydet
    {
        QMenu *m = themedMenu(m_toolbar);
        connect(menuItem(m, "save", "Kaydet", "Ctrl+S"), &QAction::triggered, win, toast("Kaydedildi (prototip)"));
        connect(menuItem(m, "save_as", "Farklı kaydet…", "Ctrl+Shift+S"), &QAction::triggered, win, ph("save_as", "Farklı kaydet"));
        menuToggle(m, "autorenew", "Otomatik kaydet", true);
        m->addSeparator();
        menuSection(m, "Dışa aktar");
        if (m_3d) {
            connect(menuItem(m, "view_in_ar", "GLB olarak kaydet…"), &QAction::triggered, win, ph("view_in_ar", "GLB olarak kaydet"));
            connect(menuItem(m, "image", "Resim olarak kaydet…"), &QAction::triggered, win, ph("image", "Resim olarak kaydet", {}, {"PNG", "JPEG", "WebP"}));
            connect(menuItem(m, "videocam", "Döndürme videosu…"), &QAction::triggered, win, ph("videocam", "Döndürme videosu"));
        } else {
            connect(menuItem(m, "image", "Resmi kaydet…", "Ctrl+E"), &QAction::triggered, win,
                    ph("image", "Resmi kaydet", "Biçim, çözünürlük ve klasör.", {"PNG", "JPEG", "WebP", "SVG", "PSD", "TIFF"}));
            connect(menuItem(m, "picture_as_pdf", "PDF olarak kaydet…"), &QAction::triggered, win, ph("picture_as_pdf", "PDF olarak kaydet"));
            if (m_kind == CanvasKind::Comic) connect(menuItem(m, "auto_stories", "CBZ olarak kaydet…"), &QAction::triggered, win, ph("auto_stories", "CBZ olarak kaydet"));
            if (m_kind == CanvasKind::Notes) connect(menuItem(m, "description", "Belge olarak kaydet (DOCX, DXF)…"), &QAction::triggered, win, ph("description", "Belge olarak kaydet"));
            connect(menuItem(m, "slow_motion_video", "Zaman atlamalı video…"), &QAction::triggered, win, ph("slow_motion_video", "Zaman atlamalı video"));
            connect(menuItem(m, "animation", "Animasyon olarak kaydet (GIF, MP4)…"), &QAction::triggered, win, ph("animation", "Animasyon olarak kaydet"));
        }
        m->addSeparator();
        connect(menuItem(m, "print", "Yazdır…", "Ctrl+P"), &QAction::triggered, win, ph("print", "Yazdır"));
        connect(menuItem(m, "folder_open", "Kaydedilenler klasörünü aç"), &QAction::triggered, win, toast("Dosya Gezgini prototipte açılmaz"));
        tile("download", "Kaydet", m);
    }
    // Düzen
    {
        QMenu *m = themedMenu(m_toolbar);
        menuItem(m, "undo", "Geri al", "Ctrl+Z");
        menuItem(m, "redo", "Yinele", "Ctrl+Y");
        m->addSeparator();
        for (auto [i, t, s] : QList<std::tuple<QString, QString, QString>>{{"content_cut", "Kes", "Ctrl+X"}, {"content_copy", "Kopyala", "Ctrl+C"},
                                                                          {"content_paste", "Yapıştır", "Ctrl+V"}, {"library_add", "Çoğalt", "Ctrl+D"},
                                                                          {"delete", "Sil", "Del"}})
            connect(menuItem(m, i, t, s), &QAction::triggered, win, toast(t + " · prototipte seçili eleman yok"));
        m->addSeparator();
        menuItem(m, "select_all", "Tümünü seç", "Ctrl+A");
        menuItem(m, "deselect", "Seçimi kaldır", "Ctrl+Shift+A");
        menuItem(m, "flip", "Seçimi ters çevir");
        connect(menuItem(m, "history", "Geçmiş…"), &QAction::triggered, win, ph("history", "Geçmiş", "Son 100 adım"));
        tile("edit_note", "Düzen", m);
    }
    // Seçili moda ait menü
    {
        QMenu *m = themedMenu(m_toolbar);
        auto sheetItem = [&](const QString &icon, const QString &text) {
            connect(menuItem(m, icon, text + "…"), &QAction::triggered, this, [this, icon, text] { openSheet(icon, text); });
        };
        auto winItem = [&](const QString &icon, const QString &text) {
            connect(menuItem(m, icon, text + "…"), &QAction::triggered, win, ph(icon, text));
        };
        QString icon = "brush", title = "Fırça";
        const bool simple = !m_3d && (m_kind == CanvasKind::SimpleArt || m_kind == CanvasKind::Notes || kids);
        const int mode = m_3d ? m_mode : simple ? 1 : m_mode;
        if (m_3d && mode == 1) {
            icon = "grid_on"; title = "Düzlem";
            for (QString n : {"Ön düzlem", "Yan düzlem", "Üst düzlem"}) menuItem(m, "crop_free", n);
            m->addSeparator();
            menuItem(m, "add_box", "Yeni düzlem");
            menuItem(m, "rotate_90_degrees_ccw", "Düzlemi döndür");
            menuItem(m, "open_with", "Düzlemi taşı");
            winItem("tune", "Düzlem ayarları");
        } else if (m_3d && mode == 4) {
            icon = "light_mode"; title = "Işık";
            for (QString n : {"Yumuşak", "Çizgi film", "Çizgiler"}) menuToggle(m, {}, n, n == "Yumuşak");
            m->addSeparator();
            sheetItem("light_mode", "Işık");
            winItem("format_color_fill", "Arka plan rengi");
            menuItem(m, "center_focus_strong", "Kamera sıfırla");
            menuToggle(m, {}, "Döner tabla", false);
        } else if ((m_3d && mode == 2) || (!m_3d && mode == 0)) {
            icon = "select"; title = "Seçim";
            menuItem(m, "select", "Dikdörtgen seçim");
            if (!m_3d) { menuItem(m, "gesture", "Serbest seçim"); sheetItem("auto_fix_high", "Sihirli değnek"); }
            m->addSeparator();
            menuItem(m, "select_all", "Tümünü seç", "Ctrl+A");
            menuItem(m, "flip", "Seçimi ters çevir", "Ctrl+I");
            menuItem(m, "deselect", "Seçimi kaldır", "Ctrl+Shift+A");
            if (!m_3d) { menuItem(m, "open_in_full", "Seçimi genişlet / daralt"); menuItem(m, "layers", "Seçimi yeni katmana taşı"); }
            else menuItem(m, "category", "Grupla", "Ctrl+G");
            m->addSeparator();
            if (!m_3d) menuToggle(m, {}, "Seçimde otomatik öneri", false);
        } else if ((m_3d && mode == 3) || (!m_3d && mode == 2) || m_kind == CanvasKind::Notes) {
            icon = "add_circle"; title = "Ekle";
            if (m_3d) {
                for (auto [i, n] : QList<QPair<QString, QString>>{{"check_box_outline_blank", "Küp"}, {"circle", "Küre"}, {"database", "Silindir"},
                                                                    {"change_history", "Koni"}, {"donut_large", "Torus"}, {"filter_hdr", "Piramit"}})
                    menuItem(m, i, n);
                m->addSeparator();
                winItem("image", "Resim");
                winItem("upload_file", "Model içe aktar");
            } else {
                if (m_kind == CanvasKind::Notes) {
                    menuItem(m, "short_text", "Yazı kutusu");
                    winItem("functions", "Formül ekle");
                    sheetItem("schema", "Diyagram ekle");
                    winItem("table", "Tablo ekle");
                    m->addSeparator();
                }
                sheetItem("shapes", "Şekil ekle");
                menuItem(m, "text_fields", "Yazı ekle", "T");
                winItem("add_photo_alternate", "Resim ekle");
                if (m_kind == CanvasKind::Comic) {
                    m->addSeparator();
                    sheetItem("chat_bubble", "Konuşma balonu");
                    sheetItem("accessibility_new", "Karakterler");
                    sheetItem("landscape", "Mekân arka planı");
                    sheetItem("bolt", "Efektler");
                    sheetItem("filter_center_focus", "Odak çizgileri");
                    sheetItem("blur_on", "Ekran tonları");
                    menuItem(m, "crop_free", "Panel ekle");
                }
                if (m_kind != CanvasKind::Notes) {
                    m->addSeparator();
                    sheetItem("grid_view", "Kılavuz çizgileri");
                    sheetItem("view_in_ar", "3B şekil ekle");
                    sheetItem("architecture", "Perspektif çizgileri");
                    winItem("dashboard", "Şablonlar");
                }
            }
        } else if (!m_3d && mode == 3) {
            icon = "transform"; title = "Dönüştür";
            menuItem(m, "rotate_right", "90° sağa döndür");
            menuItem(m, "rotate_left", "90° sola döndür");
            menuItem(m, "flip", "Yatay çevir");
            menuItem(m, "flip", "Dikey çevir");
            menuItem(m, "open_in_full", "Ölçekle");
            menuItem(m, "crop", "Kırp");
            menuItem(m, "filter_center_focus", "Perspektif");
            sheetItem("waves", "Sıvılaştır");
            m->addSeparator();
            winItem("tune", "Renk ayarları");
            winItem("blur_on", "Gelişmiş efektler");
            winItem("auto_fix_high", "Arka plan silme");
        } else {
            // Çiz (2B ve 3B), basit türler
            sheetItem(kids ? "brush" : "edit", kids ? "Boya" : "Fırça Seç");
            winItem("palette", "Renk");
            menuItem(m, "add", "Fırçayı büyüt", "]");
            menuItem(m, "remove", "Fırçayı küçült", "[");
            m->addSeparator();
            if (!kids) {
                menuToggle(m, {}, "Simetri", false);
                menuToggle(m, {}, "Sabitleme (titreme düzeltme)", true);
                menuToggle(m, {}, "Basınca duyarlı", true);
                m->addSeparator();
                connect(menuItem(m, "tune", "Fırça ayarları"), &QAction::triggered, this, [this] { showPanel(2); });
                if (!m_3d) winItem("upload_file", "Fırça içe aktar");
            } else {
                sheetItem("shapes", "Şekiller");
                winItem("emoji_events", "Görev");
            }
        }
        tile(icon, title, m);
    }
    // Tuval / Sahne
    {
        QMenu *m = themedMenu(m_toolbar);
        if (m_3d) {
            connect(menuItem(m, "tune", "Sahne ayarları…"), &QAction::triggered, win, ph("tune", "Sahne ayarları"));
            connect(menuItem(m, "crop_free", "Düzlem ayarları…"), &QAction::triggered, win, ph("crop_free", "Düzlem ayarları"));
            connect(menuItem(m, "light_mode", "Işık…"), &QAction::triggered, win, ph("light_mode", "Işık"));
            connect(menuItem(m, "format_color_fill", "Arka plan…"), &QAction::triggered, win, ph("format_color_fill", "Arka plan"));
            connect(menuItem(m, "upload_file", "Model içe aktar…"), &QAction::triggered, win, ph("upload_file", "Model içe aktar", "GLB, OBJ ya da STL"));
        } else {
            connect(menuItem(m, "tune", "Tuval ayarları…"), &QAction::triggered, win, ph("tune", "Tuval ayarları", "Ad, tür, arka plan rengi, kâğıt ve yapay zekâ"));
            connect(menuItem(m, "aspect_ratio", "Tuval boyutu…"), &QAction::triggered, win, ph("aspect_ratio", "Tuval boyutu"));
            connect(menuItem(m, "image", "Arka plan ve kâğıt…"), &QAction::triggered, win,
                    ph("image", "Arka plan ve kâğıt", {}, {"Düz", "Çizgili", "Kareli", "Noktalı", "İzometrik", "Nota"}));
            if (multiPage) connect(menuItem(m, "auto_stories", "Sayfa ayarları…"), &QAction::triggered, win, ph("auto_stories", "Sayfa ayarları"));
            menuItem(m, "rotate_90_degrees_ccw", "Tuvali döndür");
            menuItem(m, "flip", "Tuvali yatay çevir");
            m->addSeparator();
            if (m_kind == CanvasKind::Notes) connect(menuItem(m, "layers_clear", "Eski kılavuz çizgilerini kaldır"), &QAction::triggered, win, toast("Kılavuz çizgileri kaldırıldı (prototip)"));
            if (!kids) connect(menuItem(m, "swap_horiz", "Not / çizgi romana aktar…"), &QAction::triggered, win, ph("swap_horiz", "Not / çizgi romana aktar"));
            connect(menuItem(m, "photo_library", "Resim içe aktar…"), &QAction::triggered, win, ph("photo_library", "Resim içe aktar"));
        }
        tile(m_3d ? "view_in_ar" : "crop_portrait", m_3d ? "Sahne" : "Tuval", m);
    }
    // Sayfa
    if (multiPage) {
        QMenu *m = themedMenu(m_toolbar);
        menuItem(m, "note_add", "Sayfa ekle", "Ctrl+Shift+N");
        menuItem(m, "file_copy", "Sayfayı çoğalt");
        menuItem(m, "delete", "Sayfayı sil");
        connect(menuItem(m, "reorder", "Sayfa sırası…"), &QAction::triggered, win, ph("reorder", "Sayfa sırası"));
        if (m_kind == CanvasKind::Comic) menuItem(m, "menu_book", "Kapak ekle");
        connect(menuItem(m, "auto_stories", "Sayfa ayarları…"), &QAction::triggered, win, ph("auto_stories", "Sayfa ayarları"));
        tile("auto_stories", "Sayfa", m);
    }
    // Görünüm
    {
        QMenu *m = themedMenu(m_toolbar);
        menuItem(m, "zoom_in", "Yakınlaştır", "Ctrl++");
        menuItem(m, "zoom_out", "Uzaklaştır", "Ctrl+-");
        menuItem(m, "fit_screen", "Ekrana sığdır", "Ctrl+0");
        menuItem(m, "crop_free", "Gerçek boyut (%100)", "Ctrl+1");
        m->addSeparator();
        menuToggle(m, "grid_on", "Izgara", false);
        menuToggle(m, "straighten", "Cetveller", false);
        if (!m_3d && !kids && m_kind != CanvasKind::Notes) connect(menuItem(m, "grid_view", "Kompozisyon ve bakış…"), &QAction::triggered, win, ph("grid_view", "Kompozisyon ve bakış"));
        menuToggle(m, "school", "Eğitim modu", false);
        m->addSeparator();
        connect(menuItem(m, "restart_alt", "Panelleri yerine koy"), &QAction::triggered, this, [this] { g_panelPos.clear(); rebuild(); });
        menuToggle(m, "view_sidebar", "Araç adlarını göster", true);
        menuItem(m, "fullscreen", "Tam ekran", "F11");
        tile("visibility", "Görünüm", m);
    }
    // Yapay zekâ
    if (!kids) {
        QMenu *m = themedMenu(m_toolbar);
        menuToggle(m, "auto_awesome", "Yapay zekâ (bu tuval)", true);
        m->addSeparator();
        menuToggle(m, "draw", "Çizim önerileri", true);
        menuToggle(m, "shapes", "Şekil önerisi", true);
        menuToggle(m, "text_fields", "Yazı önerisi", true);
        menuToggle(m, "show_chart", "Çizgi önerisi", true);
        menuToggle(m, "select", "Seçimde otomatik öneri", false);
        m->addSeparator();
        connect(menuItem(m, "view_in_ar", "3B çiz…"), &QAction::triggered, win, ph("view_in_ar", "3B çiz", "Seçili çizimden 3B şekil öner"));
        connect(menuItem(m, "auto_fix_high", "Tümünü düzelt"), &QAction::triggered, win, toast("Öneri yok (prototip)"));
        tile("auto_awesome", "Yapay zekâ", m);
    }
    // Yayınla
    {
        QMenu *m = themedMenu(m_toolbar);
        menuSection(m, "Yerel ağ");
        connect(menuItem(m, "cast", "Canlı tuval yayını…"), &QAction::triggered, win, ph("cast", "Canlı tuval yayını", "Tuvali yerel ağdaki telefon ya da tablete yansıt."));
        connect(menuItem(m, "devices", "Mobil cihaza gönder…"), &QAction::triggered, win, ph("devices", "Mobil cihaza gönder"));
        m->addSeparator();
        connect(menuItem(m, "share", "Tuval paylaş…"), &QAction::triggered, win, ph("share", "Tuval paylaş", {}, {"Resim", "PDF", "DrawGuidance dosyası", "Bağlantı"}));
        connect(menuItem(m, "content_copy", "Resmi panoya kopyala"), &QAction::triggered, win, toast("Panoya kopyalandı (prototip)"));
        tile("cast", "Yayınla", m);
    }
    if (m_3d) {
        auto *vid = tile("videocam", "Video al", nullptr);
        connect(vid, &QAbstractButton::clicked, win, ph("videocam", "Video al", "Döner tabla videosu: süre, çözünürlük ve arka plan.", {"5 sn", "10 sn", "20 sn", "720p", "1080p", "4K"}));
    }
    tile("settings", "Ayarlar", win->settingsMenu(m_toolbar, true));
    h->addStretch();
    h->addWidget(vsep());
}

void EditorPage::rebuild() {
    if (m_body) { m_body->hide(); m_body->deleteLater(); }
    m_body = new QWidget(this);
    layout()->addWidget(m_body);
    const bool kids = !m_3d && m_kind == CanvasKind::Kids;
    const bool hasModes = m_3d || m_kind == CanvasKind::Art || m_kind == CanvasKind::Comic;
    const bool multiPage = !m_3d && (m_kind == CanvasKind::Notes || m_kind == CanvasKind::Comic);
    auto *root = new QVBoxLayout(m_body);
    root->setContentsMargins(0, 0, 0, 0);
    auto *ws = new Workspace;
    root->addWidget(ws);
    m_workspace = ws;

    CanvasView *view = nullptr;
    if (m_3d) {
        ws->view = createView3D(m_sample3d);
        ws->view->setParent(ws);
    } else {
        view = new CanvasView(m_art, parseSize(m_size));
        view->setParent(ws);
        ws->view = view;
        ws->canvas = view;
    }

    // --- üst araç satırı (modun alt menüsü), taşınabilir
    {
        auto *p = new FloatPanel(ws, 24);
        auto *h = new QHBoxLayout(p);
        h->setContentsMargins(8, 6, 10, 6);
        h->setSpacing(4);
        auto *grip = gripLabel();
        p->addHandle(grip);
        h->addWidget(grip);
        if (kids) {
            auto *g = new QButtonGroup(p);
            const QList<std::tuple<QString, QString, QColor>> tiles = {
                {"undo", "Geri al", QColor(0xFE, 0xE7, 0xB0)}, {"redo", "İleri al", QColor(0xFE, 0xE7, 0xB0)},
                {"edit", "Kalem", QColor(0x93, 0xC5, 0xFD)}, {"ink_eraser", "Silgi", QColor(0xF9, 0xA8, 0xD4)},
                {"brush", "Boya", QColor(0xFD, 0xBA, 0x74)}, {"format_color_fill", "Kova", QColor(0xFD, 0xE0, 0x47)},
                {"shapes", "Şekiller", QColor(0x7D, 0xD3, 0xFC)}, {"palette", "Renk", QColor(0xC4, 0xB5, 0xFD)},
                {"emoji_events", "Görev", QColor(0xFC, 0xD3, 0x4D)}};
            for (const auto &[ic, tx, bg] : tiles) {
                auto *t = new KidsTile(ic, tx, bg);
                if (!actionTools().contains(tx)) { t->setCheckable(true); g->addButton(t); }
                if (tx == "Kalem") t->setChecked(true);
                if (tx == "Geri al" && view) connect(t, &QAbstractButton::clicked, view, [view] { view->undo(); });
                if (tx == "İleri al" && view) connect(t, &QAbstractButton::clicked, view, [view] { view->redo(); });
                const QString icc = ic, txx = tx;
                connect(t, &QAbstractButton::clicked, this, [this, icc, txx] { toolClicked(icc, txx); });
                h->addWidget(t);
            }
            h->addStretch();
            if (view) view->penWidth = 14;
        } else {
            auto *row = new QHBoxLayout;
            row->setSpacing(4);
            auto *g = new QButtonGroup(p);
            bool first = true;
            for (const Tool &t : toolsFor(m_kind, m_3d, m_mode)) {
                auto *b = new ToolTile(t.icon, t.text, t.type);
                if (t.text == "Geri al" && view) connect(b, &QAbstractButton::clicked, view, [view] { view->undo(); });
                else if (t.text == "Yinele" && view) connect(b, &QAbstractButton::clicked, view, [view] { view->redo(); });
                if (t.type == ToolType::Select || t.type == ToolType::Sheet) {
                    b->setCheckable(true);
                    g->addButton(b);
                    if (first && t.type == ToolType::Select && m_sheetTitle.isEmpty()) { b->setChecked(true); first = false; }
                }
                if (t.type == ToolType::Sheet && t.text == m_sheetTitle) b->setChecked(true);
                const QString ic = t.icon, tx = t.text;
                connect(b, &QAbstractButton::clicked, this, [this, ic, tx] { toolClicked(ic, tx); });
                row->addWidget(b);
            }
            row->addStretch();
            h->addWidget(hScroll(row), 1);
        }
        remember(p, "tools");
        ws->tools = p;
    }

    // --- sol: Elemanlar / Katmanlar / Özellikler rayı
    {
        auto *p = new FloatPanel(ws, 36);
        auto *v = new QVBoxLayout(p);
        v->setContentsMargins(7, 6, 7, 10);
        v->setSpacing(4);
        auto *grip = gripLabel(true);
        p->addHandle(grip);
        v->addWidget(grip, 0, Qt::AlignHCenter);
        const QStringList names = m_3d ? QStringList{"Nesneler", "Katmanlar", "Özellikler"} : QStringList{"Elemanlar", "Katmanlar", "Özellikler"};
        const QStringList icons = {m_3d ? "category" : "widgets", "layers", "tune"};
        for (int i = 0; i < 3; ++i) {
            auto *b = new RailTile(icons[i], names[i]);
            b->setChecked(i == m_panel);
            v->addWidget(b, 0, Qt::AlignHCenter);
            connect(b, &QAbstractButton::clicked, this, [this, i] { showPanel(m_panel == i ? -1 : i); });
        }
        remember(p, "rail");
        ws->rail = p;
    }
    if (m_panel >= 0) {
        auto *p = new FloatPanel(ws, 22);
        auto *pv = new QVBoxLayout(p);
        pv->setContentsMargins(0, 10, 0, 4);
        pv->setSpacing(6);
        auto *head = new QWidget;
        auto *ph = new QHBoxLayout(head);
        ph->setContentsMargins(10, 0, 12, 0);
        ph->addWidget(gripLabel());
        const QStringList titles = m_3d ? QStringList{"Nesneler", "Katmanlar", "Özellikler"} : QStringList{"Elemanlar", "Katmanlar", "Özellikler"};
        ph->addWidget(label(titles[m_panel], 16, QFont::Medium, Theme::content), 1);
        auto *close = new NeuIconButton("close", "Kapat", nullptr, 36);
        connect(close, &QAbstractButton::clicked, this, [this] { showPanel(-1); });
        ph->addWidget(close);
        p->addHandle(head);
        pv->addWidget(head);
        pv->addWidget(panelBody(m_panel, m_kind, m_3d, view, m_win), 1);
        remember(p, "panel");
        ws->panel = p;
    }

    // --- sağ: mod seçici
    if (hasModes) {
        auto *p = new FloatPanel(ws, 32);
        auto *v = new QVBoxLayout(p);
        v->setContentsMargins(6, 6, 6, 8);
        v->setSpacing(4);
        auto *grip = gripLabel(true);
        p->addHandle(grip);
        v->addWidget(grip, 0, Qt::AlignHCenter);
        auto *mg = new QButtonGroup(p);
        const QStringList names = m_3d ? QStringList{"Çiz", "Düzlem", "Seç", "Ekle", "Görünüm"} : QStringList{"Seç", "Çiz", "Ekle", "Düzenle"};
        const QStringList icons = m_3d ? QStringList{"edit", "grid_on", "open_with", "add_box", "light_mode"}
                                       : QStringList{"select", "draw", "add_circle", "edit"};
        for (int i = 0; i < names.size(); ++i) {
            auto *b = new ModeButton(icons[i], names[i]);
            b->setChecked(i == m_mode);
            b->setFixedSize(54, i == m_mode ? 54 : 42);
            mg->addButton(b, i);
            v->addWidget(b, 0, Qt::AlignHCenter);
            connect(b, &QAbstractButton::clicked, this, [this, i] { if (m_mode != i) setMode(i); });
        }
        remember(p, m_3d ? "modes3d" : "modes");
        ws->modes = p;
    }

    // --- alt: sayfa şeridi
    if (multiPage) {
        auto *p = new FloatPanel(ws, 24);
        auto *h = new QHBoxLayout(p);
        h->setContentsMargins(8, 6, 10, 6);
        h->setSpacing(8);
        auto *grip = gripLabel();
        p->addHandle(grip);
        h->addWidget(grip);
        const int pages = m_kind == CanvasKind::Comic ? 4 : 3;
        h->addWidget(label(QString("1 / %1").arg(pages), 12, QFont::Normal, Theme::contentMuted));
        auto *g = new QButtonGroup(p);
        for (int i = 1; i <= pages; ++i) {
            auto *b = new NeuButton(QString::number(i), {}, NeuButton::Chip);
            b->setCheckable(true);
            b->setChecked(i == 1);
            b->setHeightHint(32);
            g->addButton(b);
            h->addWidget(b);
        }
        h->addStretch();
        auto *order = new NeuIconButton("reorder", "Sayfa sırası", nullptr, 34);
        connect(order, &QAbstractButton::clicked, m_win, [this] { showPlaceholder(m_win, "reorder", "Sayfa sırası"); });
        h->addWidget(order);
        auto *add = new NeuIconButton("add", "Sayfa ekle", nullptr, 34);
        add->setTint(Theme::accent);
        h->addWidget(add);
        remember(p, "pages");
        ws->pages = p;
    }

    // --- alt: seçim paneli (yer tutucu)
    if (!m_sheetTitle.isEmpty()) {
        auto *p = new FloatPanel(ws, 24);
        auto *v = new QVBoxLayout(p);
        v->setContentsMargins(12, 8, 12, 12);
        v->setSpacing(8);
        auto *head = new QWidget;
        auto *hh = new QHBoxLayout(head);
        hh->setContentsMargins(0, 0, 0, 0);
        hh->setSpacing(10);
        hh->addWidget(gripLabel());
        hh->addWidget(tintedCircle(m_sheetIcon, Theme::accent, 32, 18));
        hh->addWidget(label(m_sheetTitle, 15, QFont::DemiBold, Theme::content));
        hh->addWidget(label("· yer tutucu seçim paneli", 12, QFont::Normal, Theme::contentMuted), 1);
        hh->addWidget(new NeuButton("Ara", "search", NeuButton::Chip));
        auto *close = new NeuIconButton("close", "Kapat", nullptr, 34);
        connect(close, &QAbstractButton::clicked, this, [this] { closeSheet(); });
        hh->addWidget(close);
        p->addHandle(head);
        v->addWidget(head);
        if (m_sheetTitle == "Fırça Seç" || m_sheetTitle == "Boya")
            v->addWidget(chipRow({"Kalemler", "Mürekkep", "Boya", "Kuru boya", "Efekt", "Doku", "Favoriler"}, 0));
        auto *row = new QHBoxLayout;
        row->setSpacing(10);
        auto *g = new QButtonGroup(p);
        const QStringList items = sheetItems(m_sheetTitle);
        for (int i = 0; i < items.size(); ++i) {
            auto *b = new QToolButton;
            b->setCheckable(true);
            b->setChecked(i == 0);
            b->setFixedSize(104, 104);
            b->setCursor(Qt::PointingHandCursor);
            b->setToolButtonStyle(Qt::ToolButtonTextUnderIcon);
            b->setIcon(Icons::icon(m_sheetIcon, i == 0 ? Theme::accent : Theme::content, 30));
            b->setIconSize({30, 30});
            b->setText(items[i]);
            b->setFont(Theme::font(12));
            b->setStyleSheet(QString("QToolButton{background:white;border:1px solid %1;border-radius:18px;color:%2;padding-top:12px;}"
                                     "QToolButton:checked{border:2px solid #5A5BD8;color:#5A5BD8;}QToolButton:hover{border-color:#5A5BD8;}")
                                 .arg(Theme::outline().name(QColor::HexArgb), Theme::hex(Theme::content)));
            g->addButton(b);
            row->addWidget(b);
        }
        row->addStretch();
        v->addWidget(hScroll(row), 1);
        remember(p, "sheet");
        ws->sheet = p;
    }

    // --- küçük göstergeler
    auto *zoom = new InfoPill("zoom_in", "%100", 12);
    zoom->setParent(ws);
    zoom->setToolTip("Yakınlaştırma: fare tekerleği · kaydırma: Shift + sürükle ya da orta tuş");
    if (view) view->onZoom = [zoom](double z) { zoom->setText(QString("%%1").arg(qRound(z * 100))); };
    ws->zoom = zoom;
    if (!m_3d && (m_mode == 1 || !hasModes)) {
        ws->brush = new InfoPill("edit", kids ? "Kalem" : m_kind == CanvasKind::Notes ? "Tükenmez Kalem" : "Kalem", 13, Theme::content, kids ? "14px" : "6px");
        ws->brush->setParent(ws);
    }
    if (hasModes && !(m_3d ? m_mode == 0 : m_mode == 1)) {
        const QString text = m_3d ? QStringList{"", "Çizim düzlemini seç ya da döndür", "Nesneye tıklayarak seç", "Eklemek istediğin yere tıkla",
                                                "Görünümü sürükleyerek döndür"}[m_mode]
                                  : QStringList{"Elemana tıklayarak seç · boş yerde kaydır", "", "Eklemek istediğin yere tıkla",
                                                "Düzenlemek istediğin elemana tıkla"}[m_mode];
        ws->hint = new InfoPill("touch_app", text, 13);
        ws->hint->setParent(ws);
    }
    if (kids) { ws->mascot = new Mascot; ws->mascot->setParent(ws); }
    m_body->show();
    ws->place();
}
