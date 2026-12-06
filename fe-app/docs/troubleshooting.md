# Troubleshooting

Problems we hit, with the cause and the fix. Add every new error here.
This file becomes the knowledge base for the future `debugger` agent.

Run all `mvn` commands from the project root (the folder that contains `database/`).

## Liquibase (database/)

| Symptom | Cause | Fix |
|---|---|---|
| `Failed to resolve the properties file ... database/liquibase.properties was not found` (file does exist) | `<propertyFile>${basedir}/liquibase.properties</propertyFile>` expands to a full Windows path joined with `/`, which Liquibase's lookup rejects | In `database/pom.xml` use the relative name: `<propertyFile>liquibase.properties</propertyFile>` |
| `Could not find directory, directory was empty, or no changelogs matched ... includeAll 'changes/'` | `includeAll` fails on an empty `changes/` folder by default | Add `errorIfMissingOrEmpty: false` under `includeAll` in `db.changelog-master.yaml` |
| `Cannot find parser that supports changelog/changes/.gitkeep` (long stack trace, but BUILD SUCCESS) | `includeAll` tried to read the `.gitkeep` placeholder as a changelog. Harmless | Add `endsWithFilter: .sql` under `includeAll` |
| `Access denied for user` | Wrong username or password, or `FSM_DB_PASSWORD` is not visible. When it is missing, Maven passes the literal text `${env.FSM_DB_PASSWORD}` as the password | Run `echo $env:FSM_DB_PASSWORD` in the same window. If empty, run `setx` again and open a **new** terminal |
| `Communications link failure` | MySQL not running, or not on port 3306 | Start the MySQL service and check the port |
| `Unknown database 'fsm_local'` | Database not created | `CREATE DATABASE fsm_local CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;` in your own MySQL client |
| `Public Key Retrieval is not allowed` | MySQL 8 authentication | Keep `allowPublicKeyRetrieval=true` in the JDBC URL |
| `You do not have the SUPER privilege and binary logging is enabled` (error 1419) when `update` creates a trigger | Binary logging is on and the DB user lacks SUPER, so MySQL refuses to create triggers | As root, in your own MySQL client (local only): `SET PERSIST log_bin_trust_function_creators = 1;` then re-run `mvn -f database/pom.xml liquibase:update`. Changesets already applied are skipped. On Azure, check the server parameter before relying on triggers |
| `update` stopped partway through a set of changesets | MySQL DDL commits immediately, so earlier changesets stay applied. Liquibase records only the ones that succeeded | Check `SELECT id, filename FROM DATABASECHANGELOG ORDER BY orderexecuted;`, fix the cause, and re-run `update`. Do not edit a changeset that already ran |

## Claude Code

| Symptom | Cause | Fix |
|---|---|---|
| Claude could not create `database/liquibase.properties` | `settings.json` denies `Read` on that file, and the write was blocked with it. Working as designed | Create the file yourself in a normal terminal. It contains no password |
| `/agents` says the wizard was removed | Removed in newer Claude Code versions | Edit the files in `.claude/agents/` directly, or ask Claude to create them |
| `/architect` is not a command | Subagents are not slash commands | Use `/ask-architect <question>`, or ask in plain language |
| New agent or command not found | Files are only loaded at session start | Restart Claude Code from the project root |

## Environment variable (Windows PowerShell)

| Task | Command |
|---|---|
| Set permanently (applies to **new** terminals) | `setx FSM_DB_PASSWORD "your_password"` |
| Set for this window only | `$env:FSM_DB_PASSWORD = "your_password"` |
| Check it | `echo $env:FSM_DB_PASSWORD` |
| Remove it | `[Environment]::SetEnvironmentVariable("FSM_DB_PASSWORD", $null, "User")` |

## Known harmless behavior

- The first `liquibase:status` creates `DATABASECHANGELOG` and `DATABASECHANGELOGLOCK` in the database. This is normal.

## Quick checks (run in your own terminal)

```powershell
echo $env:FSM_DB_PASSWORD
mvn -f database/pom.xml liquibase:status
git status
```