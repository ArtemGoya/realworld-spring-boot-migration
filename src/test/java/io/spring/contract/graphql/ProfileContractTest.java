package io.spring.contract.graphql;

import static io.spring.contract.graphql.GraphQLFields.ARTICLES_CONNECTION;
import static io.spring.contract.graphql.GraphQLFields.PROFILE;
import static java.util.Arrays.asList;

import io.spring.contract.ContractTestBase;
import org.junit.jupiter.api.Test;

/** The {@code profile} query with its nested lists, and following other users. */
class ProfileContractTest extends ContractTestBase {

  private static final String PROFILE_WITH_LISTS =
      "query Profile($username: String!) {\n"
          + "  profile(username: $username) { profile { "
          + PROFILE
          + "\n"
          + "    articles(first: 10) "
          + ARTICLES_CONNECTION
          + "\n"
          + "    favorites(first: 10) "
          + ARTICLES_CONNECTION
          + "\n"
          + "    feed(first: 10) "
          + ARTICLES_CONNECTION
          + "\n"
          + "  } }\n"
          + "}";

  private static final String FOLLOW =
      "mutation Follow($username: String!) {\n"
          + "  followUser(username: $username) { profile { "
          + PROFILE
          + " } }\n"
          + "}";

  private static final String UNFOLLOW =
      "mutation Unfollow($username: String!) {\n"
          + "  unfollowUser(username: $username) { profile { "
          + PROFILE
          + " } }\n"
          + "}";

  /**
   * The profile owner has two articles, favorites one article of another author and follows that
   * author, so all three nested lists have content. The viewer is a third user.
   */
  @Test
  void get_profile_with_nested_lists() throws InterruptedException {
    var ownerToken = register("profile-owner");
    createArticle(
        ownerToken, createArticleBody("Owner Article 1", "description", "body", asList("tag-1")));
    waitForNextTimestamp();
    createArticle(
        ownerToken, createArticleBody("Owner Article 2", "description", "body", asList("tag-1")));
    var followedToken = register("profile-followed");
    var followedSlug =
        createArticle(
            followedToken,
            createArticleBody("Followed Article", "description", "body", asList("tag-1")));
    favoriteArticle(ownerToken, followedSlug);
    followUser(ownerToken, "profile-followed");
    var viewerToken = register("profile-viewer");

    var response = graphql(PROFILE_WITH_LISTS, variables("username", "profile-owner"), viewerToken);

    assertContract("graphql/profiles/profile-with-nested-lists", response);
  }

  @Test
  void get_unknown_profile() {
    var response = graphql(PROFILE_WITH_LISTS, variables("username", "unknown-user"), null);

    assertContract("graphql/profiles/unknown-profile", response);
  }

  @Test
  void follow_user() {
    var followerToken = register("follow-user");
    register("followed-user");

    var response = graphql(FOLLOW, variables("username", "followed-user"), followerToken);

    assertContract("graphql/profiles/follow-user", response);
  }

  @Test
  void follow_user_without_token() {
    register("followed-without-token");

    var response = graphql(FOLLOW, variables("username", "followed-without-token"), null);

    assertContract("graphql/profiles/follow-user-without-token", response);
  }

  @Test
  void unfollow_user() {
    var followerToken = register("unfollow-user");
    register("unfollowed-user");
    followUser(followerToken, "unfollowed-user");

    var response = graphql(UNFOLLOW, variables("username", "unfollowed-user"), followerToken);

    assertContract("graphql/profiles/unfollow-user", response);
  }
}
