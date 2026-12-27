package com.shailender.orderhub.order;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.util.List;

public record OrderRequest(
        @NotBlank @Email String customerEmail,
        @NotEmpty List<@NotNull @Valid Line> items) {

    public record Line(@NotNull Long productId, @Positive int quantity) {
    }
}
