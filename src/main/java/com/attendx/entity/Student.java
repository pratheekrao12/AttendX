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
 * Student entity representing a student user profile.
 * 
 * ER Relationship:
 * - Student 1---1 User (via @OneToOne mapping, Student owns the relationship)
 * - Student 1---* Enrollment (students can enroll in multiple subjects)
 * - Student 1---* AttendanceRecord (student can have many attendance records)
 */
@Entity
@Table(name = "students")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Student {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * One-to-one mapping with User.
     * Student profile extends User with additional student-specific fields.
     */
    @OneToOne(optional = false)
    @JoinColumn(name = "user_id", unique = true, nullable = false)
    private User user;

    @Column(nullable = false, unique = true)
    @NotBlank(message = "Enrollment number is required")
    private String enrollmentNumber;

    @Column(unique = true)
    private String admissionNumber;

    @Column(name = "admission_year")
    private Integer admissionYear;

    /**
     * One-to-many relationship with Enrollment.
     * A student can be enrolled in multiple subjects.
     */
    @OneToMany(mappedBy = "student", cascade = CascadeType.ALL, orphanRemoval = true)
    @lombok.ToString.Exclude
    @lombok.EqualsAndHashCode.Exclude
    private List<Enrollment> enrollments = new ArrayList<>();

    /**
     * One-to-many relationship with AttendanceRecord.
     * A student can have many attendance records across all subjects/dates.
     */
    @OneToMany(mappedBy = "student", cascade = CascadeType.ALL, orphanRemoval = true)
    @lombok.ToString.Exclude
    @lombok.EqualsAndHashCode.Exclude
    private List<AttendanceRecord> attendanceRecords = new ArrayList<>();

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;
}
