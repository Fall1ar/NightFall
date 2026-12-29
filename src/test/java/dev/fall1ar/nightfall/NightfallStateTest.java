package dev.fall1ar.nightfall;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NightfallStateTest {
    private static final long DAY = NightfallState.DAY_TICKS;

    @Test
    void dayAndNightBoundaries() {
        assertFalse(NightfallState.isNightTime(0));
        assertFalse(NightfallState.isNightTime(11999));
        assertTrue(NightfallState.isNightTime(12000));
        assertTrue(NightfallState.isNightTime(23999));
        assertFalse(NightfallState.isNightTime(24000));
        assertTrue(NightfallState.isNightTime(24000 + 12000));

        assertEquals(0, NightfallState.dayIndex(0));
        assertEquals(0, NightfallState.dayIndex(23999));
        assertEquals(1, NightfallState.dayIndex(24000));
        assertEquals(2, NightfallState.dayIndex(2 * DAY + 13000));
    }

    @Test
    void currentNightNumberIsNextAtNight() {
        NightfallState state = new NightfallState();

        assertEquals(0, state.currentNightNumber(1000));
        assertEquals(1, state.currentNightNumber(13000));

        state.incrementNight();
        assertEquals(1, state.currentNightNumber(1000));
        assertEquals(2, state.currentNightNumber(13000));
    }

    @Test
    void resetDuringNightKeepsUpcomingNightAsOne() {
        NightfallState state = new NightfallState();
        state.incrementNight();
        state.incrementNight();
        state.incrementNight();
        assertEquals(3, state.getNight());

        long nightTime = DAY + 13000; // night of the second day
        state.reset(nightTime);

        assertEquals(0, state.getNight());
        assertEquals(1, state.currentNightNumber(nightTime));
        assertEquals(1, state.getLastProcessedDay());
        assertEquals(1, state.getLastAnnouncedDay());
        assertFalse(state.isBloodMoonActive());
        assertFalse(state.hasSleptThisNight());
    }

    @Test
    void resetDuringDayAllowsNextSunsetAnnouncement() {
        NightfallState state = new NightfallState();
        state.incrementNight();
        state.setLastAnnouncedDay(1);
        state.setLastProcessedDay(2);

        long dayTime = 2 * DAY + 1000;
        state.reset(dayTime);

        assertEquals(0, state.getNight());
        assertEquals(2, state.getLastProcessedDay());
        assertEquals(1, state.getLastAnnouncedDay());
        assertEquals(1, state.getNight() + 1);
    }

    @Test
    void setNightCommandSetsCurrentOrUpcomingNight() {
        NightfallState dayState = new NightfallState();
        dayState.setNightForCommand(30, 1000);
        assertEquals(29, dayState.getNight());
        assertEquals(30, dayState.getNight() + 1);

        NightfallState nightState = new NightfallState();
        nightState.setNightForCommand(30, 13000);
        assertEquals(29, nightState.getNight());
        assertEquals(30, nightState.currentNightNumber(13000));
    }

    @Test
    void bestNightFollowsTheRecordAndSurvivesReset() {
        NightfallState state = new NightfallState();
        assertTrue(state.incrementNight());
        assertTrue(state.incrementNight());
        assertTrue(state.incrementNight());
        assertEquals(3, state.getBestNight());

        state.reset(DAY + 13000);
        assertEquals(0, state.getNight());
        assertEquals(3, state.getBestNight());

        assertFalse(state.incrementNight());
        assertFalse(state.incrementNight());
        assertFalse(state.incrementNight());
        assertEquals(3, state.getBestNight());
        assertTrue(state.incrementNight());
        assertEquals(4, state.getBestNight());
    }

    @Test
    void resetRecordWipesTheBestNight() {
        NightfallState state = new NightfallState();
        state.incrementNight();
        state.incrementNight();
        state.reset(DAY + 13000);
        state.resetRecord();
        assertEquals(0, state.getBestNight());
        assertTrue(state.incrementNight());
        assertEquals(1, state.getBestNight());
    }
}
