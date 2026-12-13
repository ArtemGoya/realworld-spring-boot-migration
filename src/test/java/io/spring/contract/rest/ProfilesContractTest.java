package io.spring.contract.rest;

import io.spring.contract.ContractTestBase;
import org.junit.jupiter.api.Test;

class ProfilesContractTest extends ContractTestBase {

  @Test
  void get_user_profile() {
    var username = "get-user-profile";
    var token = register(username);
    var response = request(token).pathParam("username", username).get("/profiles/{username}");

    assertContract("rest/profiles/get", response);
  }

  @Test
  void follow_user() {
    var followerToken = register("follow-user");
    var followedUsername = "another-follow-user";
    register(followedUsername);
    var response =
        request(followerToken)
            .pathParam("username", followedUsername)
            .post("/profiles/{username}/follow");

    assertContract("rest/profiles/follow", response);
  }

  @Test
  void unfollow_user() {
    var followerToken = register("unfollow-user");
    var followedUsername = "another-unfollow-user";
    register(followedUsername);
    followUser(followerToken, followedUsername);
    var response =
        request(followerToken)
            .pathParam("username", followedUsername)
            .delete("/profiles/{username}/follow");

    assertContract("rest/profiles/unfollow", response);
  }
}
