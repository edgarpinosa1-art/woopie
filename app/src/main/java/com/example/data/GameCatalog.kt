package com.example.data

import androidx.annotation.DrawableRes
import androidx.compose.ui.graphics.Color
import com.example.R

data class HeroDefinition(
    val id: String,
    val name: String,
    val title: String,
    val costCoins: Int,
    val perkLabel: String,
    val scoreMultiplier: Float,
    val magnetBonusSeconds: Float,
    val startsWithShield: Boolean,
    val startsWithTsinelas: Boolean,
    val primaryColor: Color,
    val accentColor: Color,
    @DrawableRes val portraitRes: Int?,
    val signatureLines: List<String>
)

data class CostumeDefinition(
    val id: String,
    val name: String,
    val description: String,
    val costCoins: Int,
    val hatStyle: String,
    val primaryFabric: Color,
    val accentFabric: Color
)

data class LocationTheme(
    val id: String,
    val name: String,
    val subtitle: String,
    val skyTop: Color,
    val skyBottom: Color,
    val roadColor: Color,
    val laneLineColor: Color,
    val wallColor: Color,
    val trimColor: Color
)

data class AchievementDefinition(
    val id: String,
    val title: String,
    val description: String,
    val rewardCoins: Int
)

data class EasterEggDefinition(
    val id: String,
    val title: String,
    val hint: String
)

enum class PowerUpType(
    val label: String,
    val subtitle: String,
    val durationSec: Float,
    val badgeColor: Color
) {
    TSINELAS("Tsinelas", "Auto-batong tsinelas laban sa Tanod!", 8f, Color(0xFFD62828)),
    SORBETES("Sorbetes", "Barya Magnet + Chill Slow-Mo!", 8f, Color(0xFF00A896)),
    TAHO("Mainit na Taho", "2x Score + Turbo Lakas!", 7f, Color(0xFFFB8500)),
    CONTIS("Contis Mango Bravo", "Golden Shield + Extra Puso!", 9f, Color(0xFFFFB703))
}

object GameCatalog {

    val heroes: List<HeroDefinition> = listOf(
        HeroDefinition(
            id = "rizal",
            name = "Jose Rizal",
            title = "Ilustrado Sprinter",
            costCoins = 0,
            perkLabel = "+15% Score Multiplier",
            scoreMultiplier = 1.15f,
            magnetBonusSeconds = 0f,
            startsWithShield = false,
            startsWithTsinelas = false,
            primaryColor = Color(0xFF162447),
            accentColor = Color(0xFFFFB703),
            portraitRes = R.drawable.img_hero_rizal,
            signatureLines = listOf(
                "Bilis takbo! Mas matulin ang pluma kaysa tanod!",
                "Noli Me Tangere—hindi mo ako mahahabol!",
                "Mag-aral ka muna ng pag-iwas sa lubak, tropa!"
            )
        ),
        HeroDefinition(
            id = "bonifacio",
            name = "Andres Bonifacio",
            title = "Supremo ng Kalye",
            costCoins = 120,
            perkLabel = "Starts with Tsinelas Throw",
            scoreMultiplier = 1.10f,
            magnetBonusSeconds = 0f,
            startsWithShield = false,
            startsWithTsinelas = true,
            primaryColor = Color(0xFFD62828),
            accentColor = Color(0xFFFFF8EE),
            portraitRes = R.drawable.img_hero_bonifacio,
            signatureLines = listOf(
                "Sugod mga kapatid! Iwasan ang kariton!",
                "Walang pagod-pagod, Supremo ng kalye 'to!",
                "Punitin ang balakid! Takbo nang todo!"
            )
        ),
        HeroDefinition(
            id = "gabriela",
            name = "Gabriela Silang",
            title = "Lakambini ng Bilis",
            costCoins = 220,
            perkLabel = "+4s Sorbetes Magnet",
            scoreMultiplier = 1.20f,
            magnetBonusSeconds = 4f,
            startsWithShield = false,
            startsWithTsinelas = false,
            primaryColor = Color(0xFF1B7F5C),
            accentColor = Color(0xFFFFB703),
            portraitRes = R.drawable.img_hero_gabriela,
            signatureLines = listOf(
                "Walang makakapigil sa Lakambini ng kalye!",
                "Lahat ng barya, sa akin ang punta!",
                "Tingin sa harap, beshie, may banderitas!"
            )
        ),
        HeroDefinition(
            id = "lapulapu",
            name = "Lapu-Lapu",
            title = "Datu ng Dalampasigan",
            costCoins = 340,
            perkLabel = "Starts with Golden Shield",
            scoreMultiplier = 1.25f,
            magnetBonusSeconds = 2f,
            startsWithShield = true,
            startsWithTsinelas = false,
            primaryColor = Color(0xFF0077B6),
            accentColor = Color(0xFFFFB703),
            portraitRes = null,
            signatureLines = listOf(
                "Datu mode on! Hindi tatablan ng harang!",
                "Sa Mactan o sa Intramuros, tuloy ang laban!",
                "Mainit na taho ang sikreto ng lakas!"
            )
        )
    )

    val costumes: List<CostumeDefinition> = listOf(
        CostumeDefinition(
            id = "default",
            name = "Classic Bayani",
            description = "Signature outfit ng paborito mong bayani.",
            costCoins = 0,
            hatStyle = "NONE",
            primaryFabric = Color(0xFF162447),
            accentFabric = Color(0xFFFFB703)
        ),
        CostumeDefinition(
            id = "katipunero",
            name = "Katipunero Suit",
            description = "Puting camisa de chino, pulang alampay, at salakot!",
            costCoins = 100,
            hatStyle = "SALAKOT",
            primaryFabric = Color(0xFFFDF8F0),
            accentFabric = Color(0xFFD62828)
        ),
        CostumeDefinition(
            id = "ilustrado",
            name = "Ilustrado Coat",
            description = "Gintong butones, bow tie, at sumbrerong pang-lakad.",
            costCoins = 160,
            hatStyle = "BOWLER",
            primaryFabric = Color(0xFF0B2545),
            accentFabric = Color(0xFFFFB703)
        ),
        CostumeDefinition(
            id = "barong",
            name = "Barong & Shades",
            description = "Pang-fiesta Barong Tagalog na may cool sunglasses!",
            costCoins = 220,
            hatStyle = "SHADES",
            primaryFabric = Color(0xFFFAF0DC),
            accentFabric = Color(0xFF00A896)
        ),
        CostumeDefinition(
            id = "tsinelas_street",
            name = "Pambahay Streetwear",
            description = "Sando, jersey shorts, at neon na tsinelas pang-kalye!",
            costCoins = 80,
            hatStyle = "CAP",
            primaryFabric = Color(0xFFFB8500),
            accentFabric = Color(0xFF0B2545)
        )
    )

    val locations: List<LocationTheme> = listOf(
        LocationTheme(
            id = "intramuros",
            name = "Intramuros Cobblestones",
            subtitle = "Banderitas, lumang pader, at tanod patrol!",
            skyTop = Color(0xFFFF9F1C),
            skyBottom = Color(0xFFFFE082),
            roadColor = Color(0xFF5C4D42),
            laneLineColor = Color(0xFFD8C3A5),
            wallColor = Color(0xFFB5835A),
            trimColor = Color(0xFFD62828)
        ),
        LocationTheme(
            id = "divisoria",
            name = "Divisoria Night Market",
            subtitle = "Neon jeepneys, ukay stalls, at kariton!",
            skyTop = Color(0xFF141E30),
            skyBottom = Color(0xFF3F2B96),
            roadColor = Color(0xFF2D3142),
            laneLineColor = Color(0xFFFFB703),
            wallColor = Color(0xFFE76F51),
            trimColor = Color(0xFF00F5D4)
        ),
        LocationTheme(
            id = "edsa",
            name = "EDSA Golden Flyover",
            subtitle = "Bus lane cones, billboard arches, walang preno!",
            skyTop = Color(0xFF0077B6),
            skyBottom = Color(0xFF90E0EF),
            roadColor = Color(0xFF3D405B),
            laneLineColor = Color(0xFFF4F1DE),
            wallColor = Color(0xFF6D7280),
            trimColor = Color(0xFFFFB703)
        ),
        LocationTheme(
            id = "baguio",
            name = "Baguio Pine Trail",
            subtitle = "Malamig na hangin, strawberry stalls, at taho!",
            skyTop = Color(0xFF1B4332),
            skyBottom = Color(0xFF74C69D),
            roadColor = Color(0xFF4A4E69),
            laneLineColor = Color(0xFFD8F3DC),
            wallColor = Color(0xFF2D6A4F),
            trimColor = Color(0xFFFF4D6D)
        )
    )

    val achievements: List<AchievementDefinition> = listOf(
        AchievementDefinition("first_run", "Unang Takbo", "Tapusin ang una mong laban sa kalye.", 25),
        AchievementDefinition("barya_collector", "Barya Millionaire", "Mag-ipon ng 100+ Barya sa profile.", 40),
        AchievementDefinition("katipunero_drip", "Porma ng Supremo", "Mag-unlock ng kahit isang bagong costume.", 50),
        AchievementDefinition("boss_buster", "Talo ang Kontrabida!", "Talunin ang Kontrabida Boss sa chase stage.", 80),
        AchievementDefinition("easter_hunter", "Alamat Hunter", "Mahanap ang 2+ hidden Easter eggs.", 60),
        AchievementDefinition("marathon_bayani", "Bayani Marathon", "Umabot ng 600 metro sa isang takbo.", 75)
    )

    val easterEggs: List<EasterEggDefinition> = listOf(
        EasterEggDefinition("agik_echo", "Misteryo ng \"Agik!\"", "Lumabas ang biglaang Agik sound habang umiiwas!"),
        EasterEggDefinition("golden_jeep", "Gintong Jeepney", "Nakita at nakuha ang bihirang Golden Jeepney charm!"),
        EasterEggDefinition("noli_scroll", "Sikretong Pahina", "Nakakuha ng 3 power-up sa iisang takbo!"),
        EasterEggDefinition("kalabaw_bell", "Kampana ng Intramuros", "Nakipagsabayan at tumalo sa Kontrabida Boss!")
    )

    val artistaPayoLines: List<String> = listOf(
        "Payo ni Kuya Cardo: Tingin sa tatlong lane, wag lang sa crush!",
        "Tita Glow: Mag-sorbetes ka muna, mainit ang habulan!",
        "Kuya Bitoy: Para kang WiFi sa probinsya—minsan nawawala, pero laban!",
        "Ate Vi: Tuloy ang takbo, darling! May Contis sa dulo!",
        "Coach Kanto: Higop muna ng mainit na taho para sa dagdag lakas!",
        "Sabi sa viral vid: Bakit ka tumatakbo? Kasi may tanod sa likod!",
        "Pinoy Wisdom: Kung nadapa, tayo agad—barya lang sa umaga 'yan!"
    )

    val stumbleIdiomLines: List<String> = listOf(
        "Agik! Muntik na ako roon ah!",
        "Aray ko po, nadapa sa lubak!",
        "Susmaryosep! Lumipad ang tsinelas ko!",
        "Hala siya! Nakaharang ang kariton!",
        "Teka lang, hindi ako nakapag-stretching!",
        "Sayang! Bawi tayo next round, tropa!"
    )

    val opm90sSingAlongLyrics: List<String> = listOf(
        "♪ Heto na tayo sa kalye ng Maynila... takbo lang nang takbo! ♪",
        "♪ Kahit mainit ang araw, may sorbetes sa kanto ng Intramuros! ♪",
        "♪ Kasama ang barkada, walang iwanan sa habulan ng tadhana! ♪",
        "♪ Gitara at bandurria, tugtugan hanggang umaga, laban Bayani! ♪",
        "♪ Oh kay sarap tumakbo kapag may mainit na taho sa umaga! ♪"
    )

    fun heroById(id: String): HeroDefinition =
        heroes.firstOrNull { it.id == id } ?: heroes.first()

    fun costumeById(id: String): CostumeDefinition =
        costumes.firstOrNull { it.id == id } ?: costumes.first()

    fun locationById(id: String): LocationTheme =
        locations.firstOrNull { it.id == id } ?: locations.first()
}
