package com.attendx.service;

import com.attendx.dto.AttendancePercentageDTO;
import com.attendx.dto.AttendanceRecordDTO;
import com.attendx.dto.AttendanceSessionDTO;
import com.attendx.entity.*;
import com.attendx.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Service layer for Attendance operations.
 * Handles attendance session creation, marking, history tracking, and analytics.
 */
@Service
@RequiredArgsConstructor
@Transactional
public class AttendanceService {
    private final AttendanceSessionRepository attendanceSessionRepository;
    private final AttendanceRecordRepository attendanceRecordRepository;
    private final StudentRepository studentRepository;
    private final TeacherRepository teacherRepository;
    private final SubjectRepository subjectRepository;
    private final EnrollmentRepository enrollmentRepository;

    private static final double ATTENDANCE_THRESHOLD = 75.0;

    /**
     * Create a new attendance session for a teacher's class.
     * 
     * @param teacherId teacher ID
     * @param subjectId subject ID
     * @param sessionDate date of the session
     * @param remarks optional remarks
     * @return AttendanceSessionDTO
     */
    public AttendanceSessionDTO createAttendanceSession(Long teacherId, Long subjectId, 
                                                       LocalDate sessionDate, String remarks) {
        Teacher teacher = teacherRepository.findById(teacherId)
                .orElseThrow(() -> new RuntimeException("Teacher not found with ID: " + teacherId));
        Subject subject = subjectRepository.findById(subjectId)
                .orElseThrow(() -> new RuntimeException("Subject not found with ID: " + subjectId));

        // Verify teacher is assigned to this subject
        if (!teacher.getSubjects().contains(subject)) {
            throw new IllegalArgumentException("Teacher is not assigned to this subject");
        }

        // Check if session already exists for this date
        Optional<AttendanceSession> existing = attendanceSessionRepository
                .findBySubjectAndSessionDateAndTeacher(subject, sessionDate, teacher);
        if (existing.isPresent()) {
            throw new IllegalArgumentException("Attendance session already exists for this date and teacher");
        }

        AttendanceSession session = new AttendanceSession();
        session.setTeacher(teacher);
        session.setSubject(subject);
        session.setSessionDate(sessionDate);
        session.setRemarks(remarks);

        AttendanceSession savedSession = attendanceSessionRepository.save(session);
        return mapSessionToDTO(savedSession);
    }

    /**
     * Mark attendance for multiple students in a session (bulk operation).
     * 
     * @param sessionId attendance session ID
     * @param records list of attendance records with status
     */
    public void markAttendance(Long sessionId, List<AttendanceRecordDTO> records) {
        AttendanceSession session = attendanceSessionRepository.findById(sessionId)
                .orElseThrow(() -> new RuntimeException("Attendance session not found with ID: " + sessionId));

        Teacher teacher = session.getTeacher();
        Subject subject = session.getSubject();

        for (AttendanceRecordDTO recordDTO : records) {
            Student student = studentRepository.findById(recordDTO.getStudentId())
                    .orElseThrow(() -> new RuntimeException("Student not found with ID: " + recordDTO.getStudentId()));

            // Verify student is enrolled in the subject
            Optional<Enrollment> enrollment = enrollmentRepository.findByStudentAndSubject(student, subject);
            if (!enrollment.isPresent()) {
                throw new IllegalArgumentException("Student is not enrolled in this subject");
            }

            // Check if record already exists
            Optional<AttendanceRecord> existingRecord = attendanceRecordRepository
                    .findByAttendanceSessionAndStudent(session, student);

            AttendanceRecord record;
            if (existingRecord.isPresent()) {
                record = existingRecord.get();
            } else {
                record = new AttendanceRecord();
                record.setAttendanceSession(session);
                record.setStudent(student);
                record.setSubject(subject);
                record.setTeacher(teacher);
            }

            record.setStatus(recordDTO.getStatus());
            record.setNotes(recordDTO.getNotes());
            attendanceRecordRepository.save(record);
        }
    }

    /**
     * Update attendance status for a single record.
     * 
     * @param recordId attendance record ID
     * @param status new attendance status
     * @param notes optional notes
     */
    public AttendanceRecordDTO updateAttendance(Long recordId, AttendanceRecord.AttendanceStatus status, String notes) {
        AttendanceRecord record = attendanceRecordRepository.findById(recordId)
                .orElseThrow(() -> new RuntimeException("Attendance record not found with ID: " + recordId));

        record.setStatus(status);
        if (notes != null) {
            record.setNotes(notes);
        }
        record.setUpdatedAt(LocalDateTime.now());

        AttendanceRecord updatedRecord = attendanceRecordRepository.save(record);
        return mapRecordToDTO(updatedRecord);
    }

    /**
     * Get attendance history for a student in a specific subject.
     * 
     * @param studentId student ID
     * @param subjectId subject ID
     * @return List of AttendanceRecordDTOs
     */
    @Transactional(readOnly = true)
    public List<AttendanceRecordDTO> getAttendanceHistoryBySubject(Long studentId, Long subjectId) {
        Student student = studentRepository.findById(studentId)
                .orElseThrow(() -> new RuntimeException("Student not found with ID: " + studentId));
        Subject subject = subjectRepository.findById(subjectId)
                .orElseThrow(() -> new RuntimeException("Subject not found with ID: " + subjectId));

        return attendanceRecordRepository.findByStudentAndSubject(student, subject).stream()
                .map(this::mapRecordToDTO)
                .collect(Collectors.toList());
    }

    /**
     * Get attendance history for a student within a date range.
     * 
     * @param studentId student ID
     * @param startDate start date
     * @param endDate end date
     * @return List of AttendanceRecordDTOs
     */
    @Transactional(readOnly = true)
    public List<AttendanceRecordDTO> getAttendanceHistoryByDateRange(Long studentId, LocalDate startDate, LocalDate endDate) {
        Student student = studentRepository.findById(studentId)
                .orElseThrow(() -> new RuntimeException("Student not found with ID: " + studentId));

        return attendanceRecordRepository.findByStudentAndDateRange(student, startDate, endDate).stream()
                .map(this::mapRecordToDTO)
                .collect(Collectors.toList());
    }

    /**
     * Get all attendance records for a student.
     * 
     * @param studentId student ID
     * @return List of AttendanceRecordDTOs
     */
    @Transactional(readOnly = true)
    public List<AttendanceRecordDTO> getAttendanceHistory(Long studentId) {
        Student student = studentRepository.findById(studentId)
                .orElseThrow(() -> new RuntimeException("Student not found with ID: " + studentId));

        return attendanceRecordRepository.findByStudent(student).stream()
                .map(this::mapRecordToDTO)
                .collect(Collectors.toList());
    }

    /**
     * Calculate attendance percentage for a student in a specific subject.
     * 
     * @param studentId student ID
     * @param subjectId subject ID
     * @return AttendancePercentageDTO
     */
    @Transactional(readOnly = true)
    public AttendancePercentageDTO calculateAttendancePercentage(Long studentId, Long subjectId) {
        Student student = studentRepository.findById(studentId)
                .orElseThrow(() -> new RuntimeException("Student not found with ID: " + studentId));
        Subject subject = subjectRepository.findById(subjectId)
                .orElseThrow(() -> new RuntimeException("Subject not found with ID: " + subjectId));

        long presentCount = attendanceRecordRepository.countPresentByStudentAndSubject(student, subject);
        long totalCount = attendanceRecordRepository.countTotalByStudentAndSubject(student, subject);

        AttendancePercentageDTO dto = new AttendancePercentageDTO(
            studentId,
            subjectId,
            student.getUser().getFullName(),
            subject.getName(),
            presentCount,
            totalCount
        );
        dto.setEnrollmentNumber(student.getEnrollmentNumber());
        return dto;
    }

    /**
     * Calculate overall attendance percentage for a student across all subjects.
     * 
     * @param studentId student ID
     * @return AttendancePercentageDTO with overall statistics
     */
    @Transactional(readOnly = true)
    public AttendancePercentageDTO calculateOverallAttendancePercentage(Long studentId) {
        Student student = studentRepository.findById(studentId)
                .orElseThrow(() -> new RuntimeException("Student not found with ID: " + studentId));

        List<AttendanceRecord> allRecords = attendanceRecordRepository.findByStudent(student);

        long totalPresent = allRecords.stream()
                .filter(r -> r.getStatus() == AttendanceRecord.AttendanceStatus.PRESENT)
                .count();
        long totalRecords = allRecords.size();

        AttendancePercentageDTO dto = new AttendancePercentageDTO(
            studentId,
            null,
            student.getUser().getFullName(),
            "Overall",
            totalPresent,
            totalRecords
        );
        dto.setEnrollmentNumber(student.getEnrollmentNumber());
        return dto;
    }

    @Transactional(readOnly = true)
    public long countTotalRecords() {
        return attendanceRecordRepository.count();
    }

    @Transactional(readOnly = true)
    public double calculateAverageAttendance() {
        long total = attendanceRecordRepository.count();
        if (total == 0) return 0.0;
        long present = attendanceRecordRepository.countByStatus(AttendanceRecord.AttendanceStatus.PRESENT);
        return (double) present / total * 100.0;
    }

    @Transactional(readOnly = true)
    public long countStudentsBelow75() {
        return studentRepository.findAll().stream()
                .map(s -> calculateOverallAttendancePercentage(s.getId()))
                .filter(dto -> dto.getAttendancePercentage() < 75.0)
                .count();
    }

    @Transactional(readOnly = true)
    public List<AttendanceRecord> getAllRecords() {
        return attendanceRecordRepository.findAll();
    }

    /**
     * Get students with attendance shortage (below threshold) in a subject.
     * 
     * @param subjectId subject ID
     * @return List of AttendancePercentageDTOs for students below threshold
     */
    @Transactional(readOnly = true)
    public List<AttendancePercentageDTO> getStudentsWithShortage(Long subjectId) {
        Subject subject = subjectRepository.findById(subjectId)
                .orElseThrow(() -> new RuntimeException("Subject not found with ID: " + subjectId));

        List<Enrollment> enrollments = enrollmentRepository.findBySubject(subject);
        List<AttendancePercentageDTO> shortageList = new ArrayList<>();

        for (Enrollment enrollment : enrollments) {
            AttendancePercentageDTO percentage = calculateAttendancePercentage(
                enrollment.getStudent().getId(),
                subjectId
            );
            if (percentage.getIsShortage()) {
                shortageList.add(percentage);
            }
        }

        return shortageList;
    }

    /**
     * Get all attendance sessions for a specific subject.
     * 
     * @param subjectId subject ID
     * @return List of AttendanceSessionDTOs
     */
    @Transactional(readOnly = true)
    public List<AttendanceSessionDTO> getSessionsBySubject(Long subjectId) {
        Subject subject = subjectRepository.findById(subjectId)
                .orElseThrow(() -> new RuntimeException("Subject not found with ID: " + subjectId));

        return attendanceSessionRepository.findBySubject(subject).stream()
                .map(this::mapSessionToDTO)
                .collect(Collectors.toList());
    }

    /**
     * Get all attendance sessions for a specific teacher.
     * 
     * @param teacherId teacher ID
     * @return List of AttendanceSessionDTOs
     */
    @Transactional(readOnly = true)
    public List<AttendanceSessionDTO> getSessionsByTeacher(Long teacherId) {
        Teacher teacher = teacherRepository.findById(teacherId)
                .orElseThrow(() -> new RuntimeException("Teacher not found with ID: " + teacherId));

        return attendanceSessionRepository.findByTeacher(teacher).stream()
                .map(session -> {
                    AttendanceSessionDTO dto = mapSessionToDTO(session);
                    if (dto != null) {
                        dto.setAttendanceRecords(getRecordsBySession(session.getId()));
                    }
                    return dto;
                })
                .collect(Collectors.toList());
    }

    /**
     * Get all attendance sessions for a specific date.
     * 
     * @param date session date
     * @return List of AttendanceSessionDTOs
     */
    @Transactional(readOnly = true)
    public List<AttendanceSessionDTO> getSessionsByDate(LocalDate date) {
        return attendanceSessionRepository.findBySessionDate(date).stream()
                .map(this::mapSessionToDTO)
                .collect(Collectors.toList());
    }

    /**
     * Get attendance records for a session.
     * 
     * @param sessionId attendance session ID
     * @return List of AttendanceRecordDTOs
     */
    @Transactional(readOnly = true)
    public List<AttendanceRecordDTO> getRecordsBySession(Long sessionId) {
        AttendanceSession session = attendanceSessionRepository.findById(sessionId)
                .orElseThrow(() -> new RuntimeException("Attendance session not found with ID: " + sessionId));

        return attendanceRecordRepository.findByAttendanceSession(session).stream()
                .map(this::mapRecordToDTO)
                .collect(Collectors.toList());
    }

    /**
     * Map AttendanceSession entity to DTO.
     * Note: attendanceRecords are not eagerly fetched in this mapping to avoid lazy loading issues.
     * Use getRecordsBySession() separately if records are needed.
     * 
     * @param session AttendanceSession entity
     * @return AttendanceSessionDTO
     */
    private AttendanceSessionDTO mapSessionToDTO(AttendanceSession session) {
        if (session == null || session.getTeacher() == null || session.getSubject() == null) {
            return null;
        }
        return new AttendanceSessionDTO(
            session.getId(),
            session.getSubject().getId(),
            session.getTeacher().getId(),
            session.getSubject().getName(),
            session.getTeacher().getUser().getFullName(),
            session.getSessionDate(),
            session.getRemarks(),
            null, // Records loaded separately via getRecordsBySession()
            session.getCreatedAt()
        );
    }

    /**
     * Map AttendanceRecord entity to DTO.
     * 
     * @param record AttendanceRecord entity
     * @return AttendanceRecordDTO
     */
    private AttendanceRecordDTO mapRecordToDTO(AttendanceRecord record) {
        if (record == null || record.getStudent() == null || record.getSubject() == null 
            || record.getAttendanceSession() == null || record.getTeacher() == null) {
            return null;
        }
        return new AttendanceRecordDTO(
            record.getId(),
            record.getAttendanceSession().getId(),
            record.getStudent().getId(),
            record.getSubject().getId(),
            record.getTeacher().getId(),
            record.getStudent().getUser().getFullName(),
            record.getSubject().getName(),
            record.getStatus(),
            record.getNotes(),
            record.getMarkedAt(),
            record.getUpdatedAt()
        );
    }
}
