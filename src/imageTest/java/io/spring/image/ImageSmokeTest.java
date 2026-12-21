package io.spring.image;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.emptyIterable;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasKey;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.restassured.http.ContentType;
import io.restassured.specification.RequestSpecification;
import java.time.Duration;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.wait.strategy.Wait;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;

/**
 * Smoke test of the container image built by {@code bootBuildImage}: the application starts in the
 * image and serves REST and GraphQL. The image name comes from the {@code imageTest} task.
 */
@Testcontainers
class ImageSmokeTest {

  // One container for the whole class, started before the first test and stopped after the last
  @Container
  private static final GenericContainer<?> app =
      new GenericContainer<>(DockerImageName.parse(System.getProperty("image.name")))
          // The non-root user of the image cannot write the default ./dev.db, as in the README
          .withEnv("SPRING_DATASOURCE_URL", "jdbc:sqlite:/tmp/dev.db")
          .withExposedPorts(8080)
          .waitingFor(
              Wait.forHttp("/tags").forStatusCode(200).withStartupTimeout(Duration.ofMinutes(2)));

  private static RequestSpecification api() {
    return given()
        .baseUri("http://" + app.getHost())
        .port(app.getMappedPort(8080))
        .contentType(ContentType.JSON);
  }

  @Test
  void should_read_tags_from_the_database() {
    api().get("/tags").then().statusCode(200).body("tags", emptyIterable());
  }

  @Test
  void should_register_a_user_and_read_it_with_its_token() {
    String token =
        api()
            .body(
                """
                {"user": {"username": "image", "email": "image@example.com", "password": "secret"}}
                """)
            .post("/users")
            .then()
            .statusCode(201)
            .extract()
            .path("user.token");

    api()
        .header("Authorization", "Token " + token)
        .get("/user")
        .then()
        .statusCode(200)
        .body("user.username", equalTo("image"));
  }

  @Test
  void should_answer_a_graphql_query() {
    api()
        .body(
            """
            {"query": "{ tags }"}
            """)
        .post("/graphql")
        .then()
        .statusCode(200)
        .body("data.tags", emptyIterable())
        .body("$", not(hasKey("errors")));
  }

  @Test
  void should_start_without_warnings() {
    String logs = app.getLogs();
    assertTrue(logs.contains("Started RealWorldApplication"), logs);
    // Without --enable-native-access (set through BPE_APPEND_JAVA_TOOL_OPTIONS in build.gradle)
    // the JVM warns when sqlite-jdbc loads its native library (JEP 472)
    List<String> warnings =
        logs.lines().filter(line -> line.contains("WARNING: ") || line.contains(" WARN ")).toList();
    assertTrue(warnings.isEmpty(), () -> String.join("\n", warnings));
  }
}
