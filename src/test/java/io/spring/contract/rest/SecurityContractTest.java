package io.spring.contract.rest;

import io.spring.contract.ContractTestBase;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * Rules of {@code WebSecurityConfig} and {@code AuthorizationService}: 401 comes from {@code
 * HttpStatusEntryPoint} with an empty body, 403 from {@code NoAuthorizationException} with the
 * default Spring Boot error body.
 */
class SecurityContractTest extends ContractTestBase {

  @Test
  void get_current_user_without_token() {
    var response = request().get("/user");

    assertContract("rest/security/user-without-token", response);
  }

  @Test
  void get_current_user_with_invalid_token() {
    var response = request("invalid-token").get("/user");

    assertContract("rest/security/user-with-invalid-token", response);
  }

  @Test
  void get_feed_without_token() {
    var response = request().get("/articles/feed");

    assertContract("rest/security/feed-without-token", response);
  }

  @Test
  void create_article_without_token() {
    var body = createArticleBody("Without Token", "description", "body", List.of("tag-1"));
    var response = request().body(body).post("/articles");

    assertContract("rest/security/create-article-without-token", response);
  }

  @Test
  void get_article_without_token() {
    var token = register("public-article-author");
    var slug =
        createArticle(
            token, createArticleBody("Public Article", "description", "body", List.of("tag-1")));
    var response = request().pathParam("slug", slug).get("/articles/{slug}");

    assertContract("rest/security/article-without-token", response);
  }

  @Test
  void get_profile_without_token() {
    register("public-profile");
    var response = request().pathParam("username", "public-profile").get("/profiles/{username}");

    assertContract("rest/security/profile-without-token", response);
  }

  @Test
  void list_articles_with_trailing_slash() {
    var token = register("trailing-slash-author");
    createArticle(
        token, createArticleBody("Trailing Slash", "description", "body", List.of("tag-1")));
    var response = request().queryParam("author", "trailing-slash-author").get("/articles/");

    assertContract("rest/security/articles-with-trailing-slash", response);
  }

  @Test
  void update_article_of_another_user() {
    var authorToken = register("update-other-author");
    var slug =
        createArticle(
            authorToken,
            createArticleBody("Update Other", "description", "body", List.of("tag-1")));
    var otherToken = register("update-other-user");
    var response =
        request(otherToken)
            .pathParam("slug", slug)
            .body(updateArticleBody("Changed", "changed", "changed"))
            .put("/articles/{slug}");

    assertContract("rest/security/update-article-of-another-user", response);
  }

  @Test
  void delete_article_of_another_user() {
    var authorToken = register("delete-other-author");
    var slug =
        createArticle(
            authorToken,
            createArticleBody("Delete Other", "description", "body", List.of("tag-1")));
    var otherToken = register("delete-other-user");
    var response = request(otherToken).pathParam("slug", slug).delete("/articles/{slug}");

    assertContract("rest/security/delete-article-of-another-user", response);
  }

  @Test
  void delete_comment_of_another_user() {
    var authorToken = register("comment-other-author");
    var slug =
        createArticle(
            authorToken,
            createArticleBody("Comment Other", "description", "body", List.of("tag-1")));
    var commenterToken = register("comment-other-commenter");
    var commentId = createComment(commenterToken, slug, createCommentBody("Comment body"));
    var otherToken = register("comment-other-user");
    var response =
        request(otherToken)
            .pathParams("slug", slug, "id", commentId)
            .delete("/articles/{slug}/comments/{id}");

    assertContract("rest/security/delete-comment-of-another-user", response);
  }

  @Test
  void article_author_deletes_comment_of_another_user() {
    var authorToken = register("comment-moderator");
    var slug =
        createArticle(
            authorToken,
            createArticleBody("Comment Moderation", "description", "body", List.of("tag-1")));
    var commenterToken = register("comment-moderated");
    var commentId = createComment(commenterToken, slug, createCommentBody("Comment body"));
    var response =
        request(authorToken)
            .pathParams("slug", slug, "id", commentId)
            .delete("/articles/{slug}/comments/{id}");

    assertContract("rest/security/article-author-deletes-comment", response);
  }
}
