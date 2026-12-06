/*
 * Copyright (C) By the Author
 * Author    Yura Krymlov
 * Created   2026-12
 */
package org.swisseph.api;

import org.swisseph.ISwissEph;
import org.swisseph.app.SweJulianDate;
import swisseph.SDate;
import swisseph.SweConst;
import swisseph.SwissephException;

import java.time.LocalDateTime;
import java.util.Date;

/**
 * The date of {@link swisseph.SweDate} as an interface, so that code which only needs a date can
 * work with any {@link ISwissEph}, the native {@link org.swisseph.SwephNative} included, without
 * pulling in the Java port of the engine ({@code swisseph.SwissEph}, Moshier, the house and
 * eclipse code...).
 * <p>
 * Implementations: {@link swisseph.SweDate} (the Java port, unchanged; it takes delta t, the
 * tidal acceleration and the leap seconds from the first {@code SwissEph} of the JVM) and
 * {@link org.swisseph.app.SweNativeDate} (asks the {@link ISwissEph} it is given for every
 * calculation - no date arithmetic of its own).
 * <p>
 * Every public static method of {@code SweDate} is here too: the trivial ones as they are, the
 * ones that calculate (julian day, calendar, delta t, tidal acceleration, UTC and leap seconds)
 * with the engine as the first parameter:
 * <pre>
 * SweDate.getJulDay(y, m, d, h)          ISweDate.getJulDay(sw, y, m, d, h)
 * SweDate.getDayOfWeekNr(jd)             ISweDate.getDayOfWeekNr(jd)
 * SweDate.getDayOfWeekNr(y, m, d)        ISweDate.getDayOfWeekNr(sw, y, m, d)
 * SweDate.getDeltaT(tjd)                 ISweDate.getDeltaT(sw, tjd)
 * SweDate.getUTCfromJDET(tjd, greg)      ISweDate.getUTCfromJDET(sw, tjd, greg)
 * new SweDate(jd)                        new SweNativeDate(sw, jd)  or  sw.getSweDate(jd)
 * </pre>
 *
 * @author Yura Krymlov
 * @version 1.0, 2026-12
 */
public interface ISweDate {
    /** Keep the date (and change the julian day) in {@link #setCalendarType(boolean, boolean)}. */
    boolean SE_KEEP_DATE = true;
    /** Keep the julian day (and change the date) in {@link #setCalendarType(boolean, boolean)}. */
    boolean SE_KEEP_JD = false;

    boolean SE_JUL_CAL = ISweJulianDate.SE_JUL_CAL;
    boolean SE_GREG_CAL = ISweJulianDate.SE_GREG_CAL;

    /** {@link #getDayOfWeekNr()}: 0 is Sunday, 6 Saturday (not as java.util.Calendar). */
    int SUNDAY = 0;
    int MONDAY = 1;
    int TUESDAY = 2;
    int WEDNESDAY = 3;
    int THURSDAY = 4;
    int FRIDAY = 5;
    int SATURDAY = 6;

    /** 1970 January 1.0 */
    double JD0 = 2440587.5;
    /** The start of the Gregorian calendar, October 15, 1582. */
    double JD_GC0 = ISweJulianDate.JD_GC0;
    /** {@link #JD_GC0} as a date (Gregorian): 1582-10-15 0h. */
    SDate DT_GC0 = new SDate(1582, 10, 15, 0.);

    // ----------------------------------------------------------------------------------------
    // The static methods of SweDate

    /** The julian day of a Gregorian date. */
    static double getJulDay(ISwissEph sw, int year, int month, int day, double hour) {
        return swe_julday(sw, year, month, day, hour, SE_GREG_CAL);
    }

    /** The julian day of a date in the calendar calType. */
    static double getJulDay(ISwissEph sw, int year, int month, int day, double hour, boolean calType) {
        return swe_julday(sw, year, month, day, hour, calType);
    }

    /** 0 is Sunday, 6 Saturday; no discontinuity of the weekdays is taken into account. */
    static int getDayOfWeekNr(double jd) {
        return ((int) (jd - 5.5)) % 7;
    }

    /** {@link #getDayOfWeekNr(double)} of a Gregorian date. */
    static int getDayOfWeekNr(ISwissEph sw, int year, int month, int day) {
        return getDayOfWeekNr(swe_julday(sw, year, month, day, 0.0, SE_GREG_CAL));
    }

    /** {@link #getDayOfWeekNr(double)} of a date in the calendar calType. */
    static int getDayOfWeekNr(ISwissEph sw, int year, int month, int day, boolean calType) {
        return getDayOfWeekNr(swe_julday(sw, year, month, day, 0.0, calType));
    }

    /**
     * Delta t in days as SweDate.getDeltaT() takes it: {@code swe_deltat_ex(tjd, -1, NULL)} - the
     * default tidal acceleration, or the one set with swe_set_tid_acc() (not
     * {@code swe_deltat()}, which takes the one of the ephemeris file).
     */
    static double getDeltaT(ISwissEph sw, double tjd) {
        return sw.swe_deltat_ex(tjd, -1, null);
    }

    /** Same as {@link #getDeltaT(ISwissEph, double)}. */
    static double calc_deltaT(ISwissEph sw, double tjd) {
        return getDeltaT(sw, tjd);
    }

    /** A java.util.Date of the julian day (UT). */
    static Date getDate(double jd) {
        return new Date((long) ((jd - JD0) * 24L * 3600L * 1000L));
    }

    /** The tidal acceleration delta t is calculated with ({@code swe_get_tid_acc()}). */
    static double getGlobalTidalAcc(ISwissEph sw) {
        return sw.swe_get_tid_acc();
    }

    /**
     * Sets the tidal acceleration ({@code swe_set_tid_acc()}): a value in arcsec/cty^2
     * (SweConst.SE_TIDAL_*), or SE_TIDAL_AUTOMATIC. Global: affects every later delta t.
     */
    static void setGlobalTidalAcc(ISwissEph sw, double t_acc) {
        sw.swe_set_tid_acc(t_acc);
    }

    /** {@code swe_julday()} */
    static double swe_julday(ISwissEph sw, int year, int month, int day, double hour, boolean calType) {
        return sw.swe_julday(year, month, day, hour, gregflag(calType));
    }

    /** {@code swe_revjul()}: the date and the decimal hour of a julian day. */
    static SDate swe_revjul(ISwissEph sw, double jd, boolean calType) {
        final int[] ymd = new int[3];
        final double[] hour = new double[1];
        sw.swe_revjul(jd, gregflag(calType), ymd, hour);
        return new SDate(ymd[0], ymd[1], ymd[2], hour[0]);
    }

    /**
     * SweDate.getLocalTimeFromUTC(): {@code swe_utc_time_zone()} with d_timezone as it is (the C
     * sign: a positive d_timezone takes it off the time given).
     */
    static SDate getLocalTimeFromUTC(ISwissEph sw, int iyear, int imonth, int iday,
                                     int ihour, int imin, double dsec, double d_timezone) {
        final int[] ymdhm = new int[5];
        final double[] sec = new double[1];
        sw.swe_utc_time_zone(iyear, imonth, iday, ihour, imin, dsec, d_timezone, ymdhm, sec);
        return new SDate(ymdhm[0], ymdhm[1], ymdhm[2], ymdhm[3], ymdhm[4], sec[0]);
    }

    /** SweDate.getUTCFromLocalTime(): {@link #getLocalTimeFromUTC} with -d_timezone. */
    static SDate getUTCFromLocalTime(ISwissEph sw, int iyear, int imonth, int iday,
                                     int ihour, int imin, double dsec, double d_timezone) {
        return getLocalTimeFromUTC(sw, iyear, imonth, iday, ihour, imin, dsec, -d_timezone);
    }

    /** True, if the fields are a valid UTC date and time (leap seconds included). */
    static boolean isValidUTCDate(ISwissEph sw, int iyear, int imonth, int iday, int ihour, int imin,
                                  double dsec, boolean gregflag) {
        return getInvalidUTCDateError(sw, iyear, imonth, iday, ihour, imin, dsec, gregflag) == null;
    }

    /** Null for a valid UTC date and time, otherwise the error of {@code swe_utc_to_jd()}. */
    static String getInvalidUTCDateError(ISwissEph sw, int iyear, int imonth, int iday, int ihour,
                                         int imin, double dsec, boolean gregflag) {
        final StringBuilder serr = new StringBuilder();
        return sw.swe_utc_to_jd(iyear, imonth, iday, ihour, imin, dsec, gregflag(gregflag),
                new double[2], serr) == SweConst.ERR ? serr.toString() : null;
    }

    /**
     * {@code swe_utc_to_jd()}: [0] the julian day TT (ET), [1] UT1.
     *
     * @param checkValidInput true: an invalid date or time throws SwissephException; false: it is
     *                        normalised first (2017-02-30 is 2017-03-02, 25:00 is 1:00 the next day)
     */
    static double[] getJDfromUTC(ISwissEph sw, int iyear, int imonth, int iday, int ihour, int imin,
                                 double dsec, boolean gregflag, boolean checkValidInput) throws SwissephException {
        final double[] dret = new double[2];
        final StringBuilder serr = new StringBuilder();
        final int greg = gregflag(gregflag);
        if (sw.swe_utc_to_jd(iyear, imonth, iday, ihour, imin, dsec, greg, dret, serr) != SweConst.ERR) {
            return dret;
        }
        if (!checkValidInput) {
            // C has no unchecked form. SweDate's utc_to_jd(check = false) is linear in the time of
            // day: ask C for midnight of the (made valid) date and add the time as SweDate does.
            final double jd0 = sw.swe_julday(iyear, imonth, iday, 0., greg);
            final int[] ymd = new int[3];
            sw.swe_revjul(jd0, greg, ymd, new double[1]);
            serr.setLength(0);
            final double[] d0 = new double[2];
            if (sw.swe_utc_to_jd(ymd[0], ymd[1], ymd[2], 0, 0, 0., greg, d0, serr) != SweConst.ERR) {
                final double dhour = ihour + imin / 60. + dsec / 3600.;
                if (d0[1] == jd0) {
                    // before 1972, or past the table of leap seconds: the input is UT1
                    dret[1] = sw.swe_julday(iyear, imonth, iday, dhour, greg);
                    dret[0] = dret[1] + sw.swe_deltat_ex(dret[1], -1, null);
                } else {
                    // UTC: TT of midnight plus SI time; UT1 as swe_utc_to_jd() iterates it
                    final double tjd_et = d0[0] + ihour / 24. + imin / 1440. + dsec / 86400.;
                    final double d = sw.swe_deltat_ex(tjd_et, -1, null);
                    double tjd_ut1 = tjd_et - sw.swe_deltat_ex(tjd_et - d, -1, null);
                    dret[1] = tjd_et - sw.swe_deltat_ex(tjd_ut1, -1, null);
                    dret[0] = tjd_et;
                }
                return dret;
            }
        }
        throw new SwissephException(sw.swe_julday(iyear, imonth, iday, ihour + imin / 60. + dsec / 3600., greg),
                SwissephException.INVALID_DATE, serr.toString());
    }

    /** {@code swe_jdet_to_utc()}: UTC (UT1 before 1972) of a julian day TT (ET). */
    static SDate getUTCfromJDET(ISwissEph sw, double tjd_et, boolean gregflag) {
        final int[] ymdhm = new int[5];
        final double[] sec = new double[1];
        sw.swe_jdet_to_utc(tjd_et, gregflag(gregflag), ymdhm, sec);
        return new SDate(ymdhm[0], ymdhm[1], ymdhm[2], ymdhm[3], ymdhm[4], sec[0]);
    }

    /** {@code swe_jdut1_to_utc()}: UTC (UT1 before 1972) of a julian day UT1. */
    static SDate getUTCfromJDUT1(ISwissEph sw, double tjd_ut, boolean gregflag) {
        final int[] ymdhm = new int[5];
        final double[] sec = new double[1];
        sw.swe_jdut1_to_utc(tjd_ut, gregflag(gregflag), ymdhm, sec);
        return new SDate(ymdhm[0], ymdhm[1], ymdhm[2], ymdhm[3], ymdhm[4], sec[0]);
    }

    /** A LocalDateTime of the date, for DateTimeFormatters (SweDate.getLocalDateTime(SweDate)). */
    static LocalDateTime getLocalDateTime(ISweDate sd) {
        final double hour = sd.getHour();
        final double minute = ((hour % 1) * 60);
        final double second = ((minute % 1) * 60);
        final double nano = ((second % 1) * 1E6);
        return LocalDateTime.of(sd.getYear(), sd.getMonth(), sd.getDay(),
                (int) hour, (int) minute, (int) second, (int) nano);
    }

    /** SweDate.toStringShort() of the date fields: "2026-12-06 07:05:09.12". */
    static String toStringShort(int year, int month, int day, double hour) {
        String h = (hour < 10 ? "0" : "") + (int) hour + ":";
        hour = 60 * (hour - (int) hour);
        h += (hour < 10 ? "0" : "") + (int) hour + ":";
        hour = 60 * (hour - (int) hour);
        h += (hour < 10 ? "0" : "") + ((int) (hour * 100)) / 100.;
        return "" + year + "-" + (month < 10 ? "0" : "") + month + "-" + (day < 10 ? "0" : "") + day + " " + h;
    }

    /** SweConst.SE_GREG_CAL or SE_JUL_CAL of a calendar type. */
    static int gregflag(boolean calType) {
        return calType == SE_GREG_CAL ? SweConst.SE_GREG_CAL : SweConst.SE_JUL_CAL;
    }

    // ----------------------------------------------------------------------------------------
    // The instance methods of SweDate

    double getJulDay();

    /** 0 is Sunday, 6 Saturday. */
    default int getDayOfWeekNr() {
        return getDayOfWeekNr(getJulDay());
    }

    boolean getCalendarType();

    int getYear();

    int getMonth();

    int getDay();

    double getHour();

    default double getTime() {
        return getHour();
    }

    /** Delta t in days of the julian day (see {@link #getDeltaT(ISwissEph, double)}). */
    double getDeltaT();

    /** A java.util.Date of the date, plus offset milliseconds. */
    default Date getDate(long offset) {
        return new Date((long) ((getJulDay() - JD0) * 24L * 3600L * 1000L) + offset);
    }

    void setJulDay(double newJD);

    void setCalendarType(boolean newCalType, boolean keepDate);

    void updateCalendarType();

    boolean setDate(int newYear, int newMonth, int newDay, double newHour);

    boolean setDate(int newYear, int newMonth, int newDay, double newHour, boolean check);

    boolean setYear(int newYear);

    boolean setYear(int newYear, boolean check);

    boolean setMonth(int newMonth);

    boolean setMonth(int newMonth, boolean check);

    boolean setDay(int newDay);

    boolean setDay(int newDay, boolean check);

    boolean setHour(double newHour);

    boolean checkDate();

    boolean checkDate(int year, int month, int day);

    boolean checkDate(int year, int month, int day, double hour);

    void makeValidDate();

    double getGregorianChange();

    void setGregorianChange(int year, int month, int day);

    void setGregorianChange(double newJDCO);

    String toStringShort();

    LocalDateTime getLocalDateTime();

    /** The date as an {@link ISweJulianDate} (julian day, date, hour; time zone UT). */
    default ISweJulianDate toJulianDate() {
        return new SweJulianDate(this);
    }
}
