# Integració i configuració de Firebase — LlistApp (v5)

## Serveis de Firebase declarats

Al fitxer `app/build.gradle.kts` (amb `firebase-bom:35.3.0`):

| Dependència | Estat d'ús al codi |
|---|---|
| `firebase-auth` | **En ús** — Autenticació amb Google (`AuthRepository`) |
| `firebase-firestore` | **En ús** — Emmagatzematge i sincronització en temps real (`ListRepository`, `AuthRepository`, `AutoCleanAndNotifyWorker`) |
| `firebase-analytics` | **Inclòs** — Sense esdeveniments personalitzats declarats al codi |
| `firebase-messaging` | **Només dependència** — No existeix cap `FirebaseMessagingService` implementat |

## Configuració del projecte a Firebase Console

1. Crea un projecte nou a [Firebase Console](https://console.firebase.google.com/).
2. Afegeix una aplicació Android amb:
   - **Package name:** `com.arnautmdev.llistapp`
   - **Empremta SHA-1** del teu keystore de debug (i release quan publiquis).
3. Descarrega `google-services.json` i col·loca'l a `app/google-services.json`.
4. A **Authentication > Sign-in method**, activa el proveïdor **Google**.
5. A **Cloud Firestore**, crea la base de dades en mode producció i configura les regles de seguretat.

## Regles de seguretat

El repositori **no conté** un fitxer `firestore.rules`. Per a un entorn compartit on només usuaris autenticats puguin operar, un punt de partida mínim a la consola de Firebase seria:

```javascript
rules_version = '2';
service cloud.firestore {
  match /databases/{database}/documents {
    match /users/{uid} {
      allow read, write: if request.auth != null && request.auth.uid == uid;
    }
    match /lists/{listId} {
      allow read, write: if request.auth != null;
      match /items/{itemId} {
        allow read, write: if request.auth != null;
      }
    }
  }
}
```

> **Advertència:** aquestes regles permeten a qualsevol usuari autenticat llegir i modificar totes les llistes. Si vols aïllament per família o grup, cal afegir un camp de membres (`memberIds`) al document de llista i validar-lo a les regles.
