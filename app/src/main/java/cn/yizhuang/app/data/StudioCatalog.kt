package cn.yizhuang.app.data

data class SampleGarment(val id: String, val name: String, val category: Category, val label: String,
    val asset: String, val description: String)
object StudioCatalog {
    val scenes = listOf(StudioCopy.Catalog001, StudioCopy.Catalog002, StudioCopy.Catalog003, StudioCopy.Catalog004)
    val styles = listOf(StudioCopy.Catalog005, StudioCopy.Catalog006, StudioCopy.Catalog007, StudioCopy.Catalog008, StudioCopy.Catalog009, StudioCopy.Catalog010)
    val hairstyles = listOf(StudioCopy.Catalog011, StudioCopy.Catalog012, StudioCopy.Catalog013, StudioCopy.Catalog014)
    val samples = listOf(
        SampleGarment("sample-oatmeal-top", StudioCopy.SampleOatmealTopName, Category.TOP, StudioCopy.Wardrobes012,
            "clothes/oatmeal-asymmetric-top.jpg", StudioCopy.SampleOatmealTopDescription),
        SampleGarment("sample-yellow-cardigan", StudioCopy.SampleYellowCardiganName, Category.TOP, StudioCopy.Wardrobes012,
            "clothes/yellow-tie-cardigan.jpg", StudioCopy.SampleYellowCardiganDescription),
        SampleGarment("sample-black-collar-top", StudioCopy.SampleBlackCollarTopName, Category.TOP, StudioCopy.Wardrobes012,
            "clothes/black-striped-collar-top.jpg", StudioCopy.SampleBlackCollarTopDescription),
        SampleGarment("sample-ivory-trousers", StudioCopy.SampleIvoryTrousersName, Category.BOTTOM, StudioCopy.Catalog020,
            "clothes/ivory-wide-leg-trousers.jpg", StudioCopy.SampleIvoryTrousersDescription),
        SampleGarment("sample-lace-jeans", StudioCopy.SampleLaceJeansName, Category.BOTTOM, StudioCopy.Catalog020,
            "clothes/light-blue-lace-jeans.jpg", StudioCopy.SampleLaceJeansDescription),
        SampleGarment("sample-brown-asymmetric-skirt", StudioCopy.SampleBrownSkirtName, Category.BOTTOM, StudioCopy.Catalog025,
            "clothes/brown-asymmetric-skirt.jpg", StudioCopy.SampleBrownSkirtDescription),
        SampleGarment("sample-plaid-ruffle-skirt", StudioCopy.SamplePlaidSkirtName, Category.BOTTOM, StudioCopy.Catalog025,
            "clothes/brown-plaid-ruffle-skirt.jpg", StudioCopy.SamplePlaidSkirtDescription),
        SampleGarment("sample-charcoal-pleated-skirt", StudioCopy.SamplePleatedSkirtName, Category.BOTTOM, StudioCopy.Catalog025,
            "clothes/charcoal-pleated-skirt.jpg", StudioCopy.SamplePleatedSkirtDescription),
    )
    val natural = MakeupLook("natural", StudioCopy.Catalog027, StudioCopy.Catalog028, 12,
        listOf(StudioCopy.Tutorial042, StudioCopy.Tutorial038, StudioCopy.Tutorial040, StudioCopy.Catalog029), listOf(
            TutorialStep(StudioCopy.Catalog030, StudioCopy.Catalog031, StudioCopy.Tutorial042, StudioCopy.Catalog032, StudioCopy.Catalog033),
            TutorialStep(StudioCopy.Catalog034, StudioCopy.Catalog035, StudioCopy.Tutorial038, StudioCopy.Catalog036, StudioCopy.Catalog037),
            TutorialStep(StudioCopy.Catalog038, StudioCopy.Catalog039, StudioCopy.Tutorial040, StudioCopy.Catalog040, StudioCopy.Catalog041),
            TutorialStep(StudioCopy.Catalog042, StudioCopy.Catalog043, StudioCopy.Catalog029, StudioCopy.Catalog044, StudioCopy.Catalog045),
            TutorialStep(StudioCopy.Catalog046, StudioCopy.Catalog047, StudioCopy.Wardrobes016, StudioCopy.Catalog048, StudioCopy.Catalog049),
        ))
    val looks = listOf(natural,
        natural.copy(id = "soft-date", title = StudioCopy.Catalog050, intro = StudioCopy.Catalog051, minutes = 15),
        natural.copy(id = "contour", title = StudioCopy.Catalog052, intro = StudioCopy.Catalog053, minutes = 15))
}
