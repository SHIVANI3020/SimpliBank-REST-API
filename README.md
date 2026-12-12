# SimpliBank REST API

REST API version of **SimpliBank**, a banking application built with **Spring Boot, Spring Data JPA and MySQL**.

This is the second version of my original console project, [SimpliBank-AI-Assistant](https://github.com/SHIVANI3020/SimpliBank-AI-Assistant) (plain Java, JDBC and a DAO layer). In v2 I rebuilt the backend as a layered REST API, and it reads and writes the same MySQL database as v1.

## Tech stack

- Java 21, Spring Boot 4.1.2, Maven
- Spring Web (REST controllers), Spring Data JPA (Hibernate), MySQL
- JUnit 5 and Mockito for unit tests
- Postman for API testing

## What it does

- Create an account (the PIN is stored only as a SHA-256 hash)
- Check balance and view transaction history (newest first)
- Deposit money
- Withdraw money and transfer between accounts (both need the account PIN)
- Every balance change and its transaction record are saved together using `@Transactional`, so a failed step undoes the whole operation
- Clear JSON errors with proper status codes (400, 401, 404)

## Architecture

```
Controller  ->  Service  ->  Repository  ->  MySQL
(HTTP, JSON)    (rules)      (Spring Data JPA)
```

```
src/main/java/com/simplibank/restapi
    controller/   AccountController
    service/      AccountService (business rules, transactions)
    repository/   AccountRepository, TransactionRepository
    entity/       Account, Transaction
    exception/    custom exceptions + GlobalExceptionHandler
    util/         PinHasher
```

## API endpoints

| Method | Endpoint | Body | Success | Errors |
|---|---|---|---|---|
| POST | `/accounts` | `{"accountHolder","pin","initialDeposit"}` | 201 | 400 |
| GET | `/accounts/{accountNumber}/balance` | none | 200 | 404 |
| GET | `/accounts/{accountNumber}/transactions` | none | 200 | 404 |
| POST | `/accounts/{accountNumber}/deposit` | `{"amount"}` | 200 | 400, 404 |
| POST | `/accounts/{accountNumber}/withdraw` | `{"amount","pin"}` | 200 | 400, 401, 404 |
| POST | `/accounts/transfer` | `{"fromAccount","toAccount","amount","pin"}` | 200 | 400, 401, 404 |

Example error response:

```json
{"error": "Invalid PIN."}
```

## Screenshots (Postman)

Create account (201):

![Create account](docs/create-account.png)

Withdraw with a wrong PIN (401):

![Wrong PIN](docs/withdraw-wrong-pin.png)

Transfer (200):

![Transfer](docs/transfer.png)

Transaction history (200):

![Transaction history](docs/transaction-history.png)

A ready-made Postman collection is in [`postman/`](postman/). Import it and send the requests.

## How to run

**Requirements:** Java 21 or higher, MySQL 8, Git. Maven is not needed, because the project includes the Maven wrapper.

1. Create the database and tables using the `schema.sql` file from the [v1 repository](https://github.com/SHIVANI3020/SimpliBank-AI-Assistant).
2. Create a limited MySQL user for the app (replace the password):

   ```sql
   CREATE USER 'simplibank_app'@'localhost' IDENTIFIED BY 'your_password';
   GRANT SELECT, INSERT, UPDATE, DELETE ON simplibank.* TO 'simplibank_app'@'localhost';
   ```

3. Set the password as an environment variable, so it never goes into the code, and start the app (PowerShell):

   ```powershell
   $env:DB_PASSWORD="your_password"
   .\mvnw.cmd spring-boot:run
   ```

4. The API runs on `http://localhost:8080`.

## Tests

The unit tests use Mockito, so they never touch the real database.

```powershell
.\mvnw.cmd test "-Dtest=AccountServiceTest,PinHasherTest"
```

11 tests cover deposit, withdraw, wrong PIN, insufficient funds, transfer rules, PIN length and PIN hashing.

## Known limitations and next steps

- PINs use plain SHA-256 so that they stay compatible with v1. A production system should use a salted, slow hash such as BCrypt through Spring Security.
- Balance, history and deposit endpoints are open. Only withdraw and transfer check the PIN. Proper login with tokens (Spring Security) is a next step.
- Planned: a natural-language `/ask` endpoint with Spring AI, bringing the Gemini feature of v1 into the API.
- Planned: integration tests with a test database.
