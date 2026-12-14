#include "MainWindow.h"

#include <QActionGroup>
#include <QApplication>
#include <QDir>
#include <QEventLoop>
#include <QHBoxLayout>
#include <QLabel>
#include <QMenu>
#include <QPainter>
#include <QScrollArea>
#include <QShortcut>
#include <QTimer>
#include <QVBoxLayout>

#include "Chrome.h"
#include "Dialogs.h"
#include "I18n.h"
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

static QFrame *vsep() {
    auto *l = new QFrame;
    l->setFixedSize(1, 40);
    l->setStyleSheet(QString("background:%1;").arg(Theme::outline().name(QColor::HexArgb)));
    return l;
}

MainWindow::MainWindow() {
    setWindowTitle("DrawGuidance");
    setWindowIcon(QIcon(":/logo.png"));
    setWindowFlags(Qt::Window | Qt::FramelessWindowHint);
    resize(1440, 900);
    setMinimumSize(1200, 720);
    new EdgeResizer(this);

    auto *central = new QWidget;
    central->setObjectName("central");
    central->setStyleSheet(QString("#central{background:%1;border:1px solid %2;}").arg(Theme::hex(Theme::background), Theme::outlineStrong().name(QColor::HexArgb)));
    auto *cv = new QVBoxLayout(central);
    cv->setContentsMargins(1, 1, 1, 1);
    cv->setSpacing(0);
    setCentralWidget(central);

    m_title = new TitleBar(this);
    cv->addWidget(m_title);

    // --- ana sayfaların üst menüsü: logo ve ad | sayfa sekmeleri | o sayfaya ait seçenekler
    m_navBar = new QWidget;
    auto *nh = new QHBoxLayout(m_navBar);
    nh->setContentsMargins(4, 0, 0, 0);
    nh->setSpacing(4);
    auto *logo = new QLabel;
    logo->setPixmap(QPixmap(":/logo.png").scaled(84, 84, Qt::KeepAspectRatio, Qt::SmoothTransformation));
    logo->setFixedSize(42, 42);
    logo->setScaledContents(true);
    logo->setAttribute(Qt::WA_TransparentForMouseEvents);
    nh->addWidget(logo, 0, Qt::AlignVCenter);
    nh->addSpacing(12);
    auto *nameBox = new QWidget;
    nameBox->setAttribute(Qt::WA_TransparentForMouseEvents);
    auto *appName = new QVBoxLayout(nameBox);
    appName->setContentsMargins(0, 0, 0, 0);
    appName->setSpacing(1);
    appName->addStretch();
    appName->addWidget(label("DrawGuidance", 15, QFont::DemiBold, Theme::content));
    appName->addWidget(label("Çizim Rehberi", 11, QFont::Normal, Theme::contentMuted));
    appName->addStretch();
    nh->addWidget(nameBox);
    nh->addSpacing(28);
    nh->addWidget(vsep());
    nh->addSpacing(10);
    m_navGroup = new QButtonGroup(this);
    const QList<QPair<QString, QString>> items = {{"home", "Ana sayfa"}, {"palette", "Tuvallerim"}, {"bookmark", "Kaydedilenler"}, {"view_in_ar", "3B Çizim"}};
    for (int i = 0; i < items.size(); ++i) {
        auto *b = new TopTile(items[i].first, items[i].second);
        b->setCheckable(true);
        b->setChecked(i == 0);
        m_navGroup->addButton(b, i);
        nh->addWidget(b);
    }
    connect(m_navGroup, &QButtonGroup::idClicked, this, [this](int id) { showTab(MainTab(id)); });
    nh->addSpacing(10);
    nh->addWidget(vsep());
    nh->addSpacing(10);
    m_pageBars = new QStackedWidget;
    nh->addWidget(m_pageBars, 1);
    auto pageBar = [this]() {
        auto *w = new QWidget;
        auto *l = new QHBoxLayout(w);
        l->setContentsMargins(0, 0, 0, 0);
        l->setSpacing(4);
        m_pageBars->addWidget(w);
        return l;
    };
    auto tileIn = [](QHBoxLayout *l, const QString &icon, const QString &text, QMenu *menu) {
        auto *t = new TopTile(icon, text);
        if (menu) t->setMenu(menu);
        l->addWidget(t);
        return t;
    };
    auto rightGlobal = [&](QHBoxLayout *l, bool account) {
        l->addStretch();
        auto *dev = tileIn(l, "devices", "Mobil cihazlar", devicesMenu(l->parentWidget()));
        dev->setDot(QColor(0x10, 0xB9, 0x81));
        if (account) tileIn(l, "account_circle", "Hesap", accountMenu(l->parentWidget()));
        l->addSpacing(6);
        l->addWidget(vsep());
    };
    // Ana sayfa
    {
        QHBoxLayout *l = pageBar();
        tileIn(l, "add_circle", "Yeni", newMenu(l->parentWidget()));
        tileIn(l, "settings", "Ayarlar", settingsMenu(l->parentWidget()));
        rightGlobal(l, true);
    }
    // Tuvallerim
    {
        QHBoxLayout *l = pageBar();
        tileIn(l, "add_circle", "Yeni", newMenu(l->parentWidget()));
        tileIn(l, "grid_view", "Görünüm", viewMenu(l->parentWidget(), 1));
        tileIn(l, "sort", "Sırala", sortMenu(l->parentWidget(), 1));
        QMenu *fm = themedMenu(l->parentWidget());
        connect(menuItem(fm, "create_new_folder", "Yeni klasör…"), &QAction::triggered, this, [this] { showPlaceholder(this, "create_new_folder", "Yeni klasör"); });
        connect(menuItem(fm, "drive_file_move", "Seçilenleri klasöre taşı…"), &QAction::triggered, this, [this] { showPlaceholder(this, "drive_file_move", "Klasöre taşı"); });
        connect(menuItem(fm, "folder", "Klasörleri yönet…"), &QAction::triggered, this, [this] { showPlaceholder(this, "folder", "Klasörler", {}, {"Manzaralar", "Okul"}); });
        tileIn(l, "folder", "Klasör", fm);
        auto *sel = tileIn(l, "check_box", "Seç", nullptr);
        sel->setCheckable(true);
        connect(sel, &QAbstractButton::toggled, this, [this](bool on) { toast(on ? "Çoklu seçim açık: tuvallere tıklayarak seç" : "Çoklu seçim kapalı"); });
        QMenu *im = themedMenu(l->parentWidget());
        connect(menuItem(im, "upload_file", "Dosyadan içe aktar…"), &QAction::triggered, this, [this] { showPlaceholder(this, "upload_file", "Dosyadan içe aktar"); });
        connect(menuItem(im, "devices", "Mobil cihazdan al…"), &QAction::triggered, this, [this] { showPlaceholder(this, "devices", "Mobil cihazdan al"); });
        tileIn(l, "download", "İçe aktar", im);
        rightGlobal(l, false);
    }
    // Kaydedilenler
    {
        QHBoxLayout *l = pageBar();
        tileIn(l, "grid_view", "Görünüm", viewMenu(l->parentWidget(), 2));
        tileIn(l, "sort", "Sırala", sortMenu(l->parentWidget(), 2));
        QMenu *fm = themedMenu(l->parentWidget());
        connect(menuItem(fm, "folder_open", "Klasörde göster"), &QAction::triggered, this, [this] { toast("Dosya Gezgini prototipte açılmaz"); });
        connect(menuItem(fm, "drive_folder_upload", "Varsayılan klasörü değiştir…"), &QAction::triggered, this, [this] { showSettings(this, SettingsTab::Saving); });
        connect(menuItem(fm, "create_new_folder", "Konum ekle…"), &QAction::triggered, this, [this] { showPlaceholder(this, "create_new_folder", "Konum ekle"); });
        tileIn(l, "folder", "Klasör", fm);
        QMenu *sm = themedMenu(l->parentWidget());
        connect(menuItem(sm, "share", "Paylaş…"), &QAction::triggered, this, [this] { showPlaceholder(this, "share", "Paylaş"); });
        connect(menuItem(sm, "devices", "Mobil cihaza gönder…"), &QAction::triggered, this, [this] { showPlaceholder(this, "devices", "Mobil cihaza gönder"); });
        tileIn(l, "share", "Paylaş", sm);
        l->addStretch();
        l->addWidget(vsep());
    }
    // 3B Çizim
    {
        QHBoxLayout *l = pageBar();
        auto *n3 = tileIn(l, "add_box", "Yeni 3B", nullptr);
        connect(n3, &QAbstractButton::clicked, this, [this] { new3D(); });
        tileIn(l, "grid_view", "Görünüm", viewMenu(l->parentWidget(), 3));
        tileIn(l, "sort", "Sırala", sortMenu(l->parentWidget(), 3));
        auto *imp = tileIn(l, "upload_file", "Model içe aktar", nullptr);
        connect(imp, &QAbstractButton::clicked, this, [this] { showPlaceholder(this, "upload_file", "Model içe aktar", "GLB, OBJ ya da STL"); });
        l->addStretch();
        l->addWidget(vsep());
    }
    m_title->setContent(m_navBar);

    m_root = new QStackedWidget;
    cv->addWidget(m_root, 1);
    m_sections = new QStackedWidget;
    m_sections->addWidget(createHomePage(this));
    m_sections->addWidget(createCanvasesPage(this));
    m_sections->addWidget(createSavedPage(this));
    m_sections->addWidget(createModelsPage(this));
    m_root->addWidget(m_sections);
    m_editor = new EditorPage(this);
    m_root->addWidget(m_editor);

    auto *esc = new QShortcut(QKeySequence(Qt::Key_Escape), this);
    connect(esc, &QShortcut::activated, this, [this] { if (m_root->currentIndex() != 0) backToMain(); });
    auto *nk = new QShortcut(QKeySequence("Ctrl+N"), this);
    connect(nk, &QShortcut::activated, this, [this] { newCanvas(CanvasKind::Art); });
    auto *ok = new QShortcut(QKeySequence("Ctrl+O"), this);
    connect(ok, &QShortcut::activated, this, [this] { openCanvas(); });
    auto *sk = new QShortcut(QKeySequence("Ctrl+,"), this);
    connect(sk, &QShortcut::activated, this, [this] { showSettings(this, SettingsTab::General); });
}

void MainWindow::changeEvent(QEvent *e) {
    QMainWindow::changeEvent(e);
    if (e->type() == QEvent::WindowStateChange && m_title) m_title->buttons()->syncState();
}

void MainWindow::setTitleContent(QWidget *w) { m_title->setContent(w); }

void MainWindow::showTab(MainTab tab) {
    m_tab = tab;
    m_root->setCurrentIndex(0);
    m_sections->setCurrentIndex(int(tab));
    if (auto *b = m_navGroup->button(int(tab))) b->setChecked(true);
    m_pageBars->setCurrentIndex(int(tab));
    m_title->setContent(m_navBar);
}

void MainWindow::backToMain() { showTab(m_tab); }

void MainWindow::openEditor(CanvasKind kind, const QString &name, DemoArt::Kind art, const QString &size) {
    m_editor->open(kind, name, art, size);
    m_root->setCurrentWidget(m_editor);
    m_title->setContent(m_editor->toolbar());
}

void MainWindow::openSketch3D(const QString &name, bool sample) {
    m_editor->open3D(name, sample);
    m_root->setCurrentWidget(m_editor);
    m_title->setContent(m_editor->toolbar());
}

void MainWindow::newCanvas(CanvasKind kind) {
    const NewCanvasResult r = askNewCanvas(this, kind, false);
    if (!r.ok) return;
    if (r.is3d) { openSketch3D(r.name, false); return; }
    const DemoArt::Kind art = r.kind == CanvasKind::Comic ? DemoArt::Kind::Comic
                            : r.kind == CanvasKind::Notes ? DemoArt::Kind::Note
                            : r.kind == CanvasKind::Kids  ? DemoArt::Kind::Kids
                                                          : DemoArt::Kind::Landscape;
    openEditor(r.kind, r.name, art, r.size);
}

void MainWindow::new3D() {
    const NewCanvasResult r = askNewCanvas(this, CanvasKind::Art, true);
    if (r.ok) openSketch3D(r.name, false);
}

void MainWindow::openCanvas() {
    const int i = askOpenCanvas(this);
    if (i == -1) return;
    if (i <= -2) { openSketch3D(QStringList{"Uçan araba", "Ev", "Fincan"}.value(-2 - i)); return; }
    const SampleCanvas c = sampleCanvases().value(i);
    openEditor(c.kind, c.name, c.art, c.size);
}

QMenu *MainWindow::newMenu(QWidget *parent) {
    QMenu *m = themedMenu(parent);
    menuSection(m, "Oluştur");
    connect(menuItem(m, "add_circle", "Yeni tuval…", "Ctrl+N"), &QAction::triggered, this, [this] { newCanvas(CanvasKind::Art); });
    QMenu *kinds = themedMenu(m);
    kinds->setTitle("Türe göre yeni");
    kinds->setIcon(Icons::icon("category", Theme::content, 18));
    for (CanvasKind k : advancedKinds() + simpleKinds()) {
        const KindInfo info = kindInfo(k);
        connect(menuItem(kinds, info.icon, info.name), &QAction::triggered, this, [this, k] { newCanvas(k); });
    }
    m->addMenu(kinds);
    connect(menuItem(m, "view_in_ar", "Yeni 3B çizim…"), &QAction::triggered, this, [this] { new3D(); });
    connect(menuItem(m, "dashboard", "Şablondan oluştur…"), &QAction::triggered, this, [this] {
        showPlaceholder(this, "dashboard", "Şablondan oluştur", {}, {"Manzara", "Portre", "Defter", "Manga sayfası", "Hikâye tahtası", "Diyagram"});
    });
    connect(menuItem(m, "fitness_center", "Alıştırma başlat…"), &QAction::triggered, this, [this] {
        showPlaceholder(this, "fitness_center", "Alıştırmalar", "Masaüstünde bütün seviyeler açık.", {"Çizgiler", "Şekiller", "Gölgelendirme", "Perspektif", "Portre", "Yazı"});
    });
    m->addSeparator();
    menuSection(m, "Aç");
    connect(menuItem(m, "folder_open", "Tuval aç…", "Ctrl+O"), &QAction::triggered, this, [this] { openCanvas(); });
    QMenu *recent = themedMenu(m);
    recent->setTitle("Son açılanlar");
    recent->setIcon(Icons::icon("history", Theme::content, 18));
    const QList<SampleCanvas> cs = sampleCanvases();
    for (int i = 0; i < 5; ++i) {
        const SampleCanvas c = cs[i];
        connect(menuItem(recent, kindInfo(c.kind).icon, c.name + "  ·  " + c.leftAgo), &QAction::triggered, this,
                [this, c] { openEditor(c.kind, c.name, c.art, c.size); });
    }
    m->addMenu(recent);
    connect(menuItem(m, "upload_file", "Dosyadan içe aktar…"), &QAction::triggered, this, [this] {
        showPlaceholder(this, "upload_file", "Dosyadan içe aktar", "PNG, JPEG, PSD, SVG, PDF ya da DrawGuidance (.dgc) dosyası seç.");
    });
    connect(menuItem(m, "devices", "Mobil cihazdan al…"), &QAction::triggered, this, [this] {
        showPlaceholder(this, "devices", "Mobil cihazdan al", "Yerel ağdaki telefon ya da tabletteki tuvalleri listeler.");
    });
    return m;
}

QMenu *MainWindow::settingsMenu(QWidget *parent, bool editor) {
    QMenu *m = themedMenu(parent);
    const QStringList names = settingsTabNames(), icons = settingsTabIcons();
    menuSection(m, editor ? "Çizimle ilgili ayarlar" : "Ayarlar");
    for (int i = 0; i < names.size(); ++i)
        if (!editor || i == int(SettingsTab::Drawing) || i == int(SettingsTab::Pen) || i == int(SettingsTab::Saving))
        connect(menuItem(m, icons[i], names[i] + "…", i == 0 ? "Ctrl+," : QString()), &QAction::triggered, this,
                [this, i] { showSettings(this, SettingsTab(i)); });
    m->addSeparator();
    menuSection(m, "Hızlı");
    menuToggle(m, "save", "Otomatik kaydet", true);
    menuToggle(m, "stylus_note", "Basınca duyarlı kalem", true);
    menuToggle(m, "gesture", "Hareket tahmini", true);
    if (editor) {
        m->addSeparator();
        connect(menuItem(m, "keyboard", "Klavye kısayolları…"), &QAction::triggered, this, [this] { showPlaceholder(this, "keyboard", "Klavye kısayolları"); });
        connect(menuItem(m, "settings", "Bütün ayarlar…"), &QAction::triggered, this, [this] { showSettings(this, SettingsTab::General); });
        return m;
    }
    menuToggle(m, "auto_awesome", "Yapay zekâ önerileri", true);
    QMenu *langs = themedMenu(m);
    langs->setTitle("Dil");
    langs->setIcon(Icons::icon("language", Theme::content, 18));
    langs->setProperty("dg_done_title", "x");
    auto *lg = new QActionGroup(langs);
    for (int i = 0; i < I18n::codes().size(); ++i) {
        QAction *a = langs->addAction(I18n::nativeNames()[i]);
        a->setCheckable(true);
        a->setChecked(I18n::codes()[i] == I18n::lang());
        a->setProperty("dg_done_text", a->text());  // dil adları çevrilmez
        lg->addAction(a);
        const QString code = I18n::codes()[i];
        connect(a, &QAction::triggered, this, [code] {
            if (code == I18n::lang()) return;
            I18n::setLang(code);
            QTimer::singleShot(0, [] { if (I18n::restartUi) I18n::restartUi(); });
        });
    }
    m->addMenu(langs);
    QMenu *theme = themedMenu(m);
    theme->setTitle("Tema");
    theme->setIcon(Icons::icon("dark_mode", Theme::content, 18));
    for (QString t : {"Açık", "Koyu", "Sistem"}) menuToggle(theme, {}, t, t == "Sistem");
    m->addMenu(theme);
    m->addSeparator();
    connect(menuItem(m, "keyboard", "Klavye kısayolları…"), &QAction::triggered, this, [this] { showPlaceholder(this, "keyboard", "Klavye kısayolları"); });
    connect(menuItem(m, "help", "Yardım ve eğitimler…", "F1"), &QAction::triggered, this, [this] { showPlaceholder(this, "help", "Yardım ve eğitimler"); });
    connect(menuItem(m, "info", "Hakkında"), &QAction::triggered, this, [this] { showSettings(this, SettingsTab::Advanced); });
    return m;
}

QMenu *MainWindow::viewMenu(QWidget *parent, int page) {
    QMenu *m = themedMenu(parent);
    menuSection(m, "Listeleme");
    auto *g = new QActionGroup(m);
    const QStringList names = {"Büyük kareler", "Küçük kareler", "Liste", "Ayrıntılar"};
    for (int i = 0; i < names.size(); ++i) {
        QAction *a = m->addAction(names[i]);
        a->setCheckable(true);
        a->setChecked(i == 0);
        g->addAction(a);
        m_viewActions[page] << a;
        connect(a, &QAction::triggered, this, [this, page, i] { setListView(page, i); });
    }
    if (page == 1) {
        m->addSeparator();
        menuToggle(m, {}, "Tarihe göre grupla", true);
        menuToggle(m, {}, "Klasörleri göster", true);
    }
    return m;
}

QMenu *MainWindow::sortMenu(QWidget *parent, int page) {
    QMenu *m = themedMenu(parent);
    menuSection(m, "Sırala");
    auto *g = new QActionGroup(m);
    const QStringList names = page == 2 ? QStringList{"Yeniden eskiye", "Eskiden yeniye", "Ada göre", "Boyuta göre", "Türe göre"}
                                        : QStringList{"Son düzenlenen", "En çok vakit geçirilen", "Ada göre", "Türe göre", "Oluşturma tarihi"};
    for (int i = 0; i < names.size(); ++i) {
        QAction *a = m->addAction(names[i]);
        a->setCheckable(true);
        a->setChecked(i == 0);
        g->addAction(a);
        connect(a, &QAction::triggered, this, [this, page, i] { setListSort(page, i); });
    }
    return m;
}

void MainWindow::setListView(int page, int mode) {
    for (auto &f : m_viewSetters.value(page)) f(mode);
    const QList<QAction *> acts = m_viewActions.value(page);
    if (mode >= 0 && mode < acts.size()) acts[mode]->setChecked(true);
}

void MainWindow::setListSort(int page, int key) {
    for (auto &f : m_sortSetters.value(page)) f(key);
}

QMenu *MainWindow::devicesMenu(QWidget *parent) {
    QMenu *m = themedMenu(parent);
    menuSection(m, "Yerel ağ · eşitleme açık");
    menuToggle(m, "wifi", "Yerel ağda görünür ol", true);
    connect(menuItem(m, "add_link", "Cihaz eşleştir…"), &QAction::triggered, this, [this] {
        showPlaceholder(this, "add_link", "Cihaz eşleştir", "Telefonda DrawGuidance › Ayarlar › Masaüstüne bağlan'ı açıp bu kodu gir: 482 913");
    });
    connect(menuItem(m, "devices", "Eşleşmiş cihazlar…"), &QAction::triggered, this, [this] {
        showPlaceholder(this, "devices", "Eşleşmiş cihazlar", "Henüz eşleşmiş cihaz yok.");
    });
    connect(menuItem(m, "sync", "Şimdi eşitle"), &QAction::triggered, this, [this] { toast("Eşitleme prototipte çalışmaz"); });
    menuToggle(m, "autorenew", "Otomatik eşitle", true);
    m->addSeparator();
    menuSection(m, "Yayın");
    connect(menuItem(m, "cast", "Canlı tuval yayını…"), &QAction::triggered, this, [this] {
        showPlaceholder(this, "cast", "Canlı tuval yayını", "Açık tuvali yerel ağdaki telefon ya da tablete yansıt.");
    });
    connect(menuItem(m, "screen_share", "Mobil ekranı izle…"), &QAction::triggered, this, [this] {
        showPlaceholder(this, "screen_share", "Mobil ekranı izle", "Telefondaki çizimi bu bilgisayarda canlı izle.");
    });
    m->addSeparator();
    connect(menuItem(m, "settings", "Bağlantı ayarları…"), &QAction::triggered, this, [this] { showSettings(this, SettingsTab::Connection); });
    return m;
}

QMenu *MainWindow::accountMenu(QWidget *parent) {
    QMenu *m = themedMenu(parent);
    menuSection(m, "Yerel profil · Premium açık");
    connect(menuItem(m, "account_circle", "Profil…"), &QAction::triggered, this, [this] { showSettings(this, SettingsTab::Account); });
    connect(menuItem(m, "workspace_premium", "Premium özellikler…"), &QAction::triggered, this, [this] {
        showPlaceholder(this, "workspace_premium", "Premium özellikler", "Bütün Premium özellikler kullanılabilir.",
                        {"Gelişmiş efektler", "Arka plan silme", "Çizgi roman karakterleri", "Mekân arka planları", "Şablonlar", "Gelişmiş öneriler"});
    });
    connect(menuItem(m, "credit_card", "Abonelik…"), &QAction::triggered, this, [this] { showPlaceholder(this, "credit_card", "Abonelik"); });
    m->addSeparator();
    connect(menuItem(m, "ios_share", "Verilerimi dışa aktar…"), &QAction::triggered, this, [this] { showPlaceholder(this, "ios_share", "Verileri dışa aktar"); });
    connect(menuItem(m, "lock", "Gizlilik seçenekleri…"), &QAction::triggered, this, [this] { showSettings(this, SettingsTab::Account); });
    connect(menuItem(m, "settings", "Hesap ayarları…"), &QAction::triggered, this, [this] { showSettings(this, SettingsTab::Account); });
    return m;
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

static void wait(int ms) {
    QEventLoop loop;
    QTimer::singleShot(ms, &loop, &QEventLoop::quit);
    loop.exec();
}

void MainWindow::saveScreenshots(const QString &dir) {
    QDir().mkpath(dir);
    auto shot = [this, dir](const QString &name) {
        QApplication::processEvents();
        QWidget::grab().save(dir + "/" + name + ".png");
    };
    auto popupShot = [this, dir](const QString &tileText, const QString &name) {
        for (TopTile *t : findChildren<TopTile *>())
            if (t->isVisible() && (t->text() == tileText || t->text() == I18n::tr(tileText)) && t->menu()) {
                QMenu *m = t->menu();
                m->popup(t->mapToGlobal(QPoint(0, t->height() + 4)));
                wait(120);
                QPixmap base = QWidget::grab();
                QPainter p(&base);
                p.drawPixmap(mapFromGlobal(m->pos()), m->grab());
                p.end();
                base.save(dir + "/" + name + ".png");
                m->hide();
                return;
            }
    };
    auto dialogShot = [this, dir](const QString &name) {
        for (QWidget *w : QApplication::topLevelWidgets())
            if (auto *d = qobject_cast<ThemedDialog *>(w); d && d->isVisible()) {
                QPixmap base = QWidget::grab();
                QPainter p(&base);
                p.fillRect(base.rect(), QColor(0x1E, 0x1B, 0x4B, 60));
                const QPixmap dp = d->grab();
                p.drawPixmap((base.width() - dp.width()) / 2, (base.height() - dp.height()) / 2, dp);
                p.end();
                base.save(dir + "/" + name + ".png");
                d->done(0);
                return;
            }
    };
    auto later = [&](std::function<void()> open, const QString &name) {
        QTimer::singleShot(250, this, [dialogShot, name] { dialogShot(name); });
        open();
        wait(50);
    };

    const QStringList tabs = {"01-ana-sayfa", "02-tuvallerim", "03-kaydedilenler", "04-3b-cizimlerim"};
    for (int i = 0; i < tabs.size(); ++i) { showTab(MainTab(i)); shot(tabs[i]); }
    showTab(MainTab::Canvases);
    setListView(1, 1); shot("02b-tuvallerim-kucuk");
    setListView(1, 2); shot("02c-tuvallerim-liste");
    setListView(1, 3); shot("02d-tuvallerim-ayrintilar");
    setListView(1, 0);
    showTab(MainTab::Saved);
    setListView(2, 3); shot("03b-kaydedilenler-ayrintilar");
    setListView(2, 0);
    showTab(MainTab::Home);
    for (QString n : {"home_group_simple", "home_group_advanced"})
        if (auto *b = findChild<QAbstractButton *>(n)) {
            b->click();
            wait(500);
            shot(n == "home_group_simple" ? "05-ana-sayfa-basit" : "06-ana-sayfa-gelismis");
            b->click();
            wait(500);
        }
    popupShot("Yeni", "07-menu-yeni");
    popupShot("Ayarlar", "08-menu-ayarlar");
    popupShot("Mobil cihazlar", "09-menu-mobil");
    popupShot("Hesap", "09b-menu-hesap");
    later([this] { showSettings(this, SettingsTab::General); }, "10-ayarlar-genel");
    later([this] { showSettings(this, SettingsTab::Pen); }, "10b-ayarlar-kalem");
    later([this] { askNewCanvas(this, CanvasKind::Art, false); }, "11-yeni-tuval");
    later([this] { askOpenCanvas(this); }, "11b-tuval-ac");

    const QList<SampleCanvas> cs = sampleCanvases();
    int n = 20;
    for (CanvasKind k : {CanvasKind::Art, CanvasKind::Comic, CanvasKind::SimpleArt, CanvasKind::Notes, CanvasKind::Kids}) {
        const SampleCanvas *c = nullptr;
        for (const SampleCanvas &s : cs) if (s.kind == k) { c = &s; break; }
        const QString base = QString::number(n++) + "-" + QString(kindInfo(k).name).replace(' ', '-').replace('/', '-').toLower();
        openEditor(k, c ? c->name : "Tuval", c ? c->art : DemoArt::Kind::Kids, c ? c->size : kindInfo(k).size);
        shot(base);
        if (k == CanvasKind::Art) {
            m_editor->showPanel(1); shot(base + "-katmanlar");
            m_editor->showPanel(2); shot(base + "-ozellikler");
            m_editor->showPanel(-1);
            m_editor->openSheet("edit", "Fırça Seç"); shot(base + "-firca-sec");
            m_editor->closeSheet();
            popupShot("Kaydet", base + "-menu-kaydet");
            popupShot("Tuval", base + "-menu-tuval");
            m_editor->setMode(2); shot(base + "-ekle");
            m_editor->setMode(3); shot(base + "-duzenle");
            later([this] { showPlaceholder(this, "palette", "Renk"); }, base + "-renk-penceresi");
        }
        if (k == CanvasKind::Comic) { m_editor->setMode(2); shot(base + "-ekle"); }
    }
    openSketch3D("Uçan araba");
    shot("30-3b-cizim");
    m_editor->showPanel(1);
    shot("31-3b-katmanlar");
    showTab(MainTab::Home);
}
