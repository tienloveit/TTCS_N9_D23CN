package com.ltweb.backend.dto.request;

import com.ltweb.backend.enums.UserRole;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class CreateUserRequest {
  @NotBlank(message = "Username is required")
  private String username;

  private String fullName;

  @Email(message = "Email is invalid")
  private String email;

  private String phoneNumber;

  @NotBlank(message = "Password is required")
  @Size(min = 6, message = "Password must be at least 6 characters")
  private String password;

  @Pattern(regexp = "MALE|FEMALE|OTHER", message = "Gender is invalid")
  private String gender;

  private LocalDate dob;
  private UserRole role; // optional – admin can assign role at creation
  private Long branchId;
}
