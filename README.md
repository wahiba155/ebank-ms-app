# E-Bank : application bancaire en microservices

Application bancaire distribuée : microservices Spring Boot, frontend Angular, chatbot IA connecté
par MCP, événements Kafka et sécurité Keycloak. Un client peut demander un crédit depuis le site ou
depuis Telegram ; un conseiller traite la demande et le client reçoit une notification.

Le projet a été construit en quatre parties :

| Partie | Contenu |
| --- | --- |
| [Partie 01](#partie-01--microservices) | `customer-service`, `ebank-service`, OpenFeign, résilience, Eureka, Gateway |
| [Partie 02](#partie-02--chatbot-ia-et-mcp) | Chatbot Spring AI avec mémoire, outils MCP, connecteurs Telegram et Discord |
| [Partie 03](#partie-03--frontend-angular) | Frontend Angular 21 : comptes, clients, chatbot en streaming |
| [Partie 04](#partie-04--demande-de-crédit-sécurisée) | Demande de crédit depuis Angular et Telegram, Kafka, notifications, Keycloak |

## Sommaire

- [Architecture](#architecture)
- [Lancement](#lancement)
- [Configuration de Kafka](#configuration-de-kafka)
- [Comptes de démonstration et droits](#comptes-de-démonstration-et-droits)
- [Partie 01 : microservices](#partie-01--microservices)
- [Partie 02 : chatbot IA et MCP](#partie-02--chatbot-ia-et-mcp)
- [Partie 03 : frontend Angular](#partie-03--frontend-angular)
- [Partie 04 : demande de crédit sécurisée](#partie-04--demande-de-crédit-sécurisée)
- [Scénarios à tester](#scénarios-à-tester)
- [Tests](#tests)
- [Limites connues](#limites-connues)

---

## Architecture

```mermaid
flowchart LR
  client([Client]) --> ng[Angular 4200]
  cons([Conseiller]) --> ng
  client --> tg[Telegram]

  ng -. "connexion OpenID Connect" .-> kc[Keycloak 8080]
  bot -. "client credentials" .-> kc

  ng -- "API + jeton" --> gw[Gateway 9999]
  gw --> cs[credit-service 8059]
  gw --> ns[notification-service 8060]
  gw --> es[ebank-service 8057]
  gw --> cus[customer-service 8056]
  gw --> bot[ebank-bot 8058]

  tg --> bot
  bot -- "MCP + jeton BOT" --> cs
  bot -- "MCP" --> es
  bot -- "MCP" --> cus
  es -- "OpenFeign + jeton SERVICE" --> cus

  cs --> cdb[(credit-db)]
  cs -- "credit-events" --> k{{Kafka 9092}}
  k --> ns
  ns --> ndb[(notification-db)]
```

`discovery-service` (Eureka, 8761) n'est pas représenté : tous les microservices s'y enregistrent et
la Gateway l'utilise pour les trouver.

**Les deux parcours de dépôt**

1. **Angular** : le client se connecte avec Keycloak, remplit le formulaire et confirme. Angular
   appelle `credit-service` par la Gateway avec le jeton du client.
2. **Telegram** : le client associe son compte avec un code à usage unique obtenu par un appel
   authentifié. Le bot recueille le montant et la durée, récapitule, attend `OUI`, puis appelle
   l'outil MCP `submitCreditRequest`.

Le même `credit-service` valide les deux canaux, enregistre la demande, puis publie l'événement.

| Service | Port | Rôle | Base |
| --- | --- | --- | --- |
| `discovery-service` | 8761 | Annuaire Eureka | |
| `gateway-service` | 9999 | Point d'entrée unique, routage, CORS | |
| `customer-service` | 8056 | Clients, serveur MCP | H2 mémoire |
| `ebank-service` | 8057 | Comptes bancaires, serveur MCP | H2 mémoire |
| `ebank-bot` | 8058 | Agent IA, client MCP, Telegram et Discord | |
| `credit-service` | 8059 | Demandes de crédit, tableau de bord, serveur MCP, producteur Kafka | H2 fichier |
| `notification-service` | 8060 | Notifications, consommateur Kafka | H2 fichier |
| `angular-front` | 4200 | Interface web | |
| Keycloak | 8080 | Authentification, realm `ebank` | |
| Kafka | 9092 | Événements de crédit | |

**Technologies** : Java 21, Spring Boot 4.1, Spring Cloud, Spring Security (OAuth 2.0), Spring AI 2.0
(MCP), Apache Kafka 4.1, Keycloak 26, Angular 21, Bootstrap 5, Docker Compose.

---

## Lancement

### Prérequis

- Java 21
- Node.js compatible avec Angular 21 (`^20.19`, `^22.12` ou `>=24`) et npm
- Docker Desktop
- Sous Windows : Git Bash pour exécuter les scripts du dossier `scripts/`

### 1. Kafka et Keycloak

```bash
docker compose up -d
docker compose ps
```

Le realm `ebank` (rôles, clients OAuth 2.0 et comptes) est importé automatiquement depuis
`keycloak/ebank-realm.json`. Après une modification de ce fichier :

```bash
docker compose up -d --force-recreate keycloak
```

### 2. Variables d'environnement du chatbot

Elles se définissent dans l'IDE ou dans le shell et ne doivent jamais être ajoutées au dépôt.

| Variable | Utilisation |
| --- | --- |
| `groqApi` | Clé API Groq utilisée par Spring AI |
| `telegram` | Token du bot Telegram |
| `discord` | Token du bot Discord |

### 3. Microservices

Démarrer dans cet ordre, depuis IntelliJ ou depuis le dossier de chaque service avec
`./mvnw spring-boot:run` :

1. `discovery-service`
2. `customer-service`, puis `ebank-service` une fois le premier visible dans Eureka
3. `credit-service` et `notification-service`
4. `gateway-service`
5. `ebank-bot`

Attendre environ une minute que la Gateway découvre les services. L'état est visible sur
`http://localhost:8761`.

> Les bases de `credit-service` et `notification-service` sont créées dans `./data`, relatif au
> dossier de lancement. Il faut donc toujours lancer ces services de la même façon pour retrouver
> les mêmes données.

### 4. Frontend

```bash
cd angular-front
npm install
npm start
```

Ouvrir exactement `http://localhost:4200` : c'est la seule origine autorisée par le CORS.

---

## Configuration de Kafka

| Élément | Valeur |
| --- | --- |
| Broker | `localhost:9092` (image `apache/kafka:4.1.2`) |
| Topic | `credit-events` |
| Clé | Référence de la demande |
| Producteur | `credit-service` |
| Événements | `CREDIT_CREATED` au dépôt, `CREDIT_DECIDED` après la décision |
| Consommateur | `notification-service`, groupe `notification-service` |
| Reprise | `auto-offset-reset=earliest` : les événements manqués sont lus au redémarrage |
| Idempotence | `eventId` unique : un événement reçu plusieurs fois ne crée qu'une notification |

Les événements sont publiés après l'enregistrement en base (`@TransactionalEventListener`, phase
`AFTER_COMMIT`).

---

## Comptes de démonstration et droits

| Utilisateur | Mot de passe | Rôle |
| --- | --- | --- |
| `imane` | `imane` | `CLIENT` |
| `yassine` | `yassine` | `CLIENT` |
| `conseiller` | `conseiller` | `CONSEILLER` |

Console Keycloak : `http://localhost:8080`, avec `admin` / `admin`. Ces identifiants et les secrets du
realm sont des valeurs de démonstration locale.

| Action | Client | Conseiller |
| --- | --- | --- |
| Déposer une demande de crédit | oui | non |
| Consulter des demandes | les siennes | toutes |
| Accepter ou refuser une demande | non | oui |
| Tableau de bord des crédits | non | oui |
| Notifications | les siennes | non |
| Comptes, clients et assistant IA | non | oui |

Les droits sont vérifiés par chaque microservice à partir du jeton. Angular masque seulement les
pages inutiles.

---

## Partie 01 : microservices

Vidéo de référence : [Partie 1](https://www.youtube.com/watch?v=cdFz3VemT1Q)

### Étape 1. Développer `customer-service`

Le service gère les clients (nom, email) avec Spring Data JPA et une base H2. Trois clients sont créés
au démarrage : Mohamed, Imane et Yassine.

| Méthode | URL | Rôle |
| --- | --- | --- |
| `GET` | `/customers` | Liste des clients |
| `GET` | `/customers/{id}` | Détail d'un client |
| `POST` | `/customers` | Ajout d'un client |

![Liste des clients](docs/screenshots/partie-01/01-liste-clients.png)

![Détail d'un client](docs/screenshots/partie-01/02-detail-client.png)

### Étape 2. Développer `ebank-service`

Le service gère les comptes bancaires : solde, type (`CURRENT-ACCOUNT` ou `SAVING-ACCOUNT`), date de
création et identifiant du client. Quinze comptes sont créés au démarrage, cinq par client.

| Méthode | URL | Rôle |
| --- | --- | --- |
| `GET` | `/accounts` | Liste des comptes |
| `GET` | `/accounts/{id}` | Détail d'un compte avec son client |
| `POST` | `/accounts` | Création d'un compte |

![Liste des comptes](docs/screenshots/partie-01/03-liste-comptes.png)

### Étape 3. Faire communiquer les deux services avec OpenFeign

`ebank-service` appelle `customer-service` par son nom Eureka, sans adresse écrite dans le code :

```java
@FeignClient(name = "customer-service")
public interface CustomerRestClient {
    @GetMapping("/customers/{id}")
    @CircuitBreaker(name = "customerService", fallbackMethod = "getDefaultCustomer")
    Customer getCustomerById(@PathVariable("id") Long id);
}
```

Le détail d'un compte contient ainsi le nom et l'email du client.

![Compte avec les informations du client](docs/screenshots/partie-01/04-compte-avec-client-openfeign.png)

### Étape 4. Tolérer les pannes avec Resilience4J

Si `customer-service` est arrêté, le disjoncteur appelle la méthode de secours. Le compte reste
consultable et le client vaut `Not available`.

![Réponse de secours quand customer-service est arrêté](docs/screenshots/partie-01/05-resilience-client-indisponible.png)

### Étape 5. Développer la Gateway

`gateway-service` est le point d'entrée unique, sur le port 9999. Ses routes sont créées
automatiquement à partir des services inscrits dans Eureka :

```text
http://localhost:9999/CUSTOMER-SERVICE/customers
http://localhost:9999/EBANK-SERVICE/accounts
```

Les captures des étapes 1 à 4 sont obtenues par cette Gateway.

### Étape 6. Développer le Discovery Service

`discovery-service` est un serveur Eureka. Chaque microservice s'y enregistre avec son nom et son port.

![Services enregistrés dans Eureka](docs/screenshots/partie-01/06-eureka-services.png)

### Étape 7. Tester le backend avec un client REST

Les services ont été testés dans le navigateur par la Gateway et avec Swagger UI
(`http://localhost:8057/swagger-ui.html` pour les comptes).

![Test de GET /accounts dans Swagger UI](docs/screenshots/partie-01/07-swagger-comptes.png)

> Depuis la partie 04, ces adresses demandent un jeton : utiliser `scripts/test-comptes.sh`.

---

## Partie 02 : chatbot IA et MCP

Vidéo de référence : [Partie 2](https://www.youtube.com/watch?v=JHvxSZTWSsY)

### Étape 1. Développer l'agent IA avec Spring AI

`ebank-bot` utilise le `ChatClient` de Spring AI. Le modèle est servi par Groq, dont l'API est
compatible avec celle d'OpenAI. La clé est lue dans la variable d'environnement `groqApi`.

![Question posée à l'agent](docs/screenshots/partie-02/01-agent-ia.png)

Une mémoire de conversation (`ChatMemory`) lui permet de se souvenir des messages précédents.

![Mémoire de conversation](docs/screenshots/partie-02/02-memoire-conversation.png)

### Étape 2. Exposer les microservices avec MCP

`customer-service` et `ebank-service` deviennent des serveurs MCP. Leurs méthodes sont publiées comme
outils avec une annotation :

```java
@McpTool(description = "Get All Customers")
public List<Customer> getAllCustomers() {
    return customerRepository.findAll();
}
```

```properties
spring.ai.mcp.server.protocol=streamable
```

### Étape 3. Tester les outils MCP

Chaque serveur répond sur `/mcp` : `http://localhost:8056/mcp` pour les clients et
`http://localhost:8057/mcp` pour les comptes. Un client MCP s'y connecte, liste les outils, puis les
appelle. Le script `scripts/test-mcp.sh` montre ces échanges avec `credit-service`.

### Étape 4. Connecter le chatbot aux microservices

`ebank-bot` est client MCP des deux serveurs :

```properties
spring.ai.mcp.client.streamable-http.connections.customer.url=http://localhost:8056/mcp
spring.ai.mcp.client.streamable-http.connections.ebank.url=http://localhost:8057/mcp
```

L'agent choisit l'outil adapté à la question et répond avec les données des services.

### Étape 5. Tester le chatbot avec un client REST

Le chatbot répond sur `GET /chat?query=...`, testé ici avec Swagger UI.

![Liste des clients obtenue avec MCP](docs/screenshots/partie-02/03-mcp-liste-clients.png)

![Liste des comptes obtenue avec MCP](docs/screenshots/partie-02/04-mcp-liste-comptes.png)

### Étape 6. Tester le chatbot avec Telegram

Le bot est créé avec BotFather et son token est lu dans la variable `telegram`.

<img src="docs/screenshots/partie-02/05-telegram.png" alt="Liste des clients demandée depuis Telegram" width="360">

> Depuis la partie 04, Telegram et Discord n'ont plus accès aux données des clients : n'importe qui
> pouvait les consulter. L'assistant qui voit les données est réservé au conseiller.

### Étape 7. Connecter le chatbot à Discord

L'application Discord est ajoutée au serveur et son token est lu dans la variable `discord`.

![Application autorisée sur le serveur Discord](docs/screenshots/partie-02/06-discord-autorisation.png)

---

## Partie 03 : frontend Angular

Vidéo de référence : [Partie 3](https://youtu.be/wDheR7_2jkQ)

Application Angular 21 : composants standalone, signals, Signal Forms, Bootstrap et rendu Markdown.
Le détail technique est dans [`angular-front/README.md`](angular-front/README.md).

> Ces captures datent de la partie 03, avant l'ajout de la connexion Keycloak.

### Étape 1. Accueil et navigation

Menu responsive Bootstrap et raccourcis vers les pages.

![Page d'accueil](docs/screenshots/partie-03/01-accueil.png)

### Étape 2. Liste des comptes

Données lues par la Gateway, avec états de chargement et d'erreur et un indicateur global.

![Comptes bancaires](docs/screenshots/partie-03/02-comptes.png)

### Étape 3. Ajout d'un compte

Formulaire Signal Forms : solde minimum de 1000, type et client obligatoires.

![Ajout d'un compte](docs/screenshots/partie-03/03-ajout-compte.png)

### Étape 4. Liste des clients

![Clients](docs/screenshots/partie-03/04-clients.png)

### Étape 5. Assistant bancaire

La réponse arrive progressivement par `/chat/stream` et s'affiche en Markdown.

![Assistant bancaire](docs/screenshots/partie-03/05-chatbot.png)

---

## Partie 04 : demande de crédit sécurisée

Travail complémentaire en groupe : un parcours sécurisé, du dépôt par le client à la décision du
conseiller, avec deux modes de dépôt et une extension.

### Étape 1. Infrastructure Docker

Kafka et Keycloak démarrent avec Docker Compose.

![Conteneurs Kafka et Keycloak](docs/screenshots/partie-04/01-docker-kafka-keycloak.png)

### Étape 2. Realm Keycloak

Le realm `ebank` contient quatre rôles : `CLIENT`, `CONSEILLER`, `BOT` pour le chatbot et `SERVICE`
pour les appels entre microservices. Il est importé automatiquement au démarrage.

![Connexion à la console Keycloak](docs/screenshots/partie-04/02-keycloak-connexion.png)

![Utilisateurs du realm ebank](docs/screenshots/partie-04/02-keycloak-utilisateurs-realm.png)

### Étape 3. Microservice de crédit

`credit-service` possède sa propre base de données. Chaque demande reçoit une référence et le statut
« En attente ».

![credit-service dans Eureka](docs/screenshots/partie-04/03-eureka-credit-service.png)

### Étape 4. Règles métier

- Montant de 1 000 à 500 000 DH, durée de 6 à 84 mois.
- Motif obligatoire pour accepter comme pour refuser.
- Une demande traitée conserve sa décision.
- Un client ne peut pas consulter la demande d'un autre.

![Tests unitaires de credit-service](docs/screenshots/partie-04/04-tests-unitaires-credit.png)

### Étape 5. API sécurisée avec OAuth 2.0

| Méthode | URL (`/CREDIT-SERVICE/...`) | Rôle |
| --- | --- | --- |
| `POST` | `/credits` | `CLIENT` |
| `GET` | `/credits/mine` | `CLIENT` |
| `GET` | `/credits/{reference}` | `CLIENT` propriétaire ou `CONSEILLER` |
| `GET` | `/credits?from=&to=` | `CONSEILLER` |
| `GET` | `/credits/dashboard?from=&to=` | `CONSEILLER` |
| `POST` | `/credits/{reference}/decision` | `CONSEILLER` |
| `POST` | `/telegram/link-code` | `CLIENT` |
| `GET` | `/telegram/link` | `CLIENT` |

L'identité du client vient toujours du jeton, jamais du contenu de la requête.

![Contrôle des droits sur l'API de crédit](docs/screenshots/partie-04/05-api-credit-securisee.png)

### Étape 6. Indicateurs du conseiller

L'API calcule les compteurs et le délai moyen entre le dépôt et la décision, avec un filtre sur la
date de dépôt.

![Indicateurs du tableau de bord](docs/screenshots/partie-04/06-api-tableau-de-bord.png)

### Étape 7. Événements Kafka

Les deux événements d'une même demande portent la même clé, sa référence.

![Événements dans le topic credit-events](docs/screenshots/partie-04/07-evenements-kafka.png)

### Étape 8. Notifications sans doublon

`notification-service` consomme les décisions. Le test envoie deux fois le même événement : la
première fois une notification est créée, la seconde il est ignoré.

![Tests unitaires de notification-service](docs/screenshots/partie-04/08-tests-unitaires-notification.png)

![notification-service dans Eureka](docs/screenshots/partie-04/09-eureka-notification-service.png)

Chaque client ne lit que ses propres notifications (`scripts/test-notifications.sh`) :

```text
imane (attendu : 200 et ses notifications)
[{"id":1,"reference":"CR-2026-72DAB58E","message":"Votre demande CR-2026-72DAB58E a été acceptée. Motif : Revenus suffisants", ...}]
   -> code 200
yassine (attendu : 200 et une liste vide)
[]
   -> code 200
conseiller (attendu : 403)
   -> code 403
```

### Étape 9. Sécurisation des services existants

Les comptes et les clients sont réservés au conseiller. `ebank-service` appelle `customer-service`
avec son propre jeton.

![Accès aux comptes et aux clients](docs/screenshots/partie-04/10-comptes-clients-securises.png)

### Étape 10. Sécurisation du chatbot

L'assistant qui accède aux données est réservé au conseiller, et chaque utilisateur a sa propre
conversation. Le bot s'authentifie auprès des serveurs MCP avec le rôle `BOT`.

![Contrôle des droits sur le chatbot](docs/screenshots/partie-04/11-chatbot-securise.png)

### Étape 11. Connexion Angular avec Keycloak

Le menu dépend du rôle. Le conseiller accède aux comptes, aux clients et à l'assistant.

![Accueil du conseiller](docs/screenshots/partie-04/12-connexion-conseiller.png)

Le client accède aux pages Crédit, Mes demandes et Telegram.

![Accueil du client](docs/screenshots/partie-04/13-accueil-client.png)

### Étape 12. Dépôt depuis Angular

Le client saisit le montant et la durée, puis vérifie le récapitulatif avant de confirmer.

![Confirmation de la demande](docs/screenshots/partie-04/14-credit-confirmation.png)

Il reçoit ensuite la référence de sa demande.

![Référence de la demande](docs/screenshots/partie-04/15-credit-reference.png)

La page **Mes demandes** affiche ses demandes des deux canaux, leur statut et ses notifications.

<!-- Capture à ajouter : enlever les marques de commentaire quand le fichier existe
![Mes demandes](docs/screenshots/partie-04/21-mes-demandes.png)
-->

### Étape 13. Tableau de bord du conseiller

Compteurs, délai moyen, filtre par période, et décision avec un motif.

![Tableau de bord du conseiller](docs/screenshots/partie-04/16-tableau-de-bord-conseiller.png)

### Étape 14. Association du compte Telegram

Le client connecté obtient un code valable 10 minutes et utilisable une seule fois, qu'il envoie au
bot avec `/lier CODE`. Un client ne peut pas appeler les outils MCP à la place du bot.

![Code d'association et contrôle des droits](docs/screenshots/partie-04/17-code-association-telegram.png)

<!-- Capture à ajouter : enlever les marques de commentaire quand le fichier existe
![Page Telegram](docs/screenshots/partie-04/22-page-telegram.png)
-->

### Étape 15. Dépôt depuis Telegram avec MCP

| Commande | Effet |
| --- | --- |
| `/lier CODE` | Associe le compte Telegram au client |
| `/credit` | Démarre une demande de crédit |
| `/suivi` | Affiche les dernières demandes |
| `/annuler` | Abandonne la demande en cours |

Ce dialogue est programmé et ne passe pas par l'IA : rien n'est envoyé à `credit-service` avant la
réponse `OUI`.

<img src="docs/screenshots/partie-04/18-telegram-depot-credit.png" alt="Dépôt d'un crédit depuis Telegram" width="320">

### Étape 16. Extension : suivi des demandes depuis Telegram

La commande `/suivi` appelle l'outil MCP `getMyCreditRequests`, qui renvoie uniquement les demandes du
client associé. La demande `CR-2026-E64E3171` est d'abord en attente, puis acceptée.

| Avant la décision | Après la décision |
| --- | --- |
| <img src="docs/screenshots/partie-04/19-telegram-suivi-en-attente.png" alt="Suivi avant la décision" width="320"> | <img src="docs/screenshots/partie-04/20-telegram-suivi-acceptee.png" alt="Suivi après la décision" width="320"> |

---

## Scénarios à tester

| N° | Scénario | Résultat attendu |
| --- | --- | --- |
| 1 | Avec `imane`, déposer une demande depuis Angular et une autre depuis Telegram | Les deux apparaissent chez le conseiller avec leur canal |
| 2 | Avec `conseiller`, traiter la demande Telegram | Le tableau de bord, le statut côté client et les notifications sont mis à jour |
| 3 | `bash scripts/test-acces.sh` | Un autre client ne lit pas la demande ; un client n'accède ni au tableau de bord ni à la décision |
| 4 | Sur Telegram : `/credit`, montant, durée, puis ne pas confirmer | Aucune demande n'est créée |
| 5 | Arrêter `notification-service`, traiter une demande, le redémarrer | La notification est créée au redémarrage |
| 6 | `bash scripts/replay-event.sh` | L'événement rejoué est ignoré, sans doublon |

Résultat du scénario 3 :

```text
Demande d'Imane : CR-2026-E64E3171
Yassine consulte cette demande       : 403  (attendu 403)
Imane ouvre le tableau de bord       : 403  (attendu 403)
Imane prend une decision             : 403  (attendu 403)
```

### Scripts fournis

À lancer depuis la racine du projet, avec les services démarrés.

| Script | Rôle |
| --- | --- |
| `token.sh UTILISATEUR` | Obtenir un jeton Keycloak |
| `test-credit.sh` | Dépôt et droits sur les demandes |
| `test-dashboard.sh` | Indicateurs et filtre par période |
| `test-notifications.sh` | Notifications par utilisateur |
| `test-comptes.sh` | Droits sur les comptes et les clients |
| `test-chat.sh` | Droits sur l'assistant IA |
| `test-telegram.sh` | Code d'association Telegram |
| `test-mcp.sh` | Connexion du bot et liste des outils MCP |
| `test-acces.sh` | Accès interdits de la démonstration |
| `accepter.sh REFERENCE` | Accepter une demande en tant que conseiller |
| `voir-kafka.sh` | Afficher les événements du topic |
| `replay-event.sh` | Rejouer la dernière décision |

---

## Tests

```bash
cd credit-service && ./mvnw test
cd notification-service && ./mvnw test
cd angular-front && npx ng test --watch=false
```

- `credit-service` : référence et statut initial, montant refusé, décision conservée, accès d'un autre
  client.
- `notification-service` : événement reçu deux fois, événement de création ignoré.
- `angular-front` : services, intercepteur et composant racine.

---

## Limites connues

- Si Kafka est indisponible au moment de la publication, l'événement est seulement journalisé.
- Un dialogue Telegram en cours est perdu si le bot redémarre ; aucune demande n'est alors créée.
- Les comptes, les clients et la mémoire du chatbot sont en mémoire : ils sont réinitialisés au
  redémarrage.
- Les secrets du realm Keycloak conviennent uniquement à une démonstration locale.

## Auteur

**Wahiba MOUSSAOUI**

- GitHub : [@wahiba155](https://github.com/wahiba155)
- Dépôt du projet : [ebank-ms-app](https://github.com/wahiba155/ebank-ms-app)