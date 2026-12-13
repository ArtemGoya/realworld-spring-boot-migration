package io.spring.contract.graphql;

import static io.spring.contract.graphql.GraphQLFields.ARTICLES_CONNECTION;
import static java.util.Arrays.asList;

import io.spring.contract.ContractTestBase;
import java.util.List;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;

/**
 * GraphQL lists without filters, like the REST {@code GlobalListsContractTest}: the data is created
 * once in {@link #createData} and the tests only read it.
 */
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class GraphQLGlobalListsContractTest extends ContractTestBase {

  private static final String ARTICLES =
      "query { articles(first: 10) " + ARTICLES_CONNECTION + " }";

  private static final String TAGS = "query { tags }";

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
    var response = graphql(ARTICLES, variables(), null);

    assertContract("graphql/lists/articles", response);
  }

  @Test
  void list_tags() {
    var response = graphql(TAGS, variables(), null);

    assertContract("graphql/lists/tags", response);
  }
}
