package com.attendx;

import com.attendx.entity.*;
import com.attendx.repository.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

import com.attendx.service.AttendanceService;
import com.attendx.dto.AttendancePercentageDTO;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
public class VerificationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private StudentRepository studentRepository;

    @Autowired
    private TeacherRepository teacherRepository;

    @Autowired
    private SubjectRepository subjectRepository;

    @Autowired
    private EnrollmentRepository enrollmentRepository;

    @Autowired
    private AttendanceSessionRepository attendanceSessionRepository;

    @Autowired
    private AttendanceRecordRepository attendanceRecordRepository;

    @Autowired
    private AttendanceService attendanceService;

    @Test
    public void testFullApplicationFlow() throws Exception {
        // 1. Verify Login Page is accessible
        mockMvc.perform(get("/login"))
                .andExpect(status().isOk())
                .andExpect(view().name("login"));

        // 2. Test Admin Login Redirection
        mockMvc.perform(post("/login")
                        .param("username", "admin")
                        .param("password", "admin123")
                        .with(SecurityMockMvcRequestPostProcessors.csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/dashboard"));

        // 3. Test Student CRUD via MockMvc (creating a student)
        mockMvc.perform(post("/admin/students/save")
                        .param("fullName", "Test Student")
                        .param("email", "student@attendx.com")
                        .param("username", "teststudent")
                        .param("enrollmentNumber", "STU1001")
                        .param("admissionNumber", "ADM1001")
                        .param("admissionYear", "2026")
                        .with(SecurityMockMvcRequestPostProcessors.user("admin").roles("ADMIN"))
                        .with(SecurityMockMvcRequestPostProcessors.csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/students"));

        // Verify Student created in DB
        Student student = studentRepository.findByEnrollmentNumber("STU1001")
                .orElseThrow(() -> new AssertionError("Student not saved"));
        assertEquals("Test Student", student.getUser().getFullName());
        assertEquals("student@attendx.com", student.getUser().getEmail());

        // 4. Test Teacher CRUD via MockMvc (creating a teacher)
        mockMvc.perform(post("/admin/teachers/save")
                        .param("fullName", "Test Teacher")
                        .param("email", "teacher@attendx.com")
                        .param("username", "testteacher")
                        .param("employeeId", "TEA1001")
                        .param("department", "Computer Science")
                        .with(SecurityMockMvcRequestPostProcessors.user("admin").roles("ADMIN"))
                        .with(SecurityMockMvcRequestPostProcessors.csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/teachers"));

        // Verify Teacher created in DB
        Teacher teacher = teacherRepository.findByEmployeeId("TEA1001")
                .orElseThrow(() -> new AssertionError("Teacher not saved"));
        assertEquals("Test Teacher", teacher.getUser().getFullName());
        assertEquals("Computer Science", teacher.getDepartment());

        // 5. Test Subject CRUD via MockMvc (creating a subject)
        mockMvc.perform(post("/admin/subjects/save")
                        .param("code", "CS201")
                        .param("name", "Data Structures")
                        .param("credits", "4")
                        .param("description", "Fundamental data structures")
                        .with(SecurityMockMvcRequestPostProcessors.user("admin").roles("ADMIN"))
                        .with(SecurityMockMvcRequestPostProcessors.csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/subjects"));

        // Verify Subject created in DB
        Subject subject = subjectRepository.findByCode("CS201")
                .orElseThrow(() -> new AssertionError("Subject not saved"));
        assertEquals("Data Structures", subject.getName());

        // Associate teacher to subject
        teacher.getSubjects().add(subject);
        teacherRepository.save(teacher);

        // 6. Test Enrollment via MockMvc (enrolling student in subject)
        mockMvc.perform(post("/admin/subjects/enroll")
                        .param("studentId", student.getId().toString())
                        .param("subjectId", subject.getId().toString())
                        .with(SecurityMockMvcRequestPostProcessors.user("admin").roles("ADMIN"))
                        .with(SecurityMockMvcRequestPostProcessors.csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/subjects"));

        // Verify Enrollment in DB
        assertTrue(enrollmentRepository.findByStudentAndSubject(student, subject).isPresent());

        // 7. Test Attendance Session Creation & Marking Flow
        // Mock get to create session
        mockMvc.perform(get("/teacher/attendance/mark")
                        .param("subjectId", subject.getId().toString())
                        .param("sessionDate", LocalDate.now().toString())
                        .param("remarks", "Data Structures Session 1")
                        .with(SecurityMockMvcRequestPostProcessors.user("testteacher").roles("TEACHER")))
                .andExpect(status().isOk())
                .andExpect(view().name("teacher/attendance_mark"));

        // Verify session was created
        AttendanceSession session = attendanceSessionRepository.findBySubject(subject).get(0);
        assertNotNull(session);
        assertEquals(LocalDate.now(), session.getSessionDate());

        // Submit marked attendance (bulk save)
        mockMvc.perform(post("/teacher/attendance/save")
                        .param("sessionId", session.getId().toString())
                        .param("studentIds", student.getId().toString())
                        .param("statuses", "PRESENT")
                        .param("notes", "Attended class")
                        .with(SecurityMockMvcRequestPostProcessors.user("testteacher").roles("TEACHER"))
                        .with(SecurityMockMvcRequestPostProcessors.csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/teacher/dashboard"));

        // Verify attendance record exists in DB
        AttendanceRecord record = attendanceRecordRepository.findByAttendanceSessionAndStudent(session, student)
                .orElseThrow(() -> new AssertionError("Attendance record not saved"));
        assertEquals(AttendanceRecord.AttendanceStatus.PRESENT, record.getStatus());
        assertEquals("Attended class", record.getNotes());

        // 8. Test Student Login & Dashboard / Attendance Views
        mockMvc.perform(get("/student/dashboard")
                        .with(SecurityMockMvcRequestPostProcessors.user("teststudent").roles("STUDENT")))
                .andExpect(status().isOk())
                .andExpect(view().name("student/dashboard"))
                .andExpect(model().attributeExists("username"))
                .andExpect(model().attribute("enrolledSubjectsCount", 1));

        mockMvc.perform(get("/student/attendance")
                        .with(SecurityMockMvcRequestPostProcessors.user("teststudent").roles("STUDENT")))
                .andExpect(status().isOk())
                .andExpect(view().name("student/attendance"))
                .andExpect(model().attributeExists("percentages"))
                .andExpect(model().attributeExists("records"));
    }

    @Test
    public void testEnhancedFeatures() throws Exception {
        // 1. Verify Admin Dashboard stats and charts attributes exist
        mockMvc.perform(get("/admin/dashboard")
                        .with(SecurityMockMvcRequestPostProcessors.user("admin").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(view().name("admin/dashboard"))
                .andExpect(model().attributeExists("totalStudents"))
                .andExpect(model().attributeExists("totalTeachers"))
                .andExpect(model().attributeExists("totalSubjects"))
                .andExpect(model().attributeExists("totalRecords"))
                .andExpect(model().attributeExists("below75Count"))
                .andExpect(model().attributeExists("avgAttendance"))
                .andExpect(model().attributeExists("presentCount"))
                .andExpect(model().attributeExists("absentCount"))
                .andExpect(model().attributeExists("subjectNames"))
                .andExpect(model().attributeExists("subjectPercentages"));

        // 2. Verify Shortage Report is accessible
        mockMvc.perform(get("/admin/shortage-report")
                        .with(SecurityMockMvcRequestPostProcessors.user("admin").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(view().name("admin/shortage_report"))
                .andExpect(model().attributeExists("shortageList"));

        // Verify Attendance History is accessible
        mockMvc.perform(get("/admin/attendance-history")
                        .with(SecurityMockMvcRequestPostProcessors.user("admin").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(view().name("admin/attendance_history"))
                .andExpect(model().attributeExists("records"))
                .andExpect(model().attributeExists("attendancePercentage"))
                .andExpect(model().attributeExists("attendancePercentageVal"));

        // Verify Teacher Session History is accessible
        mockMvc.perform(get("/teacher/sessions")
                        .with(SecurityMockMvcRequestPostProcessors.user("teacher").roles("TEACHER")))
                .andExpect(status().isOk())
                .andExpect(view().name("teacher/sessions"))
                .andExpect(model().attributeExists("sessions"))
                .andExpect(model().attributeExists("username"));

        // 3. Verify CSV Export Content Types
        mockMvc.perform(get("/admin/students/export-csv")
                        .with(SecurityMockMvcRequestPostProcessors.user("admin").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(content().contentType("text/csv"));

        mockMvc.perform(get("/admin/attendance/export-csv")
                        .with(SecurityMockMvcRequestPostProcessors.user("admin").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(content().contentType("text/csv"));

        mockMvc.perform(get("/admin/shortage-report/export-csv")
                        .with(SecurityMockMvcRequestPostProcessors.user("admin").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(content().contentType("text/csv"));

        // 4. Verify Indian names and target attendance distribution
        List<Student> students = studentRepository.findAll();
        assertEquals(25, students.size());

        List<Teacher> teachers = teacherRepository.findAll();
        assertEquals(5, teachers.size());

        int count92to98 = 0;
        int count85to91 = 0;
        int count75to84 = 0;
        int countBelow75 = 0;
        int countBelow70 = 0;
        int count70to74 = 0;

        for (Student s : students) {
            AttendancePercentageDTO pct = attendanceService.calculateOverallAttendancePercentage(s.getId());
            double val = pct.getAttendancePercentage();

            if (val >= 92.0 && val <= 98.0) {
                count92to98++;
            } else if (val >= 85.0 && val <= 91.0) {
                count85to91++;
            } else if (val >= 75.0 && val <= 84.0) {
                count75to84++;
            } else if (val < 75.0) {
                countBelow75++;
                if (val < 70.0) {
                    countBelow70++;
                } else if (val >= 70.0 && val <= 74.0) {
                    count70to74++;
                }
            }
        }

        // Verify the exact counts match the distribution specifications
        assertEquals(2, count92to98, "Should have 2 students with 92%-98% attendance");
        assertEquals(10, count85to91, "Should have 10 students with 85%-91% attendance");
        assertEquals(7, count75to84, "Should have 7 students with 75%-84% attendance");
        assertEquals(6, countBelow75, "Should have 6 students below 75% attendance");
        assertTrue(countBelow70 >= 4, "Should have at least 4 students below 70% attendance");
        assertTrue(count70to74 >= 2, "Should have at least 2 students between 70% and 74% attendance");

        // 5. Verify showcase students details, login, and calculators
        // Akhil Kumar (95-98%)
        MvcResult resAkhil = mockMvc.perform(get("/student/dashboard")
                        .with(SecurityMockMvcRequestPostProcessors.user("student").roles("STUDENT")))
                .andExpect(status().isOk())
                .andExpect(model().attribute("calculatorType", "safe"))
                .andExpect(model().attributeExists("safeMissedClasses"))
                .andReturn();
        double pctAkhil = (Double) resAkhil.getModelAndView().getModel().get("overallPct");
        assertTrue(pctAkhil >= 95.0 && pctAkhil <= 98.0, "Akhil Kumar attendance should be 95-98% but was " + pctAkhil);

        // Varun K (75-79%)
        MvcResult resVarun = mockMvc.perform(get("/student/dashboard")
                        .with(SecurityMockMvcRequestPostProcessors.user("student21").roles("STUDENT")))
                .andExpect(status().isOk())
                .andExpect(model().attribute("calculatorType", "safe"))
                .andExpect(model().attributeExists("safeMissedClasses"))
                .andReturn();
        double pctVarun = (Double) resVarun.getModelAndView().getModel().get("overallPct");
        assertTrue(pctVarun >= 75.0 && pctVarun <= 79.0, "Varun K attendance should be 75-79% but was " + pctVarun);

        // Rohith Kumar (60-69%)
        MvcResult resRohith = mockMvc.perform(get("/student/dashboard")
                        .with(SecurityMockMvcRequestPostProcessors.user("student3").roles("STUDENT")))
                .andExpect(status().isOk())
                .andExpect(model().attribute("calculatorType", "shortage"))
                .andExpect(model().attributeExists("consecutiveClasses"))
                .andReturn();
        double pctRohith = (Double) resRohith.getModelAndView().getModel().get("overallPct");
        assertTrue(pctRohith >= 60.0 && pctRohith <= 69.0, "Rohith Kumar attendance should be 60-69% but was " + pctRohith);

        // 6. Verify Student Timetable page is accessible
        mockMvc.perform(get("/student/timetable")
                        .with(SecurityMockMvcRequestPostProcessors.user("student").roles("STUDENT")))
                .andExpect(status().isOk())
                .andExpect(view().name("student/timetable"))
                .andExpect(model().attributeExists("username"))
                .andExpect(model().attributeExists("student"));
    }
}
