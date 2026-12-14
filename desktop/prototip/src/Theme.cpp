#include "Theme.h"

namespace Theme {
QFont font(int px, int weight) {
    QFont f;
    f.setFamilies({"Segoe UI Variable Text", "Segoe UI", "Noto Sans", "DejaVu Sans"});
    f.setPixelSize(px);
    f.setWeight(QFont::Weight(weight));
    return f;
}

QString hex(const QColor &c) { return c.name(QColor::HexRgb); }
}  // namespace Theme
