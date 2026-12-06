/*
 * Copyright (C) By the Author
 * Author    Yura Krymlov
 * Created   2026-12
 */
package org.swisseph.app;

import org.swisseph.ISwissEph;
import org.swisseph.api.ISweDate;
import swisseph.SDate;

import java.time.LocalDateTime;
import java.util.Calendar;
import java.util.Objects;
import java.util.TimeZone;

/**
 * {@link ISweDate} over an {@link ISwissEph}: the same fields and behaviour as
 * {@link swisseph.SweDate}, but every calculation (swe_julday, swe_revjul, delta t) is asked of the
 * engine it is given - with {@link org.swisseph.SwephNative} the C library, so nothing of the Java
 * port of the engine is needed. With a {@code swisseph.SwissEph} it gives the numbers of SweDate.
 * <p>
 * One difference: {@link #setHour(double)} forgets the cached delta t, as every other setter does
 * (SweDate keeps the delta t of the old hour).
 * <p>
 * Not Serializable: it holds the engine.
 *
 * @author Yura Krymlov
 * @version 1.0, 2026-12
 */
public class SweNativeDate implements ISweDate {
    protected final ISwissEph sw;

    // JD for the start of the Gregorian calendar system (October 15, 1582):
    private double jdCO = JD_GC0;

    private boolean deltatIsValid = false;
    private boolean calType;
    private int year;
    private int month;
    private int day;
    private double hour;
    private double julDay;
    private double deltaT;

    /** The current date and time (GMT). */
    public SweNativeDate(final ISwissEph sw) {
        this(sw, Calendar.getInstance(TimeZone.getTimeZone("GMT")));
    }

    protected SweNativeDate(final ISwissEph sw, final Calendar cal) {
        this.sw = engine(sw);
        setFields(cal.get(Calendar.YEAR),
                cal.get(Calendar.MONTH) + 1,
                cal.get(Calendar.DAY_OF_MONTH),
                cal.get(Calendar.HOUR_OF_DAY) +
                        cal.get(Calendar.MINUTE) / 60. +
                        cal.get(Calendar.SECOND) / 3600. +
                        cal.get(Calendar.MILLISECOND) / 3600000.,
                SE_GREG_CAL);
    }

    /** The julian day; Gregorian calendar from October 15, 1582 on, Julian before. */
    public SweNativeDate(final ISwissEph sw, final double jd) {
        this.sw = engine(sw);
        initDateFromJD(jd, jdCO <= jd ? SE_GREG_CAL : SE_JUL_CAL);
    }

    /** The julian day, the date in the calendar calType. */
    public SweNativeDate(final ISwissEph sw, final double jd, final boolean calType) {
        this.sw = engine(sw);
        initDateFromJD(jd, calType);
    }

    /** The date and hour; Julian calendar before October 15, 1582, Gregorian from then on. */
    public SweNativeDate(final ISwissEph sw, final int year, final int month, final int day, final double hour) {
        this.sw = engine(sw);
        setFields(year, month, day, hour);
    }

    /** The date and hour in the calendar calType. */
    public SweNativeDate(final ISwissEph sw, final int year, final int month, final int day, final double hour,
                         final boolean calType) {
        this.sw = engine(sw);
        setFields(year, month, day, hour, calType);
    }

    private static ISwissEph engine(final ISwissEph sw) {
        if (null == sw) throw new IllegalArgumentException("ISwissEph cannot be NULL");
        return sw;
    }

    /** The engine this date calculates with. */
    public ISwissEph swissEph() {
        return sw;
    }

    private double julday(int y, int m, int d, double h, boolean cal) {
        return ISweDate.swe_julday(sw, y, m, d, h, cal);
    }

    private SDate revjul(double jd, boolean cal) {
        return ISweDate.swe_revjul(sw, jd, cal);
    }

    private void setYmdh(final SDate dt) {
        final int[] ymd = dt.date();
        this.year = ymd[0];
        this.month = ymd[1];
        this.day = ymd[2];
        this.hour = dt.hour();
    }

    private void initDateFromJD(double jd, boolean calType) {
        this.julDay = jd;
        this.calType = calType;
        setYmdh(revjul(jd, calType));
    }

    private void setFields(int year, int month, int day, double hour) {
        // the calendar from the date of jdCO, compared with the date given
        final int[] dt = (jdCO != JD_GC0 ? revjul(jdCO, SE_GREG_CAL) : DT_GC0).date();
        boolean calType = SE_GREG_CAL;
        if (dt[0] > year || (dt[0] == year && dt[1] > month) ||
                (dt[0] == year && dt[1] == month && dt[2] > day)) {
            calType = SE_JUL_CAL;
        }
        setFields(year, month, day, hour, calType);
    }

    private void setFields(int year, int month, int day, double hour, boolean calType) {
        this.year = year;
        this.month = month;
        this.day = day;
        this.hour = hour;
        this.calType = calType;
        this.julDay = julday(year, month, day, hour, calType);
    }

    @Override
    public double getJulDay() {
        return julDay;
    }

    @Override
    public boolean getCalendarType() {
        return calType;
    }

    @Override
    public int getYear() {
        return year;
    }

    @Override
    public int getMonth() {
        return month;
    }

    @Override
    public int getDay() {
        return day;
    }

    @Override
    public double getHour() {
        return hour;
    }

    @Override
    public double getDeltaT() {
        if (deltatIsValid) return deltaT;
        deltaT = ISweDate.getDeltaT(sw, julDay);
        deltatIsValid = true;
        return deltaT;
    }

    @Override
    public void setJulDay(double newJD) {
        this.julDay = newJD;
        deltatIsValid = false;
        setYmdh(revjul(newJD, calType));
    }

    @Override
    public void setCalendarType(boolean newCalType, boolean keepDate) {
        if (this.calType != newCalType) {
            this.calType = newCalType;
            deltatIsValid = false;
            if (keepDate) {
                this.julDay = julday(year, month, day, hour, calType);
            } else {
                setYmdh(revjul(julDay, newCalType));
            }
        }
    }

    @Override
    public void updateCalendarType() {
        this.calType = (this.jdCO <= this.julDay ? SE_GREG_CAL : SE_JUL_CAL);
    }

    @Override
    public boolean setDate(int newYear, int newMonth, int newDay, double newHour) {
        return setDate(newYear, newMonth, newDay, newHour, false);
    }

    @Override
    public boolean setDate(int newYear, int newMonth, int newDay, double newHour, boolean check) {
        this.year = newYear;
        this.month = newMonth;
        this.day = newDay;
        this.hour = newHour;
        deltatIsValid = false;
        this.julDay = julday(year, month, day, hour, calType);
        if (check) {
            setYmdh(revjul(julDay, calType));
            return (year == newYear && month == newMonth && day == newDay && Math.abs(hour - newHour) < 1E-6);
        }
        return true;
    }

    @Override
    public boolean setYear(int newYear) {
        return setYear(newYear, false);
    }

    @Override
    public boolean setYear(int newYear, boolean check) {
        this.year = newYear;
        deltatIsValid = false;
        this.julDay = julday(year, month, day, hour, calType);
        if (check) {
            final int oldMonth = month, oldDay = day;
            setYmdh(revjul(julDay, calType));
            return (year == newYear && month == oldMonth && day == oldDay);
        }
        return true;
    }

    @Override
    public boolean setMonth(int newMonth) {
        return setMonth(newMonth, false);
    }

    @Override
    public boolean setMonth(int newMonth, boolean check) {
        this.month = newMonth;
        deltatIsValid = false;
        this.julDay = julday(year, month, day, hour, calType);
        if (check) {
            final int oldYear = year, oldDay = day;
            setYmdh(revjul(julDay, calType));
            return (year == oldYear && month == newMonth && day == oldDay);
        }
        return true;
    }

    @Override
    public boolean setDay(int newDay) {
        return setDay(newDay, false);
    }

    @Override
    public boolean setDay(int newDay, boolean check) {
        this.day = newDay;
        deltatIsValid = false;
        this.julDay = julday(year, month, day, hour, calType);
        if (check) {
            final int oldYear = year, oldMonth = month;
            setYmdh(revjul(julDay, calType));
            return (year == oldYear && month == oldMonth && day == newDay);
        }
        return true;
    }

    @Override
    public boolean setHour(double newHour) {
        this.hour = newHour;
        deltatIsValid = false;
        this.julDay = julday(year, month, day, hour, calType);
        return true;
    }

    @Override
    public boolean checkDate() {
        return checkDate(year, month, day, hour);
    }

    @Override
    public boolean checkDate(int year, int month, int day) {
        return checkDate(year, month, day, 0.0);
    }

    @Override
    public boolean checkDate(int year, int month, int day, double hour) {
        final int[] dt = revjul(julday(year, month, day, hour, SE_GREG_CAL), SE_GREG_CAL).date();
        return (dt[0] == year && dt[1] == month && dt[2] == day);
    }

    @Override
    public void makeValidDate() {
        setYmdh(revjul(julday(year, month, day, hour, SE_GREG_CAL), SE_GREG_CAL));
    }

    @Override
    public double getGregorianChange() {
        return jdCO;
    }

    /** As SweDate: the date becomes the one given, in the Gregorian calendar. */
    @Override
    public void setGregorianChange(int year, int month, int day) {
        this.year = year;
        this.month = month;
        this.day = day;
        deltatIsValid = false;
        this.calType = SE_GREG_CAL;
        this.jdCO = julday(year, month, day, 0., SE_GREG_CAL);
        this.julDay = julday(this.year, this.month, this.day, this.hour, this.calType);
    }

    @Override
    public void setGregorianChange(double newJDCO) {
        this.jdCO = newJDCO;
        this.calType = (julDay >= jdCO ? SE_GREG_CAL : SE_JUL_CAL);
        setYmdh(revjul(julDay, calType));
    }

    @Override
    public LocalDateTime getLocalDateTime() {
        return ISweDate.getLocalDateTime(this);
    }

    @Override
    public String toStringShort() {
        return ISweDate.toStringShort(year, month, day, hour);
    }

    /** As SweDate.toString(): date, calendar, julian day and delta t. */
    @Override
    public String toString() {
        return toStringShort() + "h " + (calType ? "(greg)" : "(jul)") + ", " +
                "JDN: " + julDay + ", " + "DeltaT: " + getDeltaT();
    }

    @Override
    public boolean equals(Object another) {
        if (this == another) return true;
        if (!(another instanceof SweNativeDate)) return false;
        return Double.compare(((SweNativeDate) another).julDay, julDay) == 0;
    }

    @Override
    public int hashCode() {
        return Objects.hash(julDay);
    }
}
