package io.spring.contract.rest;

import io.spring.contract.ContractTestBase;
import org.junit.jupiter.api.Test;

class UsersContractTest extends ContractTestBase {

  @Test
  void register_user() {
    var response = request().body(registrationBody("register-user")).post("/users");

    assertContract("rest/users/register", response);
  }

  @Test
  void login_user() {
    var username = "login-user";
    register(username);
    var response = request().body(loginBody(username)).post("/users/login");

    assertContract("rest/users/login", response);
  }
}
