package com.attendx.repository;

import com.attendx.entity.Enrollment;
import com.attendx.entity.Student;
import com.attendx.entity.Subject;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface EnrollmentRepository extends JpaRepository<Enrollment, Long> {
    Optional<Enrollment> findByStudentAndSubject(Student student, Subject subject);
    List<Enrollment> findByStudent(Student student);
    List<Enrollment> findBySubject(Subject subject);
}
