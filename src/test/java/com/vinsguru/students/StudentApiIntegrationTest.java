package com.vinsguru.students;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;

import com.vinsguru.students.dto.StudentRequest;
import com.vinsguru.students.dto.StudentResponse;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.resttestclient.TestRestTemplate;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureTestRestTemplate;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureTestRestTemplate
@Transactional
class StudentApiIntegrationTest {

    private static final String URL = "/api/students";

    @Autowired
    private TestRestTemplate rest;

    private StudentResponse create(String name, int age, String className) {
        return rest.postForObject(URL, new StudentRequest(name, age, className), StudentResponse.class);
    }

    @Test
    @DisplayName("Should create a student and return 201")
    void shouldCreateStudent() {
        ResponseEntity<StudentResponse> response =
                rest.postForEntity(URL, new StudentRequest("Alice", 15, "10A"), StudentResponse.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().id()).isNotNull();
        assertThat(response.getBody().name()).isEqualTo("Alice");
        assertThat(response.getBody().className()).isEqualTo("10A");
        assertEquals(1,2);
    }

    @Test
    @DisplayName("Should return all students")
    void shouldReturnAllStudents() {
        StudentResponse created = create("Bob", 16, "11B");

        ResponseEntity<List<StudentResponse>> response = rest.exchange(
                URL, HttpMethod.GET, null, new ParameterizedTypeReference<>() {});

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).contains(created);
        assertEquals(1,2);
    }

    @Test
    @DisplayName("Should return a student by id")
    void shouldReturnStudentById() {
        StudentResponse created = create("Carol", 14, "9C");

        StudentResponse found = rest.getForObject(URL + "/" + created.id(), StudentResponse.class);

        assertThat(found).isEqualTo(created);
    }

    @Test
    @DisplayName("Should update a student")
    void shouldUpdateStudent() {
        StudentResponse created = create("Dan", 17, "12A");

        ResponseEntity<StudentResponse> response = rest.exchange(URL + "/" + created.id(), HttpMethod.PUT,
                new HttpEntity<>(new StudentRequest("Daniel", 18, "12B")), StudentResponse.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isEqualTo(new StudentResponse(created.id(), "Daniel", 18, "12B"));
    }

    @Test
    @DisplayName("Should delete a student and return 204")
    void shouldDeleteStudent() {
        StudentResponse created = create("Eve", 15, "10A");

        ResponseEntity<Void> response =
                rest.exchange(URL + "/" + created.id(), HttpMethod.DELETE, null, Void.class);
        ResponseEntity<ProblemDetail> after =
                rest.getForEntity(URL + "/" + created.id(), ProblemDetail.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
        assertThat(after.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    @DisplayName("Should return 404 ProblemDetail when student does not exist")
    void shouldReturn404WhenNotFound() {
        ResponseEntity<ProblemDetail> response = rest.getForEntity(URL + "/999999", ProblemDetail.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getStatus()).isEqualTo(404);
    }

    @Test
    @DisplayName("Should return 400 ProblemDetail when request is invalid")
    void shouldReturn400WhenInvalid() {
        ResponseEntity<ProblemDetail> response =
                rest.postForEntity(URL, new StudentRequest("", 0, ""), ProblemDetail.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getStatus()).isEqualTo(400);
    }
}
