package com.attendx.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * AttendanceSession entity representing a single attendance marking event.
 * 
 * An attendance session is created when a teacher marks attendance for a subject on a specific date.
 * One session can have multiple attendance records (one per student).
 * 
 * ER Relationship:
 * - AttendanceSession *---1 Subject (many sessions per subject)
 * - AttendanceSession *---1 Teacher (many sessions per teacher)
 * - AttendanceSession 1---* AttendanceRecord (one session has many records)
 */
@Entity
@Table(name = "attendance_sessions", indexes = {
    @Index(name = "idx_attendance_session_date", columnList = "session_date"),
    @Index(name = "idx_attendance_session_subject_date", columnList = "subject_id,session_date")
}, uniqueConstraints = {
    @UniqueConstraint(columnNames = {"subject_id", "session_date", "teacher_id"})
})
@Data
@NoArgsConstructor
@AllArgsConstructor
public class AttendanceSession {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * Many-to-one relationship with Subject.
     * An attendance session is for exactly one subject.
     */
    @ManyToOne(optional = false)
    @JoinColumn(name = "subject_id", nullable = false)
    private Subject subject;

    /**
     * Many-to-one relationship with Teacher.
     * An attendance session is conducted by exactly one teacher.
     */
    @ManyToOne(optional = false)
    @JoinColumn(name = "teacher_id", nullable = false)
    private Teacher teacher;

    @Column(nullable = false, name = "session_date")
    private LocalDate sessionDate;

    @Column(name = "remarks", length = 512)
    private String remarks;

    /**
     * One-to-many relationship with AttendanceRecord.
     * One session contains many attendance records (one per enrolled student).
     */
    @OneToMany(mappedBy = "attendanceSession", cascade = CascadeType.ALL, orphanRemoval = true)
    @lombok.ToString.Exclude
    @lombok.EqualsAndHashCode.Exclude
    private List<AttendanceRecord> attendanceRecords = new ArrayList<>();

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;
}
