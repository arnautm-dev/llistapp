# LlistApp (v5)

Aplicació Android nativa desenvolupada amb **Kotlin**, **Jetpack Compose (Material 3)** i **Firebase** per gestionar múltiples llistes de la compra compartides en temps real.

> **Nota sobre la versió:** aquest repositori correspon a la iteració **LlistApp v5**. Al fitxer [`app/build.gradle.kts`](app/build.gradle.kts) i a la pantalla de compte ([`AccountScreen.kt`](app/src/main/java/com/arnautmdev/llistapp/ui/screens/AccountScreen.kt)), la versió de compilació continua declarada com a `1.0` (`versionCode = 1`, `versionName = "1.0"`) / `"1.0.0"`.

---

## Índex de continguts

- [Presentació](#presentació)
- [Funcionalitats](#funcionalitats)
- [Tecnologies utilitzades](#tecnologies-utilitzades)
- [Arquitectura del projecte](#arquitectura-del-projecte)
- [Base de dades i Firebase](#base-de-dades-i-firebase)
- [Autenticació](#autenticació)
- [Instal·lació i configuració](#instal·lació-i-configuració)
- [Guia d'ús](#guia-dús)
- [Privacitat i seguretat](#privacitat-i-seguretat)
- [Estat actual i limitacions conegudes](#estat-actual-i-limitacions-conegudes)
- [Preguntes freqüents (FAQ)](#preguntes-freqüents-faq)
- [Documentació tècnica ampliada](#documentació-tècnica-ampliada)
- [Contribució](#contribució)
- [Llicència](#llicència)

---

## Presentació

- **Nom:** LlistApp
- **Versió documental:** v5 (`versionName = "1.0"`, `versionCode = 1` a Gradle)
- **Plataforma:** Android (`minSdk = 26`, `targetSdk = 35`, `compileSdk = 35`)
- **Paquet:** `com.arnautmdev.llistapp`

### Objectiu principal i problema que resol

LlistApp resol el problema de coordinar la compra diària entre diverses persones o en diferents establiments. Permet organitzar els productes en llistes separades identificades per colors, sincronitzar-los automàticament al núvol mitjançant Cloud Firestore, cercar ràpidament qualsevol producte entre totes les llistes i mantenir net l'apartat de productes comprats mitjançant una neteja automàtica al cap d'una hora.

### Característiques principals

- Gestió de múltiples llistes de la compra amb nom únic i color identificador.
- Navegació horitzontal fluida entre llistes (`HorizontalPager`).
- Sincronització en temps real amb **Cloud Firestore**.
- Apartat **«Ja a la cistella»** amb eliminació automàtica després d'**1 hora**.
- **Cerca absoluta** global a través de totes les llistes.
- Reordenació personalitzada de llistes amb *drag & drop* (emmagatzemada localment).
- Inici de sessió amb **Google** mitjançant Android Credential Manager i Firebase Auth.
- Suport multiidioma (**català**, **castellà** i **anglès**).
- Temes visuals **Clar (Crema)**, **Fosc** i **Sistema**.
- Exportació completa de dades en format **JSON** compartible.
- Recordatoris automàtics en segon pla amb **WorkManager**.

---

## Funcionalitats

| Funcionalitat | Estat | Ubicació principal |
|---|---|---|
| Múltiples llistes (crear, editar nom/color, eliminar) | Implementada | `HomeScreen.kt`, `NewListScreen.kt`, `ListDetailsScreen.kt` |
| Reordenació *drag & drop* | Implementada (local) | `HomeScreen.kt`, `UserPreferencesRepository.kt` |
| Navegació horitzontal entre llistes | Implementada | `ListDetailsScreen.kt` (`HorizontalPager`) |
| Afegir, marcar/reobrir i eliminar articles | Implementada | `ListDetailsScreen.kt`, `ListRepository.kt` |
| Editar nom/quantitat d'un article existent | No implementada | — |
| Apartat «Ja a la cistella» | Implementada | `ListDetailsScreen.kt`, `ListItem.kt` |
| Eliminació automàtica després d'1 hora | Implementada | `ListRepository.kt`, `AutoCleanAndNotifyWorker.kt` |
| Compartir llista com a text pla | Implementada | `ListViewModel.kt`, `ListDetailsScreen.kt` |
| Cerca absoluta (global) | Implementada | `SearchScreen.kt`, `ListRepository.kt` |
| Autenticació amb Google | Implementada | `AuthScreen.kt`, `AuthRepository.kt` |
| Configuració del compte i perfil | Implementada | `AccountScreen.kt` |
| Tema clar / fosc / sistema | Implementada | `Theme.kt`, `SettingsViewModel.kt` |
| Idioma (`ca` / `es` / `en`) | Implementada | `MainActivity.kt`, `values*/strings.xml` |
| Notificacions locals programades | Implementada | `AutoCleanAndNotifyWorker.kt`, `NotificationHelper.kt` |
| Notificacions push (FCM) | Dependència present, servei no implementat | `app/build.gradle.kts` |
| Exportació de còpia en JSON | Implementada | `AccountScreen.kt`, `ListRepository.kt` |
| Importació / restauració de còpies JSON | No implementada | — |
| Pantalla de política de privacitat | Només cadena a `strings.xml` | `values/strings.xml` |
| Tancament de sessió | Implementada | `AccountScreen.kt`, `AuthRepository.kt` |

### Detall de funcionament

- **Creació i gestió de múltiples llistes:** des de `NewListScreen` es pot crear una llista escollint un nom (es valida que no estigui buit ni duplicat sense distingir majúscules) i un dels 8 colors definits a `ListPalette` (`teal`, `orange`, `blue`, `purple`, `green`, `coral`, `amber`, `slate`). Des del menú contextual (`⋮`) de `ListDetailsScreen` es pot editar el nom, canviar el color o eliminar la llista (l'eliminació esborra també tots els seus articles mitjançant un *batch* de Firestore).
- **Reordenació *drag & drop*:** a `HomeScreen`, una pulsació llarga permet arrossegar les targetes per reordenar-les. L'ordre es desa localment a DataStore (`list_order`), no a Firestore.
- **Navegació horitzontal entre llistes:** `ListDetailsScreen` utilitza `HorizontalPager` perquè l'usuari pugui lliscar lateralment d'una llista a una altra sense tornar a l'inici.
- **Gestió d'elements:** els nous articles es normalitzen amb la primera lletra en minúscula. Si ja existeix un article pendent amb el mateix nom, se'n suma la quantitat en lloc de crear-ne un duplicat. Els elements es poden marcar com a `in_cart`, tornar a obrir com a `pending` o eliminar individualment.
- **Apartat «Ja a la cistella» i neteja automàtica (1 hora):** quan un element es marca com a comprat, s'estableix `status = "in_cart"` i `addedToCartAt = FieldValue.serverTimestamp()`. El mètode `ListRepository.cleanExpiredCartItems()` elimina tots els elements amb `addedToCartAt` d'una hora o més d'antiguitat. Aquesta neteja s'executa en obrir una llista, periòdicament des de `ListViewModel` i en segon pla cada hora mitjançant `AutoCleanAndNotifyWorker`.
- **Cerca absoluta:** `SearchScreen` consulta totes les llistes i subcol·leccions `items` de Firestore i filtra client-side per coincidència parcial sense distingir majúscules. Des dels resultats es pot marcar/reobrir un article o obrir directament la llista corresponent.
- **Autenticació i tancament de sessió:** l'usuari inicia sessió amb Google mitjançant `CredentialManager` (`GetGoogleIdOption`) i Firebase Authentication. En tancar la sessió des de `AccountScreen`, s'executa `FirebaseAuth.signOut()` i `AppNavHost` redirigeix automàticament a `auth`.
- **Preferències (tema, idioma i notificacions):** es guarden localment a Jetpack DataStore (`user_preferences`). El tema per defecte és `LIGHT` (Clar / Crema) i l'idioma per defecte és `ca` (català). Les notificacions locals comproven cada hora (amb `WorkManager`) si hi ha alguna llista amb **més de 10 articles pendents**; en aquest cas envien com a màxim **1 notificació al dia**.
- **Exportació JSON:** genera un fitxer `llistapp_export_YYYYMMDD_HHmmss.json` a `cacheDir/exports/` i el comparteix de forma segura mitjançant `FileProvider` i `Intent.ACTION_SEND`.

---

## Tecnologies utilitzades

| Tecnologia / Llibreria | Versió (`libs.versions.toml`) | Funció al projecte |
|---|---|---|
| Kotlin | `2.4.0` | Llenguatge principal de desenvolupament |
| Android Gradle Plugin (AGP) | `9.5.3` | Sistema de compilació Android |
| Gradle Wrapper | `9.6.0` | Gestió de tasques i dependències |
| Jetpack Compose BOM | `2024.12.01` | UI declarativa moderna |
| Material 3 | inclòs al BOM | Sistema de disseny, colors i components |
| Navigation Compose | `2.8.7` | Navegació entre les 6 pantalles |
| Lifecycle ViewModel Compose | `2.8.7` | Gestió d'estat amb `ViewModel` i `StateFlow` |
| Firebase BOM | `35.3.0` | Alineació de versions de Firebase |
| Firebase Auth | inclòs al BOM | Autenticació d'usuaris |
| Cloud Firestore | inclòs al BOM | Base de dades NoSQL en temps real |
| Firebase Analytics | inclòs al BOM | Analítica bàsica d'ús |
| Firebase Messaging (FCM) | inclòs al BOM | Dependència declarada (sense servei implementat) |
| AndroidX Credentials / Google ID | `1.3.0` / `1.1.1` | Inici de sessió modern amb Google |
| DataStore Preferences | `1.1.2` | Persistència local de preferències i ordre |
| WorkManager | `2.10.0` | Neteja automàtica d'1 hora i notificacions |
| Coil Compose | `2.7.0` | Càrrega d'imatges de perfil (avatar) |
| Coroutines Play Services | `1.9.0` | Integració `await()` amb tasques de Firebase |

---

## Arquitectura del projecte

El projecte utilitza un únic mòdul `:app` seguint una separació clara per capes (UI, ViewModel, Repositori, Model, Persistència local i tasques en segon pla).

```text
app/src/main/java/com/arnautmdev/llistapp/
├── LlistAppApplication.kt         # Inicialitza el WorkManager periòdic (1 hora)
├── MainActivity.kt                # Edge-to-Edge, permisos, idioma, tema i NavHost
├── navigation/
│   └── AppNavigation.kt           # Definició de rutes i AppNavHost
├── data/
│   ├── local/
│   │   └── UserPreferencesRepository.kt  # DataStore local
│   ├── model/
│   │   ├── ListItem.kt            # Model d'article
│   │   ├── ShoppingList.kt        # Model de llista
│   │   └── User.kt                # Model d'usuari
│   └── repository/
│       ├── AuthRepository.kt      # Credential Manager + Firebase Auth + perfil Firestore
│       └── ListRepository.kt      # CRUD de llistes/articles, neteja 1h, cerca i export JSON
├── ui/
│   ├── components/
│   │   └── BottomNavBar.kt        # Barra de navegació inferior
│   ├── screens/
│   │   ├── AccountScreen.kt       # Perfil, preferències, exportació JSON i logout
│   │   ├── AuthScreen.kt          # Pantalla d'inici de sessió amb Google
│   │   ├── HomeScreen.kt          # Llistes amb drag & drop i comptadors en viu
│   │   ├── ListDetailsScreen.kt   # HorizontalPager amb detall i seccions pendents/cistella
│   │   ├── NewListScreen.kt       # Creació de llista amb vista prèvia i selector de color
│   │   └── SearchScreen.kt        # Cerca absoluta entre totes les llistes
│   ├── theme/
│   │   ├── Color.kt               # Paletes clar/fosc i ListPalette
│   │   ├── Theme.kt               # LlistAppTheme i AppThemeMode
│   │   └── Type.kt                # Tipografia
│   └── viewmodel/
│       ├── AuthViewModel.kt       # Estat d'autenticació i perfil
│       ├── ListViewModel.kt       # Llistes, articles, cerca i neteja periòdica
│       └── SettingsViewModel.kt   # Idioma, tema, notificacions i exportació
├── util/
│   └── NotificationHelper.kt      # Canal i enviament de notificacions locals
└── worker/
    └── AutoCleanAndNotifyWorker.kt # CoroutineWorker periòdic (cada hora)
```

```mermaid
flowchart TD
    UI["Pantalles Compose (ui/screens)"] --> VM["ViewModels (ui/viewmodel)"]
    VM --> LR["ListRepository"]
    VM --> AR["AuthRepository"]
    VM --> UP["UserPreferencesRepository (DataStore)"]
    LR --> FS["Cloud Firestore"]
    AR --> FA["Firebase Auth + Credential Manager"]
    AR --> FS
    APP["LlistAppApplication"] --> WM["WorkManager (AutoCleanAndNotifyWorker)"]
    WM --> LR
    WM --> UP
    WM --> NH["NotificationHelper"]
```

Per a més detall, consulta [`docs/ARCHITECTURE.md`](docs/ARCHITECTURE.md).

---

## Base de dades i Firebase

LlistApp utilitza **Cloud Firestore** com a base de dades principal en temps real amb dues col·leccions arrel:

- `users/{uid}`: perfil de l'usuari autenticat.
- `lists/{listId}`: llistes de la compra **compartides globalment**.
  - `items/{itemId}`: subcol·lecció amb els articles de cada llista.

```mermaid
erDiagram
    USERS {
        string uid
        string displayName
        string email
        string photoUrl
        boolean notificationsEnabled
        timestamp createdAt
    }
    LISTS {
        string id
        string name
        string color
        string createdBy
        timestamp createdAt
    }
    ITEMS {
        string id
        string name
        int quantity
        string status
        string createdBy
        timestamp createdAt
        timestamp addedToCartAt
    }
    LISTS ||--o{ ITEMS : conte
```

El repositori **no inclou** un fitxer `firestore.rules`. Les regles de seguretat s'han de configurar directament a la consola de Firebase. Consulta [`docs/DATABASE.md`](docs/DATABASE.md) i [`docs/FIREBASE.md`](docs/FIREBASE.md) per a més detalls.

---

## Autenticació

L'autenticació es fa exclusivament amb **Google Sign-In** mitjançant:

1. **Android Credential Manager** (`GetGoogleIdOption` de `com.google.android.libraries.identity.googleid`).
2. Intercanvi del `GoogleIdToken` amb **Firebase Authentication** (`GoogleAuthProvider.getCredential`).
3. Creació del document `users/{uid}` a Firestore si encara no existeix.

Més informació a [`docs/AUTHENTICATION.md`](docs/AUTHENTICATION.md).

---

## Instal·lació i configuració

### Requisits previs

- **Android Studio** actualitzat (compatible amb AGP `9.5.3` i Gradle `9.6.0`).
- **JDK 17** (`compileOptions` configurat a `JavaVersion.VERSION_17`).
- Un projecte de **Firebase** amb **Authentication (Google)** i **Cloud Firestore** activats.
- Emulador o dispositiu Android amb **API 26 (Android 8.0)** o superior.

### Fitxers del repositori vs. configuració personal

| Fitxer | Al repositori? | Cal configurar-lo personalment? |
|---|---|---|
| `build.gradle.kts`, `app/build.gradle.kts`, `gradle/libs.versions.toml` | Sí | No (només si canvies dependències) |
| `app/google-services.json` | Actualment present | **Sí**, substitueix-lo pel del teu projecte Firebase |
| `app/src/main/res/values/strings.xml` (`default_web_client_id_placeholder`) | Sí | **Sí**, posa el teu Web Client ID d'OAuth 2.0 |
| `local.properties` | No (`.gitignore`) | Android Studio el genera automàticament |

### Passos

1. Clona el repositori i obre'l amb Android Studio.
2. Configura el teu projecte a Firebase Console i afegeix l'app Android amb el paquet `com.arnautmdev.llistapp` i la teva empremta **SHA-1**.
3. Descarrega el teu `google-services.json` i col·loca'l a `app/google-services.json`.
4. Copia el **Web Client ID** (OAuth 2.0) a `default_web_client_id_placeholder` dins `app/src/main/res/values/strings.xml` (i traduccions si cal).
5. Sincronitza Gradle i executa l'app en un emulador o dispositiu físic.

Consulta la guia detallada a [`docs/DEVELOPMENT.md`](docs/DEVELOPMENT.md).

---

## Guia d'ús

1. **Inicia sessió** amb el teu compte de Google.
2. A **Llistes**, prem el botó **`+`** per crear una nova llista amb nom i color.
3. Mantén premuda una targeta i arrossega-la per **reordenar** les llistes segons la teva preferència.
4. Obre una llista per afegir productes, marcar-los com a comprats (**«Ja a la cistella»**), reobrir-los o eliminar-los.
5. **Llisca horitzontalment** per passar ràpidament d'una llista a una altra.
6. Fes servir el menú **`⋮`** per editar el nom, canviar el color, **compartir** la llista en text pla o eliminar-la.
7. A **Cerca**, escriu el nom d'un producte per trobar-lo a totes les llistes i gestionar-ne l'estat directament.
8. A **El teu compte**, canvia l'**idioma**, el **tema**, les **notificacions**, **exporta una còpia JSON** o **tanca la sessió**.

---

## Privacitat i seguretat

- **Dades emmagatzemades a Firebase:** `uid`, nom visible, correu electrònic, URL de la foto de perfil, `notificationsEnabled`, data de creació, llistes i articles.
- **Dades emmagatzemades localment (DataStore):** idioma, tema, activació de notificacions, ordre de les llistes i marca de temps de l'última notificació.
- **Limitacions detectades:**
  - `lists` és una col·lecció global compartida sense control de membres/propietat al client.
  - `app/google-services.json` no està exclòs a `.gitignore`.
  - El Web Client ID està incrustat als fitxers `strings.xml`.
  - No hi ha fitxer `firestore.rules` al repositori.
  - `isMinifyEnabled = false` a la compilació *release*.

Consulta [`docs/SECURITY.md`](docs/SECURITY.md) per a recomanacions i bones pràctiques.

---

## Estat actual i limitacions conegudes

- **Discordances de versió:** el projecte es documenta com a v5, però `versionName` és `"1.0"` i `AccountScreen` mostra `"1.0.0"`.
- **FCM no implementat:** la llibreria `firebase-messaging` és a Gradle, però no existeix cap servei `FirebaseMessagingService`.
- **Sense edició d'articles:** no es pot editar el nom ni la quantitat d'un article ja creat sense eliminar-lo i tornar-lo a afegir.
- **Sense importació JSON:** només existeix l'exportació.
- **Política de privacitat pendent:** la cadena `privacy_policy` existeix als recursos, però no es mostra a la UI.
- **Tests:** només hi ha els tests de plantilla per defecte (`ExampleUnitTest.kt` i `ExampleInstrumentedTest.kt`).

---

## Preguntes freqüents (FAQ)

**Per què falla l'inici de sessió amb Google?**
Comprova que hagis afegit l'empremta SHA-1 del teu keystore de debug/release a Firebase Console, que Google Sign-In estigui habilitat a Authentication i que `default_web_client_id_placeholder` coincideixi amb el Web Client ID del projecte.

**Per què els productes desapareixen de «Ja a la cistella»?**
És un comportament intencionat: els elements marcats com a `in_cart` s'eliminen automàticament una hora després de `addedToCartAt`.

**L'ordre de les llistes se sincronitza entre dispositius?**
No. L'ordre *drag & drop* es desa localment amb Jetpack DataStore (`list_order`).

**Com rebre notificacions?**
Has d'acceptar el permís `POST_NOTIFICATIONS` (Android 13+), tenir l'opció activada a *El teu compte* i tenir alguna llista amb **més de 10 articles pendents** (màxim 1 avís al dia).

---

## Documentació tècnica ampliada

- [`docs/ARCHITECTURE.md`](docs/ARCHITECTURE.md) — Arquitectura interna, capes, navegació i fluxos.
- [`docs/DATABASE.md`](docs/DATABASE.md) — Esquema de Cloud Firestore i persistència local DataStore.
- [`docs/FIREBASE.md`](docs/FIREBASE.md) — Serveis i configuració de Firebase.
- [`docs/AUTHENTICATION.md`](docs/AUTHENTICATION.md) — Flux complet amb Credential Manager i Firebase Auth.
- [`docs/DEVELOPMENT.md`](docs/DEVELOPMENT.md) — Guia pas a pas per a desenvolupadors.
- [`docs/CONTRIBUTING.md`](docs/CONTRIBUTING.md) — Normes de contribució.
- [`docs/SECURITY.md`](docs/SECURITY.md) — Guia de seguretat i gestió de secrets.
- [`docs/CHANGELOG.md`](docs/CHANGELOG.md) — Registre de canvis identificats a LlistApp v5.

---

## Contribució

Consulta [`docs/CONTRIBUTING.md`](docs/CONTRIBUTING.md) per conèixer com preparar l'entorn, treballar amb Git i enviar *pull requests*.

---

## License

LlistApp is distributed under the **LlistApp Custom License (LCL) 1.0**.

This is a custom source-available license that allows personal use, internal organizational use, modification and non-commercial redistribution, subject to specific attribution, source code availability and branding requirements.

Commercial distribution and monetization are prohibited without prior written authorization from the original author.

See the [`LICENSE`](/docs/LICENSE) file for the complete terms and conditions.

**Copyright © 2026 arnautm-dev. All rights reserved.**