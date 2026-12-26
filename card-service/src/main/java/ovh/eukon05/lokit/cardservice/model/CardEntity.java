package ovh.eukon05.lokit.cardservice.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;
import ovh.eukon05.lokit.cardservice.validation.CardId;

import java.time.Instant;

@Entity
@Table(name = "LOKIT_CARD")
@Getter
@Setter
public class CardEntity {
    @Id
    @CardId
    private String id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "USER_ID", nullable = false)
    private UserEntity user;

    @NotBlank
    @Size(max = 100)
    private String name;
    private boolean active = true;

    @CreationTimestamp
    private Instant createdAt;
    @UpdateTimestamp
    private Instant updatedAt;
}
