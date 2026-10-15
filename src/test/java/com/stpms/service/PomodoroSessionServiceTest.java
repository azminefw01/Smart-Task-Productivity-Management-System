package com.stpms.service;

import com.stpms.config.DatabaseConnection;
import com.stpms.model.PomodoroSession;
import com.stpms.model.PomodoroType;
import com.stpms.model.Task;
import com.stpms.model.TaskCategory;
import com.stpms.model.TaskPriority;
import com.stpms.repository.JdbcPomodoroSessionRepository;
import com.stpms.repository.JdbcTaskRepository;
import com.stpms.repository.PomodoroSessionRepository;
import com.stpms.repository.TaskRepository;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class PomodoroSessionServiceTest {

    @Test
    void testPomodoroSessionServiceOperations() throws Exception {

        try (Connection connection = DatabaseConnection.getConnection()) {

            TaskRepository taskRepository =
                    new JdbcTaskRepository(connection);

            PomodoroSessionRepository sessionRepository =
                    new JdbcPomodoroSessionRepository(connection);

            TaskService taskService =
                    new TaskServiceImpl(taskRepository);

            PomodoroSessionService sessionService =
                    new PomodoroSessionServiceImpl(
                            sessionRepository,
                            taskRepository
                    );

            Task parentTask = null;
            PomodoroSession createdSession = null;

            try {
                // 1. Create the parent task through TaskService
                parentTask = taskService.createTask(
                        "Parent Task for Pomodoro Service Test",
                        "Testing pomodoro session service methods",
                        TaskPriority.MEDIUM,
                        TaskCategory.STUDY,
                        LocalDate.now().plusDays(2)
                );

                assertNotNull(parentTask);
                assertTrue(parentTask.getTaskId() > 0);

                // 2. Create a Pomodoro session through the service
                createdSession = sessionService.createSession(
                        parentTask.getTaskId(),
                        PomodoroType.FOCUS,
                        25
                );

                assertNotNull(createdSession);
                assertTrue(createdSession.getSessionId() > 0);

                assertEquals(
                        parentTask.getTaskId(),
                        createdSession.getTaskId()
                );

                assertEquals(
                        PomodoroType.FOCUS,
                        createdSession.getType()
                );

                assertEquals(
                        25,
                        createdSession.getPlannedMinutes()
                );

                // Store the generated ID for subsequent operations
                int sessionId = Math.toIntExact(createdSession.getSessionId());

                // 3. Retrieve the session by ID
                Optional<PomodoroSession> foundSession =
                        sessionService.getSessionById((long) sessionId);

                assertTrue(foundSession.isPresent());

                assertEquals(
                        sessionId,
                        foundSession.get().getSessionId()
                );

                // 4. Retrieve all sessions
                List<PomodoroSession> allSessions =
                        sessionService.getAllSessions();

                assertTrue(
                        allSessions.stream().anyMatch(
                                session ->
                                        session.getSessionId() == sessionId
                        )
                );

                // 5. Retrieve sessions belonging to the parent task
                List<PomodoroSession> taskSessions =
                        sessionService.getSessionsByTaskId(
                                parentTask.getTaskId()
                        );

                assertTrue(
                        taskSessions.stream().anyMatch(
                                session ->
                                        session.getSessionId() == sessionId
                        )
                );

                // 6. Complete the session through the service
                PomodoroSession completedSession =
                        sessionService.completeSession((long) sessionId);

                assertNotNull(completedSession);
                assertTrue(completedSession.isCompleted());

                // 7. Update the session's planned duration
                completedSession.setPlannedMinutes(30);

                PomodoroSession updatedSession =
                        sessionService.updateSession(completedSession);

                assertNotNull(updatedSession);

                assertEquals(
                        30,
                        updatedSession.getPlannedMinutes()
                );

                assertTrue(updatedSession.isCompleted());

                // 8. Verify that the update was persisted
                Optional<PomodoroSession> reloadedSession =
                        sessionService.getSessionById((long) sessionId);

                assertTrue(reloadedSession.isPresent());

                assertEquals(
                        30,
                        reloadedSession.get().getPlannedMinutes()
                );

                assertTrue(reloadedSession.get().isCompleted());

                // 9. Delete the session through the service
                boolean deleted =
                        sessionService.deleteSession((long) sessionId);

                assertTrue(deleted);

                // 10. Verify that the session no longer exists
                assertTrue(
                        sessionService.getSessionById((long) sessionId).isEmpty()
                );

            } finally {

                // Clean up any remaining session first
                if (createdSession != null
                        && sessionRepository.existsById(
                        createdSession.getSessionId())) {

                    sessionRepository.deleteById(
                            createdSession.getSessionId()
                    );
                }

                // Then clean up the parent task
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