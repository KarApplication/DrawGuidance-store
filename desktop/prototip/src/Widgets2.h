// Sayfalarda ortak kullanılan ek bileşenler.
#pragma once
#include <QAbstractButton>
#include <QWidget>

#include "DemoArt.h"

class QHBoxLayout;

/** Gradyanlı kart üstündeki beyaz hap düğme ("Devam et"). */
class WhitePill : public QAbstractButton {
public:
    WhitePill(const QString &text, const QString &icon, QWidget *parent = nullptr);
    QSize sizeHint() const override;
protected:
    void paintEvent(QPaintEvent *) override;
private:
    QString m_icon;
};

/** Küçük tuval kartı (MiniCanvasCard): kare önizleme, ad, alt yazı. */
class MiniCanvasCard : public QWidget {
    Q_OBJECT
public:
    MiniCanvasCard(const QString &name, const QString &subtitle, DemoArt::Kind art, int width = 150, QWidget *parent = nullptr);
signals:
    void clicked();
protected:
    void paintEvent(QPaintEvent *) override;
    void enterEvent(QEnterEvent *) override { m_hover = true; update(); }
    void leaveEvent(QEvent *) override { m_hover = false; update(); }
    void mouseReleaseEvent(QMouseEvent *) override { emit clicked(); }
private:
    QString m_name, m_sub;
    DemoArt::Kind m_art;
    int m_w;
    bool m_hover = false;
};

/** Büyük tuval kartı (Tuvallerim ızgarası): önizleme, ad, tür ve boyut, menü. */
class CanvasGridCard : public QWidget {
    Q_OBJECT
public:
    CanvasGridCard(const QString &name, const QString &line1, const QString &line2, DemoArt::Kind art, const QString &kindIcon,
                   const QColor &tint, QWidget *parent = nullptr);
signals:
    void clicked();
protected:
    void paintEvent(QPaintEvent *) override;
    void enterEvent(QEnterEvent *) override { m_hover = true; update(); }
    void leaveEvent(QEvent *) override { m_hover = false; update(); }
    void mouseReleaseEvent(QMouseEvent *) override { emit clicked(); }
    QSize sizeHint() const override { return {220, 280}; }
private:
    QString m_name, m_l1, m_l2, m_icon;
    QColor m_tint;
    DemoArt::Kind m_art;
    bool m_hover = false;
};

/** Tuval kartı (mobil Tuvallerim ızgarası): beyaz önizleme, altında ad ve bilgi satırı. */
class CanvasTile : public QWidget {
    Q_OBJECT
public:
    CanvasTile(const QString &name, const QString &meta, DemoArt::Kind art, QWidget *parent = nullptr);
    bool hasHeightForWidth() const override { return true; }
    int heightForWidth(int w) const override { return int(w * 1.42) + 44; }
    QSize sizeHint() const override { return {176, heightForWidth(176)}; }
signals:
    void clicked();
protected:
    void paintEvent(QPaintEvent *) override;
    void enterEvent(QEnterEvent *) override { m_hover = true; update(); }
    void leaveEvent(QEvent *) override { m_hover = false; update(); }
    void mouseReleaseEvent(QMouseEvent *) override { emit clicked(); }
private:
    QString m_name, m_meta;
    DemoArt::Kind m_art;
    bool m_hover = false;
};

/** Yatay kaydırılan satır (LazyRow karşılığı); fare tekerleği yatay kaydırır. */
QWidget *hScroll(QHBoxLayout *row);

/** Akışkan ızgara: genişliğe göre sütun sayısı değişir. */
class FlowGrid : public QWidget {
public:
    explicit FlowGrid(int cellWidth, int spacing = 16, QWidget *parent = nullptr);
    void addCell(QWidget *w);
    QSize sizeHint() const override;
    bool hasHeightForWidth() const override { return true; }
    int heightForWidth(int w) const override;
protected:
    void resizeEvent(QResizeEvent *) override;
private:
    int layoutCells(int width, bool apply) const;
    QList<QWidget *> m_cells;
    int m_cellW, m_spacing;
};
