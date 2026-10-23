package dev.sondank.projectbackend.dto.appuser;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonSetter;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;

public class ProfileUpdateRequest {

    @Getter
    @Size(max = 150)
    private String firstName;

    private boolean firstNameProvided;

    @Getter
    @Size(max = 150)
    private String lastName;

    private boolean lastNameProvided;

    @Getter
    @Size(max = 30)
    @Pattern(
            regexp = "^[+0-9][0-9 .()-]*$",
            message = "Phone contains unsupported characters"
    )
    private String phone;

    private boolean phoneProvided;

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
    public void setPhone(String phone) {
        this.phoneProvided = true;
        this.phone = trimToNull(phone);
    }

    @JsonIgnore
    public boolean isFirstNameProvided() {
        return firstNameProvided;
    }

    @JsonIgnore
    public boolean isLastNameProvided() {
        return lastNameProvided;
    }

    @JsonIgnore
    public boolean isPhoneProvided() {
        return phoneProvided;
    }

    @JsonIgnore
    public boolean hasAnyField() {
        return firstNameProvided || lastNameProvided || phoneProvided;
    }

    private static String trimToNull(String value) {
        if (value == null) {
            return null;
        }

        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}