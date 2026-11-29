# Configuración — Reto 12: Autenticación con Google (Firebase)

Esta app delega la autenticación en Google mediante **Credential Manager** + **Firebase
Authentication**. No almacena contraseñas: el proveedor (Google) pide las credenciales y la app
solo recibe un ID token que canjea con Firebase.

El proyecto **compila y sincroniza** con el archivo `app/google-services.json` incluido, pero ese
archivo es un **placeholder** con valores ficticios. Para que el inicio de sesión funcione de
verdad hay que reemplazarlo por el archivo real y configurar el Web client ID. Siga estos pasos.

## 1. Crear el proyecto en Firebase y registrar la app Android

1. Entre a <https://console.firebase.google.com/> y cree un proyecto.
2. Agregue una app Android con el nombre de paquete exactamente:
   `com.example.autenticacion`.

## 2. Habilitar Google como proveedor de inicio de sesión

1. En la consola de Firebase: **Authentication → Sign-in method** (Método de acceso).
2. Habilite el proveedor **Google** y guarde.

## 3. Reemplazar el `google-services.json` placeholder

1. Descargue el archivo `google-services.json` real desde la configuración de la app Android en
   Firebase.
2. Reemplace el archivo placeholder ubicado en `app/google-services.json` por el real.

## 4. Configurar el Web client ID

1. En Firebase/Google Cloud, ubique el OAuth client **"Web client (auto created by Google
   Service)"** (es el *Web client ID*, termina en `.apps.googleusercontent.com`).
2. Péguelo en `app/src/main/res/values/strings.xml`, en el recurso:
   ```xml
   <string name="default_web_client_id" translatable="false">TU_WEB_CLIENT_ID.apps.googleusercontent.com</string>
   ```
   Reemplace el valor `TODO_REEMPLAZAR_WEB_CLIENT_ID...` por el real.

## 5. Agregar la huella SHA-1 de depuración

1. Desde la raíz del proyecto, obtenga la huella SHA-1 de depuración:
   ```
   .\gradlew.bat signingReport
   ```
2. Copie el valor **SHA-1** de la variante `debug`.
3. En Firebase: **Configuración del proyecto → Tus apps → (app Android) → Agregar huella digital**
   y pegue el SHA-1.
4. Vuelva a descargar el `google-services.json` actualizado y reemplácelo de nuevo (paso 3).

---

Con estos cinco pasos completados, al pulsar **"Iniciar sesión con Google"** la app redirige al
selector de cuentas de Google y, tras autenticarse, muestra **"Autenticación exitosa"** con el
nombre/correo del usuario, o **"Autenticación fallida"** si el proceso falla o se cancela.
