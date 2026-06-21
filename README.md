# Food Delivery Platform

A full-stack food delivery application built with Spring Boot 3 microservices and Angular 17.

## Architecture

```
                        ┌─────────────────┐
                        │   Angular 17    │
                        │    Frontend     │
                        └────────┬────────┘
                                 │
                        ┌────────▼────────┐
                        │   API Gateway   │  ← JWT Auth Filter
                        │  (Spring Cloud) │
                        └────────┬────────┘
                                 │
              ┌──────────────────┼──────────────────┐
              │                  │                  │
    ┌─────────▼──────┐  ┌────────▼───────┐  ┌──────▼─────────┐
    │  User Service  │  │  Restaurant    │  │  Order Service  │
    │  (Auth/JWT)    │  │  Service       │  │  (Kafka+WS)     │
    └────────────────┘  └────────────────┘  └──────┬─────────┘
                                                   │ Kafka
                                          ┌────────▼─────────┐
                                          │  Payment Service  │
                                          └────────┬─────────┘
                                                   │ Kafka
                                          ┌────────▼─────────┐
                                          │ Notification Svc  │
                                          └──────────────────┘
```

## Tech Stack

**Backend**
- Java 17 + Spring Boot 3
- Spring Cloud Gateway, Eureka, OpenFeign, Sleuth
- Apache Kafka (event-driven order/payment saga)
- WebSocket STOMP/SockJS (real-time order tracking)
- Keycloak (OAuth2/OIDC + JWT)
- PostgreSQL + Spring Data JPA
- Zipkin (distributed tracing)
- Docker + Docker Compose

**Frontend**
- Angular 17 (standalone components)
- TypeScript, SCSS
- WebSocket client for live order status

## Microservices

| Service | Port | Description |
|---|---|---|
| api-gateway | 8080 | Entry point, JWT auth, route forwarding |
| discovery-service | 8761 | Eureka service registry |
| user-service | 8081 | Register, login, Keycloak integration |
| restaurant-service | 8082 | Restaurant CRUD, menus, reviews |
| order-service | 8083 | Order lifecycle, Kafka producer, WebSocket |
| payment-service | 8084 | Payment processing, Kafka consumer/producer |
| notification-service | 8085 | Kafka consumer, sends notifications |

## Key Features

- Customer: browse restaurants, search, view menus, cart, checkout, real-time order tracking, order history, favorites, reviews
- Owner: manage restaurant, manage menu items, update order status
- Payment Saga: PENDING → PAYMENT_PROCESSING → CONFIRMED/PAYMENT_FAILED → CANCELLED
- WebSocket: live order status pushed to customer after each state change

## Running Locally

```bash
# Start infrastructure (PostgreSQL, Kafka, Keycloak, Zipkin)
docker compose -f docker-compose.infra.yml up -d

# Start all services
docker compose up -d

# Frontend
cd frontend
npm install
npm start
```

Open http://localhost:4200
