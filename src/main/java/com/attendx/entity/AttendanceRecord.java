package com.attendx.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;

/**
 * AttendanceRecord entity representing a single student's attendance status for a session.
 * 
 * One attendance record corresponds to one student in one attendance session.
 * It captures the attendance status (PRESENT, ABSENT, LATE, EXCUSED) and audit information.
 * 
 * ER Relationship:
 * - AttendanceRecord *---1 AttendanceSession (many records per session)
 * - AttendanceRecord *---1 Student (many records per student)
 * - AttendanceRecord *---1 Subject (linked to the subject being attended)
 * - AttendanceRecord *---1 Teacher (who marked this record)
 */
@Entity
@Table(name = "attendance_records", indexes = {
    @Index(name = "idx_attendance_record_student", columnList = "student_id"),
    @Index(name = "idx_attendance_record_subject_student", columnList = "subject_id,student_id"),
    @Index(name = "idx_attendance_record_session", columnList = "attendance_session_id")
}, uniqueConstraints = {
    @UniqueConstraint(columnNames = {"attendance_session_id", "student_id"})
})
@Data
@NoArgsConstructor
@AllArgsConstructor
public class AttendanceRecord {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * Many-to-one relationship with AttendanceSession.
     * An attendance record belongs to exactly one session.
     */
    @ManyToOne(optional = false)
    @JoinColumn(name = "attendance_session_id", nullable = false)
    private AttendanceSession attendanceSession;

    /**
     * Many-to-one relationship with Student.
     * An attendance record is for exactly one student.
     */
    @ManyToOne(optional = false)
    @JoinColumn(name = "student_id", nullable = false)
    private Student student;

    /**
     * Many-to-one relationship with Subject.
     * Records which subject this attendance is for (denormalized for query efficiency).
     */
    @ManyToOne(optional = false)
    @JoinColumn(name = "subject_id", nullable = false)
    private Subject subject;

    /**
     * Many-to-one relationship with Teacher.
     * Records which teacher marked this attendance.
     */
    @ManyToOne(optional = false)
    @JoinColumn(name = "teacher_id", nullable = false)
    private Teacher teacher;

    /**
     * Attendance status enumeration.
     * Values: PRESENT, ABSENT, LATE, EXCUSED
     */
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private AttendanceStatus status;

    @Column(name = "notes", length = 512)
    private String notes;

    @CreationTimestamp
    @Column(name = "marked_at", nullable = false, updatable = false)
    private LocalDateTime markedAt;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    /**
     * Attendance status enumeration.
     */
    public enum AttendanceStatus {
        PRESENT,
        ABSENT,
        LATE,
        EXCUSED
    }
}
