package com.example.mcpdatainjection.repository;

import com.example.mcpdatainjection.entity.Task;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface TaskRepository extends JpaRepository<Task, Long> {

    /**
     * Returns a list of [status, count] pairs for all tasks.
     * Used by the mcp-tasks-summary tool.
     */
    @Query("SELECT t.status, COUNT(t) FROM Task t GROUP BY t.status ORDER BY t.status")
    List<Object[]> countByStatus();
}
