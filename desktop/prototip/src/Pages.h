// Bölüm sayfaları ve tuval ekranı (yalnız arayüz; arka planda işlem yok).
#pragma once
#include <QWidget>

#include "Model.h"

class MainWindow;
class QLabel;

QWidget *createHomePage(MainWindow *w);
QWidget *createCanvasesPage(MainWindow *w);
QWidget *createSavedPage(MainWindow *w);
QWidget *createModelsPage(MainWindow *w);

/** Sayfa iskeleti: kaydırılabilir içerik (ortalanmış, en çok [maxWidth] geniş). */
QWidget *scrollPage(QWidget *content, int maxWidth = 1180);

/** 3B görünüm (tel kafes, fareyle döndürülür). */
QWidget *createView3D(bool sample);

/** Tuval düzenleyici: 2B türler ve 3B çizim. Başlık çubuğundaki araç çubuğunu da kurar. */
class EditorPage : public QWidget {
    Q_OBJECT
public:
    explicit EditorPage(MainWindow *w);
    void open(CanvasKind kind, const QString &name, DemoArt::Kind art, const QString &size);
    void open3D(const QString &name, bool sample);
    QWidget *toolbar() const { return m_toolbar; }
    // ekran görüntüsü kipi için
    void showPanel(int tab);        // -1 kapalı; 0 Elemanlar/Nesneler, 1 Katmanlar, 2 Özellikler
    void setMode(int mode);
    void openSheet(const QString &icon, const QString &title);
    void closeSheet();
    QWidget *toolbarTile(const QString &text) const;
private:
    void rebuild();
    void buildToolbar();
    void toolClicked(const QString &icon, const QString &text);
    MainWindow *m_win;
    CanvasKind m_kind = CanvasKind::Art;
    bool m_3d = false, m_sample3d = false;
    QString m_name, m_size;
    DemoArt::Kind m_art = DemoArt::Kind::Landscape;
    int m_mode = 1;
    int m_panel = -1;
    QString m_sheetIcon, m_sheetTitle;
    QWidget *m_body = nullptr;
    QWidget *m_toolbar = nullptr;
    QWidget *m_workspace = nullptr;
};
