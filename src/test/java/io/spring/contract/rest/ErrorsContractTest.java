package io.spring.contract.rest;

import static java.util.Arrays.asList;

import io.spring.contract.ContractTestBase;
import java.util.Collections;
import java.util.HashMap;
import org.junit.jupiter.api.Test;

/**
 * Error responses: 422 from Bean Validation ({@code ErrorResourceSerializer}, {@code {"errors":
 * {"field": ["message"]}}}) and from a wrong login ({@code {"message": ...}}), 400 for a body that
 * cannot be read, 404 from {@code ResourceNotFoundException}. Also the behaviour of edge cases next
 * to the happy paths: unfollow and unfavorite without a relation, a partial update of an article
 * (fields not sent are kept, {@code tagList} is ignored). Every field has a single message here,
 * since the order of messages of one field is not defined.
 */
class ErrorsContractTest extends ContractTestBase {

  @Test
  void register_with_empty_fields() {
    var user = new HashMap<String, Object>();
    user.put("email", "");
    user.put("username", "");
    user.put("password", "");
    var response = request().body(Collections.singletonMap("user", user)).post("/users");

    assertContract("rest/errors/register-with-empty-fields", response);
  }

  @Test
  void register_with_invalid_email() {
    var user = new HashMap<String, Object>();
    user.put("email", "not-an-email");
    user.put("username", "invalid-email");
    user.put("password", PASSWORD);
    var response = request().body(Collections.singletonMap("user", user)).post("/users");

    assertContract("rest/errors/register-with-invalid-email", response);
  }

  @Test
  void register_with_duplicated_email_and_username() {
    register("duplicated-user");
    var response = request().body(registrationBody("duplicated-user")).post("/users");

    assertContract("rest/errors/register-duplicated", response);
  }

  @Test
  void register_without_root_object() {
    var user = new HashMap<String, Object>();
    user.put("email", email("without-root"));
    user.put("username", "without-root");
    user.put("password", PASSWORD);
    var response = request().body(user).post("/users");

    assertContract("rest/errors/register-without-root-object", response);
  }

  @Test
  void login_with_wrong_password() {
    register("wrong-password");
    var user = new HashMap<String, Object>();
    user.put("email", email("wrong-password"));
    user.put("password", "not-the-password");
    var response = request().body(Collections.singletonMap("user", user)).post("/users/login");

    assertContract("rest/errors/login-with-wrong-password", response);
  }

  @Test
  void login_with_malformed_body() {
    var response = request().body("{\"user\": {").post("/users/login");

    assertContract("rest/errors/login-with-malformed-body", response);
  }

  @Test
  void update_user_with_taken_email() {
    register("taken-email-owner");
    var token = register("taken-email-user");
    var response =
        request(token)
            .body(
                updateUserBody(
                    email("taken-email-owner"),
                    "taken-email-user",
                    "",
                    "https://example.com/taken.jpg"))
            .put("/user");

    assertContract("rest/errors/update-user-with-taken-email", response);
  }

  @Test
  void create_article_with_empty_fields() {
    var token = register("empty-article");
    var body = createArticleBody("", "", "", asList("tag-1"));
    var response = request(token).body(body).post("/articles");

    assertContract("rest/errors/create-article-with-empty-fields", response);
  }

  @Test
  void create_article_with_duplicated_title() {
    var token = register("duplicated-article");
    var body = createArticleBody("Duplicated Article", "description", "body", asList("tag-1"));
    createArticle(token, body);
    var response = request(token).body(body).post("/articles");

    assertContract("rest/errors/create-article-duplicated", response);
  }

  @Test
  void create_comment_with_empty_body() {
    var token = register("empty-comment");
    var slug =
        createArticle(
            token, createArticleBody("Empty Comment", "description", "body", asList("tag-1")));
    var response =
        request(token)
            .pathParam("slug", slug)
            .body(createCommentBody(""))
            .post("/articles/{slug}/comments");

    assertContract("rest/errors/create-comment-with-empty-body", response);
  }

  @Test
  void get_unknown_article() {
    var response = request().pathParam("slug", "unknown-article").get("/articles/{slug}");

    assertContract("rest/errors/unknown-article", response);
  }

  @Test
  void get_comments_of_unknown_article() {
    var response = request().pathParam("slug", "unknown-article").get("/articles/{slug}/comments");

    assertContract("rest/errors/comments-of-unknown-article", response);
  }

  @Test
  void get_unknown_profile() {
    var response = request().pathParam("username", "unknown-user").get("/profiles/{username}");

    assertContract("rest/errors/unknown-profile", response);
  }

  @Test
  void unfollow_user_not_followed() {
    var token = register("not-follower");
    register("not-followed");
    var response =
        request(token).pathParam("username", "not-followed").delete("/profiles/{username}/follow");

    assertContract("rest/errors/unfollow-not-followed", response);
  }

  @Test
  void unfavorite_article_not_favorited() {
    var token = register("not-favoriter");
    var slug =
        createArticle(
            token, createArticleBody("Not Favorited", "description", "body", asList("tag-1")));
    var response = request(token).pathParam("slug", slug).delete("/articles/{slug}/favorite");

    assertContract("rest/errors/unfavorite-not-favorited", response);
  }

  @Test
  void update_article_partially() {
    var token = register("update-tags");
    var slug =
        createArticle(
            token, createArticleBody("Update Tags", "description", "body", asList("old-tag")));
    var article = new HashMap<String, Object>();
    article.put("body", "updated");
    article.put("tagList", asList("new-tag"));
    var response =
        request(token)
            .pathParam("slug", slug)
            .body(Collections.singletonMap("article", article))
            .put("/articles/{slug}");

    assertContract("rest/errors/update-article-partially", response);
  }
}
