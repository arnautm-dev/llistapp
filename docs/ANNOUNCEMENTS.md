# Guia per publicar comunicats i notificacions a LlistApp

Aquesta guia explica pas a pas com publicar un comunicat oficial a **Cloud Firestore** i enviar la notificació push corresponent mitjançant **Firebase Cloud Messaging (FCM)** des de Firebase Console.

---

## 1. Crear el comunicat a Cloud Firestore

1. Obre **Firebase Console** i selecciona el projecte de **LlistApp**.
2. Al menú lateral, ves a **Build → Firestore Database**.
3. Obre la col·lecció **`announcements`** (si no existeix, crea-la amb **Start collection**).
4. Fes clic a **Add document**.
   - **Document ID**: pots utilitzar un ID automàtic (*Auto-ID*) o un identificador manual (per exemple, `comunicat_2026_01`). **Guarda aquest ID**, el necessitaràs per a la notificació FCM.
5. Afegeix els camps següents al document:

| Camp | Tipus | Descripció | Exemple |
| :--- | :--- | :--- | :--- |
| `id` | `string` | El mateix ID del document | `comunicat_2026_01` |
| `title` | `string` | Títol del comunicat | `Nova versió disponible` |
| `message` | `string` | Text complet del comunicat | `Ja pots actualitzar LlistApp a la versió 5.2...` |
| `type` | `string` | Tipus: `informative`, `update` o `important` | `update` |
| `createdAt` | `timestamp` | Data i hora de publicació | *(Selecciona data i hora)* |
| `published` | `boolean` | `true` per fer-lo visible a l'app | `true` |

> [!NOTE]
> Si `published` és `false`, el comunicat quedarà desat a Firestore però **no serà visible** per als usuaris de LlistApp.

6. Fes clic a **Save**.

---

## 2. Enviar la notificació push amb Firebase Cloud Messaging (FCM)

Un cop creat el document a Firestore, envia l'avís als dispositius:

1. Al menú lateral de Firebase Console, ves a **Engage → Messaging**.
2. Fes clic a **Create your first campaign** (o **New campaign**) i tria **Firebase Notification messages**.
3. **Pas 1 — Notification**:
   - **Notification title**: el títol que veurà l'usuari a la barra de notificacions (pot coincidir amb el `title` de Firestore).
   - **Notification text**: un resum curt del comunicat.
4. **Pas 2 — Target**:
   - Selecciona el tema (Topic) **`all_users`** (tots els dispositius amb LlistApp s'hi subscriuen automàticament en iniciar l'app), o bé selecciona l'aplicació Android `com.arnautmdev.llistapp`.
5. **Pas 3 — Scheduling**:
   - Tria **Now** per enviar-la immediatament (o programa-la si ho prefereixes).
6. **Pas 4 — Additional options (Molt important)**:
   - A l'apartat **Custom data**, afegeix exactament aquests dos parells clau-valor:

| Clau (`Key`) | Valor (`Value`) |
| :--- | :--- |
| `announcementId` | L'ID exacte del document creat a Firestore (p. ex. `comunicat_2026_01`) |
| `type` | El tipus del comunicat: `informative`, `update` o `important` |

7. Fes clic a **Review** i després a **Publish**.

---

## 3. Comportament a LlistApp

- **Aplicació tancada o en segon pla**: Android mostra la notificació a la barra de notificacions. En prémer-la, s'obre LlistApp directament a la pantalla de detall del comunicat (`announcementId`).
- **Aplicació oberta en primer pla**: `LlistAppFirebaseMessagingService` rep el missatge i mostra la notificació del sistema al canal `Comunicats de LlistApp`.
- **Indicador de no llegits**: mentre l'usuari no obri el comunicat, apareixerà un puntet vermell a la pestanya **El teu compte** i al botó **Comunicats**. Quan l'usuari l'obri, es marcarà com a llegit només per al seu compte (`users/{uid}/readAnnouncements/{announcementId}`).
