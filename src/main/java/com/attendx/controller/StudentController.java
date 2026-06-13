package com.attendx.controller;

import com.attendx.dto.AttendancePercentageDTO;
import com.attendx.dto.AttendanceRecordDTO;
import com.attendx.dto.StudentDTO;
import com.attendx.service.AttendanceService;
import com.attendx.service.EnrollmentService;
import com.attendx.service.StudentService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import java.util.ArrayList;
import java.util.List;

@Controller
@RequestMapping("/student")
@RequiredArgsConstructor
public class StudentController {

    private final StudentService studentService;
    private final EnrollmentService enrollmentService;
    private final AttendanceService attendanceService;

    private StudentDTO getLoggedInStudent() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        String username = authentication.getName();
        return studentService.searchByUsername(username)
                .orElseThrow(() -> new RuntimeException("Student profile not found for user: " + username));
    }

    @GetMapping("/dashboard")
    public String studentDashboard(Model model) {
        try {
            StudentDTO student = getLoggedInStudent();
            model.addAttribute("username", student.getFullName());
            model.addAttribute("student", student);
            
            List<Long> enrolledSubjectIds = enrollmentService.getEnrolledSubjectIds(student.getId());
            model.addAttribute("enrolledSubjectsCount", enrolledSubjectIds.size());
            
            AttendancePercentageDTO overall = attendanceService.calculateOverallAttendancePercentage(student.getId());
            model.addAttribute("overallPercentage", overall.getFormattedPercentage());
            model.addAttribute("overallPct", overall.getAttendancePercentage());
            
            long presentCount = overall.getPresentCount();
            long totalCount = overall.getTotalCount();
            double overallPctVal = overall.getAttendancePercentage();
            
            if (overallPctVal < 75.0) {
                long consecutiveClasses = Math.max(0, 3 * totalCount - 4 * presentCount);
                model.addAttribute("calculatorType", "shortage");
                model.addAttribute("consecutiveClasses", consecutiveClasses);
            } else {
                long safeMissedClasses = Math.max(0, (4 * presentCount - 3 * totalCount) / 3);
                model.addAttribute("calculatorType", "safe");
                model.addAttribute("safeMissedClasses", safeMissedClasses);
            }
            
            List<AttendancePercentageDTO> subjectPercentages = new ArrayList<>();
            boolean hasShortage = false;
            for (Long subjectId : enrolledSubjectIds) {
                AttendancePercentageDTO pct = attendanceService.calculateAttendancePercentage(student.getId(), subjectId);
                subjectPercentages.add(pct);
                if (pct.getIsShortage()) {
                    hasShortage = true;
                }
            }
            model.addAttribute("subjectPercentages", subjectPercentages);
            model.addAttribute("hasShortage", hasShortage);
            
            return "student/dashboard";
        } catch (Exception e) {
            return "redirect:/login";
        }
    }

    @GetMapping("/timetable")
    public String myTimetable(Model model) {
        try {
            StudentDTO student = getLoggedInStudent();
            model.addAttribute("username", student.getFullName());
            model.addAttribute("student", student);
            return "student/timetable";
        } catch (Exception e) {
            return "redirect:/login";
        }
    }

    @GetMapping("/subjects")
    public String mySubjects(Model model) {
        StudentDTO student = getLoggedInStudent();
        model.addAttribute("enrollments", enrollmentService.getEnrollmentsForStudent(student.getId()));
        return "student/subjects";
    }

    @GetMapping("/attendance")
    public String myAttendance(Model model) {
        StudentDTO student = getLoggedInStudent();
        List<Long> enrolledSubjectIds = enrollmentService.getEnrolledSubjectIds(student.getId());
        
        List<AttendancePercentageDTO> percentages = new ArrayList<>();
        for (Long subjectId : enrolledSubjectIds) {
            percentages.add(attendanceService.calculateAttendancePercentage(student.getId(), subjectId));
        }
        
        List<AttendanceRecordDTO> records = attendanceService.getAttendanceHistory(student.getId());
        
        model.addAttribute("percentages", percentages);
        model.addAttribute("records", records);
        return "student/attendance";
    }
}
