# Implementation Plan: Task #5

## Summary
Add optional `className` (exact, case-insensitive) and `name` (contains, case-insensitive) filters to `GET /api/students`, plus filter controls, empty-state messages and a save notice in the SPA. Implements the decisions in the analysis comment on issue #5 (Q&A #1-22).

## Files

### New Files
| File | Purpose |
|------|---------|
| `src/main/java/com/vinsguru/students/exceptions/InvalidQueryParameterException.java` | Raised when a filter parameter is repeated; mapped to 400 |
| `src/test/java/com/vinsguru/students/StudentFilterIntegrationTest.java` | Integration tests for the filters (existing style) |

### Modified Files
| File | Change |
|------|--------|
| `src/main/java/com/vinsguru/students/controller/StudentController.java` | `findAll` accepts the filter params, rejects repeated ones, delegates to the service |
| `src/main/java/com/vinsguru/students/service/StudentService.java` | `findAll(className, name)`: trim, treat blank as absent, pick the repository query |
| `src/main/java/com/vinsguru/students/repository/StudentRepository.java` | Three derived query methods |
| `src/main/java/com/vinsguru/students/advice/GlobalExceptionHandler.java` | Handler for `InvalidQueryParameterException` -> 400 `ProblemDetail` |
| `src/main/resources/static/index.html` | Filter bar, class dropdown, debounced name search, Clear filters, empty-state rows, save notice |

## Implementation Details

### StudentRepository (derived queries; `Containing` escapes `%` and `_`, so wildcards are literal)
```java
List<Student> findByClassNameIgnoreCase(String className);
List<Student> findByNameContainingIgnoreCase(String name);
List<Student> findByClassNameIgnoreCaseAndNameContainingIgnoreCase(String className, String name);
```

### StudentService (all filter logic lives here; order left unspecified as decided)
```java
@Transactional(readOnly = true)
public List<StudentResponse> findAll(String className, String name) {
    String classFilter = normalize(className);   // null/blank -> null, else trimmed
    String nameFilter = normalize(name);
    List<Student> students;
    if (classFilter == null && nameFilter == null) students = repository.findAll();
    else if (nameFilter == null) students = repository.findByClassNameIgnoreCase(classFilter);
    else if (classFilter == null) students = repository.findByNameContainingIgnoreCase(nameFilter);
    else students = repository.findByClassNameIgnoreCaseAndNameContainingIgnoreCase(classFilter, nameFilter);
    return students.stream().map(StudentMapper::toResponse).toList();
}
private static String normalize(String v) { return v == null || v.isBlank() ? null : v.trim(); }
```
No length validation: over-long filters simply match nothing (200, empty list). No accent handling.

### StudentController
Spring joins a repeated `String` parameter into `"10A,11B"` and also comma-splits `List`/array bindings. Neither can tell a repeat from a value that contains a comma (e.g. `name=Smith, John`). So the controller binds the raw multi-map and checks each filter has at most one value:
```java
@GetMapping
public List<StudentResponse> findAll(@RequestParam MultiValueMap<String, String> params) {
    return service.findAll(single(params, "className"), single(params, "name"));
}
private static String single(MultiValueMap<String, String> p, String key) {
    List<String> v = p.get(key);
    if (v == null) return null;
    if (v.size() > 1) throw new InvalidQueryParameterException(key);  // any repeat, even blank ones
    return v.get(0);
}
```

### InvalidQueryParameterException and GlobalExceptionHandler
```java
public class InvalidQueryParameterException extends RuntimeException {
    public InvalidQueryParameterException(String parameter) {
        super("Parameter " + parameter + " must be provided only once");
    }
}
// GlobalExceptionHandler
@ExceptionHandler(InvalidQueryParameterException.class)
public ProblemDetail handleInvalidQueryParameter(InvalidQueryParameterException ex) {
    ProblemDetail p = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, ex.getMessage());
    p.setTitle("Invalid request parameter");
    return p;
}
```

### index.html (vanilla JS, no new files)
- Filter bar above the table, outside the add/edit `<form>`: `<select id="filterClass">` (first option "All classes"), `<input id="filterName" type="search">`, `<button id="clearFilters">Clear filters</button>`. New `<p id="notice" role="status">` (green) beside the existing `#error`.
- `activeFilters()`: class = select value if set; name = trimmed input value only when it has 2 or more characters (1 character is ignored). Builds the query string with `URLSearchParams`.
- `load()`: fetches `API?...` with the active filters and renders the rows. A request counter drops out-of-order (stale) responses. An empty result renders one `colspan=4` row: "No students match the filters" if any filter is active, otherwise "No results found".
- `refresh()`: fetches the unfiltered list to rebuild the class options, then calls `load()`. Options are merged case-insensitively (first spelling seen, sorted alphabetically). If the selected class no longer exists, the select resets to "All classes". Used on page load and after add, update and delete.
- Class `change` calls `load()` immediately. Name `input` is debounced by about 300 ms and reloads only if the effective filters changed.
- Clear filters: reset the select and the name input, cancel the pending debounce, call the existing `resetForm()` (cancels any edit), then `load()`.
- After a successful add or update: `showNotice('Student saved successfully')`, which auto-hides after about 3 s (a new notice resets the timer). The filters are kept, so the saved student may be hidden. Deletes show no notice.
- Filters are not persisted across a page refresh.

## Test Plan
| Test | Scenario |
|------|----------|
| StudentFilterIntegrationTest.filterByClass | Only students of that class are returned |
| StudentFilterIntegrationTest.classMatchIsCaseInsensitiveAndExact | `10a` finds `10A`; a partial class name finds nothing |
| StudentFilterIntegrationTest.searchByPartialNameIgnoringCase | A lower-case fragment finds the matching names |
| StudentFilterIntegrationTest.combinedFilters | Class and name together return only the intersection |
| StudentFilterIntegrationTest.noMatchesReturnsEmptyList | 200 with an empty list, not 404 |
| StudentFilterIntegrationTest.noParametersReturnsAll | All created students are present |
| StudentFilterIntegrationTest.blankParametersAreIgnored | `className=&name=%20` behaves like no filters |
| StudentFilterIntegrationTest.parametersAreTrimmed | `className=%20X%20` matches class `X` |
| StudentFilterIntegrationTest.percentIsLiteral / underscoreIsLiteral | `%` and `_` in the name filter are not wildcards |
| StudentFilterIntegrationTest.overlongFilterReturnsEmptyList | A name over 100 characters gives 200 with an empty list |
| StudentFilterIntegrationTest.commaInSingleValueIsNotARepeat | `name=Smith, J` finds `Smith, John` |
| StudentFilterIntegrationTest.repeatedClassNameReturns400 / repeatedNameReturns400 | `ProblemDetail`, status 400, title "Invalid request parameter", detail names the parameter |
| StudentFilterIntegrationTest.repeatedBlankParameterReturns400 | `?name=&name=Al` is rejected |
| StudentApiIntegrationTest (existing) | Must keep passing |

Test style: same annotations as `StudentApiIntegrationTest` (`@SpringBootTest(RANDOM_PORT)`, `@AutoConfigureTestRestTemplate`, `@Transactional`, `@DisplayName` with short camelCase names, typed `ProblemDetail` / `List<StudentResponse>` bodies). HTTP-created data is not rolled back, so each test uses unique class names and name tokens (a prefix plus a random suffix) and asserts only on its own rows.
