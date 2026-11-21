# Credit Score Analysis Tool

This project contains three Spring Boot services built with Java 17 and Maven:

| Service | Directory | Local port | Swagger UI |
|---|---|---:|---|
| Cloud Gateway | `cloudgateway/cloudgateway` | 8080 | http://localhost:8080/swagger-ui/index.html |
| User Management | `userms/userms` | 8081 | http://localhost:8081/swagger-ui/index.html |
| Credit Scoring | `credit/credit` | 8082 | http://localhost:8082/swagger-ui/index.html |

The gateway forwards `/users/**` to User Management and `/score/**` to Credit Scoring. The services use in-memory H2 databases for local development; the console is available at `/h2-console` with JDBC URLs `jdbc:h2:mem:userms` and `jdbc:h2:mem:creditscore` respectively.

Before starting the services, configure `JWT_SECRET` with a private random value of at least 32 bytes, and set `DB_USERNAME` and `DB_PASSWORD` for the local H2 connections. Keep these values outside source control.

## Authenticate in Swagger UI

Open the User Management Swagger UI at http://localhost:8081/swagger-ui/index.html:

1. Use `POST /users/register` to register with your own username, password, email, and role.
2. Use `POST /users/login` with that username and password. Copy the JWT from the response's `Authorization` header.
3. Select **Authorize** and enter the token. Swagger UI will send it as a Bearer token for secured endpoints.

## Build

Run the Maven wrapper from each service directory:

```shell
cd cloudgateway/cloudgateway
./mvnw clean compile

cd ../../userms/userms
./mvnw clean compile

cd ../../credit/credit
./mvnw clean compile
```

On Windows, use `mvnw.cmd` in place of `./mvnw`.

## Run locally

In separate terminals, start each service with `./mvnw spring-boot:run` from its directory. Kafka listener auto-start is disabled in the credit service so the app can start without a local broker. To use Kafka, start a broker and set `KAFKA_BOOTSTRAP_SERVERS`; set `USER_SERVICE_URL` if User Management is hosted somewhere other than `http://localhost:8081/users`.
