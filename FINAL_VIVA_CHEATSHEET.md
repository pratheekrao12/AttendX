# AttendX Final Viva Cheatsheet (Strict Code Audit)

This document contains only information verified directly from the current codebase of the **AttendX** project. Use this cheatsheet for quick reference during evaluations and code defense.

---

## 1. Verified Class Names & Architectural Components

### Entities (`com.attendx.entity`)
1.  **[User.java](file:///c:/Users/prath/OneDrive/Desktop/AttendX/src/main/java/com/attendx/entity/User.java)**: Represents the core security user.
    *   *Fields*: `id`, `username`, `email`, `passwordHash`, `fullName`, `enabled`, `roles` (Many-to-Many), `createdAt`, `updatedAt`.
2.  **[Role.java](file:///c:/Users/prath/OneDrive/Desktop/AttendX/src/main/java/com/attendx/entity/Role.java)**: Represents security roles.
    *   *Fields*: `id`, `name` (Enum: `ADMIN`, `TEACHER`, `STUDENT`), `description`.
3.  **[Student.java](file:///c:/Users/prath/OneDrive/Desktop/AttendX/src/main/java/com/attendx/entity/Student.java)**: Extends user profiles with student metadata.
    *   *Fields*: `id`, `user` (One-to-One mapping to `User`), `enrollmentNumber` (stores USN), `admissionNumber`, `admissionYear`, `enrollments` (One-to-Many), `attendanceRecords` (One-to-Many), `createdAt`.
4.  **[Teacher.java](file:///c:/Users/prath/OneDrive/Desktop/AttendX/src/main/java/com/attendx/entity/Teacher.java)**: Extends user profiles with teacher metadata.
    *   *Fields*: `id`, `user` (One-to-One mapping to `User`), `employeeId`, `department`, `subjects` (Many-to-Many), `attendanceSessions` (One-to-Many), `attendanceRecords` (One-to-Many), `createdAt`.
5.  **[Subject.java](file:///c:/Users/prath/OneDrive/Desktop/AttendX/src/main/java/com/attendx/entity/Subject.java)**: Represents courses.
    *   *Fields*: `id`, `code` (CS101-CS105), `name`, `description`, `credits`, `teachers` (Many-to-Many mapped by `subjects`), `enrollments` (One-to-Many), `attendanceSessions` (One-to-Many), `attendanceRecords` (One-to-Many), `createdAt`.
6.  **[Enrollment.java](file:///c:/Users/prath/OneDrive/Desktop/AttendX/src/main/java/com/attendx/entity/Enrollment.java)**: Maps student registrations in subjects.
    *   *Fields*: `id`, `student` (Many-to-One), `subject` (Many-to-One), `enrolledOn`, `createdAt`.
7.  **[AttendanceSession.java](file:///c:/Users/prath/OneDrive/Desktop/AttendX/src/main/java/com/attendx/entity/AttendanceSession.java)**: Tracks individual classes conducted.
    *   *Fields*: `id`, `subject` (Many-to-One), `teacher` (Many-to-One), `sessionDate`, `remarks`, `attendanceRecords` (One-to-Many), `createdAt`.
8.  **[AttendanceRecord.java](file:///c:/Users/prath/OneDrive/Desktop/AttendX/src/main/java/com/attendx/entity/AttendanceRecord.java)**: Individual student attendance markings.
    *   *Fields*: `id`, `attendanceSession` (Many-to-One), `student` (Many-to-One), `subject` (Many-to-One), `teacher` (Many-to-One), `status` (Enum: `PRESENT`, `ABSENT`, `LATE`, `EXCUSED`), `notes`, `markedAt`, `updatedAt`.

### Repositories (`com.attendx.repository`)
*   `UserRepository.java`
*   `RoleRepository.java`
*   `StudentRepository.java`
*   `TeacherRepository.java`
*   `SubjectRepository.java`
*   `EnrollmentRepository.java`
*   `AttendanceSessionRepository.java`
*   `AttendanceRecordRepository.java`
*   *(All repository interfaces extend `JpaRepository`)*

### Services (`com.attendx.service`)
*   `UserService.java`
*   `StudentService.java`
*   `TeacherService.java`
*   `SubjectService.java`
*   `EnrollmentService.java`
*   `AttendanceService.java`

### Controllers (`com.attendx.controller`)
*   `LoginController.java`
*   `AdminController.java`
*   `TeacherController.java`
*   `StudentController.java`
*   `HealthController.java`

---

## 2. Actual URL Mappings

| Endpoint | HTTP Method | Controller Class | Description |
| :--- | :--- | :--- | :--- |
| `/login` | GET | `LoginController` | Displays login interface |
| `/dashboard` | GET | `LoginController` | Identifies active security role and performs redirects |
| `/admin/dashboard` | GET | `AdminController` | Admin landing page showing stats and Chart.js analytics |
| `/admin/attendance-history` | GET | `AdminController` | Filterable directory log mapping |
| `/admin/shortage-report` | GET | `AdminController` | Sortable exam detention lists |
| `/admin/students/export-csv` | GET | `AdminController` | Downloads students directory log |
| `/admin/attendance/export-csv` | GET | `AdminController` | Downloads full database check-in history |
| `/admin/shortage-report/export-csv`| GET | `AdminController` | Downloads shortage detention list |
| `/admin/students` | GET | `AdminController` | Lists students directory |
| `/admin/students/new` | GET | `AdminController` | Renders form to create student profile |
| `/admin/students/edit/{id}` | GET | `AdminController` | Renders form to edit student profile |
| `/admin/students/save` | POST | `AdminController` | Creates or updates student records |
| `/admin/students/delete/{id}` | GET | `AdminController` | Deletes student and cascaded records |
| `/admin/teachers` | GET | `AdminController` | Lists teachers directory |
| `/admin/teachers/new` | GET | `AdminController` | Renders form to create teacher profile |
| `/admin/teachers/edit/{id}` | GET | `AdminController` | Renders form to edit teacher profile |
| `/admin/teachers/save` | POST | `AdminController` | Creates or updates teacher records |
| `/admin/teachers/delete/{id}` | GET | `AdminController` | Deletes teacher records |
| `/admin/subjects` | GET | `AdminController` | Lists subjects directory |
| `/admin/subjects/new` | GET | `AdminController` | Renders form to create subject |
| `/admin/subjects/edit/{id}` | GET | `AdminController` | Renders form to edit subject |
| `/admin/subjects/save` | POST | `AdminController` | Creates or updates subject records |
| `/admin/subjects/delete/{id}` | GET | `AdminController` | Deletes subject records |
| `/admin/subjects/enroll` | GET | `AdminController` | Renders student enrollment form |
| `/admin/subjects/enroll` | POST | `AdminController` | Enrolls student into subject |
| `/admin/subjects/unenroll/{studentId}/{subjectId}` | GET | `AdminController` | Unenrolls student from subject |
| `/teacher/dashboard` | GET | `TeacherController` | Faculty landing page showing pending rosters |
| `/teacher/subjects` | GET | `TeacherController` | Renders assigned courses |
| `/teacher/attendance` | GET | `TeacherController` | Renders roster selection form |
| `/teacher/attendance/mark` | GET | `TeacherController` | Renders bulk checklist interface for session marking |
| `/teacher/attendance/save` | POST | `TeacherController` | Validates and saves bulk check-in logs |
| `/teacher/sessions` | GET | `TeacherController` | Renders conducted sessions logs |
| `/teacher/sessions/{id}/records` | GET | `TeacherController` | Shows attendance details of a session |
| `/student/dashboard` | GET | `StudentController` | Student landing page showing calculator widgets |
| `/student/timetable` | GET | `StudentController` | Renders weekly schedule template |
| `/student/subjects` | GET | `StudentController` | Lists enrolled subjects |
| `/student/attendance` | GET | `StudentController` | Renders detailed attendance log timeline |
| `/api/health` | GET | `HealthController` | Health check endpoint (JSON status) |

---

## 3. Seeded Login Credentials (Database Initializer)

Configured inside **[DatabaseInitializer.java](file:///c:/Users/prath/OneDrive/Desktop/AttendX/src/main/java/com/attendx/config/DatabaseInitializer.java)**. All passwords are encrypted using `BCryptPasswordEncoder`.

*   **System Administrator**:
    *   Username: `admin`
    *   Password: `admin123`
*   **Faculty Members (Teachers)**:
    *   Usernames: `teacher` (Yogitha R), `teacher2` (Shwetha S), `teacher3` (Kavya N), `teacher4` (Manjula K), `teacher5` (Priyanka M)
    *   Password: `password` (for all teachers)
*   **Showcase Students**:
    1.  **Akhil Kumar** (Index 0): Username `student` | Password `password` (Standing: **97.0%** Excellent)
    2.  **Varun K** (Index 20): Username `student21` | Password `password` (Standing: **77.0%** Safe / Near Threshold Warning)
    3.  **Rohith Kumar** (Index 2): Username `student3` | Password `password` (Standing: **65.0%** Warning / Critical Warning Alert)

---

## 4. Timetable & Calculator Logic

### Weekly Class Timetable (ISE 4th Semester)
Defined statically inside **[timetable.html](file:///c:/Users/prath/OneDrive/Desktop/AttendX/src/main/resources/templates/student/timetable.html)**. Covers 6 daily periods for subjects:
*   **CS101**: Java Programming (Teacher: Yogitha R)
*   **CS102**: Data Structures (Teacher: Shwetha S)
*   **CS103**: DBMS (Teacher: Kavya N)
*   **CS104**: Operating Systems (Teacher: Manjula K)
*   **CS105**: Computer Networks (Teacher: Priyanka M)
*   *Scheduled Breaks*: Short Break (11:00 AM - 11:15 AM) and Lunch Break (01:15 PM - 02:00 PM) are integrated.

### Calculator Formulas
Calculated in **[StudentController.java](file:///c:/Users/prath/OneDrive/Desktop/AttendX/src/main/java/com/attendx/controller/StudentController.java)** based on overall attendance params (present count $P$, total classes $T$):

1.  **Safe Leave Calculator** (Overall Attendance Percentage $\ge 75\%$):
    *   Determines maximum number of classes ($Y$) a student can miss while remaining above the $75\%$ threshold:
        $$Y = \max(0, \lfloor \frac{4P - 3T}{3} \rfloor)$$
    *   *Java Implementation*: `long safeMissedClasses = Math.max(0, (4 * presentCount - 3 * totalCount) / 3);`
2.  **Attendance Recovery Calculator** (Overall Attendance Percentage $< 75\%$):
    *   Determines minimum number of consecutive classes ($X$) a student must attend to reach the $75\%$ threshold:
        $$X = \max(0, 3T - 4P)$$
    *   *Java Implementation*: `long consecutiveClasses = Math.max(0, 3 * totalCount - 4 * presentCount);`

---

## 5. Attendance Shortage Logic & Badges

### 4-Tier Attendance Status Badges (UI View Rendering)
Calculated directly inside Thymeleaf templates (`dashboard.html`, `shortage_report.html`, `attendance_history.html`):
*   **Excellent** (Green Badge): Attendance $\ge 85.0\%$
*   **Safe** (Blue Badge): Attendance $75.0\% - 84.9\%$
*   **Warning** (Orange Badge): Attendance $65.0\% - 74.9\%$
*   **Critical** (Red Badge): Attendance $< 65.0\%$

### Backend Status Classifications (DTO Definition)
Derived in constructor of **[AttendancePercentageDTO.java](file:///c:/Users/prath/OneDrive/Desktop/AttendX/src/main/java/com/attendx/dto/AttendancePercentageDTO.java)**:
*   `status = "Excellent"`: Attendance $\ge 90.0\%$
*   `status = "Good Standing"`: Attendance $\ge 75.0\%$ and $< 90.0\%$
*   `status = "At Risk"`: Attendance $< 75.0\%$
*   `isShortage = true`: Attendance $< 75.0\%$

### Dashboard Warning Alert Banners
Displayed dynamically at the top of the Student Dashboard based on overall attendance percentage (`overallPct`):
1.  **Critical Attendance Warning** (Red Alert):
    *   *Condition*: `overallPct < 70.0`
    *   *Message*: `"Your overall attendance is extremely low at... This is a Critical Shortage. Please report to the department head immediately..."`
2.  **Attendance Shortage Alert** (Yellow Alert):
    *   *Condition*: `overallPct >= 70.0` and `overallPct < 75.0`
    *   *Message*: `"Your overall attendance is..., which is below the mandatory 75% threshold. You are currently ineligible for exams. Contact your instructors..."`
3.  **Attendance Warning (Near Threshold)** (Blue Alert):
    *   *Condition*: `overallPct >= 75.0` and `overallPct < 80.0`
    *   *Message*: `"Your overall attendance is... While you are currently above the shortage threshold, you are in the Warning Zone. Keep attending..."`

---

## 6. Functional Audit & Limitations

### 1. Features That Are Fully Working
*   **Role-Based Access Control (RBAC)**: Secure authentication and path restrictions.
*   **Dynamic Visualizations**: Chart.js displays real-time attendance status pie charts and subject-average bar charts.
*   **Roster Audits**: Shortage lists sorted client-side, exported as CSV, or generated as print-ready PDF reports.
*   **Bulk Attendance Marking**: Teachers can mark full checklists with customized statuses and notes in one submit.
*   **Filterable Logs Directory**: Admins can query full database check-in histories, filtering by student, subject, and date range.
*   **Interactive Calculators**: Real-time recovery and safe leave calculators shown on student dashboards.
*   **ISE 4th Semester Timetable**: Personalized student calendar view.

### 2. Features That Partially Work
*   **Profile CRUD**: Admin can dynamically add/edit/delete students, teachers, and subjects. However, since the database is in-memory H2, these updates only persist until Tomcat is restarted.

### 3. Known Bugs
*   **Database Reset Limitation**: The H2 database configuration runs in-memory (`jdbc:h2:mem:attendx`), meaning all custom changes (marked rosters, student updates) are reset to default seeded data upon Tomcat restart.

---

## 7. Live Presentation Demo Flow

1.  **Step 1: Admin Dashboard (`admin` / `admin123`)**
    *   Point out the aggregated dashboard metrics: 25 students, 5 teachers, 5 subjects, and overall database average attendance (**~81.7%**).
    *   Scroll down to show the two Chart.js visual charts (Status Ratios and Course Averages).
2.  **Step 2: Shortage Listing & Audits**
    *   Navigate to **Attendance Shortage** report. Point out **Rohith Kumar** (65.0%) listed as warning. Show client-side sorting by clicking the "Attendance %" column header.
    *   Click **Export CSV** to download `attendance_shortage_report.csv`.
    *   Click **Print Report (PDF)** to show the print-ready stylesheet (sidebar hidden, full page width).
3.  **Step 3: Teacher Sessions Log (`teacher` / `password`)**
    *   Logout and login as teacher `teacher` (Yogitha R).
    *   Navigate to **Session History** to show details of conducted classes (session date, subject, total students, and present/absent/late counts) displaying cleanly with no whitelabel errors.
4.  **Step 4: Student Warnings & Calculators**
    *   **Student 1 (Akhil Kumar - `student`)**: Overall standing **97.0%**, Excellent green badge, Safe standing calculator showing safe leaves.
    *   **Student 2 (Varun K - `student21`)**: Overall standing **77.0%**, Safe blue badge, blue banner warning about being in the "Warning Zone (Near Threshold)".
    *   **Student 3 (Rohith Kumar - `student3`)**: Overall standing **65.0%**, Warning orange badge, red banner "Critical Attendance Warning", and recovery calculator indicating consecutive classes needed to cross 75%.
    *   Click **My Timetable** to show the semester schedule.

---

## 8. Top 20 Viva Questions (Directly Based on Code)

#### 1. What is the database dialect used in the project?
Configured in `application.yml` under `spring.jpa.database-platform: org.hibernate.dialect.H2Dialect`. This tells Hibernate to generate database queries compatible with H2.

#### 2. How did you secure application paths based on roles?
Inside `SecurityConfig.java` using a `SecurityFilterChain` bean:
*   `/admin/**` requires `hasRole("ADMIN")`
*   `/teacher/**` requires `hasRole("TEACHER")`
*   `/student/**` requires `hasRole("STUDENT")`
*   `permitAll()` is configured for static resources (`/css/**`, `/js/**`, `/images/**`) and `/login`.

#### 3. How does Spring Security authenticate users?
A `DaoAuthenticationProvider` bean is configured in `SecurityConfig.java`. It fetches user details from the database using our custom `CustomUserDetailsService` and compares entered credentials with hashed values in the `User` entity using `BCryptPasswordEncoder`.

#### 4. Where is the redirection after a successful login handled?
In `SecurityConfig.java`, form login is configured with `.defaultSuccessUrl("/dashboard", true)`. This hits the `/dashboard` endpoint in `LoginController.java`, which reads the authenticated roles and redirects to `/admin/dashboard`, `/teacher/dashboard`, or `/student/dashboard`.

#### 5. Why did you rename the loop variable in `sessions.html`?
Thymeleaf reserve `${session}` to access the servlet `HttpSession` object. Reusing `session` as a loop variable caused Thymeleaf to shadow the keyword and search for the loop ID in the servlet context, causing binding failures. Renaming it to `sess` resolved this variable shadowing.

#### 6. What is the role of the `DatabaseInitializer` class?
It implements Spring Boot's `CommandLineRunner` interface. Its `@Transactional run()` method executes automatically on startup, seeding security roles, a default admin, 5 teachers, 5 subjects, 25 students, and generating 30 days of deterministic attendance history.

#### 7. How does the print layout page hide sidebars?
In `shortage_report.html`, a print-specific CSS media query is defined:
```css
@media print {
    .sidebar { display: none; }
    .main-content { margin-left: 0; max-width: 100%; }
}
```
This hides sidebar elements and stretches the shortage table to full width for printing.

#### 8. How did you resolve Hibernate recursion in `toString()`?
Bidirectional relationships (like `Subject` mapping to many `teachers` and `Teacher` mapping to many `subjects`) cause Lombok's autogenerated `toString()` or `hashCode()` to trigger infinite recursion. This was fixed by placing `@lombok.ToString.Exclude` and `@lombok.EqualsAndHashCode.Exclude` on the collection fields.

#### 9. Why did you pass `attendancePercentageVal` to `attendance_history.html`?
To perform conditional styling comparison in Thymeleaf (e.g. `attendancePercentageVal < 75.0`), passing a formatted String (like `"72.5%"`) caused SpEL parsing errors. Passing it as a raw double value resolved this.

#### 10. How is CSV export handled on the backend?
Endpoints like `/admin/attendance/export-csv` in `AdminController.java` set the response content-type to `text/csv` and set the `Content-Disposition` header to `attachment; filename=...`. Data is written directly to the servlet output stream using `response.getWriter()`.

#### 11. What JPA cascading type did you use for Student deletions?
In `Student.java`, `enrollments` and `attendanceRecords` collections are mapped with `cascade = CascadeType.ALL, orphanRemoval = true`. Deleting a student automatically removes all their enrollment records and attendance markings.

#### 12. Why are you using Constructor Injection instead of `@Autowired`?
Lombok's `@RequiredArgsConstructor` generates a constructor for all `final` fields. Spring automatically resolves these dependencies at startup. It is cleaner, facilitates testing with mocks, and ensures dependencies are immutable.

#### 13. What is the difference between `@Entity` and `@Table`?
*   `@Entity` registers the class as a JPA entity.
*   `@Table` defines physical table details (like table name, indices, and constraints) in the relational schema.

#### 14. What Enum did you use for attendance statuses?
`AttendanceRecord.AttendanceStatus` with enum values: `PRESENT`, `ABSENT`, `LATE`, `EXCUSED`.

#### 15. How are subject averages calculated for the bar chart?
In `AdminController.java`, we fetch all attendance records, group them by subject, and calculate the ratio:
`double pct = (double) present / total * 100`. These averages are passed as lists to feed the Chart.js dataset.

#### 16. What is the purpose of `@EnableMethodSecurity`?
It enables Spring Security's method-level security, permitting annotations like `@PreAuthorize` or `@Secured` directly on service methods or controllers.

#### 17. How does Thymeleaf render fragments?
We define fragments inside [sidebar_fragments.html](file:///c:/Users/prath/OneDrive/Desktop/AttendX/src/main/resources/templates/layouts/sidebar_fragments.html) using `th:fragment="fragment-name"`. We reference them in other pages using `th:replace="~{layouts/sidebar_fragments :: fragment-name}"`.

#### 18. Where are CSS files located?
Under the `src/main/resources/static/css/` directory.

#### 19. How did you fetch the logged-in user details?
Using `SecurityContextHolder.getContext().getAuthentication().getName()`, which returns the username string. We then query the `UserRepository` to retrieve the database user profile.

#### 20. What is the build compiler version configured in POM?
In `pom.xml`, Java source and target versions are configured to version `17`.
