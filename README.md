# Distributed Attendance Management System
### Using Java RMI and Multithreading

**University:** Varendra University  
**Department:** Department of Computer Science and Engineering  
**Course:** CSE 434 — Parallel Processing and Distributed System Lab

---

## Introduction

This project implements a **Distributed Attendance Management System** where multiple faculty members can simultaneously connect to a central server to record and retrieve student attendance information. The system uses **Java RMI** (Remote Method Invocation) for transparent distributed communication, **Java Swing** for professional graphical interfaces, and **ConcurrentHashMap** with atomic operations for thread-safe concurrent access to shared server-side data. For demonstration purposes, two student records are preloaded on server startup: **223311232** and **223311215**.

---

## Features

- ✅ **Remote Attendance Marking** — Mark students Present or Absent from any connected client
- ✅ **Attendance History** — View complete timestamped attendance history for any student
- ✅ **Attendance Percentage** — Calculate and display attendance percentage on demand
- ✅ **View All Records** — Retrieve all student records sorted alphabetically
- ✅ **Multiple Simultaneous Clients** — Thread-safe concurrent access from unlimited faculty clients
- ✅ **Preloaded Sample Data** — Two students (223311232 and 223311215) are preloaded on server startup
- ✅ **Auto-create New Students** — Unrecognised student IDs automatically create new records
- ✅ **Real-time Server Log** — Live request log in the server GUI showing client IP, student, status, and time
- ✅ **Connected Client Counter** — Real-time count of active connections on the server GUI
- ✅ **Graceful Shutdown** — Clean unbind and unexport of the remote object on shutdown

---

## Technologies Used

| Technology | Purpose |
|---|---|
| Java 25 LTS | Core programming language |
| Java RMI | Remote method invocation for distributed communication |
| `ConcurrentHashMap` | Thread-safe in-memory attendance database |
| `AtomicInteger` | Lock-free connected-client counter |
| `SwingWorker` | Non-blocking RMI calls from client GUI |
| Java Swing | GUI for both server monitor and client interface |
| `java.io.Serializable` | Model class serialization for RMI transport |
| `LocateRegistry` | Programmatic RMI registry creation |

---

## Java Version

```
Java 25.0.2 LTS
```

No external libraries, frameworks, or build tools are required.  
Compiles with standard `javac` and runs with standard `java`.

---

## Project Structure

```
AttendanceManagementSystem/
│
├── src/
│   └── attendance/
│       ├── client/
│       │   ├── AttendanceClient.java    ← RMI lookup and method delegation
│       │   └── ClientGUI.java           ← Faculty Swing client interface
│       │
│       ├── model/
│       │   └── StudentAttendance.java   ← Serializable data model
│       │
│       ├── remote/
│       │   └── AttendanceService.java   ← Remote interface (shared contract)
│       │
│       ├── server/
│       │   ├── AttendanceServer.java    ← Server entry point
│       │   ├── AttendanceServiceImpl.java ← Remote object implementation
│       │   └── ServerGUI.java           ← Server monitor Swing interface
│       │
│       └── util/
│           ├── Constants.java           ← Centralized configuration constants
│           └── Logger.java              ← Timestamped logging utility
│
├── out/                                 ← Compiled .class files (created on build)
│
└── README.md
```

---

## Package Structure

| Package | Classes | Role |
|---|---|---|
| `attendance.util` | `Constants`, `Logger` | Shared utilities — no dependencies |
| `attendance.model` | `StudentAttendance` | Data model — known to both client and server |
| `attendance.remote` | `AttendanceService` | Remote interface — shared contract |
| `attendance.server` | `AttendanceServiceImpl`, `AttendanceServer`, `ServerGUI` | Server-side only |
| `attendance.client` | `AttendanceClient`, `ClientGUI` | Client-side only |

---

## Installation

### Prerequisites
- Java 25 JDK installed
- `JAVA_HOME` environment variable set to JDK directory
- `%JAVA_HOME%\bin` (Windows) or `$JAVA_HOME/bin` (Linux/macOS) on `PATH`

### Verify installation
```
java --version
javac --version
```

---

## Compilation

### Navigate to the project root
```cmd
cd d:\cse434_project\AttendanceManagementSystem
```

### Create output directory
```cmd
mkdir out
```

### Windows Command Prompt — Primary method
```cmd
javac -d out -sourcepath src src\attendance\server\AttendanceServer.java src\attendance\client\ClientGUI.java
```

### PowerShell
```powershell
$sources = Get-ChildItem -Path src -Recurse -Filter "*.java" | Select-Object -ExpandProperty FullName
javac -d out $sources
```

### Linux / macOS
```bash
mkdir -p out
find src -name "*.java" | xargs javac -d out
```

---

## Running the Project

> [!IMPORTANT]
> The RMI registry is started **automatically** by the server. Do **NOT** run `rmiregistry` separately.

### Step 1 — Start the Server (Terminal 1)
```cmd
java -cp out attendance.server.AttendanceServer
```
The `ServerGUI` window opens. Wait for status to show **● RUNNING**.

### Step 2 — Start Client(s) (Terminal 2, 3, ...)
```cmd
java -cp out attendance.client.ClientGUI
```

### Step 3 — Connect each client
1. The `Server IP` field defaults to `localhost`
2. Click **Connect**
3. Status changes to **● Connected**
4. Action buttons become enabled

---

## Preloaded Sample Data

| Student ID | Present | Absent | Attendance % |
|---|---|---|---|
| 223311232 | 8 | 2 | 80.00% |
| 223311215 | 9 | 1 | 90.00% |

---

## Screenshots

Take and attach the following screenshots for your lab report:

1. **Project Folder Structure** — Show all 9 `.java` files in their packages
2. **Server Running** — ServerGUI with ● RUNNING status and startup log
3. **Client Connected** — ClientGUI with ● Connected status and welcome message
4. **Mark Attendance** — ClientGUI output after marking 223311232 as Present
5. **Attendance History** — ClientGUI showing full history for 223311232
6. **Attendance Percentage** — ClientGUI showing percentage report for 223311215
7. **View All Records** — ClientGUI showing all 2 preloaded student records (223311215 and 223311232)
8. **Multiple Clients** — Two ClientGUI windows connected simultaneously
9. **Server Log with Requests** — ServerGUI log showing multiple [INFO] blocks
10. **Server Shutdown** — ServerGUI with ● STOPPED status after shutdown

---

## Future Improvements

- Persistent storage using a database (MySQL, SQLite)
- User authentication for faculty login
- Encrypted RMI communication (SSL/TLS)
- Export attendance report to PDF/CSV
- Automatic low-attendance alerts
- Web-based client interface using REST API

---

## Author Information

**University:** Varendra University  
**Department:** Computer Science and Engineering  
**Course:** CSE 434 — Parallel Processing and Distributed System Lab  
**Project Title:** Distributed Attendance Management System using Java RMI and Multithreading
