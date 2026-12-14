#include "Widgets2.h"

#include <QHBoxLayout>
#include <QPainter>
#include <QPainterPath>
#include <QScrollArea>
#include <QScrollBar>
#include <QWheelEvent>

#include "I18n.h"
#include "Icons.h"
#include "NeuWidgets.h"
#include "Theme.h"

WhitePill::WhitePill(const QString &text, const QString &icon, QWidget *parent) : QAbstractButton(parent), m_icon(icon) {
    setText(text);
    setCursor(Qt::PointingHandCursor);
}

QSize WhitePill::sizeHint() const {
    QFontMetrics fm(Theme::font(14, QFont::DemiBold));
    return {fm.horizontalAdvance(text()) + 32 + (m_icon.isEmpty() ? 0 : 24), 38};
}

void WhitePill::paintEvent(QPaintEvent *) {
    QPainter p(this);
    p.setRenderHint(QPainter::Antialiasing);
    QPainterPath path;
    path.addRoundedRect(QRectF(rect()), height() / 2.0, height() / 2.0);
    p.fillPath(path, underMouse() ? QColor(0xF3, 0xF1, 0xFF) : QColor(Qt::white));
    const bool rtl = isRightToLeft();
    int x = 16;
    if (!m_icon.isEmpty()) {
        p.drawPixmap(rtl ? width() - 16 - 18 : x, (height() - 18) / 2, Icons::pixmap(m_icon, Theme::gradientStart, 18));
        x += 24;
    }
    p.setFont(Theme::font(14, QFont::DemiBold));
    p.setPen(Theme::gradientStart);
    const QRect tr = rtl ? QRect(16, 0, width() - x - 16, height()) : QRect(x, 0, width() - x, height());
    p.drawText(tr, Qt::AlignVCenter | Qt::AlignAbsolute | (rtl ? Qt::AlignRight : Qt::AlignLeft), text());
}

MiniCanvasCard::MiniCanvasCard(const QString &name, const QString &subtitle, DemoArt::Kind art, int width, QWidget *parent)
    : QWidget(parent), m_name(I18n::tr(name)), m_sub(I18n::tr(subtitle)), m_art(art), m_w(width) {
    setFixedSize(width, width + 48);
    setCursor(Qt::PointingHandCursor);
    setToolTip(name);
}

void MiniCanvasCard::paintEvent(QPaintEvent *) {
    QPainter p(this);
    p.setRenderHint(QPainter::Antialiasing);
    const QRectF sq(0.5, 0.5, m_w - 1, m_w - 1);
    Neu::Style st;
    st.inset = m_hover;
    Neu::paintSurface(p, sq, 22, st);
    const QRectF in = sq.adjusted(8, 8, -8, -8);
    QPainterPath clip;
    clip.addRoundedRect(in, 14, 14);
    p.save();
    p.setClipPath(clip);
    p.fillRect(in, Qt::white);
    p.drawPixmap(in.toRect(), DemoArt::thumbnail(m_art, in.size().toSize()));
    p.restore();
    p.setPen(Theme::content);
    p.setFont(Theme::font(14, QFont::Medium));
    QFontMetrics fm(p.font());
    p.drawText(QRect(4, m_w + 6, m_w - 8, 20), Qt::AlignLeft | Qt::AlignVCenter, fm.elidedText(m_name, Qt::ElideRight, m_w - 8));
    p.setPen(Theme::contentMuted);
    p.setFont(Theme::font(11));
    QFontMetrics fm2(p.font());
    p.drawText(QRect(4, m_w + 26, m_w - 8, 18), Qt::AlignLeft | Qt::AlignVCenter, fm2.elidedText(m_sub, Qt::ElideRight, m_w - 8));
}

CanvasGridCard::CanvasGridCard(const QString &name, const QString &line1, const QString &line2, DemoArt::Kind art, const QString &kindIcon,
                               const QColor &tint, QWidget *parent)
    : QWidget(parent), m_name(name), m_l1(line1), m_l2(line2), m_icon(kindIcon), m_tint(tint), m_art(art) {
    setCursor(Qt::PointingHandCursor);
    setMinimumSize(200, 270);
}

void CanvasGridCard::paintEvent(QPaintEvent *) {
    QPainter p(this);
    p.setRenderHint(QPainter::Antialiasing);
    const QRectF r = QRectF(rect()).adjusted(0.5, 0.5, -0.5, -0.5);
    Neu::Style st;
    st.inset = m_hover;
    Neu::paintSurface(p, r, 22, st);
    const qreal tw = r.width() - 20;
    const QRectF thumb(r.left() + 10, r.top() + 10, tw, r.height() - 86);
    QPainterPath clip;
    clip.addRoundedRect(thumb, 14, 14);
    p.save();
    p.setClipPath(clip);
    p.fillRect(thumb, Qt::white);
    p.drawPixmap(thumb.toRect(), DemoArt::thumbnail(m_art, thumb.size().toSize()));
    p.restore();
    p.setPen(Theme::withAlpha(Theme::content, 0.10));
    p.setBrush(Qt::NoBrush);
    p.drawPath(clip);
    // tür rozeti
    const QRectF badge(thumb.left() + 8, thumb.top() + 8, 28, 28);
    p.setPen(Qt::NoPen);
    p.setBrush(Qt::white);
    p.drawEllipse(badge);
    p.setBrush(Theme::withAlpha(m_tint, 0.16));
    p.drawEllipse(badge);
    p.drawPixmap(badge.adjusted(6, 6, -6, -6).toRect(), Icons::pixmap(m_icon, m_tint, 16));
    const int ty = int(thumb.bottom()) + 10;
    p.setPen(Theme::content);
    p.setFont(Theme::font(15, QFont::DemiBold));
    QFontMetrics fm(p.font());
    p.drawText(QRect(int(r.left()) + 14, ty, int(r.width()) - 52, 22), Qt::AlignLeft | Qt::AlignVCenter,
               fm.elidedText(m_name, Qt::ElideRight, int(r.width()) - 52));
    p.drawPixmap(int(r.right()) - 34, ty + 1, Icons::pixmap("more_vert", Theme::contentMuted, 20));
    p.setPen(Theme::contentMuted);
    p.setFont(Theme::font(12));
    p.drawText(QRect(int(r.left()) + 14, ty + 24, int(r.width()) - 28, 18), Qt::AlignLeft | Qt::AlignVCenter, m_l1);
    p.drawText(QRect(int(r.left()) + 14, ty + 42, int(r.width()) - 28, 18), Qt::AlignLeft | Qt::AlignVCenter, m_l2);
}

CanvasTile::CanvasTile(const QString &name, const QString &meta, DemoArt::Kind art, QWidget *parent)
    : QWidget(parent), m_name(I18n::tr(name)), m_meta(I18n::tr(meta)), m_art(art) {
    setCursor(Qt::PointingHandCursor);
    setToolTip(name);
}

void CanvasTile::paintEvent(QPaintEvent *) {
    QPainter p(this);
    p.setRenderHint(QPainter::Antialiasing);
    const QRectF thumb(0.5, 0.5, width() - 1, height() - 44);
    QPainterPath path;
    path.addRoundedRect(thumb, 14, 14);
    p.fillPath(path, Qt::white);
    p.save();
    p.setClipPath(path);
    const QPixmap pm = DemoArt::thumbnail(m_art, thumb.size().toSize());
    p.drawPixmap(thumb.toRect(), pm);
    p.restore();
    p.setPen(QPen(m_hover ? Theme::accent : Theme::outline(), m_hover ? 2 : 1));
    p.setBrush(Qt::NoBrush);
    p.drawPath(path);
    p.setPen(Theme::content);
    p.setFont(Theme::font(14, QFont::Medium));
    QFontMetrics fm(p.font());
    p.drawText(QRect(4, height() - 40, width() - 8, 20), Qt::AlignLeft | Qt::AlignVCenter, fm.elidedText(m_name, Qt::ElideRight, width() - 8));
    p.setPen(Theme::contentMuted);
    p.setFont(Theme::font(11));
    QFontMetrics fm2(p.font());
    p.drawText(QRect(4, height() - 20, width() - 8, 16), Qt::AlignLeft | Qt::AlignVCenter, fm2.elidedText(m_meta, Qt::ElideRight, width() - 8));
}

namespace {
class HScrollArea : public QScrollArea {
public:
    using QScrollArea::QScrollArea;
protected:
    void wheelEvent(QWheelEvent *e) override {
        QScrollBar *bar = horizontalScrollBar();
        if (bar->maximum() == 0) { e->ignore(); return; }
        const int d = e->angleDelta().x() != 0 ? e->angleDelta().x() : e->angleDelta().y();
        bar->setValue(bar->value() - d);
        e->accept();
    }
};
}  // namespace

QWidget *hScroll(QHBoxLayout *row) {
    auto *inner = new QWidget;
    inner->setLayout(row);
    row->setContentsMargins(1, 1, 1, 10);
    auto *area = new HScrollArea;
    area->setWidget(inner);
    area->setWidgetResizable(true);
    area->setFrameShape(QFrame::NoFrame);
    area->setVerticalScrollBarPolicy(Qt::ScrollBarAlwaysOff);
    area->setHorizontalScrollBarPolicy(Qt::ScrollBarAsNeeded);
    area->setFixedHeight(inner->sizeHint().height() + 12);
    area->setStyleSheet("QScrollArea{background:transparent;} QScrollArea>QWidget>QWidget{background:transparent;}");
    return area;
}

FlowGrid::FlowGrid(int cellWidth, int spacing, QWidget *parent) : QWidget(parent), m_cellW(cellWidth), m_spacing(spacing) {
    QSizePolicy sp(QSizePolicy::Preferred, QSizePolicy::Preferred);
    sp.setHeightForWidth(true);
    setSizePolicy(sp);
}

void FlowGrid::addCell(QWidget *w) {
    w->setParent(this);
    m_cells << w;
    w->show();
    updateGeometry();
}

QSize FlowGrid::sizeHint() const { return {m_cellW * 3 + m_spacing * 2, heightForWidth(m_cellW * 3 + m_spacing * 2)}; }

int FlowGrid::heightForWidth(int w) const { return layoutCells(w, false); }

void FlowGrid::resizeEvent(QResizeEvent *) {
    const int h = layoutCells(width(), true);
    if (h != height()) setMinimumHeight(h);
}

int FlowGrid::layoutCells(int width, bool apply) const {
    if (m_cells.isEmpty()) return 0;
    const int cols = qMax(1, (width + m_spacing) / (m_cellW + m_spacing));
    const int cw = qMin((width - (cols - 1) * m_spacing) / cols, m_cellW + m_cellW / 6);
    int y = 0, rowH = 0;
    for (int i = 0; i < m_cells.size(); ++i) {
        const int c = i % cols;
        if (c == 0 && i > 0) { y += rowH + m_spacing; rowH = 0; }
        QWidget *w = m_cells[i];
        const int h = w->hasHeightForWidth() ? w->heightForWidth(cw) : qMax(w->sizeHint().height(), w->minimumHeight());
        if (apply) w->setGeometry(c * (cw + m_spacing), y, cw, h);
        rowH = qMax(rowH, h);
    }
    return y + rowH;
}
