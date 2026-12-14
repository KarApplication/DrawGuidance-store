// Masaüstü prototipi: mobil uygulamanın nöromorfik açık teması (Neumorphism.kt / LightNeuColors) birebir.
#pragma once
#include <QColor>
#include <QFont>
#include <QString>

namespace Theme {
// LightNeuColors
inline const QColor background{0xE4, 0xE9, 0xF1};
inline const QColor lightShadow{0xFF, 0xFF, 0xFF};
inline const QColor darkShadow{0xA6, 0xB3, 0xC7};
inline const QColor accent{0x5A, 0x5B, 0xD8};
inline const QColor onAccent{0xFF, 0xFF, 0xFF};
inline const QColor content{0x2C, 0x35, 0x47};
inline const QColor contentMuted{0x6F, 0x7B, 0x91};
inline const QColor danger{0xD1, 0x4B, 0x4B};
inline const QColor gradientStart{0x4F, 0x46, 0xE5};
inline const QColor gradientEnd{0x93, 0x33, 0xEA};
inline const QColor gradientDeep{0x1E, 0x1B, 0x4B};
inline const QColor paper{0xFF, 0xFF, 0xFF};

inline QColor outline() { QColor c = content; c.setAlphaF(0.14); return c; }
inline QColor outlineStrong() { QColor c = content; c.setAlphaF(0.24); return c; }
inline QColor withAlpha(QColor c, double a) { c.setAlphaF(a); return c; }

// Köşe yarıçapları (dp → px, masaüstünde 1 dp ≈ 1 px)
constexpr int cardRadius = 22;   // NeuCardShape
constexpr int fieldRadius = 16;  // NeuFieldShape

QFont font(int px, int weight = QFont::Normal);
QString hex(const QColor &c);
}  // namespace Theme
