/*
 * Copyright (C) By the Author
 * Author    Yura Krymlov
 * Created   2020-05
 */

package org.swisseph.api;


import java.io.Serializable;

import static org.swisseph.api.ISweConstants.d0;
import static swisseph.SweConst.*;

/**
 * @author Yura Krymlov
 * @version 1.0, 2020-05
 */
public interface ISweObjectsOptions extends Serializable, Cloneable {
    /**
     * Sunrise/sunset definition: the upper limb of the solar disc apparently on the horizon,
     * refraction included - the astronomical sunrise, {@code swe_rise_trans()} with no
     * {@code SE_BIT_*} flags (swetest without options). Refraction uses the location's
     * {@link ISweGeoLocation#pressure()} and {@link ISweGeoLocation#temperature()}.
     * <p>
     * This is Jagannatha Hora's {@code SunriseDefinition=2} ("upper limb appears on the
     * horizon, with refraction"), the value of the "Experimental" preset of the Ukrainian
     * build 8.11 (2026-12-12), so every sunrise-derived point (Gulika, Maandi, the Kalavela
     * upagrahas, the time lagnas) stays directly comparable with it. Changed 2026-12-13 on the
     * author's decision; before that (since 2026-08-16) the default was the centre of the disc
     * geometrically on the horizon, {@code SE_BIT_DISC_CENTER | SE_BIT_NO_REFRACTION}
     * (JHora's {@code SunriseDefinition=0}) - pass it to
     * {@code SweObjectsOptions.Builder.riseSetFlags(int)} to get it back.
     * <p>
     * Deliberately <b>not</b> {@code SE_BIT_HINDU_RISING} ({@code SE_BIT_DISC_CENTER |
     * SE_BIT_NO_REFRACTION | SE_BIT_GEOCTR_NO_ECL_LAT}): its third bit drops the observer's
     * parallax and computes the rising as if seen from the centre of the Earth. It is a
     * convention of Indian panchangas rather than a more accurate result, and it shifts sunrise
     * by ~0.6 s (measured at 81&deg;08'E for 1970: 00:32:21.2 UT geocentric against
     * 00:32:21.8 UT topocentric). Everything derived from sunrise inherits that shift magnified
     * by its own speed - 0.6 s is three arcminutes of Vighati Lagna, which crosses a whole sign
     * in two minutes.
     */
    int DEFAULT_SS_RISE_SET_FLAGS = 0;

    int DEFAULT_SS_MAIN_FLAGS =
            SEFLG_SIDEREAL |        // sidereal zodiac
                    SEFLG_SWIEPH;   // fastest method, requires data files

    /**
     * <code>SEFLG_TRUEPOS</code> does not change the house geometry itself, but
     * <code>swe_houses_ex()</code> passes the flags on to <code>swe_get_ayanamsa_ex()</code>.
     * For star-based ayanamsas (True Chitrapaksha and alike) the ayanamsa is derived from
     * the computed position of the star, so the flag decides whether that position is the
     * true (geometric) or the apparent one.
     * <p>
     * Keep it here and not in {@link #DEFAULT_SS_MAIN_FLAGS}, because the main flags are
     * also used for things that must stay apparent. The ayanamsa reported by
     * {@link ISweObjects#ayanamsa()} adds <code>SEFLG_TRUEPOS</code> itself, so the value
     * shown to the user is the one the houses and the planets were built on, and matches
     * <code>swetest ... -true</code>.
     */
    int DEFAULT_SS_HOUSE_FLAGS =
            DEFAULT_SS_MAIN_FLAGS |
                    SEFLG_TRUEPOS;  // true position of the star behind the ayanamsa

    int DEFAULT_SS_CALC_FLAGS =
            DEFAULT_SS_MAIN_FLAGS |
                    SEFLG_TRUEPOS |   // true position of the planet versus the apparent position
                    SEFLG_SPEED;      // to determine retrograde vs direct motion

    int DEFAULT_SS_TRANSIT_FLAGS =
            DEFAULT_SS_MAIN_FLAGS |
                    SEFLG_TRANSIT_LONGITUDE |   // calculate transits over a longitude in TransitCalculator
                    SEFLG_TRUEPOS;              // true position of the planet versus the apparent position


    ISweHouseSystem houseSystem();

    ISweAyanamsa ayanamsa();

    default boolean trueNode() {
        return false;
    }

    default int mainFlags() {
        return DEFAULT_SS_MAIN_FLAGS;
    }

    default int houseFlags() {
        return DEFAULT_SS_HOUSE_FLAGS;
    }

    default int calcFlags() {
        return DEFAULT_SS_CALC_FLAGS;
    }

    default int transitFlags() {
        return DEFAULT_SS_TRANSIT_FLAGS;
    }

    /**
     * This is a flag to swe_rise_trans(), by default rise/set of the upper limb
     * of the disc with refraction ({@link #DEFAULT_SS_RISE_SET_FLAGS})
     */
    default int riseSetFlags() {
        return DEFAULT_SS_RISE_SET_FLAGS;
    }

    /**
     * Which ephemeris the chart is built from - the {@code SEFLG_SWIEPH} / {@code SEFLG_MOSEPH}
     * / {@code SEFLG_JPLEPH} bits of {@link #mainFlags()}, and nothing else.
     * <p>
     * It exists because several Swiss Ephemeris entry points take the ephemeris flag on its own
     * rather than the full calculation flags - {@code swe_rise_trans()} and the four eclipse
     * functions. Those call sites used to pass a literal {@code SEFLG_SWIEPH}, so a chart
     * configured for Moshier or JPL got its planets and houses from the ephemeris it asked for
     * and its sunrise, sunset and eclipses from a different one. Everything derived from
     * sunrise - Gulika, Maandi, the Kalavela upagrahas, the time lagnas - inherited the mix.
     */
    default int epheFlags() {
        return mainFlags() & SEFLG_EPHMASK;
    }
    default double initialAyanamsa() {
        return d0;
    }

    default double initialJulianDay() {
        return d0;
    }

    ISweObjectsOptions clone() throws CloneNotSupportedException;
}