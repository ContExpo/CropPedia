package contexpo.croppedia.app.feature.varieties

import contexpo.croppedia.app.data.model.Variety

/** Sample data used only by Compose previews. */
internal object VarietyPreviewData {
    val tomato = Variety(
        id = 1,
        name = "Pomodoro Cuore di Bue",
        species = "Solanum lycopersicum",
        family = "Solanaceae",
        category = "ortaggio",
        description = "Varietà a frutto grosso, polposo e poco acido, ottimo per l'insalata.",
        cultivationNotes = "Semina in semenzaio a caldo, trapianto quando non c'è più rischio di gelo. Tutorare le piante.",
        sowingMonths = setOf(2, 3),
        transplantMonths = setOf(5),
        harvestMonths = setOf(7, 8, 9),
        sowingDepthCm = 0.5f,
        spacingPlantCm = 50,
        spacingRowCm = 100,
        sunExposure = "pieno sole",
        waterNeeds = "alto",
        soilNotes = "Terreno ricco e drenato",
        germinationDaysMin = 6,
        germinationDaysMax = 10,
        harvestDaysMin = 90,
        harvestDaysMax = 120,
        companions = "basilico|carota",
        antagonists = "patata|finocchio",
        pestsDiseases = "peronospora, dorifora",
        seedSource = "Fornitore X",
        tags = "tradizionale|grosso",
        notes = "Ottimi risultati l'anno scorso.",
    )

    val basil = Variety(
        id = 2,
        name = "Basilico genovese",
        species = "Ocimum basilicum",
        category = "aromatica",
        sowingMonths = setOf(3, 4, 5),
        tags = "estate",
    )

    val all = listOf(tomato, basil)
}
