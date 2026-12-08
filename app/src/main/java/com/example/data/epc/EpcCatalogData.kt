package com.example.data.epc

import com.example.data.vin.BrandGroup

enum class PartCategory(val titleTr: String) {
    ENGINE_FILTER("Motor & Filtre"),
    BRAKES("Fren Sistemi"),
    SUSPENSION("Süspansiyon"),
    LIGHTING_BODY("Aydınlatma & Kaporta"),
    CLUTCH_TRANS("Debriyaj & Şanzıman")
}

data class AftermarketAlt(
    val brand: String,
    val code: String,
    val priceTry: Double
)

data class EpcPart(
    val calloutNumber: Int,
    val oemCode: String,
    val supersededCode: String? = null,
    val nameTr: String,
    val mechanicAliases: List<String>,
    val category: PartCategory,
    val brandGroup: BrandGroup,
    val oemPriceTry: Double,
    val alternatives: List<AftermarketAlt>,
    val diagramXFraction: Float,
    val diagramYFraction: Float,
    val compatibilityNote: String
)

object EpcCatalogRepository {

    // "Tamirci Dili" (Turkish Mechanic Slang & Synonym Dictionary)
    private val mechanicSynonyms: Map<String, List<String>> = mapOf(
        "kuyruk farı" to listOf("stop lambası", "arka stop"),
        "arka far" to listOf("stop lambası", "arka stop"),
        "stop" to listOf("stop lambası"),
        "yağ süzgeci" to listOf("yağ filtresi"),
        "balata" to listOf("fren balata", "ön fren", "arka fren", "debriyaj"),
        "triger" to listOf("triger kayış", "eksantrik", "devirdaim"),
        "bilye" to listOf("porya", "rulman", "debriyaj bilyası"),
        "salıncak" to listOf("salıncak kolu", "rotil"),
        "z rot" to listOf("viraj demir", "askı rotu"),
        "radyatör" to listOf("soğutma radyatörü", "su radyatörü"),
        "buji" to listOf("ateşleme", "kızdırma"),
        "volant" to listOf("debriyaj", "baskı balata"),
        "enjektör" to listOf("yakıt", "mazot")
    )

    private val partsCatalog: List<EpcPart> = listOf(
        // VAG Group
        EpcPart(
            calloutNumber = 1,
            oemCode = "03L115562",
            supersededCode = "03L115466",
            nameTr = "Yağ Filtresi (Eleman Tip)",
            mechanicAliases = listOf("yağ süzgeci", "yağ filtresi", "tdi filtre"),
            category = PartCategory.ENGINE_FILTER,
            brandGroup = BrandGroup.VAG,
            oemPriceTry = 540.0,
            alternatives = listOf(
                AftermarketAlt("Mann-Filter", "HU 7008 z", 385.0),
                AftermarketAlt("Bosch", "F 026 407 023", 360.0),
                AftermarketAlt("Mahle", "OX 388D", 395.0)
            ),
            diagramXFraction = 0.24f,
            diagramYFraction = 0.65f,
            compatibilityNote = "1.6 TDI / 2.0 TDI Common Rail motorlar ile uyumlu"
        ),
        EpcPart(
            calloutNumber = 2,
            oemCode = "03L198119F",
            supersededCode = "04L198119A",
            nameTr = "Triger Kayış & Devirdaim Seti",
            mechanicAliases = listOf("triger", "eksantrik kayışı", "zamanlama seti", "devirdaim"),
            category = PartCategory.ENGINE_FILTER,
            brandGroup = BrandGroup.VAG,
            oemPriceTry = 6850.0,
            alternatives = listOf(
                AftermarketAlt("INA", "530 0550 32", 4950.0),
                AftermarketAlt("Continental", "CT1139WP6", 5100.0),
                AftermarketAlt("Gates", "KP25649XS", 4820.0)
            ),
            diagramXFraction = 0.22f,
            diagramYFraction = 0.28f,
            compatibilityNote = "Gergi bilyası, avare bilya ve su pompası dahil komple set"
        ),
        EpcPart(
            calloutNumber = 3,
            oemCode = "03L145701E",
            nameTr = "Turboşarj Komplesi (VGT)",
            mechanicAliases = listOf("turbo", "salyangoz", "turbin"),
            category = PartCategory.ENGINE_FILTER,
            brandGroup = BrandGroup.VAG,
            oemPriceTry = 28900.0,
            alternatives = listOf(
                AftermarketAlt("BorgWarner", "54399880136", 21400.0),
                AftermarketAlt("Garrett", "775517-5002S", 22100.0)
            ),
            diagramXFraction = 0.50f,
            diagramYFraction = 0.22f,
            compatibilityNote = "Vakum aktüatörlü değişken geometrili turbo"
        ),
        EpcPart(
            calloutNumber = 4,
            oemCode = "1K0698151F",
            supersededCode = "5Q0698151B",
            nameTr = "Ön Fren Balata Takımı (Sensörlü)",
            mechanicAliases = listOf("ön balata", "fren balatası", "balata"),
            category = PartCategory.BRAKES,
            brandGroup = BrandGroup.VAG,
            oemPriceTry = 2450.0,
            alternatives = listOf(
                AftermarketAlt("Bosch", "0 986 494 019", 1320.0),
                AftermarketAlt("TRW", "GDB1550", 1450.0),
                AftermarketAlt("Brembo", "P 85 075", 1680.0)
            ),
            diagramXFraction = 0.78f,
            diagramYFraction = 0.72f,
            compatibilityNote = "288mm / 312mm ön diskler için aşınma ikaz fişli"
        ),
        EpcPart(
            calloutNumber = 5,
            oemCode = "1K0615301AA",
            nameTr = "Ön Havalandırmalı Fren Diski (312mm)",
            mechanicAliases = listOf("fren diski", "ayna", "ön disk"),
            category = PartCategory.BRAKES,
            brandGroup = BrandGroup.VAG,
            oemPriceTry = 4200.0,
            alternatives = listOf(
                AftermarketAlt("Brembo", "09.9772.11", 2890.0),
                AftermarketAlt("ATE", "24.0125-0158.1", 3150.0)
            ),
            diagramXFraction = 0.69f,
            diagramYFraction = 0.68f,
            compatibilityNote = "5x112 bijon, yüksek karbonlu kaplamalı disk (Adet)"
        ),
        EpcPart(
            calloutNumber = 6,
            oemCode = "1K0407151BC",
            nameTr = "Ön Sol Alt Salıncak Kolu (Burçlu)",
            mechanicAliases = listOf("salıncak", "alt tabla", "salıncak burcu"),
            category = PartCategory.SUSPENSION,
            brandGroup = BrandGroup.VAG,
            oemPriceTry = 3750.0,
            alternatives = listOf(
                AftermarketAlt("Lemförder", "34763 01", 2480.0),
                AftermarketAlt("TRW", "JTC1183", 2150.0)
            ),
            diagramXFraction = 0.42f,
            diagramYFraction = 0.74f,
            compatibilityNote = "Preslenmiş ön ve arka burçlar dahil"
        ),
        EpcPart(
            calloutNumber = 7,
            oemCode = "5K0945095L",
            nameTr = "Arka Stop Lambası (Sol Dış - LED)",
            mechanicAliases = listOf("kuyruk farı", "arka far", "stop lambası", "stop"),
            category = PartCategory.LIGHTING_BODY,
            brandGroup = BrandGroup.VAG,
            oemPriceTry = 5800.0,
            alternatives = listOf(
                AftermarketAlt("Hella", "2VA 010 108-031", 3950.0),
                AftermarketAlt("Magneti Marelli", "714021290701", 3420.0)
            ),
            diagramXFraction = 0.85f,
            diagramYFraction = 0.42f,
            compatibilityNote = "Avrupa E-belgeli dış çamurluk üstü stop grubu"
        ),
        EpcPart(
            calloutNumber = 8,
            oemCode = "0AM198140L",
            supersededCode = "0AM198142G",
            nameTr = "DSG 7 İleri Çift Kavrama Seti",
            mechanicAliases = listOf("dsg kavrama", "debriyaj", "baskı balata", "volant"),
            category = PartCategory.CLUTCH_TRANS,
            brandGroup = BrandGroup.VAG,
            oemPriceTry = 24600.0,
            alternatives = listOf(
                AftermarketAlt("LuK", "602 0006 00", 17900.0),
                AftermarketAlt("Sachs", "3000 970 082", 18400.0)
            ),
            diagramXFraction = 0.62f,
            diagramYFraction = 0.46f,
            compatibilityNote = "DQ200 kuru kavrama şanzımanlar için ayar pulları dahil"
        ),

        // Renault / Dacia
        EpcPart(
            calloutNumber = 1,
            oemCode = "152085488R",
            nameTr = "Yağ Filtresi (1.5 dCi / Blue dCi)",
            mechanicAliases = listOf("yağ süzgeci", "yağ filtresi"),
            category = PartCategory.ENGINE_FILTER,
            brandGroup = BrandGroup.RENAULT_DACIA,
            oemPriceTry = 460.0,
            alternatives = listOf(
                AftermarketAlt("Purflux", "LS933", 295.0),
                AftermarketAlt("Mann-Filter", "W 79", 315.0)
            ),
            diagramXFraction = 0.24f,
            diagramYFraction = 0.65f,
            compatibilityNote = "K9K 1.5 dCi Euro 5 & Euro 6 tüm seriler"
        ),
        EpcPart(
            calloutNumber = 2,
            oemCode = "130C17529R",
            nameTr = "Triger Kayış & Gergi Seti (K9K)",
            mechanicAliases = listOf("triger", "eksantrik", "kayış seti"),
            category = PartCategory.ENGINE_FILTER,
            brandGroup = BrandGroup.RENAULT_DACIA,
            oemPriceTry = 3950.0,
            alternatives = listOf(
                AftermarketAlt("Gates", "K015671XS", 2650.0),
                AftermarketAlt("SKF", "VKMA 06135", 2790.0)
            ),
            diagramXFraction = 0.22f,
            diagramYFraction = 0.28f,
            compatibilityNote = "119 diş kayış + otomatik gergi rulmanı"
        ),
        EpcPart(
            calloutNumber = 4,
            oemCode = "410608481R",
            nameTr = "Ön Fren Balata Takımı (Megane IV / Talisman)",
            mechanicAliases = listOf("balata", "ön fren balatası"),
            category = PartCategory.BRAKES,
            brandGroup = BrandGroup.RENAULT_DACIA,
            oemPriceTry = 2180.0,
            alternatives = listOf(
                AftermarketAlt("TRW", "GDB2118", 1290.0),
                AftermarketAlt("Bosch", "0 986 494 872", 1240.0)
            ),
            diagramXFraction = 0.78f,
            diagramYFraction = 0.72f,
            compatibilityNote = "280mm / 296mm ön kaliper uyumlu"
        ),
        EpcPart(
            calloutNumber = 7,
            oemCode = "265558903R",
            nameTr = "Arka Stop Lambası (Sol Dış)",
            mechanicAliases = listOf("kuyruk farı", "arka far", "stop"),
            category = PartCategory.LIGHTING_BODY,
            brandGroup = BrandGroup.RENAULT_DACIA,
            oemPriceTry = 4950.0,
            alternatives = listOf(
                AftermarketAlt("Valeo", "047412", 3450.0),
                AftermarketAlt("Depo", "551-1962L", 2390.0)
            ),
            diagramXFraction = 0.85f,
            diagramYFraction = 0.42f,
            compatibilityNote = "Megane IV Sedan / HB LED şeritli"
        ),
        EpcPart(
            calloutNumber = 8,
            oemCode = "302059173R",
            nameTr = "Debriyaj Baskı Balata & Hidrolik Bilya Seti",
            mechanicAliases = listOf("debriyaj", "baskı balata", "bilye"),
            category = PartCategory.CLUTCH_TRANS,
            brandGroup = BrandGroup.RENAULT_DACIA,
            oemPriceTry = 8200.0,
            alternatives = listOf(
                AftermarketAlt("Valeo", "834092", 5950.0),
                AftermarketAlt("LuK", "624 3749 33", 6250.0)
            ),
            diagramXFraction = 0.62f,
            diagramYFraction = 0.46f,
            compatibilityNote = "6 ileri TL4 manuel şanzıman uyumlu"
        ),

        // Ford / Ford Otosan
        EpcPart(
            calloutNumber = 1,
            oemCode = "2007929",
            supersededCode = "GK2Q-6744-AA",
            nameTr = "Yağ Filtresi (2.0 EcoBlue)",
            mechanicAliases = listOf("yağ süzgeci", "yağ filtresi"),
            category = PartCategory.ENGINE_FILTER,
            brandGroup = BrandGroup.FORD,
            oemPriceTry = 580.0,
            alternatives = listOf(
                AftermarketAlt("Mann-Filter", "HU 7033 z", 390.0),
                AftermarketAlt("Mahle", "OX 1143D", 410.0)
            ),
            diagramXFraction = 0.24f,
            diagramYFraction = 0.65f,
            compatibilityNote = "Transit V363 & Tourneo Custom 2.0 EcoBlue"
        ),
        EpcPart(
            calloutNumber = 2,
            oemCode = "2435197",
            nameTr = "Triger Kayış Seti (Yağ İçi / Wet Belt)",
            mechanicAliases = listOf("triger", "ecoblue kayış", "eksantrik"),
            category = PartCategory.ENGINE_FILTER,
            brandGroup = BrandGroup.FORD,
            oemPriceTry = 6100.0,
            alternatives = listOf(
                AftermarketAlt("Dayco", "KTBA1131", 4350.0),
                AftermarketAlt("INA", "530 0772 10", 4600.0)
            ),
            diagramXFraction = 0.22f,
            diagramYFraction = 0.28f,
            compatibilityNote = "Orijinal yağa dayanıklı PTFE kaplı kayış"
        ),
        EpcPart(
            calloutNumber = 4,
            oemCode = "2279282",
            nameTr = "Ön Fren Balata Takımı (Ağır Hizmet)",
            mechanicAliases = listOf("balata", "transit balata"),
            category = PartCategory.BRAKES,
            brandGroup = BrandGroup.FORD,
            oemPriceTry = 2850.0,
            alternatives = listOf(
                AftermarketAlt("Ferodo", "FVR4641", 1780.0),
                AftermarketAlt("Bosch", "0 986 494 749", 1850.0)
            ),
            diagramXFraction = 0.78f,
            diagramYFraction = 0.72f,
            compatibilityNote = "308mm disk, tek/çift teker uyumlu"
        ),
        EpcPart(
            calloutNumber = 6,
            oemCode = "1821922",
            nameTr = "Ön Porya Rulmanı & ABS Okuyuculu",
            mechanicAliases = listOf("bilye", "porya", "teker bilyası"),
            category = PartCategory.SUSPENSION,
            brandGroup = BrandGroup.FORD,
            oemPriceTry = 4150.0,
            alternatives = listOf(
                AftermarketAlt("SKF", "VKBA 7014", 2950.0),
                AftermarketAlt("FAG", "713 6789 90", 2890.0)
            ),
            diagramXFraction = 0.42f,
            diagramYFraction = 0.74f,
            compatibilityNote = "5 bijon ön aks taşıyıcı rulmanı"
        ),

        // Stellantis / Tofaş (Fiat, Peugeot, Citroën, Opel)
        EpcPart(
            calloutNumber = 1,
            oemCode = "71779525",
            nameTr = "Yağ Filtresi (1.3 / 1.6 MultiJet II)",
            mechanicAliases = listOf("yağ süzgeci", "egea yağ filtresi"),
            category = PartCategory.ENGINE_FILTER,
            brandGroup = BrandGroup.PSA_FIAT,
            oemPriceTry = 420.0,
            alternatives = listOf(
                AftermarketAlt("UFI", "25.106.00", 275.0),
                AftermarketAlt("Bosch", "F 026 407 177", 290.0)
            ),
            diagramXFraction = 0.24f,
            diagramYFraction = 0.65f,
            compatibilityNote = "Fiat Egea / Doblo / Fiorino 1.3 & 1.6 MultiJet"
        ),
        EpcPart(
            calloutNumber = 4,
            oemCode = "77367291",
            nameTr = "Ön Fren Balata Takımı (Egea / Tipo)",
            mechanicAliases = listOf("balata", "ön balata"),
            category = PartCategory.BRAKES,
            brandGroup = BrandGroup.PSA_FIAT,
            oemPriceTry = 1850.0,
            alternatives = listOf(
                AftermarketAlt("Brembo", "P 23 181", 1190.0),
                AftermarketAlt("Mopar", "77367291", 1590.0)
            ),
            diagramXFraction = 0.78f,
            diagramYFraction = 0.72f,
            compatibilityNote = "284mm ön havalandırmalı disk için"
        ),
        EpcPart(
            calloutNumber = 7,
            oemCode = "52014328",
            nameTr = "Arka Stop Lambası (Egea Sedan Sağ)",
            mechanicAliases = listOf("kuyruk farı", "arka far", "stop"),
            category = PartCategory.LIGHTING_BODY,
            brandGroup = BrandGroup.PSA_FIAT,
            oemPriceTry = 3950.0,
            alternatives = listOf(
                AftermarketAlt("Magneti Marelli", "714081901102", 2850.0),
                AftermarketAlt("AYFAR", "505162", 1890.0)
            ),
            diagramXFraction = 0.85f,
            diagramYFraction = 0.42f,
            compatibilityNote = "2016-2024 Egea Sedan gövde tipi uyumlu"
        ),

        // BMW / Mercedes-Benz
        EpcPart(
            calloutNumber = 1,
            oemCode = "11427566327",
            nameTr = "Yağ Filtre Elemanı (BMW N20 / N52 / B48)",
            mechanicAliases = listOf("yağ süzgeci", "yağ filtresi"),
            category = PartCategory.ENGINE_FILTER,
            brandGroup = BrandGroup.BMW_MERCEDES,
            oemPriceTry = 720.0,
            alternatives = listOf(
                AftermarketAlt("Mann-Filter", "HU 816 x", 460.0),
                AftermarketAlt("Mahle", "OX 387D", 475.0)
            ),
            diagramXFraction = 0.24f,
            diagramYFraction = 0.65f,
            compatibilityNote = "Conta o-ring ve karter tapası pulu dahil"
        ),
        EpcPart(
            calloutNumber = 4,
            oemCode = "34116850568",
            nameTr = "Ön Fren Balata Takımı (3 Serisi E90/F30)",
            mechanicAliases = listOf("balata", "ön balata"),
            category = PartCategory.BRAKES,
            brandGroup = BrandGroup.BMW_MERCEDES,
            oemPriceTry = 3850.0,
            alternatives = listOf(
                AftermarketAlt("ATE", "13.0460-7238.2", 2490.0),
                AftermarketAlt("Textar", "2446101", 2250.0)
            ),
            diagramXFraction = 0.78f,
            diagramYFraction = 0.72f,
            compatibilityNote = "300mm / 312mm ön fren sistemi uyumlu"
        ),
        EpcPart(
            calloutNumber = 6,
            oemCode = "31126770849",
            nameTr = "Ön Alt Salıncak / Gergi Kolu",
            mechanicAliases = listOf("salıncak", "rot kolu", "alt kol"),
            category = PartCategory.SUSPENSION,
            brandGroup = BrandGroup.BMW_MERCEDES,
            oemPriceTry = 5400.0,
            alternatives = listOf(
                AftermarketAlt("Lemförder", "35369 01", 3490.0),
                AftermarketAlt("Meyle HD", "316 050 0037/HD", 2950.0)
            ),
            diagramXFraction = 0.42f,
            diagramYFraction = 0.74f,
            compatibilityNote = "Alüminyum dövme salıncak kolu"
        ),

        // Asian (Toyota / Hyundai / Kia)
        EpcPart(
            calloutNumber = 1,
            oemCode = "04152-YZZA6",
            nameTr = "Yağ Filtresi (Corolla 1.6 / 1.8 Hybrid)",
            mechanicAliases = listOf("yağ süzgeci", "yağ filtresi"),
            category = PartCategory.ENGINE_FILTER,
            brandGroup = BrandGroup.ASIAN,
            oemPriceTry = 490.0,
            alternatives = listOf(
                AftermarketAlt("Denso", "DO-1003", 320.0),
                AftermarketAlt("Mann-Filter", "HU 6006 z", 345.0)
            ),
            diagramXFraction = 0.24f,
            diagramYFraction = 0.65f,
            compatibilityNote = "1ZR-FE / 2ZR-FXE motorlar ile birebir uyumlu"
        ),
        EpcPart(
            calloutNumber = 4,
            oemCode = "04465-02440",
            nameTr = "Ön Fren Balata Takımı (Corolla E210)",
            mechanicAliases = listOf("balata", "ön balata"),
            category = PartCategory.BRAKES,
            brandGroup = BrandGroup.ASIAN,
            oemPriceTry = 2650.0,
            alternatives = listOf(
                AftermarketAlt("Brembo", "P 83 164", 1690.0),
                AftermarketAlt("Bosch", "0 986 495 410", 1540.0)
            ),
            diagramXFraction = 0.78f,
            diagramYFraction = 0.72f,
            compatibilityNote = "Ses yapmayan seramik katkılı balata bileşimi"
        ),
        EpcPart(
            calloutNumber = 7,
            oemCode = "81560-02C60",
            nameTr = "Arka Stop Lambası (Sol Dış - Corolla)",
            mechanicAliases = listOf("kuyruk farı", "arka far", "stop"),
            category = PartCategory.LIGHTING_BODY,
            brandGroup = BrandGroup.ASIAN,
            oemPriceTry = 5200.0,
            alternatives = listOf(
                AftermarketAlt("Koito", "KTO-12-615L", 3750.0),
                AftermarketAlt("TYC", "11-C962-01-2", 2650.0)
            ),
            diagramXFraction = 0.85f,
            diagramYFraction = 0.42f,
            compatibilityNote = "Sakarya üretimi E210 Sedan ile tam uyumlu"
        )
    )

    fun queryParts(
        brandGroup: BrandGroup,
        category: PartCategory?,
        rawQuery: String
    ): List<EpcPart> {
        val q = rawQuery.trim().lowercase()
        val expandedTerms = buildList {
            if (q.isNotBlank()) {
                add(q)
                mechanicSynonyms.forEach { (slang, mapped) ->
                    if (q.contains(slang) || slang.contains(q)) {
                        addAll(mapped)
                    }
                }
            }
        }

        return partsCatalog.filter { part ->
            val groupMatch = part.brandGroup == brandGroup
            val categoryMatch = category == null || part.category == category
            if (!groupMatch || !categoryMatch) return@filter false
            if (expandedTerms.isEmpty()) return@filter true

            expandedTerms.any { term ->
                part.oemCode.lowercase().contains(term) ||
                    (part.supersededCode?.lowercase()?.contains(term) == true) ||
                    part.nameTr.lowercase().contains(term) ||
                    part.mechanicAliases.any { it.lowercase().contains(term) } ||
                    part.alternatives.any {
                        it.code.lowercase().contains(term) || it.brand.lowercase().contains(term)
                    }
            }
        }
    }

    fun getMatchedSynonymHint(rawQuery: String): String? {
        val q = rawQuery.trim().lowercase()
        if (q.isBlank()) return null
        val match = mechanicSynonyms.entries.firstOrNull { (slang, _) ->
            q.contains(slang)
        } ?: return null
        return "\"${match.key}\" → Tamirci Dili eşleşmesi: ${match.value.joinToString(", ")}"
    }
}
