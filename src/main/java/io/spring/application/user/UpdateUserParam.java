package io.spring.application.user;

import com.fasterxml.jackson.annotation.JsonRootName;
import jakarta.validation.constraints.Email;
import lombok.Builder;

@JsonRootName("user")
@Builder
public record UpdateUserParam(
    @Email(message = "should be an email") String email,
    String password,
    String username,
    String bio,
    String image) {}
