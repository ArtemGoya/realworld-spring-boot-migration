package io.spring.contract;

import static io.restassured.RestAssured.given;

import io.restassured.http.ContentType;
import io.restassured.response.Response;
import io.restassured.specification.RequestSpecification;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.web.server.LocalServerPort;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

/**
 * Base class of the contract tests: the full application on a random port, called over real HTTP.
 *
 * <p>Every test class gets its own SQLite database in a temporary file. The context is closed after
 * the class ({@code @DirtiesContext}), so the next class starts a new context and {@link #database}
 * creates a new file; without it all subclasses would share one cached context and one database.
 * Within a class, every test creates its own data with names unique in the class. The names end up
 * in the golden files, so they must be fixed strings, never generated.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
public abstract class ContractTestBase {

  protected static final String PASSWORD = "password";

  @LocalServerPort private int port;

  @DynamicPropertySource
  static void database(DynamicPropertyRegistry registry) throws IOException {
    Path file = Files.createTempFile("contract-", ".db");
    file.toFile().deleteOnExit();
    String url = "jdbc:sqlite:" + file.toAbsolutePath().toString().replace('\\', '/');
    registry.add("spring.datasource.url", () -> url);
  }

  /** A JSON request to the application, without authentication. */
  protected RequestSpecification request() {
    return given().port(port).contentType(ContentType.JSON);
  }

  /** A JSON request with the header {@code Authorization: Token <token>}. */
  protected RequestSpecification request(String token) {
    return request().header("Authorization", "Token " + token);
  }

  /** Request body of {@code POST /users}; the email is {@code <username>@example.com}. */
  protected static Map<String, Object> registration(String username) {
    Map<String, Object> user = new HashMap<>();
    user.put("email", email(username));
    user.put("username", username);
    user.put("password", PASSWORD);
    return Collections.singletonMap("user", user);
  }

  protected static String email(String username) {
    return username + "@example.com";
  }

  /** Registers a user and returns their token. */
  protected String register(String username) {
    return request()
        .body(registration(username))
        .post("/users")
        .then()
        .statusCode(201)
        .extract()
        .path("user.token");
  }

  /** Logs in a user registered with {@link #register} and returns a new token. */
  protected String login(String username) {
    Map<String, Object> user = new HashMap<>();
    user.put("email", email(username));
    user.put("password", PASSWORD);
    return request()
        .body(Collections.singletonMap("user", user))
        .post("/users/login")
        .then()
        .statusCode(200)
        .extract()
        .path("user.token");
  }

  /** Sends a GraphQL operation to {@code POST /graphql}; {@code token} may be {@code null}. */
  protected Response graphql(String query, Map<String, Object> variables, String token) {
    Map<String, Object> body = new HashMap<>();
    body.put("query", query);
    body.put("variables", variables);
    RequestSpecification request = token == null ? request() : request(token);
    return request.body(body).post("/graphql");
  }

  /** Compares the status and the normalized body with the golden file {@code <name>.json}. */
  protected static void assertContract(String name, Response response) {
    GoldenFiles.assertMatches(name, response.statusCode(), response.asString());
  }
}
