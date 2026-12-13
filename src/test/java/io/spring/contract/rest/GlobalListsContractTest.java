package io.spring.contract.rest;

import static java.util.Arrays.asList;

import io.spring.contract.ContractTestBase;
import java.util.List;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;

/**
 * Lists without filters return everything in the database, so their data is created once in {@link
 * #createData} and the tests only read it. {@code PER_CLASS} lets {@code @BeforeAll} be an instance
 * method: it needs the port that Spring injects into the test instance.
 */
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class GlobalListsContractTest extends ContractTestBase {

  @BeforeAll
  void createData() throws InterruptedException {
    var authorToken = register("global-author");
    var readerToken = register("global-reader");
    createArticle(
        authorToken,
        createArticleBody("Global Article 1", "description", "body", List.of("global-b")));
    waitForNextTimestamp();
    var favoritedSlug =
        createArticle(
            authorToken,
            createArticleBody(
                "Global Article 2", "description", "body", asList("global-a", "global-c")));
    waitForNextTimestamp();
    createArticle(
        readerToken,
        createArticleBody("Global Article 3", "description", "body", List.of("global-a")));
    favoriteArticle(readerToken, favoritedSlug);
  }

  @Test
  void list_all_articles() {
    var response = request().get("/articles");

    assertContract("rest/articles/list-all", response);
  }

  @Test
  void list_tags() {
    var response = request().get("/tags");

    assertContract("rest/tags/list", response);
  }
}
