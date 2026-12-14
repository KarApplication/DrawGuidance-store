// DrawGuidance masaüstü prototipi (yalnız arayüz). Arka planda veritabanı, ağ ya da yapay zekâ işlemi yoktur.
#include <QApplication>
#include <QPalette>
#include <QStyleFactory>
#include <QTimer>

#include "MainWindow.h"
#include "Theme.h"

int main(int argc, char *argv[]) {
    QApplication::setHighDpiScaleFactorRoundingPolicy(Qt::HighDpiScaleFactorRoundingPolicy::PassThrough);
    QApplication app(argc, argv);
    QApplication::setApplicationName("DrawGuidance");
    QApplication::setOrganizationName("KarApplication");
    QApplication::setStyle(QStyleFactory::create("Fusion"));
    QApplication::setFont(Theme::font(14));

    QPalette pal;
    pal.setColor(QPalette::Window, Theme::background);
    pal.setColor(QPalette::Base, Theme::paper);
    pal.setColor(QPalette::AlternateBase, Theme::background);
    pal.setColor(QPalette::Button, Theme::background);
    pal.setColor(QPalette::WindowText, Theme::content);
    pal.setColor(QPalette::Text, Theme::content);
    pal.setColor(QPalette::ButtonText, Theme::content);
    pal.setColor(QPalette::PlaceholderText, Theme::contentMuted);
    pal.setColor(QPalette::Highlight, Theme::accent);
    pal.setColor(QPalette::HighlightedText, Qt::white);
    pal.setColor(QPalette::ToolTipBase, Theme::content);
    pal.setColor(QPalette::ToolTipText, Qt::white);
    app.setPalette(pal);
    app.setStyleSheet(QString(
        "QToolTip{background:%1;color:white;border:none;border-radius:8px;padding:6px 10px;}"
        "QComboBox{background:%2;border:1px solid %3;border-radius:14px;padding:7px 14px;min-height:22px;}"
        "QComboBox::drop-down{border:none;width:26px;}"
        "QComboBox QAbstractItemView{background:white;border:1px solid %3;selection-background-color:%4;selection-color:%5;outline:0;}"
        "QSlider{min-height:28px;}"
        "QSlider::groove:horizontal{height:6px;border-radius:3px;background:rgba(44,53,71,0.12);}"
        "QSlider::sub-page:horizontal{height:6px;border-radius:3px;background:%4;}"
        "QSlider::handle:horizontal{width:20px;height:20px;margin:-7px 0;border-radius:10px;background:white;border:2px solid %4;}"
        "QScrollBar:vertical{background:transparent;width:10px;margin:4px 2px;}"
        "QScrollBar::handle:vertical{background:rgba(44,53,71,0.22);border-radius:3px;min-height:40px;}"
        "QScrollBar:horizontal{background:transparent;height:8px;margin:0 4px;}"
        "QScrollBar::handle:horizontal{background:rgba(44,53,71,0.18);border-radius:3px;min-width:40px;}"
        "QScrollBar::add-line,QScrollBar::sub-line{width:0;height:0;}"
        "QScrollBar::add-page,QScrollBar::sub-page{background:transparent;}")
        .arg(Theme::hex(Theme::content), Theme::hex(Theme::background), Theme::outlineStrong().name(QColor::HexArgb),
             Theme::hex(Theme::accent), "white"));

    MainWindow w;
    const QStringList args = app.arguments();
    const int shots = args.indexOf("--shots");
    if (shots > 0 && shots + 1 < args.size()) {
        w.resize(1440, 900);
        w.show();
        QTimer::singleShot(300, &w, [&] { w.saveScreenshots(args[shots + 1]); app.quit(); });
        return app.exec();
    }
    w.show();
    return app.exec();
}
