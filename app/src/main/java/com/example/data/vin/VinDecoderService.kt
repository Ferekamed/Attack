package com.example.data.vin

import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class DecodedVinResult(
    val vin: String,
    val wmi: String,
    val vds: String,
    val vis: String,
    val make: String,
    val model: String,
    val modelYear: String,
    val engineInfo: String,
    val fuelType: String,
    val transmission: String,
    val bodyClass: String,
    val plantCountry: String,
    val manufacturerName: String,
    val brandGroup: BrandGroup,
    val checkDigitValid: Boolean?,
    val sourceLabel: String
)

enum class BrandGroup(val displayName: String, val brandsLabel: String) {
    VAG("VAG Grubu", "VW • Audi • Seat • Skoda"),
    RENAULT_DACIA("Renault / Dacia", "Renault • Dacia"),
    PSA_FIAT("Stellantis / Tofaş", "Fiat • Peugeot • Citroën • Opel"),
    FORD("Ford", "Ford • Ford Otosan"),
    BMW_MERCEDES("Alman Premium", "BMW • Mercedes-Benz"),
    ASIAN("Uzakdoğu", "Toyota • Hyundai • Kia • Honda")
}

data class QuickVinSample(
    val vin: String,
    val label: String,
    val subtitle: String
)

object VinDecoderService {

    private val api: NhtsaApiService by lazy { NhtsaApiService.create() }

    val quickSamples = listOf(
        QuickVinSample("WVWZZZ1KZAW123456", "VW Golf VI", "1.6 TDI • Almanya"),
        QuickVinSample("VF1RFB00X61234567", "Renault Megane IV", "1.5 dCi • Fransa/TR"),
        QuickVinSample("NM0EXXTTRK1234567", "Ford Transit", "2.0 EcoBlue • Ford Otosan"),
        QuickVinSample("NMTBB3JE00R123456", "Toyota Corolla", "1.6 Valvematic • Sakarya"),
        QuickVinSample("WBAPH5C55BA123456", "BMW 328i", "N52/N20 • Münih"),
        QuickVinSample("1FA6P8CF5H5123456", "Ford Mustang", "5.0 V8 • NHTSA Canlı")
    )

    private val vinRegex = Regex("^[A-HJ-NPR-Z0-9]{17}$")

    fun normalizeVin(raw: String): String =
        raw.uppercase()
            .replace(" ", "")
            .replace("-", "")
            .filter { it.isLetterOrDigit() }
            .take(17)

    fun validateVinFormat(vin: String): String? {
        if (vin.length != 17) return "Şase numarası 17 karakter olmalıdır (${vin.length}/17)."
        if (vin.any { it == 'I' || it == 'O' || it == 'Q' }) {
            return "ISO 3779 standardına göre şase numarasında I, O veya Q harfleri bulunamaz."
        }
        if (!vinRegex.matches(vin)) {
            return "Geçersiz karakter içeriyor. Sadece A-Z ve 0-9 kullanın."
        }
        return null
    }

    suspend fun decode(rawVin: String): Result<DecodedVinResult> = withContext(Dispatchers.IO) {
        val vin = normalizeVin(rawVin)
        val validationError = validateVinFormat(vin)
        if (validationError != null) {
            return@withContext Result.failure(IllegalArgumentException(validationError))
        }

        val wmi = vin.substring(0, 3)
        val vds = vin.substring(3, 9)
        val vis = vin.substring(9, 17)
        val isoYear = decodeIsoYear(vin[9])
        val checkDigitValid = verifyNorthAmericanCheckDigit(vin)
        val localWmi = lookupWmi(wmi, vds)

        val apiResult = runCatching { api.decodeVin(vin) }.onFailure {
            Log.w("VinDecoderService", "NHTSA vPIC lookup failed, using ISO 3779 WMI fallback", it)
        }.getOrNull()?.results?.firstOrNull()

        val apiMake = apiResult?.make?.cleanApiValue()
        val apiModel = apiResult?.model?.cleanApiValue()
        val apiYear = apiResult?.modelYear?.cleanApiValue()

        val resolvedMake = apiMake ?: localWmi.make
        val resolvedModel = apiModel ?: inferModelFromVds(wmi, vds, localWmi.defaultModel)
        val resolvedYear = apiYear ?: isoYear ?: "Bilinmiyor"

        val engineParts = buildList {
            apiResult?.displacementL?.cleanApiValue()?.let { add("${it}L") }
            apiResult?.engineCylinders?.cleanApiValue()?.let { add("${it} Silindir") }
            apiResult?.engineHp?.cleanApiValue()?.let { add("$it HP") }
            apiResult?.engineModel?.cleanApiValue()?.let { add(it) }
        }
        val resolvedEngine = if (engineParts.isNotEmpty()) {
            engineParts.joinToString(" • ")
        } else {
            localWmi.defaultEngine
        }

        val resolvedFuel = translateFuel(apiResult?.fuelTypePrimary?.cleanApiValue()) ?: localWmi.defaultFuel
        val resolvedTrans = buildList {
            apiResult?.transmissionSpeeds?.cleanApiValue()?.let { add("$it İleri") }
            apiResult?.transmissionStyle?.cleanApiValue()?.let { add(translateTransmission(it)) }
        }.joinToString(" ").ifBlank { localWmi.defaultTransmission }

        val resolvedBody = translateBody(apiResult?.bodyClass?.cleanApiValue()) ?: localWmi.defaultBody
        val resolvedCountry = translateCountry(apiResult?.plantCountry?.cleanApiValue()) ?: localWmi.country
        val resolvedManufacturer = apiResult?.manufacturer?.cleanApiValue() ?: localWmi.manufacturer

        val usedNhtsa = apiMake != null && apiModel != null
        val sourceLabel = if (usedNhtsa) {
            "NHTSA vPIC Canlı API + ISO 3779"
        } else {
            "ISO 3779 & TR/EU WMI Çözümleyici"
        }

        Result.success(
            DecodedVinResult(
                vin = vin,
                wmi = wmi,
                vds = vds,
                vis = vis,
                make = resolvedMake,
                model = resolvedModel,
                modelYear = resolvedYear,
                engineInfo = resolvedEngine,
                fuelType = resolvedFuel,
                transmission = resolvedTrans,
                bodyClass = resolvedBody,
                plantCountry = resolvedCountry,
                manufacturerName = resolvedManufacturer,
                brandGroup = resolveBrandGroup(resolvedMake),
                checkDigitValid = checkDigitValid,
                sourceLabel = sourceLabel
            )
        )
    }

    private fun String.cleanApiValue(): String? {
        val trimmed = trim()
        return if (trimmed.isBlank() || trimmed.equals("Not Applicable", ignoreCase = true) || trimmed == "null") {
            null
        } else {
            trimmed
        }
    }

    private fun verifyNorthAmericanCheckDigit(vin: String): Boolean? {
        // Check digit at index 8 is mandatory for North America (1,4,5,2,3); informational elsewhere
        val region = vin[0]
        val translit = mapOf(
            'A' to 1, 'B' to 2, 'C' to 3, 'D' to 4, 'E' to 5, 'F' to 6, 'G' to 7, 'H' to 8,
            'J' to 1, 'K' to 2, 'L' to 3, 'M' to 4, 'N' to 5, 'P' to 7, 'R' to 9,
            'S' to 2, 'T' to 3, 'U' to 4, 'V' to 5, 'W' to 6, 'X' to 7, 'Y' to 8, 'Z' to 9
        )
        val weights = intArrayOf(8, 7, 6, 5, 4, 3, 2, 10, 0, 9, 8, 7, 6, 5, 4, 3, 2)
        var sum = 0
        for (i in 0 until 17) {
            val ch = vin[i]
            val value = if (ch.isDigit()) ch.digitToInt() else translit[ch] ?: return null
            sum += value * weights[i]
        }
        val rem = sum % 11
        val expected = if (rem == 10) 'X' else ('0' + rem)
        val isMatch = vin[8] == expected
        return if (region in listOf('1', '2', '3', '4', '5')) isMatch else if (isMatch) true else null
    }

    private fun decodeIsoYear(code: Char): String? = when (code) {
        'A' -> "2010"
        'B' -> "2011"
        'C' -> "2012"
        'D' -> "2013"
        'E' -> "2014"
        'F' -> "2015"
        'G' -> "2016"
        'H' -> "2017"
        'J' -> "2018"
        'K' -> "2019"
        'L' -> "2020"
        'M' -> "2021"
        'N' -> "2022"
        'P' -> "2023"
        'R' -> "2024"
        'S' -> "2025"
        'T' -> "2026"
        '1' -> "2001"
        '2' -> "2002"
        '3' -> "2003"
        '4' -> "2004"
        '5' -> "2005"
        '6' -> "2006"
        '7' -> "2007"
        '8' -> "2008"
        '9' -> "2009"
        else -> null
    }

    private data class WmiSpec(
        val make: String,
        val defaultModel: String,
        val manufacturer: String,
        val country: String,
        val defaultEngine: String,
        val defaultFuel: String,
        val defaultTransmission: String,
        val defaultBody: String
    )

    private fun lookupWmi(wmi: String, vds: String): WmiSpec {
        return when (wmi) {
            "WVW", "WV1", "WV2" -> WmiSpec(
                "Volkswagen",
                if (wmi == "WV2") "Transporter / Caravelle" else "Golf / Passat",
                "Volkswagen AG",
                "Almanya",
                "1.6 TDI / 1.5 TSI",
                "Dizel / Benzin",
                "7 İleri DSG",
                if (wmi == "WV1") "Ticari" else "Hatchback / Sedan"
            )
            "WAU", "WUA" -> WmiSpec("Audi", "A3 / A4", "Audi AG", "Almanya", "2.0 TDI / 35 TFSI", "Dizel / Benzin", "S tronic", "Sedan / Sportback")
            "TMB" -> WmiSpec("Skoda", "Octavia / Superb", "Škoda Auto a.s.", "Çekya", "1.6 TDI / 1.5 TSI", "Dizel / Benzin", "7 İleri DSG", "Sedan / Liftback")
            "VSS" -> WmiSpec("SEAT", "Leon / Ibiza", "SEAT S.A.", "İspanya", "1.5 TSI / 1.6 TDI", "Benzin", "DSG / Manuel", "Hatchback")
            "WBA", "WBS", "WBX" -> WmiSpec("BMW", "3 Serisi / 5 Serisi", "BMW AG", "Almanya", "2.0 TwinPower Turbo", "Benzin / Dizel", "8 İleri ZF Otomatik", "Sedan")
            "WDD", "WDB", "W1K" -> WmiSpec("Mercedes-Benz", "C Serisi / E Serisi", "Mercedes-Benz AG", "Almanya", "1.6 / 2.0 Turbo", "Benzin / Dizel", "9G-Tronic", "Sedan")
            "VF1" -> WmiSpec("Renault", "Megane / Clio", "Renault SAS / Oyak-Renault", "Fransa / Türkiye", "1.5 Blue dCi / 1.3 TCe", "Dizel / Benzin", "EDC / Manuel", "Sedan / Hatchback")
            "UU1" -> WmiSpec("Dacia", "Duster / Sandero", "Automobile Dacia", "Romanya", "1.5 dCi / 1.0 TCe", "Dizel / LPG", "6 İleri Manuel", "SUV / Hatchback")
            "VF3" -> WmiSpec("Peugeot", "3008 / 208", "Automobiles Peugeot", "Fransa", "1.5 BlueHDi / 1.2 PureTech", "Dizel / Benzin", "EAT8 Otomatik", "SUV / Hatchback")
            "VF7" -> WmiSpec("Citroën", "C-Elysée / C4", "Automobiles Citroën", "Fransa", "1.5 BlueHDi", "Dizel", "Manuel / EAT8", "Sedan / Crossover")
            "W0L", "VXK" -> WmiSpec("Opel", "Astra / Corsa", "Opel Automobile GmbH", "Almanya", "1.2 Turbo / 1.5 Dizel", "Benzin / Dizel", "8 İleri Otomatik", "Hatchback")
            "ZFA" -> WmiSpec("Fiat", "500 / Tipo", "FCA Italy", "İtalya", "1.3 / 1.6 MultiJet", "Dizel / Benzin", "Manuel / DCT", "Hatchback")
            "NM4" -> WmiSpec("Fiat", "Egea (Tipo)", "Tofaş Türk Otomobil Fabrikası", "Türkiye (Bursa)", "1.3 MultiJet II / 1.4 Fire", "Dizel / Benzin", "6 İleri Manuel / DCT", "Sedan / Cross")
            "NM0" -> WmiSpec("Ford", "Transit / Tourneo", "Ford Otosan", "Türkiye (Kocaeli)", "2.0 EcoBlue", "Dizel", "6 İleri Manuel / Otomatik", "Hafif Ticari")
            "WF0" -> WmiSpec("Ford", "Focus / Puma", "Ford-Werke GmbH", "Almanya", "1.5 EcoBlue / 1.0 EcoBoost", "Dizel / Benzin", "8 İleri Otomatik", "Hatchback / Sedan")
            "NMT" -> WmiSpec("Toyota", "Corolla / C-HR", "Toyota Otomotiv Sanayi Türkiye", "Türkiye (Sakarya)", "1.5 / 1.8 Hybrid", "Benzin / Hibrit", "e-CVT / Multidrive S", "Sedan / Crossover")
            "JTD", "SB1" -> WmiSpec("Toyota", "Yaris / Corolla", "Toyota Motor Corp.", "Japonya / İngiltere", "1.5 / 1.8 Hybrid", "Hibrit / Benzin", "e-CVT", "Hatchback / Sedan")
            "NLH" -> WmiSpec("Hyundai", "i20 / Bayon", "Hyundai Assan Otomotiv", "Türkiye (İzmit)", "1.4 MPI / 1.0 T-GDI", "Benzin", "6 İleri Otomatik / DCT", "Hatchback / Crossover")
            "KMH" -> WmiSpec("Hyundai", "Tucson / Elantra", "Hyundai Motor Company", "Güney Kore", "1.6 T-GDI / CRDi", "Benzin / Dizel", "7 İleri DCT", "SUV / Sedan")
            "KNA", "U5Y" -> WmiSpec("Kia", "Sportage / Ceed", "Kia Corporation", "Güney Kore / Slovakya", "1.6 CRDi / T-GDI", "Dizel / Benzin", "7 İleri DCT", "SUV / Hatchback")
            "NLT" -> WmiSpec("Togg", "T10X", "Togg Otomotiv", "Türkiye (Gemlik)", "160 kW / 320 kW Elektrik", "Elektrik", "Tek Vitesli Redüktör", "SUV")
            "1FA", "1FT" -> WmiSpec("Ford", "Mustang / F-150", "Ford Motor Company", "ABD", "5.0 V8 / EcoBoost", "Benzin", "10 İleri Otomatik", "Coupe / Pickup")
            else -> {
                val regionCountry = when (wmi.firstOrNull()) {
                    'W' -> "Almanya"
                    'V' -> "Fransa / İspanya"
                    'N' -> "Türkiye"
                    'Z' -> "İtalya"
                    'J' -> "Japonya"
                    'K' -> "Güney Kore"
                    'S' -> "Birleşik Krallık"
                    'T' -> "Çekya / Macaristan"
                    '1', '4', '5' -> "ABD"
                    else -> "Uluslararası Üretim"
                }
                WmiSpec(
                    make = "WMI $wmi",
                    defaultModel = "Platform $vds",
                    manufacturer = "Üretici Kodu $wmi",
                    country = regionCountry,
                    defaultEngine = "Standart Motor Paketi",
                    defaultFuel = "Benzin / Dizel",
                    defaultTransmission = "Manuel / Otomatik",
                    defaultBody = "Binek Araç"
                )
            }
        }
    }

    private fun inferModelFromVds(wmi: String, vds: String, fallback: String): String {
        return when {
            wmi == "WVW" && vds.contains("1K") -> "Golf V / VI (1K)"
            wmi == "WVW" && vds.contains("3C") -> "Passat B6 / B7 (3C)"
            wmi == "WVW" && vds.contains("AU") -> "Golf VII (5G/AU)"
            wmi == "VF1" && vds.startsWith("RFB") -> "Megane IV"
            wmi == "VF1" && vds.startsWith("B98") -> "Clio IV / V"
            wmi == "NM0" && vds.contains("XXTT") -> "Transit / Tourneo Custom"
            wmi == "NM4" && vds.contains("356") -> "Egea Sedan / HB (356)"
            wmi == "NMT" && vds.startsWith("BB3") -> "Corolla Sedan (E210)"
            wmi == "WBA" && vds.startsWith("PH5") -> "3 Serisi (E90) 328i"
            else -> fallback
        }
    }

    fun resolveBrandGroup(make: String): BrandGroup {
        val m = make.uppercase()
        return when {
            m.contains("VOLKSWAGEN") || m.contains("VW") || m.contains("AUDI") || m.contains("SKODA") || m.contains("SEAT") -> BrandGroup.VAG
            m.contains("RENAULT") || m.contains("DACIA") -> BrandGroup.RENAULT_DACIA
            m.contains("FIAT") || m.contains("PEUGEOT") || m.contains("CITRO") || m.contains("OPEL") -> BrandGroup.PSA_FIAT
            m.contains("FORD") -> BrandGroup.FORD
            m.contains("BMW") || m.contains("MERCEDES") -> BrandGroup.BMW_MERCEDES
            else -> BrandGroup.ASIAN
        }
    }

    private fun translateFuel(raw: String?): String? = when (raw?.lowercase()) {
        "gasoline" -> "Benzin"
        "diesel" -> "Dizel"
        "electric" -> "Elektrik"
        "hybrid" -> "Hibrit"
        else -> raw
    }

    private fun translateTransmission(raw: String): String = when (raw.lowercase()) {
        "automatic" -> "Otomatik"
        "manual/standard", "manual" -> "Manuel"
        "continuously variable transmission (cvt)" -> "CVT Otomatik"
        else -> raw
    }

    private fun translateBody(raw: String?): String? = when {
        raw == null -> null
        raw.contains("Sedan", true) -> "Sedan"
        raw.contains("Hatchback", true) -> "Hatchback"
        raw.contains("Coupe", true) -> "Coupe"
        raw.contains("Sport Utility", true) || raw.contains("SUV", true) -> "SUV"
        raw.contains("Van", true) || raw.contains("Cargo", true) -> "Ticari / Van"
        raw.contains("Pickup", true) -> "Pickup"
        else -> raw
    }

    private fun translateCountry(raw: String?): String? = when (raw?.uppercase()) {
        "GERMANY" -> "Almanya"
        "TURKEY" -> "Türkiye"
        "FRANCE" -> "Fransa"
        "SPAIN" -> "İspanya"
        "ITALY" -> "İtalya"
        "UNITED STATES (USA)", "UNITED STATES" -> "ABD"
        "JAPAN" -> "Japonya"
        "SOUTH KOREA" -> "Güney Kore"
        "CZECHIA", "CZECH REPUBLIC" -> "Çekya"
        "ROMANIA" -> "Romanya"
        else -> raw
    }
}
