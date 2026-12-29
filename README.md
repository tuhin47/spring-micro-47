[![CircleCI](https://dl.circleci.com/status-badge/img/circleci/MgvxEwdpnJ3irCvVZbs4M2/6mxMGr251EXuYKkuQNrzHn/tree/main.svg?style=svg&circle-token=bdaab008db5675ca388793362feaa7f5b9c83c3e)](https://app.circleci.com/pipelines/circleci/MgvxEwdpnJ3irCvVZbs4M2/6mxMGr251EXuYKkuQNrzHn) [![Github CI](https://github.com/tuhin47/spring-micro-47/workflows/Project%20Build/badge.svg)](https://github.com/tuhin47/spring-micro-47) [![Netlify Status](https://api.netlify.com/api/v1/badges/c746a9ab-9a46-4dc6-875c-bf54263ddd21/deploy-status)](https://app.netlify.com/sites/spring-micro-47/deploys)

# Project Summary

![Alt](https://repobeats.axiom.co/api/embed/39def8d5d6959f820c33863f34b78036f1b5c7be.svg "Repobeats analytics image")

This is a microservice-based Spring Boot project aimed at providing a comprehensive solution for managing distributed platform.
The project incorporates the following components:

- **API Gateway**: Serves as a central entry point for accessing the microservices within the system.
- **Eureka**: A service registry and discovery server that enables communication between microservices.
- **Config Service**: A service to manage configuration.
- **Authentication Service**: Handles user authentication and authorization.
- **Product Service**: Manages product-related functionalities, such as retrieval, creation, and updating.
- **Payment Service**: Handles payment processing and integration with third-party payment gateways.
- **Order Service**: Manages the lifecycle of customer orders.
- **MySQL Database**: The relational database used for storing persistent data.
- **Chat Service**: Provides real-time messaging capabilities for users.
- **Angular Service**: A front-end service built using the Angular framework.
- **MongoDB**: A NoSQL database used for storing unstructured data, such as chat messages.
- **Redis**: An in-memory data store used for caching.
- **Zipkin**: A distributed tracing system for monitoring and troubleshooting microservices.
- **Elasticsearch**: A search engine used for indexing and searching data.
- **Logstash**: A data pipeline tool used for collecting, processing, and forwarding logs and metrics.
- **Kibana**: A visualization and exploration tool used for analyzing and visualizing log data.
- **CircleCI**: Continuous integration using CircleCI.
- **Netlify**: Frontend Deployment in netlify.
- **Postman**: Postman Integration Testing using Newman and CircleCI
- **Swagger**: Swagger Documentation and deployed in github.

The project includes YAML files for both production and development environments, allowing easy configuration and deployment in different settings.

In addition, the project follows the Gitflow workflow for managing continuous integration (CI) and versioning. It generates automated GitHub pages for each version.

## Getting Started

For Production follow [this](./command.md)

## Pre-push checks

To run the build and Docker-based integration checks before each push, enable the repository hook once:

```shell
git config core.hooksPath .githooks
```

The hook runs `mvn clean install`, starts the production Compose environment with Maven, and runs the `testservice` container. A failed command prevents the push. These checks require Maven, Docker, and `docker-compose`, and may take several minutes. Repeat the setup command in each clone.

## Gitpod Integration

You can use Gitpod to set up a fully functional development environment in the cloud with just one click.

### Steps to Use Gitpod

1. Click the button below to open the project in
   Gitpod:[![Open in Gitpod](https://gitpod.io/button/open-in-gitpod.svg)](https://gitpod.io/#https://github.com/tuhin47/spring-micro-47)
2. Gitpod will automatically set up the environment, install dependencies, and start the necessary services.
3. Access the application via the preview URLs provided by Gitpod.
4. Quickly test all the services using postman cli. Use this command in the terminal
   `docker-compose --env-file .env.gp.secret -f docker-compose-prod.yml up testservice`

