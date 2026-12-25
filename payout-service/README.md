# payout-service

Payout processing microservice for the Personal Insurance Policy & Claims Management System.

## Features
- Validates claim eligibility before payout
- Uses OpenFeign to integrate with existing services
- Stores payout and payout transaction records in MySQL
- Triggers notification and audit events

## Run
```powershell
cd C:\Users\10879760\Desktop\Training_STS\Capstone_Project\payout-service
.\mvnw.cmd spring-boot:run
```

## Build
```powershell
cd C:\Users\10879760\Desktop\Training_STS\Capstone_Project\payout-service
.\mvnw.cmd -DskipTests compile
```
