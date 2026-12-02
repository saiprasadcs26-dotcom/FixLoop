package com.fixloop.dto;

import java.math.BigDecimal;
import java.util.List;

/** repair = true means "repair it"; false means "replace it". */
public record RecommendationResponse(boolean repair, List<String> reasons, BigDecimal currentValue) {
}
