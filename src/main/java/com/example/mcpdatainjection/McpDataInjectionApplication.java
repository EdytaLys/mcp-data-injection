package com.example.mcpdatainjection;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Entry point for the MCP Data Injection Server.
 *
 * <p>This Spring Boot application exposes four MCP tools that allow an AI agent
 * (Claude, GPT-4o, etc.) to interact with a PostgreSQL task management database:
 * <ul>
 *   <li>mcp-schema-tasks  – inspect the schema</li>
 *   <li>mcp-tasks         – bulk-insert task records</li>
 *   <li>mcp-tasks-summary – view aggregate counts</li>
 *   <li>mcp-help          – read tool documentation</li>
 * </ul>
 *
 * <p>MCP transport: HTTP with SSE (Server-Sent Events), compatible with
 * MCP specification 2025-06-18.
 */
@SpringBootApplication
public class McpDataInjectionApplication {

    public static void main(String[] args) {
        SpringApplication.run(McpDataInjectionApplication.class, args);
    }
}
