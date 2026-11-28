Up containers in Docker:
docker-compose --env-file ../.env up

Up containers in Docker with build:
docker-compose --env-file ../.env up --build

Down containers
docker-compose --env-file ../.env down

Down containers and delete volumes:
docker-compose --env-file ../.env down -v

ngrok http 8080 cuando server activo para poder desplegar y acceder server desde movil