# StyleStore — Luxury Fashion E-Commerce Platform

![Backend Tests](https://img.shields.io/badge/Backend%20Tests-50%20passing%20(2%20Docker%20IT)-brightgreen?style=flat-square&logo=junit5)
![Frontend Tests](https://img.shields.io/badge/Vitest%20%2B%20RTL-38%20passing-brightgreen?style=flat-square&logo=vitest)
![Playwright E2E](https://img.shields.io/badge/Playwright%20%2B%20axe-5%2F5%20passing-brightgreen?style=flat-square&logo=playwright)
![Lighthouse](https://img.shields.io/badge/Lighthouse-Perf%2097%20%7C%20A11y%2096%20%7C%20BP%2096%20%7C%20SEO%2091-success?style=flat-square&logo=lighthouse)
![JaCoCo Coverage](https://img.shields.io/badge/JaCoCo%20Bundle-149%20classes-blue?style=flat-square&logo=java)
![Code Quality](https://img.shields.io/badge/Quality-Spotless%20%7C%20ESLint%20%7C%20Prettier-blueviolet?style=flat-square)

StyleStore is a full-stack luxury fashion e-commerce platform built with **Java 21, Spring Boot 3.3, MySQL, Redis, Flyway, React 19, Vite, and Tailwind CSS**. It supports faceted catalog search, guest & authenticated checkout, server-validated coupons, Razorpay + COD payments with webhook verification, GST PDF tax invoices, 6-stage shipment tracking, multi-vendor seller studio, and DPDP Act compliance.

> **Live Demo & API Explorer**
> - **Storefront (Docker / Local):** `http://localhost` (or deploy to Vercel via [`vercel.json`](vercel.json))
> - **API & Swagger UI:** `http://localhost:8080/swagger-ui/index.html` (deploy to Render via [`render.yaml`](render.yaml))
> - **Demo Video Walkthrough (1280×720 WebM):** [`docs/demo/stylestore-demo.webm`](docs/demo/stylestore-demo.webm)

---

## 3-Command Quick Start (Docker Compose)

```bash
git clone https://github.com/gokulkamalesh8-blip/StyleStore.git && cd StyleStore
cp .env.example .env
docker compose up --build -d
```

- **Storefront (Nginx + React SPA):** `http://localhost`
- **Backend Health Probe (Actuator):** `http://localhost:8080/actuator/health`
- **Demo Accounts:** Customer `customer@stylestore.com` / `Customer@123` · Admin `admin@stylestore.com` / `Admin@123` (`/admin` route)

---

## Screenshots

| Landing Hero | Curated Catalog & Filters |
|---|---|
| ![Hero](docs/screenshots/01-hero.png) | ![Catalog](docs/screenshots/02-catalog.png) |

| Product Details, Gallery & PIN Estimate | Checkout, Coupons & Guest Flow |
|---|---|
| ![Product Modal](docs/screenshots/03-product-modal.png) | ![Checkout Coupon](docs/screenshots/04-checkout-coupon.png) |

---

## System Architecture

```mermaid
flowchart LR
    U[Browser / Mobile SPA] -->|"HTTPS + HttpOnly JWT Cookie"| NX[Nginx / Vercel Edge]
    NX -->|"Static Code-Split Bundle"| FE[React 19 + Router + TanStack Query]
    NX -->|"/api/* & /actuator/*"| API[Spring Boot 3.3 REST API]

    subgraph Backend Services
        API --> SEC[Spring Security + Rate Limiter + RBAC]
        API --> CAT[Product & Category Services]
        API --> ORD[Transactional Checkout + @Version Lock]
        API --> PDF[OpenPDF GST Invoice & SMTP Emails]
        API --> BKP[Scheduled GZIP DB Backups]
    end

    CAT -->|"@Cacheable 10m TTL"| RD[(Redis 7 Cache)]
    ORD --> DB[(MySQL + Flyway Migrations)]
    API --> CLD[Cloudinary CDN]
    API --> RZP[Razorpay Checkout + Webhooks]
    API --> SNT[Sentry + JSON Logs]
```

---

## Database Entity-Relationship Diagram

```mermaid
erDiagram
    users ||--o{ addresses : saves
    users ||--o| carts : owns
    users ||--o{ wishlists : saves
    users ||--o{ customer_orders : places
    users ||--o{ reviews : writes
    users ||--o| sellers : operates

    categories ||--o{ products : categorizes
    sellers ||--o{ products : lists
    products ||--o{ product_variants : has
    products ||--o{ stock_alert_subscriptions : notifies

    carts ||--o{ cart_items : contains
    products ||--o{ cart_items : referenced_by

    customer_orders ||--o{ order_items : contains
    customer_orders ||--o{ payments : settled_by
    customer_orders ||--o{ return_requests : triggers
    coupons ||--o{ customer_orders : discounts
```

---

## Design Decisions & Trade-Offs

| Decision | Choice Made | Trade-Off & Rationale |
|---|---|---|
| **JWT Storage** | `HttpOnly; SameSite=Lax` Cookie (`Secure` in `prod`) | Prevents XSS token exfiltration unlike `localStorage`; requires `credentials: 'include'` and explicit `CORS_ALLOWED_ORIGINS`. |
| **Architecture Style** | Modular Monolith (`Controller → Service → Repository`) | Avoids distributed-transaction complexity while keeping clear domain boundaries, `@Transactional` atomic checkout, and `@Version` optimistic locking on `product_variants`. |
| **Frontend Rendering** | React 19 + Vite SPA (`React.lazy` code-splitting) | Fast client UX and simple Nginx/Vercel hosting (Lighthouse Perf **97**, SEO **91**); if dynamic per-product SSR SEO is later required, migrating to Next.js App Router is straightforward. |
| **Schema Management** | Flyway (`V1`–`V4`) + `ddl-auto=validate` | Eliminates schema drift in production; MySQL 5.5 dev compatibility requires stored-procedure guards instead of `ADD COLUMN IF NOT EXISTS`. |
| **Caching Strategy** | Redis (`prod`/Docker) + `simple` cache (`dev`) | Cuts repeat catalog/category DB reads with 10-minute TTL and `@CacheEvict` on mutations, while allowing zero-dependency local startup without Redis. |
| **Media Hosting** | Cloudinary Signed Upload + Local SVG Fallback | Prevents broken external hotlinks and enables automatic `f_webp,q_auto` responsive `srcSet` transforms when Cloudinary credentials are configured. |

---

## Environment Variables Reference

| Variable | Default | Required (Prod) | Description |
|---|---|---|---|
| `SPRING_PROFILES_ACTIVE` | `default` | Yes (`prod`) | Enables HTTPS cookies, JSON logs, SSL DB, and Redis cache |
| `DB_HOST` / `DB_PORT` / `DB_NAME` | `localhost` / `3306` / `style_store_db` | Yes | MySQL connection target |
| `DB_USERNAME` / `DB_PASSWORD` | `root` / *(empty)* | Yes | Database credentials |
| `JWT_SECRET` | *(dev fallback)* | Yes | 256-bit+ HMAC secret for signing JWTs |
| `CORS_ALLOWED_ORIGINS` | `http://localhost:5173,...` | Yes | Comma-separated allowed frontend origins |
| `CACHE_TYPE` / `REDIS_HOST` | `simple` / `localhost` | Recommended | Set `redis` in production/Docker |
| `CLOUDINARY_CLOUD_NAME`, `CLOUDINARY_API_KEY`, `CLOUDINARY_API_SECRET` | *(empty)* | Recommended | Enables CDN uploads + WebP `srcSet`; falls back locally |
| `RAZORPAY_KEY_ID`, `RAZORPAY_KEY_SECRET`, `RAZORPAY_WEBHOOK_SECRET` | *(empty)* | For online pay | Razorpay checkout & HMAC webhook verification |
| `MAIL_ENABLED`, `MAIL_HOST`, `MAIL_USERNAME`, `MAIL_PASSWORD` | `false` / `smtp.gmail.com` | Optional | Real SMTP/SendGrid order & reset emails |
| `SENTRY_DSN` / `VITE_SENTRY_DSN` | *(empty)* | Recommended | Backend & frontend error monitoring |
| `BACKUP_DIR` / `BACKUP_CRON` / `BACKUP_RETAIN_DAYS` | `backups` / `0 0 2 * * *` / `14` | Optional | Scheduled GZIP MySQL backups & retention |
| `VITE_API_URL` | *(empty in Docker, `:8080` in dev)* | For split deploy | Backend origin when frontend is on Vercel/Netlify |

---

## OpenAPI & Postman Collection

- **OpenAPI 3.0 Spec (73 endpoints):** [`docs/openapi.json`](docs/openapi.json)
- **Postman Collection v2.1 (20 folders):** [`docs/StyleStore.postman_collection.json`](docs/StyleStore.postman_collection.json)
- **Postman Environment:** [`docs/StyleStore.postman_environment.json`](docs/StyleStore.postman_environment.json)
- **Interactive Swagger UI:** `http://localhost:8080/swagger-ui/index.html`

Import both `StyleStore.postman_collection.json` and `StyleStore.postman_environment.json` into Postman to test Auth, Catalog, Cart, Coupons, PIN Delivery Estimates, Checkout, GST Invoice PDFs, Tracking, Seller Studio, and Admin endpoints.

---

## Testing, Code Quality & CI/CD

### Backend (JUnit 5, Mockito, Testcontainers, JaCoCo, Spotless)
```powershell
.\mvnw.cmd spotless:check test
```
- **50 tests** (unit tests + real MySQL MockMvc integration tests; `TestcontainersProductIT` runs automatically when Docker is active).
- **JaCoCo report:** `target/site/jacoco/index.html` · **Spotless formatting:** `.\mvnw.cmd spotless:apply`

### Frontend (Vitest, React Testing Library, Playwright, axe-core, ESLint, Prettier)
```powershell
cd frontend
npm run format:check
npm run lint
npm run test:coverage
npm run test:e2e
```
- **Lighthouse (`vite preview`):** Performance **97** · Accessibility **96** · Best Practices **96** · SEO **91**
- **CI/CD:** [`.github/workflows/ci-cd.yml`](.github/workflows/ci-cd.yml) runs Spotless, Maven + Testcontainers, JaCoCo, Prettier, ESLint, Vitest, Vite build, Docker image build, and Vercel/Render deployments.

---

## Author

**Gokul N.** — B.Sc. Information Technology · GitHub: [gokulkamalesh8-blip](https://github.com/gokulkamalesh8-blip)
