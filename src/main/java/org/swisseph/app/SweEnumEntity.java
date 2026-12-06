/*
 * Copyright (C) By the Author
 * Author    Yura Krymlov
 * Created   2020-12
 */
package org.swisseph.app;

import org.swisseph.api.ISweDate;
import org.swisseph.api.ISweEnum;
import org.swisseph.api.ISweEnumEntity;

import java.util.Calendar;
import java.util.GregorianCalendar;
import java.util.Objects;
import java.util.TimeZone;

import static org.swisseph.api.ISweConstants.CH_VS;
import static org.swisseph.api.ISweConstants.STR_EY;
import static org.swisseph.utils.IDegreeUtils.toDMSms;

/**
 * @author Yura Krymlov
 * @version 1.0, 2020-12
 */
public class SweEnumEntity<E extends ISweEnum> implements ISweEnumEntity<E> {
    private static final long serialVersionUID = -4015176768486717512L;

    protected final double julianDay;
    protected final double longitude;
    protected final E entityEnum;

    protected SweEnumEntity(final double longitude, final E entityEnum, final double julianDay) {
        this.entityEnum = entityEnum;
        this.julianDay = julianDay;
        this.longitude = longitude;
    }

    @Override
    public E entityEnum() {
        return entityEnum;
    }

    @Override
    public double longitude() {
        return longitude;
    }

    @Override
    public double julianDay() {
        return julianDay;
    }

    @Override
    public boolean equals(Object another) {
        if (this == another) return true;
        if (!(another instanceof SweEnumEntity)) return false;
        final SweEnumEntity<?> that = (SweEnumEntity<?>) another;
        return Double.compare(that.julianDay, julianDay) == 0 &&
                Double.compare(that.longitude, longitude) == 0 &&
                Objects.equals(entityEnum, that.entityEnum);
    }

    @Override
    public int hashCode() {
        return Objects.hash(julianDay, longitude, entityEnum);
    }

    @Override
    public String toString() {
        return toBuilder(STR_EY).toString();
    }

    protected String printCode() {
        return entityEnum.code();
    }

    protected String printLongitude() {
        return toDMSms(longitude).toString();
    }

    /**
     * The julian day as SweDate.toStringShort() prints it (Julian calendar before October 15,
     * 1582), without an engine: java.util.GregorianCalendar switches calendars on the same day.
     */
    protected String printJulianDay() {
        return printJulianDay(julianDay);
    }

    public static String printJulianDay(final double julianDay) {
        // the day from the calendar (at noon, clear of any rounding), the hour as swe_revjul() has it
        final double midnight = Math.floor(julianDay + 0.5) - 0.5;
        final GregorianCalendar cal = new GregorianCalendar(TimeZone.getTimeZone("GMT"));
        cal.setTimeInMillis(Math.round((midnight + 0.5 - ISweDate.JD0) * 86400000.));
        final int year = cal.get(Calendar.ERA) == GregorianCalendar.BC
                ? 1 - cal.get(Calendar.YEAR) : cal.get(Calendar.YEAR);
        return ISweDate.toStringShort(year, cal.get(Calendar.MONTH) + 1, cal.get(Calendar.DAY_OF_MONTH),
                (julianDay - Math.floor(julianDay + 0.5) + 0.5) * 24.0);
    }

    protected StringBuilder toBuilder(CharSequence firstElement) {
        final StringBuilder builder = new StringBuilder(64);

        if (firstElement.length() > 0) {
            builder.append(firstElement);
            builder.append(CH_VS);
        }

        return builder.append(printCode()).append(CH_VS)
                .append(printLongitude()).append(CH_VS)
                .append(printJulianDay());
    }
}
