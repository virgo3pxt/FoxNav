# FoxNav2

Application Android d'assistance à la navigation piétonne pour personnes malvoyantes.  
Elle combine la détection d'obstacles en temps réel via un capteur Bluetooth Low Energy (BLE) avec une navigation GPS vocale vers une destination.

---

## Ce que fait l'application

### 1. Détection d'obstacles BLE (`MainActivity`)

L'écran principal se connecte à un capteur de distance nommé **FOX_TOF** via Bluetooth Low Energy.  
Le capteur envoie en continu la distance à l'obstacle le plus proche, sous la forme `DIST:<valeur>`.

Une fois l'**assistance activée**, l'application analyse chaque nouvelle mesure et déclenche des alertes progressives :

| Distance mesurée | Alerte vocale | Vibration |
|---|---|---|
| ≤ 3 m | *"Obstacle at three meters."* | 200 ms |
| ≤ 2 m | *"Obstacle at two meters."* | 500 ms |
| ≤ 1 m | *"Obstacle at one meter. Stop."* | 1 000 ms |
| > 3,2 m | Silence (réinitialisation) | — |

> Les alertes utilisent un mécanisme d'**hystérésis** : chaque seuil ne se déclenche qu'une seule fois jusqu'à ce que l'obstacle repasse au-delà de 3,2 m. Cela évite les alertes répétitives.

L'affichage en temps réel montre :
- L'état de la connexion BLE (Recherche / Connexion / Connecté / Déconnecté)
- La distance mesurée en mètres
- Le niveau d'alerte courant

**Bouton Urgence** : appuie sur le GPS haute précision pour récupérer la position GPS de l'utilisateur, la convertit en adresse lisible (via `Geocoder`) et la lit à voix haute. En cas d'échec du géocodage, les coordonnées brutes sont annoncées.

---

### 2. Machine à états d'alerte (`AlertLogic`)

Classe Java pure (sans dépendance Android) qui encapsule toute la logique de déclenchement des alertes.  
Elle maintient l'état des drapeaux `alert3m`, `alert2m`, `alert1m` et produit un niveau d'alerte (`NONE`, `THREE_METERS`, `TWO_METERS`, `ONE_METER`) uniquement quand l'état change. Cela rend la logique entièrement testable en JVM.

---

### 3. Navigation piétonne vocale (`MapActivity`)

Accessible via le bouton **Destination** de l'écran principal.

1. La carte Google Maps s'ouvre et centre la vue sur la position GPS actuelle de l'utilisateur.
2. L'application annonce vocalement *"Where do you want to go?"* puis ouvre le microphone.
3. L'utilisateur dit sa destination à voix haute.
4. La destination est géocodée (conversion texte → coordonnées GPS) sur un thread d'arrière-plan.
5. Un marqueur et une ligne droite de prévisualisation sont affichés sur la carte entre la position actuelle et la destination.
6. L'application annonce vocalement l'adresse complète trouvée, puis lance **Google Maps en mode marche à pied** (`mode=w`).
7. Si Google Maps n'est pas installé, un navigateur web s'ouvre sur `maps.google.com` avec le même itinéraire.

---

## Architecture

```
MainActivity       → Écran principal : BLE + alertes obstacles + urgence GPS
  └── AlertLogic  → Machine à états pure (détection de seuils, hystérésis)
MapActivity        → Écran secondaire : carte + reconnaissance vocale + navigation piétonne
```

---

## Permissions requises

| Permission | Utilisation |
|---|---|
| `BLUETOOTH`, `BLUETOOTH_ADMIN` | BLE (Android ≤ 11) |
| `BLUETOOTH_SCAN`, `BLUETOOTH_CONNECT` | BLE (Android 12+) |
| `ACCESS_FINE_LOCATION`, `ACCESS_COARSE_LOCATION` | GPS + scan BLE |
| `INTERNET` | Géocodage et cartes |
| `RECORD_AUDIO` | Reconnaissance vocale |
| `VIBRATE` | Alertes haptiques |

---

## Configuration requise

- **Android** : API 30 minimum (Android 11), cible API 35
- **Capteur BLE** : appareil nommé `FOX_TOF`, service UUID `0000ffe0-…`, caractéristique `0000ffe1-…`
- **Clé API Google Maps** : à renseigner dans `AndroidManifest.xml` à la place de `YOUR_API_KEY_HERE`

---

## Tests

| Type | Fichier | Description |
|---|---|---|
| Unitaire (JVM) | `AlertLogicTest.java` | Vérifie la logique d'alertes et d'hystérésis |
| Unitaire | `ExampleUnitTest.java` | Test de base |
| Instrumentation | `MapActivityEspressoTest.java` | Tests UI de `MapActivity` avec Espresso |

Frameworks de test : **JUnit 4**, **Mockito**, **Robolectric**, **Espresso**.
