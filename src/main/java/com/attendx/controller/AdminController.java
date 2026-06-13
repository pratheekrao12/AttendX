package com.attendx.controller;

import com.attendx.dto.StudentDTO;
import com.attendx.dto.SubjectDTO;
import com.attendx.dto.TeacherDTO;
import com.attendx.dto.AttendancePercentageDTO;
import com.attendx.entity.AttendanceRecord;
import com.attendx.service.StudentService;
import com.attendx.service.TeacherService;
import com.attendx.service.SubjectService;
import com.attendx.service.EnrollmentService;
import com.attendx.service.AttendanceService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.io.PrintWriter;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Controller
@RequestMapping("/admin")
@RequiredArgsConstructor
public class AdminController {

    private final StudentService studentService;
    private final TeacherService teacherService;
    private final SubjectService subjectService;
    private final EnrollmentService enrollmentService;
    private final AttendanceService attendanceService;

    @GetMapping("/dashboard")
    public String adminDashboard(Model model) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        model.addAttribute("username", authentication.getName());
        
        long totalStudents = studentService.countStudents();
        long totalTeachers = teacherService.countTeachers();
        long totalSubjects = subjectService.countSubjects();
        long totalRecords = attendanceService.countTotalRecords();
        long below75Count = attendanceService.countStudentsBelow75();
        double avgAttendance = attendanceService.calculateAverageAttendance();

        model.addAttribute("totalStudents", totalStudents);
        model.addAttribute("totalTeachers", totalTeachers);
        model.addAttribute("totalSubjects", totalSubjects);
        model.addAttribute("totalRecords", totalRecords);
        model.addAttribute("below75Count", below75Count);
        model.addAttribute("avgAttendance", String.format("%.1f%%", avgAttendance));

        // Chart 1: Attendance Status Counts (Pie Chart)
        long presentCount = 0;
        long absentCount = 0;
        long lateCount = 0;
        long excusedCount = 0;
        List<AttendanceRecord> records = attendanceService.getAllRecords();
        for (AttendanceRecord r : records) {
            if (r.getStatus() == AttendanceRecord.AttendanceStatus.PRESENT) presentCount++;
            else if (r.getStatus() == AttendanceRecord.AttendanceStatus.ABSENT) absentCount++;
            else if (r.getStatus() == AttendanceRecord.AttendanceStatus.LATE) lateCount++;
            else if (r.getStatus() == AttendanceRecord.AttendanceStatus.EXCUSED) excusedCount++;
        }
        model.addAttribute("presentCount", presentCount);
        model.addAttribute("absentCount", absentCount);
        model.addAttribute("lateCount", lateCount);
        model.addAttribute("excusedCount", excusedCount);

        // Chart 2: Subject-wise average attendance (Bar Chart)
        List<SubjectDTO> subjects = subjectService.getAllSubjects();
        List<String> subjectNames = new ArrayList<>();
        List<Double> subjectPercentages = new ArrayList<>();
        for (SubjectDTO subject : subjects) {
            long total = records.stream().filter(r -> r.getSubject().getId().equals(subject.getId())).count();
            long present = records.stream().filter(r -> r.getSubject().getId().equals(subject.getId()) && r.getStatus() == AttendanceRecord.AttendanceStatus.PRESENT).count();
            double pct = total > 0 ? (double) present / total * 100 : 0.0;
            subjectNames.add(subject.getName());
            subjectPercentages.add(pct);
        }
        model.addAttribute("subjectNames", subjectNames);
        model.addAttribute("subjectPercentages", subjectPercentages);

        return "admin/dashboard";
    }

    @GetMapping("/attendance-history")
    public String attendanceHistory(
            @RequestParam(required = false) Long studentId,
            @RequestParam(required = false) Long subjectId,
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate,
            Model model) {
        
        List<AttendanceRecord> records = attendanceService.getAllRecords();

        if (studentId != null) {
            records = records.stream()
                .filter(r -> r.getStudent().getId().equals(studentId))
                .collect(Collectors.toList());
        }
        if (subjectId != null) {
            records = records.stream()
                .filter(r -> r.getSubject().getId().equals(subjectId))
                .collect(Collectors.toList());
        }
        if (startDate != null && !startDate.isEmpty()) {
            try {
                LocalDate start = LocalDate.parse(startDate);
                records = records.stream()
                    .filter(r -> !r.getAttendanceSession().getSessionDate().isBefore(start))
                    .collect(Collectors.toList());
            } catch (Exception e) {
                // ignore
            }
        }
        if (endDate != null && !endDate.isEmpty()) {
            try {
                LocalDate end = LocalDate.parse(endDate);
                records = records.stream()
                    .filter(r -> !r.getAttendanceSession().getSessionDate().isAfter(end))
                    .collect(Collectors.toList());
            } catch (Exception e) {
                // ignore
            }
        }

        long totalCount = records.size();
        long presentCount = records.stream().filter(r -> r.getStatus() == AttendanceRecord.AttendanceStatus.PRESENT).count();
        long absentCount = records.stream().filter(r -> r.getStatus() == AttendanceRecord.AttendanceStatus.ABSENT).count();
        long lateCount = records.stream().filter(r -> r.getStatus() == AttendanceRecord.AttendanceStatus.LATE).count();
        long excusedCount = records.stream().filter(r -> r.getStatus() == AttendanceRecord.AttendanceStatus.EXCUSED).count();
        double attendancePercentage = totalCount > 0 ? (double) presentCount / totalCount * 100.0 : 0.0;

        model.addAttribute("records", records);
        model.addAttribute("totalCount", totalCount);
        model.addAttribute("presentCount", presentCount);
        model.addAttribute("absentCount", absentCount);
        model.addAttribute("lateCount", lateCount);
        model.addAttribute("excusedCount", excusedCount);
        model.addAttribute("attendancePercentage", String.format("%.1f%%", attendancePercentage));
        model.addAttribute("attendancePercentageVal", attendancePercentage);
        
        model.addAttribute("students", studentService.getAllStudents());
        model.addAttribute("subjects", subjectService.getAllSubjects());
        
        model.addAttribute("selectedStudentId", studentId);
        model.addAttribute("selectedSubjectId", subjectId);
        model.addAttribute("selectedStartDate", startDate);
        model.addAttribute("selectedEndDate", endDate);

        return "admin/attendance_history";
    }

    @GetMapping("/shortage-report")
    public String shortageReport(Model model) {
        List<StudentDTO> students = studentService.getAllStudents();
        List<AttendancePercentageDTO> shortageList = new ArrayList<>();
        for (StudentDTO s : students) {
            shortageList.add(attendanceService.calculateOverallAttendancePercentage(s.getId()));
        }
        model.addAttribute("shortageList", shortageList);
        return "admin/shortage_report";
    }

    @GetMapping("/students/export-csv")
    public void exportStudentsCsv(HttpServletResponse response) throws IOException {
        response.setContentType("text/csv");
        response.setHeader("Content-Disposition", "attachment; filename=students.csv");
        PrintWriter writer = response.getWriter();
        writer.println("Student ID,Full Name,Email,Username,Enrollment Number (USN),Admission Number,Admission Year");
        List<StudentDTO> students = studentService.getAllStudents();
        for (StudentDTO s : students) {
            writer.printf("%d,\"%s\",\"%s\",\"%s\",\"%s\",\"%s\",%d\n",
                s.getId(),
                s.getFullName().replace("\"", "\"\""),
                s.getEmail().replace("\"", "\"\""),
                s.getUsername().replace("\"", "\"\""),
                s.getEnrollmentNumber().replace("\"", "\"\""),
                s.getAdmissionNumber().replace("\"", "\"\""),
                s.getAdmissionYear()
            );
        }
    }

    @GetMapping("/attendance/export-csv")
    public void exportAttendanceCsv(HttpServletResponse response) throws IOException {
        response.setContentType("text/csv");
        response.setHeader("Content-Disposition", "attachment; filename=attendance_report.csv");
        PrintWriter writer = response.getWriter();
        writer.println("Record ID,Date,Subject Code,Subject Name,Student Name,USN,Teacher Name,Status,Notes");
        List<AttendanceRecord> records = attendanceService.getAllRecords();
        for (AttendanceRecord r : records) {
            writer.printf("%d,%s,\"%s\",\"%s\",\"%s\",\"%s\",\"%s\",%s,\"%s\"\n",
                r.getId(),
                r.getAttendanceSession().getSessionDate().toString(),
                r.getSubject().getCode().replace("\"", "\"\""),
                r.getSubject().getName().replace("\"", "\"\""),
                r.getStudent().getUser().getFullName().replace("\"", "\"\""),
                r.getStudent().getEnrollmentNumber().replace("\"", "\"\""),
                r.getTeacher().getUser().getFullName().replace("\"", "\"\""),
                r.getStatus().name(),
                (r.getNotes() != null ? r.getNotes().replace("\"", "\"\"") : "")
            );
        }
    }

    @GetMapping("/shortage-report/export-csv")
    public void exportShortageCsv(HttpServletResponse response) throws IOException {
        response.setContentType("text/csv");
        response.setHeader("Content-Disposition", "attachment; filename=attendance_shortage_report.csv");
        PrintWriter writer = response.getWriter();
        writer.println("Student Name,USN,Attendance Percentage,Status");
        List<StudentDTO> students = studentService.getAllStudents();
        for (StudentDTO s : students) {
            AttendancePercentageDTO pct = attendanceService.calculateOverallAttendancePercentage(s.getId());
            String status = pct.getAttendancePercentage() < 75.0 ? "Critical" :
                           pct.getAttendancePercentage() < 85.0 ? "Warning" : "Good";
            writer.printf("\"%s\",\"%s\",%.2f%%,%s\n",
                s.getFullName().replace("\"", "\"\""),
                s.getEnrollmentNumber().replace("\"", "\"\""),
                pct.getAttendancePercentage(),
                status
            );
        }
    }

    // STUDENT CRUD
    @GetMapping("/students")
    public String listStudents(Model model) {
        model.addAttribute("students", studentService.getAllStudents());
        return "admin/students/list";
    }

    @GetMapping("/students/new")
    public String newStudentForm(Model model) {
        model.addAttribute("student", new StudentDTO());
        return "admin/students/form";
    }

    @GetMapping("/students/edit/{id}")
    public String editStudentForm(@PathVariable Long id, Model model) {
        model.addAttribute("student", studentService.getStudentById(id));
        return "admin/students/form";
    }

    @PostMapping("/students/save")
    public String saveStudent(@ModelAttribute("student") StudentDTO studentDTO, Model model) {
        try {
            if (studentDTO.getId() == null) {
                studentService.createStudent(studentDTO);
            } else {
                studentService.updateStudent(studentDTO.getId(), studentDTO);
            }
            return "redirect:/admin/students";
        } catch (Exception e) {
            model.addAttribute("errorMessage", e.getMessage());
            model.addAttribute("student", studentDTO);
            return "admin/students/form";
        }
    }

    @GetMapping("/students/delete/{id}")
    public String deleteStudent(@PathVariable Long id) {
        studentService.deleteStudent(id);
        return "redirect:/admin/students";
    }

    // TEACHER CRUD
    @GetMapping("/teachers")
    public String listTeachers(Model model) {
        model.addAttribute("teachers", teacherService.getAllTeachers());
        return "admin/teachers/list";
    }

    @GetMapping("/teachers/new")
    public String newTeacherForm(Model model) {
        model.addAttribute("teacher", new TeacherDTO());
        model.addAttribute("subjects", subjectService.getAllSubjects());
        return "admin/teachers/form";
    }

    @GetMapping("/teachers/edit/{id}")
    public String editTeacherForm(@PathVariable Long id, Model model) {
        model.addAttribute("teacher", teacherService.getTeacherById(id));
        model.addAttribute("subjects", subjectService.getAllSubjects());
        return "admin/teachers/form";
    }

    @PostMapping("/teachers/save")
    public String saveTeacher(@ModelAttribute("teacher") TeacherDTO teacherDTO, Model model) {
        try {
            if (teacherDTO.getId() == null) {
                teacherService.createTeacher(teacherDTO);
            } else {
                teacherService.updateTeacher(teacherDTO.getId(), teacherDTO);
            }
            return "redirect:/admin/teachers";
        } catch (Exception e) {
            model.addAttribute("errorMessage", e.getMessage());
            model.addAttribute("teacher", teacherDTO);
            model.addAttribute("subjects", subjectService.getAllSubjects());
            return "admin/teachers/form";
        }
    }

    @GetMapping("/teachers/delete/{id}")
    public String deleteTeacher(@PathVariable Long id) {
        teacherService.deleteTeacher(id);
        return "redirect:/admin/teachers";
    }

    // SUBJECT CRUD
    @GetMapping("/subjects")
    public String listSubjects(Model model) {
        model.addAttribute("subjects", subjectService.getAllSubjects());
        return "admin/subjects/list";
    }

    @GetMapping("/subjects/new")
    public String newSubjectForm(Model model) {
        model.addAttribute("subject", new SubjectDTO());
        model.addAttribute("teachers", teacherService.getAllTeachers());
        return "admin/subjects/form";
    }

    @GetMapping("/subjects/edit/{id}")
    public String editSubjectForm(@PathVariable Long id, Model model) {
        model.addAttribute("subject", subjectService.getSubjectById(id));
        model.addAttribute("teachers", teacherService.getAllTeachers());
        return "admin/subjects/form";
    }

    @PostMapping("/subjects/save")
    public String saveSubject(@ModelAttribute("subject") SubjectDTO subjectDTO, Model model) {
        try {
            if (subjectDTO.getId() == null) {
                subjectService.createSubject(subjectDTO);
            } else {
                subjectService.updateSubject(subjectDTO.getId(), subjectDTO);
            }
            return "redirect:/admin/subjects";
        } catch (Exception e) {
            model.addAttribute("errorMessage", e.getMessage());
            model.addAttribute("subject", subjectDTO);
            model.addAttribute("teachers", teacherService.getAllTeachers());
            return "admin/subjects/form";
        }
    }

    @GetMapping("/subjects/delete/{id}")
    public String deleteSubject(@PathVariable Long id) {
        subjectService.deleteSubject(id);
        return "redirect:/admin/subjects";
    }

    // ENROLLMENT MANAGEMENT
    @GetMapping("/subjects/enroll")
    public String enrollForm(Model model) {
        model.addAttribute("students", studentService.getAllStudents());
        model.addAttribute("subjects", subjectService.getAllSubjects());
        return "admin/subjects/enroll";
    }

    @PostMapping("/subjects/enroll")
    public String saveEnrollment(@RequestParam Long studentId, @RequestParam Long subjectId, Model model) {
        try {
            enrollmentService.enrollStudent(studentId, subjectId);
            return "redirect:/admin/subjects";
        } catch (Exception e) {
            model.addAttribute("errorMessage", e.getMessage());
            model.addAttribute("students", studentService.getAllStudents());
            model.addAttribute("subjects", subjectService.getAllSubjects());
            return "admin/subjects/enroll";
        }
    }

    @GetMapping("/subjects/unenroll/{studentId}/{subjectId}")
    public String removeEnrollment(@PathVariable Long studentId, @PathVariable Long subjectId) {
        enrollmentService.removeEnrollment(studentId, subjectId);
        return "redirect:/admin/subjects";
    }
}
