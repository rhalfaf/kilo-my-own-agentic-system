package pl.softr.editorial.review;

import java.util.Map;

public record ReviewResult(Map<String, Object> report, boolean simulated) {
}
