# Política de seguretat — LlistApp

## Comunicació de vulnerabilitats

Aquest repositori encara **no defineix un canal privat específic** (com un correu electrònic de seguretat dedicat) per comunicar vulnerabilitats. Fins que l'autor no n'estableixi un, no publiquis detalls explotables en *issues* públiques.

## Pràctiques de seguretat i estat actual

### Aspectes implementats
- L'autenticació delega la verificació d'identitat a **Google Credential Manager** i **Firebase Authentication**.
- L'exportació de fitxers JSON utilitza `FileProvider` amb `exported="false"` i permisos temporals de lectura (`FLAG_GRANT_READ_URI_PERMISSION`).
- Els fitxers exportats s'emmagatzemen temporalment al directori de memòria cau (`cacheDir/exports/`).

### Riscos i millores recomanades detectats al codi actual
1. **Fitxer `../app/google-services.json` no ignorat:** afegeix `../app/google-services.json` a `.gitignore` i proporciona un `google-services.json.example` si es vol evitar compartir configuració del projecte Firebase.
2. **Web Client ID incrustat a `strings.xml`:** evita publicar identificadors reals directament al control de versions.
3. **Regles de seguretat de Firestore absents del repositori:** documenta i versiona `firestore.rules` assegurant que només usuaris autenticats (`request.auth != null`) puguin llegir i escriure dades, i valora restringir l'accés a `lists` mitjançant membres/propietat si l'app ha de ser multiusuari privat.
4. **Col·lecció `lists` global:** actualment totes les llistes són accessibles per a qualsevol usuari amb accés a la col·lecció `lists`.
5. **Ofuscació desactivada en *release*:** a `../app/build.gradle.kts`, `isMinifyEnabled = false`. Es recomana activar R8/ProGuard per a versions de producció.
6. **Validació d'entrada:** valida i limita la longitud de noms de llistes i productes tant al client com a les regles de Firestore.

## Gestió de credencials i secrets

- No pugis mai claus privades, *keystores* (`.jks`, `.keystore`), tokens de servei ni fitxers `../local.properties` a Git.
- Si es detecta que alguna credencial sensible s'ha publicat, cal **rotar-la immediatament** a Google Cloud Console / Firebase Console.

## Protecció de dades dels usuaris

- LlistApp emmagatzema a Firebase les dades bàsiques de perfil (`uid`, `displayName`, `email`, `photoUrl`), les llistes i els articles.
- Les preferències locals (idioma, tema, notificacions i ordre de llistes) es desen a DataStore al dispositiu.
- Assegura't de complir la normativa de privacitat aplicable (p. ex. RGPD) i completar la pantalla/enllaç de **Política de privacitat** abans de distribuir l'aplicació públicament.
