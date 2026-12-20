# E-Bank Microservices Application

Application bancaire distribuée basée sur une architecture de microservices Spring Boot et un
frontend Angular. Le projet est développé en trois parties :

1. **Partie 01** : microservices `customer-service` et `ebank-service`, communication OpenFeign,
   résilience, `discovery-service` et `gateway-service`.
2. **Partie 02** : chatbot Spring AI (`ebank-bot`) connecté aux microservices via MCP, avec
   connecteurs Telegram et Discord.
3. **Partie 03** : frontend Angular connecté au backend via la Gateway, avec gestion des comptes,
   des clients, formulaire d'ajout de compte (Signal Forms) et chatbot en streaming Markdown.

## Architecture

```text
Angular (4200)
   │  HTTP / CORS
   ▼
gateway-service (9999) ── Eureka ──► discovery-service (8761)
   ├──► EBANK-SERVICE (8057)      ebank-service      (H2 : accounts-db + serveur MCP)
   ├──► CUSTOMER-SERVICE (8056)   customer-service   (H2 : customer-db + serveur MCP)
   └──► EBANKBOT-SERVICE (8058)   ebank-bot          (Spring AI + MCP client + Telegram/Discord)
```

| Microservice | Port | Nom Eureka | Rôle |
| --- | --- | --- | --- |
| `discovery-service` | 8761 | — | Serveur Eureka |
| `customer-service` | 8056 | `CUSTOMER-SERVICE` | Gestion des clients, serveur MCP |
| `ebank-service` | 8057 | `EBANK-SERVICE` | Gestion des comptes bancaires, serveur MCP |
| `ebank-bot` | 8058 | `EBANKBOT-SERVICE` | Agent IA Spring AI, client MCP, endpoints `/chat` et `/chat/stream` |
| `gateway-service` | 9999 | `GATEWAY-SERVICE` | Gateway réactive, routage par `serviceId` Eureka, CORS |
| `angular-front` | 4200 | — | Frontend Angular 21 |

### Points d'entrée utilisés par le frontend (via la Gateway)

Les noms de services dans les URLs de la Gateway correspondent aux `serviceId` Eureka **en
majuscules**.

| Méthode | URL | Description |
| --- | --- | --- |
| `GET` | `http://localhost:9999/EBANK-SERVICE/accounts` | Liste des comptes bancaires |
| `POST` | `http://localhost:9999/EBANK-SERVICE/accounts` | Création d'un compte bancaire |
| `GET` | `http://localhost:9999/CUSTOMER-SERVICE/customers` | Liste des clients |
| `GET` | `http://localhost:9999/EBANKBOT-SERVICE/chat?query=...` | Réponse complète du chatbot (texte) |
| `GET` | `http://localhost:9999/EBANKBOT-SERVICE/chat/stream?query=...` | Réponse du chatbot en streaming progressif (`text/plain`) |

## Prérequis

- Java 21
- Maven (ou le wrapper `mvnw` / `mvnw.cmd` fourni)
- Node.js compatible Angular 21 (`^20.19`, `^22.12` ou `>=24`)
- npm

## Variables d'environnement du chatbot

Le microservice `ebank-bot` lit trois variables d'environnement (à définir dans l'IDE ou dans le
shell, sans jamais les committer) :

| Variable | Utilisation |
| --- | --- |
| `groqApi` | Clé API Groq utilisée par Spring AI (`spring.ai.openai.api-key`) |
| `discord` | Token du bot Discord |
| `telegram` | Token du bot Telegram |

Sans ces variables, `ebank-bot` ne démarre pas correctement ; les autres microservices et le
frontend restent utilisables (la page Bot affiche alors une erreur HTTP explicite).

## Ordre de démarrage du backend

Démarrer les services dans cet ordre et attendre leur enregistrement dans Eureka
(`http://localhost:8761`) :

1. `discovery-service`
2. `customer-service`
3. `ebank-service`
4. `gateway-service`
5. `ebank-bot`

Exemple avec les jars packagés :

```bash
./mvnw -DskipTests package
java -jar discovery-service/target/discovery-service-0.0.1-SNAPSHOT.jar
java -jar customer-service/target/customer-service-0.0.1-SNAPSHOT.jar
java -jar ebank-service/target/ebank-service-0.0.1-SNAPSHOT.jar
java -jar gateway-service/target/gateway-service-0.0.1-SNAPSHOT.jar
java -jar ebank-bot/target/ebank-bot-0.0.1-SNAPSHOT.jar
```

> **Remarque réseau** : `ebank-service` conserve la configuration existante
> `eureka.instance.prefer-ip-address=true`. Si l'adresse IP locale de la machine change après
> l'enregistrement, la Gateway peut ne plus joindre `EBANK-SERVICE`. Pour un démarrage local, il est
> possible de surcharger cette option sans modifier le fichier de configuration :
> `java -jar ebank-service/target/ebank-service-0.0.1-SNAPSHOT.jar --eureka.instance.prefer-ip-address=false`

### CORS

Le CORS est configuré **uniquement au niveau de `gateway-service`**
(`gateway-service/src/main/resources/application.yml`, clé
`spring.cloud.gateway.server.webflux.globalcors`). L'unique origine autorisée est
`http://localhost:4200`, avec les méthodes `GET`, `POST`, `PUT`, `DELETE`, `PATCH`, `OPTIONS`.
Les microservices métier n'ont pas été modifiés pour CORS.

### Streaming du chatbot

En plus de l'endpoint classique `GET /chat` (conservé), `ebank-bot` expose désormais :

- `EbankAiAgent.chatStream(Prompt)` : retourne un `Flux<String>` via `ChatClient.stream().content()`.
- `GET /chat/stream?query=...` : endpoint `produces = text/plain` qui émet les tokens au fur et à
  mesure de leur génération. La Gateway relaie la réponse en `Transfer-Encoding: chunked`.

---

## Frontend Angular

### Technologies

- **Angular 21.2** (composants standalone, signals, nouveau control flow `@if` / `@for`, `inject()`)
- **TypeScript 5.9**
- **Bootstrap 5.3** (CSS + JS bundle pour le menu responsive)
- **Bootstrap Icons 1.13**
- **RxJS 7** (`map`, `catchError`, `of`, `finalize`, `firstValueFrom`)
- **Angular Router** et **Angular HttpClient**
- **ngx-markdown 21.3** + **marked 17** pour le rendu Markdown des réponses du chatbot
- **Angular Signal Forms** (`@angular/forms/signals`) pour le formulaire d'ajout de compte
- **Vitest** pour les tests unitaires

### Structure du frontend

```text
angular-front/
├── src/
│   ├── app/
│   │   ├── components/
│   │   │   ├── accounts/        # Liste des comptes (tableau Bootstrap, états RequestState)
│   │   │   ├── add-account/     # Formulaire Signal Forms + POST /accounts
│   │   │   ├── bot/             # Chatbot Markdown + streaming progressif
│   │   │   ├── customers/       # Liste des clients
│   │   │   └── home/            # Page d'accueil
│   │   ├── config/
│   │   │   └── api.config.ts    # URL Gateway et chemins des services
│   │   ├── interceptors/
│   │   │   └── loading.interceptor.ts
│   │   ├── models/
│   │   │   ├── account.model.ts
│   │   │   ├── customer.model.ts
│   │   │   └── request-state.model.ts
│   │   ├── services/
│   │   │   ├── account.service.ts
│   │   │   ├── customer.service.ts
│   │   │   ├── http-error.util.ts
│   │   │   └── loading.service.ts
│   │   ├── app.config.ts
│   │   ├── app.routes.ts
│   │   ├── app.ts / app.html / app.css
│   │   └── styles.css
│   ├── index.html
│   └── main.ts
├── docs/screenshots/            # Captures réelles de l'application
├── angular.json
├── package.json
└── README.md
```

### Fonctionnalités

- **Navigation** : navbar Bootstrap responsive avec les liens `Home`, `Accounts`, `Customers`, `Bot`
  et `router-outlet`.
- **Comptes bancaires** (`/accounts`) : chargement via `AccountService.getAccounts()` depuis
  `EBANK-SERVICE/accounts`, affichage ID / Balance / Created At / Type / Customer ID, gestion des
  états `SUCCESS` / `ERROR` avec `RequestState`, message d'erreur Bootstrap `text-danger`, bouton
  d'actualisation et bouton d'ajout.
- **Clients** (`/customers`) : chargement via `CustomerService.getCustomers()` depuis
  `CUSTOMER-SERVICE/customers`, affichage ID / Name / Email, gestion du chargement et des erreurs.
- **Spinner global** : `LoadingService` basé sur un `signal`, `loadingInterceptor` fonctionnel
  enregistré via `provideHttpClient(withInterceptors([loadingInterceptor]))` dans `app.config.ts`.
  Le spinner s'affiche pour toutes les requêtes HttpClient, y compris le chatbot, et s'arrête avec
  `finalize()` en cas de succès comme d'erreur.
- **Chatbot** (`/bot`) : questions en langage naturel, suggestions cliquables, réponses rendues en
  Markdown avec `ngx-markdown`. `askAgentStream()` utilise `HttpClient` avec `observe: 'events'`,
  `reportProgress: true` et `responseType: 'text'`, gère `Sent`, `DownloadProgress`
  (`partialText` cumulatif) et `Response`, et met à jour progressivement le message de l'assistant.
  La méthode `askAgent()` (endpoint classique `/chat`) est également conservée.
- **Ajout de compte** (`/add-account`) : formulaire Angular Signal Forms avec validations
  (balance obligatoire et >= 1000, type obligatoire et >= 4 caractères, customerId obligatoire et
  >= 1), messages d'erreur sous les champs, POST réel vers `EBANK-SERVICE/accounts`, redirection
  vers `/accounts?created=true` avec message de confirmation et rechargement des comptes, ou
  affichage d'une erreur en cas d'échec.
- **Page d'accueil** (`/`) : présentation et raccourcis vers les différentes sections.

### Dépendances frontend

| Paquet | Version |
| --- | --- |
| `@angular/*` | 21.2.28 (CLI 21.2.34) |
| `bootstrap` | 5.3.9 |
| `bootstrap-icons` | 1.13.2 |
| `ngx-markdown` | 21.3.0 |
| `marked` | 17.0.6 |
| `rxjs` | 7.8.x |
| `vitest` | 4.x (dev) |

### Installation et exécution

```bash
cd angular-front
npm install
npm run start        # ng serve → http://localhost:4200
```

La Gateway doit être démarrée avant d'utiliser l'application. L'origine `http://localhost:4200`
est la seule autorisée par la configuration CORS : utiliser exactement `localhost` (et non
`127.0.0.1`) dans le navigateur.

### Build et tests

```bash
cd angular-front
npm run build              # build de production dans dist/angular-front
npx ng test --watch=false  # tests unitaires Vitest
```

- Tests unitaires : 5 fichiers, 11 tests (services, intercepteur, composant racine).
- Des tests navigateur réels (Chrome headless) ont été exécutés contre la pile complète pour
  valider les tableaux, le spinner, les erreurs HTTP, le formulaire Signal Forms avec création
  réelle d'un compte, et le streaming progressif du chatbot avec rendu Markdown.

### Captures d'écran

| Accueil | Comptes |
| --- | --- |
| ![Accueil](angular-front/docs/screenshots/home.png) | ![Comptes](angular-front/docs/screenshots/accounts.png) |

| Clients | Ajout de compte |
| --- | --- |
| ![Clients](angular-front/docs/screenshots/customers.png) | ![Ajout de compte](angular-front/docs/screenshots/add-account.png) |

| Chatbot | Chatbot en streaming |
| --- | --- |
| ![Chatbot](angular-front/docs/screenshots/bot.png) | ![Chatbot streaming](angular-front/docs/screenshots/bot-streaming.png) |
