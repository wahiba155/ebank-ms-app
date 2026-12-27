# E-Bank — Frontend Angular

Frontend Angular 21 de l'application E-Bank Microservices, connecté aux microservices Spring Boot
via la Gateway (`http://localhost:9999`).

## Stack

- Angular 21.2 (standalone, signals, `@if` / `@for`, `inject()`)
- TypeScript 5.9
- Bootstrap 5.3.9 + Bootstrap Icons 1.13.2 (CSS importés dans `src/styles.css`, JS Bootstrap
  déclaré dans `angular.json`)
- RxJS 7, Angular Router, Angular HttpClient
- ngx-markdown 21.3.0 + marked 17.0.6
- Angular Signal Forms (`@angular/forms/signals`)
- Vitest pour les tests unitaires

## Prérequis

- Node.js compatible Angular 21 et npm
- Backend démarré dans l'ordre : `discovery-service` (8761), `customer-service` (8056),
  `ebank-service` (8057), `gateway-service` (9999), `ebank-bot` (8058)

## Installation et démarrage

```bash
npm install
npm run start
```

L'application est servie sur **http://localhost:4200**. Cette origine est la seule autorisée par
la configuration CORS de la Gateway : ouvrir l'application via `http://localhost:4200` (pas
`127.0.0.1`).

## Configuration des API

Les URLs sont centralisées dans `src/app/config/api.config.ts` :

| Constante | Valeur |
| --- | --- |
| `gatewayUrl` | `http://localhost:9999` |
| `ebankServicePath` | `/EBANK-SERVICE` |
| `customerServicePath` | `/CUSTOMER-SERVICE` |
| `botServicePath` | `/EBANKBOT-SERVICE` |

Les noms de services doivent rester en majuscules : ils correspondent aux `serviceId` enregistrés
dans Eureka et utilisés par le routage dynamique de la Gateway.

### Endpoints consommés

| Usage | Requête |
| --- | --- |
| Liste des comptes | `GET /EBANK-SERVICE/accounts` |
| Création d'un compte | `POST /EBANK-SERVICE/accounts` (`{ balance, type, customerId }`) |
| Liste des clients | `GET /CUSTOMER-SERVICE/customers` |
| Chatbot (classique) | `GET /EBANKBOT-SERVICE/chat?query=...` (`responseType: 'text'`) |
| Chatbot (streaming) | `GET /EBANKBOT-SERVICE/chat/stream?query=...` (`responseType: 'text'`) |

## Fonctionnalités

### Routes

| Route | Composant | Description |
| --- | --- | --- |
| `/` | `Home` | Page d'accueil selon le rôle |
| `/accounts` | `Accounts` | Tableau des comptes bancaires |
| `/add-account` | `AddAccount` | Formulaire Signal Forms de création de compte |
| `/customers` | `Customers` | Tableau des clients |
| `/bot` | `Bot` | Chatbot avec rendu Markdown et streaming |
| `/credit-dashboard` | `CreditDashboard` | Tableau de bord des crédits |
| `/credit` | `CreditForm` | Formulaire de demande de crédit |
| `/my-credits` | `MyCredits` | Demandes et notifications du client |
| `/telegram` | `TelegramLink` | Association du compte Telegram |

L'accès est protégé par `roleGuard` : les pages `/credit`, `/my-credits` et `/telegram` demandent le
rôle `CLIENT`, les autres pages (sauf l'accueil) le rôle `CONSEILLER`. La connexion est configurée
dans `config/keycloak.config.ts`.

Toute route inconnue redirige vers `/`.

### Comptes et clients

- `AccountService.getAccounts()` et `CustomerService.getCustomers()` retournent un
  `Observable<RequestState<T>>` construit avec `map`, `catchError` et `of`.
- Le template consomme l'observable avec `async` et affiche :
  - un tableau Bootstrap en cas de `SUCCESS` ;
  - un message d'erreur explicite (`alert-danger text-danger`) en cas de `ERROR` ;
  - un état de chargement tant que la réponse n'est pas arrivée.
- `getHttpErrorMessage()` (dans `services/http-error.util.ts`) gère les erreurs réseau
  (`status 0`), les corps texte ou JSON et un fallback sur `statusText`.
- Après un POST réussi, le formulaire redirige vers `/accounts?created=true` ; la page affiche une
  alerte de succès et recharge les comptes depuis le backend.

### LoadingService et intercepteur

- `LoadingService` expose un `signal(false)` et les méthodes `isLoading()` / `setLoading(value)`.
- `loadingInterceptor` active le chargement avant la requête et le désactive dans `finalize()`.
- L'intercepteur est enregistré dans `app.config.ts` via
  `provideHttpClient(withInterceptors([loadingInterceptor]))`.
- Le spinner global est affiché dans `app.html` sur toutes les pages, y compris pendant le
  streaming du chatbot.

### Signal Forms

`AddAccount` utilise `form(model, schema, { submission: { action } })` avec :
- `required` et `min(1000)` sur `balance` ;
- `required` et `minLength(4)` sur `type` ;
- `required` et `min(1)` sur `customerId`.

Les directives `[formRoot]` et `[formField]` relient le template au formulaire ; les erreurs sont
affichées sous chaque champ dès qu'il est touché.

### Chatbot et streaming

- `askAgent()` (endpoint classique `/chat`) est conservée.
- `askAgentStream()` appelle `/chat/stream` avec :
  - `observe: 'events'`
  - `reportProgress: true`
  - `responseType: 'text'`
- Les événements sont traités via `map` :
  - `HttpEventType.Sent` : accusé d'envoi ;
  - `HttpEventType.DownloadProgress` : récupération de `partialText` (texte cumulatif reçu) et mise à
    jour progressive du message assistant ;
  - `HttpEventType.Response` : réponse finale (`event.body`).
- Les réponses sont rendues en Markdown par `<markdown [data]="...">` (tableaux, listes, code).

## Structure du projet

```text
src/app/
├── components/
│   ├── accounts/
│   ├── add-account/
│   ├── bot/
│   ├── customers/
│   └── home/
├── config/api.config.ts
├── interceptors/loading.interceptor.ts
├── models/account.model.ts, customer.model.ts, request-state.model.ts
├── services/account.service.ts, customer.service.ts, loading.service.ts, http-error.util.ts
├── app.config.ts
├── app.routes.ts
├── app.ts, app.html, app.css
└── app.spec.ts
```

## Tests

```bash
npx ng test --watch=false
```

Tests unitaires (Vitest) : `app.spec.ts`, `loading.service.spec.ts`, `account.service.spec.ts`,
`customer.service.spec.ts`, `loading.interceptor.spec.ts`.

## Build

```bash
npm run build
```

Le build de production est généré dans `dist/angular-front`. Les budgets de `angular.json` sont
fixés à 1 MB (warning) et 2 MB (erreur) pour tenir compte de Bootstrap et ngx-markdown dans le
bundle initial.

## Captures

Les captures de l'application sont dans le [README principal](../README.md#partie-03--frontend-angular)
et dans le dossier [`docs/screenshots`](../docs/screenshots).
