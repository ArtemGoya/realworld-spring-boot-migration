package io.spring.contract.rest;

import static java.util.Arrays.asList;

import io.spring.contract.ContractTestBase;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * Lists filtered by data unique to each test (author, tag, user), since all tests of the class
 * share one database. {@code GET /articles} is ordered by {@code created_at desc}; the feed has no
 * {@code ORDER BY}, so its test has a single article in the result.
 */
class ArticleListsContractTest extends ContractTestBase {

  @Test
  void get_feed() {
    var followerToken = register("get-feed");

    var followedUsername = "followed-user";
    var followedUserToken = register(followedUsername);
    createArticle(
        followedUserToken,
        createArticleBody("Followed User", "description", "body", asList("tag-1", "tag-2")));
    followUser(followerToken, followedUsername);

    var unfollowedUserToken = register("unfollowed-user");
    createArticle(
        unfollowedUserToken,
        createArticleBody("Unfollowed User", "description", "body", asList("tag-1", "tag-2")));

    var response = request(followerToken).get("/articles/feed");

    assertContract("rest/articles/feed", response);
  }

  @Test
  void list_articles_by_author() throws InterruptedException {
    var username = "list-by-author";
    var token = register(username);
    createArticle(
        token,
        createArticleBody("List By Author 1", "description", "body", asList("tag-1", "tag-2")));
    waitForNextTimestamp();
    createArticle(
        token,
        createArticleBody("List By Author 2", "description", "body", asList("tag-1", "tag-2")));
    var response = request(token).queryParam("author", username).get("/articles");

    assertContract("rest/articles/list-by-author", response);
  }

  @Test
  void list_articles_by_tag() {
    var token = register("list-by-tag");
    createArticle(
        token,
        createArticleBody("List By Tag 1", "description", "body", asList("by-tag", "tag-1")));
    createArticle(
        token, createArticleBody("List By Tag 2", "description", "body", List.of("tag-1")));
    var response = request(token).queryParam("tag", "by-tag").get("/articles");

    assertContract("rest/articles/list-by-tag", response);
  }

  @Test
  void list_articles_favorited_by_user() {
    var author = "list-by-favorited-author";
    var authorToken = register(author);
    var favoritedSlug =
        createArticle(
            authorToken,
            createArticleBody("List By Favorited 1", "description", "body", List.of("tag-1")));
    createArticle(
        authorToken,
        createArticleBody("List By Favorited 2", "description", "body", List.of("tag-1")));
    var reader = "list-by-favorited-reader";
    var readerToken = register(reader);
    favoriteArticle(readerToken, favoritedSlug);

    var response = request(readerToken).queryParam("favorited", reader).get("/articles");

    assertContract("rest/articles/list-by-favorited", response);
  }

  @Test
  void list_articles_with_offset_and_limit() throws InterruptedException {
    var username = "list-paged";
    var token = register(username);
    for (int i = 1; i <= 3; i++) {
      createArticle(
          token, createArticleBody("List Paged " + i, "description", "body", List.of("tag-1")));
      waitForNextTimestamp();
    }
    var response =
        request(token)
            .queryParam("author", username)
            .queryParam("offset", 1)
            .queryParam("limit", 1)
            .get("/articles");

    assertContract("rest/articles/list-paged", response);
  }
}
