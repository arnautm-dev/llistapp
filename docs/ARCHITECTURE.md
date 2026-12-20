# Arquitectura interna de LlistApp (v5)

LlistApp és una aplicació Android de mòdul únic (`:app`) construïda amb **Jetpack Compose** i **Material 3**, organitzada segons una separació per capes inspirada en **MVVM** (Model–View–ViewModel) amb repositoris per a Firebase i DataStore.

## Capes de l'aplicació

| Capa | Paquet | Responsabilitat |
|---|---|---|
| Punt d'entrada | `com.arnautmdev.llistapp` | `LlistAppApplication` programa el worker periòdic. `MainActivity` inicialitza Edge-to-Edge, sol·licita `POST_NOTIFICATIONS` (API 33+), aplica `LocalizedContextWrapper` i `LlistAppTheme`, i carrega `AppNavHost`. |
| Navegació | `navigation` | `Screen` defineix les rutes (`auth`, `home`, `list_details/{listId}`, `new_list`, `search`, `account`). `AppNavHost` gestiona la redirecció automàtica quan la sessió caduca o es tanca. |
| Interfície (UI) | `ui/screens`, `ui/components`, `ui/theme` | Composables de pantalla, barra inferior (`AppBottomNavBar`), paletes clar/fosc i `ListPalette`. |
| Estat (ViewModel) | `ui/viewmodel` | `AuthViewModel`, `ListViewModel` i `SettingsViewModel` exposen `StateFlow` cap a les pantalles Compose. |
| Dades i repositoris | `data/model`, `data/repository`, `data/local` | Models (`User`, `ShoppingList`, `ListItem`), repositoris remots (`AuthRepository`, `ListRepository`) i preferències locals (`UserPreferencesRepository`). |
| Tasques en segon pla | `worker`, `util` | `AutoCleanAndNotifyWorker` (`CoroutineWorker`) i `NotificationHelper`. |

## Navegació i flux de pantalles

```mermaid
flowchart LR
    AUTH["auth (AuthScreen)"] -->|"Login correcte"| HOME["home (HomeScreen)"]
    HOME -->|"FAB +"| NEW["new_list (NewListScreen)"]
    NEW -->|"Llista creada"| HOME
    HOME -->|"Clic en llista"| DETAIL["list_details/{listId} (ListDetailsScreen)"]
    HOME <-->|"BottomNav"| SEARCH["search (SearchScreen)"]
    HOME <-->|"BottomNav"| ACCOUNT["account (AccountScreen)"]
    SEARCH -->|"Obrir llista"| DETAIL
    ACCOUNT -->|"Tancar sessió"| AUTH
```

## Gestió de l'estat i sincronització en temps real

- `ListViewModel` combina tres fluxos amb `combine`:
  1. `listRepository.getListsFlow()` (listener en temps real de `lists` ordenat per `createdAt` descendent).
  2. `preferencesRepository.listOrderFlow` (ordre local guardat a DataStore).
  3. `_itemsMap` (mapa `listId -> List<ListItem>` alimentat per un `addSnapshotListener` per cada llista per mantenir els comptadors `pendingCount` i `inCartCount` actualitzats en viu).
- `SettingsViewModel` exposa `language`, `themeMode` i `notificationsEnabled` mitjançant `stateIn(..., SharingStarted.WhileSubscribed(5000), ...)`.
- `AuthViewModel` observa `authRepository.authStateFlow` i carrega el perfil de `users/{uid}` quan hi ha sessió activa.

## Neteja automàtica d'1 hora

L'eliminació d'elements en estat `in_cart` amb `addedToCartAt >= 1 hora` s'executa des de tres punts:
1. En obrir una llista (`ListViewModel.observeListItems`).
2. En un bucle periòdic mentre `ListViewModel` és actiu (`startPeriodicCartCleanup`).
3. En segon pla cada hora mitjançant `AutoCleanAndNotifyWorker` registrat a `LlistAppApplication` amb `ExistingPeriodicWorkPolicy.KEEP`.

## Observacions arquitectòniques

- No s'utilitza injecció de dependències (Hilt/Koin): els `ViewModel` instancien directament els repositoris.
- Els tests automatitzats actuals són només les plantilles per defecte (`ExampleUnitTest.kt`, `ExampleInstrumentedTest.kt`).
- `ListRepository.searchItemsGlobal` fa una descàrrega de totes les llistes i subcol·leccions `items` per filtrar al client; això funciona bé per a volums petits, però pot incrementar les lectures de Firestore si el nombre de llistes/articles creix molt.
