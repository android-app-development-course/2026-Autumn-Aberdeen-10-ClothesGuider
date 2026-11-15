package cn.yizhuang.app.data

data class SampleGarment(val id: String, val name: String, val category: Category, val label: String, val asset: String)
object StudioCatalog {
    val scenes = listOf(StudioCopy.Catalog001, StudioCopy.Catalog002, StudioCopy.Catalog003, StudioCopy.Catalog004)
    val styles = listOf(StudioCopy.Catalog005, StudioCopy.Catalog006, StudioCopy.Catalog007, StudioCopy.Catalog008, StudioCopy.Catalog009, StudioCopy.Catalog010)
    val hairstyles = listOf(StudioCopy.Catalog011, StudioCopy.Catalog012, StudioCopy.Catalog013, StudioCopy.Catalog014)
    val samples = listOf(
        SampleGarment("sample-dress-1", StudioCopy.Catalog015, Category.DRESS, StudioCopy.Wardrobes013, "asset_04.png"),
        SampleGarment("sample-dress-2", StudioCopy.Catalog016, Category.DRESS, StudioCopy.Wardrobes013, "asset_05.png"),
        SampleGarment("sample-top-1", StudioCopy.Catalog017, Category.TOP, StudioCopy.Wardrobes012, "asset_03.png"),
        SampleGarment("sample-top-2", StudioCopy.Catalog018, Category.TOP, StudioCopy.Wardrobes012, "asset_06.png"),
        SampleGarment("sample-bottom-1", StudioCopy.Catalog019, Category.BOTTOM, StudioCopy.Catalog020, "asset_07.png"),
        SampleGarment("sample-bottom-2", StudioCopy.Catalog021, Category.BOTTOM, StudioCopy.Catalog020, "asset_08.png"),
        SampleGarment("sample-bottom-3", StudioCopy.Catalog022, Category.BOTTOM, StudioCopy.Catalog020, "asset_02.png"),
        SampleGarment("sample-bottom-4", StudioCopy.Catalog023, Category.BOTTOM, StudioCopy.Catalog020, "asset_09.png"),
        SampleGarment("sample-bottom-5", StudioCopy.Catalog024, Category.BOTTOM, StudioCopy.Catalog025, "asset_10.png"),
        SampleGarment("sample-bottom-6", StudioCopy.Catalog026, Category.BOTTOM, StudioCopy.Catalog025, "asset_11.png"),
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
