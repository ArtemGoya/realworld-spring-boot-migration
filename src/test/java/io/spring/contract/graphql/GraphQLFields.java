package io.spring.contract.graphql;

/**
 * Selection sets shared by the GraphQL contract tests. Every test asks for all fields of a type, so
 * that a changed or removed field shows up in the golden files.
 */
final class GraphQLFields {

  static final String PROFILE = "username bio image following";

  static final String ARTICLE =
      "slug title description body tagList createdAt updatedAt favorited favoritesCount"
          + " author { "
          + PROFILE
          + " }";

  static final String COMMENT = "id body createdAt updatedAt author { " + PROFILE + " }";

  static final String PAGE_INFO = "pageInfo { startCursor endCursor hasNextPage hasPreviousPage }";

  static final String ARTICLES_CONNECTION =
      "{ edges { cursor node { " + ARTICLE + " } } " + PAGE_INFO + " }";

  static final String COMMENTS_CONNECTION =
      "{ edges { cursor node { " + COMMENT + " } } " + PAGE_INFO + " }";

  static final String USER = "email username token profile { " + PROFILE + " }";

  private GraphQLFields() {}
}
