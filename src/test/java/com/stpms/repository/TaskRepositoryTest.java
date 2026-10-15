package com.stpms.repository;

import com.stpms.config.DatabaseConnection;
import com.stpms.model.Task;
import com.stpms.model.TaskCategory;
import com.stpms.model.TaskPriority;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class TaskRepositoryTest {

    @Test
    void testTaskRepositoryOperations() throws Exception {

        try (Connection connection = DatabaseConnection.getConnection()) {

            TaskRepository taskRepository =
                    new JdbcTaskRepository(connection);

            Task savedTask = null;

            try {
                // 1. Create and save a task
                Task task = new Task(
                        "Study JDBC",
                        "Practice repository layer implementation",
                        TaskPriority.HIGH,
                        TaskCategory.STUDY,
                        LocalDate.now().plusDays(3)
                );

                task.setUserId(null);

                savedTask = taskRepository.save(task);

                assertNotNull(savedTask);
                assertTrue(savedTask.getTaskId() > 0);

                // 2. Find task by ID
                Optional<Task> foundTask =
                        taskRepository.findById(
                                savedTask.getTaskId()
                        );

                assertTrue(foundTask.isPresent());

                assertEquals(
                        savedTask.getTaskId(),
                        foundTask.get().getTaskId()
                );

                assertEquals(
                        "Study JDBC",
                        foundTask.get().getName()
                );

                // 3. Find all tasks
                List<Task> allTasks = taskRepository.findAll();

                Task finalSavedTask = savedTask;
                assertTrue(
                        allTasks.stream().anyMatch(
                                t -> t.getTaskId()
                                        == finalSavedTask.getTaskId()
                        )
                );

                // 4. Update the task
                savedTask.setName("Updated Task Name");

                Task updatedTask =
                        taskRepository.update(savedTask);

                assertNotNull(updatedTask);

                assertEquals(
                        "Updated Task Name",
                        updatedTask.getName()
                );

                // 5. Verify the update was persisted
                Optional<Task> reloadedTask =
                        taskRepository.findById(
                                savedTask.getTaskId()
                        );

                assertTrue(reloadedTask.isPresent());

                assertEquals(
                        "Updated Task Name",
                        reloadedTask.get().getName()
                );

                // 6. Check that the task exists
                assertTrue(
                        taskRepository.existsById(
                                savedTask.getTaskId()
                        )
                );

                // 7. Delete the task
                boolean deleted = taskRepository.deleteById(
                        savedTask.getTaskId()
                );

                assertTrue(deleted);

                // 8. Verify the task was deleted
                assertFalse(
                        taskRepository.existsById(
                                savedTask.getTaskId()
                        )
                );

                assertTrue(
                        taskRepository.findById(
                                savedTask.getTaskId()
                        ).isEmpty()
                );

            } finally {

                // Clean up test data if an assertion or operation fails
                if (savedTask != null
                        && taskRepository.existsById(
                        savedTask.getTaskId())) {

                    taskRepository.deleteById(
                            savedTask.getTaskId()
                    );
                }
            }
        }
    }
}