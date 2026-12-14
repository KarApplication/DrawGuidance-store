#include "DemoArt.h"

#include <QHash>
#include <QLinearGradient>
#include <QPainterPath>
#include <QRadialGradient>
#include <QtMath>

namespace DemoArt {
namespace {
QPointF at(const QRectF &r, double x, double y) { return {r.left() + x * r.width(), r.top() + y * r.height()}; }

void landscape(QPainter &p, const QRectF &r) {
    QLinearGradient sky(r.topLeft(), r.bottomLeft());
    sky.setColorAt(0, QColor(0xFF, 0xB8, 0x6C));
    sky.setColorAt(0.55, QColor(0xF8, 0x7B, 0x8B));
    sky.setColorAt(1, QColor(0x7C, 0x4D, 0xB8));
    p.fillRect(r, sky);
    p.setPen(Qt::NoPen);
    p.setBrush(QColor(0xFF, 0xE0, 0x8A));
    p.drawEllipse(at(r, 0.68, 0.42), r.width() * 0.09, r.width() * 0.09);
    auto hill = [&](double y, QColor c, double amp, double ph) {
        QPainterPath path(at(r, 0, 1));
        for (int i = 0; i <= 40; ++i) {
            const double x = i / 40.0;
            path.lineTo(at(r, x, y + amp * qSin(x * 6.2 + ph)));
        }
        path.lineTo(at(r, 1, 1));
        path.closeSubpath();
        p.setBrush(c);
        p.drawPath(path);
    };
    hill(0.58, QColor(0x5B, 0x3F, 0x8F), 0.06, 0.4);
    hill(0.68, QColor(0x3D, 0x2C, 0x6B), 0.05, 2.0);
    hill(0.80, QColor(0x26, 0x1C, 0x48), 0.04, 4.1);
    p.setPen(QPen(QColor(0x26, 0x1C, 0x48), qMax(1.0, r.width() * 0.006), Qt::SolidLine, Qt::RoundCap));
    for (int i = 0; i < 3; ++i) {
        const QPointF c = at(r, 0.25 + i * 0.07, 0.25 + (i % 2) * 0.05);
        const double s = r.width() * 0.02;
        QPainterPath b(c - QPointF(s, 0));
        b.quadTo(c - QPointF(s / 2, s * 0.6), c);
        b.quadTo(c + QPointF(s / 2, -s * 0.6), c + QPointF(s, 0));
        p.setBrush(Qt::NoBrush);
        p.drawPath(b);
    }
}

void note(QPainter &p, const QRectF &r) {
    p.fillRect(r, Qt::white);
    QPen line(QColor(0xDD, 0xE3, 0xEE), 1);
    p.setPen(line);
    for (double y = 0.16; y < 0.98; y += 0.055) p.drawLine(at(r, 0.06, y), at(r, 0.94, y));
    QFont f;
    f.setFamilies({"Segoe UI", "Noto Sans"});
    f.setPixelSize(qMax(6, int(r.height() * 0.05)));
    f.setBold(true);
    { QFontMetricsF fm(f); const qreal tw = fm.horizontalAdvance("Newton'un Hareket Yasaları"); if (tw > r.width() * 0.84) f.setPixelSize(qMax(6, int(f.pixelSize() * r.width() * 0.84 / tw))); }
    p.setFont(f);
    p.setPen(QColor(0x2C, 0x35, 0x47));
    p.drawText(QRectF(at(r, 0.08, 0.04), QSizeF(r.width() * 0.84, r.height() * 0.08)), Qt::AlignLeft | Qt::AlignVCenter,
               "Newton'un Hareket Yasaları");
    f.setBold(false);
    f.setItalic(true);
    f.setPixelSize(qMax(6, int(r.height() * 0.06)));
    p.setFont(f);
    p.setPen(QColor(0x1E, 0x5B, 0xD8));
    p.drawText(QRectF(at(r, 0.1, 0.2), QSizeF(r.width() * 0.8, r.height() * 0.1)), Qt::AlignLeft, "F = m · a");
    p.drawText(QRectF(at(r, 0.1, 0.32), QSizeF(r.width() * 0.8, r.height() * 0.1)), Qt::AlignLeft, "v = v₀ + a · t");
    p.setBrush(QColor(255, 235, 59, 110));
    p.setPen(Qt::NoPen);
    p.drawRect(QRectF(at(r, 0.09, 0.215), QSizeF(r.width() * 0.3, r.height() * 0.06)));
    // atom
    p.setBrush(Qt::NoBrush);
    p.setPen(QPen(QColor(0x2C, 0x35, 0x47), qMax(1.0, r.width() * 0.004)));
    const QPointF c = at(r, 0.72, 0.62);
    for (double k = 1; k <= 3; ++k) p.drawEllipse(c, r.width() * 0.05 * k, r.width() * 0.05 * k);
    p.setBrush(QColor(0xF8, 0xA5, 0xA5));
    p.drawEllipse(c, r.width() * 0.025, r.width() * 0.025);
    p.setBrush(QColor(0x1E, 0x5B, 0xD8));
    for (int i = 0; i < 8; ++i) {
        const double a = i * M_PI / 4;
        const double rr = r.width() * 0.05 * (1 + i % 3);
        p.drawEllipse(c + QPointF(qCos(a) * rr, qSin(a) * rr), r.width() * 0.008, r.width() * 0.008);
    }
    // parabol
    QPainterPath par(at(r, 0.1, 0.85));
    par.quadTo(at(r, 0.3, 0.45), at(r, 0.5, 0.85));
    p.setBrush(Qt::NoBrush);
    p.setPen(QPen(QColor(0x2C, 0x35, 0x47), qMax(1.0, r.width() * 0.004), Qt::DashLine));
    p.drawPath(par);
    p.setPen(QPen(QColor(0x2C, 0x35, 0x47), qMax(1.0, r.width() * 0.004)));
    p.drawLine(at(r, 0.06, 0.85), at(r, 0.56, 0.85));
}

void comic(QPainter &p, const QRectF &r) {
    p.fillRect(r, Qt::white);
    const double g = r.width() * 0.03;
    QPen ink(QColor(0x11, 0x11, 0x11), qMax(1.5, r.width() * 0.008));
    p.setPen(ink);
    p.setBrush(QColor(0xFE, 0xF3, 0xC7));
    const QRectF top(r.left() + g, r.top() + g, r.width() - 2 * g, r.height() * 0.5 - 1.5 * g);
    p.drawRect(top);
    p.setBrush(QColor(0xDB, 0xEA, 0xFE));
    const QRectF bl(r.left() + g, r.top() + r.height() * 0.5 + g * 0.5, r.width() * 0.5 - 1.5 * g, r.height() * 0.5 - 1.5 * g);
    p.drawRect(bl);
    p.setBrush(QColor(0xFC, 0xE7, 0xF3));
    const QRectF br(r.left() + r.width() * 0.5 + g * 0.5, bl.top(), bl.width(), bl.height());
    p.drawRect(br);
    // odak çizgileri
    p.save();
    p.setClipRect(top);
    p.setPen(QPen(QColor(0, 0, 0, 60), qMax(1.0, r.width() * 0.003)));
    const QPointF c = top.center();
    for (int i = 0; i < 36; ++i) {
        const double a = i * M_PI / 18;
        p.drawLine(c + QPointF(qCos(a) * top.width() * 0.22, qSin(a) * top.height() * 0.3),
                   c + QPointF(qCos(a) * top.width(), qSin(a) * top.width()));
    }
    p.restore();
    // kahraman silueti
    p.setPen(ink);
    p.setBrush(QColor(0x5A, 0x5B, 0xD8));
    p.drawEllipse(c + QPointF(0, -top.height() * 0.18), top.height() * 0.1, top.height() * 0.1);
    QPainterPath body(c + QPointF(-top.height() * 0.12, -top.height() * 0.05));
    body.lineTo(c + QPointF(top.height() * 0.12, -top.height() * 0.05));
    body.lineTo(c + QPointF(top.height() * 0.2, top.height() * 0.35));
    body.lineTo(c + QPointF(-top.height() * 0.2, top.height() * 0.35));
    body.closeSubpath();
    p.setBrush(QColor(0xEF, 0x44, 0x44));
    p.drawPath(body);
    // balon
    p.setBrush(Qt::white);
    const QRectF bal(top.left() + top.width() * 0.05, top.top() + top.height() * 0.08, top.width() * 0.32, top.height() * 0.3);
    p.drawEllipse(bal);
    QFont f;
    f.setFamilies({"Segoe UI", "Noto Sans"});
    f.setBold(true);
    f.setPixelSize(qMax(6, int(bal.height() * 0.22)));
    p.setFont(f);
    p.drawText(bal, Qt::AlignCenter, "Bu şehir\ngüvende!");
    f.setPixelSize(qMax(8, int(qMin(bl.height() * 0.3, bl.width() * 0.26))));
    p.setFont(f);
    p.setPen(QColor(0xDC, 0x26, 0x26));
    p.drawText(bl, Qt::AlignCenter, "POW!");
}

void kids(QPainter &p, const QRectF &r) {
    p.fillRect(r, QColor(0xF0, 0xF9, 0xFF));
    QPen ink(QColor(0x1F, 0x29, 0x37), qMax(2.0, r.width() * 0.012), Qt::SolidLine, Qt::RoundCap, Qt::RoundJoin);
    p.setPen(ink);
    p.setBrush(QColor(0xFD, 0xE0, 0x47));
    p.drawEllipse(at(r, 0.2, 0.22), r.width() * 0.09, r.width() * 0.09);
    p.setBrush(QColor(0x86, 0xEF, 0xAC));
    p.drawEllipse(QRectF(at(r, 0.35, 0.45), QSizeF(r.width() * 0.42, r.height() * 0.34)));
    p.setBrush(QColor(0x86, 0xEF, 0xAC));
    p.drawEllipse(at(r, 0.78, 0.5), r.width() * 0.09, r.width() * 0.08);
    p.setBrush(Qt::white);
    p.drawEllipse(at(r, 0.8, 0.47), r.width() * 0.02, r.width() * 0.02);
    for (double x : {0.42, 0.52, 0.62, 0.7}) p.drawLine(at(r, x, 0.76), at(r, x, 0.88));
}

void sketch3d(QPainter &p, const QRectF &r) {
    QRadialGradient bg(r.center(), r.width() * 0.7);
    bg.setColorAt(0, QColor(0x2B, 0x2F, 0x45));
    bg.setColorAt(1, QColor(0x14, 0x16, 0x24));
    p.fillRect(r, bg);
    const double s = qMin(r.width(), r.height()) * 0.28;
    const QPointF c = r.center() + QPointF(0, s * 0.15);
    auto P = [&](double x, double y, double z) { return c + QPointF((x - z) * s * 0.866, (x + z) * s * 0.5 - y * s); };
    QPolygonF top{P(0, 1, 0), P(1, 1, 0), P(1, 1, 1), P(0, 1, 1)};
    QPolygonF left{P(0, 0, 1), P(0, 1, 1), P(1, 1, 1), P(1, 0, 1)};
    QPolygonF right{P(1, 0, 0), P(1, 1, 0), P(1, 1, 1), P(1, 0, 1)};
    p.setPen(QPen(QColor(0x11, 0x11, 0x11), qMax(1.5, s * 0.03), Qt::SolidLine, Qt::RoundCap, Qt::RoundJoin));
    p.setBrush(QColor(0xA5, 0xB4, 0xFC));
    p.drawPolygon(top);
    p.setBrush(QColor(0x81, 0x8C, 0xF8));
    p.drawPolygon(left);
    p.setBrush(QColor(0x63, 0x66, 0xF1));
    p.drawPolygon(right);
    p.setPen(QPen(QColor(255, 255, 255, 50), 1));
    for (int i = -6; i <= 6; ++i) {
        p.drawLine(P(i / 3.0, 0, -2), P(i / 3.0, 0, 2));
        p.drawLine(P(-2, 0, i / 3.0), P(2, 0, i / 3.0));
    }
}

void portrait(QPainter &p, const QRectF &r) {
    p.fillRect(r, QColor(0xFF, 0xF7, 0xED));
    QPen ink(QColor(0x3F, 0x2A, 0x1E), qMax(1.2, r.width() * 0.006), Qt::SolidLine, Qt::RoundCap);
    p.setPen(ink);
    p.setBrush(QColor(0xFE, 0xD7, 0xAA));
    p.drawEllipse(QRectF(at(r, 0.32, 0.18), QSizeF(r.width() * 0.36, r.height() * 0.48)));
    p.setBrush(QColor(0x7C, 0x2D, 0x12));
    QPainterPath hair(at(r, 0.3, 0.42));
    hair.cubicTo(at(r, 0.25, 0.05), at(r, 0.75, 0.05), at(r, 0.7, 0.42));
    hair.cubicTo(at(r, 0.65, 0.22), at(r, 0.35, 0.22), at(r, 0.3, 0.42));
    p.drawPath(hair);
    p.setBrush(QColor(0x3F, 0x2A, 0x1E));
    p.drawEllipse(at(r, 0.43, 0.4), r.width() * 0.015, r.width() * 0.015);
    p.drawEllipse(at(r, 0.57, 0.4), r.width() * 0.015, r.width() * 0.015);
    p.setBrush(Qt::NoBrush);
    QPainterPath smile(at(r, 0.44, 0.52));
    smile.quadTo(at(r, 0.5, 0.57), at(r, 0.56, 0.52));
    p.drawPath(smile);
    p.setBrush(QColor(0x60, 0xA5, 0xFA));
    QPainterPath sh(at(r, 0.2, 1.0));
    sh.cubicTo(at(r, 0.22, 0.72), at(r, 0.78, 0.72), at(r, 0.8, 1.0));
    p.drawPath(sh);
}

void teapot(QPainter &p, const QRectF &r) {
    p.fillRect(r, Qt::white);
    QPen ink(QColor(0x11, 0x11, 0x11), qMax(1.5, r.width() * 0.008), Qt::SolidLine, Qt::RoundCap, Qt::RoundJoin);
    p.setPen(ink);
    p.setBrush(QColor(0xC0, 0x9A, 0x7A, 160));
    QPainterPath body(at(r, 0.32, 0.4));
    body.cubicTo(at(r, 0.2, 0.75), at(r, 0.3, 0.88), at(r, 0.5, 0.88));
    body.cubicTo(at(r, 0.7, 0.88), at(r, 0.8, 0.75), at(r, 0.68, 0.4));
    body.closeSubpath();
    p.drawPath(body);
    p.drawEllipse(at(r, 0.5, 0.3), r.width() * 0.06, r.width() * 0.05);
    QPainterPath spout(at(r, 0.3, 0.55));
    spout.cubicTo(at(r, 0.15, 0.5), at(r, 0.12, 0.42), at(r, 0.1, 0.36));
    p.setBrush(Qt::NoBrush);
    p.drawPath(spout);
    QPainterPath handle(at(r, 0.68, 0.45));
    handle.cubicTo(at(r, 0.85, 0.45), at(r, 0.85, 0.7), at(r, 0.7, 0.72));
    p.drawPath(handle);
}

void diagram(QPainter &p, const QRectF &r) {
    p.fillRect(r, Qt::white);
    QFont f;
    f.setFamilies({"Segoe UI", "Noto Sans"});
    f.setPixelSize(qMax(6, int(r.height() * 0.05)));
    p.setFont(f);
    const QStringList steps{"Fikir", "Taslak", "Çizim", "Paylaş"};
    for (int i = 0; i < 4; ++i) {
        const QRectF b(at(r, 0.1 + (i % 2) * 0.48, 0.12 + (i / 2) * 0.45), QSizeF(r.width() * 0.34, r.height() * 0.22));
        p.setPen(QPen(QColor(0x5A, 0x5B, 0xD8), qMax(1.0, r.width() * 0.006)));
        p.setBrush(QColor(0x5A, 0x5B, 0xD8, 26));
        p.drawRoundedRect(b, 8, 8);
        p.setPen(QColor(0x2C, 0x35, 0x47));
        p.drawText(b, Qt::AlignCenter, steps[i]);
    }
    p.setPen(QPen(QColor(0x6F, 0x7B, 0x91), qMax(1.0, r.width() * 0.006)));
    p.drawLine(at(r, 0.44, 0.23), at(r, 0.58, 0.23));
    p.drawLine(at(r, 0.75, 0.34), at(r, 0.75, 0.57));
    p.drawLine(at(r, 0.58, 0.68), at(r, 0.44, 0.68));
}
}  // namespace

void paint(QPainter &p, const QRectF &r, Kind k) {
    p.save();
    p.setRenderHint(QPainter::Antialiasing);
    p.setClipRect(r);
    switch (k) {
    case Kind::Landscape: landscape(p, r); break;
    case Kind::Note: note(p, r); break;
    case Kind::Comic: comic(p, r); break;
    case Kind::Kids: kids(p, r); break;
    case Kind::Sketch3D: sketch3d(p, r); break;
    case Kind::Portrait: portrait(p, r); break;
    case Kind::Teapot: teapot(p, r); break;
    case Kind::Diagram: diagram(p, r); break;
    }
    p.restore();
}

QPixmap thumbnail(Kind k, const QSize &size) {
    static QHash<QString, QPixmap> cache;
    const QString key = QString("%1-%2x%3").arg(int(k)).arg(size.width()).arg(size.height());
    auto it = cache.find(key);
    if (it != cache.end()) return *it;
    QPixmap pm(size * 2);
    pm.fill(Qt::transparent);
    {
        QPainter p(&pm);
        paint(p, QRectF(QPointF(0, 0), QSizeF(size * 2)), k);
    }
    pm.setDevicePixelRatio(2);
    cache.insert(key, pm);
    return pm;
}
}  // namespace DemoArt
