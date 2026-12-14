#include "Model.h"

KindInfo kindInfo(CanvasKind k) {
    switch (k) {
    case CanvasKind::Art:
        return {"Vektörel Çizim", "Serbestçe çiz ve boya", "brush", QColor(0x63, 0x66, 0xF1), false, "1000 × 1414"};
    case CanvasKind::Comic:
        return {"Çizgi roman", "Kendi hikâyeni anlat", "auto_stories", QColor(0xF4, 0x3F, 0x5E), false, "1240 × 1754"};
    case CanvasKind::SimpleArt:
        return {"Çizim", "Kolayca çizmeye başla", "gesture", QColor(0x8B, 0x5C, 0xF6), true, "1000 × 1414"};
    case CanvasKind::Notes:
        return {"Çalışma / Not", "Dersler ve fikirler için", "edit_note", QColor(0x0E, 0xA5, 0xE9), true, "1240 × 1754"};
    case CanvasKind::Kids:
        return {"Çocuklar için çizim", "Çocuklar için eğlenceli boyama", "child_care", QColor(0xF5, 0x9E, 0x0B), true, "1200 × 900"};
    }
    return {};
}

QList<CanvasKind> simpleKinds() { return {CanvasKind::SimpleArt, CanvasKind::Notes, CanvasKind::Kids}; }
QList<CanvasKind> advancedKinds() { return {CanvasKind::Art, CanvasKind::Comic}; }

QList<SampleCanvas> sampleCanvases() {
    return {
        {"Gün batımı", CanvasKind::Art, DemoArt::Kind::Landscape, "1600 × 1200", "12 dakika önce", "2 sa 14 dk", "Manzaralar"},
        {"Fen notu", CanvasKind::Notes, DemoArt::Kind::Note, "1240 × 1754", "1 saat önce", "1 sa 40 dk", "Okul", 3},
        {"Kahraman", CanvasKind::Comic, DemoArt::Kind::Comic, "1240 × 1754", "dün", "58 dk", "", 4},
        {"Demlik", CanvasKind::Art, DemoArt::Kind::Teapot, "1000 × 1414", "2 gün önce", "35 dk", ""},
        {"Portre çalışması", CanvasKind::SimpleArt, DemoArt::Kind::Portrait, "1000 × 1414", "3 gün önce", "27 dk", ""},
        {"Dinozor", CanvasKind::Kids, DemoArt::Kind::Kids, "1200 × 900", "5 gün önce", "18 dk", ""},
        {"Proje akışı", CanvasKind::Notes, DemoArt::Kind::Diagram, "1240 × 1754", "1 hafta önce", "12 dk", "Okul", 2},
    };
}
