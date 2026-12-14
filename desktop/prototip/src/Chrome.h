// Pencere iskeleti: Windows çerçevesi yerine temaya uygun başlık çubuğu, üst menü düğmeleri,
// temalı açılır menüler, temalı pencereler (dialog) ve taşınabilir paneller.
#pragma once
#include <QAbstractButton>
#include <QDialog>
#include <QMenu>
#include <QPointer>
#include <QWidget>

class QHBoxLayout;
class QLabel;
class QVBoxLayout;

/** Üst menü düğmesi: simge, altında ad; menüsü varsa küçük ok. Seçilebilir (sayfa sekmesi) ya da menü açar. */
class TopTile : public QAbstractButton {
    Q_OBJECT
public:
    TopTile(const QString &icon, const QString &text, QWidget *parent = nullptr);
    void setMenu(QMenu *m) { m_menu = m; updateGeometry(); }
    QMenu *menu() const { return m_menu; }
    void setTint(const QColor &c) { m_tint = c; update(); }
    void setDot(const QColor &c) { m_dot = c; update(); }  // durum noktası (ör. eşitleme açık)
    QSize sizeHint() const override;
protected:
    void paintEvent(QPaintEvent *) override;
    void enterEvent(QEnterEvent *) override { update(); }
    void leaveEvent(QEvent *) override { update(); }
private:
    QString m_icon;
    QPointer<QMenu> m_menu;
    QColor m_tint, m_dot;
};

/** Temalı açılır menü (yuvarlak köşeli, sade nöromorfik). */
QMenu *themedMenu(QWidget *parent);
/** Menüye simgeli eylem ekler. */
QAction *menuItem(QMenu *m, const QString &icon, const QString &text, const QString &shortcut = {});
/** Menüye açma kapama eylemi ekler. */
QAction *menuToggle(QMenu *m, const QString &icon, const QString &text, bool on);
/** Menü başlığı (gri küçük yazı). */
void menuSection(QMenu *m, const QString &title);

/** Pencere düğmeleri: simge durumuna küçült, ekranı kapla / önceki boyut, kapat. */
class WindowButtons : public QWidget {
    Q_OBJECT
public:
    explicit WindowButtons(QWidget *window, bool dialog = false);
    void syncState();
private:
    QWidget *m_win;
    QAbstractButton *m_max = nullptr;
};

/** Başlık çubuğu: sürükleyerek taşır, çift tıklayınca ekranı kaplar. Ortadaki içerik değiştirilebilir. */
class TitleBar : public QWidget {
    Q_OBJECT
public:
    explicit TitleBar(QWidget *window);
    void setContent(QWidget *w);   // eski içerik gizlenir (silinmez)
    QWidget *content() const { return m_content; }
    WindowButtons *buttons() const { return m_buttons; }
protected:
    void mousePressEvent(QMouseEvent *) override;
    void mouseDoubleClickEvent(QMouseEvent *) override;
    void paintEvent(QPaintEvent *) override;
private:
    QWidget *m_win;
    QHBoxLayout *m_row;
    QWidget *m_content = nullptr;
    WindowButtons *m_buttons;
};

/** Çerçevesiz pencerenin kenarlarından boyutlandırma (uygulama olay süzgeci). */
class EdgeResizer : public QObject {
public:
    explicit EdgeResizer(QWidget *window, int margin = 6);
protected:
    bool eventFilter(QObject *o, QEvent *e) override;
private:
    Qt::Edges edgesAt(const QPoint &global) const;
    QWidget *m_win;
    int m_margin;
    bool m_cursorSet = false;
};

/** Temalı pencere: kendi başlık çubuğu (simge, başlık, kapat), sürüklenebilir, yuvarlak köşeli. */
class ThemedDialog : public QDialog {
    Q_OBJECT
public:
    ThemedDialog(QWidget *parent, const QString &icon, const QString &title, const QString &subtitle = {});
    QVBoxLayout *body() const { return m_body; }
    QHBoxLayout *footer();   // alt düğme satırı (gerekince oluşturulur)
protected:
    void paintEvent(QPaintEvent *) override;
    void mousePressEvent(QMouseEvent *) override;
private:
    QVBoxLayout *m_root, *m_body;
    QHBoxLayout *m_footer = nullptr;
};

/** Bir tutamaktan sürüklenerek ebeveyni içinde taşınan panel. Taşındıktan sonra yeri korunur. */
class FloatPanel : public QWidget {
    Q_OBJECT
public:
    explicit FloatPanel(QWidget *parent = nullptr, int radius = 26);
    /** Sürükleme tutamağı olacak bileşeni ekler (birden çok olabilir). */
    void addHandle(QWidget *handle);
    bool moved() const { return m_moved; }
    void resetPosition() { m_moved = false; }
    void restore(const QPoint &p) { m_moved = true; move(p); }
    /** Varsayılan konum: taşınmadıysa buraya konur; taşındıysa ebeveyn içinde tutulur. */
    void placeDefault(const QRect &r);
    void setRadius(int r) { m_radius = r; update(); }
signals:
    void dragged();
protected:
    bool eventFilter(QObject *o, QEvent *e) override;
    void paintEvent(QPaintEvent *) override;
private:
    int m_radius;
    bool m_moved = false, m_dragging = false;
    QPoint m_grab;
};

/** Sürükleme tutamağı simgesi (⋮⋮). */
QLabel *gripLabel(bool horizontal = false);
