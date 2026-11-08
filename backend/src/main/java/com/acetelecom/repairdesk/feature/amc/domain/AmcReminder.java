package com.acetelecom.repairdesk.feature.amc.domain;

import java.io.Serializable;
import java.time.LocalDate;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "amc_reminders")
@Getter
@Setter
@NoArgsConstructor
public class AmcReminder {

    @EmbeddedId
    private Key id;

    @Column(name = "sent_on", nullable = false)
    private LocalDate sentOn;

    @Embeddable
    @Getter
    @Setter
    @NoArgsConstructor
    @EqualsAndHashCode
    public static class Key implements Serializable {

        @Column(name = "contract_id", nullable = false)
        private UUID contractId;

        @Column(name = "days_before", nullable = false)
        private int daysBefore;

        public Key(UUID contractId, int daysBefore) {
            this.contractId = contractId;
            this.daysBefore = daysBefore;
        }
    }
}
