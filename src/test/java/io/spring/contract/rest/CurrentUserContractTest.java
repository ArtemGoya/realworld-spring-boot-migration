package io.spring.contract.rest;

import io.spring.contract.ContractTestBase;
import org.junit.jupiter.api.Test;

class CurrentUserContractTest extends ContractTestBase {

  @Test
  void get_user() {
    var token = register("get-user");
    var response = request(token).get("/user");

    assertContract("rest/user/get", response);
  }

  @Test
  void update_user() {
    var token = register("update-user");
    var response =
        request(token)
            .body(
                updateUserBody(
                    email("updated-user"),
                    "updated-user",
                    "updated",
                    "https://example.com/updated-user.jpg"))
            .put("/user");

    assertContract("rest/user/update", response);
  }
}
