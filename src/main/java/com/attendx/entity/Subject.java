package com.attendx.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Subject entity representing a course/subject offered.
 * 
 * ER Relationship:
 * - Subject *---* Teacher (many-to-many, linked via subject_teachers table)
 * - Subject 1---* Enrollment (subject can have many student enrollments)
 * - Subject 1---* AttendanceSession (attendance sessions grouped by subject)
 * - Subject 1---* AttendanceRecord (attendance records linked to subject)
 */
@Entity
@Table(name = "subjects", indexes = {
    @Index(name = "idx_subject_code", columnList = "code")
})
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Subject {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 64)
    @NotBlank(message = "Subject code is required")
    private String code;

    @Column(nullable = false, length = 255)
    @NotBlank(message = "Subject name is required")
    private String name;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column
    @Positive(message = "Credits must be positive")
    private Integer credits;

    /**
     * Many-to-many relationship with Teacher.
     * Mapped on the Teacher side; read-only here.
     */
    @ManyToMany(mappedBy = "subjects", cascade = {CascadeType.DETACH, CascadeType.MERGE, CascadeType.PERSIST, CascadeType.REFRESH})
    @lombok.ToString.Exclude
    @lombok.EqualsAndHashCode.Exclude
    private List<Teacher> teachers = new ArrayList<>();

    /**
     * One-to-many relationship with Enrollment.
     * A subject can have many student enrollments.
     */
    @OneToMany(mappedBy = "subject", cascade = CascadeType.ALL, orphanRemoval = true)
    @lombok.ToString.Exclude
    @lombok.EqualsAndHashCode.Exclude
    private List<Enrollment> enrollments = new ArrayList<>();

    /**
     * One-to-many relationship with AttendanceSession.
     * A subject has many attendance sessions (one per teacher-date combination).
     */
    @OneToMany(mappedBy = "subject", cascade = CascadeType.ALL, orphanRemoval = true)
    @lombok.ToString.Exclude
    @lombok.EqualsAndHashCode.Exclude
    private List<AttendanceSession> attendanceSessions = new ArrayList<>();

    /**
     * One-to-many relationship with AttendanceRecord.
     * Attendance records are grouped and linked to subjects.
     */
    @OneToMany(mappedBy = "subject", cascade = CascadeType.ALL, orphanRemoval = true)
    @lombok.ToString.Exclude
    @lombok.EqualsAndHashCode.Exclude
    private List<AttendanceRecord> attendanceRecords = new ArrayList<>();

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;
}
