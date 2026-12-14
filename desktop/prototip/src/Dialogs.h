// Pencereler: Ayarlar (sekmeli), Yeni tuval, Tuval aç, yer tutucu pencereler.
#pragma once
#include <QAbstractButton>
#include <QStringList>

#include "Chrome.h"
#include "Model.h"

class QComboBox;

/** Açma kapama anahtarı. */
class NeuSwitch : public QAbstractButton {
public:
    explicit NeuSwitch(bool on);
protected:
    void paintEvent(QPaintEvent *) override;
};

QComboBox *combo(const QStringList &items, int index = 0);
QWidget *chipRow(const QStringList &items, int sel, const QStringList &icons = {});
QWidget *settingRow(const QString &title, const QString &hint, QWidget *control);
QWidget *settingsCard(const QString &icon, const QString &title, const QString &desc, QWidget *trailing, const QList<QWidget *> &rows = {});

enum class SettingsTab { General = 0, Drawing, Pen, Saving, Connection, Account, Advanced };
QStringList settingsTabNames();
QStringList settingsTabIcons();
void showSettings(QWidget *parent, SettingsTab tab);

struct NewCanvasResult {
    bool ok = false;
    CanvasKind kind = CanvasKind::Art;
    bool is3d = false;
    QString name, size;
};
/** Mobildeki tuval formu: tür, ad, şablon, boyut, arka plan rengi, kâğıt, sayfa sayısı, yapay zekâ. */
NewCanvasResult askNewCanvas(QWidget *parent, CanvasKind kind, bool is3d = false);

/** Tuval aç penceresi; seçilen örnek tuvalin sırasını döndürür (-1: vazgeçildi). 3B çizim için -2-sıra. */
int askOpenCanvas(QWidget *parent);

/** Yer tutucu pencere: gerçek içerik sonraki aşamada bağlanacak. items: örnek seçenek adları. */
void showPlaceholder(QWidget *parent, const QString &icon, const QString &title, const QString &desc = {}, const QStringList &items = {});
