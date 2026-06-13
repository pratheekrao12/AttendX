package com.attendx.config;

import com.attendx.entity.*;
import com.attendx.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;

@Component
@RequiredArgsConstructor
public class DatabaseInitializer implements CommandLineRunner {

    private final RoleRepository roleRepository;
    private final UserRepository userRepository;
    private final StudentRepository studentRepository;
    private final TeacherRepository teacherRepository;
    private final SubjectRepository subjectRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final AttendanceSessionRepository attendanceSessionRepository;
    private final AttendanceRecordRepository attendanceRecordRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    @Transactional
    public void run(String... args) throws Exception {
        // 1. Initialize Roles
        initializeRole(Role.RoleName.ADMIN, "Administrator Role");
        initializeRole(Role.RoleName.TEACHER, "Teacher/Faculty Role");
        initializeRole(Role.RoleName.STUDENT, "Student Role");

        Role adminRole = roleRepository.findByName(Role.RoleName.ADMIN).get();
        Role teacherRole = roleRepository.findByName(Role.RoleName.TEACHER).get();
        Role studentRole = roleRepository.findByName(Role.RoleName.STUDENT).get();

        // 2. Initialize default administrator
        if (userRepository.findByUsername("admin").isEmpty()) {
            User admin = new User();
            admin.setUsername("admin");
            admin.setEmail("admin@attendx.com");
            admin.setFullName("System Administrator");
            admin.setPasswordHash(passwordEncoder.encode("admin123"));
            admin.setEnabled(true);
            admin.setRoles(List.of(adminRole));
            userRepository.save(admin);
        }

        // 3. Initialize 5 Teachers with Indian Names
        List<Teacher> teachers = new ArrayList<>();
        if (teacherRepository.count() == 0) {
            List<String> teacherNames = Arrays.asList(
                    "Yogitha R", "Shwetha S", "Kavya N", "Manjula K", "Priyanka M"
            );
            for (int i = 0; i < teacherNames.size(); i++) {
                String fullName = teacherNames.get(i);
                String username = i == 0 ? "teacher" : "teacher" + (i + 1);
                String email = username + "@attendx-demo.com"; // prevent test collision
                String employeeId = String.format("EMP%03d", i + 1);

                User user = new User();
                user.setUsername(username);
                user.setEmail(email);
                user.setFullName(fullName);
                user.setPasswordHash(passwordEncoder.encode("password"));
                user.setEnabled(true);
                user.setRoles(List.of(teacherRole));
                user = userRepository.save(user);

                Teacher teacher = new Teacher();
                teacher.setUser(user);
                teacher.setEmployeeId(employeeId);
                teacher.setDepartment("Computer Science");
                teacher = teacherRepository.save(teacher);
                teachers.add(teacher);
            }
        } else {
            teachers = teacherRepository.findAll();
        }

        // 4. Initialize 5 Subjects
        List<Subject> subjects = new ArrayList<>();
        if (subjectRepository.count() == 0) {
            List<String> codes = Arrays.asList("CS101", "CS102", "CS103", "CS104", "CS105");
            List<String> names = Arrays.asList("Java Programming", "Data Structures", "DBMS", "Operating Systems", "Computer Networks");
            List<Integer> credits = Arrays.asList(4, 4, 3, 4, 3);
            List<String> descriptions = Arrays.asList(
                    "Introduction to Java Programming and Object-Oriented Design",
                    "Advanced Data Structures, Algorithms, Complexity Analysis",
                    "Relational Databases, SQL, Normalization, Transaction Management",
                    "Process management, memory virtualization, storage systems, and thread concurrency",
                    "TCP/IP protocol suite, network layers, sockets, routing algorithms"
            );
            for (int i = 0; i < codes.size(); i++) {
                Subject subject = new Subject();
                subject.setCode(codes.get(i));
                subject.setName(names.get(i));
                subject.setCredits(credits.get(i));
                subject.setDescription(descriptions.get(i));
                subject = subjectRepository.save(subject);
                subjects.add(subject);

                Teacher teacher = teachers.get(i % teachers.size());
                teacher.getSubjects().add(subject);
                teacherRepository.save(teacher);
            }
        } else {
            subjects = subjectRepository.findAll();
        }

        // 5. Initialize 25 Students with Indian Names
        List<Student> students = new ArrayList<>();
        if (studentRepository.count() == 0) {
            List<String> studentNames = Arrays.asList(
                    "Akhil Kumar", "Harshith Gowda", "Rohith Kumar", "Nikhil Raj", "Darshan M",
                    "Rakshith S", "Kiran Kumar", "Tejas B", "Pavan Kumar", "Ajay R",
                    "Vivek S", "Manoj K", "Sanjay R", "Aman Verma", "Dhanush P",
                    "Yashas N", "Shashank M", "Bharath K", "Naveen R", "Abhishek S",
                    "Varun K", "Sudeep M", "Karthik R", "Pranav S", "Arjun Kumar"
            );
            for (int i = 0; i < studentNames.size(); i++) {
                String fullName = studentNames.get(i);
                String username = i == 0 ? "student" : "student" + (i + 1);
                String email = username + "@attendx-demo.com"; // prevent test collision
                String enrollmentNumber = String.format("ENR%03d", i + 1);
                String admissionNumber = String.format("ADM%03d", i + 1);

                User user = new User();
                user.setUsername(username);
                user.setEmail(email);
                user.setFullName(fullName);
                user.setPasswordHash(passwordEncoder.encode("password"));
                user.setEnabled(true);
                user.setRoles(List.of(studentRole));
                user = userRepository.save(user);

                Student student = new Student();
                student.setUser(user);
                student.setEnrollmentNumber(enrollmentNumber);
                student.setAdmissionNumber(admissionNumber);
                student.setAdmissionYear(2026);
                student = studentRepository.save(student);
                students.add(student);
            }
        } else {
            students = studentRepository.findAll();
        }

        // 6. Enroll Students in all subjects
        if (enrollmentRepository.count() == 0) {
            for (Student student : students) {
                for (Subject subject : subjects) {
                    Enrollment enrollment = new Enrollment();
                    enrollment.setStudent(student);
                    enrollment.setSubject(subject);
                    enrollment.setEnrolledOn(LocalDate.now().minusDays(35));
                    enrollmentRepository.save(enrollment);
                }
            }
        }

        // 7. Seed 30-day attendance history deterministically to hit exact target percentages
        if (attendanceSessionRepository.count() == 0) {
            Random random = new Random();
            LocalDate today = LocalDate.now();

            int[] targetPercentages = {
                97, 95, 65, // 0: Akhil (97%), 1: Harshith (95%), 2: Rohith (65%) -> Rohith is Critical (60-69%)
                91, 90, 89, 89, 88, 88, 88, 87, 87, 87, // 3..12: (10 students) 85%-91%
                83, 81, 80, 78, 77, 77, // 13..18: (6 students) 75%-84%
                74, 77, 73, // 19: Abhishek (74%), 20: Varun (77%) -> Varun is Warning (75-79%), 21: Sudeep (73%)
                68, 65, 62 // 22: Karthik (68%), 23: Pranav (65%), 24: Arjun (62%)
            };

            int sessionCounter = 0;
            for (int dayOffset = 30; dayOffset >= 1; dayOffset--) {
                LocalDate sessionDate = today.minusDays(dayOffset);
                if (sessionDate.getDayOfWeek().getValue() >= 6) continue; // weekdays only

                for (int subIdx = 0; subIdx < subjects.size(); subIdx++) {
                    Subject subject = subjects.get(subIdx);
                    Teacher teacher = teachers.get(subIdx % teachers.size());

                    AttendanceSession session = new AttendanceSession();
                    session.setSubject(subject);
                    session.setTeacher(teacher);
                    session.setSessionDate(sessionDate);
                    session.setRemarks("Exhibition class lesson on " + sessionDate);
                    session = attendanceSessionRepository.save(session);

                    for (int stuIdx = 0; stuIdx < students.size(); stuIdx++) {
                        Student student = students.get(stuIdx);
                        int p = targetPercentages[stuIdx];
                        
                        AttendanceRecord record = new AttendanceRecord();
                        record.setAttendanceSession(session);
                        record.setStudent(student);
                        record.setSubject(subject);
                        record.setTeacher(teacher);

                        // Set the audit fields manually to match sessionDate
                        record.setMarkedAt(sessionDate.atTime(LocalTime.of(9, 0)));

                        // Deterministic pattern generator to get exactly p% PRESENT
                        int prevPresent = (sessionCounter * p) / 100;
                        int currPresent = ((sessionCounter + 1) * p) / 100;
                        boolean isPresent = currPresent > prevPresent;

                        if (isPresent) {
                            record.setStatus(AttendanceRecord.AttendanceStatus.PRESENT);
                            record.setNotes("Regular check-in");
                        } else {
                            // Non-present statuses cyclic distribution:
                            // 10% LATE, 10% EXCUSED, 80% ABSENT
                            int mod = sessionCounter % 10;
                            if (mod == 0) {
                                record.setStatus(AttendanceRecord.AttendanceStatus.LATE);
                                record.setNotes("Arrived 5 mins late");
                            } else if (mod == 1) {
                                record.setStatus(AttendanceRecord.AttendanceStatus.EXCUSED);
                                record.setNotes("Excused: Medical leave certificate");
                            } else {
                                record.setStatus(AttendanceRecord.AttendanceStatus.ABSENT);
                                record.setNotes("Unexcused absence");
                            }
                        }
                        attendanceRecordRepository.save(record);
                    }
                    sessionCounter++;
                }
            }
        }
    }

    private void initializeRole(Role.RoleName roleName, String description) {
        if (roleRepository.findByName(roleName).isEmpty()) {
            Role role = new Role();
            role.setName(roleName);
            role.setDescription(description);
            roleRepository.save(role);
        }
    }
}
