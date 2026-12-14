// Ana pencere: temaya uygun çerçevesiz pencere. Başlık çubuğunda üst menü (altı yazılı simgeler):
// Ana sayfa, Tuvallerim, Kaydedilenler, 3B Çizim | Yeni, Ayarlar | Mobil cihazlar, Hesap. Tuval ekranında
// başlık çubuğu tuvalin araç çubuğuna dönüşür.
#pragma once
#include <QButtonGroup>
#include <QMainWindow>
#include <QStackedWidget>

#include "Model.h"

class EditorPage;
class TitleBar;
class QMenu;

enum class MainTab { Home = 0, Canvases, Saved, Models };

class MainWindow : public QMainWindow {
    Q_OBJECT
public:
    MainWindow();
    void showTab(MainTab tab);
    void openEditor(CanvasKind kind, const QString &name, DemoArt::Kind art, const QString &size);
    void openSketch3D(const QString &name, bool sample = true);
    void newCanvas(CanvasKind kind);
    void new3D();
    void openCanvas();
    void toast(const QString &text);
    void backToMain();
    void setTitleContent(QWidget *w);
    void saveScreenshots(const QString &dir);

    // ortak açılır menüler (ana sayfa ve tuval ekranında aynı)
    QMenu *newMenu(QWidget *parent);
    QMenu *settingsMenu(QWidget *parent);
    QMenu *devicesMenu(QWidget *parent);
    QMenu *accountMenu(QWidget *parent);

protected:
    void changeEvent(QEvent *e) override;

private:
    TitleBar *m_title;
    QWidget *m_navBar;
    QStackedWidget *m_root;
    QStackedWidget *m_sections;
    QButtonGroup *m_navGroup;
    EditorPage *m_editor;
    MainTab m_tab = MainTab::Home;
};
