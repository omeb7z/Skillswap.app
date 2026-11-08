# SkillSwap Campus — enveloppe Android

Cette petite application Android ouvre SkillSwap Campus dans une WebView
native, sans barre d’adresse. Elle ne duplique pas le site : elle charge la
version PHP/PWA déployée sur votre hébergement.

Dépôt : <https://github.com/omeb7z/Skillswap.app>

## Contenu

- `app/src/ma/skillswap/campus/MainActivity.java` : activité Android unique.
- `app/AndroidManifest.xml` : permissions Internet, HTTPS uniquement.
- `app/res/` : nom de l’application et icône (reprise des icônes PWA).
- `build-apk.ps1` : construction de l’APK sans Gradle ni Android Studio.
- `dist/SkillSwap-Campus.apk` : APK signé avec une clé de test, prêt à installer.

## Premier lancement

L’application demande une seule fois l’adresse **HTTPS** du site, par exemple :

```text
https://votre-campus.infinityfreeapp.com/
```

Elle la mémorise ensuite et ouvre directement le campus. Pour la modifier :
appuyez longuement sur la page du campus, puis choisissez « Changer l’adresse
du site ». En cas de doute, vous pouvez aussi effacer les données de
l’application dans les paramètres Android.

Le site doit être accessible en HTTPS avec un certificat valide. Une adresse
`http://` est volontairement refusée : sans HTTPS, la PWA ne peut pas être
installée et les données de session ne seraient pas protégées.

## Construire l’APK

Prérequis :

- JDK 17 (`JAVA_HOME`) ;
- Android SDK avec `platforms;android-35` et `build-tools;35.0.0`.

Exemple d’installation des composants SDK :

```powershell
sdkmanager "platforms;android-35" "build-tools;35.0.0" "platform-tools"
```

Puis, depuis ce dossier :

```powershell
powershell -ExecutionPolicy Bypass -File .\build-apk.ps1
```

Si le SDK n’est pas dans `ANDROID_SDK_ROOT` / `ANDROID_HOME`, indiquez son
chemin :

```powershell
powershell -ExecutionPolicy Bypass -File .\build-apk.ps1 -SdkRoot "C:\Android\Sdk"
```

L’APK final est écrit dans `dist/SkillSwap-Campus.apk`.

## Intégrer une adresse par défaut

Pour livrer un APK qui ne demande pas l’adresse au premier lancement, ouvrez
`app/src/ma/skillswap/campus/MainActivity.java` et renseignez :

```java
private static final String URL_PAR_DEFAUT = "https://votre-campus.infinityfreeapp.com/";
```

Rebâtissez ensuite l’APK. Une adresse `http://` sera toujours refusée.

## Signature

L’APK fourni est signé avec la clé de test `androiddebugkey` générée dans
`build/skillswap-debug.keystore`. C’est suffisant pour installer l’application
directement sur un téléphone ou pour la distribuer à des camarades.

Pour une publication sur le Play Store, créez une clé de production et
modifiez `build-apk.ps1` pour utiliser cette clé. Ne publiez jamais le fichier
de clé ni son mot de passe.

## Limites connues

- L’APK est une enveloppe : il faut une connexion Internet et un site déployé.
- Le mode hors-ligne complet n’est pas embarqué dans l’APK. La PWA possède sa
  page de secours hors-ligne ; l’APK affiche un écran natif « Campus
  injoignable » avec un bouton Réessayer.
- Les liens externes s’ouvrent dans le navigateur du téléphone.
- L’application ne demande aucune permission autre que l’accès Internet.
