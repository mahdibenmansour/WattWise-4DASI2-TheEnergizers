package tn.wattwise.marketplace;


import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Set;
import jakarta.validation.constraints.*;

public final class ApiModels {
    private ApiModels() {}
    public enum ProfessionalType { ELECTRICIAN, COMPANY }
    public enum VerificationStatus { PENDING, APPROVED, REJECTED, SUSPENDED }
    public enum SwipeDirection { LEFT, RIGHT }
    public enum ConversationStatus { ACTIVE, CLOSED, BLOCKED }
    public record ProfileInput(
        @NotBlank @Size(max=120) String name, @NotNull ProfessionalType type,
        @NotBlank @Size(max=3000) String description,
        @NotBlank @Pattern(regexp="[+0-9 ()-]{6,30}") String phone,
        @NotBlank @Size(max=100) String city, @NotBlank @Size(max=100) String governorate,
        @NotNull @DecimalMin("-90") @DecimalMax("90") BigDecimal latitude,
        @NotNull @DecimalMin("-180") @DecimalMax("180") BigDecimal longitude,
        @NotNull @Min(1) @Max(1000) Integer serviceRadiusKm,
        @NotNull @Size(max=20) Set<@NotNull @Positive Long> categoryIds) {}
    public record CategoryInput(@NotBlank @Size(max=100) String name,
                                @NotBlank @Size(max=500) String description) {}
    public record PhotoInput(@NotBlank @Size(max=2048) @Pattern(regexp="https?://[^\\s]+") String imageUrl,
                             @NotNull @Min(0) @Max(19) Integer position) {}
    public record VerificationInput(@NotNull VerificationStatus decision,
                                    @NotBlank @Size(max=1000) String reason) {}
    public record SwipeInput(@NotNull @Positive Long profileId, @NotNull SwipeDirection direction) {}
    public record MessageInput(@NotBlank @Size(max=4000) String content) {}
    public record StatusInput(@NotNull ConversationStatus status) {}
    public record ReviewInput(@NotNull @Min(1) @Max(5) Integer rating,
                              @NotBlank @Size(max=2000) String comment) {}
    public record Profile(long profileId, String ownerUserId, String name, ProfessionalType type,
        String description, String phone, String city, String governorate, BigDecimal latitude,
        BigDecimal longitude, int serviceRadiusKm, VerificationStatus status, boolean archived,
        OffsetDateTime createdAt) {}
    public record Category(long categoryId, String name, String description) {}
    public record Photo(long photoId, long profileId, String imageUrl, int position) {}
    public record Verification(long verificationId, long profileId, String adminUserId,
        VerificationStatus decision, String reason, OffsetDateTime createdAt) {}
    public record Conversation(long conversationId, String customerUserId, long profileId,
        ConversationStatus status, String blockedBy, OffsetDateTime createdAt, OffsetDateTime lastMessageAt) {}
    public record Swipe(long swipeId, String customerUserId, long profileId,
        SwipeDirection direction, OffsetDateTime createdAt) {}
    public record Message(long messageId, long conversationId, String senderUserId,
        String content, OffsetDateTime sentAt, OffsetDateTime readAt) {}
    public record Review(long reviewId, long conversationId, String customerUserId, long profileId,
        int rating, String comment, OffsetDateTime createdAt) {}
    public record Reputation(long reviewCount, double averageRating) {}
    public record ProfileDetail(Profile profile, List<Category> categories, List<Photo> photos, Reputation reputation) {}
    public record SwipeResult(Swipe swipe, Conversation conversation) {}
    public record Page<T>(List<T> items, int page, int size) {}
}
