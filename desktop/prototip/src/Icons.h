// Material Symbols (Rounded) SVG ikonları, istenen renkte boyanarak QIcon / QPixmap olur.
#pragma once
#include <QColor>
#include <QIcon>
#include <QPixmap>
#include <QString>

namespace Icons {
QPixmap pixmap(const QString &name, const QColor &color, int size);
QIcon icon(const QString &name, const QColor &color, int size = 24);
}  // namespace Icons
