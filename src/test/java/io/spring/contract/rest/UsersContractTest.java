package io.spring.contract.rest;

import io.restassured.response.Response;
import io.spring.contract.ContractTestBase;
import org.junit.jupiter.api.Test;

class UsersContractTest extends ContractTestBase {

  @Test
  void register_user() {
    Response response = request().body(registration("register-user")).post("/users");

    assertContract("rest/users/register", response);
  }
}
