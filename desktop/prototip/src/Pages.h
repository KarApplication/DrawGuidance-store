// Bölüm sayfaları ve tuval ekranları (yalnız arayüz; arka planda işlem yok).
#pragma once
#include <QWidget>

#include "Model.h"

class MainWindow;
class QLabel;
class QStackedWidget;
class QHBoxLayout;
class QVBoxLayout;
class NeuIconButton;
class NeuButton;

QWidget *createHomePage(MainWindow *w);
QWidget *createCanvasesPage(MainWindow *w);
QWidget *createSavedPage(MainWindow *w);
QWidget *createModelsPage(MainWindow *w);
QWidget *createSettingsPage(MainWindow *w);

/** Sayfa iskeleti: üst başlık + kaydırılabilir içerik (ortalanmış, en çok [maxWidth] geniş). */
QWidget *scrollPage(QWidget *content, int maxWidth = 1180);

/** Tuval düzenleyici (gelişmiş ve basit modlar, not alma, çizgi roman, çocuk). */
class EditorPage : public QWidget {
    Q_OBJECT
public:
    explicit EditorPage(MainWindow *w);
    void open(CanvasKind kind, const QString &name, DemoArt::Kind art, const QString &size);
    /** Ekran görüntüsü kipinde panelleri sırayla açmak için. */
    void showPanel(int tab);  // -1: kapalı, 0: Fırça/Özellikler, 1: Elemanlar, 2: Katmanlar
    void setMode(int mode);   // 0 Seç, 1 Çiz, 2 Ekle, 3 Düzenle
    void showAddMenu(bool on);
    void showBrushPicker(bool on);
private:
    void rebuild();
    MainWindow *m_win;
    CanvasKind m_kind = CanvasKind::Art;
    QString m_name, m_size;
    DemoArt::Kind m_art = DemoArt::Kind::Landscape;
    int m_mode = 1;
    int m_panel = -1;
    bool m_addMenu = false, m_brushPicker = false;
    QWidget *m_body = nullptr;
};

/** 3B Çizim ekranı. */
class Sketch3DPage : public QWidget {
    Q_OBJECT
public:
    explicit Sketch3DPage(MainWindow *w);
    void open(const QString &name);
private:
    MainWindow *m_win;
    QLabel *m_title = nullptr;
};
