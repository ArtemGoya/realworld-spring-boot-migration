package io.spring.contract.rest;

import static java.util.Arrays.asList;

import io.spring.contract.ContractTestBase;
import org.junit.jupiter.api.Test;

class ArticlesContractTest extends ContractTestBase {

  @Test
  void create_article() {
    var token = register("create-article");
    var body = createArticleBody("Create Article", "description", "body", asList("tag-1", "tag-2"));
    var response = request(token).body(body).post("/articles");

    assertContract("rest/articles/create", response);
  }

  @Test
  void get_article() {
    var token = register("read-article");
    var body = createArticleBody("Read Article", "description", "body", asList("tag-1", "tag-2"));
    var slug = createArticle(token, body);
    var response = request(token).pathParam("slug", slug).get("/articles/{slug}");

    assertContract("rest/articles/get", response);
  }

  @Test
  void update_article() {
    var token = register("update-article");
    var body = createArticleBody("Update Article", "description", "body", asList("tag-1", "tag-2"));
    var slug = createArticle(token, body);
    var updatedBody = updateArticleBody("Updated Article", "updated", "updated");
    var response = request(token).pathParam("slug", slug).body(updatedBody).put("/articles/{slug}");

    assertContract("rest/articles/update", response);
  }

  @Test
  void delete_article() {
    var token = register("delete-article");
    var body = createArticleBody("Delete Article", "description", "body", asList("tag-1", "tag-2"));
    var slug = createArticle(token, body);
    var response = request(token).pathParam("slug", slug).delete("/articles/{slug}");

    assertContract("rest/articles/delete", response);
  }

  @Test
  void favorite_article() {
    var token = register("favorite-article");
    var body =
        createArticleBody("Favorite Article", "description", "body", asList("tag-1", "tag-2"));
    var slug = createArticle(token, body);
    var response = request(token).pathParam("slug", slug).post("/articles/{slug}/favorite");

    assertContract("rest/articles/favorite", response);
  }

  @Test
  void unfavorite_article() {
    var token = register("unfavorite-article");
    var body =
        createArticleBody("Unfavorite Article", "description", "body", asList("tag-1", "tag-2"));
    var slug = createArticle(token, body);
    favoriteArticle(token, slug);
    var response = request(token).pathParam("slug", slug).delete("/articles/{slug}/favorite");

    assertContract("rest/articles/unfavorite", response);
  }
}
