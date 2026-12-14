#include "Chrome.h"

#include <QApplication>
#include <QHBoxLayout>
#include <QLabel>
#include <QMouseEvent>
#include <QPainter>
#include <QPainterPath>
#include <QVBoxLayout>
#include <QLocale>
#include <QWindow>

#include "Icons.h"
#include "NeuWidgets.h"
#include "Theme.h"

// ------------------------------------------------------------------ TopTile

TopTile::TopTile(const QString &icon, const QString &text, QWidget *parent) : QAbstractButton(parent), m_icon(icon) {
    setText(text);
    setCursor(Qt::PointingHandCursor);
    setAttribute(Qt::WA_Hover);
    setToolTip(text);
    connect(this, &QAbstractButton::clicked, this, [this] {
        if (!m_menu) return;
        m_menu->popup(mapToGlobal(QPoint(0, height() + 4)));
    });
}

QSize TopTile::sizeHint() const {
    const int tw = QFontMetrics(Theme::font(11, QFont::Medium)).horizontalAdvance(text()) + (m_menu ? 12 : 0);
    return {qMax(54, tw + 14), 58};
}

void TopTile::paintEvent(QPaintEvent *) {
    QPainter p(this);
    p.setRenderHint(QPainter::Antialiasing);
    const QRectF r = QRectF(rect()).adjusted(1, 3, -1, -3);
    const bool sel = isCheckable() && isChecked();
    const bool open = m_menu && m_menu->isVisible();
    if (sel || open) {
        Neu::Style s;
        s.inset = true;
        Neu::paintSurface(p, r, 16, s);
    } else if (underMouse()) {
        p.setPen(Qt::NoPen);
        p.setBrush(Theme::withAlpha(Theme::content, 0.06));
        p.drawRoundedRect(r, 16, 16);
    }
    const QColor fg = !isEnabled() ? Theme::withAlpha(Theme::contentMuted, 0.5)
                    : (sel || open) ? Theme::accent
                    : m_tint.isValid() ? m_tint : Theme::content;
    p.drawPixmap(QPointF(width() / 2.0 - 11, 8), Icons::pixmap(m_icon, fg, 22));
    if (m_dot.isValid()) {
        p.setPen(QPen(Theme::background, 2));
        p.setBrush(m_dot);
        p.drawEllipse(QPointF(width() / 2.0 + 11, 10), 4.5, 4.5);
    }
    p.setPen((sel || open) ? Theme::accent : Theme::contentMuted);
    p.setFont(Theme::font(11, (sel || open) ? QFont::DemiBold : QFont::Medium));
    const QFontMetrics fm(p.font());
    const int tw = fm.horizontalAdvance(text());
    const int total = tw + (m_menu ? 12 : 0);
    const int x = (width() - total) / 2;
    p.drawText(QRect(x, 34, tw + 2, 16), Qt::AlignVCenter | Qt::AlignLeft, text());
    if (m_menu) p.drawPixmap(x + tw + 1, 36, Icons::pixmap("expand_more", p.pen().color(), 12));
}

// ------------------------------------------------------------------ menüler

QMenu *themedMenu(QWidget *parent) {
    auto *m = new QMenu(parent);
    m->setWindowFlags(m->windowFlags() | Qt::FramelessWindowHint | Qt::NoDropShadowWindowHint);
    m->setAttribute(Qt::WA_TranslucentBackground);
    m->setFont(Theme::font(13));
    m->setStyleSheet(QString(
        "QMenu{background:%1;border:1px solid %2;border-radius:16px;padding:8px 6px;}"
        "QMenu::item{padding:8px 26px 8px 12px;border-radius:10px;color:%3;margin:1px 2px;}"
        "QMenu::item:selected{background:%4;color:%5;}"
        "QMenu::item:disabled{color:%6;}"
        "QMenu::icon{padding-left:10px;}"
        "QMenu::separator{height:1px;background:%2;margin:6px 10px;}"
        "QMenu::indicator{width:16px;height:16px;left:8px;}"
        "QMenu::right-arrow{width:10px;height:10px;}")
        .arg(Theme::hex(Theme::background), Theme::outlineStrong().name(QColor::HexArgb), Theme::hex(Theme::content),
             Theme::withAlpha(Theme::accent, 0.12).name(QColor::HexArgb), Theme::hex(Theme::accent),
             Theme::withAlpha(Theme::contentMuted, 0.6).name(QColor::HexArgb)));
    return m;
}

QAction *menuItem(QMenu *m, const QString &icon, const QString &text, const QString &shortcut) {
    QAction *a = m->addAction(icon.isEmpty() ? QIcon() : Icons::icon(icon, Theme::content, 18), text);
    if (!shortcut.isEmpty()) a->setShortcut(QKeySequence(shortcut));
    a->setShortcutVisibleInContextMenu(true);
    return a;
}

QAction *menuToggle(QMenu *m, const QString &icon, const QString &text, bool on) {
    Q_UNUSED(icon);  // işaretli eylemde simge yerine onay kutusu görünür
    QAction *a = m->addAction(text);
    a->setCheckable(true);
    a->setChecked(on);
    return a;
}

void menuSection(QMenu *m, const QString &title) {
    QAction *a = m->addAction(QLocale(QLocale::Turkish).toUpper(title));
    a->setEnabled(false);
    a->setFont(Theme::font(10, QFont::Bold));
}

// ------------------------------------------------------------------ pencere düğmeleri

namespace {
class CaptionButton : public QAbstractButton {
public:
    CaptionButton(const QString &icon, bool close) : m_icon(icon), m_close(close) {
        setFixedSize(44, 36);
        setAttribute(Qt::WA_Hover);
        setFocusPolicy(Qt::NoFocus);
    }
    void setIconName(const QString &n) { m_icon = n; update(); }
protected:
    void paintEvent(QPaintEvent *) override {
        QPainter p(this);
        p.setRenderHint(QPainter::Antialiasing);
        if (underMouse()) {
            p.setPen(Qt::NoPen);
            p.setBrush(m_close ? QColor(0xD1, 0x4B, 0x4B) : Theme::withAlpha(Theme::content, 0.08));
            p.drawRoundedRect(QRectF(rect()).adjusted(2, 2, -2, -2), 12, 12);
        }
        const QColor fg = m_close && underMouse() ? QColor(Qt::white) : Theme::content;
        p.drawPixmap(width() / 2 - 9, height() / 2 - 9, Icons::pixmap(m_icon, fg, 18));
    }
    void enterEvent(QEnterEvent *) override { update(); }
    void leaveEvent(QEvent *) override { update(); }
private:
    QString m_icon;
    bool m_close;
};
}  // namespace

WindowButtons::WindowButtons(QWidget *window, bool dialog) : m_win(window) {
    auto *h = new QHBoxLayout(this);
    h->setContentsMargins(0, 0, 0, 0);
    h->setSpacing(2);
    if (!dialog) {
        auto *min = new CaptionButton("remove", false);
        min->setToolTip("Simge durumuna küçült");
        connect(min, &QAbstractButton::clicked, window, [window] { window->showMinimized(); });
        h->addWidget(min);
        auto *max = new CaptionButton("check_box_outline_blank", false);
        max->setToolTip("Ekranı kapla");
        connect(max, &QAbstractButton::clicked, window, [this, window] {
            window->isMaximized() ? window->showNormal() : window->showMaximized();
            syncState();
        });
        h->addWidget(max);
        m_max = max;
    }
    auto *close = new CaptionButton("close", true);
    close->setToolTip("Kapat");
    connect(close, &QAbstractButton::clicked, window, &QWidget::close);
    h->addWidget(close);
}

void WindowButtons::syncState() {
    if (auto *b = static_cast<CaptionButton *>(m_max)) {
        b->setIconName(m_win->isMaximized() ? "filter_none" : "check_box_outline_blank");
        b->setToolTip(m_win->isMaximized() ? "Önceki boyut" : "Ekranı kapla");
    }
}

// ------------------------------------------------------------------ başlık çubuğu

TitleBar::TitleBar(QWidget *window) : m_win(window) {
    setFixedHeight(70);
    m_row = new QHBoxLayout(this);
    m_row->setContentsMargins(12, 4, 8, 4);
    m_row->setSpacing(6);
    m_buttons = new WindowButtons(window);
    m_row->addWidget(m_buttons, 0, Qt::AlignTop);
}

void TitleBar::setContent(QWidget *w) {
    if (m_content == w) return;
    if (m_content) { m_row->removeWidget(m_content); m_content->hide(); }
    m_content = w;
    if (w) { m_row->insertWidget(0, w, 1); w->show(); }
}

void TitleBar::mousePressEvent(QMouseEvent *e) {
    if (e->button() == Qt::LeftButton && m_win->windowHandle()) m_win->windowHandle()->startSystemMove();
}

void TitleBar::mouseDoubleClickEvent(QMouseEvent *e) {
    if (e->button() != Qt::LeftButton) return;
    m_win->isMaximized() ? m_win->showNormal() : m_win->showMaximized();
    m_buttons->syncState();
}

void TitleBar::paintEvent(QPaintEvent *) {
    QPainter p(this);
    p.fillRect(rect(), Theme::background);
    p.setPen(Theme::outline());
    p.drawLine(0, height() - 1, width(), height() - 1);
}

// ------------------------------------------------------------------ kenardan boyutlandırma

EdgeResizer::EdgeResizer(QWidget *window, int margin) : QObject(window), m_win(window), m_margin(margin) {
    qApp->installEventFilter(this);
}

Qt::Edges EdgeResizer::edgesAt(const QPoint &g) const {
    if (m_win->isMaximized() || m_win->isFullScreen()) return {};
    const QRect r = m_win->frameGeometry();
    if (!r.adjusted(-1, -1, 1, 1).contains(g)) return {};
    Qt::Edges e;
    if (g.x() <= r.left() + m_margin) e |= Qt::LeftEdge;
    if (g.x() >= r.right() - m_margin) e |= Qt::RightEdge;
    if (g.y() <= r.top() + m_margin) e |= Qt::TopEdge;
    if (g.y() >= r.bottom() - m_margin) e |= Qt::BottomEdge;
    return e;
}

bool EdgeResizer::eventFilter(QObject *o, QEvent *e) {
    if (e->type() != QEvent::MouseMove && e->type() != QEvent::MouseButtonPress && e->type() != QEvent::HoverMove) return false;
    auto *w = qobject_cast<QWidget *>(o);
    if (!w || w->window() != m_win) return false;
    QPoint g;
    if (e->type() == QEvent::HoverMove) g = w->mapToGlobal(static_cast<QHoverEvent *>(e)->position().toPoint());
    else g = static_cast<QMouseEvent *>(e)->globalPosition().toPoint();
    const Qt::Edges ed = edgesAt(g);
    if (e->type() == QEvent::MouseButtonPress) {
        if (ed && static_cast<QMouseEvent *>(e)->button() == Qt::LeftButton && m_win->windowHandle()) {
            m_win->windowHandle()->startSystemResize(ed);
            return true;
        }
        return false;
    }
    if (static_cast<QMouseEvent *>(e)->buttons() != Qt::NoButton && e->type() == QEvent::MouseMove) return false;
    Qt::CursorShape shape = Qt::ArrowCursor;
    if ((ed & Qt::LeftEdge && ed & Qt::TopEdge) || (ed & Qt::RightEdge && ed & Qt::BottomEdge)) shape = Qt::SizeFDiagCursor;
    else if ((ed & Qt::RightEdge && ed & Qt::TopEdge) || (ed & Qt::LeftEdge && ed & Qt::BottomEdge)) shape = Qt::SizeBDiagCursor;
    else if (ed & (Qt::LeftEdge | Qt::RightEdge)) shape = Qt::SizeHorCursor;
    else if (ed & (Qt::TopEdge | Qt::BottomEdge)) shape = Qt::SizeVerCursor;
    if (ed && !m_cursorSet) { QApplication::setOverrideCursor(shape); m_cursorSet = true; }
    else if (ed && m_cursorSet) QApplication::changeOverrideCursor(shape);
    else if (!ed && m_cursorSet) { QApplication::restoreOverrideCursor(); m_cursorSet = false; }
    return false;
}

// ------------------------------------------------------------------ temalı pencere

ThemedDialog::ThemedDialog(QWidget *parent, const QString &icon, const QString &title, const QString &subtitle) : QDialog(parent) {
    setWindowFlags(Qt::Dialog | Qt::FramelessWindowHint);
    setAttribute(Qt::WA_TranslucentBackground);
    setWindowTitle(title);
    m_root = new QVBoxLayout(this);
    m_root->setContentsMargins(10, 10, 10, 10);
    m_root->setSpacing(0);
    auto *head = new QWidget;
    auto *hh = new QHBoxLayout(head);
    hh->setContentsMargins(18, 14, 10, 8);
    hh->setSpacing(12);
    hh->addWidget(tintedCircle(icon, Theme::accent, 40, 22));
    auto *tc = new QVBoxLayout;
    tc->setSpacing(0);
    tc->addWidget(label(title, 17, QFont::DemiBold, Theme::content));
    if (!subtitle.isEmpty()) {
        auto *s = label(subtitle, 12, QFont::Normal, Theme::contentMuted);
        s->setWordWrap(true);
        tc->addWidget(s);
    }
    hh->addLayout(tc, 1);
    hh->addWidget(new WindowButtons(this, true), 0, Qt::AlignTop);
    m_root->addWidget(head);
    auto *bodyW = new QWidget;
    m_body = new QVBoxLayout(bodyW);
    m_body->setContentsMargins(22, 6, 22, 18);
    m_body->setSpacing(12);
    m_root->addWidget(bodyW, 1);
}

QHBoxLayout *ThemedDialog::footer() {
    if (!m_footer) {
        m_footer = new QHBoxLayout;
        m_footer->setContentsMargins(22, 0, 22, 18);
        m_footer->setSpacing(10);
        m_footer->addStretch();
        m_root->addLayout(m_footer);
    }
    return m_footer;
}

void ThemedDialog::paintEvent(QPaintEvent *) {
    QPainter p(this);
    p.setRenderHint(QPainter::Antialiasing);
    const QRectF r = QRectF(rect()).adjusted(10, 10, -10, -10);
    for (int i = 10; i >= 1; --i) {  // yumuşak gölge
        p.setPen(Qt::NoPen);
        p.setBrush(QColor(0x2C, 0x35, 0x47, 3 + (10 - i)));
        p.drawRoundedRect(r.adjusted(-i * 0.8, -i * 0.5, i * 0.8, i * 1.1), 26 + i, 26 + i);
    }
    QPainterPath path;
    path.addRoundedRect(r, 26, 26);
    p.fillPath(path, Theme::background);
    p.setPen(QPen(Theme::outlineStrong(), 1));
    p.drawPath(path);
}

void ThemedDialog::mousePressEvent(QMouseEvent *e) {
    if (e->button() == Qt::LeftButton && e->position().y() < 70 && windowHandle()) windowHandle()->startSystemMove();
}

// ------------------------------------------------------------------ taşınabilir panel

FloatPanel::FloatPanel(QWidget *parent, int radius) : QWidget(parent), m_radius(radius) {}

void FloatPanel::addHandle(QWidget *handle) {
    handle->installEventFilter(this);
    handle->setCursor(Qt::SizeAllCursor);
    handle->setToolTip("Paneli taşımak için sürükle · çift tıkla: yerine koy");
}

void FloatPanel::placeDefault(const QRect &r) {
    if (!m_moved) { setGeometry(r); return; }
    resize(r.size());
    if (QWidget *p = parentWidget()) {
        QPoint pos = this->pos();
        pos.setX(qBound(0, pos.x(), qMax(0, p->width() - width())));
        pos.setY(qBound(0, pos.y(), qMax(0, p->height() - height())));
        move(pos);
    }
}

bool FloatPanel::eventFilter(QObject *, QEvent *e) {
    switch (e->type()) {
    case QEvent::MouseButtonPress: {
        auto *me = static_cast<QMouseEvent *>(e);
        if (me->button() != Qt::LeftButton) return false;
        m_dragging = true;
        m_grab = me->globalPosition().toPoint() - pos();
        raise();
        return true;
    }
    case QEvent::MouseMove: {
        if (!m_dragging) return false;
        auto *me = static_cast<QMouseEvent *>(e);
        QPoint np = me->globalPosition().toPoint() - m_grab;
        if (QWidget *p = parentWidget()) {
            np.setX(qBound(0, np.x(), qMax(0, p->width() - width())));
            np.setY(qBound(0, np.y(), qMax(0, p->height() - height())));
        }
        // başka bir panelin üstüne binmesin: çakışırsa yalnız eksenlerden biri boyunca kaydırmayı dene
        auto clash = [this](const QPoint &at) {
            const QRect r(at, size());
            for (QObject *o : parentWidget() ? parentWidget()->children() : QObjectList{})
                if (auto *s = qobject_cast<FloatPanel *>(o); s && s != this && s->isVisible() && s->geometry().adjusted(-4, -4, 4, 4).intersects(r))
                    return true;
            return false;
        };
        if (clash(np) && !clash(pos())) {
            if (!clash(QPoint(np.x(), pos().y()))) np.setY(pos().y());
            else if (!clash(QPoint(pos().x(), np.y()))) np.setX(pos().x());
            else return true;
        }
        move(np);
        m_moved = true;
        emit dragged();
        return true;
    }
    case QEvent::MouseButtonRelease:
        if (!m_dragging) return false;
        m_dragging = false;
        return true;
    case QEvent::MouseButtonDblClick:
        m_moved = false;
        emit dragged();
        return true;
    default:
        return false;
    }
}

void FloatPanel::paintEvent(QPaintEvent *) {
    QPainter p(this);
    p.setRenderHint(QPainter::Antialiasing);
    Neu::Style s;
    Neu::paintSurface(p, QRectF(rect()).adjusted(0.5, 0.5, -0.5, -0.5), qMin<qreal>(m_radius, qMin(width(), height()) / 2.0), s);
}

QLabel *gripLabel(bool horizontal) {
    auto *l = new QLabel;
    QPixmap pm = Icons::pixmap("drag_indicator", Theme::contentMuted, 20);
    if (horizontal) pm = pm.transformed(QTransform().rotate(90));
    l->setPixmap(pm);
    l->setAlignment(Qt::AlignCenter);
    l->setFixedSize(horizontal ? 36 : 22, horizontal ? 18 : 36);
    return l;
}
