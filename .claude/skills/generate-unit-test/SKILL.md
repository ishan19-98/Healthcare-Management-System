---
name: generate-unit-test
description: Write and run JUnit 5 unit tests for a Java class in one of this repo's Spring Boot microservices. Use when the user asks to add, generate or write unit tests for a controller, service or other class.
argument-hint: <ClassName> [service-name]
---

# Generate unit tests

Target: $ARGUMENTS. If no class is given, ask which one. Test only that class.

## Steps

1. **Read first.** Read the class, its DTOs, its exceptions, `GlobalExceptionHandler`, and any existing tests. Follow the style of `patient-micro-service/src/test/java/com/controller/PatientControllerTest.java`.
2. **Check dependencies.** `spring-boot-starter-test` already includes JUnit 5, Mockito and MockMvc. Add it to the service's `pom.xml` with `test` scope only if it is missing (currently `doctor-micro-service`).
3. **Write the test** in the same package under `src/test/java`, named `<ClassName>Test`.
   - Use `@ExtendWith(MockitoExtension.class)` and mock every collaborator. Do not start a Spring context, database, Kafka or Eureka.
   - **Controller:** use `MockMvcBuilders.standaloneSetup(...)` with `GlobalExceptionHandler` as advice. `@WebMvcTest` does not suit these services, because their main classes enable JPA repositories.
   - **Service:** call the methods directly with mocked repositories and clients. Use `ArgumentCaptor` to check what is saved or sent.
4. **Cover each public method:** success, invalid or missing input, not found, conflicts, and failures of collaborators. Group tests by method with `@Nested`, and use `@ParameterizedTest` for similar inputs.
5. **Run only the new tests** from the service folder:
   `./mvnw -B -ntp test -Dtest=<ClassName>Test`
   Do not run `clean` without asking, because `target/` may hold files that exist nowhere else.
6. **Fix and rerun** until the tests pass. Never weaken an assertion just to make a test pass.
7. **Report** the number of tests, what they cover, and the run command.

## Rules

- Do not change production code. If a test exposes a bug, report it and ask; do not write a test that treats the bug as correct.
- Do not commit unless asked.
