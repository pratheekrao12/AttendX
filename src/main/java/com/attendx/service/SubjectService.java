package com.attendx.service;

import com.attendx.dto.SubjectDTO;
import com.attendx.entity.Subject;
import com.attendx.entity.Teacher;
import com.attendx.repository.SubjectRepository;
import com.attendx.repository.TeacherRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * Service layer for Subject entity.
 * Handles CRUD operations and business logic for subjects.
 */
@Service
@RequiredArgsConstructor
@Transactional
public class SubjectService {
    private final SubjectRepository subjectRepository;
    private final TeacherRepository teacherRepository;

    /**
     * Create a new subject.
     * 
     * @param subjectDTO DTO containing subject details
     * @return saved SubjectDTO
     */
    public SubjectDTO createSubject(SubjectDTO subjectDTO) {
        // Check if subject code already exists
        Optional<Subject> existing = subjectRepository.findByCode(subjectDTO.getCode());
        if (existing.isPresent()) {
            throw new IllegalArgumentException("Subject code already exists: " + subjectDTO.getCode());
        }

        Subject subject = new Subject();
        subject.setCode(subjectDTO.getCode());
        subject.setName(subjectDTO.getName());
        subject.setDescription(subjectDTO.getDescription());
        subject.setCredits(subjectDTO.getCredits());

        // Assign teachers if provided
        if (subjectDTO.getTeacherIds() != null && !subjectDTO.getTeacherIds().isEmpty()) {
            List<Teacher> teachers = teacherRepository.findAllById(subjectDTO.getTeacherIds());
            subject.setTeachers(teachers);
        }

        Subject savedSubject = subjectRepository.save(subject);
        return mapToDTO(savedSubject);
    }

    /**
     * Update an existing subject.
     * 
     * @param id subject ID
     * @param subjectDTO updated subject details
     * @return updated SubjectDTO
     */
    public SubjectDTO updateSubject(Long id, SubjectDTO subjectDTO) {
        Subject subject = subjectRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Subject not found with ID: " + id));

        if (subjectDTO.getName() != null) {
            subject.setName(subjectDTO.getName());
        }
        if (subjectDTO.getDescription() != null) {
            subject.setDescription(subjectDTO.getDescription());
        }
        if (subjectDTO.getCredits() != null) {
            subject.setCredits(subjectDTO.getCredits());
        }

        // Update teachers if provided
        if (subjectDTO.getTeacherIds() != null) {
            List<Teacher> teachers = teacherRepository.findAllById(subjectDTO.getTeacherIds());
            subject.setTeachers(teachers);
        }

        Subject updatedSubject = subjectRepository.save(subject);
        return mapToDTO(updatedSubject);
    }

    /**
     * Delete a subject by ID.
     * 
     * @param id subject ID
     */
    public void deleteSubject(Long id) {
        Subject subject = subjectRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Subject not found with ID: " + id));
        subjectRepository.delete(subject);
    }

    /**
     * Get a subject by ID.
     * 
     * @param id subject ID
     * @return SubjectDTO
     */
    @Transactional(readOnly = true)
    public SubjectDTO getSubjectById(Long id) {
        Subject subject = subjectRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Subject not found with ID: " + id));
        return mapToDTO(subject);
    }

    /**
     * Search for a subject by code.
     * 
     * @param code subject code
     * @return Optional<SubjectDTO>
     */
    @Transactional(readOnly = true)
    public Optional<SubjectDTO> searchByCode(String code) {
        return subjectRepository.findByCode(code)
                .map(this::mapToDTO);
    }

    /**
     * Get all subjects.
     * 
     * @return List of SubjectDTOs
     */
    @Transactional(readOnly = true)
    public List<SubjectDTO> getAllSubjects() {
        return subjectRepository.findAll().stream()
                .map(this::mapToDTO)
                .collect(Collectors.toList());
    }

    /**
     * Count total subjects.
     * 
     * @return total number of subjects
     */
    @Transactional(readOnly = true)
    public long countSubjects() {
        return subjectRepository.count();
    }

    /**
     * Map Subject entity to SubjectDTO.
     * 
     * @param subject Subject entity
     * @return SubjectDTO
     */
    private SubjectDTO mapToDTO(Subject subject) {
        if (subject == null) {
            return null;
        }
        return new SubjectDTO(
            subject.getId(),
            subject.getCode(),
            subject.getName(),
            subject.getDescription(),
            subject.getCredits(),
            subject.getTeachers() != null ? subject.getTeachers().stream().map(Teacher::getId).collect(Collectors.toList()) : new ArrayList<>(),
            subject.getCreatedAt()
        );
    }
}
