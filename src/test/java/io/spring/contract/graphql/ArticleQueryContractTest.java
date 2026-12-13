package io.spring.contract.graphql;

import static io.spring.contract.graphql.GraphQLFields.ARTICLE;
import static io.spring.contract.graphql.GraphQLFields.ARTICLES_CONNECTION;
import static io.spring.contract.graphql.GraphQLFields.COMMENTS_CONNECTION;
import static java.util.Arrays.asList;
import static org.junit.jupiter.api.Assertions.assertAll;

import io.spring.contract.ContractTestBase;
import org.junit.jupiter.api.Test;

/**
 * The {@code article}, {@code articles} and {@code feed} queries. Lists are paged by cursor and
 * ordered by {@code created_at} (unlike the REST feed), so their order is compared strictly. Lists
 * are filtered by data unique to each test, since all tests of the class share one database.
 */
class ArticleQueryContractTest extends ContractTestBase {

  private static final String ARTICLE_WITH_COMMENTS =
      "query Article($slug: String!) {\n"
          + "  article(slug: $slug) { "
          + ARTICLE
          + "\n"
          + "    comments(first: 10) "
          + COMMENTS_CONNECTION
          + "\n"
          + "  }\n"
          + "}";

  private static final String ARTICLES_FORWARD =
      "query Articles($first: Int, $after: String, $authoredBy: String, $withTag: String,"
          + " $favoritedBy: String) {\n"
          + "  articles(first: $first, after: $after, authoredBy: $authoredBy, withTag: $withTag,"
          + " favoritedBy: $favoritedBy) "
          + ARTICLES_CONNECTION
          + "\n"
          + "}";

  private static final String ARTICLES_BACKWARD =
      "query Articles($last: Int, $before: String, $authoredBy: String) {\n"
          + "  articles(last: $last, before: $before, authoredBy: $authoredBy) "
          + ARTICLES_CONNECTION
          + "\n"
          + "}";

  private static final String ARTICLES_WITHOUT_PAGING =
      "query { articles(authoredBy: \"nobody\") " + ARTICLES_CONNECTION + " }";

  private static final String FEED = "query { feed(first: 10) " + ARTICLES_CONNECTION + " }";

  private String createArticle(String token, String title, String... tags) {
    return createArticle(token, createArticleBody(title, "description", "body", asList(tags)));
  }

  @Test
  void get_article_with_comments() throws InterruptedException {
    var authorToken = register("article-author");
    var slug = createArticle(authorToken, "Article With Comments", "tag-b", "tag-a");
    var commenterToken = register("article-commenter");
    createComment(commenterToken, slug, createCommentBody("First comment body"));
    waitForNextTimestamp();
    createComment(authorToken, slug, createCommentBody("Second comment body"));

    var response = graphql(ARTICLE_WITH_COMMENTS, variables("slug", slug), commenterToken);

    assertContract("graphql/articles/article-with-comments", response);
  }

  @Test
  void get_unknown_article() {
    var response = graphql(ARTICLE_WITH_COMMENTS, variables("slug", "unknown-article"), null);

    assertContract("graphql/articles/unknown-article", response);
  }

  /**
   * Three articles, two pages forward: the first page and the page after its end cursor. Both pages
   * are asserted with {@code assertAll}, so that record mode writes both golden files.
   */
  @Test
  void list_articles_by_author_page_by_page() throws InterruptedException {
    var token = register("paged-author");
    for (int i = 1; i <= 3; i++) {
      createArticle(token, "Paged Article " + i, "tag-1");
      waitForNextTimestamp();
    }

    var firstPage =
        graphql(ARTICLES_FORWARD, variables("first", 2, "authoredBy", "paged-author"), null);
    String endCursor = firstPage.path("data.articles.pageInfo.endCursor");
    var secondPage =
        graphql(
            ARTICLES_FORWARD,
            variables("first", 2, "after", endCursor, "authoredBy", "paged-author"),
            null);

    assertAll(
        () -> assertContract("graphql/articles/list-by-author-first-page", firstPage),
        () -> assertContract("graphql/articles/list-by-author-second-page", secondPage));
  }

  @Test
  void list_articles_by_author_backward() throws InterruptedException {
    var token = register("backward-author");
    for (int i = 1; i <= 3; i++) {
      createArticle(token, "Backward Article " + i, "tag-1");
      waitForNextTimestamp();
    }

    var response =
        graphql(ARTICLES_BACKWARD, variables("last", 2, "authoredBy", "backward-author"), null);

    assertContract("graphql/articles/list-by-author-backward", response);
  }

  @Test
  void list_articles_by_tag() {
    var token = register("tag-author");
    createArticle(token, "Tagged Article", "with-tag", "tag-1");
    createArticle(token, "Untagged Article", "tag-1");

    var response = graphql(ARTICLES_FORWARD, variables("first", 10, "withTag", "with-tag"), null);

    assertContract("graphql/articles/list-by-tag", response);
  }

  @Test
  void list_articles_favorited_by_user() {
    var authorToken = register("favorited-author");
    var favoritedSlug = createArticle(authorToken, "Favorited Article", "tag-1");
    createArticle(authorToken, "Not Favorited Article", "tag-1");
    var readerToken = register("favorited-reader");
    favoriteArticle(readerToken, favoritedSlug);

    var response =
        graphql(
            ARTICLES_FORWARD,
            variables("first", 10, "favoritedBy", "favorited-reader"),
            readerToken);

    assertContract("graphql/articles/list-favorited-by-user", response);
  }

  @Test
  void list_articles_without_first_and_last() {
    var response = graphql(ARTICLES_WITHOUT_PAGING, variables(), null);

    assertContract("graphql/articles/list-without-first-and-last", response);
  }

  @Test
  void feed() throws InterruptedException {
    var followerToken = register("feed-follower");
    var followedToken = register("feed-followed");
    createArticle(followedToken, "Feed Article 1", "tag-1");
    waitForNextTimestamp();
    createArticle(followedToken, "Feed Article 2", "tag-1");
    var unfollowedToken = register("feed-unfollowed");
    createArticle(unfollowedToken, "Not In Feed", "tag-1");
    followUser(followerToken, "feed-followed");

    var response = graphql(FEED, variables(), followerToken);

    assertContract("graphql/articles/feed", response);
  }
}
