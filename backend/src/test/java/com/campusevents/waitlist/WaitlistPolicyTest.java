package com.campusevents.waitlist;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.List;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.api.Test;

import com.campusevents.registration.Registration;
import com.campusevents.registration.RegistrationStatus;

class WaitlistPolicyTest {

    private static final Instant T0 = Instant.parse("2026-12-01T10:00:00Z");

    @ParameterizedTest(name = "capacity {0} -> limit {1}")
    @CsvSource({"1,0", "2,1", "5,2", "10,5", "11,5", "50,25", "5000,2500"})
    void waitlistLimitIsHalfOfCapacityRoundedDown(int capacity, int expectedLimit) {
        assertThat(WaitlistPolicy.maxWaitlistSize(capacity)).isEqualTo(expectedLimit);
    }

    @Test
    void queueSortsByJoinedAtThenIdAndSkipsOtherStatuses() {
        Registration late = new Registration(1L, 1L, 11L, RegistrationStatus.WAITLISTED, T0.plusSeconds(5));
        Registration tieHighId = new Registration(9L, 1L, 12L, RegistrationStatus.WAITLISTED, T0);
        Registration tieLowId = new Registration(4L, 1L, 13L, RegistrationStatus.WAITLISTED, T0);
        Registration confirmed = new Registration(2L, 1L, 14L, RegistrationStatus.CONFIRMED, T0.minusSeconds(60));
        Registration cancelled = new Registration(3L, 1L, 15L, RegistrationStatus.CANCELLED, T0.minusSeconds(60));

        List<Registration> queue = WaitlistPolicy.queue(List.of(late, tieHighId, confirmed, tieLowId, cancelled));

        assertThat(queue).containsExactly(tieLowId, tieHighId, late);
        assertThat(WaitlistPolicy.positionOf(late, queue)).hasValue(3);
        assertThat(WaitlistPolicy.positionOf(confirmed, List.of(late, confirmed))).isEmpty();
    }
}
