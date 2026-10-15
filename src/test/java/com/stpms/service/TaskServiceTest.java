package com.stpms.service;

import com.stpms.config.DatabaseConnection;
import com.stpms.model.Task;
import com.stpms.model.TaskCategory;
import com.stpms.model.TaskPriority;
import com.stpms.model.TaskStatus;
import com.stpms.repository.JdbcTaskRepository;
import com.stpms.repository.TaskRepository;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class TaskServiceTest {

    @Test
    void testTaskServiceOperations() throws Exception {

        try (Connection connection = DatabaseConnection.getConnection()) {

            TaskRepository taskRepository =
                    new JdbcTaskRepository(connection);

            TaskService taskService =
                    new TaskServiceImpl(taskRepository);

            Task createdTask = null;

            try {
                // 1. Create a task
                createdTask = taskService.createTask(
                        "Service Layer Task",
                        "Testing task service methods",
                        TaskPriority.HIGH,
                        TaskCategory.STUDY,
                        LocalDate.now().plusDays(5)
                );

                assertNotNull(createdTask);
                assertTrue(createdTask.getTaskId() > 0);

                assertEquals(
                        "Service Layer Task",
                        createdTask.getName()
                );

                assertEquals(
                        TaskPriority.HIGH,
                        createdTask.getPriority()
                );

                assertEquals(
                        TaskCategory.STUDY,
                        createdTask.getCategory()
                );

                int taskId = Math.toIntExact(createdTask.getTaskId());

                // 2. Find task by ID
                Optional<Task> foundTask =
                        taskService.getTaskById((long) taskId);

                assertTrue(foundTask.isPresent());

                assertEquals(
                        taskId,
                        foundTask.get().getTaskId()
                );

                // 3. Find all tasks
                List<Task> allTasks = taskService.getAllTasks();

                assertTrue(
                        allTasks.stream().anyMatch(
                                task -> task.getTaskId() == taskId
                        )
                );

                // 4. Find tasks by status
                List<Task> todoTasks =
                        taskService.getTasksByStatus(TaskStatus.TODO);

                assertTrue(
                        todoTasks.stream().anyMatch(
                                task -> task.getTaskId() == taskId
                        )
                );

                // 5. Start the task
                Task startedTask = taskService.startTask((long) taskId);

                assertNotNull(startedTask);

                assertEquals(
                        TaskStatus.IN_PROGRESS,
                        startedTask.getStatus()
                );

                // 6. Complete the task
                Task completedTask =
                        taskService.completeTask((long) taskId);

                assertNotNull(completedTask);

                assertEquals(
                        TaskStatus.COMPLETED,
                        completedTask.getStatus()
                );

                // 7. Reopen the task
                Task reopenedTask =
                        taskService.reopenTask((long) taskId);

                assertNotNull(reopenedTask);

                assertEquals(
                        TaskStatus.IN_PROGRESS,
                        reopenedTask.getStatus()
                );

                // 8. Update task details
                reopenedTask.setName("Updated Service Task");

                reopenedTask.setDescription(
                        "Updated through TaskService"
                );

                reopenedTask.setPriority(TaskPriority.MEDIUM);
                reopenedTask.setCategory(TaskCategory.WORK);

                Task updatedTask =
                        taskService.updateTask(reopenedTask);

                assertNotNull(updatedTask);

                assertEquals(
                        "Updated Service Task",
                        updatedTask.getName()
                );

                assertEquals(
                        "Updated through TaskService",
                        updatedTask.getDescription()
                );

                assertEquals(
                        TaskPriority.MEDIUM,
                        updatedTask.getPriority()
                );

                assertEquals(
                        TaskCategory.WORK,
                        updatedTask.getCategory()
                );

                assertEquals(
                        TaskStatus.IN_PROGRESS,
                        updatedTask.getStatus()
                );

                // 9. Verify that changes were persisted
                Optional<Task> reloadedTask =
                        taskService.getTaskById((long) taskId);

                assertTrue(reloadedTask.isPresent());

                assertEquals(
                        "Updated Service Task",
                        reloadedTask.get().getName()
                );

                assertEquals(
                        "Updated through TaskService",
                        reloadedTask.get().getDescription()
                );

                assertEquals(
                        TaskPriority.MEDIUM,
                        reloadedTask.get().getPriority()
                );

                assertEquals(
                        TaskCategory.WORK,
                        reloadedTask.get().getCategory()
                );

                // 10. Delete the task
                boolean deleted = taskService.deleteTask((long) taskId);

                assertTrue(deleted);

                // 11. Verify deletion
                assertTrue(
                        taskService.getTaskById((long) taskId).isEmpty()
                );

            } finally {

                // Clean up the task if the test fails
                if (createdTask != null
                        && taskRepository.existsById(
                        createdTask.getTaskId())) {

                    taskRepository.deleteById(
                            createdTask.getTaskId()
                    );
                }
            }
        }
    }
}