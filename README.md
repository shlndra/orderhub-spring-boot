# OrderHub

Order and inventory REST API for a small e-commerce store, built with **Java 21, Spring Boot, Spring Data JPA (Hibernate) and MySQL**.

The main problem it solves: when several people order the last units at the same time, stock must never go below zero.

## How it works

- **Placing an order** locks the product rows, checks the stock, reserves it and saves the order in one transaction. If any line fails, everything rolls back.
- **Cancelling** returns the units to stock. The order row is locked first, so two cancel requests cannot return them twice.
- **Order status** follows fixed steps: `PLACED -> SHIPPED -> DELIVERED`, or `PLACED -> CANCELLED`.
- **Prices** are copied to the order line, so later price changes do not alter old orders.
- **Errors** return a JSON problem response with status 400, 404 or 409.

## Run it

With Docker (starts MySQL too):

```bash
docker compose up --build
```

Without Docker, start MySQL yourself, set `DB_URL`, `DB_USER` and `DB_PASSWORD`, then:

```bash
mvn spring-boot:run
```

## Test it

```bash
mvn verify
```

Tests use an in-memory H2 database, so MySQL is not needed. They include one where 12 parallel buyers try to buy 5 units.

## API

| Method | Path | What it does |
| --- | --- | --- |
| `POST` | `/api/products` | Create a product |
| `GET` | `/api/products?page=0&size=20` | List products |
| `GET` | `/api/products/{id}` | Get a product |
| `POST` | `/api/products/{id}/restock` | Add stock |
| `POST` | `/api/orders` | Place an order |
| `GET` | `/api/orders?status=PLACED` | List orders |
| `GET` | `/api/orders/{id}` | Get an order with its items |
| `PATCH` | `/api/orders/{id}/status` | Ship, deliver or cancel |

```bash
curl -X POST localhost:8080/api/products -H 'Content-Type: application/json' \
  -d '{"sku":"SHIRT-1","name":"Shirt","price":499.00,"stock":5}'

curl -X POST localhost:8080/api/orders -H 'Content-Type: application/json' \
  -d '{"customerEmail":"buyer@example.com","items":[{"productId":1,"quantity":2}]}'
```

## Not included

There is no login or payment step, so do not expose it publicly as it is. Hibernate manages the tables; a production version would use Flyway migrations.
