# GitHubAuthDemo — Firebase Authentication con GitHub

Proyecto Android (Java + ConstraintLayout) que demuestra cómo integrar
**Firebase Authentication usando GitHub como proveedor OAuth externo**.

Autor: Washington Apunte — Aplicaciones Móviles — UTEQ

---

## 1. QUÉ HACE LA APP

- **LoginActivity**: botón "Iniciar sesión con GitHub". Abre el navegador (Custom Tab), el usuario autoriza en GitHub y regresa a la app autenticado.
- **PerfilActivity**: muestra el avatar, el nombre, el `@username`, el correo (o el aviso de que es privado), el proveedor y el UID. Permite cerrar sesión.

---

## 2. PASOS DE CONFIGURACIÓN (OBLIGATORIOS)

> ⚠️ El proyecto **NO compila** hasta que hagas los pasos 2 al 5.
> Falta el archivo `google-services.json`, que es único de tu cuenta.

### PASO 1 — Abrir el proyecto
1. Descomprime el ZIP.
2. Android Studio → **File → Open** → selecciona la carpeta `GitHubAuthDemo`.
3. Si aparece "Gradle wrapper missing" acepta que Android Studio lo genere,
   o usa **File → Sync Project with Gradle Files**.

### PASO 2 — Crear el proyecto en Firebase
1. Entra a https://console.firebase.google.com
2. **Agregar proyecto** → nombre: `GitHubAuthDemo` → puedes desactivar Analytics.
3. **Anota tu Project ID** (ejemplo: `githubauthdemo-a1b2c`). Lo usarás en el PASO 4.

### PASO 3 — Registrar la app Android
1. En Firebase, clic en el ícono de **Android**.
2. Nombre del paquete: `com.example.githubauthdemo`  ← debe ser IDÉNTICO.
3. **SHA-1: déjalo VACÍO.**
   Dato clave para la exposición: a diferencia de Google Sign-In, **GitHub NO
   necesita SHA-1**, porque usa un flujo web (OAuth por navegador), no nativo.
4. Descarga `google-services.json` y colócalo en:

       GitHubAuthDemo/app/google-services.json

5. Borra el archivo `app/google-services.json.EJEMPLO`.

### PASO 4 — Crear la OAuth App en GitHub
GitHub → foto de perfil → **Settings → Developer settings → OAuth Apps → New OAuth App**

| Campo                      | Valor                                                        |
|----------------------------|--------------------------------------------------------------|
| Application name           | GitHubAuthDemo                                               |
| Homepage URL               | `https://TU-PROJECT-ID.firebaseapp.com`                      |
| Authorization callback URL | `https://TU-PROJECT-ID.firebaseapp.com/__/auth/handler`      |

> ⚠️ Son **DOS guiones bajos** antes de `auth`: `__`
> Ejemplo real: `https://githubauthdemo-a1b2c.firebaseapp.com/__/auth/handler`

Luego: **Register application** → copia el **Client ID** →
**Generate a new client secret** → copia el **Client Secret** (solo se muestra una vez).

### PASO 5 — Habilitar GitHub en Firebase
1. Firebase → **Compilación → Authentication → Comenzar**
2. Pestaña **Sign-in method** → **Agregar proveedor** → **GitHub** → **Habilitar**
3. Pega el **Client ID** y el **Client Secret**.
4. Firebase muestra la **URL de devolución de llamada**: verifica que sea
   EXACTAMENTE la misma que pusiste en GitHub.
5. **Guardar**.

### PASO 6 — Ejecutar
- Usa un **dispositivo real** (más confiable) o un emulador con imagen
  **Google Play / Google APIs** (necesita navegador Chrome).
- **Run ▶** → presiona el botón → autoriza en GitHub → vuelves al perfil.
- Verifica en **Firebase → Authentication → Users**: aparece el usuario con
  proveedor **GitHub**.

---

## 3. FLUJO INTERNO (para explicarlo en la exposición)

```
[Usuario] presiona el botón
        ↓
OAuthProvider.newBuilder("github.com")      → define proveedor + scopes
        ↓
startActivityForSignInWithProvider()        → abre Custom Tab (navegador)
        ↓
[GitHub] muestra "Authorize GitHubAuthDemo"
        ↓
GitHub redirige a la callback de Firebase:
https://PROJECT-ID.firebaseapp.com/__/auth/handler
        ↓
[Firebase] intercambia el code por el access token
        ↓
Firebase crea/recupera el usuario en Authentication → Users
        ↓
La app recibe un AuthResult con:
   • FirebaseUser       (UID, displayName, email, photoUrl)
   • OAuthCredential    (access token de GitHub)
   • AdditionalUserInfo (login, public_repos, isNewUser…)
        ↓
[PerfilActivity] muestra los datos
```

---

## 4. LAS 6 LÍNEAS CLAVE DEL CÓDIGO (para la diapositiva)

```java
OAuthProvider.Builder proveedor = OAuthProvider.newBuilder("github.com");
proveedor.setScopes(Arrays.asList("user:email", "read:user"));

FirebaseAuth.getInstance()
        .startActivityForSignInWithProvider(this, proveedor.build())
        .addOnSuccessListener(resultado -> { /* usuario autenticado */ })
        .addOnFailureListener(error     -> { /* manejar el error   */ });
```

---

## 5. DEPENDENCIA QUE TODOS OLVIDAN

```gradle
implementation 'androidx.browser:browser:1.8.0'
```

Sin ella el botón **no abre nada**: GitHub usa un Custom Tab (navegador
embebido), no un diálogo nativo como Google.

---

## 6. ERRORES COMUNES

| Error | Causa | Solución |
|---|---|---|
| `The redirect_uri MUST match the registered callback URL` | La callback en GitHub no coincide | Debe ser exactamente `https://PROJECT-ID.firebaseapp.com/__/auth/handler` (doble `_`) |
| `This operation is not allowed` | GitHub deshabilitado en Firebase | Authentication → Sign-in method → habilitar GitHub |
| `Default FirebaseApp is not initialized` | Falta `google-services.json` | Colocarlo en `app/` |
| El botón no abre nada | Falta Custom Tabs | Agregar `androidx.browser:browser` |
| `getEmail()` devuelve `null` | Correo privado en GitHub | Scope `user:email` + validar el null (¡es la desventaja que expones!) |
| `Web storage unsupported` | Emulador sin navegador | Usar imagen con Google Play/APIs |

---

## 7. RELACIÓN CON TU PARTE DE LA EXPOSICIÓN

Esta app demuestra en vivo las **ventajas y desventajas**:

**Ventajas demostradas**
- Login en 1 clic, sin crear contraseña.
- Firebase persiste la sesión solo (`getCurrentUser()` en `onStart()`).
- Se obtienen nombre, avatar y username automáticamente.
- Se recibe el **access token de GitHub** para consumir su API.

**Desventajas demostradas**
- Si el correo es privado en GitHub → `getEmail()` devuelve **null**
  (la app lo muestra: "Correo no disponible").
- Configuración manual de la OAuth App (GitHub no se auto-configura).
- Depende del navegador: sin Custom Tabs o sin internet, no hay login.
- El usuario debe tener cuenta de GitHub (no sirve para público general).
