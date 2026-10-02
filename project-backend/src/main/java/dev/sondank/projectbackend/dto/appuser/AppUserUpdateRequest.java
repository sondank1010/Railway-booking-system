package dev.sondank.projectbackend.dto.appuser;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonSetter;
import dev.sondank.projectbackend.model.enums.AppUserStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;

import java.util.Locale;

@Schema(description = "Request body for partially updating an application user. externalSubject and audit timestamps cannot be changed.")
public class AppUserUpdateRequest {
    @Getter
    @Schema(description = "Unique email address", example = "linh.nguyen@example.com")
    @Email(message = "Email must be a valid email address")
    @Size(max = 255, message = "Email must not exceed 255 characters")
    private String email;
    private boolean emailProvided;

    @Getter
    @Schema(description = "Optional phone number in international format; send null to clear", example = "+84901234567")
    @Size(max = 30, message = "Phone must not exceed 30 characters")
    @Pattern(regexp = "^$|^[+0-9][0-9 .()-]*$", message = "Phone contains unsupported characters")
    private String phone;
    private boolean phoneProvided;

    @Getter
    @Schema(description = "User's first name", example = "Linh")
    @Size(max = 150, message = "First name must not exceed 150 characters")
    private String firstName;
    private boolean firstNameProvided;

    @Getter
    @Schema(description = "User's last name", example = "Nguyen")
    @Size(max = 150, message = "Last name must not exceed 150 characters")
    private String lastName;
    private boolean lastNameProvided;

    @Getter
    @Schema(description = "Account status", example = "LOCKED")
    private AppUserStatus status;
    private boolean statusProvided;

    @JsonSetter
    public void setEmail(String email) {
        this.emailProvided = true;
        this.email = email == null ? null : email.trim().toLowerCase(Locale.ROOT);
    }

    @JsonSetter
    public void setPhone(String phone) {
        this.phoneProvided = true;
        this.phone = trimToNull(phone);
    }

    @JsonSetter
    public void setFirstName(String firstName) {
        this.firstNameProvided = true;
        this.firstName = firstName == null ? null : firstName.trim();
    }

    @JsonSetter
    public void setLastName(String lastName) {
        this.lastNameProvided = true;
        this.lastName = lastName == null ? null : lastName.trim();
    }

    @JsonSetter
    public void setStatus(AppUserStatus status) {
        this.statusProvided = true;
        this.status = status;
    }

    @JsonIgnore
    public boolean isEmailProvided() { return emailProvided; }
    @JsonIgnore
    public boolean isPhoneProvided() { return phoneProvided; }
    @JsonIgnore
    public boolean isFirstNameProvided() { return firstNameProvided; }
    @JsonIgnore
    public boolean isLastNameProvided() { return lastNameProvided; }
    @JsonIgnore
    public boolean isStatusProvided() { return statusProvided; }
    @JsonIgnore
    public boolean hasAnyField() {
        return emailProvided || phoneProvided || firstNameProvided || lastNameProvided || statusProvided;
    }

    private static String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
