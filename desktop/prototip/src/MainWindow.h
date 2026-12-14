// Ana pencere: temaya uygun çerçevesiz pencere. Başlık çubuğunda üst menü (altı yazılı simgeler):
// Ana sayfa, Tuvallerim, Kaydedilenler, 3B Çizim | Yeni, Ayarlar | Mobil cihazlar, Hesap. Tuval ekranında
// başlık çubuğu tuvalin araç çubuğuna dönüşür.
#pragma once
#include <QButtonGroup>
#include <QMainWindow>
#include <QMap>
#include <QStackedWidget>
#include <functional>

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
    QMenu *settingsMenu(QWidget *parent, bool editor = false);
    QMenu *viewMenu(QWidget *parent, int page);
    QMenu *sortMenu(QWidget *parent, int page);

    // liste görünümü (0 büyük kare, 1 küçük kare, 2 liste, 3 ayrıntılar) ve sıralama; sayfalar ile araç çubuğu ortak
    void setListView(int page, int mode);
    void setListSort(int page, int key);
    void onListView(int page, std::function<void(int)> f) { m_viewSetters[page] << f; }
    void onListSort(int page, std::function<void(int)> f) { m_sortSetters[page] << f; }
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
    QStackedWidget *m_pageBars = nullptr;
    QMap<int, QList<std::function<void(int)>>> m_viewSetters, m_sortSetters;
    QMap<int, QList<QAction *>> m_viewActions;
};
