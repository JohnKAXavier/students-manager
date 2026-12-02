package com.vinsguru.students.service;

import com.vinsguru.students.dto.StudentRequest;
import com.vinsguru.students.dto.StudentResponse;
import com.vinsguru.students.entity.Student;
import com.vinsguru.students.exceptions.StudentNotFoundException;
import com.vinsguru.students.mapper.StudentMapper;
import com.vinsguru.students.repository.StudentRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class StudentService {

    private final StudentRepository repository;

    public StudentService(StudentRepository repository) {
        this.repository = repository;
    }

    @Transactional(readOnly = true)
    public List<StudentResponse> findAll(String className, String name) {
        String classFilter = normalize(className);
        String nameFilter = normalize(name);
        List<Student> students;
        if (classFilter == null && nameFilter == null) {
            students = repository.findAll();
        } else if (nameFilter == null) {
            students = repository.findByClassNameIgnoreCase(classFilter);
        } else if (classFilter == null) {
            students = repository.findByNameContainingIgnoreCase(nameFilter);
        } else {
            students = repository.findByClassNameIgnoreCaseAndNameContainingIgnoreCase(classFilter, nameFilter);
        }
        return students.stream().map(StudentMapper::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public StudentResponse findById(Long id) {
        return StudentMapper.toResponse(getOrThrow(id));
    }

    public StudentResponse create(StudentRequest request) {
        return StudentMapper.toResponse(repository.save(StudentMapper.toEntity(request)));
    }

    public StudentResponse update(Long id, StudentRequest request) {
        Student student = getOrThrow(id);
        StudentMapper.updateEntity(student, request);
        return StudentMapper.toResponse(repository.save(student));
    }

    public void delete(Long id) {
        repository.delete(getOrThrow(id));
    }

    private static String normalize(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private Student getOrThrow(Long id) {
        return repository.findById(id).orElseThrow(() -> new StudentNotFoundException(id));
    }
}
