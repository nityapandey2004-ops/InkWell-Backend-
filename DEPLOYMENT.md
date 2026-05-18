# Backend Docker Deployment

## Prerequisites

- Docker and Docker Compose
- A production `.env` file based on `.env.example`

## Build and Run

```bash
cp .env.example .env
./.tools/apache-maven-3.9.9/bin/mvn -q -DskipTests package
docker compose build
docker compose up -d
```

The API gateway is exposed on host port `8080`. Redis, RabbitMQ, the discovery server, and internal services are only exposed on the Docker network by default.

This Compose file expects MySQL to run on the host machine, not in Docker. Services connect to it through Docker Desktop's `host.docker.internal` hostname on port `3306`.

## Build a Single Service Image

```bash
docker build --build-arg MODULE=auth-service --build-arg SERVICE_PORT=8081 -t inkwell/auth-service:latest .
```

Valid module names are:

- `eureka-server`
- `gateway-api`
- `auth-service`
- `post-service`
- `category-service`
- `comment-service`
- `notification-service`
- `newsletter-service`
- `media-service`
- `audit-service`
- `payment-service`

## Production Notes

- Replace every value in `.env.example` before deploying.
- Keep `.env` out of source control.
- Set `FRONTEND_URL` to the deployed frontend origin so gateway CORS allows it.
- Set `GOOGLE_REDIRECT_URI` to the deployed gateway OAuth callback URL.
- Set `IMAGE_PREFIX` and `IMAGE_TAG` if you push images to a registry.
