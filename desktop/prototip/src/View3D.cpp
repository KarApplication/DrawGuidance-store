// 3B görünüm: zemin ızgarası, çizim düzlemi, örnek tel kafes çizgiler; fareyle döndürülür.
#include <QMouseEvent>
#include <QPainter>
#include <QPainterPath>
#include <QVector3D>
#include <QtMath>

#include "Pages.h"
#include "Theme.h"

namespace {
/** Basit tel kafes 3B görünüm: fareyle döndürülür (yalnız çizim, hesap yok denecek kadar az). */
class View3D : public QWidget {
public:
    explicit View3D(bool sample) : m_sample(sample) { setMinimumSize(400, 300); setCursor(Qt::OpenHandCursor); }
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
        if (m_sample) drawSample(p);
        drawAxes(p);
    }
    void drawSample(QPainter &p) {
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
    }
    void drawAxes(QPainter &p) {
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
    bool m_sample;
    double m_yaw = 0.55, m_pitch = 0.35;
    QPointF m_last;
};
}  // namespace

QWidget *createView3D(bool sample) { return new View3D(sample); }
