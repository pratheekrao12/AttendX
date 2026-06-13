package com.attendx.service;

import com.attendx.dto.EnrollmentDTO;
import com.attendx.entity.Enrollment;
import com.attendx.entity.Student;
import com.attendx.entity.Subject;
import com.attendx.repository.EnrollmentRepository;
import com.attendx.repository.StudentRepository;
import com.attendx.repository.SubjectRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * Service layer for Enrollment entity.
 * Handles enrollment operations and business logic.
 */
@Service
@RequiredArgsConstructor
@Transactional
public class EnrollmentService {
    private final EnrollmentRepository enrollmentRepository;
    private final StudentRepository studentRepository;
    private final SubjectRepository subjectRepository;

    /**
     * Enroll a student in a subject.
     * 
     * @param studentId student ID
     * @param subjectId subject ID
     * @return EnrollmentDTO
     */
    public EnrollmentDTO enrollStudent(Long studentId, Long subjectId) {
        Student student = studentRepository.findById(studentId)
                .orElseThrow(() -> new RuntimeException("Student not found with ID: " + studentId));
        Subject subject = subjectRepository.findById(subjectId)
                .orElseThrow(() -> new RuntimeException("Subject not found with ID: " + subjectId));

        // Check if already enrolled
        Optional<Enrollment> existing = enrollmentRepository.findByStudentAndSubject(student, subject);
        if (existing.isPresent()) {
            throw new IllegalArgumentException("Student is already enrolled in this subject");
        }

        Enrollment enrollment = new Enrollment();
        enrollment.setStudent(student);
        enrollment.setSubject(subject);
        enrollment.setEnrolledOn(LocalDate.now());

        Enrollment savedEnrollment = enrollmentRepository.save(enrollment);
        return mapToDTO(savedEnrollment);
    }

    /**
     * Remove a student's enrollment from a subject.
     * 
     * @param studentId student ID
     * @param subjectId subject ID
     */
    public void removeEnrollment(Long studentId, Long subjectId) {
        Student student = studentRepository.findById(studentId)
                .orElseThrow(() -> new RuntimeException("Student not found with ID: " + studentId));
        Subject subject = subjectRepository.findById(subjectId)
                .orElseThrow(() -> new RuntimeException("Subject not found with ID: " + subjectId));

        Enrollment enrollment = enrollmentRepository.findByStudentAndSubject(student, subject)
                .orElseThrow(() -> new RuntimeException("Enrollment not found"));

        enrollmentRepository.delete(enrollment);
    }

    /**
     * Get all enrollments for a student.
     * 
     * @param studentId student ID
     * @return List of EnrollmentDTOs
     */
    @Transactional(readOnly = true)
    public List<EnrollmentDTO> getEnrollmentsForStudent(Long studentId) {
        Student student = studentRepository.findById(studentId)
                .orElseThrow(() -> new RuntimeException("Student not found with ID: " + studentId));
        return enrollmentRepository.findByStudent(student).stream()
                .map(this::mapToDTO)
                .collect(Collectors.toList());
    }

    /**
     * Get all enrolled subjects for a student.
     * 
     * @param studentId student ID
     * @return List of subject IDs
     */
    @Transactional(readOnly = true)
    public List<Long> getEnrolledSubjectIds(Long studentId) {
        Student student = studentRepository.findById(studentId)
                .orElseThrow(() -> new RuntimeException("Student not found with ID: " + studentId));
        return enrollmentRepository.findByStudent(student).stream()
                .map(e -> e.getSubject().getId())
                .collect(Collectors.toList());
    }

    /**
     * Get all students enrolled in a subject.
     * 
     * @param subjectId subject ID
     * @return List of EnrollmentDTOs
     */
    @Transactional(readOnly = true)
    public List<EnrollmentDTO> getStudentsForSubject(Long subjectId) {
        Subject subject = subjectRepository.findById(subjectId)
                .orElseThrow(() -> new RuntimeException("Subject not found with ID: " + subjectId));
        return enrollmentRepository.findBySubject(subject).stream()
                .map(this::mapToDTO)
                .collect(Collectors.toList());
    }

    /**
     * Get all enrolled student IDs for a subject.
     * 
     * @param subjectId subject ID
     * @return List of student IDs
     */
    @Transactional(readOnly = true)
    public List<Long> getEnrolledStudentIds(Long subjectId) {
        Subject subject = subjectRepository.findById(subjectId)
                .orElseThrow(() -> new RuntimeException("Subject not found with ID: " + subjectId));
        return enrollmentRepository.findBySubject(subject).stream()
                .map(e -> e.getStudent().getId())
                .collect(Collectors.toList());
    }

    /**
     * Check if a student is enrolled in a subject.
     * 
     * @param studentId student ID
     * @param subjectId subject ID
     * @return true if enrolled, false otherwise
     */
    @Transactional(readOnly = true)
    public boolean isEnrolled(Long studentId, Long subjectId) {
        Student student = studentRepository.findById(studentId)
                .orElseThrow(() -> new RuntimeException("Student not found with ID: " + studentId));
        Subject subject = subjectRepository.findById(subjectId)
                .orElseThrow(() -> new RuntimeException("Subject not found with ID: " + subjectId));
        return enrollmentRepository.findByStudentAndSubject(student, subject).isPresent();
    }

    /**
     * Count total enrollments.
     * 
     * @return total number of enrollments
     */
    @Transactional(readOnly = true)
    public long countEnrollments() {
        return enrollmentRepository.count();
    }

    /**
     * Map Enrollment entity to EnrollmentDTO.
     * 
     * @param enrollment Enrollment entity
     * @return EnrollmentDTO
     */
    private EnrollmentDTO mapToDTO(Enrollment enrollment) {
        if (enrollment == null || enrollment.getStudent() == null || enrollment.getSubject() == null
            || enrollment.getStudent().getUser() == null) {
            return null;
        }
        return new EnrollmentDTO(
            enrollment.getId(),
            enrollment.getStudent().getId(),
            enrollment.getSubject().getId(),
            enrollment.getStudent().getUser().getFullName(),
            enrollment.getSubject().getName(),
            enrollment.getEnrolledOn(),
            enrollment.getCreatedAt()
        );
    }
}
