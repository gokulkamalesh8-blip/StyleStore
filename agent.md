# StyleStore Project Explanation

## Project Overview

StyleStore is a full-stack luxury fashion e-commerce application. It is a modular monolith with a Spring Boot REST API and a React single-page application. The backend owns authentication, authorization, catalog, cart, checkout, payments, orders, seller operations, customer account data, reviews, returns, analytics, backups, and audit logging. The frontend provides the storefront, account flows, checkout, dashboards, and policy pages.

The project is designed to run either:

- With Docker Compose, using Nginx, Spring Boot, MySQL, and Redis.
- Locally, with the React Vite development server and the Spring Boot application.
- In split deployments, with the frontend hosted separately and `VITE_API_URL` pointing to the backend.

## Technology Stack

### Backend

- Java 21
- Spring Boot 3.3.5
- Spring MVC REST controllers
- Spring Security with JWT cookies and optional Auth0 resource-server support
- Spring Data JPA / Hibernate
- MySQL
- Flyway database migrations
- Redis caching in production/Docker; simple in-memory cache in local development
- Razorpay checkout and webhook verification
- OpenPDF invoice generation
- SMTP email support
- Cloudinary image upload support
- Springdoc OpenAPI / Swagger
- Sentry error tracking
- Actuator health and metrics
- JaCoCo, JUnit 5, Mockito, Testcontainers, and Spotless

### Frontend

- React 19
- React Router
- TanStack Query
- Auth0 React SDK
- Vite
- Tailwind CSS 4
- Framer Motion
- Lucide icons
- Vitest and React Testing Library
- Playwright and axe-core
- ESLint and Prettier
- Sentry React

## Repository Layout

```text
stylestore/
├── src/main/java/com/example/stylestore/
│   ├── controller/       REST endpoints
│   ├── service/          Business logic and transactions
│   ├── repository/       Spring Data JPA repositories
│   ├── entity/           Persistence entities
│   ├── dto/              API request/response models
│   ├── mapper/           Entity-to-DTO mapping
│   ├── security/         JWT filter, user details, and security rules
│   ├── config/           Cache, startup data, and Swagger configuration
│   └── exception/        Global API error handling
├── src/main/resources/
│   ├── application.properties
│   ├── application-prod.properties
│   ├── logback-spring.xml
│   └── db/migration/     Flyway SQL migrations
├── src/test/java/        Backend unit and integration tests
├── frontend/src/
│   ├── App.jsx            Main storefront and route-level UI orchestration
│   ├── main.jsx           React providers and application bootstrap
│   ├── components/        Storefront, dashboard, modal, and policy components
│   ├── context/           Auth, cart, and wishlist providers
│   ├── lib/               API client and shared browser utilities
│   └── __tests__/         Vitest component and utility tests
├── frontend/public/       Static public assets
├── docs/                  Screenshots, demo, OpenAPI, and Postman assets
├── docker-compose.yml     Local full-stack environment
├── render.yaml            Backend deployment configuration
├── pom.xml                Backend Maven configuration
└── frontend/package.json  Frontend scripts and dependencies
```

## Architecture

The backend follows a controller → service → repository pattern:

1. Controllers validate HTTP input and expose REST endpoints.
2. Services contain domain rules, transactions, and integrations.
3. Repositories execute database operations through Spring Data JPA.
4. Entities map to MySQL tables.
5. DTOs define stable API shapes and prevent exposing persistence entities directly.
6. `GlobalExceptionHandler` converts domain/API errors into consistent HTTP responses.

The frontend is organized around a single `App` shell and shared React contexts:

- `AuthContext` manages the current user and role.
- `CartContext` manages cart state and guest-to-user merging.
- `WishlistContext` manages wishlist IDs and synchronization.
- `App.jsx` coordinates catalog loading, navigation, drawers, modals, and dashboards.
- `api.js` sends requests with `credentials: 'include'` and connects to the backend.

Heavy UI surfaces are loaded with `React.lazy` to keep the initial storefront bundle smaller.

## Main Backend Domains

### Authentication and Security

- Registration, login, logout, email verification, forgot-password, and reset-password flows.
- JWTs are stored in an HttpOnly cookie rather than browser local storage.
- `JwtAuthenticationFilter` reads the cookie and populates the Spring Security context.
- Passwords are hashed with BCrypt.
- Security rules distinguish public, authenticated, seller, and administrator endpoints.
- Login rate limiting protects authentication attempts.
- CORS is configured from `CORS_ALLOWED_ORIGINS`.
- Production enables secure cookies and forwarded-header handling.

### Catalog

- Categories, products, product variants, images, related products, and search.
- Product search supports filters and suggestions.
- Catalog/category reads can use cached responses.
- Stock-alert subscriptions allow users to register interest in unavailable products.

### Cart and Wishlist

- Authenticated cart CRUD and guest cart merge.
- Wishlist IDs, item toggling, and guest-to-user merge.
- Cart and wishlist state are mirrored in frontend contexts.

### Checkout, Orders, and Payments

- Guest and authenticated checkout.
- Server-side coupon validation and order total calculation.
- Transactional checkout and optimistic locking on product variants.
- COD and Razorpay payment initiation/verification.
- Razorpay webhook verification.
- Six-stage shipment tracking.
- GST invoice generation as PDF.
- Order status updates, tracking updates, invoice download, and order history.

### Customer Account

- Profile management and password changes.
- Saved addresses and default-address selection.
- Customer order history and order details.
- Returns, cancellation, reviews, and account deletion.

### Seller Studio

- Seller registration/profile.
- Seller product creation and updates.
- Seller analytics.
- Seller orders and returns.

### Administration

- Product and catalog administration.
- Analytics and dashboard summaries.
- Payment/refund/COD collection management.
- Return request management.
- Security audit logs, backup creation/listing, and security overview.

## Database

MySQL is the primary database. Flyway migrations live in `src/main/resources/db/migration` and are applied at startup. Hibernate uses `ddl-auto=validate`, so the Java entity model must remain compatible with the migrated schema.

Important entity groups include:

- Users, addresses, sellers, and role-related account data.
- Categories, products, variants, images, and stock-alert subscriptions.
- Carts and cart items.
- Wishlists.
- Orders and order items.
- Payments and payment events.
- Coupons.
- Reviews.
- Return requests.
- Audit logs.
- Email verification/reset tokens.

The migrations establish the baseline schema and later add variant versioning, performance indexes, coupons/stock alerts, and product images. When changing a table, update the entity, repository/service logic, migration, and relevant tests together.

## Frontend Behavior

The main page is a storefront with:

- Landing hero and brand sections.
- Category and text search.
- Faceted product browser.
- Product detail modal with gallery and size guide.
- Cart and wishlist drawers.
- Guest/authenticated checkout.
- Payment modal.
- Order success and tracking modals.
- Customer dashboard.
- Seller dashboard.
- Admin dashboard at `/admin`.
- Terms, privacy, shipping/returns, contact, FAQ, and 404 pages.

The frontend uses `api()` from `frontend/src/lib/api.js` for backend requests. The API base is:

- `VITE_API_URL` when explicitly configured.
- `http://localhost:8080` in Vite development mode.
- The same origin in production builds.

Authentication cookies are sent by default through `credentials: 'include'`.

## Configuration and Environment Variables

Backend configuration is primarily in `application.properties` and `application-prod.properties`. Common variables include:

- `DB_USERNAME`, `DB_PASSWORD`, `DB_HOST`, `DB_PORT`, `DB_NAME`
- `JWT_SECRET`, `JWT_EXPIRATION_MS`
- `CORS_ALLOWED_ORIGINS`
- `CACHE_TYPE`, `REDIS_HOST`, `REDIS_PORT`
- `RAZORPAY_KEY_ID`, `RAZORPAY_KEY_SECRET`, `RAZORPAY_WEBHOOK_SECRET`
- `MAIL_ENABLED`, `MAIL_HOST`, `MAIL_PORT`, `MAIL_USERNAME`, `MAIL_PASSWORD`
- `CLOUDINARY_CLOUD_NAME`, `CLOUDINARY_API_KEY`, `CLOUDINARY_API_SECRET`
- `SENTRY_DSN`
- `BACKUP_DIR`, `BACKUP_CRON`, `BACKUP_RETAIN_DAYS`
- `AUTH0_DOMAIN`, `AUTH0_AUDIENCE`
- `SPRING_PROFILES_ACTIVE`

Frontend variables include:

- `VITE_API_URL`
- `VITE_AUTH0_DOMAIN`
- `VITE_AUTH0_CLIENT_ID`
- `VITE_AUTH0_AUDIENCE`
- `VITE_SENTRY_DSN`

Never commit real credentials. Use `.env.example` and `frontend/.env.example` as templates.

## Local Setup and Commands

### Full stack with Docker

```powershell
Copy-Item .env.example .env
docker compose up --build -d
```

The storefront is served by Nginx on port 80 and the API is available on port 8080.

### Backend

```powershell
.\mvnw.cmd spring-boot:run
.\mvnw.cmd test
.\mvnw.cmd spotless:check
.\mvnw.cmd spotless:apply
```

The backend expects MySQL on the local datasource configured in `application.properties`. The local profile uses a simple cache unless Redis is explicitly enabled.

### Frontend

```powershell
cd frontend
npm install
npm run dev
npm run build
npm run lint
npm run format:check
npm run test
npm run test:e2e
```

The Vite development server normally runs on port 5173.

## Testing

Backend tests cover authentication, cart, coupons, order processing, tracking, invoice PDF generation, file validation, product service behavior, database backups, and integration flows. Testcontainers-based MySQL tests run when Docker is available.

Frontend tests cover components, API helpers, media utilities, keyboard/focus behavior, cart behavior, authentication modal behavior, policy pages, and product details.

For changes:

- Run the smallest relevant backend test or frontend test first.
- Run formatting/linting for touched layers.
- Run the full Maven test suite and frontend test/build when behavior crosses layers.
- Keep test fixtures and environment configuration deterministic.

## Development Conventions

- Preserve the controller → service → repository separation.
- Put validation and domain rules in DTOs/services rather than controllers.
- Use `@Transactional` for multi-table state changes.
- Keep database schema changes in Flyway migrations.
- Avoid exposing entities directly in API responses; use DTOs.
- Use existing repository/service naming patterns.
- Keep security rules explicit and preserve public/authenticated/admin boundaries.
- Do not store JWTs in `localStorage`.
- Keep frontend API calls through `frontend/src/lib/api.js`.
- Use existing React contexts for shared auth/cart/wishlist state.
- Use `React.lazy` for heavy modal/dashboard components.
- Keep API and UI behavior accessible, responsive, and keyboard navigable.
- Do not add real secrets to source files or documentation.

## Common Change Points

- New REST endpoint: controller + DTO/service/repository changes + security rule + tests.
- New database column/table: entity + migration + repository/service + tests.
- New frontend feature: component/context/API helper + route/modal integration + tests.
- New product/order rule: service logic + backend tests + frontend display/checkouts as needed.
- Deployment change: `docker-compose.yml`, `render.yaml`, Nginx config, and environment examples.
- Auth/security change: `SecurityConfig`, JWT filter/provider, frontend auth context, and security tests.

## Important Caveats

- The local datasource uses a MySQL port and database configured in `application.properties`; verify it matches the active local MySQL instance.
- Flyway has baseline settings and `ddl-auto=validate`, so schema drift may fail startup.
- Redis is optional in local development but enabled by the production profile/Docker configuration.
- Some integrations are no-op or fallback-based when credentials are absent, including mail, Cloudinary, Razorpay, Sentry, and Auth0.
- The frontend contains both local JWT-cookie authentication and Auth0 provider integration; changes must preserve the intended authentication flow.
- `frontend/dist`, `target`, `node_modules`, and generated reports are build artifacts and should not be treated as source.
