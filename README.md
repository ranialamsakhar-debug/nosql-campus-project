# CampusAcces — Contrôle d'accès d'un campus (Projet N°7)

Application de contrôle d'accès intelligent et de détection d'anomalies basée sur une architecture **Android (Java) → API Node.js/Express (JWT) → 3 bases NoSQL (MongoDB, Cassandra, Neo4j)**.

---

## 1. Prérequis : Docker Desktop
Avant de démarrer le backend, assurez-vous que **Docker Desktop** est actif et que les 3 conteneurs suivants sont démarrés :
* `mongodb` (port `27017`, base `campus_acces`)
* `cassandra2` (port `9042`, keyspace `campus_acces`)
* `neo-campus` (ports `7474` / `7687`, identifiants `neo4j` / `Campus2026!`)

Vérification rapide dans CMD :
```bat
docker ps
```

---

## 2. Démarrer le backend Node.js

Ouvrez l'**Invite de commandes (CMD)** et exécutez :

```bat
cd C:\AndroidProjects\nosqlproject\campus-backend
npm start
```

Vous devez voir :
```text
API prête sur http://localhost:3000 (écoute 0.0.0.0, test : /api/health)
```

### Vérifier que les 3 bases répondent
Ouvrez dans votre navigateur ou testez en CMD :
```bat
curl http://localhost:3000/api/health
```
Réponse attendue :
```json
{"mongodb":"OK","cassandra":"OK","neo4j":"OK"}
```

### Si le port 3000 est déjà utilisé (redémarrage)
```bat
taskkill /F /IM node.exe
cd C:\AndroidProjects\nosqlproject\campus-backend
npm start
```

---

## 3. Lancer l'application Android

1. Ouvrez **Android Studio**.
2. Cliquez sur **Open** et sélectionnez le dossier :
   `C:\AndroidProjects\nosqlproject\CampusAcces`
3. Attendez la fin de **Gradle Sync**.
4. Choisissez un **émulateur Android** (API 24 minimum) puis cliquez sur **Run ▶**.
   * *Note* : L'application appelle `http://10.0.2.2:3000/` (adresse spéciale de l'émulateur vers votre PC). Laissez le terminal `npm start` ouvert pendant l'utilisation.

---

## 4. Comptes de test (Mot de passe commun : `Campus2026!`)

### Comptes principaux recommandés pour la démonstration
| Rôle | Nom | ID | E-mail | Mot de passe |
| :--- | :--- | :--- | :--- | :--- |
| **Étudiant** | Yassine El Amrani | `u001` | `yassineelamrani@campus-atlas.example` | `Campus2026!` |
| **Agent de sécurité** | Karim Essaidi | `u033` | `karimessaidi@campus-atlas.example` | `Campus2026!` |
| **Administrateur** | Soufiane Benkirane | `u037` | `soufianebenkirane@campus-atlas.example` | `Campus2026!` |

### Autres comptes disponibles par rôle (mot de passe `Campus2026!`)
| Rôle | Nom | ID | E-mail |
| :--- | :--- | :--- | :--- |
| **Étudiant** | Salma Bennani | `u002` | `salmabennani@campus-atlas.example` |
| **Enseignant** | Abdelilah Mansouri | `u019` | `abdelilahmansouri@campus-atlas.example` |
| **Enseignant** | Nadia Belhaj | `u020` | `nadiabelhaj@campus-atlas.example` |
| **Personnel** | Hassan Boukhari | `u026` | `hassanboukhari@campus-atlas.example` |
| **Personnel** | Zineb Lamrani | `u027` | `zineblamrani@campus-atlas.example` |
| **Agent de sécurité** | Mounir Tahiri | `u034` | `mounirtahiri@campus-atlas.example` |
| **Administrateur** | Asmae Doukkali | `u038` | `asmaedoukkali@campus-atlas.example` |
| **Visiteur** | Othmane Slaoui | `u039` | `othmaneslaoui@campus-atlas.example` |
| **Visiteur** | Ghita Mernissi | `u040` | `ghitamernissi@campus-atlas.example` |

---

## 5. Tests rapides en ligne de commande (CMD)

Se connecter et récupérer un jeton JWT :
```bat
curl -X POST http://localhost:3000/api/login -H "Content-Type: application/json" -d "{\"email\":\"karimessaidi@campus-atlas.example\",\"mot_de_passe\":\"Campus2026!\"}"
```

Utiliser le jeton (`TON_TOKEN`) sur une route protégée (ex. liste des alertes) :
```bat
curl http://localhost:3000/api/alerts -H "Authorization: Bearer TON_TOKEN"
```

---

## 6. Structure du projet
* `C:\AndroidProjects\nosqlproject\campus-backend\` : API Node.js / Express (`server.js`, `config/`, `middleware/`, `routes/`, `services/`).
* `C:\AndroidProjects\nosqlproject\CampusAcces\` : Application Android Studio Java (`app/src/main/java/ma/emsi/campusacces/`, `app/src/main/res/`).
