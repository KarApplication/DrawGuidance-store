#include "MainWindow.h"

#include <QApplication>
#include <QDialog>
#include <QDir>
#include <QGraphicsOpacityEffect>
#include <QHBoxLayout>
#include <QLineEdit>
#include <QPropertyAnimation>
#include <QScrollArea>
#include <QShortcut>
#include <QTimer>
#include <QVBoxLayout>

#include "Icons.h"
#include "NeuWidgets.h"
#include "Pages.h"
#include "Theme.h"

QWidget *scrollPage(QWidget *content, int maxWidth) {
    content->setMaximumWidth(maxWidth);
    auto *holder = new QWidget;
    auto *h = new QHBoxLayout(holder);
    h->setContentsMargins(0, 0, 0, 0);
    h->addStretch();
    h->addWidget(content, 100);
    h->addStretch();
    auto *sa = new QScrollArea;
    sa->setWidget(holder);
    sa->setWidgetResizable(true);
    sa->setFrameShape(QFrame::NoFrame);
    sa->setHorizontalScrollBarPolicy(Qt::ScrollBarAlwaysOff);
    sa->setStyleSheet("QScrollArea{background:transparent;} QScrollArea>QWidget>QWidget{background:transparent;}");
    return sa;
}

namespace {

/** Yeni tuval penceresi (mobildeki NewCanvas formu): ad, boyut, kâğıt rengi. */
class NewCanvasDialog : public QDialog {
public:
    NewCanvasDialog(QWidget *parent, CanvasKind kind, bool is3d) : QDialog(parent) {
        setWindowTitle(is3d ? "Yeni 3B çizim" : "Yeni tuval");
        setModal(true);
        setMinimumWidth(520);
        auto *v = new QVBoxLayout(this);
        v->setContentsMargins(26, 22, 26, 22);
        v->setSpacing(14);
        const KindInfo info = kindInfo(kind);
        auto *head = new QHBoxLayout;
        head->setSpacing(12);
        head->addWidget(tintedCircle(is3d ? "view_in_ar" : info.icon, is3d ? QColor(0x10, 0xB9, 0x81) : info.tint, 44, 24));
        auto *hc = new QVBoxLayout;
        hc->setSpacing(0);
        hc->addWidget(label(is3d ? "Yeni 3B çizim" : info.name, 20, QFont::Bold, Theme::content));
        hc->addWidget(label(is3d ? "3B tuval · 3B düzenleyicide açılır, 3B Çizimlerim'e kaydedilir" : info.hint, 12, QFont::Normal, Theme::contentMuted));
        head->addLayout(hc, 1);
        v->addLayout(head);
        v->addWidget(sectionTitle("Ad"));
        auto *field = new NeuSurface(nullptr, Theme::fieldRadius);
        field->setInset(true);
        field->setFixedHeight(48);
        auto *fl = new QHBoxLayout(field);
        fl->setContentsMargins(14, 0, 14, 0);
        m_name = new QLineEdit;
        m_name->setFrame(false);
        m_name->setPlaceholderText(is3d ? "3B çizim" : "Adsız tuval");
        m_name->setFont(Theme::font(14));
        m_name->setStyleSheet("background:transparent;");
        fl->addWidget(m_name);
        v->addWidget(field);
        if (is3d) {
            v->addWidget(sectionTitle("Başlangıç düzlemi"));
            v->addLayout(chips({"Ön", "Yan", "Üst"}));
            v->addWidget(sectionTitle("Görünüm"));
            v->addLayout(chips({"Yumuşak", "Çizgi film", "Çizgiler"}));
        } else {
            v->addWidget(sectionTitle("Boyut"));
            v->addLayout(chips({"A4 dikey", "A4 yatay", "Kare", "16:9", "Özel"}));
            v->addWidget(sectionTitle("Kâğıt"));
            v->addLayout(chips({"Beyaz", "Krem", "Çizgili", "Kareli", "Noktalı"}));
        }
        v->addSpacing(6);
        auto *btns = new QHBoxLayout;
        btns->addStretch();
        auto *cancel = new NeuButton("Vazgeç", {}, NeuButton::Button);
        auto *ok = new NeuButton("Oluştur", "check", NeuButton::Primary);
        connect(cancel, &QAbstractButton::clicked, this, &QDialog::reject);
        connect(ok, &QAbstractButton::clicked, this, &QDialog::accept);
        btns->addWidget(cancel);
        btns->addWidget(ok);
        v->addLayout(btns);
        setStyleSheet(QString("QDialog{background:%1;}").arg(Theme::hex(Theme::background)));
    }
    QString name() const { return m_name->text().isEmpty() ? m_name->placeholderText() : m_name->text(); }
private:
    QHBoxLayout *chips(const QStringList &items) {
        auto *row = new QHBoxLayout;
        row->setSpacing(8);
        auto *g = new QButtonGroup(this);
        for (int i = 0; i < items.size(); ++i) {
            auto *c = new NeuButton(items[i], {}, NeuButton::Chip);
            c->setCheckable(true);
            c->setChecked(i == 0);
            g->addButton(c);
            row->addWidget(c);
        }
        row->addStretch();
        return row;
    }
    QLineEdit *m_name;
};

}  // namespace

MainWindow::MainWindow() {
    setWindowTitle("DrawGuidance — Masaüstü prototipi");
    setWindowIcon(QIcon(":/logo.png"));
    resize(1440, 900);
    setMinimumSize(1024, 680);

    m_root = new QStackedWidget;
    setCentralWidget(m_root);

    // Bölümler: sol menü + sayfalar
    auto *main = new QWidget;
    auto *h = new QHBoxLayout(main);
    h->setContentsMargins(0, 0, 0, 0);
    h->setSpacing(0);
    auto *rail = new QWidget;
    rail->setFixedWidth(96);
    rail->setObjectName("main_nav_rail");
    auto *rv = new QVBoxLayout(rail);
    rv->setContentsMargins(8, 16, 8, 16);
    rv->setSpacing(6);
    auto *logo = new QLabel;
    logo->setPixmap(QPixmap(":/logo.png").scaled(88, 88, Qt::KeepAspectRatio, Qt::SmoothTransformation));
    logo->setFixedSize(44, 44);
    logo->setScaledContents(true);
    rv->addWidget(logo, 0, Qt::AlignHCenter);
    rv->addSpacing(14);
    m_railGroup = new QButtonGroup(this);
    const QList<QPair<QString, QString>> items = {
        {"home", "Ana sayfa"}, {"folder", "Tuvallerim"}, {"bookmark", "Kaydedilenler"}, {"view_in_ar", "3B Çizim"}, {"settings", "Ayarlar"}};
    for (int i = 0; i < items.size(); ++i) {
        auto *b = new RailItem(items[i].first, items[i].second);
        b->setChecked(i == 0);
        m_railGroup->addButton(b, i);
        rv->addWidget(b);
        if (i == 3) rv->addStretch();
    }
    connect(m_railGroup, &QButtonGroup::idClicked, this, [this](int id) { showTab(MainTab(id)); });
    h->addWidget(rail);
    auto *sep = new QFrame;
    sep->setFixedWidth(1);
    sep->setStyleSheet(QString("background:%1;").arg(Theme::outline().name(QColor::HexArgb)));
    h->addWidget(sep);

    m_sections = new QStackedWidget;
    m_sections->addWidget(createHomePage(this));
    m_sections->addWidget(createCanvasesPage(this));
    m_sections->addWidget(createSavedPage(this));
    m_sections->addWidget(createModelsPage(this));
    m_sections->addWidget(createSettingsPage(this));
    h->addWidget(m_sections, 1);
    m_root->addWidget(main);

    m_editor = new EditorPage(this);
    m_root->addWidget(m_editor);
    m_sketch = new Sketch3DPage(this);
    m_root->addWidget(m_sketch);

    auto *esc = new QShortcut(QKeySequence(Qt::Key_Escape), this);
    connect(esc, &QShortcut::activated, this, [this] { if (m_root->currentIndex() != 0) backToMain(); });
}

void MainWindow::showTab(MainTab tab) {
    m_tab = tab;
    m_root->setCurrentIndex(0);
    m_sections->setCurrentIndex(int(tab));
    if (auto *b = m_railGroup->button(int(tab))) b->setChecked(true);
}

void MainWindow::backToMain() { showTab(m_tab); }

void MainWindow::openEditor(CanvasKind kind, const QString &name, DemoArt::Kind art, const QString &size) {
    m_editor->open(kind, name, art, size);
    m_root->setCurrentWidget(m_editor);
}

void MainWindow::openSketch3D(const QString &name) {
    m_sketch->open(name);
    m_root->setCurrentWidget(m_sketch);
}

void MainWindow::newCanvas(CanvasKind kind) {
    NewCanvasDialog d(this, kind, false);
    if (d.exec() != QDialog::Accepted) return;
    const DemoArt::Kind art = kind == CanvasKind::Comic ? DemoArt::Kind::Comic
                            : kind == CanvasKind::Notes ? DemoArt::Kind::Note
                            : kind == CanvasKind::Kids  ? DemoArt::Kind::Kids
                                                        : DemoArt::Kind::Landscape;
    openEditor(kind, d.name(), art, kindInfo(kind).size);
}

void MainWindow::new3D() {
    NewCanvasDialog d(this, CanvasKind::Art, true);
    if (d.exec() != QDialog::Accepted) return;
    openSketch3D(d.name());
}

void MainWindow::toast(const QString &text) {
    auto *t = new QLabel(text, this);
    t->setFont(Theme::font(13, QFont::Medium));
    t->setStyleSheet(QString("QLabel{background:%1;color:white;border-radius:18px;padding:9px 18px;}").arg(Theme::hex(Theme::content)));
    t->adjustSize();
    t->move((width() - t->width()) / 2, height() - t->height() - 28);
    t->show();
    t->raise();
    QTimer::singleShot(2400, t, &QObject::deleteLater);
}

void MainWindow::saveScreenshots(const QString &dir) {
    QDir().mkpath(dir);
    auto grab = [&](const QString &name) {
        QApplication::processEvents();
        QWidget::grab().save(dir + "/" + name + ".png");
    };
    const QStringList tabs = {"01-ana-sayfa", "02-tuvallerim", "03-kaydedilenler", "04-3b-cizimlerim", "05-ayarlar"};
    for (int i = 0; i < tabs.size(); ++i) { showTab(MainTab(i)); grab(tabs[i]); }
    showTab(MainTab::Home);
    if (auto *b = findChild<NeuSurface *>("home_new_advanced")) { emit b->clicked(); grab("06-ana-sayfa-gelismis"); emit b->clicked(); }
    const QList<SampleCanvas> cs = sampleCanvases();
    int n = 10;
    for (CanvasKind k : {CanvasKind::Art, CanvasKind::Comic, CanvasKind::SimpleArt, CanvasKind::Notes, CanvasKind::Kids}) {
        const SampleCanvas *c = nullptr;
        for (const SampleCanvas &s : cs) if (s.kind == k) { c = &s; break; }
        const QString base = QString::number(n++) + "-" + QString(kindInfo(k).name).replace(' ', '-').replace('/', '-').toLower();
        openEditor(k, c ? c->name : "Tuval", c ? c->art : DemoArt::Kind::Kids, c ? c->size : kindInfo(k).size);
        grab(base);
        if (!kindInfo(k).simple) {
            m_editor->showPanel(2); grab(base + "-katmanlar");
            m_editor->showPanel(0); grab(base + "-ozellikler");
            m_editor->showPanel(-1);
            m_editor->setMode(2); grab(base + "-ekle");
            m_editor->setMode(3); grab(base + "-duzenle");
        }
    }
    openSketch3D("Uçan araba");
    grab("20-3b-cizim");
    showTab(MainTab::Home);
}
