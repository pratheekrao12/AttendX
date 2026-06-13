package com.attendx.service;

import com.attendx.dto.TeacherDTO;
import com.attendx.entity.Role;
import com.attendx.entity.Subject;
import com.attendx.entity.Teacher;
import com.attendx.entity.User;
import com.attendx.repository.RoleRepository;
import com.attendx.repository.SubjectRepository;
import com.attendx.repository.TeacherRepository;
import com.attendx.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * Service layer for Teacher entity.
 * Handles CRUD operations and business logic for teachers.
 */
@Service
@RequiredArgsConstructor
@Transactional
public class TeacherService {
    private final TeacherRepository teacherRepository;
    private final UserRepository userRepository;
    private final SubjectRepository subjectRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;

    /**
     * Create a new teacher with associated user.
     * 
     * @param teacherDTO DTO containing teacher details
     * @return saved TeacherDTO
     */
    public TeacherDTO createTeacher(TeacherDTO teacherDTO) {
        // Check if employee ID already exists
        Optional<Teacher> existing = teacherRepository.findByEmployeeId(teacherDTO.getEmployeeId());
        if (existing.isPresent()) {
            throw new IllegalArgumentException("Employee ID already exists: " + teacherDTO.getEmployeeId());
        }

        // Create user
        User user = new User();
        user.setUsername(teacherDTO.getUsername());
        user.setEmail(teacherDTO.getEmail());
        user.setFullName(teacherDTO.getFullName());
        user.setPasswordHash(passwordEncoder.encode("teacher123")); // Default password
        user.setEnabled(true);

        // Assign TEACHER role
        Role teacherRole = roleRepository.findByName(Role.RoleName.TEACHER)
                .orElseThrow(() -> new RuntimeException("TEACHER role not found"));
        user.setRoles(List.of(teacherRole));

        User savedUser = userRepository.save(user);

        // Create teacher
        Teacher teacher = new Teacher();
        teacher.setUser(savedUser);
        teacher.setEmployeeId(teacherDTO.getEmployeeId());
        teacher.setDepartment(teacherDTO.getDepartment());

        // Assign subjects if provided
        if (teacherDTO.getSubjectIds() != null && !teacherDTO.getSubjectIds().isEmpty()) {
            List<Subject> subjects = subjectRepository.findAllById(teacherDTO.getSubjectIds());
            teacher.setSubjects(subjects);
        }

        Teacher savedTeacher = teacherRepository.save(teacher);
        return mapToDTO(savedTeacher);
    }

    /**
     * Update an existing teacher.
     * 
     * @param id teacher ID
     * @param teacherDTO updated teacher details
     * @return updated TeacherDTO
     */
    public TeacherDTO updateTeacher(Long id, TeacherDTO teacherDTO) {
        Teacher teacher = teacherRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Teacher not found with ID: " + id));

        // Update teacher fields
        if (teacherDTO.getDepartment() != null) {
            teacher.setDepartment(teacherDTO.getDepartment());
        }

        // Update associated user fields
        User user = teacher.getUser();
        if (teacherDTO.getFullName() != null) {
            user.setFullName(teacherDTO.getFullName());
        }
        if (teacherDTO.getEmail() != null) {
            user.setEmail(teacherDTO.getEmail());
        }
        userRepository.save(user);

        // Update subjects if provided
        if (teacherDTO.getSubjectIds() != null) {
            List<Subject> subjects = subjectRepository.findAllById(teacherDTO.getSubjectIds());
            teacher.setSubjects(subjects);
        }

        Teacher updatedTeacher = teacherRepository.save(teacher);
        return mapToDTO(updatedTeacher);
    }

    /**
     * Delete a teacher by ID.
     * 
     * @param id teacher ID
     */
    public void deleteTeacher(Long id) {
        Teacher teacher = teacherRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Teacher not found with ID: " + id));
        teacherRepository.delete(teacher);
    }

    /**
     * Get a teacher by ID.
     * 
     * @param id teacher ID
     * @return TeacherDTO
     */
    @Transactional(readOnly = true)
    public TeacherDTO getTeacherById(Long id) {
        Teacher teacher = teacherRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Teacher not found with ID: " + id));
        return mapToDTO(teacher);
    }

    /**
     * Search for teachers by employee ID.
     * 
     * @param employeeId employee ID to search
     * @return Optional<TeacherDTO>
     */
    @Transactional(readOnly = true)
    public Optional<TeacherDTO> searchByEmployeeId(String employeeId) {
        return teacherRepository.findByEmployeeId(employeeId)
                .map(this::mapToDTO);
    }

    /**
     * Search for teachers by username.
     * 
     * @param username username to search
     * @return Optional<TeacherDTO>
     */
    @Transactional(readOnly = true)
    public Optional<TeacherDTO> searchByUsername(String username) {
        return userRepository.findByUsername(username)
                .flatMap(user -> teacherRepository.findByUser_Id(user.getId()))
                .map(this::mapToDTO);
    }

    /**
     * Get all teachers.
     * 
     * @return List of TeacherDTOs
     */
    @Transactional(readOnly = true)
    public List<TeacherDTO> getAllTeachers() {
        return teacherRepository.findAll().stream()
                .map(this::mapToDTO)
                .collect(Collectors.toList());
    }

    /**
     * Get a teacher by user ID.
     * 
     * @param userId user ID
     * @return Optional<TeacherDTO>
     */
    @Transactional(readOnly = true)
    public Optional<TeacherDTO> getTeacherByUserId(Long userId) {
        return teacherRepository.findByUser_Id(userId)
                .map(this::mapToDTO);
    }

    /**
     * Count total teachers.
     * 
     * @return total number of teachers
     */
    @Transactional(readOnly = true)
    public long countTeachers() {
        return teacherRepository.count();
    }

    /**
     * Assign a subject to a teacher.
     * 
     * @param teacherId teacher ID
     * @param subjectId subject ID
     */
    public void assignSubject(Long teacherId, Long subjectId) {
        Teacher teacher = teacherRepository.findById(teacherId)
                .orElseThrow(() -> new RuntimeException("Teacher not found with ID: " + teacherId));
        Subject subject = subjectRepository.findById(subjectId)
                .orElseThrow(() -> new RuntimeException("Subject not found with ID: " + subjectId));

        if (!teacher.getSubjects().contains(subject)) {
            teacher.getSubjects().add(subject);
            teacherRepository.save(teacher);
        }
    }

    /**
     * Remove a subject from a teacher.
     * 
     * @param teacherId teacher ID
     * @param subjectId subject ID
     */
    public void removeSubject(Long teacherId, Long subjectId) {
        Teacher teacher = teacherRepository.findById(teacherId)
                .orElseThrow(() -> new RuntimeException("Teacher not found with ID: " + teacherId));
        Subject subject = subjectRepository.findById(subjectId)
                .orElseThrow(() -> new RuntimeException("Subject not found with ID: " + subjectId));

        teacher.getSubjects().remove(subject);
        teacherRepository.save(teacher);
    }

    /**
     * Map Teacher entity to TeacherDTO.
     * 
     * @param teacher Teacher entity
     * @return TeacherDTO
     */
    private TeacherDTO mapToDTO(Teacher teacher) {
        if (teacher == null || teacher.getUser() == null) {
            return null;
        }
        return new TeacherDTO(
            teacher.getId(),
            teacher.getUser().getId(),
            teacher.getEmployeeId(),
            teacher.getDepartment(),
            teacher.getUser().getFullName(),
            teacher.getUser().getEmail(),
            teacher.getUser().getUsername(),
            teacher.getSubjects() != null ? teacher.getSubjects().stream().map(Subject::getId).collect(Collectors.toList()) : new ArrayList<>(),
            teacher.getCreatedAt()
        );
    }
}
