package com.stpms.repository;

import com.stpms.config.DatabaseConnection;
import com.stpms.model.PomodoroSession;
import com.stpms.model.PomodoroType;
import com.stpms.model.Task;
import com.stpms.model.TaskCategory;
import com.stpms.model.TaskPriority;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class PomodoroSessionRepositoryTest {

    @Test
    void testPomodoroSessionRepositoryOperations() throws Exception {

        try (Connection connection = DatabaseConnection.getConnection()) {

            TaskRepository taskRepository =
                    new JdbcTaskRepository(connection);

            PomodoroSessionRepository sessionRepository =
                    new JdbcPomodoroSessionRepository(connection);

            Task savedTask = null;
            PomodoroSession savedSession = null;

            try {
                // 1. Create and save a parent task
                Task task = new Task(
                        "Pomodoro Parent Task",
                        "Used to test pomodoro sessions",
                        TaskPriority.MEDIUM,
                        TaskCategory.STUDY,
                        LocalDate.now().plusDays(2)
                );

                savedTask = taskRepository.save(task);

                assertNotNull(savedTask);
                assertTrue(savedTask.getTaskId() > 0);

                // 2. Create and start a Pomodoro session
                PomodoroSession session = new PomodoroSession(
                        savedTask.getTaskId(),
                        PomodoroType.FOCUS,
                        25
                );

                session.startSession();

                savedSession = sessionRepository.save(session);

                assertNotNull(savedSession);
                assertTrue(savedSession.getSessionId() > 0);

                // 3. Find session by ID
                Optional<PomodoroSession> foundSession =
                        sessionRepository.findById(
                                savedSession.getSessionId()
                        );

                assertTrue(foundSession.isPresent());

                assertEquals(
                        savedSession.getSessionId(),
                        foundSession.get().getSessionId()
                );

                // 4. Find all sessions
                List<PomodoroSession> allSessions =
                        sessionRepository.findAll();

                PomodoroSession finalSavedSession = savedSession;
                assertTrue(
                        allSessions.stream().anyMatch(
                                s -> s.getSessionId()
                                        == finalSavedSession.getSessionId()
                        )
                );

                // 5. Find sessions by parent task ID
                List<PomodoroSession> taskSessions =
                        sessionRepository.findByTaskId(
                                savedTask.getTaskId()
                        );

                PomodoroSession finalSavedSession1 = savedSession;
                assertTrue(
                        taskSessions.stream().anyMatch(
                                s -> s.getSessionId()
                                        == finalSavedSession1.getSessionId()
                        )
                );

                // 6. Update the session
                savedSession.setCompleted(true);

                PomodoroSession updatedSession =
                        sessionRepository.update(savedSession);

                assertNotNull(updatedSession);
                assertTrue(updatedSession.isCompleted());

                // 7. Check that the session exists
                assertTrue(
                        sessionRepository.existsById(
                                savedSession.getSessionId()
                        )
                );

                // 8. Delete the session
                boolean deleted = sessionRepository.deleteById(
                        savedSession.getSessionId()
                );

                assertTrue(deleted);

                // 9. Verify that the session no longer exists
                assertFalse(
                        sessionRepository.existsById(
                                savedSession.getSessionId()
                        )
                );

                assertTrue(
                        sessionRepository.findById(
                                savedSession.getSessionId()
                        ).isEmpty()
                );

            } finally {

                // Clean up test data, even if an assertion fails
                if (savedSession != null
                        && sessionRepository.existsById(
                        savedSession.getSessionId())) {

                    sessionRepository.deleteById(
                            savedSession.getSessionId()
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