package com.stpms.service;

import com.stpms.config.DatabaseConnection;
import com.stpms.model.Subtask;
import com.stpms.model.Task;
import com.stpms.model.TaskCategory;
import com.stpms.model.TaskPriority;
import com.stpms.repository.JdbcSubtaskRepository;
import com.stpms.repository.JdbcTaskRepository;
import com.stpms.repository.SubtaskRepository;
import com.stpms.repository.TaskRepository;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class SubtaskServiceTest {

    @Test
    void testSubtaskServiceOperations() throws Exception {

        try (Connection connection = DatabaseConnection.getConnection()) {

            TaskRepository taskRepository =
                    new JdbcTaskRepository(connection);

            SubtaskRepository subtaskRepository =
                    new JdbcSubtaskRepository(connection);

            TaskService taskService =
                    new TaskServiceImpl(taskRepository);

            SubtaskService subtaskService =
                    new SubtaskServiceImpl(
                            subtaskRepository,
                            taskRepository
                    );

            Task parentTask = null;
            Subtask createdSubtask = null;

            try {
                // 1. Create the parent task through TaskService
                parentTask = taskService.createTask(
                        "Parent Task for Subtask Service Test",
                        "Testing subtask service methods",
                        TaskPriority.HIGH,
                        TaskCategory.WORK,
                        LocalDate.now().plusDays(3)
                );

                assertNotNull(parentTask);
                assertTrue(parentTask.getTaskId() > 0);

                // 2. Create the subtask through SubtaskService
                createdSubtask = subtaskService.createSubtask(
                        parentTask.getTaskId(),
                        "Write subtask service test"
                );

                assertNotNull(createdSubtask);
                assertTrue(createdSubtask.getSubtaskId() > 0);

                assertEquals(
                        "Write subtask service test",
                        createdSubtask.getName()
                );

                assertEquals(
                        parentTask.getTaskId(),
                        createdSubtask.getParentTaskId()
                );

                int subtaskId = Math.toIntExact(createdSubtask.getSubtaskId());

                // 3. Find subtask by ID
                Optional<Subtask> foundSubtask =
                        subtaskService.getSubtaskById((long) subtaskId);

                assertTrue(foundSubtask.isPresent());

                assertEquals(
                        subtaskId,
                        foundSubtask.get().getSubtaskId()
                );

                // 4. Find all subtasks
                List<Subtask> allSubtasks =
                        subtaskService.getAllSubtasks();

                assertTrue(
                        allSubtasks.stream().anyMatch(
                                subtask ->
                                        subtask.getSubtaskId() == subtaskId
                        )
                );

                // 5. Find subtasks by parent task ID
                List<Subtask> taskSubtasks =
                        subtaskService.getSubtasksByTaskId(
                                parentTask.getTaskId()
                        );

                assertTrue(
                        taskSubtasks.stream().anyMatch(
                                subtask ->
                                        subtask.getSubtaskId() == subtaskId
                        )
                );

                // 6. Complete the subtask
                Subtask completedSubtask =
                        subtaskService.completeSubtask((long) subtaskId);

                assertNotNull(completedSubtask);
                assertTrue(completedSubtask.isCompleted());

                // 7. Reopen the subtask
                Subtask reopenedSubtask =
                        subtaskService.reopenSubtask((long) subtaskId);

                assertNotNull(reopenedSubtask);
                assertFalse(reopenedSubtask.isCompleted());

                // 8. Update the subtask
                reopenedSubtask.setName(
                        "Updated subtask through service"
                );

                Subtask updatedSubtask =
                        subtaskService.updateSubtask(reopenedSubtask);

                assertNotNull(updatedSubtask);

                assertEquals(
                        "Updated subtask through service",
                        updatedSubtask.getName()
                );

                assertFalse(updatedSubtask.isCompleted());

                // 9. Verify the update was persisted
                Optional<Subtask> reloadedSubtask =
                        subtaskService.getSubtaskById((long) subtaskId);

                assertTrue(reloadedSubtask.isPresent());

                assertEquals(
                        "Updated subtask through service",
                        reloadedSubtask.get().getName()
                );

                assertFalse(reloadedSubtask.get().isCompleted());

                // 10. Delete the subtask
                boolean deleted =
                        subtaskService.deleteSubtask((long) subtaskId);

                assertTrue(deleted);

                // 11. Verify the subtask no longer exists
                assertTrue(
                        subtaskService.getSubtaskById((long) subtaskId).isEmpty()
                );

            } finally {

                // Clean up the subtask first
                if (createdSubtask != null
                        && subtaskRepository.existsById(
                        createdSubtask.getSubtaskId())) {

                    subtaskRepository.deleteById(
                            createdSubtask.getSubtaskId()
                    );
                }

                // Then clean up its parent task
                if (parentTask != null
                        && taskRepository.existsById(
                        parentTask.getTaskId())) {

                    taskRepository.deleteById(
                            parentTask.getTaskId()
                    );
                }
            }
        }
    }
}