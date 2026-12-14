// Prototipte görünen örnek çizimler (gerçek veri yok): küçük resimler ve tuvaldeki örnek içerik QPainter ile çizilir.
#pragma once
#include <QPainter>
#include <QPixmap>
#include <QString>

namespace DemoArt {
enum class Kind { Landscape, Note, Comic, Kids, Sketch3D, Portrait, Teapot, Diagram };
/** [r] dikdörtgenine (tuval koordinatı 0..1 ölçekli) örnek çizimi çizer. */
void paint(QPainter &p, const QRectF &r, Kind k);
/** Önbellekli küçük resim. */
QPixmap thumbnail(Kind k, const QSize &size);
}  // namespace DemoArt
