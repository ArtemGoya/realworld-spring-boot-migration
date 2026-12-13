package io.spring.contract;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.greaterThan;
import static org.hamcrest.Matchers.is;

import io.restassured.http.ContentType;
import io.restassured.response.Response;
import io.restassured.specification.RequestSpecification;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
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

  protected static Map<String, Object> registrationBody(String username) {
    Map<String, Object> user = new HashMap<>();
    user.put("email", email(username));
    user.put("username", username);
    user.put("password", PASSWORD);
    return Collections.singletonMap("user", user);
  }

  protected static Map<String, Object> loginBody(String username) {
    Map<String, Object> user = new HashMap<>();
    user.put("email", email(username));
    user.put("password", PASSWORD);
    return Collections.singletonMap("user", user);
  }

  protected static Map<String, Object> updateUserBody(
      String email, String username, String bio, String image) {
    Map<String, Object> user = new HashMap<>();
    user.put("email", email);
    user.put("username", username);
    user.put("bio", bio);
    user.put("image", image);
    return Collections.singletonMap("user", user);
  }

  protected static Map<String, Object> createArticleBody(
      String title, String description, String body, List<String> tagList) {
    Map<String, Object> article = new HashMap<>();
    article.put("title", title);
    article.put("description", description);
    article.put("body", body);
    article.put("tagList", tagList);
    return Collections.singletonMap("article", article);
  }

  protected static Map<String, Object> updateArticleBody(
      String title, String description, String body) {
    Map<String, Object> article = new HashMap<>();
    article.put("title", title);
    article.put("description", description);
    article.put("body", body);
    return Collections.singletonMap("article", article);
  }

  protected static Map<String, Object> createCommentBody(String body) {
    Map<String, Object> comment = new HashMap<>();
    comment.put("body", body);
    return Collections.singletonMap("comment", comment);
  }

  protected static String email(String username) {
    return username + "@example.com";
  }

  /** Registers a user and returns their token. */
  protected String register(String username) {
    return request()
        .body(registrationBody(username))
        .post("/users")
        .then()
        .statusCode(201)
        .extract()
        .path("user.token");
  }

  /** Logs in a user registered with {@link #register} and returns a new token. */
  protected String login(String username) {
    return request()
        .body(loginBody(username))
        .post("/users/login")
        .then()
        .statusCode(200)
        .extract()
        .path("user.token");
  }

  /**
   * Test setup: the user of {@code token} follows {@code username}. Fails unless the status is 200;
   * when the follow request itself is under test, send it directly instead.
   */
  protected void followUser(String token, String username) {
    request(token)
        .pathParam("username", username)
        .post("/profiles/{username}/follow")
        .then()
        .statusCode(200);
  }

  /**
   * Test setup: the user of {@code token} creates an article and gets its slug. Fails unless the
   * status is 200 (not 201, unlike {@code POST /users} and comments).
   */
  protected String createArticle(String token, Map<String, Object> body) {
    return request(token)
        .body(body)
        .post("/articles")
        .then()
        .statusCode(200)
        .extract()
        .path("article.slug");
  }

  /**
   * Test setup: waits so that the next article or comment gets a later {@code created_at}. Lists
   * are ordered by {@code created_at}, stored with millisecond precision; {@code
   * System.currentTimeMillis()} can be as coarse as about 15 ms on Windows, so 1 ms is not enough.
   */
  protected static void waitForNextTimestamp() throws InterruptedException {
    Thread.sleep(20);
  }

  /**
   * Test setup: the user of {@code token} favorites the article {@code slug}. Checks the status and
   * that the article is favorited, since the endpoint returns 200 whenever the article exists; when
   * the favorite request itself is under test, send it directly instead.
   */
  protected void favoriteArticle(String token, String slug) {
    request(token)
        .pathParam("slug", slug)
        .post("/articles/{slug}/favorite")
        .then()
        .statusCode(200)
        .body("article.favorited", is(true))
        .body("article.favoritesCount", greaterThan(0));
  }

  /**
   * Test setup: the user of {@code token} comments on the article {@code slug} and gets the id of
   * the comment. Fails unless the status is 201.
   */
  protected String createComment(String token, String slug, Map<String, Object> body) {
    return request(token)
        .pathParam("slug", slug)
        .body(body)
        .post("/articles/{slug}/comments")
        .then()
        .statusCode(201)
        .extract()
        .path("comment.id");
  }

  /** GraphQL variables from pairs of name and value, e.g. {@code variables("slug", slug)}. */
  protected static Map<String, Object> variables(Object... namesAndValues) {
    Map<String, Object> variables = new HashMap<>();
    for (int i = 0; i < namesAndValues.length; i += 2) {
      variables.put((String) namesAndValues[i], namesAndValues[i + 1]);
    }
    return variables;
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
