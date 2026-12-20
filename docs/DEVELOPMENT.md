# Guia de desenvolupament — LlistApp (v5)

## Requisits de l'entorn

| Eina | Versió / Requisit |
|---|---|
| Android Gradle Plugin | `9.5.3` |
| Gradle Wrapper | `9.6.0` |
| Kotlin | `2.4.0` |
| JDK | `17` |
| `compileSdk` / `targetSdk` | `35` |
| `minSdk` | `26` (Android 8.0) |

## Ordres útils de Gradle

Executa-les des de l'arrel del projecte (a Windows, usa `.\gradlew.bat`):

```bash
# Compilar la versió debug
./gradlew assembleDebug

# Executar tests unitaris
./gradlew testDebugUnitTest

# Instal·lar en un dispositiu/emulador connectat
./gradlew installDebug
```

## Configuració local necessària

1. Substitueix `app/google-services.json` pel fitxer del teu projecte de Firebase.
2. Actualitza `default_web_client_id_placeholder` a `app/src/main/res/values/strings.xml` (i si escau a `values-es/strings.xml` i `values-en/strings.xml`) amb el **Web Client ID** (OAuth 2.0) del teu projecte.
3. Assegura't que l'empremta **SHA-1** del teu entorn estigui registrada a Firebase Console per a `com.arnautmdev.llistapp`.

## Gestió d'idiomes

L'app inclou tres fitxers de cadenes:
- `app/src/main/res/values/strings.xml` — Català (per defecte)
- `app/src/main/res/values-es/strings.xml` — Castellà
- `app/src/main/res/values-en/strings.xml` — Anglès

Quan afegeixis un text nou, inclou la clau als tres fitxers per mantenir la coherència de `LocalizedContextWrapper`.

## Notificacions i WorkManager

Per provar `AutoCleanAndNotifyWorker`:
- Atorga el permís `POST_NOTIFICATIONS` en Android 13+.
- Assegura't que l'opció de notificacions estigui activada a *El teu compte*.
- Recorda que la notificació només s'envia si una llista té **més de 10 articles pendents** i com a màxim un cop per dia natural.
