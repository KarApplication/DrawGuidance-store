#include "NeuWidgets.h"

#include <QEnterEvent>
#include <QMouseEvent>
#include <QPainter>
#include <QPainterPath>

#include "Icons.h"
#include "Theme.h"

namespace Neu {
static QColor over(const QColor &top, const QColor &bottom) {
    const double a = top.alphaF();
    return QColor::fromRgbF(top.redF() * a + bottom.redF() * (1 - a), top.greenF() * a + bottom.greenF() * (1 - a),
                            top.blueF() * a + bottom.blueF() * (1 - a));
}

void paintSurface(QPainter &p, const QRectF &r0, qreal radius, const Style &s) {
    const QColor base = s.fill.isValid() ? s.fill : Theme::background;
    QColor fill = base;
    QColor border = Theme::outline();
    qreal bw = 1.0;
    if (s.selected) {
        fill = over(Theme::withAlpha(Theme::accent, 0.10), base);
        border = Theme::accent;
        bw = 1.5;
    } else if (s.inset) {
        fill = over(Theme::withAlpha(Theme::content, 0.05), base);
        border = Theme::outlineStrong();
    }
    p.save();
    p.setRenderHint(QPainter::Antialiasing);
    const QRectF r = r0.adjusted(bw / 2, bw / 2, -bw / 2, -bw / 2);
    const qreal rad = qMin(radius, qMin(r.width(), r.height()) / 2);
    p.setBrush(fill);
    if (s.outlined) p.setPen(QPen(border, bw)); else p.setPen(Qt::NoPen);
    p.drawRoundedRect(r, rad, rad);
    p.restore();
}
}  // namespace Neu

// ---------- NeuSurface
NeuSurface::NeuSurface(QWidget *parent, int radius) : QFrame(parent), m_radius(radius) {
    setAttribute(Qt::WA_Hover);
}

void NeuSurface::setClickable(bool v) {
    m_clickable = v;
    setCursor(v ? Qt::PointingHandCursor : Qt::ArrowCursor);
}

void NeuSurface::paintEvent(QPaintEvent *) {
    QPainter p(this);
    Neu::Style s;
    s.inset = m_inset || (m_clickable && (m_down || m_hover));
    s.selected = m_selected;
    s.outlined = m_outlined;
    s.fill = m_fill;
    Neu::paintSurface(p, rect(), m_radius, s);
}

void NeuSurface::enterEvent(QEnterEvent *) { m_hover = true; if (m_clickable) update(); }
void NeuSurface::leaveEvent(QEvent *) { m_hover = false; m_down = false; if (m_clickable) update(); }
void NeuSurface::mousePressEvent(QMouseEvent *e) {
    if (m_clickable && e->button() == Qt::LeftButton) { m_down = true; update(); e->accept(); return; }
    QFrame::mousePressEvent(e);
}
void NeuSurface::mouseReleaseEvent(QMouseEvent *e) {
    if (m_clickable && m_down) {
        m_down = false;
        update();
        if (rect().contains(e->position().toPoint())) emit clicked();
        e->accept();
        return;
    }
    QFrame::mouseReleaseEvent(e);
}

// ---------- NeuButton
NeuButton::NeuButton(const QString &text, const QString &icon, Kind kind, QWidget *parent)
    : QAbstractButton(parent), m_icon(icon), m_kind(kind), m_height(kind == Chip ? 38 : 44) {
    setText(text);
    setCursor(Qt::PointingHandCursor);
    setFont(Theme::font(kind == Chip ? 13 : 14, QFont::Medium));
    setAttribute(Qt::WA_Hover);
    if (kind == Chip) setCheckable(true);
}

QSize NeuButton::sizeHint() const {
    const QFontMetrics fm(font());
    int w = (m_kind == Chip ? 28 : 36) + fm.horizontalAdvance(text());
    if (!m_icon.isEmpty()) w += (m_kind == Chip ? 22 : 26) - (text().isEmpty() ? 8 : 0);
    if (!m_badge.isEmpty()) w += QFontMetrics(Theme::font(10, QFont::DemiBold)).horizontalAdvance(m_badge) + 18;
    return {w, m_height};
}

void NeuButton::paintEvent(QPaintEvent *) {
    QPainter p(this);
    p.setRenderHint(QPainter::Antialiasing);
    const bool sel = isCheckable() && isChecked();
    QColor fg = Theme::content;
    Neu::Style s;
    s.inset = isDown() || m_hover;
    s.selected = sel;
    if (m_kind == Primary) fg = Theme::accent;
    if (m_kind == Filled) {
        s.fill = isDown() ? Theme::accent.darker(115) : (m_hover ? Theme::accent.lighter(108) : Theme::accent);
        s.outlined = false;
        s.inset = false;
        fg = Theme::onAccent;
    }
    if (sel) fg = Theme::accent;
    if (!isEnabled()) fg = Theme::withAlpha(Theme::contentMuted, 0.5);
    Neu::paintSurface(p, rect(), height() / 2.0, s);

    const QFontMetrics fm(font());
    const int iconSize = m_kind == Chip ? 16 : 18;
    const int gap = text().isEmpty() ? 0 : (m_kind == Chip ? 6 : 8);
    int badgeW = 0;
    const QFont bf = Theme::font(10, QFont::DemiBold);
    if (!m_badge.isEmpty()) badgeW = QFontMetrics(bf).horizontalAdvance(m_badge) + 12;
    const int contentW = (m_icon.isEmpty() ? 0 : iconSize + gap) + fm.horizontalAdvance(text()) + (badgeW ? badgeW + 6 : 0);
    int x = (width() - contentW) / 2;
    if (!m_icon.isEmpty()) {
        p.drawPixmap(x, (height() - iconSize) / 2, Icons::pixmap(m_icon, fg, iconSize));
        x += iconSize + gap;
    }
    p.setPen(fg);
    p.setFont(font());
    const int tw = fm.horizontalAdvance(text());
    p.drawText(QRect(x, 0, tw + 2, height()), Qt::AlignVCenter | Qt::AlignLeft, text());
    x += tw + 6;
    if (badgeW) {
        QRectF br(x, (height() - 18) / 2.0, badgeW, 18);
        p.setPen(Qt::NoPen);
        p.setBrush(Theme::withAlpha(QColor(0xF5, 0x9E, 0x0B), 0.18));
        p.drawRoundedRect(br, 9, 9);
        p.setPen(QColor(0xB4, 0x53, 0x09));
        p.setFont(bf);
        p.drawText(br, Qt::AlignCenter, m_badge);
    }
}

// ---------- NeuIconButton
NeuIconButton::NeuIconButton(const QString &icon, const QString &tooltip, QWidget *parent, int size)
    : QAbstractButton(parent), m_icon(icon), m_size(size) {
    setToolTip(tooltip);
    setCursor(Qt::PointingHandCursor);
    setAttribute(Qt::WA_Hover);
}

QSize NeuIconButton::sizeHint() const {
    if (m_label.isEmpty()) return {m_size, m_size};
    const QFontMetrics fm(Theme::font(11));
    return {qMax(m_size, fm.horizontalAdvance(m_label) + 8), m_size + 16};
}

void NeuIconButton::paintEvent(QPaintEvent *) {
    QPainter p(this);
    p.setRenderHint(QPainter::Antialiasing);
    const bool sel = isCheckable() && isChecked();
    QColor fg = m_tint.isValid() ? m_tint : (sel ? Theme::accent : Theme::content);
    if (!isEnabled()) fg = Theme::withAlpha(Theme::contentMuted, 0.45);
    const QRect circle((width() - m_size) / 2, 0, m_size, m_size);
    if (!m_plain || sel || m_hover || isDown()) {
        Neu::Style s;
        s.inset = isDown() || m_hover;
        s.selected = sel;
        s.outlined = !m_plain || sel;
        if (m_plain && !sel) s.fill = Theme::withAlpha(Theme::content, 0.06), s.outlined = false;
        Neu::paintSurface(p, circle, m_size / 2.0, s);
    }
    const int is = qRound(m_size * 0.5);
    p.drawPixmap(circle.center().x() - is / 2 + 1, circle.center().y() - is / 2 + 1, Icons::pixmap(m_icon, fg, is));
    if (!m_label.isEmpty()) {
        p.setPen(sel ? Theme::accent : Theme::contentMuted);
        p.setFont(Theme::font(11));
        p.drawText(QRect(0, m_size, width(), 16), Qt::AlignCenter, m_label);
    }
}

// ---------- RailItem
RailItem::RailItem(const QString &icon, const QString &text, QWidget *parent, int height)
    : QAbstractButton(parent), m_icon(icon), m_height(height) {
    setText(text);
    setCheckable(true);
    setCursor(Qt::PointingHandCursor);
    setAttribute(Qt::WA_Hover);
    setToolTip(text);
}

QSize RailItem::sizeHint() const { return {76, m_height}; }

void RailItem::paintEvent(QPaintEvent *) {
    QPainter p(this);
    p.setRenderHint(QPainter::Antialiasing);
    const bool sel = isChecked();
    if (sel || m_hover) {
        Neu::Style s;
        s.inset = true;
        s.outlined = sel;
        if (!sel) s.fill = Theme::withAlpha(Theme::content, 0.04);
        Neu::paintSurface(p, rect().adjusted(2, 2, -2, -2), Theme::fieldRadius, s);
    }
    const QColor fg = sel ? Theme::accent : Theme::contentMuted;
    const int is = 22;
    const int top = (height() - is - 18) / 2;
    p.drawPixmap((width() - is) / 2, top, Icons::pixmap(m_icon, fg, is));
    p.setPen(fg);
    QFont f = Theme::font(11, sel ? QFont::DemiBold : QFont::Medium);
    p.setFont(f);
    const QString t = QFontMetrics(f).elidedText(text(), Qt::ElideRight, width() - 6);
    p.drawText(QRect(0, top + is + 2, width(), 16), Qt::AlignCenter, t);
}

// ---------- yardımcılar
QLabel *sectionTitle(const QString &text, QWidget *parent) {
    auto *l = new QLabel(QLocale(QLocale::Turkish).toUpper(text), parent);
    l->setProperty("dg_src", text);
    l->setProperty("dg_upper", true);
    l->setFont(Theme::font(12, QFont::DemiBold));
    QPalette pal = l->palette();
    pal.setColor(QPalette::WindowText, Theme::contentMuted);
    l->setPalette(pal);
    return l;
}

QLabel *label(const QString &text, int px, int weight, const QColor &color, QWidget *parent) {
    auto *l = new QLabel(text, parent);
    l->setFont(Theme::font(px, weight));
    QPalette pal = l->palette();
    pal.setColor(QPalette::WindowText, color);
    l->setPalette(pal);
    return l;
}

QLabel *soonBadge(QWidget *parent) {
    auto *l = new QLabel("Yakında", parent);
    l->setFont(Theme::font(10, QFont::DemiBold));
    l->setStyleSheet("QLabel{background:rgba(245,158,11,0.18);color:#B45309;border-radius:9px;padding:2px 8px;}");
    l->setToolTip("Premium özellik · Premium abonelik masaüstünde yakında açılacak");
    return l;
}

QLabel *iconLabel(const QString &icon, const QColor &color, int size, QWidget *parent) {
    auto *l = new QLabel(parent);
    l->setPixmap(Icons::pixmap(icon, color, size));
    l->setFixedSize(size, size);
    return l;
}

namespace {
class Circle : public QWidget {
public:
    Circle(const QString &icon, const QColor &tint, int size, int iconSize, QWidget *parent)
        : QWidget(parent), m_icon(icon), m_tint(tint), m_iconSize(iconSize) { setFixedSize(size, size); }
protected:
    void paintEvent(QPaintEvent *) override {
        QPainter p(this);
        p.setRenderHint(QPainter::Antialiasing);
        p.setPen(Qt::NoPen);
        p.setBrush(Theme::withAlpha(m_tint, 0.15));
        p.drawEllipse(rect());
        p.drawPixmap((width() - m_iconSize) / 2, (height() - m_iconSize) / 2, Icons::pixmap(m_icon, m_tint, m_iconSize));
    }
private:
    QString m_icon;
    QColor m_tint;
    int m_iconSize;
};
}  // namespace

QWidget *tintedCircle(const QString &icon, const QColor &tint, int size, int iconSize, QWidget *parent) {
    return new Circle(icon, tint, size, iconSize, parent);
}
