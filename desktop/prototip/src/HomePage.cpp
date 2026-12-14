// Ana sayfa: selamlama, kaldığın yerden devam, Yeni oluştur (tıklanınca genişleyen Basit / Gelişmiş kareleri),
// Bırakıp kapattıkların, En çok vakit geçirdiklerin.
#include <QDateTime>
#include <QGridLayout>
#include <QHBoxLayout>
#include <QLinearGradient>
#include <QPainter>
#include <QPainterPath>
#include <QVariantAnimation>
#include <QVBoxLayout>

#include "Dialogs.h"
#include "I18n.h"
#include "Icons.h"
#include "MainWindow.h"
#include "NeuWidgets.h"
#include "Pages.h"
#include "Theme.h"
#include "Widgets2.h"

namespace {

/** Gradyanlı büyük kart: kaldığın yerden devam. */
class HeroCard : public QWidget {
public:
    HeroCard(MainWindow *w, const SampleCanvas *resume) : m_resume(resume) {
        setCursor(Qt::PointingHandCursor);
        auto *row = new QHBoxLayout(this);
        row->setContentsMargins(26, 22, 22, 22);
        row->setSpacing(18);
        auto *col = new QVBoxLayout;
        col->setSpacing(6);
        const QColor white70 = Theme::withAlpha(Qt::white, 0.8);
        col->addWidget(label("Kaldığın yerden devam et", 13, QFont::DemiBold, white70));
        col->addWidget(label(resume->name, 24, QFont::Bold, Qt::white));
        col->addWidget(label(I18n::tr(kindInfo(resume->kind).name) + " · " + I18n::tr("%1 bıraktın").arg(I18n::tr(resume->leftAgo)) + " · " + I18n::tr(resume->timeSpent), 12, QFont::Normal, white70));
        col->addSpacing(6);
        auto *btns = new QHBoxLayout;
        btns->setSpacing(10);
        auto *btn = new WhitePill("Devam et", "play_arrow");
        btns->addWidget(btn);
        auto *open = new WhitePill("Başka tuval aç", "folder_open");
        btns->addWidget(open);
        btns->addStretch();
        col->addLayout(btns);
        col->addStretch();
        row->addLayout(col, 1);
        m_preview = new QWidget;
        m_preview->setFixedSize(150, 150);
        row->addWidget(m_preview);
        m_open = [w, resume] { w->openEditor(resume->kind, resume->name, resume->art, resume->size); };
        connect(btn, &QAbstractButton::clicked, this, m_open);
        connect(open, &QAbstractButton::clicked, w, [w] { w->openCanvas(); });
        setMinimumHeight(196);
    }
protected:
    void paintEvent(QPaintEvent *) override {
        QPainter p(this);
        p.setRenderHint(QPainter::Antialiasing);
        QPainterPath path;
        path.addRoundedRect(QRectF(rect()), 28, 28);
        QLinearGradient g(rect().topLeft(), rect().bottomRight());
        g.setColorAt(0, Theme::gradientStart);
        g.setColorAt(1, Theme::gradientEnd);
        p.fillPath(path, g);
        if (m_hover) p.fillPath(path, Theme::withAlpha(Qt::white, 0.05));
        const QRectF pr = m_preview->geometry();
        QPainterPath outer;
        outer.addRoundedRect(pr, 20, 20);
        p.fillPath(outer, Theme::withAlpha(Qt::white, 0.18));
        const QRectF inner = pr.adjusted(9, 9, -9, -9);
        QPainterPath in;
        in.addRoundedRect(inner, 14, 14);
        p.fillPath(in, Qt::white);
        p.setClipPath(in);
        p.drawPixmap(inner.toRect(), DemoArt::thumbnail(m_resume->art, inner.size().toSize()));
    }
    void enterEvent(QEnterEvent *) override { m_hover = true; update(); }
    void leaveEvent(QEvent *) override { m_hover = false; update(); }
    void mouseReleaseEvent(QMouseEvent *) override { m_open(); }
private:
    const SampleCanvas *m_resume;
    QWidget *m_preview = nullptr;
    std::function<void()> m_open;
    bool m_hover = false;
};

struct Option { QString icon, title, sentence; QColor tint; std::function<void()> run; };

/** Seçenek karesi: simge, ad, tek cümlelik açıklama. */
class OptionSquare : public QAbstractButton {
public:
    explicit OptionSquare(const Option &o) : m_o(o) {
        m_o.title = I18n::tr(m_o.title);
        m_o.sentence = I18n::tr(m_o.sentence);
        setCursor(Qt::PointingHandCursor);
        setAttribute(Qt::WA_Hover);
        setToolTip(o.title);
        setFixedSize(196, 196);
        connect(this, &QAbstractButton::clicked, this, [this] { if (m_o.run) m_o.run(); });
    }
protected:
    void paintEvent(QPaintEvent *) override {
        QPainter p(this);
        p.setRenderHint(QPainter::Antialiasing);
        const QRectF r = QRectF(rect()).adjusted(0.5, 0.5, -0.5, -0.5);
        Neu::Style s;
        s.selected = underMouse();
        Neu::paintSurface(p, r, 22, s);
        p.setPen(Qt::NoPen);
        p.setBrush(Theme::withAlpha(m_o.tint, 0.16));
        p.drawEllipse(QRectF(18, 18, 52, 52));
        p.drawPixmap(31, 31, Icons::pixmap(m_o.icon, m_o.tint, 26));
        p.drawPixmap(int(r.right()) - 34, 22, Icons::pixmap("arrow_outward", underMouse() ? Theme::accent : Theme::contentMuted, 18));
        p.setPen(Theme::content);
        p.setFont(Theme::font(16, QFont::DemiBold));
        p.drawText(QRectF(18, 84, r.width() - 34, 24), Qt::AlignLeft | Qt::AlignVCenter, m_o.title);
        p.setPen(Theme::contentMuted);
        p.setFont(Theme::font(12));
        p.drawText(QRectF(18, 112, r.width() - 34, 70), Qt::AlignLeft | Qt::AlignTop | Qt::TextWordWrap, m_o.sentence);
    }
    void enterEvent(QEnterEvent *) override { update(); }
    void leaveEvent(QEvent *) override { update(); }
private:
    Option m_o;
};

/** Grup karesi başlığı (tıklanınca genişler / daralır). */
class GroupHeader : public QAbstractButton {
public:
    GroupHeader(const QString &icon, const QString &title, const QString &hint, const QColor &tint, const QStringList &previewIcons)
        : m_icon(icon), m_title(I18n::tr(title)), m_hint(I18n::tr(hint)), m_tint(tint), m_preview(previewIcons) {
        setCursor(Qt::PointingHandCursor);
        setAttribute(Qt::WA_Hover);
    }
    double progress = 0;  // 0: kare, 1: genişlemiş
protected:
    void paintEvent(QPaintEvent *) override {
        QPainter p(this);
        p.setRenderHint(QPainter::Antialiasing);
        const double t = progress;
        const int circle = int(72 - 24 * t);
        const QPointF c0(24, 24);
        p.setPen(Qt::NoPen);
        p.setBrush(Theme::withAlpha(m_tint, 0.16));
        p.drawEllipse(QRectF(c0, QSizeF(circle, circle)));
        const int is = int(36 - 12 * t);
        p.drawPixmap(QPointF(c0.x() + (circle - is) / 2.0, c0.y() + (circle - is) / 2.0), Icons::pixmap(m_icon, m_tint, is));
        // başlık: karede simgenin altında, genişlemişte simgenin yanında
        const QPointF tp = QPointF(24 + (circle + 16) * t, 24 + (circle + 14) * (1 - t));
        p.setPen(Theme::content);
        p.setFont(Theme::font(int(22 - 4 * t), QFont::DemiBold));
        p.drawText(QRectF(tp, QSizeF(width() - tp.x() - 70, 30)), Qt::AlignLeft | Qt::AlignVCenter, m_title);
        p.setPen(Theme::contentMuted);
        p.setFont(Theme::font(13));
        p.drawText(QRectF(tp + QPointF(0, 30), QSizeF(width() - tp.x() - 70, 20)), Qt::AlignLeft | Qt::AlignVCenter, m_hint);
        if (t < 0.5) {  // kare: seçeneklerin küçük simgeleri
            p.setOpacity(1 - t * 2);
            qreal x = 24;
            for (const QString &ic : m_preview) {
                p.setPen(QPen(Theme::outline(), 1));
                p.setBrush(Qt::NoBrush);
                p.drawEllipse(QRectF(x, height() - 58, 34, 34));
                p.drawPixmap(QPointF(x + 8, height() - 50), Icons::pixmap(ic, Theme::contentMuted, 18));
                x += 42;
            }
            p.setOpacity(1);
        }
        const QString chev = t > 0.5 ? "close_fullscreen" : "open_in_full";
        const QRectF cb(width() - 58, 22, 38, 38);
        p.setPen(QPen(underMouse() ? Theme::accent : Theme::outline(), 1));
        p.setBrush(Qt::NoBrush);
        p.drawEllipse(cb);
        p.drawPixmap(QPointF(cb.center().x() - 9, cb.center().y() - 9), Icons::pixmap(chev, underMouse() ? Theme::accent : Theme::content, 18));
    }
    void enterEvent(QEnterEvent *) override { update(); }
    void leaveEvent(QEvent *) override { update(); }
private:
    QString m_icon, m_title, m_hint;
    QColor m_tint;
    QStringList m_preview;
};

/** Bir grup karesi: başlık + (genişleyince) seçenek kareleri. */
class GroupTile : public QWidget {
public:
    GroupTile(const QString &obj, const QString &icon, const QString &title, const QString &hint, const QColor &tint, const QList<Option> &opts) {
        QStringList prev;
        for (const Option &o : opts) prev << o.icon;
        header = new GroupHeader(icon, title, hint, tint, prev);
        header->setObjectName(obj);
        header->setParent(this);
        options = new QWidget(this);
        auto *row = new QHBoxLayout(options);
        row->setContentsMargins(0, 0, 0, 0);
        row->setSpacing(16);
        for (const Option &o : opts) row->addWidget(new OptionSquare(o));
        row->addStretch();
        options->hide();
    }
    void setProgress(double t, bool selected) {
        m_t = t;
        m_sel = selected;
        header->progress = selected ? t : 0;
        options->setVisible(selected && t > 0.55);
        layoutChildren();
        header->update();
        update();
    }
    int expandedHeight() const { return 96 + 196 + 26; }
    GroupHeader *header;
    QWidget *options;
protected:
    void resizeEvent(QResizeEvent *) override { layoutChildren(); }
    void paintEvent(QPaintEvent *) override {
        QPainter p(this);
        p.setRenderHint(QPainter::Antialiasing);
        Neu::Style s;
        s.selected = m_sel && m_t > 0.01;
        Neu::paintSurface(p, QRectF(rect()).adjusted(0.5, 0.5, -0.5, -0.5), 28, s);
    }
private:
    void layoutChildren() {
        const double t = m_sel ? m_t : 0;
        const int hh = int(height() * (1 - t) + 96 * t);
        header->setGeometry(0, 0, width(), qMax(96, hh));
        options->setGeometry(24, 96, width() - 48, 196);
        if (options->isVisible()) options->raise();
    }
    double m_t = 0;
    bool m_sel = false;
};

/** İki grup karesini yerleştirir ve genişleme canlandırmasını yürütür. */
class GroupArea : public QWidget {
public:
    GroupArea(GroupTile *a, GroupTile *b) : m_a(a), m_b(b) {
        a->setParent(this);
        b->setParent(this);
        m_anim = new QVariantAnimation(this);
        m_anim->setDuration(320);
        m_anim->setEasingCurve(QEasingCurve::OutCubic);
        connect(m_anim, &QVariantAnimation::valueChanged, this, [this](const QVariant &v) { m_t = v.toDouble(); relayout(); });
        connect(m_anim, &QVariantAnimation::finished, this, [this] {
            if (m_target == 0) {
                m_open = -1;
                relayout();
                if (m_next != -1) { const int n = m_next; m_next = -1; toggle(n); }
            }
        });
        connect(a->header, &QAbstractButton::clicked, this, [this] { toggle(0); });
        connect(b->header, &QAbstractButton::clicked, this, [this] { toggle(1); });
        setFixedHeight(300);
    }
    void toggle(int which) {
        if (m_open == which) { animateTo(0); return; }
        if (m_open != -1) { m_next = which; animateTo(0); return; }
        m_open = which;
        animateTo(1);
    }
protected:
    void resizeEvent(QResizeEvent *) override { relayout(); }
private:
    void animateTo(double target) {
        m_anim->stop();
        m_target = target;
        m_anim->setStartValue(m_t);
        m_anim->setEndValue(target);
        m_anim->start();
    }
    void relayout() {
        const int W = width(), gap = 16;
        const int sq = qMin((W - gap) / 2, 300);  // kare kenarı
        const int hExp = m_a->expandedHeight();
        const double t = m_open == -1 ? 0 : m_t;
        const int H = int(sq + (hExp - sq) * t);
        if (height() != H) setFixedHeight(H);
        if (m_open == -1) {
            m_a->setGeometry(0, 0, sq, sq);
            m_b->setGeometry(sq + gap, 0, sq, sq);
            m_a->setProgress(0, false);
            m_b->setProgress(0, false);
            m_a->show();
            m_b->show();
            return;
        }
        GroupTile *sel = m_open == 1 ? m_b : m_a;
        GroupTile *oth = m_open == 1 ? m_a : m_b;
        // seçilen kare genişler, öteki daralıp kaybolur
        const int selW = int(sq + (W - sq) * t);
        const int othW = int(sq * (1 - t));
        if (m_open == 0) {
            sel->setGeometry(0, 0, selW, H);
            oth->setGeometry(selW + gap, 0, othW, sq);
        } else {
            const int x = int((sq + gap) * (1 - t));
            oth->setGeometry(0, 0, othW, sq);
            sel->setGeometry(x, 0, selW, H);
        }
        oth->setVisible(othW > 20);
        sel->setProgress(t, true);
        oth->setProgress(0, false);
    }
    GroupTile *m_a, *m_b;
    QVariantAnimation *m_anim;
    double m_t = 0, m_target = 0;
    int m_open = -1, m_next = -1;
};

}  // namespace

QWidget *createHomePage(MainWindow *w) {
    static const QList<SampleCanvas> canvases = sampleCanvases();
    auto *content = new QWidget;
    auto *v = new QVBoxLayout(content);
    v->setContentsMargins(28, 20, 28, 32);
    v->setSpacing(22);

    {
        auto *col = new QVBoxLayout;
        col->setSpacing(2);
        const int hour = QTime::currentTime().hour();
        const QString greeting = hour >= 5 && hour <= 10 ? "Günaydın" : hour > 10 && hour <= 16 ? "İyi günler" : hour > 16 && hour <= 21 ? "İyi akşamlar" : "İyi geceler";
        col->addWidget(label(greeting, 26, QFont::Bold, Theme::content));
        col->addWidget(label("Tekrar hoş geldin. Çizimlerin seni bekliyor.", 14, QFont::Normal, Theme::contentMuted));
        v->addLayout(col);
    }
    v->addWidget(new HeroCard(w, &canvases[0]));

    // Yeni oluştur: genişleyen kareler
    {
        v->addWidget(label("Yeni oluştur", 18, QFont::DemiBold, Theme::content));
        auto practice = [w](bool simple) {
            return [w, simple] {
                showPlaceholder(w, "fitness_center", simple ? "Basit alıştırmalar" : "Alıştırmalar", "Masaüstünde bütün seviyeler açık; reklam yok.",
                                simple ? QStringList{"Düz çizgiler", "Daireler", "Basit şekiller", "Harfler", "Hayvanlar", "Meyveler"}
                                       : QStringList{"Çizgi kontrolü", "Perspektif", "Gölgelendirme", "Portre oranları", "Anatomi", "Doku"});
            };
        };
        QList<Option> simpleOpts, advOpts;
        for (CanvasKind k : simpleKinds()) {
            const KindInfo i = kindInfo(k);
            const QString s = k == CanvasKind::SimpleArt ? "Az ve anlaşılır araçlarla hemen çizmeye başla."
                            : k == CanvasKind::Notes     ? "Ders notu, formül, diyagram ve tablo için sayfalı defter."
                                                         : "Büyük renkli araçlar ve boyama şekilleriyle eğlenceli çizim.";
            simpleOpts << Option{i.icon, i.name, s, i.tint, [w, k] { w->newCanvas(k); }};
        }
        simpleOpts << Option{"fitness_center", "Alıştırmalar", "Basit çizimle adım adım çizgi ve şekil alıştırmaları.", QColor(0x10, 0xB9, 0x81), practice(true)};
        for (CanvasKind k : advancedKinds()) {
            const KindInfo i = kindInfo(k);
            const QString s = k == CanvasKind::Art ? "Bütün fırçalar, katmanlar ve yapay zekâ önerileriyle serbestçe çiz ve boya."
                                                   : "Paneller, konuşma balonları ve efektlerle hikâyeni sayfa sayfa anlat.";
            advOpts << Option{i.icon, i.name, s, i.tint, [w, k] { w->newCanvas(k); }};
        }
        advOpts << Option{"view_in_ar", "3B çizim", "Düzlemlere çiz, boya, döndür ve döndürme videosu al.", QColor(0x10, 0xB9, 0x81), [w] { w->new3D(); }};
        advOpts << Option{"fitness_center", "Alıştırmalar", "Gelişmiş araçlarla adım adım alıştırmalar; hepsi açık.", QColor(0xF5, 0x9E, 0x0B), practice(false)};
        auto *a = new GroupTile("home_group_simple", "gesture", "Basit çizim", "Sade ve kolay", QColor(0x8B, 0x5C, 0xF6), simpleOpts);
        auto *b = new GroupTile("home_group_advanced", "brush", "Gelişmiş çizim", "Bütün araçlar elinde", QColor(0x63, 0x66, 0xF1), advOpts);
        v->addWidget(new GroupArea(a, b));
    }

    // Bırakıp kapattıkların
    {
        auto *head = new QHBoxLayout;
        head->addWidget(label("Bırakıp kapattıkların", 18, QFont::DemiBold, Theme::content), 1);
        auto *all = new NeuButton("Tuval aç", "folder_open", NeuButton::Chip);
        QObject::connect(all, &QAbstractButton::clicked, w, [w] { w->openCanvas(); });
        head->addWidget(all);
        v->addLayout(head);
        auto *row = new QHBoxLayout;
        row->setSpacing(16);
        for (int i = 0; i < 6 && i < canvases.size(); ++i) {
            const SampleCanvas &c = canvases[i];
            auto *card = new MiniCanvasCard(c.name, I18n::tr("%1 bıraktın").arg(I18n::tr(c.leftAgo)), c.art);
            QObject::connect(card, &MiniCanvasCard::clicked, w, [w, &c] { w->openEditor(c.kind, c.name, c.art, c.size); });
            row->addWidget(card);
        }
        auto *card3d = new MiniCanvasCard("Uçan araba", "3B Çizim · 4 gün önce", DemoArt::Kind::Sketch3D);
        QObject::connect(card3d, &MiniCanvasCard::clicked, w, [w] { w->openSketch3D("Uçan araba"); });
        row->addWidget(card3d);
        row->addStretch();
        v->addWidget(hScroll(row));
    }

    // En çok vakit geçirdiklerin
    {
        auto *head = new QHBoxLayout;
        head->addWidget(label("En çok vakit geçirdiklerin", 18, QFont::DemiBold, Theme::content), 1);
        auto *all = new NeuButton("Tümü", "chevron_right", NeuButton::Chip);
        QObject::connect(all, &QAbstractButton::clicked, w, [w] { w->showTab(MainTab::Canvases); });
        head->addWidget(all);
        v->addLayout(head);
        auto *row = new QHBoxLayout;
        row->setSpacing(16);
        for (const SampleCanvas &c : canvases) {
            auto *card = new MiniCanvasCard(c.name, c.timeSpent, c.art);
            QObject::connect(card, &MiniCanvasCard::clicked, w, [w, &c] { w->openEditor(c.kind, c.name, c.art, c.size); });
            row->addWidget(card);
        }
        row->addStretch();
        v->addWidget(hScroll(row));
    }
    v->addStretch();
    return scrollPage(content, 1400);
}
