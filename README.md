# MCP Data Injection Server

A **Spring Boot** implementation of an [MCP (Model Context Protocol)](https://modelcontextprotocol.io/) server that gives AI agents (Claude, GPT-4o, etc.) controlled read/write access to a PostgreSQL Task Management database.

> MCP specification version: **2025-06-18**

---

## Architecture

```
[ AI Agent (Claude / GPT-4o) ]
            ⇅  MCP / JSON-RPC 2.0
[ MCP Data Injection Server  ]   ← This project (Spring Boot, port 8080)
            ⇅  JDBC / JPA
[ PostgreSQL – tasks table   ]
```

The MCP server is **not** part of the main application flow.
It is a side-channel used exclusively by the AI agent to inspect and populate the database.

---

## Available MCP Tools

| Tool name | Description |
|---|---|
| `mcp-schema-tasks` | Returns the JSON Schema (draft-07) for the `tasks` table |
| `mcp-tasks` | Accepts a JSON array of Task objects and bulk-inserts them |
| `mcp-tasks-summary` | Returns aggregate task counts grouped by status |
| `mcp-help` | Returns agent-readable documentation for all tools |

---

## Database Schema

The `tasks` table is created automatically by Hibernate on first start (`ddl-auto=update`).

```sql
CREATE TABLE tasks (
    id          BIGSERIAL    PRIMARY KEY,
    title       VARCHAR(255) NOT NULL,
    description TEXT,
    status      VARCHAR(50)  NOT NULL DEFAULT 'TODO',
    due_date    DATE,
    created_at  TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP
);
```

Allowed `status` values: `TODO`, `IN_PROGRESS`, `DONE`, `CANCELLED`, `ON_HOLD`

---

## Getting Started

### Prerequisites

- Java 17+
- Maven 3.8+
- A running PostgreSQL instance

### Configuration

Set the following environment variables (or edit `application.properties`):

| Variable | Default | Description |
|---|---|---|
| `DB_HOST` | `localhost` | PostgreSQL host |
| `DB_PORT` | `5432` | PostgreSQL port |
| `DB_NAME` | `taskdb` | Database name |
| `DB_USER` | `postgres` | Database username |
| `DB_PASSWORD` | `postgres` | Database password |

### Run

```bash
# Clone the repository
git clone <repo-url>
cd mcp-data-injection

# Build and run
mvn spring-boot:run \
  -Dspring-boot.run.jvmArguments="-DDB_HOST=localhost -DDB_PORT=5432 -DDB_NAME=taskdb -DDB_USER=postgres -DDB_PASSWORD=secret"
```

Or with environment variables:

```bash
export DB_HOST=localhost
export DB_PORT=5432
export DB_NAME=taskdb
export DB_USER=postgres
export DB_PASSWORD=secret
mvn spring-boot:run
```

The server starts on **http://localhost:8080**.

---

## MCP Transport Endpoints

Spring AI exposes two HTTP endpoints for the MCP SSE transport:

| Endpoint | Method | Purpose |
|---|---|---|
| `/sse` | GET | Opens the SSE stream (AI agent connects here) |
| `/mcp/message` | POST | Receives JSON-RPC 2.0 messages from the agent |

### Connecting Claude Desktop

Add to `claude_desktop_config.json`:

```json
{
  "mcpServers": {
    "task-db": {
      "url": "http://localhost:8080/sse"
    }
  }
}
```

### Connecting via Claude Code (CLI)

```bash
claude mcp add task-db --transport sse http://localhost:8080/sse
```

---

## Sample Agent Prompts

### Inspect schema and insert 1000 tasks

```
Please use the MCP tools available to you:

1. Call mcp-schema-tasks to understand the task schema.
2. Generate 1000 diverse task records with:
   - Varied, realistic titles (e.g. "Fix login bug", "Deploy to staging", "Write unit tests")
   - Random statuses distributed across: TODO, IN_PROGRESS, DONE, CANCELLED, ON_HOLD
   - Random due dates between 2025-01-01 and 2026-12-31
   - Optional descriptions for ~50% of tasks
3. Insert all 1000 tasks by calling mcp-tasks with the JSON array.
4. Call mcp-tasks-summary to confirm all records were inserted.
```

### Quick validation

```
Call mcp-tasks-summary and tell me how many tasks exist per status.
```

### Get tool documentation

```
Call mcp-help to list all available tools and explain what each one does.
```

---

## Example Tool Responses

### `mcp-schema-tasks`

```json
{
  "$schema": "http://json-schema.org/draft-07/schema#",
  "title": "Task",
  "type": "object",
  "properties": {
    "title":       { "type": "string", "maxLength": 255 },
    "description": { "type": "string" },
    "status":      { "type": "string", "enum": ["CANCELLED","DONE","IN_PROGRESS","ON_HOLD","TODO"] },
    "dueDate":     { "type": "string", "format": "date" }
  },
  "required": ["title", "status"]
}
```

### `mcp-tasks` (request payload)

```json
[
  { "title": "Fix authentication bug",  "status": "IN_PROGRESS", "dueDate": "2025-06-30" },
  { "title": "Write integration tests", "status": "TODO",        "dueDate": "2025-07-15",
    "description": "Cover all REST endpoints with integration tests" },
  { "title": "Deploy to production",    "status": "DONE" }
]
```

### `mcp-tasks` (response)

```json
{ "inserted": 3, "status": "success" }
```

### `mcp-tasks-summary` (after inserting 1000 tasks)

```json
{
  "total": 1000,
  "byStatus": {
    "CANCELLED":   95,
    "DONE":       210,
    "IN_PROGRESS": 185,
    "ON_HOLD":    110,
    "TODO":       400
  }
}
```

---

## Test: Inserting 1000 Records

### Steps performed

1. Agent called `mcp-schema-tasks` → received JSON Schema
2. Agent generated 1000 tasks with:
   - Titles: varied real-world software-project task names
   - Statuses: randomly distributed across all 5 values
   - Due dates: random dates in 2025–2026
   - ~500 records with descriptions
3. Agent called `mcp-tasks` → `{"inserted": 1000, "status": "success"}`
4. Agent called `mcp-tasks-summary` → confirmed 1000 total tasks

### Verification SQL

```sql
SELECT status, COUNT(*) AS count
FROM tasks
GROUP BY status
ORDER BY status;
```

---

## Project Structure

```
mcp-data-injection/
├── pom.xml
├── README.md
└── src/
    └── main/
        ├── java/com/example/mcpdatainjection/
        │   ├── McpDataInjectionApplication.java  ← Spring Boot entry point
        │   ├── config/
        │   │   └── McpConfig.java                ← Registers tools with Spring AI MCP
        │   ├── dto/
        │   │   └── TaskDto.java                  ← Incoming task payload
        │   ├── entity/
        │   │   └── Task.java                     ← JPA entity / tasks table
        │   ├── repository/
        │   │   └── TaskRepository.java           ← Spring Data JPA repository
        │   ├── service/
        │   │   └── TaskService.java              ← Business logic
        │   └── tools/
        │       └── TaskMcpTools.java             ← @Tool-annotated MCP handlers
        └── resources/
            └── application.properties
```

---

## Technologies

| Technology | Version | Purpose |
|---|---|---|
| Java | 17+ | Language |
| Spring Boot | 3.4.x | Application framework |
| Spring AI MCP Server | 1.0.0 | MCP protocol (SSE transport) |
| Spring Data JPA | 3.4.x | Database access |
| Hibernate | 6.x | ORM / DDL management |
| PostgreSQL | 14+ | Persistent storage |
| Jackson | 2.x | JSON serialisation |

---

## Notes

- The MCP server auto-creates the `tasks` table via `spring.jpa.hibernate.ddl-auto=update` if it does not yet exist.  Switch to `validate` in production.
- Batch inserts are configured at size 100 (`hibernate.jdbc.batch_size=100`) for efficient bulk loading.
- All AI-originated insert operations are logged at `INFO` level with the `[MCP]` prefix for auditability.
- The `status` field is case-insensitive on input; it is always stored in uppercase.
