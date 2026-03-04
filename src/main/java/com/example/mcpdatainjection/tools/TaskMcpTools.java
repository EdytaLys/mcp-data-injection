package com.example.mcpdatainjection.tools;

import com.example.mcpdatainjection.dto.TaskDto;
import com.example.mcpdatainjection.service.TaskService;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Registers the four MCP tools required by the assignment:
 * <ul>
 *   <li>mcp-schema-tasks  – returns JSON Schema for the tasks table</li>
 *   <li>mcp-tasks         – bulk-inserts task records</li>
 *   <li>mcp-tasks-summary – returns per-status counts</li>
 *   <li>mcp-help          – returns tool reference documentation</li>
 * </ul>
 *
 * Spring AI picks up @Tool methods from beans registered as ToolCallbackProvider.
 * See {@link com.example.mcpdatainjection.config.McpConfig} for the registration.
 */
@Service
public class TaskMcpTools {

    private static final Logger log = LoggerFactory.getLogger(TaskMcpTools.class);

    private final TaskService taskService;
    private final ObjectMapper objectMapper;

    public TaskMcpTools(TaskService taskService, ObjectMapper objectMapper) {
        this.taskService = taskService;
        this.objectMapper = objectMapper;
    }

    // ---------------------------------------------------------------
    // Tool 1 – mcp-schema-tasks
    // ---------------------------------------------------------------

    @Tool(
        name = "mcp-schema-tasks",
        description = """
            Returns the JSON Schema (draft-07) for the 'tasks' table in the database.
            Call this tool first to understand the structure of a Task before inserting data.
            The schema includes field names, types, constraints, and allowed status values.
            No input is required.
            """
    )
    public String getSchemaTasks() {
        log.info("[MCP] mcp-schema-tasks called");
        return taskService.getSchemaJson();
    }

    // ---------------------------------------------------------------
    // Tool 2 – mcp-tasks
    // ---------------------------------------------------------------

    @Tool(
        name = "mcp-tasks",
        description = """
            Accepts a JSON array of Task objects and inserts them into the 'tasks' table.
            Each task must have:
              - title   (string, required, max 255 chars)
              - status  (string, required, one of: TODO | IN_PROGRESS | DONE | CANCELLED | ON_HOLD)
            Optional fields:
              - description (string)
              - dueDate     (string, ISO date YYYY-MM-DD)
            Example payload for the 'tasks' parameter:
              [{"title":"Fix login bug","status":"IN_PROGRESS","dueDate":"2025-06-30"},
               {"title":"Write tests","status":"TODO"}]
            Returns a JSON object with 'inserted' count and 'status'.
            For large batches (e.g. 1000 records), all records are inserted in a single transaction.
            """
    )
    public String insertTasks(
            @ToolParam(description =
                "JSON array of task objects to insert. " +
                "Each object must have 'title' (string) and 'status' " +
                "(TODO|IN_PROGRESS|DONE|CANCELLED|ON_HOLD). " +
                "'description' (string) and 'dueDate' (YYYY-MM-DD) are optional.")
            String tasks) {

        log.info("[MCP] mcp-tasks called");
        try {
            List<TaskDto> taskList = objectMapper.readValue(
                    tasks, new TypeReference<List<TaskDto>>() {});
            log.info("[MCP] mcp-tasks: parsed {} task(s), inserting...", taskList.size());
            int inserted = taskService.insertTasks(taskList);
            log.info("[MCP] mcp-tasks: inserted {} task(s)", inserted);
            return String.format("{\"inserted\": %d, \"status\": \"success\"}", inserted);
        } catch (IllegalArgumentException e) {
            log.warn("[MCP] mcp-tasks: validation error – {}", e.getMessage());
            return errorJson("Validation failed: " + e.getMessage());
        } catch (Exception e) {
            log.error("[MCP] mcp-tasks: unexpected error", e);
            return errorJson("Unexpected error: " + e.getMessage());
        }
    }

    // ---------------------------------------------------------------
    // Tool 3 – mcp-tasks-summary
    // ---------------------------------------------------------------

    @Tool(
        name = "mcp-tasks-summary",
        description = """
            Returns summary statistics about the tasks currently stored in the database.
            Output includes:
              - total: total number of tasks
              - byStatus: map of status → count
            Use this after inserting tasks to verify the data was written correctly.
            No input is required.
            """
    )
    public String getTasksSummary() {
        log.info("[MCP] mcp-tasks-summary called");
        return taskService.getTasksSummaryJson();
    }

    // ---------------------------------------------------------------
    // Tool 4 – mcp-help
    // ---------------------------------------------------------------

    @Tool(
        name = "mcp-help",
        description = """
            Returns a JSON reference document describing all available MCP tools on this server,
            their purposes, expected inputs, and a recommended workflow.
            Call this tool when you are unsure which tool to use or what parameters are required.
            No input is required.
            """
    )
    public String getHelp() {
        log.info("[MCP] mcp-help called");
        return taskService.getHelpText();
    }

    // ---------------------------------------------------------------
    // Helpers
    // ---------------------------------------------------------------

    private String errorJson(String message) {
        // Escape double-quotes inside the message so the JSON stays valid.
        String escaped = message.replace("\\", "\\\\").replace("\"", "\\\"");
        return "{\"status\": \"error\", \"message\": \"" + escaped + "\"}";
    }
}
