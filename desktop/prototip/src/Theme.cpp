#include "Theme.h"

#include <QStringList>

#include "I18n.h"

namespace Theme {
QFont font(int px, int weight) {
    QFont f;
    static const QStringList base = {"Segoe UI Variable Text", "Segoe UI"};
    const QString l = I18n::lang();
    QStringList fam = base;
    if (l == "ja") fam << "Yu Gothic UI" << "Meiryo UI" << "Noto Sans CJK JP";
    else if (l == "ko") fam << "Malgun Gothic" << "Noto Sans CJK KR";
    else if (l == "zh") fam << "Microsoft YaHei UI" << "Noto Sans CJK SC";
    else if (l == "hi") fam << "Nirmala UI" << "Noto Sans Devanagari";
    else if (l == "ar") fam << "Segoe UI" << "Noto Sans Arabic";
    fam << "Noto Sans" << "DejaVu Sans" << "Noto Sans CJK SC";
    f.setFamilies(fam);
    f.setPixelSize(px);
    f.setWeight(QFont::Weight(weight));
    return f;
}

QString hex(const QColor &c) { return c.name(QColor::HexRgb); }
}  // namespace Theme
