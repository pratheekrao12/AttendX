package com.attendx.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Teacher entity representing a teacher user profile.
 * 
 * ER Relationship:
 * - Teacher 1---1 User (via @OneToOne mapping, Teacher owns the relationship)
 * - Teacher *---* Subject (many-to-many, linked via subject_teachers table)
 * - Teacher 1---* AttendanceRecord (teacher can mark attendance for many students)
 * - Teacher 1---* AttendanceSession (teacher conducts many attendance sessions)
 */
@Entity
@Table(name = "teachers")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Teacher {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * One-to-one mapping with User.
     * Teacher profile extends User with additional teacher-specific fields.
     */
    @OneToOne(optional = false)
    @JoinColumn(name = "user_id", unique = true, nullable = false)
    private User user;

    @Column(nullable = false, unique = true)
    @NotBlank(message = "Employee ID is required")
    private String employeeId;

    @Column(length = 128)
    private String department;

    /**
     * Many-to-many relationship with Subject.
     * A teacher can teach multiple subjects; a subject can have multiple teachers.
     */
    @ManyToMany(cascade = {CascadeType.DETACH, CascadeType.MERGE, CascadeType.PERSIST, CascadeType.REFRESH})
    @JoinTable(
        name = "subject_teachers",
        joinColumns = @JoinColumn(name = "teacher_id"),
        inverseJoinColumns = @JoinColumn(name = "subject_id")
    )
    @lombok.ToString.Exclude
    @lombok.EqualsAndHashCode.Exclude
    private List<Subject> subjects = new ArrayList<>();

    /**
     * One-to-many relationship with AttendanceSession.
     * A teacher conducts many attendance sessions across different subjects and dates.
     */
    @OneToMany(mappedBy = "teacher", cascade = CascadeType.ALL, orphanRemoval = true)
    @lombok.ToString.Exclude
    @lombok.EqualsAndHashCode.Exclude
    private List<AttendanceSession> attendanceSessions = new ArrayList<>();

    /**
     * One-to-many relationship with AttendanceRecord.
     * Records teacher who marked the attendance.
     */
    @OneToMany(mappedBy = "teacher", cascade = CascadeType.ALL, orphanRemoval = true)
    @lombok.ToString.Exclude
    @lombok.EqualsAndHashCode.Exclude
    private List<AttendanceRecord> attendanceRecords = new ArrayList<>();

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;
}
