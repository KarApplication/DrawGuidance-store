// Mobil uygulamanın v40 "sade nöromorfik" bileşenlerinin Qt Widgets karşılıkları (NeuComponents.kt):
// dolgu + şekle uyan ince yarı saydam kenar; basılıyken gömülü, seçiliyken vurgu renginde kalın kenar.
#pragma once
#include <QAbstractButton>
#include <QFrame>
#include <QLabel>
#include <QString>

class QPainter;

namespace Neu {
struct Style {
    bool inset = false;
    bool selected = false;
    bool outlined = true;
    QColor fill;  // geçersizse tema arka planı
};
void paintSurface(QPainter &p, const QRectF &r, qreal radius, const Style &s);
}  // namespace Neu

/** Kart / panel yüzeyi. Tıklanabilir yapılırsa üstüne gelince ve basılınca gömülür. */
class NeuSurface : public QFrame {
    Q_OBJECT
public:
    explicit NeuSurface(QWidget *parent = nullptr, int radius = 22);
    void setRadius(int r) { m_radius = r; update(); }
    void setInset(bool v) { m_inset = v; update(); }
    void setSelected(bool v) { m_selected = v; update(); }
    bool isSelected() const { return m_selected; }
    void setFill(const QColor &c) { m_fill = c; update(); }
    void setOutlined(bool v) { m_outlined = v; update(); }
    void setClickable(bool v);
signals:
    void clicked();
protected:
    void paintEvent(QPaintEvent *) override;
    void enterEvent(QEnterEvent *) override;
    void leaveEvent(QEvent *) override;
    void mousePressEvent(QMouseEvent *) override;
    void mouseReleaseEvent(QMouseEvent *) override;
private:
    int m_radius;
    bool m_inset = false, m_selected = false, m_outlined = true, m_clickable = false, m_hover = false, m_down = false;
    QColor m_fill;
};

/** Hap düğme (NeuButton 48 px) ve seçilebilir hap (NeuChip 38 px). */
class NeuButton : public QAbstractButton {
    Q_OBJECT
public:
    enum Kind { Button, Chip, Primary, Filled };
    NeuButton(const QString &text, const QString &icon = {}, Kind kind = Button, QWidget *parent = nullptr);
    void setIconName(const QString &n) { m_icon = n; updateGeometry(); update(); }
    void setBadge(const QString &b) { m_badge = b; updateGeometry(); update(); }
    void setHeightHint(int h) { m_height = h; updateGeometry(); }
    QSize sizeHint() const override;
    QSize minimumSizeHint() const override { return sizeHint(); }
protected:
    void paintEvent(QPaintEvent *) override;
    void enterEvent(QEnterEvent *) override { m_hover = true; update(); }
    void leaveEvent(QEvent *) override { m_hover = false; update(); }
private:
    QString m_icon, m_badge;
    Kind m_kind;
    int m_height;
    bool m_hover = false;
};

/** Yuvarlak simge düğmesi (NeuIconButton 42 px); yatay düzende altına kısa ad yazılabilir. */
class NeuIconButton : public QAbstractButton {
    Q_OBJECT
public:
    NeuIconButton(const QString &icon, const QString &tooltip, QWidget *parent = nullptr, int size = 42);
    void setLabel(const QString &l) { m_label = l; updateGeometry(); update(); }
    void setTint(const QColor &c) { m_tint = c; update(); }
    void setPlain(bool v) { m_plain = v; update(); }
    QSize sizeHint() const override;
protected:
    void paintEvent(QPaintEvent *) override;
    void enterEvent(QEnterEvent *) override { m_hover = true; update(); }
    void leaveEvent(QEvent *) override { m_hover = false; update(); }
private:
    QString m_icon, m_label;
    QColor m_tint;
    int m_size;
    bool m_hover = false, m_plain = false;
};

/** Sol dikey menü öğesi: simge + kısa ad, seçiliyken gömülü ve vurgu renginde. */
class RailItem : public QAbstractButton {
    Q_OBJECT
public:
    RailItem(const QString &icon, const QString &text, QWidget *parent = nullptr, int height = 58);
    QSize sizeHint() const override;
protected:
    void paintEvent(QPaintEvent *) override;
    void enterEvent(QEnterEvent *) override { m_hover = true; update(); }
    void leaveEvent(QEvent *) override { m_hover = false; update(); }
private:
    QString m_icon;
    int m_height;
    bool m_hover = false;
};

/** Bölüm başlığı (NeuSectionTitle): büyük harf, soluk, küçük. */
QLabel *sectionTitle(const QString &text, QWidget *parent = nullptr);
/** Metin etiketi kısayolu. */
QLabel *label(const QString &text, int px, int weight, const QColor &color, QWidget *parent = nullptr);
/** "Yakında" rozeti (Premium özellikler abonelik açılana kadar). */
QLabel *soonBadge(QWidget *parent = nullptr);
/** Simge görüntüleyen etiket. */
QLabel *iconLabel(const QString &icon, const QColor &color, int size, QWidget *parent = nullptr);
/** Daire içinde renkli simge (tür satırları). */
QWidget *tintedCircle(const QString &icon, const QColor &tint, int size, int iconSize, QWidget *parent = nullptr);
