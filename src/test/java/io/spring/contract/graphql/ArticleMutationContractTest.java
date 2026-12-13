package io.spring.contract.graphql;

import static io.spring.contract.graphql.GraphQLFields.ARTICLE;
import static io.spring.contract.graphql.GraphQLFields.COMMENT;
import static java.util.Arrays.asList;

import io.spring.contract.ContractTestBase;
import java.util.HashMap;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * Article and comment mutations. Errors: {@code BAD_REQUEST} with the fields in {@code extensions}
 * for validation; the default DGS error for a missing token and for another user's article.
 */
class ArticleMutationContractTest extends ContractTestBase {

  private static final String CREATE_ARTICLE =
      "mutation CreateArticle($input: CreateArticleInput!) {\n"
          + "  createArticle(input: $input) { article { "
          + ARTICLE
          + " } }\n"
          + "}";

  private static final String UPDATE_ARTICLE =
      "mutation UpdateArticle($slug: String!, $changes: UpdateArticleInput!) {\n"
          + "  updateArticle(slug: $slug, changes: $changes) { article { "
          + ARTICLE
          + " } }\n"
          + "}";

  private static final String FAVORITE_ARTICLE =
      "mutation Favorite($slug: String!) {\n"
          + "  favoriteArticle(slug: $slug) { article { "
          + ARTICLE
          + " } }\n"
          + "}";

  private static final String UNFAVORITE_ARTICLE =
      "mutation Unfavorite($slug: String!) {\n"
          + "  unfavoriteArticle(slug: $slug) { article { "
          + ARTICLE
          + " } }\n"
          + "}";

  private static final String DELETE_ARTICLE =
      "mutation DeleteArticle($slug: String!) { deleteArticle(slug: $slug) { success } }";

  private static final String ADD_COMMENT =
      "mutation AddComment($slug: String!, $body: String!) {\n"
          + "  addComment(slug: $slug, body: $body) { comment { "
          + COMMENT
          + " } }\n"
          + "}";

  private static final String DELETE_COMMENT =
      "mutation DeleteComment($slug: String!, $id: ID!) {\n"
          + "  deleteComment(slug: $slug, id: $id) { success }\n"
          + "}";

  private static HashMap<String, Object> articleInput(
      String title, String description, String body, List<String> tagList) {
    var input = new HashMap<String, Object>();
    input.put("title", title);
    input.put("description", description);
    input.put("body", body);
    input.put("tagList", tagList);
    return input;
  }

  private String createArticle(String token, String title) {
    return createArticle(token, createArticleBody(title, "description", "body", asList("tag-1")));
  }

  @Test
  void create_article() {
    var token = register("create-article");
    var input = articleInput("Create Article", "description", "body", asList("tag-b", "tag-a"));

    var response = graphql(CREATE_ARTICLE, variables("input", input), token);

    assertContract("graphql/articles/create-article", response);
  }

  @Test
  void create_article_with_empty_fields() {
    var token = register("empty-article");
    var input = articleInput("", "description", "body", asList("tag-1"));

    var response = graphql(CREATE_ARTICLE, variables("input", input), token);

    assertContract("graphql/articles/create-article-with-empty-fields", response);
  }

  @Test
  void create_article_without_token() {
    var input = articleInput("Without Token", "description", "body", asList("tag-1"));

    var response = graphql(CREATE_ARTICLE, variables("input", input), null);

    assertContract("graphql/articles/create-article-without-token", response);
  }

  @Test
  void update_article() {
    var token = register("update-article");
    var slug = createArticle(token, "Update Article");
    var changes = new HashMap<String, Object>();
    changes.put("title", "Updated Article");
    changes.put("description", "updated");
    changes.put("body", "updated");

    var response = graphql(UPDATE_ARTICLE, variables("slug", slug, "changes", changes), token);

    assertContract("graphql/articles/update-article", response);
  }

  @Test
  void update_article_of_another_user() {
    var authorToken = register("update-other-author");
    var slug = createArticle(authorToken, "Update Other");
    var otherToken = register("update-other-user");
    var changes = new HashMap<String, Object>();
    changes.put("body", "changed");

    var response = graphql(UPDATE_ARTICLE, variables("slug", slug, "changes", changes), otherToken);

    assertContract("graphql/articles/update-article-of-another-user", response);
  }

  @Test
  void favorite_article() {
    var token = register("favorite-article");
    var slug = createArticle(token, "Favorite Article");

    var response = graphql(FAVORITE_ARTICLE, variables("slug", slug), token);

    assertContract("graphql/articles/favorite-article", response);
  }

  @Test
  void unfavorite_article() {
    var token = register("unfavorite-article");
    var slug = createArticle(token, "Unfavorite Article");
    favoriteArticle(token, slug);

    var response = graphql(UNFAVORITE_ARTICLE, variables("slug", slug), token);

    assertContract("graphql/articles/unfavorite-article", response);
  }

  @Test
  void delete_article() {
    var token = register("delete-article");
    var slug = createArticle(token, "Delete Article");

    var response = graphql(DELETE_ARTICLE, variables("slug", slug), token);

    assertContract("graphql/articles/delete-article", response);
  }

  @Test
  void add_comment() {
    var token = register("add-comment");
    var slug = createArticle(token, "Add Comment");

    var response = graphql(ADD_COMMENT, variables("slug", slug, "body", "Comment body"), token);

    assertContract("graphql/articles/add-comment", response);
  }

  @Test
  void delete_comment() {
    var token = register("delete-comment");
    var slug = createArticle(token, "Delete Comment");
    var commentId = createComment(token, slug, createCommentBody("Comment body"));

    var response = graphql(DELETE_COMMENT, variables("slug", slug, "id", commentId), token);

    assertContract("graphql/articles/delete-comment", response);
  }
}
