// Ana pencere: mobilin yatay düzenindeki sol dikey menü (MainNavRail) + bölüm sayfaları; tuval ekranları tam pencere.
#pragma once
#include <QButtonGroup>
#include <QMainWindow>
#include <QStackedWidget>

#include "Model.h"

class RailItem;
class EditorPage;
class Sketch3DPage;

enum class MainTab { Home = 0, Canvases, Saved, Models, Settings };

class MainWindow : public QMainWindow {
    Q_OBJECT
public:
    MainWindow();
    void showTab(MainTab tab);
    void openEditor(CanvasKind kind, const QString &name, DemoArt::Kind art, const QString &size);
    void openSketch3D(const QString &name);
    void newCanvas(CanvasKind kind);
    void new3D();
    void toast(const QString &text);
    /** Ekran görüntüsü kipi: bütün ekranları sırayla PNG olarak kaydeder (yalnız geliştirme için). */
    void saveScreenshots(const QString &dir);
    void backToMain();

private:
    QStackedWidget *m_root;      // 0: bölümler, 1: tuval düzenleyici, 2: 3B
    QStackedWidget *m_sections;  // Ana sayfa, Tuvallerim, ...
    QButtonGroup *m_railGroup;
    EditorPage *m_editor;
    Sketch3DPage *m_sketch;
    MainTab m_tab = MainTab::Home;
};
