package com.karapp.drawguidance.content.library.science

import com.karapp.drawguidance.content.formula.FormulaCatalog
import com.karapp.drawguidance.content.library.ShapeLibrary
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** v64 K23 ders şekillerinin düzeyleri. iOS eşi `V64K23LevelTests`. */
class V64K23LevelTest {
    private val ids = ShapeLibrary.categories.flatMap { it.shapes }.map { it.id }.filter { it.startsWith("sci.") }.distinct()

    @Test
    fun everyLessonShapeIsReviewed() {
        assertEquals("Yeni ders şekli: düzeyini LessonLevel'da kararlaştırın, REVIEWED'ı artırın", LessonLevel.REVIEWED, ids.size)
        assertEquals("listede olmayan kimlik", emptyList<String>(), LessonLevel.ADVANCED.filter { it !in ids })
        val formulas = FormulaCatalog.categories.flatMap { it.templates }.map { it.id }; assertEquals(emptyList<String>(), LessonLevel.ADVANCED_FORMULAS.filter { it !in formulas })
        assertTrue(LessonLevel.ADVANCED_CHOICES.all { it in MolView.all || it in MolView.layers })
    }

    @Test
    fun basicKeepsHighSchoolContent() {
        for (id in listOf("sci.phys.projectile", "sci.chem.periodic_table", "sci.bio.dna", "sci.geo.pythagoras", "sci.space.seasons", "geo.star", "lib:sci.phys.ohm_graph")) assertTrue(id, LessonLevel.basic(id))
        assertFalse(LessonLevel.basic("sci.phys.carnot")); assertFalse(LessonLevel.basic("lib:sci.phys.transistor")); assertTrue(LessonLevel.basicFormula("algebra.quadratic_formula")); assertFalse(LessonLevel.basicFormula("calculus.taylor"))
        // eski şeklin seçili ileri görünümü Temel'de de seçilebilir kalır
        assertFalse(LessonLevel.choice(MolView.NEWMAN, MolView.BALL, true)); assertTrue(LessonLevel.choice(MolView.NEWMAN, MolView.NEWMAN, true)); assertTrue(LessonLevel.choice(MolView.NEWMAN, MolView.BALL, false)); assertTrue(LessonLevel.choice(MolView.LEWIS, MolView.BALL, true))
    }
}
