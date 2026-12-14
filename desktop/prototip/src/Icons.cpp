#include "Icons.h"

#include <QFile>
#include <QGuiApplication>
#include <QHash>
#include <QPainter>
#include <QSvgRenderer>

namespace Icons {
namespace {
QByteArray svgData(const QString &name) {
    static QHash<QString, QByteArray> cache;
    auto it = cache.find(name);
    if (it != cache.end()) return *it;
    QFile f(":/icons/" + name + ".svg");
    QByteArray d;
    if (f.open(QIODevice::ReadOnly)) d = f.readAll();
    cache.insert(name, d);
    return d;
}
}  // namespace

QPixmap pixmap(const QString &name, const QColor &color, int size) {
    static QHash<QString, QPixmap> cache;
    const qreal dpr = qApp ? qApp->devicePixelRatio() : 1.0;
    const QString key = name + color.name(QColor::HexArgb) + QString::number(size) + QString::number(dpr);
    auto it = cache.find(key);
    if (it != cache.end()) return *it;

    QByteArray d = svgData(name);
    // Kök <svg> etiketine dolgu rengi eklenir (yollar renk taşımaz, varsayılanı siyahtır)
    d.replace("<svg ", QByteArray("<svg fill=\"") + color.name(QColor::HexRgb).toLatin1() + "\" ");
    QSvgRenderer r(d);
    QPixmap pm(QSize(size, size) * dpr);
    pm.fill(Qt::transparent);
    if (r.isValid()) {
        QPainter p(&pm);
        p.setRenderHint(QPainter::Antialiasing);
        p.setOpacity(color.alphaF());
        r.render(&p);
    }
    pm.setDevicePixelRatio(dpr);
    cache.insert(key, pm);
    return pm;
}

QIcon icon(const QString &name, const QColor &color, int size) { return QIcon(pixmap(name, color, size)); }
}  // namespace Icons
