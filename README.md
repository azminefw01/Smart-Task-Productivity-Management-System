# Smart Task & Productivity Management System (STPMS)

## Overview

The **Smart Task & Productivity Management System (STPMS)** is a Java-based application designed to help users efficiently manage tasks, track productivity, and improve focus using Pomodoro techniques.

This project demonstrates a **layered backend architecture** combined with a **JavaFX graphical user interface**, following industry-standard design principles such as separation of concerns and modularity.

---

## Features

### Task Management

* Create, update, delete tasks
* Assign priority and category
* Track task status:

  * To Do
  * In Progress
  * Completed
  * Backlog
* Automatic timestamping (`createdAt`, `completedAt`)

### Subtasks

* Add subtasks to tasks
* Track completion status independently
* Maintain parent-child relationship

### Pomodoro Timer

* Start focus sessions
* Record session duration
* Track productivity per task

### Data Persistence

* MySQL database integration
* Persistent storage for:

  * Tasks
  * Subtasks
  * Pomodoro sessions

### User Interface

* Built with JavaFX
* Interactive task management view
* Pomodoro timer interface

### Fail-Safe Mechanism

* Detects if the database is not running
* Prevents application crash
* Displays meaningful error message to the user

---

## Project Architecture

The application follows a **layered architecture**:

```
UI → Controller → Service → Repository → Database
```

### Package Structure

```
com.stpms
│
├── config        # Application configuration (DB connection)
├── controller    # Handles user input and coordinates actions
├── model         # Core entities (Task, Subtask, PomodoroSession)
├── repository    # Database interaction (JDBC)
├── service       # Business logic
├── ui            # JavaFX UI components
├── utility       # Helper classes
```

---

## Technologies Used

* **Java (JDK 17+)**
* **JavaFX**
* **MySQL**
* **JDBC**
* **JUnit** (for testing)
* **Maven** (build tool)

---

## Setup Instructions

### Clone the Repository

```bash
git clone [the link to this GitHub repository]
cd [folder name]
```

---

### Setup Database

* Ensure MySQL is installed and running
* Create the database:

```sql
CREATE DATABASE task_manager;
```

* Run the schema file:

```bash
resources/schema.sql
```

---

### Configure Database Connection

The database schema is included in the project's resources folder. Run that SQL script in MySQL to initialize the application's database tables: `users`, `tasks`, `subtasks`, and `pomodoro_sessions`.

The application connects to MySQL using the following default settings:

- **Host:** `localhost`
- **Port:** `3306`
- **Database:** `task_manager`
- **Username:** `root`
- **Password:** Retrieved from the `DB_PASSWORD` environment variable.

Before running the application, configure the `DB_PASSWORD` environment variable with your local MySQL password.

**In IntelliJ IDEA:**

1. Navigate to **Run → Edit Configurations...**
2. Select your Java application or Maven `javafx:run` configuration.
3. Under **Environment variables**, add:
   ```
   DB_PASSWORD=your_mysql_password
   ```
4. Apply the changes and run the application.

> **Note:** If running the application through Maven's `javafx:run` goal, ensure that `DB_PASSWORD` is also configured in the Maven run configuration. Environment variables defined in the standard Java run configuration are not automatically shared with Maven.

Keep local database credentials out of version control. Never commit actual passwords or configuration files containing sensitive information to the repository.

### Run the Application

Make sure MySQL is running before starting the app.

```bash
mvn clean install
mvn javafx:run
```

---

## Important Note

If the database is not running:

* The application will **not crash**
* A **fail-safe message** will notify the user to start the database

---

## Running Tests

```bash
mvn test
```

Tests cover:

* Repository layer
* Service layer

---

## Future Improvements

* User authentication system
* REST API integration
* Advanced analytics dashboard
* Cloud database support
* Notification/reminder system

---

## Learning Objectives

This project demonstrates:

* Layered architecture design
* Separation of concerns
* Database integration with JDBC
* GUI development with JavaFX
* Unit testing with JUnit

---

## License

This project is purely for academic and educational purposes.

---

## Author

**Azmine Fayeq Wassi**
BSc. in Computer Science
Faculty of Informatics
University of Debrecen
Debrecen, Hungary

---

## Acknowledgment

This project was developed as part of a thesis on **Java Application Development**, focusing on building a scalable and maintainable productivity system.
