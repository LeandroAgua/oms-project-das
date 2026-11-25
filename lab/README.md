# OMS — Lab 1 files

Everything here supports Lab 1 of the lab guide. Run commands from the repository root unless noted.

| File | What it does |
|---|---|
| `docker-compose.yml` | MySQL 8.0 (3306), MongoDB 7 (27017), Keycloak 24 (8181, admin/admin) |
| `mysql-init.sql` | Creates the `order-service` and `inventory-service` databases on first start |
| `keycloak/oms-realm.json` | Realm `spring-boot-microservices-realm` with client `oms-lab` |
| `get-token.sh` / `get-token.ps1` | Print a gateway token (client-credentials grant) |

```bash
cd lab && docker compose up -d && cd ..     # start infrastructure
mvn -DskipTests install                     # build once
export TOKEN=$(./lab/get-token.sh)          # bash / Git Bash / WSL
```

PowerShell: `$env:TOKEN = ./lab/get-token.ps1`, then use `$env:TOKEN` in place of `$TOKEN`.

Reset everything: `cd lab && docker compose down -v`.

Note: the project's top-level README quotes ports and endpoint paths that do not match the code.
Follow the lab guide and the *OMS Architecture Introduction* instead.
