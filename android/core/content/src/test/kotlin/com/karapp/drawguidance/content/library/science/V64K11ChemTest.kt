package com.karapp.drawguidance.content.library.science

import com.karapp.drawguidance.content.library.science.chem.Chem
import com.karapp.drawguidance.content.library.science.chem.KnownMolecules
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** v64 K11 (fen planı Madde 7): bilinen molekül tablosu (amino asitler, nükleobazlar, şekerler, ilaçlar, iyonlar). */
class V64K11ChemTest {
    @Test
    fun everyKnownMoleculeIsValidAndUnique() {
        assertTrue(KnownMolecules.all.size >= 139)
        for (k in KnownMolecules.all) {
            val r = Chem.tryRead(k.smiles)
            assertNotNull("${k.name}: ${r.second}", r.first)
        }
        val dup = KnownMolecules.all.groupBy { it.signature }.filter { it.value.size > 1 }.map { g -> g.value.map { it.name } }
        assertTrue("aynı yapı iki kez: $dup", dup.isEmpty())
    }

    @Test
    fun namesAndFormulasFindThem() {
        for ((name, hill) in listOf("lösin" to "C6H13NO2", "adenin" to "C5H5N5", "kafein" to "C8H10N4O2", "aspirin" to "C9H8O4",
            "paracetamol" to "C8H9NO2", "sükroz" to "C12H22O11", "tryptophan" to "C11H12N2O2")) {
            val r = Chem.tryRead(name).first
            assertNotNull(name, r)
            assertEquals(name, hill, r!!.mol.hill().replace(Regex("[⁰¹²³⁴⁵⁶⁷⁸⁹⁺⁻]"), ""))
        }
        // SMILES yazılınca da bilinen ad bulunur
        assertEquals("kafein", Chem.tryRead("CN1C=NC2=C1C(=O)N(C)C(=O)N2C").first?.known?.name)
    }
}
