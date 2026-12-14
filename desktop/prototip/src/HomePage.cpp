// Ana sayfa: mobil HomeScreen'in yatay düzeni (tek sütun, en çok 920 dp; masaüstünde 1000 px).
#include <QDateTime>
#include <QHBoxLayout>
#include <QLinearGradient>
#include <QPainter>
#include <QPainterPath>
#include <QScrollArea>
#include <QScrollBar>
#include <QVBoxLayout>

#include "Icons.h"
#include "MainWindow.h"
#include "NeuWidgets.h"
#include "Pages.h"
#include "Theme.h"
#include "Widgets2.h"

namespace {

/** Gradyanlı büyük kart (HeroShape 28): kaldığın yerden devam / çizmeye başla. */
class HeroCard : public QWidget {
public:
    HeroCard(MainWindow *w, const SampleCanvas *resume, QWidget *parent = nullptr) : QWidget(parent), m_resume(resume) {
        setCursor(Qt::PointingHandCursor);
        auto *row = new QHBoxLayout(this);
        row->setContentsMargins(24, 22, 22, 22);
        row->setSpacing(18);
        auto *col = new QVBoxLayout;
        col->setSpacing(6);
        const QColor white70 = Theme::withAlpha(Qt::white, 0.8);
        if (resume) {
            col->addWidget(label("Kaldığın yerden devam et", 13, QFont::DemiBold, white70));
            col->addWidget(label(resume->name, 22, QFont::Bold, Qt::white));
            col->addWidget(label(kindInfo(resume->kind).name + " · " + resume->leftAgo + " bıraktın", 12, QFont::Normal, white70));
        } else {
            col->addWidget(label("Çizmeye başla", 22, QFont::Bold, Qt::white));
            auto *t = label("Kılavuzlarla çiz; şekil ve yazı önerileri, 3B şekiller ve efektler bir dokunuş uzağında.", 14, QFont::Normal,
                            Theme::withAlpha(Qt::white, 0.85));
            t->setWordWrap(true);
            col->addWidget(t);
        }
        col->addSpacing(6);
        auto *btn = new WhitePill(resume ? "Devam et" : "Çizmeye başla", resume ? "play_arrow" : QString());
        col->addWidget(btn, 0, Qt::AlignLeft);
        col->addStretch();
        row->addLayout(col, 1);
        auto *preview = new QWidget;
        preview->setFixedSize(resume ? 150 : 110, resume ? 150 : 110);
        row->addWidget(preview);
        m_preview = preview;
        auto open = [w, resume] {
            if (resume) w->openEditor(resume->kind, resume->name, resume->art, resume->size);
            else w->newCanvas(CanvasKind::Art);
        };
        connect(btn, &QAbstractButton::clicked, this, open);
        m_open = open;
        setMinimumHeight(resume ? 196 : 176);
    }

protected:
    void paintEvent(QPaintEvent *) override {
        QPainter p(this);
        p.setRenderHint(QPainter::Antialiasing);
        QPainterPath path;
        path.addRoundedRect(QRectF(rect()), 28, 28);
        QLinearGradient g(rect().topLeft(), rect().bottomRight());
        if (m_resume) {
            g.setColorAt(0, Theme::gradientStart);
            g.setColorAt(1, Theme::gradientEnd);
        } else {
            g.setColorAt(0, Theme::gradientDeep);
            g.setColorAt(0.5, Theme::gradientStart);
            g.setColorAt(1, Theme::gradientEnd);
        }
        p.fillPath(path, g);
        if (m_hover) p.fillPath(path, Theme::withAlpha(Qt::white, 0.06));
        const QRectF pr = m_preview->geometry();
        if (m_resume) {
            QPainterPath outer;
            outer.addRoundedRect(pr, 20, 20);
            p.fillPath(outer, Theme::withAlpha(Qt::white, 0.18));
            const QRectF inner = pr.adjusted(9, 9, -9, -9);
            QPainterPath in;
            in.addRoundedRect(inner, 14, 14);
            p.fillPath(in, Qt::white);
            p.setClipPath(in);
            p.drawPixmap(inner.toRect(), DemoArt::thumbnail(m_resume->art, inner.size().toSize()));
        } else {
            QPixmap logo(":/logo.png");
            p.drawPixmap(pr.toRect(), logo);
        }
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

/** Oluşturma grubu kutusu (basit / gelişmiş). */
NeuSurface *groupTile(const QString &title, const QString &hint, const QString &icon, const QColor &tint, QLabel **chevron) {
    auto *s = new NeuSurface(nullptr, Theme::cardRadius);
    s->setClickable(true);
    auto *v = new QVBoxLayout(s);
    v->setContentsMargins(16, 16, 16, 16);
    v->setSpacing(2);
    auto *top = new QHBoxLayout;
    top->addWidget(tintedCircle(icon, tint, 44, 24));
    top->addStretch();
    *chevron = iconLabel("expand_more", Theme::contentMuted, 22);
    top->addWidget(*chevron);
    v->addLayout(top);
    v->addSpacing(10);
    v->addWidget(label(title, 15, QFont::DemiBold, Theme::content));
    v->addWidget(label(hint, 12, QFont::Normal, Theme::contentMuted));
    return s;
}

/** Tür satırı (KindRow): renkli daire, ad, açıklama, sağda ok. */
NeuSurface *kindRow(const QString &title, const QString &hint, const QString &icon, const QColor &tint, std::function<void()> onClick) {
    auto *s = new NeuSurface(nullptr, Theme::cardRadius);
    s->setClickable(true);
    s->setFill(Theme::background);
    auto *h = new QHBoxLayout(s);
    h->setContentsMargins(14, 14, 16, 14);
    h->setSpacing(14);
    h->addWidget(tintedCircle(icon, tint, 44, 24));
    auto *col = new QVBoxLayout;
    col->setSpacing(1);
    col->addWidget(label(title, 15, QFont::DemiBold, Theme::content));
    col->addWidget(label(hint, 12, QFont::Normal, Theme::contentMuted));
    h->addLayout(col, 1);
    h->addWidget(iconLabel("arrow_forward", Theme::contentMuted, 18));
    QObject::connect(s, &NeuSurface::clicked, s, onClick);
    return s;
}

}  // namespace

QWidget *createHomePage(MainWindow *w) {
    static const QList<SampleCanvas> canvases = sampleCanvases();
    auto *content = new QWidget;
    auto *v = new QVBoxLayout(content);
    v->setContentsMargins(28, 24, 28, 32);
    v->setSpacing(22);

    // Üst: logo, selamlama
    {
        auto *row = new QHBoxLayout;
        row->setSpacing(14);
        auto *logo = new QLabel;
        logo->setPixmap(QPixmap(":/logo.png").scaled(52 * 2, 52 * 2, Qt::KeepAspectRatio, Qt::SmoothTransformation));
        logo->setFixedSize(52, 52);
        logo->setScaledContents(true);
        row->addWidget(logo);
        auto *col = new QVBoxLayout;
        col->setSpacing(2);
        const int hour = QTime::currentTime().hour();
        const QString greeting = hour >= 5 && hour <= 10 ? "Günaydın" : hour <= 16 && hour > 10 ? "İyi günler" : hour <= 21 && hour > 16 ? "İyi akşamlar" : "İyi geceler";
        col->addWidget(label(greeting, 24, QFont::Bold, Theme::content));
        col->addWidget(label("Tekrar hoş geldin. Çizimlerin seni bekliyor.", 14, QFont::Normal, Theme::contentMuted));
        row->addLayout(col, 1);
        auto *sync = new NeuButton("Mobil cihazlar", "devices", NeuButton::Chip);
        sync->setToolTip("Aynı yerel ağdaki telefon ve tabletlerle eşitleme ve yayın");
        row->addWidget(sync);
        auto *account = new NeuIconButton("account_circle", "Hesap");
        row->addWidget(account);
        QObject::connect(account, &QAbstractButton::clicked, w, [w] { w->showTab(MainTab::Settings); });
        QObject::connect(sync, &QAbstractButton::clicked, w, [w] { w->toast("Yerel ağ eşitlemesi prototipte çalışmaz"); });
        v->addLayout(row);
    }

    v->addWidget(new HeroCard(w, &canvases[0]));

    // Yeni oluştur
    {
        auto *box = new QVBoxLayout;
        box->setSpacing(12);
        box->addWidget(label("Yeni oluştur", 17, QFont::DemiBold, Theme::content));
        auto *row = new QHBoxLayout;
        row->setSpacing(12);
        QLabel *chevS = nullptr, *chevA = nullptr;
        auto *simple = groupTile("Basit çizim", "Sade ve kolay", "gesture", QColor(0x8B, 0x5C, 0xF6), &chevS);
        auto *advanced = groupTile("Gelişmiş çizim", "Bütün araçlar elinde", "brush", QColor(0x63, 0x66, 0xF1), &chevA);
        row->addWidget(simple, 1);
        row->addWidget(advanced, 1);
        box->addLayout(row);

        auto makeList = [w](bool isSimple) {
            auto *list = new NeuSurface(nullptr, Theme::cardRadius);
            list->setInset(true);
            auto *lv = new QVBoxLayout(list);
            lv->setContentsMargins(12, 12, 12, 12);
            lv->setSpacing(10);
            auto *hint = label(isSimple ? "Üstte tek menü, az ve anlaşılır seçenekler." : "Bütün araçlar, modlar ve yapay zekâ özellikleri.", 12,
                               QFont::Normal, Theme::contentMuted);
            hint->setContentsMargins(6, 2, 6, 2);
            lv->addWidget(hint);
            // Masaüstünde satırlar iki sütunlu ızgarada
            auto *grid = new QGridLayout;
            grid->setSpacing(10);
            int i = 0;
            auto add = [&](NeuSurface *s) { grid->addWidget(s, i / 2, i % 2); ++i; };
            for (CanvasKind k : isSimple ? simpleKinds() : advancedKinds()) {
                const KindInfo info = kindInfo(k);
                add(kindRow(info.name, info.hint, info.icon, info.tint, [w, k] { w->newCanvas(k); }));
            }
            add(kindRow("Alıştırmalar", isSimple ? "Basit çizimle adım adım çizim alıştırmaları" : "Gelişmiş çizimde tüm alıştırmalar", "fitness_center",
                        QColor(0x10, 0xB9, 0x81), [w] { w->toast("Alıştırmalar: masaüstünde reklamsız, hepsi açık"); }));
            if (!isSimple)
                add(kindRow("3B çizim oluştur", "Düzlemlere çiz, boya, döndür ve video al", "view_in_ar", QColor(0x10, 0xB9, 0x81), [w] { w->new3D(); }));
            lv->addLayout(grid);
            list->hide();
            return list;
        };
        auto *simpleList = makeList(true);
        auto *advList = makeList(false);
        box->addWidget(simpleList);
        box->addWidget(advList);
        auto toggle = [=](bool isSimple) {
            const bool openS = isSimple ? !simpleList->isVisible() : false;
            const bool openA = isSimple ? false : !advList->isVisible();
            simpleList->setVisible(openS);
            advList->setVisible(openA);
            simple->setSelected(openS);
            advanced->setSelected(openA);
            chevS->setPixmap(Icons::pixmap(openS ? "expand_less" : "expand_more", openS ? QColor(0x8B, 0x5C, 0xF6) : Theme::contentMuted, 22));
            chevA->setPixmap(Icons::pixmap(openA ? "expand_less" : "expand_more", openA ? QColor(0x63, 0x66, 0xF1) : Theme::contentMuted, 22));
        };
        QObject::connect(simple, &NeuSurface::clicked, simple, [=] { toggle(true); });
        QObject::connect(advanced, &NeuSurface::clicked, advanced, [=] { toggle(false); });
        simple->setObjectName("home_new_simple");
        advanced->setObjectName("home_new_advanced");
        v->addLayout(box);
    }

    // Bırakıp kapattıkların
    {
        v->addWidget(label("Bırakıp kapattıkların", 17, QFont::DemiBold, Theme::content));
        auto *row = new QHBoxLayout;
        row->setSpacing(16);
        for (int i = 0; i < 6 && i < canvases.size(); ++i) {
            const SampleCanvas &c = canvases[i];
            auto *card = new MiniCanvasCard(c.name, c.leftAgo + " bıraktın", c.art);
            QObject::connect(card, &MiniCanvasCard::clicked, w, [w, &c] { w->openEditor(c.kind, c.name, c.art, c.size); });
            row->addWidget(card);
        }
        auto *card3d = new MiniCanvasCard("Uçan araba", "3B Çizim · 4 gün önce bıraktın", DemoArt::Kind::Sketch3D);
        QObject::connect(card3d, &MiniCanvasCard::clicked, w, [w] { w->openSketch3D("Uçan araba"); });
        row->addWidget(card3d);
        row->addStretch();
        v->addWidget(hScroll(row));
    }

    // En çok vakit geçirdiklerin
    {
        auto *head = new QHBoxLayout;
        head->addWidget(label("En çok vakit geçirdiklerin", 17, QFont::DemiBold, Theme::content), 1);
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

    // Premium (masaüstünde yakında)
    {
        auto *card = new NeuSurface(nullptr, Theme::cardRadius);
        auto *h = new QHBoxLayout(card);
        h->setContentsMargins(18, 16, 18, 16);
        h->setSpacing(14);
        h->addWidget(tintedCircle("workspace_premium", QColor(0xF5, 0x9E, 0x0B), 48, 26));
        auto *col = new QVBoxLayout;
        col->setSpacing(2);
        auto *t = new QHBoxLayout;
        t->setSpacing(8);
        t->addWidget(label("DrawGuidance Premium", 15, QFont::DemiBold, Theme::content));
        t->addWidget(soonBadge());
        t->addStretch();
        col->addLayout(t);
        auto *d = label("Gelişmiş efektler, arka plan silme, çizgi roman karakterleri ve gelişmiş öneriler. Masaüstü aboneliği yakında açılacak; "
                        "o zamana kadar bu özellikler kilitli görünür.",
                        12, QFont::Normal, Theme::contentMuted);
        d->setWordWrap(true);
        col->addWidget(d);
        h->addLayout(col, 1);
        auto *b = new NeuButton("İncele", "arrow_forward", NeuButton::Button);
        QObject::connect(b, &QAbstractButton::clicked, w, [w] { w->showTab(MainTab::Settings); });
        h->addWidget(b);
        v->addWidget(card);
    }
    v->addStretch();
    return scrollPage(content, 1000);
}
