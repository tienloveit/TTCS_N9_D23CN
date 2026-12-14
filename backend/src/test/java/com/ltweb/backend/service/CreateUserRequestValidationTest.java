package com.ltweb.backend.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.ltweb.backend.dto.request.CreateUserRequest;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

class CreateUserRequestValidationTest {

  @Test
  void signUpNeedsAUsernameAndPassword() {
    CreateUserRequest request = new CreateUserRequest();
    request.setUsername("   ");

    assertThat(invalidFields(request)).contains("username", "password");
  }

  @Test
  void signUpRejectsMalformedEmailAndGender() {
    CreateUserRequest request = valid();
    request.setEmail("not-an-email");
    request.setGender("UNKNOWN");

    assertThat(invalidFields(request)).containsExactlyInAnyOrder("email", "gender");
  }

  @Test
  void completeRequestIsAccepted() {
    assertThat(invalidFields(valid())).isEmpty();
  }

  private static CreateUserRequest valid() {
    CreateUserRequest request = new CreateUserRequest();
    request.setUsername("customer");
    request.setPassword("secret1");
    request.setEmail("customer@example.test");
    request.setGender("FEMALE");
    return request;
  }

  private static Set<String> invalidFields(CreateUserRequest request) {
    try (var factory = Validation.buildDefaultValidatorFactory()) {
      Set<ConstraintViolation<CreateUserRequest>> violations =
          factory.getValidator().validate(request);
      return violations.stream()
          .map(violation -> violation.getPropertyPath().toString())
          .collect(Collectors.toSet());
    }
  }
}
