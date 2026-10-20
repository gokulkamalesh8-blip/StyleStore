# StyleStore — Fashion E-Commerce Application

StyleStore is a full-stack fashion e-commerce web application built to provide customers with a simple shopping experience. It combines a React frontend with a Java Spring Boot backend and a MySQL database.

## Features

- Browse fashion products and categories
- View product details and available variants
- Add products to the shopping cart
- Place orders through the checkout page
- Validate customer and delivery information
- Store customer orders and order items in MySQL
- REST API integration between frontend and backend

## Tech Stack

**Frontend**
- React
- JavaScript
- HTML5 and CSS3
- Vite

**Backend**
- Java 21
- Spring Boot
- Spring Data JPA / Hibernate
- REST APIs
- Maven

**Database**
- MySQL

**Development Tools**
- IntelliJ IDEA
- Git and GitHub
- Postman or IntelliJ HTTP Client for API testing

## Project Structure

```text
StyleStore/
├── frontend/          # React frontend
├── src/
│   ├── main/
│   │   ├── java/      # Spring Boot application
│   │   └── resources/ # Application configuration
│   └── test/          # Backend tests
├── pom.xml            # Maven configuration
├── mvnw
├── mvnw.cmd
└── README.md
```

## Prerequisites

Install the following before running the application:

- Java 21 or compatible configured JDK
- Node.js and npm
- MySQL Server
- IntelliJ IDEA or another suitable IDE

## Getting Started

### 1. Clone the repository

```bash
git clone https://github.com/gokulkamalesh8-blip/StyleStore.git
cd StyleStore
```

### 2. Configure MySQL

Create the database in MySQL:

```sql
CREATE DATABASE style_store_db;
```

### 3. Configure environment variables

The backend reads its database password from the `DB_PASSWORD` environment variable.

Set the appropriate database connection details in `src/main/resources/application.properties`. Configure your MySQL username, password environment variable, database URL, and port to match your local MySQL installation.

Do not commit real database passwords or other secrets to GitHub.

### 4. Run the Spring Boot backend

From the project root, run:

**Windows PowerShell:**

```powershell
.\mvnw.cmd spring-boot:run
```

The backend is expected to run on port `8080`, unless configured otherwise.

### 5. Run the React frontend

Open another terminal:

```powershell
cd frontend
npm install
npm run dev
```

Open the local URL printed by Vite, typically:

`http://localhost:5173`

## Testing

- Use the included `checkout-test.http` file to test the checkout API where applicable.
- Verify that orders and their items are saved in MySQL.
- Run backend tests with:

```powershell
.\mvnw.cmd test
```

## Security

- Keep database passwords in environment variables.
- Never commit `.env` files containing secrets.
- Keep generated build output and dependencies out of Git.

## Future Improvements

- User registration and authentication
- Payment gateway integration
- Order history and order tracking
- Product search, filtering, and sorting
- Admin dashboard for product and order management
- Automated frontend and backend tests
- Deployment to a cloud hosting platform

## Author

**Gokul N.**

B.Sc. Information Technology | 2026 Graduate

GitHub: [gokulkamalesh8-blip](https://github.com/gokulkamalesh8-blip)
