package com.example.mcpdatainjection.config;

import com.example.mcpdatainjection.tools.TaskMcpTools;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.ai.tool.method.MethodToolCallbackProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Registers all MCP tools with Spring AI's MCP server infrastructure.
 *
 * Spring AI's MCP server auto-configuration scans for {@link ToolCallbackProvider} beans
 * and exposes them as callable MCP tools during the {@code tools/list} handshake.
 */
@Configuration
public class McpConfig {

    /**
     * Wraps {@link TaskMcpTools} so that Spring AI discovers its {@code @Tool}-annotated
     * methods and publishes them in the MCP {@code tools/list} response.
     */
    @Bean
    public ToolCallbackProvider taskToolCallbackProvider(TaskMcpTools taskMcpTools) {
        return MethodToolCallbackProvider.builder()
                .toolObjects(taskMcpTools)
                .build();
    }
}
