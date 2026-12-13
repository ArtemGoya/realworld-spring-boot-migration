package io.spring.contract.graphql;

import static io.spring.contract.graphql.GraphQLFields.USER;

import io.spring.contract.ContractTestBase;
import java.util.HashMap;
import org.junit.jupiter.api.Test;

/**
 * User operations. {@code createUser} returns the union {@code UserResult}: a validation error
 * comes back in {@code data} as {@code Error}, not in {@code errors}. A wrong login comes back in
 * {@code errors} as {@code UNAUTHENTICATED}.
 */
class UserMutationContractTest extends ContractTestBase {

  private static final String CREATE_USER =
      "mutation CreateUser($input: CreateUserInput) {\n"
          + "  createUser(input: $input) {\n"
          + "    __typename\n"
          + "    ... on UserPayload {\n"
          + "      user { "
          + USER
          + " }\n"
          + "    }\n"
          + "    ... on Error { message errors { key value } }\n"
          + "  }\n"
          + "}";

  private static final String LOGIN =
      "mutation Login($email: String!, $password: String!) {\n"
          + "  login(email: $email, password: $password) { user { "
          + USER
          + " } }\n"
          + "}";

  private static final String UPDATE_USER =
      "mutation UpdateUser($changes: UpdateUserInput!) {\n"
          + "  updateUser(changes: $changes) { user { "
          + USER
          + " } }\n"
          + "}";

  private static final String ME = "query { me { " + USER + " } }";

  private static HashMap<String, Object> createUserInput(String email, String username) {
    var input = new HashMap<String, Object>();
    input.put("email", email);
    input.put("username", username);
    input.put("password", PASSWORD);
    return input;
  }

  @Test
  void create_user() {
    var input = createUserInput(email("create-user"), "create-user");

    var response = graphql(CREATE_USER, variables("input", input), null);

    assertContract("graphql/users/create-user", response);
  }

  @Test
  void create_user_with_duplicated_email() {
    register("duplicated-email");
    var input = createUserInput(email("duplicated-email"), "another-duplicated-email");

    var response = graphql(CREATE_USER, variables("input", input), null);

    assertContract("graphql/users/create-user-with-duplicated-email", response);
  }

  @Test
  void login() {
    register("login-user");

    var response =
        graphql(LOGIN, variables("email", email("login-user"), "password", PASSWORD), null);

    assertContract("graphql/users/login", response);
  }

  @Test
  void login_with_wrong_password() {
    register("wrong-password");

    var response =
        graphql(
            LOGIN,
            variables("email", email("wrong-password"), "password", "not-the-password"),
            null);

    assertContract("graphql/users/login-with-wrong-password", response);
  }

  @Test
  void update_user() {
    var token = register("update-user");
    var changes = new HashMap<String, Object>();
    changes.put("email", email("updated-user"));
    changes.put("username", "updated-user");
    changes.put("bio", "updated");
    changes.put("image", "https://example.com/updated-user.jpg");

    var response = graphql(UPDATE_USER, variables("changes", changes), token);

    assertContract("graphql/users/update-user", response);
  }

  @Test
  void update_user_without_token() {
    var changes = new HashMap<String, Object>();
    changes.put("bio", "updated");

    var response = graphql(UPDATE_USER, variables("changes", changes), null);

    assertContract("graphql/users/update-user-without-token", response);
  }

  @Test
  void me() {
    var token = register("me-user");

    var response = graphql(ME, variables(), token);

    assertContract("graphql/users/me", response);
  }

  @Test
  void me_without_token() {
    var response = graphql(ME, variables(), null);

    assertContract("graphql/users/me-without-token", response);
  }
}
