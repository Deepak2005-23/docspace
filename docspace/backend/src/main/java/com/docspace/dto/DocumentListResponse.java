package com.docspace.dto;

import java.util.List;

public record DocumentListResponse(List<DocumentSummary> mine, List<DocumentSummary> shared) {
}
