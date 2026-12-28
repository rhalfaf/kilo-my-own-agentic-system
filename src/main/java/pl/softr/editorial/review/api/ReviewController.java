package pl.softr.editorial.review.api;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import pl.softr.editorial.review.ReviewService;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/article-projects/{articleProjectId}/reviews")
public class ReviewController {
    private final ReviewService reviewService;

    public ReviewController(ReviewService reviewService) {
        this.reviewService = reviewService;
    }

    @GetMapping
    public List<ReviewRunResponse> listReviews(@PathVariable UUID articleProjectId) {
        return reviewService.findReviews(articleProjectId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ReviewRunResponse runReview(
            @PathVariable UUID articleProjectId,
            @Valid @RequestBody ReviewRequest request,
            Authentication authentication) {
        return reviewService.runReview(
                articleProjectId, request.reviewType(), authentication.getName());
    }
}
