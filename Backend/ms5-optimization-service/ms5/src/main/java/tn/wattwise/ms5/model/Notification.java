package tn.wattwise.ms5.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import java.time.Instant;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document("notifications")
public class Notification {
    @Id private String id;
    private String userId;
    @Indexed private String householdId;
    private NotificationType type;
    private String title;
    private String message;
    private String sourceType;
    private String sourceId;
    private boolean read;
    private Instant createdAt;
}
