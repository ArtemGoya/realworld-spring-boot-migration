package io.spring.contract.rest;

import static java.util.Arrays.asList;

import io.spring.contract.ContractTestBase;
import org.junit.jupiter.api.Test;

class CommentsContractTest extends ContractTestBase {

  @Test
  void create_comment() {
    var token = register("create-comment");
    var articleBody =
        createArticleBody("Create Comment", "description", "body", asList("tag-1", "tag-2"));
    var slug = createArticle(token, articleBody);
    var body = createCommentBody("Comment body");
    var response =
        request(token).pathParam("slug", slug).body(body).post("/articles/{slug}/comments");

    assertContract("rest/comments/create", response);
  }

  @Test
  void get_comments() {
    var token = register("read-comments");
    var articleBody =
        createArticleBody("Read Comments", "description", "body", asList("tag-1", "tag-2"));
    var slug = createArticle(token, articleBody);
    createComment(token, slug, createCommentBody("First comment body"));
    createComment(token, slug, createCommentBody("Second comment body"));
    var response = request(token).pathParam("slug", slug).get("/articles/{slug}/comments");

    assertContract("rest/comments/get", response);
  }

  @Test
  void delete_comment() {
    var token = register("delete-comment");
    var articleBody =
        createArticleBody("Delete Comment", "description", "body", asList("tag-1", "tag-2"));
    var slug = createArticle(token, articleBody);
    var commentBody = createCommentBody("Comment body");
    var commentId = createComment(token, slug, commentBody);
    var response =
        request(token)
            .pathParams("slug", slug, "id", commentId)
            .delete("/articles/{slug}/comments/{id}");

    assertContract("rest/comments/delete", response);
  }
}
