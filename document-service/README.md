# Document Service

Secure document upload/download and metadata management for the Personal Insurance Policy & Claims Management System.

## Stack
- Java 17
- Spring Boot 4.2.1
- Spring Data JPA + Hibernate
- MySQL
- Spring Cloud OpenFeign (BOM 2026.0.1)
- Spring Security (HTTP Basic)

## Features
- Multipart document upload with ownership and cross-service validation
- SHA-256 checksum and malware scanning
- Metadata lookup and customer-specific listing
- Secure download and deletion rules by role

## Run
```bash
./mvnw spring-boot:run
```

## Default Security Users
- `admin / admin123` -> `ADMIN`
- `agent / agent123` -> `AGENT`
- `customer / customer123` -> `CUSTOMER`

For customer-scoped APIs, send `X-User-Customer-Id` header.
