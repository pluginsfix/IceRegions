package pluginsfix.iceregions.domain;

import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class RegionPolicyTest {
    @Test
    void worldLimitAndMemberChecksBehaveAsExpected() {
        assertThat(RegionPolicy.canCreateInWorld("world", Set.of("spawn"))).isTrue();
        assertThat(RegionPolicy.canCreateInWorld("spawn", Set.of("spawn"))).isFalse();
        assertThat(RegionPolicy.hasReachedLimit(3, 3)).isTrue();
        assertThat(RegionPolicy.hasReachedLimit(2, 3)).isFalse();
        assertThat(RegionPolicy.canAddMember(2, 3)).isTrue();
        assertThat(RegionPolicy.canAddMember(3, 3)).isFalse();
    }

    @Test
    void overlapsAnyDetectsConflictAgainstStoredRegions() {
        RegionBounds existingBounds = RegionBounds.centered("world", 0, 0, 5, -64, 320);
        RegionRecord existing = new RegionRecord("rg1", "u1", "Alex", "weak", "world", 0, 64, 0, existingBounds);

        RegionBounds overlapping = RegionBounds.centered("world", 8, 0, 5, -64, 320);
        RegionBounds safe = RegionBounds.centered("world", 20, 0, 5, -64, 320);

        assertThat(RegionPolicy.overlapsAny(overlapping, List.of(existing))).isTrue();
        assertThat(RegionPolicy.overlapsAny(safe, List.of(existing))).isFalse();
    }
}
