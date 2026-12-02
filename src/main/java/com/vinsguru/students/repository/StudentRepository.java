package com.vinsguru.students.repository;

import com.vinsguru.students.entity.Student;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface StudentRepository extends JpaRepository<Student, Long> {

    List<Student> findByClassNameIgnoreCase(String className);

    List<Student> findByNameContainingIgnoreCase(String name);

    List<Student> findByClassNameIgnoreCaseAndNameContainingIgnoreCase(String className, String name);
}
