package pluginsfix.iceregions.domain;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class RegionBoundsTest {
    @Test
    void centeredBoundsHaveExpectedSizeAndContainment() {
        RegionBounds bounds = RegionBounds.centered("world", 100, 200, 3, -64, 320);

        assertThat(bounds.minX()).isEqualTo(97);
        assertThat(bounds.maxX()).isEqualTo(103);
        assertThat(bounds.minZ()).isEqualTo(197);
        assertThat(bounds.maxZ()).isEqualTo(203);
        assertThat(bounds.contains("world", 100, 64, 200)).isTrue();
        assertThat(bounds.contains("world", 104, 64, 200)).isFalse();
        assertThat(bounds.contains("world_nether", 100, 64, 200)).isFalse();
    }

    @Test
    void overlapsDetectsIntersectingAndSeparateRegions() {
        RegionBounds a = RegionBounds.centered("world", 0, 0, 10, -64, 320);
        RegionBounds b = RegionBounds.centered("world", 15, 0, 10, -64, 320);
        RegionBounds c = RegionBounds.centered("world", 30, 0, 10, -64, 320);

        assertThat(a.overlaps(b)).isTrue();
        assertThat(a.overlaps(c)).isFalse();
    }
}
