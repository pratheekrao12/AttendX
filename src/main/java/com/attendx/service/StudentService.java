package com.attendx.service;

import com.attendx.dto.StudentDTO;
import com.attendx.entity.Role;
import com.attendx.entity.Student;
import com.attendx.entity.User;
import com.attendx.repository.RoleRepository;
import com.attendx.repository.StudentRepository;
import com.attendx.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * Service layer for Student entity.
 * Handles CRUD operations and business logic for students.
 */
@Service
@RequiredArgsConstructor
@Transactional
public class StudentService {
    private final StudentRepository studentRepository;
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;

    /**
     * Create a new student with associated user.
     * 
     * @param studentDTO DTO containing student details
     * @return saved StudentDTO
     */
    public StudentDTO createStudent(StudentDTO studentDTO) {
        // Check if enrollment number already exists
        Optional<Student> existing = studentRepository.findByEnrollmentNumber(studentDTO.getEnrollmentNumber());
        if (existing.isPresent()) {
            throw new IllegalArgumentException("Enrollment number already exists: " + studentDTO.getEnrollmentNumber());
        }

        // Create user
        User user = new User();
        user.setUsername(studentDTO.getUsername());
        user.setEmail(studentDTO.getEmail());
        user.setFullName(studentDTO.getFullName());
        user.setPasswordHash(passwordEncoder.encode("student123")); // Default password
        user.setEnabled(true);

        // Assign STUDENT role
        Role studentRole = roleRepository.findByName(Role.RoleName.STUDENT)
                .orElseThrow(() -> new RuntimeException("STUDENT role not found"));
        user.setRoles(List.of(studentRole));

        User savedUser = userRepository.save(user);

        // Create student
        Student student = new Student();
        student.setUser(savedUser);
        student.setEnrollmentNumber(studentDTO.getEnrollmentNumber());
        student.setAdmissionNumber(studentDTO.getAdmissionNumber());
        student.setAdmissionYear(studentDTO.getAdmissionYear());
        Student savedStudent = studentRepository.save(student);

        return mapToDTO(savedStudent);
    }

    /**
     * Update an existing student.
     * 
     * @param id student ID
     * @param studentDTO updated student details
     * @return updated StudentDTO
     */
    public StudentDTO updateStudent(Long id, StudentDTO studentDTO) {
        Student student = studentRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Student not found with ID: " + id));

        // Update student fields
        if (studentDTO.getAdmissionNumber() != null) {
            student.setAdmissionNumber(studentDTO.getAdmissionNumber());
        }
        if (studentDTO.getAdmissionYear() != null) {
            student.setAdmissionYear(studentDTO.getAdmissionYear());
        }

        // Update associated user fields
        User user = student.getUser();
        if (studentDTO.getFullName() != null) {
            user.setFullName(studentDTO.getFullName());
        }
        if (studentDTO.getEmail() != null) {
            user.setEmail(studentDTO.getEmail());
        }
        userRepository.save(user);

        Student updatedStudent = studentRepository.save(student);
        return mapToDTO(updatedStudent);
    }

    /**
     * Delete a student by ID.
     * 
     * @param id student ID
     */
    public void deleteStudent(Long id) {
        Student student = studentRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Student not found with ID: " + id));

        // Delete associated user as well (cascade is handled by JPA)
        studentRepository.delete(student);
    }

    /**
     * Get a student by ID.
     * 
     * @param id student ID
     * @return StudentDTO
     */
    @Transactional(readOnly = true)
    public StudentDTO getStudentById(Long id) {
        Student student = studentRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Student not found with ID: " + id));
        return mapToDTO(student);
    }

    /**
     * Search for students by enrollment number.
     * 
     * @param enrollmentNumber enrollment number to search
     * @return Optional<StudentDTO>
     */
    @Transactional(readOnly = true)
    public Optional<StudentDTO> searchByEnrollmentNumber(String enrollmentNumber) {
        return studentRepository.findByEnrollmentNumber(enrollmentNumber)
                .map(this::mapToDTO);
    }

    /**
     * Search for students by username.
     * 
     * @param username username to search
     * @return Optional<StudentDTO>
     */
    @Transactional(readOnly = true)
    public Optional<StudentDTO> searchByUsername(String username) {
        return userRepository.findByUsername(username)
                .flatMap(user -> studentRepository.findByUser_Id(user.getId()))
                .map(this::mapToDTO);
    }

    /**
     * Get all students.
     * 
     * @return List of StudentDTOs
     */
    @Transactional(readOnly = true)
    public List<StudentDTO> getAllStudents() {
        return studentRepository.findAll().stream()
                .map(this::mapToDTO)
                .collect(Collectors.toList());
    }

    /**
     * Get a student by user ID.
     * 
     * @param userId user ID
     * @return Optional<StudentDTO>
     */
    @Transactional(readOnly = true)
    public Optional<StudentDTO> getStudentByUserId(Long userId) {
        return studentRepository.findByUser_Id(userId)
                .map(this::mapToDTO);
    }

    /**
     * Count total students.
     * 
     * @return total number of students
     */
    @Transactional(readOnly = true)
    public long countStudents() {
        return studentRepository.count();
    }

    /**
     * Map Student entity to StudentDTO.
     * 
     * @param student Student entity
     * @return StudentDTO
     */
    private StudentDTO mapToDTO(Student student) {
        if (student == null || student.getUser() == null) {
            return null;
        }
        return new StudentDTO(
            student.getId(),
            student.getUser().getId(),
            student.getEnrollmentNumber(),
            student.getAdmissionNumber(),
            student.getAdmissionYear(),
            student.getUser().getFullName(),
            student.getUser().getEmail(),
            student.getUser().getUsername(),
            student.getCreatedAt()
        );
    }
}
