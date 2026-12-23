package com.karapp.drawguidance.content.library.science

import com.karapp.drawguidance.content.library.Audience
import com.karapp.drawguidance.content.library.LibCategory

/** Biyoloji ve tıp: hücreler, organlar, sistemler, mikroskop ve çiçek (çizimler `SciOrgans`, `SciAnatomy`, `SciCellArt`). */
internal object Biology {
    val category: LibCategory by lazy {
        LibCategory(
            id = "sci_biology",
            title = "Biyoloji & Tıp",
            audience = Audience.NOTES,
            section = "Fen",
            shapes = (SCI_ORGANS + PopulationModel).map { it.shape },
        )
    }
}
