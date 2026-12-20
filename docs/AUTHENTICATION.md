# Sistema d'autenticació — LlistApp (v5)

LlistApp utilitza **Google Sign-In** mitjançant la nova API **AndroidX Credential Manager** integrada amb **Firebase Authentication**.

## Components implicats

- `MainActivity.kt`: llegeix el `webClientId` des de `R.string.default_web_client_id_placeholder` i el passa a `AppNavHost`.
- `AuthScreen.kt`: mostra el botó «Inicia sessió amb Google», l'indicador de càrrega i errors amb `Snackbar`.
- `AuthViewModel.kt`: gestiona `AuthUiState` (`Idle`, `Loading`, `Success`, `Error`) i exposa `userProfile: StateFlow<User?>`.
- `AuthRepository.kt`: executa el flux de credencials, inicia sessió a Firebase i crea el perfil a Firestore si no existeix.

## Flux d'inici de sessió

```mermaid
sequenceDiagram
    actor U as Usuari
    participant UI as AuthScreen
    participant VM as AuthViewModel
    participant AR as AuthRepository
    participant CM as CredentialManager
    participant FA as FirebaseAuth
    participant FS as Firestore

    U->>UI: Prem "Inicia sessió amb Google"
    UI->>VM: signInWithGoogle(context, webClientId)
    VM->>AR: signInWithGoogleCredential()
    AR->>CM: getCredential(GetGoogleIdOption)
    CM-->>AR: GoogleIdTokenCredential (idToken)
    AR->>FA: signInWithCredential(GoogleAuthProvider)
    FA-->>AR: FirebaseUser
    AR->>FS: users/{uid}.get() / set() si no existeix
    AR-->>VM: Result.success(user)
    VM-->>UI: AuthUiState.Success -> Navega a "home"
```

## Gestió de sessió i tancament

- `AuthRepository.authStateFlow` utilitza `FirebaseAuth.AuthStateListener` dins un `callbackFlow`.
- A `AppNavHost`, un `LaunchedEffect(authState)` redirigeix automàticament a la ruta `auth` (neteja la pila amb `popUpTo(0) { inclusive = true }`) quan `currentUser == null`.
- Des de `AccountScreen`, confirmar el diàleg de tancament crida `authViewModel.signOut()`, que executa `auth.signOut()` i restableix l'estat.
