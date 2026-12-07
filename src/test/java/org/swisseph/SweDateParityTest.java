package org.swisseph;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.parallel.Isolated;
import org.swisseph.api.ISweDate;
import org.swisseph.app.SweEnumEntity;
import org.swisseph.app.SweJulianDate;
import org.swisseph.app.SweNativeDate;
import swisseph.SDate;
import swisseph.SweDate;
import swisseph.SwissephException;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;
import static swisseph.SweConst.*;

/**
 * {@link ISweDate} against {@link SweDate}: every public static method of SweDate as
 * {@code ISweDate.x(sw, ...)}, and {@link SweNativeDate} against SweDate instance by instance -
 * with the Java engine (the same numbers) and with the native one (C, the parity tolerances of
 * {@link UtcParityTest} and {@link DeltaTParityTest}).
 * <p>
 * {@code @Isolated}: the tidal acceleration is global.
 *
 * @author Yura Krymlov
 * @version 1.0, 2026-12
 */
@Isolated
public class SweDateParityTest extends AbstractTest {

    static final double[] JDS = {0.0, 625673.5, 1000000.25, 1757583.5, 2086307.5, 2268923.5, 2299159.5,
            2299160.0, 2299160.5, 2299161.25, 2312752.5, 2415020.5, 2434500.5, 2441317.5, 2451545.0,
            2457754.4999999, 2457754.5, 2461041.5, 2461382.71234567, 2488069.5, 2670000.5};

    static final int[][] DATES = {{-3000, 2, 29}, {-1, 12, 31}, {0, 1, 1}, {100, 3, 1}, {1000, 2, 29},
            {1582, 10, 4}, {1582, 10, 10}, {1582, 10, 15}, {1600, 2, 29}, {1900, 2, 29}, {1972, 6, 30},
            {2000, 2, 29}, {2016, 12, 31}, {2017, 2, 30}, {2026, 12, 6}, {2100, 13, 1}, {4000, 1, 1}};

    static final double[] HOURS = {0, 7.123456789, 12, 23.99999};

    private static ISwissEph[] engines() {
        return new ISwissEph[]{getSwissEph(), getSwephExp()};
    }

    private static boolean isJava(ISwissEph sw) {
        return sw instanceof swisseph.SwissEph;
    }

    /** hours: exact with the Java engine, an ulp or two with C */
    private static double tolH(ISwissEph sw) {
        return isJava(sw) ? 0 : 1e-9;
    }

    private static void assertSDate(SDate expected, SDate actual, double secTol, String ctx) {
        assertArrayEquals(expected.date(), actual.date(), ctx);
        assertEquals(expected.second(), actual.second(), secTol, ctx + " second");
        assertEquals(expected.hour(), actual.hour(), secTol / 3600, ctx + " hour");
    }

    @Test
    void constants() {
        assertEquals(SweDate.SE_KEEP_DATE, ISweDate.SE_KEEP_DATE);
        assertEquals(SweDate.SE_KEEP_JD, ISweDate.SE_KEEP_JD);
        assertEquals(SweDate.SE_JUL_CAL, ISweDate.SE_JUL_CAL);
        assertEquals(SweDate.SE_GREG_CAL, ISweDate.SE_GREG_CAL);
        assertEquals(SweDate.SUNDAY, ISweDate.SUNDAY);
        assertEquals(SweDate.SATURDAY, ISweDate.SATURDAY);
        assertEquals(SweDate.JD0, ISweDate.JD0);
        assertEquals(SweDate.JD_GC0, ISweDate.JD_GC0);
        final SweDate gc0 = new SweDate(SweDate.JD_GC0, SweDate.SE_GREG_CAL);
        assertArrayEquals(new int[]{gc0.getYear(), gc0.getMonth(), gc0.getDay(), 0, 0}, ISweDate.DT_GC0.date());
        assertEquals(gc0.getHour(), ISweDate.DT_GC0.hour());
        assertEquals(1, ISweDate.gregflag(ISweDate.SE_GREG_CAL));
        assertEquals(0, ISweDate.gregflag(ISweDate.SE_JUL_CAL));
    }

    @Test
    void julianDayAndCalendar() {
        for (ISwissEph sw : engines()) {
            for (int[] d : DATES) for (double h : HOURS) for (boolean cal : new boolean[]{true, false}) {
                final String ctx = sw.getClass().getSimpleName() + " " + d[0] + "-" + d[1] + "-" + d[2] + " " + h + " " + cal;
                assertEquals(SweDate.getJulDay(d[0], d[1], d[2], h), ISweDate.getJulDay(sw, d[0], d[1], d[2], h), 0, ctx);
                assertEquals(SweDate.getJulDay(d[0], d[1], d[2], h, cal), ISweDate.getJulDay(sw, d[0], d[1], d[2], h, cal), 0, ctx);
                assertEquals(SweDate.swe_julday(d[0], d[1], d[2], h, cal), ISweDate.swe_julday(sw, d[0], d[1], d[2], h, cal), 0, ctx);
                assertEquals(SweDate.getDayOfWeekNr(d[0], d[1], d[2]), ISweDate.getDayOfWeekNr(sw, d[0], d[1], d[2]), ctx);
                assertEquals(SweDate.getDayOfWeekNr(d[0], d[1], d[2], cal), ISweDate.getDayOfWeekNr(sw, d[0], d[1], d[2], cal), ctx);
            }
            for (double jd : JDS) for (boolean cal : new boolean[]{true, false}) {
                final String ctx = sw.getClass().getSimpleName() + " jd " + jd + " " + cal;
                final SweDate sd = new SweDate(jd, cal); // = SweDate.swe_revjul(jd, cal)
                final SDate r = ISweDate.swe_revjul(sw, jd, cal);
                assertArrayEquals(new int[]{sd.getYear(), sd.getMonth(), sd.getDay()},
                        new int[]{r.date()[0], r.date()[1], r.date()[2]}, ctx);
                assertEquals(sd.getHour(), r.hour(), tolH(sw), ctx);
                assertEquals(SweDate.getDayOfWeekNr(jd), ISweDate.getDayOfWeekNr(jd), ctx);
                assertEquals(SweDate.getDate(jd), ISweDate.getDate(jd), ctx);
            }
        }
    }

    @Test
    void deltaTAndTidalAcceleration() {
        try {
            for (double tacc : new double[]{SE_TIDAL_AUTOMATIC, SE_TIDAL_DE200, SE_TIDAL_DE431}) {
                SweDate.setGlobalTidalAcc(tacc);
                for (ISwissEph sw : engines()) {
                    ISweDate.setGlobalTidalAcc(sw, tacc);
                    final String c = sw.getClass().getSimpleName() + " t_acc " + tacc;
                    assertEquals(SweDate.getGlobalTidalAcc(), ISweDate.getGlobalTidalAcc(sw), 1e-12, c);
                    for (double jd : JDS) {
                        final String ctx = c + " jd " + jd;
                        final double tol = isJava(sw) ? 1e-15 : DeltaTParityTest.DT_TOL_S / 86400;
                        assertEquals(SweDate.getDeltaT(jd), ISweDate.getDeltaT(sw, jd), tol, ctx);
                        assertEquals(SweDate.calc_deltaT(jd), ISweDate.calc_deltaT(sw, jd), tol, ctx);
                        assertEquals(new SweDate(jd).getDeltaT(), new SweNativeDate(sw, jd).getDeltaT(), tol, ctx);
                    }
                }
            }
        } finally {
            SweDate.setGlobalTidalAcc(SE_TIDAL_AUTOMATIC);
            getSwephExp().swe_set_tid_acc(SE_TIDAL_AUTOMATIC);
        }
    }

    @Test
    void timeZones() {
        final double[][] times = {{0, 0, 0}, {5, 30, 0}, {23, 59, 59.5}, {23, 59, 60}, {12, 0, 1e-3}};
        for (ISwissEph sw : engines()) for (int[] d : DATES) for (double[] t : times)
            for (double tz : new double[]{0, 5.5, -3, 14, -12.75}) {
                final String ctx = sw.getClass().getSimpleName() + " " + d[0] + "-" + d[1] + "-" + d[2] + " " + t[0] + ":" + t[1] + ":" + t[2] + " tz " + tz;
                assertSDate(SweDate.getLocalTimeFromUTC(d[0], d[1], d[2], (int) t[0], (int) t[1], t[2], tz),
                        ISweDate.getLocalTimeFromUTC(sw, d[0], d[1], d[2], (int) t[0], (int) t[1], t[2], tz), 1e-9, ctx);
                assertSDate(SweDate.getUTCFromLocalTime(d[0], d[1], d[2], (int) t[0], (int) t[1], t[2], tz),
                        ISweDate.getUTCFromLocalTime(sw, d[0], d[1], d[2], (int) t[0], (int) t[1], t[2], tz), 1e-9, ctx);
            }
    }

    @Test
    void utc() {
        final double[][] times = {{0, 0, 0}, {12, 30, 15.25}, {23, 59, 59.9}, {23, 59, 60}, {23, 59, 60.5},
                {23, 59, 61}, {23, 58, 60}, {24, 0, 0}, {25, 10, 0}, {-1, 0, 0}, {3, 60, 0}, {3, 5, -.125}};
        int refused = 0, normalised = 0;
        for (ISwissEph sw : engines()) for (boolean greg : new boolean[]{true, false}) for (int[] d : DATES) for (double[] t : times) {
            final int h = (int) t[0], m = (int) t[1];
            final double s = t[2];
            final String ctx = sw.getClass().getSimpleName() + " " + d[0] + "-" + d[1] + "-" + d[2] + " " + h + ":" + m + ":" + s + " greg " + greg;
            final String ej = SweDate.getInvalidUTCDateError(d[0], d[1], d[2], h, m, s, greg);
            assertEquals(ej, ISweDate.getInvalidUTCDateError(sw, d[0], d[1], d[2], h, m, s, greg), ctx);
            assertEquals(SweDate.isValidUTCDate(d[0], d[1], d[2], h, m, s, greg),
                    ISweDate.isValidUTCDate(sw, d[0], d[1], d[2], h, m, s, greg), ctx);
            for (boolean check : new boolean[]{true, false}) {
                double[] rj = null, rn = null;
                SwissephException xj = null, xn = null;
                try { rj = SweDate.getJDfromUTC(d[0], d[1], d[2], h, m, s, greg, check); } catch (SwissephException e) { xj = e; }
                try { rn = ISweDate.getJDfromUTC(sw, d[0], d[1], d[2], h, m, s, greg, check); } catch (SwissephException e) { xn = e; }
                {
                    assertEquals(xj == null, xn == null, ctx + " check " + check + ": " + xj + " / " + xn);
                }
                if (xj != null && xn != null) {
                    assertEquals(xj.getMessage(), xn.getMessage(), ctx);
                    assertEquals(xj.getType(), xn.getType(), ctx);
                    if (check) refused++;
                } else if (rj != null && rn != null) {
                    assertArrayEquals(rj, rn, 1e-9, ctx + " check " + check);
                    if (!check && ej != null) normalised++;
                }
            }
        }
        assertTrue(refused > 100, "refused " + refused);
        assertTrue(normalised > 50, "normalised " + normalised);
    }

    @Test
    void utcFromJulianDay() {
        final double[] after = {-2, -.5, 0, .5 - 1.2e-5, .5 - 6e-6, .5, .5 + 6e-6, 1, 1.5, 30};
        for (ISwissEph sw : engines()) for (boolean greg : new boolean[]{true, false}) for (int[] d : UtcParityTest.DAYS) {
            final double noon = SweDate.getJDfromUTC(d[0], d[1], d[2], 12, 0, 0, true, true)[0];
            for (double t : after) {
                final double jd = noon + t;
                final String ctx = sw.getClass().getSimpleName() + " " + jd + " greg " + greg;
                assertSDate(SweDate.getUTCfromJDET(jd, greg), ISweDate.getUTCfromJDET(sw, jd, greg), 1e-6, ctx + " ET");
                assertSDate(SweDate.getUTCfromJDUT1(jd, greg), ISweDate.getUTCfromJDUT1(sw, jd, greg), 1e-6, ctx + " UT1");
            }
        }
    }

    private static void assertSame(SweDate j, ISweDate n, double tolH, String ctx) {
        assertEquals(j.getYear(), n.getYear(), ctx + " year");
        assertEquals(j.getMonth(), n.getMonth(), ctx + " month");
        assertEquals(j.getDay(), n.getDay(), ctx + " day");
        assertEquals(j.getHour(), n.getHour(), tolH, ctx + " hour");
        assertEquals(j.getTime(), n.getTime(), tolH, ctx + " time");
        assertEquals(j.getJulDay(), n.getJulDay(), tolH, ctx + " jd");
        assertEquals(j.getCalendarType(), n.getCalendarType(), ctx + " calendar");
        assertEquals(j.getDayOfWeekNr(), n.getDayOfWeekNr(), ctx + " day of week");
        assertEquals(j.getGregorianChange(), n.getGregorianChange(), ctx + " gregorian change");
        assertEquals(j.checkDate(), n.checkDate(), ctx + " checkDate");
        if (tolH == 0) {
            assertEquals(j.getDate(1000), n.getDate(1000), ctx + " date");
            assertEquals(j.toStringShort(), n.toStringShort(), ctx + " toStringShort");
            assertEquals(localDateTime(j::getLocalDateTime), localDateTime(n::getLocalDateTime), ctx + " LocalDateTime");
            assertEquals(localDateTime(() -> SweDate.getLocalDateTime(j)), localDateTime(() -> ISweDate.getLocalDateTime(n)), ctx + " LocalDateTime");
        }
        assertEquals(new SweJulianDate(j).julianDay(), n.toJulianDate().julianDay(), tolH, ctx + " SweJulianDate");
        assertArrayEquals(new SweJulianDate(j).date(), n.toJulianDate().date(), ctx + " SweJulianDate");
    }

    /** the LocalDateTime, or the class of the exception (an invalid date throws in both) */
    private static Object localDateTime(java.util.function.Supplier<java.time.LocalDateTime> f) {
        try {
            return f.get();
        } catch (RuntimeException e) {
            return e.getClass();
        }
    }

    @Test
    void instances() {
        for (ISwissEph sw : engines()) {
            final double tol = tolH(sw);
            final String e = sw.getClass().getSimpleName() + " ";
            for (double jd : JDS) {
                assertSame(new SweDate(jd), new SweNativeDate(sw, jd), tol, e + jd);
                assertSame(new SweDate(jd), sw.getSweDate(jd), tol, e + jd);
                for (boolean cal : new boolean[]{true, false}) {
                    assertSame(new SweDate(jd, cal), new SweNativeDate(sw, jd, cal), tol, e + jd + " " + cal);
                    assertSame(new SweDate(jd, cal), sw.getSweDate(jd, cal), tol, e + jd + " " + cal);
                }
                // setters: every one, the same sequence on both
                final SweDate j = new SweDate(jd);
                final ISweDate n = new SweNativeDate(sw, jd);
                String c = e + jd;
                j.setJulDay(jd + 0.3); n.setJulDay(jd + 0.3); assertSame(j, n, tol, c + " setJulDay");
                j.setCalendarType(!j.getCalendarType(), SweDate.SE_KEEP_JD); n.setCalendarType(!n.getCalendarType(), ISweDate.SE_KEEP_JD); assertSame(j, n, tol, c + " keepJD");
                j.setCalendarType(!j.getCalendarType(), SweDate.SE_KEEP_DATE); n.setCalendarType(!n.getCalendarType(), ISweDate.SE_KEEP_DATE); assertSame(j, n, tol, c + " keepDate");
                j.updateCalendarType(); n.updateCalendarType(); assertSame(j, n, tol, c + " update");
                assertEquals(j.setYear(j.getYear() + 1, true), n.setYear(n.getYear() + 1, true), c);
                assertSame(j, n, tol, c + " setYear check");
                assertEquals(j.setMonth(2, true), n.setMonth(2, true), c);
                assertSame(j, n, tol, c + " setMonth check");
                assertEquals(j.setDay(30, true), n.setDay(30, true), c);
                assertSame(j, n, tol, c + " setDay check");
                assertEquals(j.setYear(2001), n.setYear(2001), c);
                assertEquals(j.setMonth(13), n.setMonth(13), c);
                assertEquals(j.setDay(31), n.setDay(31), c);
                assertSame(j, n, tol, c + " set unchecked");
                j.makeValidDate(); n.makeValidDate(); assertSame(j, n, tol, c + " makeValidDate");
                assertEquals(j.setDate(1999, 2, 29, 25.5, true), n.setDate(1999, 2, 29, 25.5, true), c);
                assertSame(j, n, tol, c + " setDate check");
                assertEquals(j.setDate(2026, 12, 6, 7.5), n.setDate(2026, 12, 6, 7.5), c);
                assertSame(j, n, tol, c + " setDate");
                assertEquals(j.setHour(13.25), n.setHour(13.25), c);
                assertSame(j, n, tol, c + " setHour");
                assertEquals(j.checkDate(2001, 2, 29), n.checkDate(2001, 2, 29), c);
                assertEquals(j.checkDate(2004, 2, 29, 23.9), n.checkDate(2004, 2, 29, 23.9), c);
                j.setGregorianChange(1752, 9, 14); n.setGregorianChange(1752, 9, 14); assertSame(j, n, tol, c + " setGregorianChange(ymd)");
                j.setGregorianChange(2361221.5); n.setGregorianChange(2361221.5); assertSame(j, n, tol, c + " setGregorianChange(jd)");
                j.setJulDay(jd); n.setJulDay(jd);
                final double dtTol = isJava(sw) ? 1e-15 : DeltaTParityTest.DT_TOL_S / 86400;
                assertEquals(j.getDeltaT(), n.getDeltaT(), dtTol, c + " deltaT");
                // SweNativeDate forgets the delta t on setHour(), SweDate keeps the old one
                n.setHour(n.getHour() + 12);
                assertEquals(new SweDate(n.getJulDay()).getDeltaT(), n.getDeltaT(), dtTol, c + " deltaT after setHour");
            }
            for (int[] d : DATES) for (double h : HOURS) {
                assertSame(new SweDate(d[0], d[1], d[2], h), new SweNativeDate(sw, d[0], d[1], d[2], h), tol, e + d[0] + "-" + d[1] + "-" + d[2]);
                assertSame(new SweDate(d[0], d[1], d[2], h), sw.getSweDate(d[0], d[1], d[2], h), tol, e + d[0] + "-" + d[1] + "-" + d[2]);
                for (boolean cal : new boolean[]{true, false}) {
                    assertSame(new SweDate(d[0], d[1], d[2], h, cal), new SweNativeDate(sw, d[0], d[1], d[2], h, cal), tol, e + d[0] + " " + cal);
                    assertSame(new SweDate(d[0], d[1], d[2], h, cal), sw.getSweDate(d[0], d[1], d[2], h, cal), tol, e + d[0] + " " + cal);
                }
            }
            // now: the same second of the clock
            final ISweDate now = sw.getSweDate();
            assertEquals(new SweDate().getJulDay(), now.getJulDay(), 2. / 86400, e + "now");
        }
    }

    /** the fraction of the second in nanoseconds (until 2026-12-07 it was taken as microseconds) */
    @Test
    void localDateTimeNanoseconds() {
        final double hour = 7 + 5 / 60. + 9.25 / 3600.;
        final java.time.LocalDateTime[] all = {
                new SweDate(2026, 12, 7, hour).getLocalDateTime(),
                SweDate.getLocalDateTime(new SweDate(2026, 12, 7, hour)),
                new SweNativeDate(getSwephExp(), 2026, 12, 7, hour).getLocalDateTime()};
        for (java.time.LocalDateTime t : all) {
            assertEquals(7, t.getHour());
            assertEquals(5, t.getMinute());
            assertEquals(9, t.getSecond());
            assertEquals(250_000_000, t.getNano(), 1_000, "nano " + t);
        }
    }

    @Test
    void enumEntityPrintsAsSweDate() {
        final Random rnd = new Random(20261206);
        for (int i = 0; i < 200_000; i++) {
            final double jd = i < JDS.length ? JDS[i] : -1e6 + rnd.nextDouble() * 4.5e6;
            assertEquals(new SweDate(jd).toStringShort(), SweEnumEntity.printJulianDay(jd), "jd " + jd);
        }
    }
}
