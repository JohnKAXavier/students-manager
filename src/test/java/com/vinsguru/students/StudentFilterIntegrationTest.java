package com.vinsguru.students;

import static org.assertj.core.api.Assertions.assertThat;

import com.vinsguru.students.dto.StudentRequest;
import com.vinsguru.students.dto.StudentResponse;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.resttestclient.TestRestTemplate;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureTestRestTemplate;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureTestRestTemplate
@Transactional
class StudentFilterIntegrationTest {

    private static final String URL = "/api/students";

    @Autowired
    private TestRestTemplate rest;

    // HTTP-created data is not rolled back, so every test uses its own unique values.
    private static String unique(String prefix) {
        return prefix + UUID.randomUUID().toString().substring(0, 8);
    }

    private StudentResponse create(String name, String className) {
        return rest.postForObject(URL, new StudentRequest(name, 15, className), StudentResponse.class);
    }

    private ResponseEntity<List<StudentResponse>> search(String query, Object... params) {
        return rest.exchange(URL + query, HttpMethod.GET, null, new ParameterizedTypeReference<>() {}, params);
    }

    private ResponseEntity<ProblemDetail> searchExpectingError(String query, Object... params) {
        return rest.getForEntity(URL + query, ProblemDetail.class, params);
    }

    @Test
    @DisplayName("Should filter students by class only")
    void shouldFilterByClass() {
        String classA = unique("cls");
        String classB = unique("cls");
        StudentResponse inA = create("Ana", classA);
        create("Bia", classB);

        ResponseEntity<List<StudentResponse>> response = search("?className={c}", classA);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).containsExactly(inA);
    }

    @Test
    @DisplayName("Should match class exactly and ignore case")
    void shouldMatchClassExactlyIgnoringCase() {
        String className = unique("cls");
        StudentResponse student = create("Ana", className);

        List<StudentResponse> upper = search("?className={c}", className.toUpperCase()).getBody();
        List<StudentResponse> partial = search("?className={c}", className.substring(0, className.length() - 2)).getBody();

        assertThat(upper).containsExactly(student);
        assertThat(partial).isEmpty();
    }

    @Test
    @DisplayName("Should search by partial name ignoring case")
    void shouldSearchByPartialNameIgnoringCase() {
        String tag = unique("zq");
        StudentResponse first = create("Ana " + tag, "10A");
        StudentResponse second = create("Bia " + tag, "10B");
        create("Cris " + unique("zq"), "10A");

        List<StudentResponse> found = search("?name={n}", tag.toUpperCase().substring(1, 7)).getBody();

        assertThat(found).containsExactlyInAnyOrder(first, second);
    }

    @Test
    @DisplayName("Should apply class and name filters together")
    void shouldCombineFilters() {
        String tag = unique("tag");
        String classA = unique("cls");
        String classB = unique("cls");
        StudentResponse match = create("Ana " + tag, classA);
        create("Bob " + tag, classA);
        create("Ana " + tag, classB);

        List<StudentResponse> found = search("?className={c}&name={n}", classA, "ana " + tag).getBody();

        assertThat(found).containsExactly(match);
    }

    @Test
    @DisplayName("Should return 200 and an empty list when nothing matches")
    void shouldReturnEmptyListWhenNoMatches() {
        ResponseEntity<List<StudentResponse>> response = search("?className={c}", unique("none"));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isEmpty();
    }

    @Test
    @DisplayName("Should return all students when no parameters are given")
    void shouldReturnAllWithoutParameters() {
        StudentResponse first = create("Ana", unique("cls"));
        StudentResponse second = create("Bia", unique("cls"));

        ResponseEntity<List<StudentResponse>> response = search("");

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).contains(first, second);
    }

    @Test
    @DisplayName("Should ignore blank parameters")
    void shouldIgnoreBlankParameters() {
        StudentResponse first = create("Ana", unique("cls"));
        StudentResponse second = create("Bia", unique("cls"));

        ResponseEntity<List<StudentResponse>> response = search("?className={c}&name={n}", "", "   ");

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).contains(first, second);
    }

    @Test
    @DisplayName("Should trim surrounding spaces from parameters")
    void shouldTrimParameters() {
        String tag = unique("tag");
        String className = unique("cls");
        StudentResponse student = create("Ana " + tag, className);

        List<StudentResponse> found =
                search("?className={c}&name={n}", " " + className + " ", " " + tag + " ").getBody();

        assertThat(found).containsExactly(student);
    }

    @Test
    @DisplayName("Should treat percent sign in name as a literal character")
    void shouldTreatPercentAsLiteral() {
        String tag = unique("pc");
        StudentResponse literal = create("Ana%" + tag, "10A");
        create("AnaX" + tag, "10A");

        List<StudentResponse> found = search("?name={n}", "%" + tag).getBody();

        assertThat(found).containsExactly(literal);
    }

    @Test
    @DisplayName("Should treat underscore in name as a literal character")
    void shouldTreatUnderscoreAsLiteral() {
        String tag = unique("us");
        StudentResponse literal = create("Ana_" + tag, "10A");
        create("AnaX" + tag, "10A");

        List<StudentResponse> found = search("?name={n}", "_" + tag).getBody();

        assertThat(found).containsExactly(literal);
    }

    @Test
    @DisplayName("Should return 200 and an empty list for a filter longer than the stored limit")
    void shouldReturnEmptyListForOverlongFilter() {
        ResponseEntity<List<StudentResponse>> response = search("?name={n}", "a".repeat(101));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isEmpty();
    }

    @Test
    @DisplayName("Should not treat a comma inside a single value as a repeated parameter")
    void shouldAcceptCommaInSingleValue() {
        String tag = unique("cm");
        StudentResponse student = create("Smith, John " + tag, "10A");

        ResponseEntity<List<StudentResponse>> response = search("?name={n}", ", John " + tag);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).containsExactly(student);
    }

    @Test
    @DisplayName("Should return 400 ProblemDetail when className is repeated")
    void shouldReturn400WhenClassNameRepeated() {
        ResponseEntity<ProblemDetail> response = searchExpectingError("?className={a}&className={b}", "10A", "11B");

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getStatus()).isEqualTo(400);
        assertThat(response.getBody().getTitle()).isEqualTo("Invalid request parameter");
        assertThat(response.getBody().getDetail()).isEqualTo("Parameter className must be provided only once");
    }

    @Test
    @DisplayName("Should return 400 ProblemDetail when name is repeated")
    void shouldReturn400WhenNameRepeated() {
        ResponseEntity<ProblemDetail> response = searchExpectingError("?name={a}&name={b}", "Al", "Bo");

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getDetail()).isEqualTo("Parameter name must be provided only once");
    }

    @Test
    @DisplayName("Should return 400 ProblemDetail when a repeated parameter has a blank occurrence")
    void shouldReturn400WhenRepeatedParameterIsBlank() {
        ResponseEntity<ProblemDetail> response = searchExpectingError("?name={a}&name={b}", "", "Al");

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getStatus()).isEqualTo(400);
    }
}
