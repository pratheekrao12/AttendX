package com.attendx.controller;

import com.attendx.dto.AttendanceRecordDTO;
import com.attendx.dto.AttendanceSessionDTO;
import com.attendx.dto.SubjectDTO;
import com.attendx.dto.TeacherDTO;
import com.attendx.dto.EnrollmentDTO;
import com.attendx.entity.AttendanceRecord;
import com.attendx.service.AttendanceService;
import com.attendx.service.EnrollmentService;
import com.attendx.service.SubjectService;
import com.attendx.service.TeacherService;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.web.bind.annotation.ExceptionHandler;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Controller
@RequestMapping("/teacher")
@RequiredArgsConstructor
public class TeacherController {

    private final TeacherService teacherService;
    private final SubjectService subjectService;
    private final AttendanceService attendanceService;
    private final EnrollmentService enrollmentService;

    private TeacherDTO getLoggedInTeacher() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        String username = authentication.getName();
        return teacherService.searchByUsername(username)
                .orElseThrow(() -> new RuntimeException("Teacher profile not found for user: " + username));
    }

    @GetMapping("/dashboard")
    public String teacherDashboard(Model model) {
        try {
            TeacherDTO teacher = getLoggedInTeacher();
            model.addAttribute("username", teacher.getFullName());
            model.addAttribute("assignedSubjectsCount", teacher.getSubjectIds().size());
            
            List<AttendanceSessionDTO> allSessions = attendanceService.getSessionsByTeacher(teacher.getId());
            model.addAttribute("conductedClassesCount", allSessions.size());
            
            // Total unique students assigned
            java.util.Set<Long> uniqueStudentIds = new java.util.HashSet<>();
            for (Long subjectId : teacher.getSubjectIds()) {
                uniqueStudentIds.addAll(enrollmentService.getEnrolledStudentIds(subjectId));
            }
            model.addAttribute("studentsAssignedCount", uniqueStudentIds.size());
            
            // Today's sessions & attendance summary
            List<AttendanceSessionDTO> todaySessions = allSessions.stream()
                    .filter(s -> s.getSessionDate().equals(LocalDate.now()))
                    .collect(Collectors.toList());
            model.addAttribute("todaySessionsCount", todaySessions.size());
            
            long presentToday = 0;
            long absentToday = 0;
            long lateToday = 0;
            for (AttendanceSessionDTO session : todaySessions) {
                List<AttendanceRecordDTO> records = attendanceService.getRecordsBySession(session.getId());
                for (AttendanceRecordDTO r : records) {
                    if (r.getStatus() == AttendanceRecord.AttendanceStatus.PRESENT) presentToday++;
                    else if (r.getStatus() == AttendanceRecord.AttendanceStatus.ABSENT) absentToday++;
                    else if (r.getStatus() == AttendanceRecord.AttendanceStatus.LATE) lateToday++;
                }
            }
            model.addAttribute("presentToday", presentToday);
            model.addAttribute("absentToday", absentToday);
            model.addAttribute("lateToday", lateToday);
            
            // Pending sessions for today
            List<SubjectDTO> pendingSubjects = new ArrayList<>();
            for (Long subjectId : teacher.getSubjectIds()) {
                boolean marked = todaySessions.stream().anyMatch(s -> s.getSubjectId().equals(subjectId));
                if (!marked) {
                    pendingSubjects.add(subjectService.getSubjectById(subjectId));
                }
            }
            model.addAttribute("pendingSubjects", pendingSubjects);
            model.addAttribute("today", LocalDate.now());
            
            return "teacher/dashboard";
        } catch (Exception e) {
            return "redirect:/login";
        }
    }

    @GetMapping("/subjects")
    public String mySubjects(Model model) {
        TeacherDTO teacher = getLoggedInTeacher();
        List<SubjectDTO> subjects = teacher.getSubjectIds().stream()
                .map(subjectService::getSubjectById)
                .collect(Collectors.toList());
        model.addAttribute("subjects", subjects);
        return "teacher/subjects";
    }

    @GetMapping("/attendance")
    public String selectAttendanceForm(Model model) {
        TeacherDTO teacher = getLoggedInTeacher();
        List<SubjectDTO> subjects = teacher.getSubjectIds().stream()
                .map(subjectService::getSubjectById)
                .collect(Collectors.toList());
        model.addAttribute("subjects", subjects);
        model.addAttribute("today", LocalDate.now());
        return "teacher/attendance_select";
    }

    @GetMapping("/attendance/mark")
    public String showMarkAttendance(
            @RequestParam Long subjectId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate sessionDate,
            @RequestParam(required = false) String remarks,
            Model model) {
        try {
            TeacherDTO teacher = getLoggedInTeacher();
            SubjectDTO subject = subjectService.getSubjectById(subjectId);

            // Fetch or create session
            AttendanceSessionDTO session;
            List<AttendanceSessionDTO> existing = attendanceService.getSessionsBySubject(subjectId);
            AttendanceSessionDTO match = existing.stream()
                    .filter(s -> s.getSessionDate().equals(sessionDate) && s.getTeacherId().equals(teacher.getId()))
                    .findFirst()
                    .orElse(null);

            if (match != null) {
                session = match;
            } else {
                session = attendanceService.createAttendanceSession(teacher.getId(), subjectId, sessionDate, remarks);
            }

            List<EnrollmentDTO> enrollments = enrollmentService.getStudentsForSubject(subjectId);
            List<AttendanceRecordDTO> existingRecords = attendanceService.getRecordsBySession(session.getId());

            model.addAttribute("attendanceSession", session);
            model.addAttribute("subject", subject);
            model.addAttribute("enrollments", enrollments);
            model.addAttribute("existingRecords", existingRecords);
            return "teacher/attendance_mark";
        } catch (Exception e) {
            model.addAttribute("errorMessage", e.getMessage());
            return selectAttendanceForm(model);
        }
    }

    @PostMapping("/attendance/save")
    public String saveAttendance(
            @RequestParam(required = false) Long sessionId,
            @RequestParam(required = false) List<Long> studentIds,
            @RequestParam(required = false) List<String> statuses,
            @RequestParam(required = false) List<String> notes,
            RedirectAttributes redirectAttributes) {
        
        if (sessionId == null) {
            throw new IllegalArgumentException("Session ID is required.");
        }
        if (studentIds == null || studentIds.isEmpty()) {
            throw new IllegalArgumentException("Student roster cannot be empty.");
        }
        if (statuses == null || statuses.isEmpty()) {
            throw new IllegalArgumentException("Attendance statuses are required.");
        }
        if (studentIds.size() != statuses.size()) {
            throw new IllegalArgumentException("Mismatched student and status record counts.");
        }

        List<AttendanceRecordDTO> records = new ArrayList<>();
        for (int i = 0; i < studentIds.size(); i++) {
            AttendanceRecordDTO record = new AttendanceRecordDTO();
            record.setStudentId(studentIds.get(i));
            
            AttendanceRecord.AttendanceStatus status;
            try {
                status = AttendanceRecord.AttendanceStatus.valueOf(statuses.get(i).trim().toUpperCase());
            } catch (Exception e) {
                throw new IllegalArgumentException("Invalid attendance status choice: " + (statuses.get(i) != null ? statuses.get(i) : "null"));
            }
            record.setStatus(status);
            
            if (notes != null && i < notes.size()) {
                record.setNotes(notes.get(i));
            } else {
                record.setNotes("");
            }
            records.add(record);
        }
        
        attendanceService.markAttendance(sessionId, records);
        redirectAttributes.addFlashAttribute("successMessage", "Attendance roster registered successfully!");
        return "redirect:/teacher/dashboard";
    }

    @ExceptionHandler(Exception.class)
    public String handleException(Exception e, Model model) {
        model.addAttribute("errorMessage", e.getMessage() != null ? e.getMessage() : "An unexpected error occurred.");
        return "teacher/error";
    }

    @GetMapping("/sessions")
    public String mySessions(Model model) {
        TeacherDTO teacher = getLoggedInTeacher();
        List<AttendanceSessionDTO> sessions = attendanceService.getSessionsByTeacher(teacher.getId());
        model.addAttribute("sessions", sessions);
        return "teacher/sessions";
    }

    @GetMapping("/sessions/{id}/records")
    public String sessionRecords(@PathVariable Long id, Model model) {
        List<AttendanceRecordDTO> records = attendanceService.getRecordsBySession(id);
        model.addAttribute("records", records);
        return "teacher/session_records";
    }
}
