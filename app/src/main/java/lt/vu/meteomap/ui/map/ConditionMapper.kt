package lt.vu.meteomap.ui.map

fun mapConditionCodeToLithuanian(code: String?): String = when (code) {
    "clear" -> "Giedra"
    "partly-cloudy" -> "Mažai debesuota"
    "cloudy-with-sunny-intervals" -> "Debesuota su pragiedruliais"
    "cloudy" -> "Debesuota"
    "thunder" -> "Perkūnija"
    "isolated-thunderstorms" -> "Trumpalaikė perkūnija"
    "thunderstorms" -> "Perkūnija su lietumi"
    "heavy-rain-with-thunderstorms" -> "Smarkus lietus su perkūnija"
    "light-rain" -> "Nedidelis lietus"
    "rain" -> "Lietus"
    "heavy-rain" -> "Smarkus lietus"
    "light-sleet" -> "Nedidelė šlapdriba"
    "sleet" -> "Šlapdriba"
    "freezing-rain" -> "Lijundra"
    "hail" -> "Kruša"
    "light-snow" -> "Nedidelis sniegas"
    "snow" -> "Sniegas"
    "heavy-snow" -> "Smarkus sniegas"
    "fog" -> "Rūkas"
    "null", null -> "Nėra duomenų"
    else -> code.replace("-", " ").replaceFirstChar { it.uppercase() }
}
