package com.careermatch.dto;

public record AccountSessionResponse(
        String id,
        String email,
        boolean cvSaved,
        String cvPdfName) {
}
