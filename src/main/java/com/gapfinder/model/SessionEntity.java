package com.gapfinder.model;

import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.LocalDateTime;

@Entity
@Table(name = "sessions")
@Data
@NoArgsConstructor
public class SessionEntity {

    @Id
    private String sessionId;

    private String keyword;

    @Column(length = 5000)
    private String mapperOutput;

    @Column(length = 5000)
    private String minerOutput;

    @Column(length = 5000)
    private String clustererOutput;

    @Column(length = 5000)
    private String ideatorOutput;

    @Column(length = 8000)
    private String ideasJson; // serialized List<ProductIdea>

    private LocalDateTime createdAt;

    @PrePersist
    public void prePersist() {
        this.createdAt = LocalDateTime.now();
    }
}
