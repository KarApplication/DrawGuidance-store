// Prototipin örnek verisi (gerçek veritabanı yok). Mobil uygulamadaki tuval türleri ve adları.
#pragma once
#include <QColor>
#include <QList>
#include <QString>

#include "DemoArt.h"

enum class CanvasKind { Art, Comic, SimpleArt, Notes, Kids };

struct KindInfo {
    QString name;     // canvas_kind_*
    QString hint;     // home_kind hint
    QString icon;     // Material Symbols adı
    QColor tint;
    bool simple;
    QString size;     // varsayılan boyut
};

KindInfo kindInfo(CanvasKind k);
QList<CanvasKind> simpleKinds();
QList<CanvasKind> advancedKinds();

struct SampleCanvas {
    QString name;
    CanvasKind kind;
    DemoArt::Kind art;
    QString size;
    QString leftAgo;   // "… bıraktın"
    QString timeSpent; // "2 sa 14 dk"
    QString folder;
    int pages = 1;
};

QList<SampleCanvas> sampleCanvases();
