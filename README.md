# Eshop Backend

E-commerce REST API (Spring Boot) with JWT authentication, product catalog, cart, orders, and administration endpoints.

## Diagrams

- Database Diagram  
  ![DB Diagram](./docs/diagrams/DataBase-diagram.png)

- Entity Diagram  
  ![Entities Diagram](./docs/diagrams/entities-diagram.png)

## Technologies

- Java 17, Spring Boot 3
- Spring Security (JWT), Validation
- Spring Data JPA (Hibernate), PostgreSQL (dev), H2 (tests)
- Maven
- Docker + Docker Compose
- JUnit + Mockito (unit/service tests)

## Project Structure

```
src/
  main/
    java/com/example/eshop/
      config/         # Security, Swagger, CORS, file props
      controller/     # REST controllers
      dto/            # API request/response models
      entity/         # JPA entities
      exception/      # Custom exceptions + global handler
      mapper/         # Mapping between entity and DTO
      repository/     # Spring Data repositories
      security/       # JWT filter/service
      service/        # Business logic
      EshopApplication.java
    resources/
      application.properties
  test/
    java/...          # Unit tests & service tests
    resources/
      application-test.properties
```

## Frontend Repository

Frontend (admin panel + client): [Eshop Frontend Repository](https://github.com/J-Salg/3Deshop_frontend)

## Endpoints (Summary)

- Auth
  - POST /api/auth/register
  - POST /api/auth/login
  - POST /api/auth/refresh

- Products
  - GET  /api/products                                  
  - GET  /api/products/{id}
  - GET  /api/products/category/{categoryId}            
  - GET  /api/products/search?keyword=...               
  - GET  /api/products/price-range?minPrice=&maxPrice=&page=&size=
  - POST /api/products                                   (ADMIN)
  - PUT  /api/products/{id}                               (ADMIN)
  - DELETE /api/products/{id}                             (ADMIN)
  - PATCH /api/products/{id}/deactivate                   (ADMIN)
  - PATCH /api/products/{id}/files                        (ADMIN)  

- Categories
  - GET  /api/categories
  - GET  /api/categories/{id}
  - POST /api/categories                                  (ADMIN)
  - PUT  /api/categories/{id}                             (ADMIN)
  - DELETE /api/categories/{id}                           (ADMIN)

- Files
  - POST /api/files/images                                (ADMIN)
  - POST /api/files/models                                (ADMIN)
  - GET  /api/files/images/{fileName}
  - GET  /api/files/models/{fileName}
  - DELETE /api/files/images/{fileName}                   (ADMIN)
  - DELETE /api/files/models/{fileName}                   (ADMIN)

- Cart (auth required)
  - GET    /api/cart
  - POST   /api/cart/items
  - PUT    /api/cart/items/{itemId}
  - DELETE /api/cart/items/{itemId}
  - DELETE /api/cart/clear

- Orders (user)
  - POST /api/orders/checkout
  - GET  /api/orders                                      
  - GET  /api/orders/{orderId}
  - GET  /api/orders/number/{orderNumber}
  - PATCH /api/orders/{orderId}/cancel

- Orders (admin)
  - GET  /api/admin/orders
  - GET  /api/admin/orders/status/{status}
  - GET  /api/admin/orders/{orderId}
  - PATCH /api/admin/orders/{orderId}/status

- Users 
  - GET  /api/users/profile
  - PUT  /api/users/profile

- Users (admin)
  - GET    /api/admin/users
  - GET    /api/admin/users/{id}
  - PATCH  /api/admin/users/{id}  
  - DELETE /api/admin/users/{id}
