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
        p.fillRect(rect(), QColor(0xF6, 0xF5, 0xF2));
        // zemin ızgarası
        p.setPen(QPen(QColor(0x30, 0x30, 0x30, 70), 1.4));
        for (int i = -12; i <= 12; ++i) {
            p.drawLine(proj(i * 0.25, 0.6, -3), proj(i * 0.25, 0.6, 3));
            p.drawLine(proj(-3, 0.6, i * 0.25), proj(3, 0.6, i * 0.25));
        }
        p.setPen(QPen(QColor(0xEF, 0x6B, 0x5B), 2));
        p.drawLine(proj(-3, 0.6, 0), proj(3, 0.6, 0));
        p.setPen(QPen(QColor(0x60, 0xA5, 0xFA), 2));
        p.drawLine(proj(0, 0.6, -3), proj(0, 0.6, 3));
        // ön çizim düzlemi (ızgaralı)
        QPolygonF plane{proj(-0.8, -0.9, 0), proj(0.8, -0.9, 0), proj(0.8, 0.6, 0), proj(-0.8, 0.6, 0)};
        p.setPen(Qt::NoPen);
        p.setBrush(QColor(0x5A, 0x5B, 0xD8, 22));
        p.drawPolygon(plane);
        p.setPen(QPen(QColor(0x5A, 0x5B, 0xD8, 55), 1));
        for (int i = 1; i < 10; ++i) {
            const double x = -0.8 + i * 0.16, y = -0.9 + i * 0.15;
            p.drawLine(proj(x, -0.9, 0), proj(x, 0.6, 0));
            p.drawLine(proj(-0.8, y, 0), proj(0.8, y, 0));
        }
        p.setPen(QPen(QColor(0x5A, 0x5B, 0xD8), 1.6));
        p.setBrush(Qt::NoBrush);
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

namespace {
/** 3B ekranının yüzen parçalarını yerleştiren kap. */
class Stage3D : public QWidget {
public:
    QWidget *view = nullptr, *header = nullptr, *tools = nullptr, *tabs = nullptr;
protected:
    void resizeEvent(QResizeEvent *) override {
        const int W = width(), H = height();
        if (view) view->setGeometry(0, 0, W, H);
        if (header) header->setGeometry(8, 6, W - 16, 66);
        if (tabs) tabs->setGeometry(8, H - 58, W - 16, 52);
        if (tools) tools->setGeometry(8, H - 58 - 8 - 104, W - 16, 104);
        for (QWidget *w : {header, tools, tabs}) if (w) w->raise();
    }
};

/** Alt araç kutucuğu: küçük kart içinde simge ve ad. */
QAbstractButton *tile3d(const QString &icon, const QString &text, bool sel = false, const QColor &tint = QColor()) {
    auto *b = new NeuButton(text, icon, NeuButton::Chip);
    b->setCheckable(true);
    b->setChecked(sel);
    if (tint.isValid()) b->setStyleSheet(QString("color:%1;").arg(tint.name()));
    return b;
}
}  // namespace

Sketch3DPage::Sketch3DPage(MainWindow *w) : m_win(w) {
    auto *root = new QVBoxLayout(this);
    root->setContentsMargins(0, 0, 0, 0);
    auto *stage = new Stage3D;
    root->addWidget(stage);
    stage->view = new View3D;
    stage->view->setParent(stage);

    // üst kart
    auto *header = new NeuSurface(nullptr, 20);
    header->setParent(stage);
    auto *hh = new QHBoxLayout(header);
    hh->setContentsMargins(14, 0, 14, 0);
    hh->setSpacing(10);
    auto *back = new NeuIconButton("arrow_back", "Geri (Esc)");
    connect(back, &QAbstractButton::clicked, w, [w] { w->backToMain(); });
    hh->addWidget(back);
    auto *col = new QVBoxLayout;
    col->setSpacing(0);
    m_title = label("3B çizim", 20, QFont::Medium, Theme::content);
    col->addWidget(m_title);
    col->addWidget(label("3B Çizim", 12, QFont::Normal, Theme::contentMuted));
    hh->addLayout(col, 1);
    auto *video = new NeuButton("Video al", "video_camera_back", NeuButton::Chip);
    connect(video, &QAbstractButton::clicked, w, [w] { w->toast("Döndürme videosu prototipte kaydedilmez"); });
    hh->addWidget(video);
    hh->addWidget(new NeuIconButton("layers", "Katmanlar", nullptr, 38));
    hh->addWidget(new NeuIconButton("tune", "Ayarlar", nullptr, 38));
    auto *save = new NeuIconButton("save", "Kaydet", nullptr, 38);
    save->setCheckable(true);
    save->setChecked(true);
    connect(save, &QAbstractButton::clicked, w, [w, save] { save->setChecked(true); w->toast("3B Çizimlerim'e kaydedildi (prototip)"); });
    hh->addWidget(save);
    hh->addWidget(new NeuIconButton("more_vert", "Diğer", nullptr, 38));
    stage->header = header;

    // alt araç kartı
    auto *tools = new NeuSurface(nullptr, 20);
    tools->setParent(stage);
    auto *th = new QHBoxLayout(tools);
    th->setContentsMargins(10, 8, 10, 8);
    th->setSpacing(8);
    auto *ur = new QVBoxLayout;
    ur->setSpacing(6);
    ur->addWidget(new NeuIconButton("undo", "Geri al", nullptr, 34));
    ur->addWidget(new NeuIconButton("redo", "Yinele", nullptr, 34));
    th->addLayout(ur);
    auto *row = new QHBoxLayout;
    row->setSpacing(8);
    auto *cats = new QGridLayout;
    cats->setSpacing(6);
    auto *cg = new QButtonGroup(tools);
    const QStringList catNames = {"Kalemler", "Mürekkep", "Boya", "Kuru boya", "Efekt"};
    for (int i = 0; i < catNames.size(); ++i) {
        auto *c = new NeuButton(catNames[i], {}, NeuButton::Chip);
        c->setCheckable(true);
        c->setChecked(i == 0);
        cg->addButton(c);
        cats->addWidget(c, i / 3, i % 3);
    }
    row->addLayout(cats);
    auto *tg = new QButtonGroup(tools);
    const QList<QPair<QString, QString>> brushes = {{"edit", "Kalem"}, {"draw", "Kara kalem"}, {"ink_pen", "Tükenmez"}};
    for (int i = 0; i < brushes.size(); ++i) { auto *b = tile3d(brushes[i].first, brushes[i].second, i == 0); tg->addButton(b); row->addWidget(b); }
    for (auto [ic, tx] : QList<QPair<QString, QString>>{{"tune", "Fırça ayarları"}, {"grid_view", "Kılavuzlar"}, {"format_color_fill", "Doldur"},
                                                         {"ink_eraser", "Silgi"}, {"gesture", "Leke"}, {"format_paint", "Modele boya"},
                                                         {"tune", "Boya ayarları"}}) {
        auto *b = tile3d(ic, tx);
        tg->addButton(b);
        row->addWidget(b);
    }
    auto *del = new NeuButton("Çizgileri sil", "delete", NeuButton::Chip);
    connect(del, &QAbstractButton::clicked, w, [w] { w->toast("Prototipte silinecek çizgi yok"); });
    row->addWidget(del);
    row->addStretch();
    th->addWidget(hScroll(row), 1);
    stage->tools = tools;

    // alt mod sekmeleri
    auto *tabs = new NeuSurface(nullptr, 22);
    tabs->setParent(stage);
    auto *tl = new QHBoxLayout(tabs);
    tl->setContentsMargins(6, 4, 6, 4);
    tl->setSpacing(4);
    auto *mg = new QButtonGroup(tabs);
    const QList<QPair<QString, QString>> ms = {{"edit", "Çiz"}, {"grid_on", "Düzlem"}, {"open_with", "Seç"}, {"add_box", "Ekle"}, {"light_mode", "Görünüm"}};
    for (int i = 0; i < ms.size(); ++i) {
        auto *b = new NeuButton(ms[i].second, ms[i].first, NeuButton::Chip);
        b->setCheckable(true);
        b->setChecked(i == 0);
        b->setHeightHint(42);
        mg->addButton(b);
        tl->addWidget(b, 1);
    }
    stage->tabs = tabs;
}

void Sketch3DPage::open(const QString &name) { m_title->setText(name); }
