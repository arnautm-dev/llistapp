# Registre de canvis (CHANGELOG)

Aquest document recull únicament els canvis i funcionalitats **verificats directament al codi font actual** de **LlistApp (v5)**. No s'inclouen canvis de versions anteriors perquè no hi ha historial ni etiquetes disponibles per documentar-los amb certesa.

## [LlistApp v5] — Estat actual del repositori

> **Nota:** `../app/build.gradle.kts` declara `versionCode = 1` i `versionName = "1.0"`, i `AccountScreen.kt` mostra `"1.0.0"`.

### Funcionalitats identificades al codi
- **Autenticació amb Google** mitjançant Android Credential Manager (`GetGoogleIdOption`) i Firebase Authentication, amb creació automàtica del perfil a `users/{uid}`.
- **Gestió de múltiples llistes** (`HomeScreen`, `NewListScreen`, `ListDetailsScreen`):
  - Creació amb validació de nom únic i selecció entre 8 colors (`ListPalette`).
  - Edició de nom i color, i eliminació en *batch* (llista + articles).
  - Reordenació local mitjançant *drag & drop* (DataStore `list_order`).
- **Navegació horitzontal** entre llistes amb `HorizontalPager`.
- **Gestió d'articles** (`ListRepository`):
  - Normalització del nom i fusió automàtica de duplicats pendents sumant quantitats.
  - Seccions «Per comprar» (`pending`) i «Ja a la cistella» (`in_cart`).
  - Eliminació automàtica dels articles de «Ja a la cistella» amb `addedToCartAt >= 1 hora` (a l'obrir llista, periòdicament a `ListViewModel` i en segon pla amb `AutoCleanAndNotifyWorker`).
  - Compartició de la llista en text pla.
- **Cerca absoluta** global (`SearchScreen`) a través de totes les llistes amb possibilitat de marcar/reobrir articles directament.
- **Preferències i compte** (`AccountScreen`, `SettingsViewModel`, `UserPreferencesRepository`):
  - Idioma: català (`ca`), castellà (`es`) i anglès (`en`).
  - Tema: Clar / Crema (`LIGHT`), Fosc (`DARK`) i Sistema (`SYSTEM`).
  - Notificacions locals programades amb `WorkManager` (màxim 1 al dia si alguna llista supera els 10 articles pendents).
  - Exportació completa en format JSON compartible amb `FileProvider`.
  - Tancament de sessió.

### Elements preparats però encara no implementats
- Dependència `firebase-messaging` declarada a Gradle, sense `FirebaseMessagingService`.
- Recurs `privacy_policy` a `strings.xml`, sense pantalla ni enllaç a `AccountScreen`.
