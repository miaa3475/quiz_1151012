package com.example.dynamic_durvey.dto;

import java.time.LocalDate;
import java.util.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

public record SurveyForm(Long id, @NotBlank @Size(max=200) String title,
        @NotBlank @Size(max=12000) String description, @NotNull LocalDate start,
        @NotNull LocalDate end, boolean published, @Pattern(regexp="#[0-9a-fA-F]{6}") String theme, @NotEmpty List<@NotNull @Valid Item> questions) {
    public record Item(Long questId, @NotBlank @Size(max=255) String questName,
            @NotNull @Pattern(regexp="[QMTSLD]") String type, boolean need,
            @NotNull List<@NotNull @Valid Choice> options) {}
    public record Choice(Long code, @NotBlank @Size(max=255) @Pattern(regexp="[^;]+") String optionName,Integer jump) {}
    public record Reply(@NotBlank @Size(max=100) String name,
            @NotBlank @Pattern(regexp="[0-9+() \\-]{8,20}") String phone,
            @NotBlank @Email @Size(max=100) String email,
            @Pattern(regexp="|[1-9][0-9]?|1[01][0-9]|120") String age,
            @NotNull Map<Long,@NotNull @Size(max=12000) String> answers) {}
}
