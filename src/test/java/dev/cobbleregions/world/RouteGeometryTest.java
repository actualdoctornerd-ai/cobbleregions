package dev.cobbleregions.world;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** Route geometry: a road's centre line, segment projection, and the profile's pure helpers (RoadProfile). */
class RouteGeometryTest {

    /** A free road (no towns or caves at its ends) along the polyline (x0, z0), (x1, z1), ... */
    static Road road(double halfWidth, double... xz) {
        int n = xz.length / 2;
        double[] px = new double[n], pz = new double[n], pt = new double[n];
        for (int i = 0; i < n; i++) { px[i] = xz[2 * i]; pz[i] = xz[2 * i + 1]; pt[i] = i; }
        return new Road("test road", halfWidth, null, px.clone(), pz.clone(), new Object[n], new double[][]{px, pz, pt});
    }

    @Test
    void lengthAndPointsAlongAnLShape() {
        Road r = road(3, 0, 0, 30, 0, 30, 40);
        assertEquals(70, r.length(), 1e-9);
        assertArrayEquals(new double[]{15, 0, 1, 0}, r.at(15), 1e-9);
        assertArrayEquals(new double[]{30, 10, 0, 1}, r.at(40), 1e-9);
        assertArrayEquals(new double[]{0, 0, 1, 0}, r.at(-5), 1e-9);      // clamped to the ends
        assertArrayEquals(new double[]{30, 40, 0, 1}, r.at(500), 1e-9);
        assertTrue(r.near(-10, -10, -5, -5, 6));
        assertFalse(r.near(100, 100, 120, 120, 6));
    }

    @Test
    void freeRoadKeepsItsWidthAndHasNoTurns() {
        Road r = road(3, 0, 0, 100, 0);
        assertNull(r.startTown());
        assertNull(r.endTown());
        assertEquals(0, r.turns().length);
        assertEquals(3, r.halfWidthAt(0), 1e-9);
        assertEquals(3, r.halfWidthAt(50), 1e-9);
        assertEquals("free/free", r.endKinds());
    }

    @Test
    void spansGapsAndBoresByArcLength() {
        Road r = road(3, 0, 0, 200, 0);
        r.spans = new double[][]{{20, 40, 1, 12}, {100, 130, 2, 20}};
        r.seaGaps = new double[][]{{150, 170}};
        r.bores = new double[][]{{60, 80}};
        assertNull(r.spanAt(10));
        assertEquals(1, r.spanAt(20)[2]);
        assertEquals(2, r.spanAt(130)[2]);
        assertNull(r.spanAt(131));
        assertTrue(r.seaGapAt(160));
        assertFalse(r.seaGapAt(149));
        assertEquals(0, r.boreAt(70));
        assertEquals(-1, r.boreAt(90));
    }

    @Test
    void projectOntoASegment() {
        assertArrayEquals(new double[]{5, 0.5}, Places.project(0, 0, 10, 0, 5, 5), 1e-9);
        assertArrayEquals(new double[]{5, 0}, Places.project(0, 0, 10, 0, -3, 4), 1e-9);    // before the start: the start
        assertArrayEquals(new double[]{5, 1}, Places.project(0, 0, 10, 0, 13, -4), 1e-9);   // past the end: the end
        assertArrayEquals(new double[]{5, 0}, Places.project(2, 2, 2, 2, 5, 6), 1e-9);      // a point segment
    }

    @Test
    void nodeArcFindsEachControlNode() {
        Road r = road(3, 0, 0, 30, 0, 30, 40);
        assertEquals(0, Places.nodeArc(r, 0), 1e-9);
        assertEquals(30, Places.nodeArc(r, 1), 1e-9);
        assertEquals(70, Places.nodeArc(r, 2), 1e-9);
    }

    @Test
    void morphDilatesAndErodes() {
        double[] v = {1, 5, 1, 1, 1, 0, 1};
        assertArrayEquals(new double[]{5, 5, 5, 1, 1, 1, 1}, RoadProfile.morph(v, 1, true), 0);
        assertArrayEquals(new double[]{1, 1, 1, 1, 0, 0, 0}, RoadProfile.morph(v, 1, false), 0);
        // closing (dilate then erode) fills a dip narrower than the window; opening cuts a spike
        double[] dip = {9, 9, 9, 2, 9, 9, 9};
        assertArrayEquals(new double[]{9, 9, 9, 9, 9, 9, 9}, RoadProfile.morph(RoadProfile.morph(dip, 1, true), 1, false), 0);
        double[] spike = {2, 2, 2, 9, 2, 2, 2};
        assertArrayEquals(new double[]{2, 2, 2, 2, 2, 2, 2}, RoadProfile.morph(RoadProfile.morph(spike, 1, false), 1, true), 0);
    }

    @Test
    void spansCloserThanMinSpanJoin() {
        List<double[]> spans = new ArrayList<>();
        RoadProfile.addSpan(spans, 10, 30, 12);
        RoadProfile.addSpan(spans, 30 + RoadProfile.MIN_SPAN - 1, 80, 20);   // gap under MIN_SPAN: one span
        RoadProfile.addSpan(spans, 80 + RoadProfile.MIN_SPAN, 120, 10);       // a real gap: a second span
        assertEquals(2, spans.size());
        assertArrayEquals(new double[]{10, 80, 20}, spans.get(0), 0);
        assertArrayEquals(new double[]{80 + RoadProfile.MIN_SPAN, 120, 10}, spans.get(1), 0);
    }

    @Test
    void crestBetweenTwoSpans() {
        // grade level at 100 over 9 samples, 8 blocks apart; two spans either side of the middle
        double[] a = {100, 100, 100, 100, 100, 100, 100, 100, 100};
        double[] dip = {100, 80, 80, 80, 80, 80, 80, 80, 100};
        double[] crest = {100, 80, 80, 80, 99, 80, 80, 80, 100};
        assertFalse(RoadProfile.crestBetween(dip, a, 8, 9, 0, 64, 24, 40));
        assertTrue(RoadProfile.crestBetween(crest, a, 8, 9, 0, 64, 24, 40));
    }

    @Test
    void spanAgainstACrestFlank() {
        boolean[] crest = new boolean[20];
        double[] sp = {40, 80};   // samples 5 .. 10 at 8 blocks
        assertFalse(RoadProfile.againstCrest(crest, 8, 20, sp));
        crest[12] = true;          // two samples past the end
        assertTrue(RoadProfile.againstCrest(crest, 8, 20, sp));
        crest[12] = false; crest[3] = true;   // two samples before the start
        assertTrue(RoadProfile.againstCrest(crest, 8, 20, sp));
        crest[3] = false; crest[16] = true;   // well past the end
        assertFalse(RoadProfile.againstCrest(crest, 8, 20, sp));
    }

    @Test
    void descentsSplitBetweenTheTwoEnds() {
        // no descent turns: none
        assertEquals(0, RoadProfile.descents(road(3, 0, 0, 100, 0)).length);
        // free start (no town): every descent turn belongs to the end
        double[] px = {0, 50, 100, 150, 200}, pz = new double[5], pt = {0, 1, 2, 3, 4};
        Road r = new Road("d", 3, null, px.clone(), pz.clone(), new Object[]{null, null, "descent", "descent", null}, new double[][]{px, pz, pt});
        double[][] d = RoadProfile.descents(r);
        assertEquals(1, d.length);
        assertArrayEquals(new double[]{50, 200}, d[0], 1e-9);
    }
}
