package com.example.companylens.dto;

import java.time.LocalDate;
import java.util.List;

public record PscDto(
        String name,
        List<String> natureOfControl,
        LocalDate notifiedOn,
        LocalDate ceasedOn
) {
}
