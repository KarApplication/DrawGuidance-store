// 3B Çizim ekranı: mobil Sketch3D düzeni (modlar: Çiz, Düzlem, Seç, Ekle, Görünüm; araçlar; 3B görünüm).
#include <QButtonGroup>
#include <QHBoxLayout>
#include <QMouseEvent>
#include <QPainter>
#include <QPainterPath>
#include <QVector3D>
#include <QVBoxLayout>
#include <QtMath>

#include "Icons.h"
#include "MainWindow.h"
#include "NeuWidgets.h"
#include "Pages.h"
#include "Theme.h"
#include "Widgets2.h"

namespace {

/** Basit tel kafes 3B görünüm: fareyle döndürülür (yalnız çizim, hesap yok denecek kadar az). */
class View3D : public QWidget {
public:
    View3D() { setMinimumSize(400, 300); setCursor(Qt::OpenHandCursor); }
protected:
    QPointF proj(double x, double y, double z) const {
        const double ca = std::cos(m_yaw), sa = std::sin(m_yaw), cb = std::cos(m_pitch), sb = std::sin(m_pitch);
        const double x1 = x * ca - z * sa, z1 = x * sa + z * ca;
        const double y1 = y * cb - z1 * sb, z2 = y * sb + z1 * cb;
        const double s = qMin(width(), height()) * 0.42 / (1.0 + z2 * 0.18);
        return {width() / 2.0 + x1 * s, height() / 2.0 + y1 * s};
    }
    void paintEvent(QPaintEvent *) override {
        QPainter p(this);
        p.setRenderHint(QPainter::Antialiasing);
        QLinearGradient g(0, 0, 0, height());
        g.setColorAt(0, QColor(0xF5, 0xF7, 0xFB));
        g.setColorAt(1, QColor(0xDD, 0xE3, 0xEE));
        p.fillRect(rect(), g);
        // zemin ızgarası
        p.setPen(QPen(Theme::withAlpha(Theme::content, 0.12), 1));
        for (int i = -5; i <= 5; ++i) {
            p.drawLine(proj(i * 0.2, 0.6, -1), proj(i * 0.2, 0.6, 1));
            p.drawLine(proj(-1, 0.6, i * 0.2), proj(1, 0.6, i * 0.2));
        }
        // ön düzlem (çizim düzlemi)
        QPolygonF plane{proj(-0.8, -0.6, 0), proj(0.8, -0.6, 0), proj(0.8, 0.6, 0), proj(-0.8, 0.6, 0)};
        p.setPen(QPen(Theme::withAlpha(Theme::accent, 0.6), 1.5, Qt::DashLine));
        p.setBrush(Theme::withAlpha(Theme::accent, 0.06));
        p.drawPolygon(plane);
        // örnek 3B çizgiler: araba gövdesi
        auto loop = [&](const QList<QVector3D> &pts, const QColor &c, double w) {
            QPainterPath path;
            for (int i = 0; i < pts.size(); ++i) {
                const QPointF q = proj(pts[i].x(), pts[i].y(), pts[i].z());
                if (i == 0) path.moveTo(q); else path.lineTo(q);
            }
            p.setPen(QPen(c, w, Qt::SolidLine, Qt::RoundCap, Qt::RoundJoin));
            p.setBrush(Qt::NoBrush);
            p.drawPath(path);
        };
        for (double z : {-0.25, 0.25}) {
            loop({{-0.6, 0.2, (float)z}, {-0.6, 0.0, (float)z}, {-0.3, -0.05, (float)z}, {-0.15, -0.3, (float)z}, {0.25, -0.3, (float)z},
                  {0.4, -0.05, (float)z}, {0.65, 0.0, (float)z}, {0.65, 0.2, (float)z}, {-0.6, 0.2, (float)z}},
                 QColor(0x5A, 0x5B, 0xD8), 3);
            for (double x : {-0.35, 0.4}) {
                QList<QVector3D> wheel;
                for (int a = 0; a <= 24; ++a)
                    wheel << QVector3D(float(x + 0.12 * std::cos(a * M_PI / 12)), float(0.2 + 0.12 * std::sin(a * M_PI / 12)), float(z));
                loop(wheel, QColor(0x2C, 0x35, 0x47), 2.5);
            }
        }
        for (double x : {-0.6, -0.15, 0.25, 0.65})
            loop({{(float)x, x == -0.15 || x == 0.25 ? -0.3f : 0.1f, -0.25f}, {(float)x, x == -0.15 || x == 0.25 ? -0.3f : 0.1f, 0.25f}},
                 QColor(0xE0, 0x45, 0x7B), 2);
        // eksen göstergesi
        const QPointF o(56, height() - 56);
        auto axis = [&](double x, double y, double z, QColor c, QString n) {
            const QPointF a = proj(x, y, z) - proj(0, 0, 0);
            const QPointF e = o + a * (36.0 / (qMin(width(), height()) * 0.42));
            p.setPen(QPen(c, 2.5, Qt::SolidLine, Qt::RoundCap));
            p.drawLine(o, e);
            p.setFont(Theme::font(11, QFont::Bold));
            p.drawText(e + QPointF(3, 4), n);
        };
        axis(1, 0, 0, QColor(0xEF, 0x44, 0x44), "X");
        axis(0, -1, 0, QColor(0x10, 0xB9, 0x81), "Y");
        axis(0, 0, 1, QColor(0x3B, 0x82, 0xF6), "Z");
    }
    void mousePressEvent(QMouseEvent *e) override { m_last = e->position(); setCursor(Qt::ClosedHandCursor); }
    void mouseReleaseEvent(QMouseEvent *) override { setCursor(Qt::OpenHandCursor); }
    void mouseMoveEvent(QMouseEvent *e) override {
        const QPointF d = e->position() - m_last;
        m_last = e->position();
        m_yaw += d.x() * 0.01;
        m_pitch = qBound(-1.2, m_pitch + d.y() * 0.01, 1.2);
        update();
    }
private:
    double m_yaw = 0.55, m_pitch = 0.35;
    QPointF m_last;
};

class RailBtn : public QAbstractButton {
public:
    RailBtn(const QString &icon, const QString &text) : m_icon(icon) { setText(text); setCheckable(true); setFixedSize(80, 62); setCursor(Qt::PointingHandCursor); }
protected:
    void paintEvent(QPaintEvent *) override {
        QPainter p(this);
        p.setRenderHint(QPainter::Antialiasing);
        const QRectF r = QRectF(rect()).adjusted(4, 3, -4, -3);
        if (isChecked()) { Neu::Style st; st.selected = true; Neu::paintSurface(p, r, 18, st); }
        const QColor c = isChecked() ? Theme::accent : Theme::content;
        p.drawPixmap((width() - 22) / 2, int(r.top()) + 8, Icons::pixmap(m_icon, c, 22));
        p.setPen(isChecked() ? Theme::accent : Theme::contentMuted);
        p.setFont(Theme::font(11, isChecked() ? QFont::DemiBold : QFont::Medium));
        p.drawText(QRectF(r.left(), r.top() + 33, r.width(), 18), Qt::AlignCenter, text());
    }
private:
    QString m_icon;
};

}  // namespace

Sketch3DPage::Sketch3DPage(MainWindow *w) : m_win(w) {
    auto *root = new QVBoxLayout(this);
    root->setContentsMargins(0, 0, 0, 0);
    root->setSpacing(0);
    auto *header = new QWidget;
    header->setFixedHeight(64);
    auto *hh = new QHBoxLayout(header);
    hh->setContentsMargins(14, 8, 14, 4);
    hh->setSpacing(10);
    auto *back = new NeuIconButton("arrow_back", "Geri");
    connect(back, &QAbstractButton::clicked, w, [w] { w->backToMain(); });
    hh->addWidget(back);
    hh->addWidget(tintedCircle("view_in_ar", QColor(0x10, 0xB9, 0x81), 34, 18));
    auto *col = new QVBoxLayout;
    col->setSpacing(0);
    m_title = label("3B çizim", 16, QFont::DemiBold, Theme::content);
    col->addWidget(m_title);
    col->addWidget(label("3B Çizim  ●  Ön düzlem  ●  Yumuşak", 11, QFont::Normal, Theme::contentMuted));
    hh->addLayout(col);
    hh->addStretch();
    hh->addWidget(new NeuIconButton("undo", "Geri al"));
    hh->addWidget(new NeuIconButton("redo", "Yinele"));
    auto *video = new NeuButton("Video al", "video_camera_back", NeuButton::Chip);
    connect(video, &QAbstractButton::clicked, w, [w] { w->toast("Döndürme videosu prototipte kaydedilmez"); });
    hh->addWidget(video);
    hh->addWidget(new NeuIconButton("more_vert", "Diğer"));
    auto *save = new NeuButton("Kaydet", "download", NeuButton::Primary);
    connect(save, &QAbstractButton::clicked, w, [w] { w->toast("3B Çizimlerim'e kaydedildi (prototip)"); });
    hh->addWidget(save);
    root->addWidget(header);

    // araçlar
    auto *row = new QHBoxLayout;
    row->setSpacing(8);
    auto *tg = new QButtonGroup(this);
    const QList<QPair<QString, QString>> tools = {{"ink_pen", "Kalem"}, {"ink_eraser", "Silgi"}, {"format_color_fill", "Dolgu"}, {"brush", "Boya"},
                                                  {"water_drop", "Dağıt"}, {"palette", "Renk"}, {"straighten", "Kalınlık"}, {"swap_horiz", "Ayna"}};
    for (int i = 0; i < tools.size(); ++i) {
        auto *b = new NeuButton(tools[i].second, tools[i].first, NeuButton::Chip);
        b->setCheckable(true);
        b->setChecked(i == 0);
        tg->addButton(b);
        row->addWidget(b);
    }
    row->addStretch();
    auto *wrap = new QWidget;
    auto *wl = new QHBoxLayout(wrap);
    wl->setContentsMargins(14, 2, 14, 2);
    wl->addWidget(hScroll(row));
    root->addWidget(wrap);

    auto *mid = new QHBoxLayout;
    mid->setContentsMargins(12, 4, 12, 12);
    mid->setSpacing(10);
    auto *modes = new NeuSurface(nullptr, 26);
    modes->setFixedWidth(80);
    auto *mv = new QVBoxLayout(modes);
    mv->setContentsMargins(0, 8, 0, 8);
    mv->setSpacing(4);
    auto *mg = new QButtonGroup(modes);
    const QList<QPair<QString, QString>> ms = {{"draw", "Çiz"}, {"crop_rotate", "Düzlem"}, {"arrow_selector_tool", "Seç"}, {"add_circle", "Ekle"},
                                               {"visibility", "Görünüm"}};
    for (int i = 0; i < ms.size(); ++i) {
        auto *b = new RailBtn(ms[i].first, ms[i].second);
        b->setChecked(i == 0);
        mg->addButton(b);
        mv->addWidget(b, 0, Qt::AlignHCenter);
    }
    mv->addStretch();
    auto *mcol = new QVBoxLayout;
    mcol->addWidget(modes);
    mcol->addStretch();
    mid->addLayout(mcol);
    auto *frame = new NeuSurface(nullptr, 22);
    auto *fl = new QVBoxLayout(frame);
    fl->setContentsMargins(1, 1, 1, 1);
    fl->addWidget(new View3D);
    mid->addWidget(frame, 1);
    // sağ: düzlem ön ayarları
    auto *side = new NeuSurface(nullptr, 22);
    side->setFixedWidth(250);
    auto *sv = new QVBoxLayout(side);
    sv->setContentsMargins(16, 14, 16, 14);
    sv->setSpacing(10);
    sv->addWidget(sectionTitle("Çizim düzlemi"));
    auto *pg = new QButtonGroup(side);
    for (QString n : {"Ön", "Yan", "Üst"}) {
        auto *b = new NeuButton(n + " düzlem", "crop_free", NeuButton::Chip);
        b->setCheckable(true);
        b->setChecked(n == "Ön");
        pg->addButton(b);
        sv->addWidget(b);
    }
    sv->addWidget(sectionTitle("Görünüm"));
    auto *sg = new QButtonGroup(side);
    for (QString n : {"Yumuşak", "Çizgi film", "Çizgiler"}) {
        auto *b = new NeuButton(n, {}, NeuButton::Chip);
        b->setCheckable(true);
        b->setChecked(n == "Yumuşak");
        sg->addButton(b);
        sv->addWidget(b);
    }
    sv->addWidget(sectionTitle("Dışa aktar"));
    sv->addWidget(new NeuButton("GLB olarak kaydet", "download", NeuButton::Button));
    sv->addWidget(new NeuButton("Resim olarak kaydet", "image", NeuButton::Button));
    sv->addStretch();
    mid->addWidget(side);
    root->addLayout(mid, 1);
}

void Sketch3DPage::open(const QString &name) { m_title->setText(name); }
