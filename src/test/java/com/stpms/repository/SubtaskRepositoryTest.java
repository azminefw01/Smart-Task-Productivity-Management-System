package com.stpms.repository;

import com.stpms.config.DatabaseConnection;
import com.stpms.model.Subtask;
import com.stpms.model.Task;
import com.stpms.model.TaskCategory;
import com.stpms.model.TaskPriority;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class SubtaskRepositoryTest {

    @Test
    void testSubtaskRepositoryOperations() throws Exception {

        try (Connection connection = DatabaseConnection.getConnection()) {

            TaskRepository taskRepository =
                    new JdbcTaskRepository(connection);

            SubtaskRepository subtaskRepository =
                    new JdbcSubtaskRepository(connection);

            Task savedTask = null;
            Subtask savedSubtask = null;

            try {
                // 1. Create and save the parent task
                Task parentTask = new Task(
                        "Parent Task for Subtask Test",
                        "Used to test subtasks",
                        TaskPriority.HIGH,
                        TaskCategory.WORK,
                        LocalDate.now().plusDays(3)
                );

                savedTask = taskRepository.save(parentTask);

                assertNotNull(savedTask);
                assertTrue(savedTask.getTaskId() > 0);

                // 2. Create and save the subtask
                Subtask subtask =
                        new Subtask("Write repository test");

                subtask.setParentTaskId(savedTask.getTaskId());

                savedSubtask = subtaskRepository.save(subtask);

                assertNotNull(savedSubtask);
                assertTrue(savedSubtask.getSubtaskId() > 0);

                // 3. Find subtask by ID
                Optional<Subtask> foundSubtask =
                        subtaskRepository.findById(
                                savedSubtask.getSubtaskId()
                        );

                assertTrue(foundSubtask.isPresent());

                assertEquals(
                        savedSubtask.getSubtaskId(),
                        foundSubtask.get().getSubtaskId()
                );

                assertEquals(
                        "Write repository test",
                        foundSubtask.get().getName()
                );

                // 4. Find all subtasks
                List<Subtask> allSubtasks =
                        subtaskRepository.findAll();

                Subtask finalSavedSubtask1 = savedSubtask;
                assertTrue(
                        allSubtasks.stream().anyMatch(
                                s -> s.getSubtaskId()
                                        == finalSavedSubtask1.getSubtaskId()
                        )
                );

                // 5. Find subtasks by parent task ID
                List<Subtask> taskSubtasks =
                        subtaskRepository.findByTaskId(
                                savedTask.getTaskId()
                        );

                Subtask finalSavedSubtask = savedSubtask;
                assertTrue(
                        taskSubtasks.stream().anyMatch(
                                s -> s.getSubtaskId()
                                        == finalSavedSubtask.getSubtaskId()
                        )
                );

                // 6. Update the subtask
                savedSubtask.setName(
                        "Write and verify repository test"
                );

                savedSubtask.setCompleted(true);

                Subtask updatedSubtask =
                        subtaskRepository.update(savedSubtask);

                assertNotNull(updatedSubtask);

                assertEquals(
                        "Write and verify repository test",
                        updatedSubtask.getName()
                );

                assertTrue(updatedSubtask.isCompleted());

                // 7. Check that the subtask exists
                assertTrue(
                        subtaskRepository.existsById(
                                savedSubtask.getSubtaskId()
                        )
                );

                // 8. Delete the subtask
                boolean deleted = subtaskRepository.deleteById(
                        savedSubtask.getSubtaskId()
                );

                assertTrue(deleted);

                // 9. Verify that the subtask no longer exists
                assertFalse(
                        subtaskRepository.existsById(
                                savedSubtask.getSubtaskId()
                        )
                );

                assertTrue(
                        subtaskRepository.findById(
                                savedSubtask.getSubtaskId()
                        ).isEmpty()
                );

            } finally {

                // Clean up test data even if an assertion fails
                if (savedSubtask != null
                        && subtaskRepository.existsById(
                        savedSubtask.getSubtaskId())) {

                    subtaskRepository.deleteById(
                            savedSubtask.getSubtaskId()
                    );
                }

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