# MeteoMap

Android programėlė (**Kotlin**, **Jetpack Compose**, `minSdk 26`), skirta interaktyviai peržiūrėti Lietuvos ir kaimyninių šalių vietoves bei jų orų prognozes Google Maps žemėlapyje naudojant oficialų **meteo.lt** API.

---

## Pagrindinės funkcijos

- **Autentifikacija (Firebase Authentication)**: registracija ir prisijungimas el. paštu bei slaptažodžiu su formos laukų validacija ir lietuviškais klaidų pranešimais.
- **Prieigos apsauga**: neprisijungusiam vartotojui rodomas tik prisijungimo / registracijos ekranas; API užklausos blokuojamos tiek sąsajoje, tiek duomenų sluoksnyje (`MeteoRepositoryImpl`).
- **Google Maps su markerių grupavimu (Clustering)**: visos 2444 API grąžinamos vietovės patogiai grupuojamos pagal žemėlapio mastelį.
- **Paieška ir filtravimas**:
  - paieška realiuoju laiku (su `250 ms` *debounce*) pagal vietovės pavadinimą arba savivaldybę;
  - filtravimas pagal savivaldybę (su paieška sąraše) ir šalies kodą (`LT`, `LV`, `EE`, `PL`);
  - greitas visų filtrų išvalymas.
- **Orų prognozė paspaudus markerį**: atidaroma apatinė kortelė (*ModalBottomSheet*) su vietovės koordinatėmis, kodu, savivaldybe ir asinchroniškai užkraunama artimiausia orų prognoze (temperatūra, jutiminė temperatūra, oro sąlygos, vėjas, drėgmė, krituliai).
- **Atsijungimas**: viršutinėje įrankių juostoje esantis atsijungimo mygtukas grąžina į prisijungimo ekraną.

---

## Naudojamas API

Programėlė naudoja viešą **Lietuvos hidrometeorologijos tarnybos** API (`https://api.meteo.lt/`):

- `GET v1/places` – grąžina vietovių sąrašą (`code`, `name`, `administrativeDivision`, `countryCode`, `coordinates`).
- `GET v1/places/{placeCode}/forecasts/long-term` – grąžina ilgalaikę pasirinktos vietovės orų prognozę (`forecastTimestamps` su `airTemperature`, `feelsLikeTemperature`, `windSpeed`, `windGust`, `relativeHumidity`, `totalPrecipitation`, `conditionCode` ir kt.).

Užklausos vykdomos asinchroniškai naudojant **Retrofit** ir **Kotlin Coroutines**, su įkėlimo (*loading*) ir klaidų (*error*) būsenomis.

---

## Kaip paleisti projektą

### 1. Reikalavimai
- **Android Studio** (naujausia stabili versija)
- **JDK 17** (arba naujesnė, suderinama su Android Gradle Plugin)
- **Android SDK** (`compileSdk 35`, `minSdk 26`)

### 2. Firebase sąranka (`google-services.json`)
Programėlės identifikatorius (`applicationId`) yra `lt.vu.meteomap`.
1. Atidarykite [Firebase Console](https://console.firebase.google.com/) ir pasirinkite projektą, kuriame užregistruota Android programėlė `lt.vu.meteomap`.
2. Skiltyje **Authentication → Sign-in method** įjunkite **Email/Password** prisijungimo būdą.
3. Skiltyje **Project settings → Your apps** atsisiųskite `google-services.json`.
4. Įkelkite failą į:
   ```text
   app/google-services.json
   ```
   *(Šis failas įtrauktas į `.gitignore` ir nėra saugomas repozitorijoje.)*

### 3. Google Maps API raktas (`local.properties`)
Žemėlapio raktas nuskaitomas naudojant **Secrets Gradle Plugin**.
1. [Google Cloud Console](https://console.cloud.google.com/) įjunkite **Maps SDK for Android** ir susikurkite API raktą.
2. Projekto šakniniame faile `local.properties` (kuris taip pat yra `.gitignore`) nurodykite Android SDK kelią ir savo raktą:
   ```properties
   sdk.dir=C:\\Users\\<VARTOTOJAS>\\AppData\\Local\\Android\\Sdk
   MAPS_API_KEY=jusu_google_maps_api_raktas
   ```

### 4. Paleidimas
1. Atidarykite projekto aplanką per **Android Studio** ir palaukite, kol baigsis Gradle sinchronizacija.
2. Pasirinkite Android emuliatorių arba fizinį įrenginį (Android 8.0 / API 26+) ir spauskite **Run**.
3. Vienetų testus galima paleisti komandų eilutėje:
   ```powershell
   .\gradlew.bat testDebugUnitTest
   ```

---

## Kaip naudotis programėle

1. **Registracija ir prisijungimas**
   - Atidarius programėlę, neprisijungusiam vartotojui rodomas autentifikacijos ekranas.
   - Viršuje pasirinkite **Prisijungti** arba **Registruotis**.
   - Įveskite el. paštą ir slaptažodį (mažiausiai 6 simboliai; registruojantis – slaptažodį pakartokite) ir spauskite veiksmo mygtuką.
2. **Žemėlapis**
   - Prisijungus automatiškai užkraunamos vietovės ir parodomas žemėlapis, sucentruotas į Lietuvą.
   - Paspaudus ant skaičiumi pažymėto klasterio, žemėlapis priartinamas.
   - Paspaudus ant konkrečios vietovės markerio, ekrano apačioje atidaroma kortelė su vietovės duomenimis ir dabartine orų prognoze.
3. **Filtravimas ir paieška**
   - Viršutinėje paieškos juostoje įveskite vietovės arba savivaldybės pavadinimą.
   - Spauskite filtrų juostoje **Savivaldybė**, kad išsirinktumėte konkrečią savivaldybę iš sąrašo, arba pasirinkite šalies kodą (`LT`, `LV`, `EE`, `PL`).
   - Paspaudus **Išvalyti**, visi filtrai atstatomi.
4. **Atsijungimas**
   - Viršutiniame dešiniajame kampe paspauskite atsijungimo piktogramą – sesija bus nutraukta ir grįšite į prisijungimo ekraną.

---

## Naudotos technologijos

- **Kalba**: Kotlin (`2.0.21`)
- **UI**: Jetpack Compose, Material 3 (`androidx.compose.material3`)
- **Architektūra**: MVVM (`ViewModel` + `StateFlow`), Clean Repository sluoksnis
- **DI**: Hilt (`2.52`) su KSP
- **Autentifikacija**: Firebase Auth (`firebase-bom:33.5.1`)
- **Žemėlapis**: Google Maps Compose (`maps-compose`, `maps-compose-utils` su `Clustering`)
- **Tinklas ir JSON**: Retrofit (`2.11.0`), OkHttp, `kotlinx-serialization-json` (`1.7.3`)
- **Asinchroniškumas**: Kotlin Coroutines & Flow (`1.9.0`)
- **Konfigūracija**: Gradle Version Catalog (`libs.versions.toml`), Secrets Gradle Plugin (`2.0.1`)
- **Testavimas**: JUnit 4, `kotlinx-coroutines-test`, MockK
