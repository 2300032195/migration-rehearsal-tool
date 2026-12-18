# Troubleshooting

| Problem | Fix |
|---|---|
| `docker compose up` says a variable is not set | You did not create `.env`. Run `cp .env.example .env` |
| App container exits, "Communications link failure" | MySQL is still seeding. Wait for `healthy` in `docker compose ps`, then `docker compose restart app` |
| Passwords changed in `.env` but login to MySQL fails | The users were created at first start. Run `docker compose down -v` (deletes data) and start again |
| Port 3307 or 8080 already in use | Set `MYSQL_HOST_PORT` or `APP_PORT` in `.env` (for Eclipse also change `DB_PORT`) |
| Eclipse: "Access denied for user meta_user" | Environment variables in the run configuration do not match `.env` |
| Eclipse: Java 21 or other version used | Set the project JRE to 17 (Build Path → Libraries) and run **Maven → Update Project** |
| Eclipse shows red errors after import | **Maven → Update Project**, tick *Force update*. Wait for dependency downloads |
| `401 Unauthorized` | Wrong `API_USERNAME` / `API_PASSWORD` |
| `400 Required header 'X-Rehearsal-Client' is not present` | Add the header (any value) to the upload request |
| `400 Workload may contain only read-only SELECT queries` | Remove non-SELECT statements and `shop_source.` prefixes from `workload.sql` |
| Run stays `FAILED` with "Source schema ... has no tables" | The seed did not run. `docker compose down -v` and start again |
| Run is `FAILED` with "Access denied" on `CREATE DATABASE` | `sandbox_user` grants missing; recreate with `docker compose down -v` |
| Everything is slow | Docker Desktop memory is too low. Give it 4 GB or more |
| `Unknown database 'tool_meta'` | Init scripts did not run (volume existed already). `docker compose down -v` |
| Windows: `.sh` file errors with `\r` | Line endings changed to CRLF. Use the PowerShell demo, or convert the file to LF |

Useful commands:
```bash
docker compose ps
docker compose logs -f app
docker compose logs -f mysql
docker compose exec mysql mysql -uroot -p tool_meta -e "SELECT id,status,verdict FROM rehearsal_run"
```
Use DBeaver with host `localhost`, port `3307`, user `root` to look at the data.
