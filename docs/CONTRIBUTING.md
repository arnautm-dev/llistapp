# Guia de contribució a LlistApp

Gràcies per interessar-te a contribuir a **LlistApp (v5)**. Aquesta guia descriu com preparar l'entorn i com proposar canvis de manera ordenada.

## Preparació de l'entorn

1. Fes un *fork* o clona el repositori.
2. Obre el projecte amb **Android Studio** (compatible amb AGP `9.5.3` i Gradle `9.6.0`).
3. Assegura't de tenir instal·lat el **JDK 17**.
4. Configura el teu propi projecte de Firebase tal com s'indica a [`FIREBASE.md`](FIREBASE.md) i [`DEVELOPMENT.md`](DEVELOPMENT.md).

> **Important:** no pugis mai el teu fitxer `../app/google-services.json` personal ni claus privades al repositori.

## Flux de treball amb Git

1. Crea una branca nova des de la branca principal (`master`):
   ```bash
   git checkout -b feat/descripcio-curta
   ```
   Prefixos recomanats: `feat/`, `fix/`, ``, `refactor/`, `test/`.
2. Fes *commits* clars i atòmics.
3. Abans d'obrir una *pull request*, comprova que el projecte compila correctament i que els tests passen:
   ```bash
   ./gradlew assembleDebug testDebugUnitTest
   ```
4. Obre una *pull request* descrivint el problema, la solució i com provar el canvi.

## Convencions de codi

- Llenguatge: **Kotlin** idiomàtic.
- UI: **Jetpack Compose** amb **Material 3** (`LlistAppTheme`).
- Tots els textos visibles a la interfície s'han de definir als fitxers de recursos:
  - `../app/src/main/res/values/strings.xml` (català)
  - `../app/src/main/res/values-es/strings.xml` (castellà)
  - `../app/src/main/res/values-en/strings.xml` (anglès)
- Separa la lògica d'estat (`ui/viewmodel/`), l'accés a dades (`data/repository/`, `data/local/`) i la interfície (`ui/screens/`, `ui/components/`).
- No exposis credencials, tokens ni claus OAuth al codi font.

## Comunicar errors i proposar funcionalitats

Quan obris una *issue* per a un error, inclou:
- Versió d'Android i dispositiu/emulador.
- Passos per reproduir l'error.
- Comportament esperat vs. real.
- Registres rellevants (sense dades personals ni tokens).

Per a noves funcionalitats, descriu el cas d'ús, el benefici per als usuaris i si afecta l'esquema de Cloud Firestore o DataStore.
