# Base de dades i persistència — LlistApp (v5)

LlistApp combina **Cloud Firestore** (dades compartides en temps real) i **Jetpack DataStore Preferences** (configuració i ordre locals).

## 1. Cloud Firestore

### Col·lecció `users` (`users/{uid}`)

Es crea automàticament en el primer inici de sessió amb Google (`AuthRepository.saveUserToFirestoreIfNeeded`).

| Camp | Tipus | Descripció |
|---|---|---|
| `uid` | `String` | Identificador únic de Firebase Auth |
| `displayName` | `String` | Nom visible del compte de Google |
| `email` | `String` | Adreça electrònica del compte |
| `photoUrl` | `String?` | URL de la foto de perfil |
| `notificationsEnabled` | `Boolean` | Valor inicial `true` (la preferència efectiva de l'app es llegeix de DataStore) |
| `createdAt` | `Timestamp` | `@ServerTimestamp` de creació |

### Col·lecció `lists` (`lists/{listId}`)

Col·lecció **global compartida** entre els usuaris que tinguin accés al projecte Firebase.

| Camp | Tipus | Descripció |
|---|---|---|
| `name` | `String` | Nom de la llista (validat com a únic al client, *case-insensitive*) |
| `color` | `String` | Clau de color de `ListPalette` (`teal`, `orange`, `blue`, `purple`, `green`, `coral`, `amber`, `slate`) o hex |
| `createdBy` | `String` | `uid` de l'usuari que la va crear |
| `createdAt` | `Timestamp` | `@ServerTimestamp` de creació |

### Subcol·lecció `lists/{listId}/items` (`items/{itemId}`)

| Camp | Tipus | Descripció |
|---|---|---|
| `name` | `String` | Nom de l'article (primera lletra normalitzada en minúscula) |
| `quantity` | `Int` | Quantitat (mínim `1`; si hi ha duplicat en `pending`, se suma) |
| `status` | `String` | `"pending"` (`STATUS_PENDING`) o `"in_cart"` (`STATUS_IN_CART`) |
| `createdBy` | `String` | `uid` de l'usuari que el va afegir |
| `createdAt` | `Timestamp` | `@ServerTimestamp` de creació |
| `addedToCartAt` | `Timestamp?` | Data en què es va marcar com a `in_cart` (s'elimina quan es reobre a `pending`) |

### Operacions principals (`ListRepository`)
- **Escolta en temps real:** `getListsFlow()` i `getItemsFlow(listId)` usen `addSnapshotListener` dins `callbackFlow`.
- **Eliminació en *batch*:** `deleteList(listId)` i `cleanExpiredCartItems()` utilitzen `firestore.batch()`.
- **Exportació JSON:** `exportAllDataAsJson()` genera un objecte JSON amb `app: "LlistApp"`, `version: "1.0"`, `exportedAt` i l'array `lists` amb tots els seus `items`.

## 2. Jetpack DataStore (`user_preferences`)

Gestionat per `UserPreferencesRepository`:

| Clau | Tipus | Valor per defecte | Funció |
|---|---|---|---|
| `language` | `String` | `"ca"` | Codi d'idioma (`ca`, `es`, `en`) |
| `theme_mode` | `String` | `"LIGHT"` | `AppThemeMode` (`LIGHT`, `DARK`, `SYSTEM`) |
| `notifications_enabled` | `Boolean` | `true` | Activa/desactiva les notificacions locals |
| `list_order` | `String` | `""` | IDs de llistes separats per comes (ordre *drag & drop* local) |
| `last_notification_time` | `Long` | `0L` | Marca temporal (ms) de l'última notificació enviada (límit d'1 al dia) |
