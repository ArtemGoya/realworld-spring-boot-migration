package io.spring.contract.graphql;

import io.restassured.response.Response;
import io.spring.contract.ContractTestBase;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

class UserMutationContractTest extends ContractTestBase {

  private static final String CREATE_USER =
      "mutation CreateUser($input: CreateUserInput) {\n"
          + "  createUser(input: $input) {\n"
          + "    __typename\n"
          + "    ... on UserPayload {\n"
          + "      user { email username token profile { username bio image following } }\n"
          + "    }\n"
          + "    ... on Error { message errors { key value } }\n"
          + "  }\n"
          + "}";

  @Test
  void create_user() {
    Map<String, Object> input = new HashMap<>();
    input.put("email", email("create-user"));
    input.put("username", "create-user");
    input.put("password", PASSWORD);

    Response response = graphql(CREATE_USER, Collections.singletonMap("input", input), null);

    assertContract("graphql/users/create-user", response);
  }
}
