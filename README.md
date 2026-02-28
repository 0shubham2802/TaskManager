# Task Tracker & Management API
Created by Shubham Pant
A full-featured collaborative task management backend built with **Spring Boot 3**, **PostgreSQL**, **JWT Auth**, and **WebSocket** real-time notifications — following **SOLID principles**.

---

## 🏗️ Architecture & SOLID Principles

| Principle | Applied |
|---|---|
| **SRP** | Each service class has one responsibility (AuthService, TaskService, NotificationService, etc.) |
| **OCP** | Services depend on interfaces — swap implementations without modifying controllers |
| **LSP** | All service impls are substitutable for their interfaces |
| **ISP** | Interfaces are small and focused (CommentService ≠ TaskService ≠ AuthService) |
| **DIP** | Controllers depend on service interfaces, not concrete classes |

---

## 📁 Project Structure

```
src/main/java/com/taskmanager/
├── config/             # Security, JPA, WebSocket config
├── controller/         # REST controllers (thin layer)
├── dto/
│   ├── request/        # Validated request bodies
│   └── response/       # Structured API responses
├── entity/             # JPA entities with auditing
├── enums/              # TaskStatus, TaskPriority, ProjectRole, NotificationType
├── exception/          # Custom exceptions + global handler
├── repository/         # Spring Data JPA repositories
├── security/           # JWT provider, filter, UserDetailsService, SecurityUtils
└── service/
    ├── *.java          # Service interfaces (ISP)
    └── impl/           # Service implementations
```

---

## 🚀 Quick Start

### 1. Prerequisites
- Java 17+
- PostgreSQL 14+
- Gradle 8+

### 2. Database Setup
```sql
CREATE DATABASE taskmanagerdb;
```

### 3. Configure `application.properties`
```properties
spring.datasource.url=jdbc:postgresql://localhost:5432/taskmanagerdb
spring.datasource.username=postgres
spring.datasource.password=yourpassword
```

### 4. Run
```bash
./gradlew bootRun
```

Server starts at: `http://localhost:8080`

---

## 🔑 API Reference

### Authentication
| Method | Endpoint | Description | Auth |
|--------|----------|-------------|------|
| POST | `/api/auth/register` | Register user | ❌ |
| POST | `/api/auth/login` | Login & get JWT | ❌ |
| GET | `/api/auth/me` | Get current user profile | ✅ |
| PUT | `/api/auth/me` | Update profile | ✅ |
| PUT | `/api/auth/me/password` | Change password | ✅ |
| POST | `/api/auth/me/avatar` | Upload avatar | ✅ |

### Projects
| Method | Endpoint | Description | Auth |
|--------|----------|-------------|------|
| GET | `/api/projects` | List my projects | ✅ |
| POST | `/api/projects` | Create project | ✅ |
| GET | `/api/projects/{id}` | Get project detail | ✅ Member |
| PUT | `/api/projects/{id}` | Update project | ✅ Admin |
| PATCH | `/api/projects/{id}/archive` | Archive project | ✅ Owner |
| DELETE | `/api/projects/{id}` | Delete project | ✅ Owner |
| GET | `/api/projects/{id}/stats` | Project statistics | ✅ Member |

### Project Members
| Method | Endpoint | Description | Auth |
|--------|----------|-------------|------|
| GET | `/api/projects/{id}/members` | List members | ✅ Member |
| POST | `/api/projects/{id}/members` | Invite member by email | ✅ Admin |
| PATCH | `/api/projects/{id}/members/{userId}/role` | Update role | ✅ Owner |
| DELETE | `/api/projects/{id}/members/{userId}` | Remove member | ✅ Admin |
| POST | `/api/projects/{id}/leave` | Leave project | ✅ Member |

### Tasks
| Method | Endpoint | Description | Auth |
|--------|----------|-------------|------|
| GET | `/api/projects/{id}/tasks` | List tasks (filter/sort/search/paginate) | ✅ |
| POST | `/api/projects/{id}/tasks` | Create task | ✅ |
| GET | `/api/tasks/{id}` | Get task detail | ✅ |
| PUT | `/api/tasks/{id}` | Update task | ✅ |
| DELETE | `/api/tasks/{id}` | Delete task | ✅ |
| PATCH | `/api/tasks/{id}/status` | Update status | ✅ |
| PATCH | `/api/tasks/{id}/assign` | Assign to user | ✅ |
| GET | `/api/tasks/{id}/subtasks` | Get subtasks | ✅ |
| GET | `/api/tasks/my` | My assigned tasks | ✅ |
| GET | `/api/tasks/overdue` | Overdue tasks | ✅ |
| GET | `/api/tasks/due-soon?days=7` | Tasks due soon | ✅ |

#### Task Query Parameters
```
GET /api/projects/{id}/tasks
  ?status=IN_PROGRESS
  &priority=HIGH
  &assigneeId=5
  &search=bug fix
  &page=0
  &size=20
  &sortBy=dueDate
  &sortDir=asc
```

### Comments
| Method | Endpoint | Description | Auth |
|--------|----------|-------------|------|
| GET | `/api/tasks/{id}/comments` | List comments (paginated) | ✅ |
| POST | `/api/tasks/{id}/comments` | Add comment (supports replies) | ✅ |
| PUT | `/api/tasks/{id}/comments/{cId}` | Edit comment | ✅ Author |
| DELETE | `/api/tasks/{id}/comments/{cId}` | Delete comment | ✅ Author |

### Attachments
| Method | Endpoint | Description | Auth |
|--------|----------|-------------|------|
| GET | `/api/tasks/{id}/attachments` | List attachments | ✅ |
| POST | `/api/tasks/{id}/attachments` | Upload file (multipart) | ✅ |
| GET | `/api/tasks/{id}/attachments/{aId}/download` | Download file | ✅ |
| DELETE | `/api/tasks/{id}/attachments/{aId}` | Delete attachment | ✅ Uploader |

### Notifications
| Method | Endpoint | Description | Auth |
|--------|----------|-------------|------|
| GET | `/api/notifications` | Get my notifications | ✅ |
| GET | `/api/notifications/unread-count` | Unread count | ✅ |
| PATCH | `/api/notifications/{id}/read` | Mark one as read | ✅ |
| PATCH | `/api/notifications/read-all` | Mark all as read | ✅ |

### User Search
| Method | Endpoint | Description | Auth |
|--------|----------|-------------|------|
| GET | `/api/users/search?q=john` | Search users | ✅ |

---

## 🔌 WebSocket (Real-Time Notifications)

Connect via STOMP/SockJS:

```javascript
const socket = new SockJS('http://localhost:8080/ws');
const client = Stomp.over(socket);

client.connect({ Authorization: 'Bearer <token>' }, () => {
  // Subscribe to personal notification queue
  client.subscribe('/user/queue/notifications', (msg) => {
    const notification = JSON.parse(msg.body);
    console.log('New notification:', notification);
  });
});
```

**Notification Types:** `TASK_ASSIGNED`, `TASK_UPDATED`, `TASK_COMMENTED`, `TASK_DUE_SOON`, `PROJECT_INVITE`, `MENTION`

---

## 📊 Data Models

### Task Statuses
`TODO` → `IN_PROGRESS` → `IN_REVIEW` → `DONE`  
or `BLOCKED` / `CANCELLED` at any point

### Task Priorities
`LOW` | `MEDIUM` | `HIGH` | `CRITICAL`

### Project Roles (hierarchy)
`VIEWER` < `MEMBER` < `ADMIN` < `OWNER`

---

## 🔒 Security

- **BCrypt** password hashing (strength 12)
- **JWT** tokens with configurable expiry (default 24h)
- **Role-based** project access control
- **Stateless** session management
- **CORS** configurable for frontend origins

---

## 📦 Key Dependencies

| Dependency | Version | Purpose |
|---|---|---|
| Spring Boot | 3.2.0 | Core framework |
| Spring Security | 6.x | Auth & authorization |
| Spring Data JPA | 3.x | Database ORM |
| JJWT | 0.12.3 | JWT tokens |
| Spring WebSocket | 3.x | Real-time notifications |
| PostgreSQL | 42.x | Database driver |
| Lombok | 1.18.x | Boilerplate reduction |

---

## 🧪 Sample Requests

### Register
```bash
curl -X POST http://localhost:8080/api/auth/register \
  -H "Content-Type: application/json" \
  -d '{"username":"john","email":"john@example.com","password":"password123","firstName":"John","lastName":"Doe"}'
```

### Login
```bash
curl -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"usernameOrEmail":"john","password":"password123"}'
```

### Create Project
```bash
curl -X POST http://localhost:8080/api/projects \
  -H "Authorization: Bearer <token>" \
  -H "Content-Type: application/json" \
  -d '{"name":"My Project","description":"A great project","color":"#3B82F6"}'
```

### Create Task
```bash
curl -X POST http://localhost:8080/api/projects/1/tasks \
  -H "Authorization: Bearer <token>" \
  -H "Content-Type: application/json" \
  -d '{"title":"Fix login bug","priority":"HIGH","status":"TODO","dueDate":"2026-03-15","tags":["bug","auth"]}'
```
