/*
   Part of swe-java-lib, the Java port of the Swiss Ephemeris: https://github.com/krymlov/swe-java-lib
   Licensed under the GNU Affero General Public License v3 (see LICENSE and NOTICE).

   Swiss Ephemeris: Copyright (C) 1997 - 2021 Astrodienst AG, Switzerland. All rights reserved.
*/
package swisseph;

import org.swisseph.ISwissEph;

import java.util.Random;

/**
* Interface for different calculation- and comparison-classes used for
* transit calculations.
*/
public abstract class TransitCalculator {
    protected static final Random RANDOM = new Random();
    
    protected final ISwissEph sw;
  
  protected TransitCalculator(ISwissEph sw) {
      if ( null == sw ) {
          throw new IllegalArgumentException("ISwissEph cannot be NULL");
      }
      
      this.sw = sw;
  }

  // This method changes the offset value for the transit
  /**
  * @return Returns true, if one position value is identical to another
  * position value. E.g., 360 degree is identical to 0 degree in
  * circular angles.
  * @see #rolloverVal
  */
  public abstract boolean getRollover();
  /**
  * @return Returns the value, which is identical to zero on the other
  * end of a linear scale.
  * @see #rolloverVal
  */
  public double getRolloverVal() {
    return rolloverVal;
  }
  /**
   * @return Returns the lowest possible offset value.
   */
  public double getMinOffset() {
    return 0.;
  }
  /**
   * @return Returns the highest possible offset value.
   */
  public double getMaxOffset() {
    return 360.;
  }
  /**
  * This sets the degree or other value for the position or speed of
  * the planet to transit. It will be used on the next call to getTransit().
  * @param value The desired offset value.
  * @see #getOffset()
  */
  public abstract void setOffset(double value);
  /**
  * This returns the degree or other value of the position or speed of
  * the planet to transit.
  * @return The currently set offset value.
  * @see #setOffset(double)
  */
  public abstract double getOffset();
  /**
  * This returns all the &quot;object identifiers&quot; used in this
  * TransitCalculator. It may be the planet number or planet numbers,
  * when calculating planets.
  * @return An array of identifiers identifying the calculated objects.
  */
  public Object[] getObjectIdentifiers() {
    return null;
  }

  /**
  * Set the factor, when to stop the calculation.
  * The getTransit*() methods will iterate calculations until the maximum
  * precision in the planetary calculation routines has been passed. With
  * this method, you specify a factor to the calculation precision used.
  * E.g., 100 means, stop the calculation, when the difference between the
  * calculated value and requested value has crossed a value of 100 times
  * less than the precision available in the calculation routines. 0.01 on
  * the other hand would stop the calculation, BEFORE the maximum available
  * precision had been reached. The default for the precision factor is 1.<p>
  * @param pfac The factor for the precision as explained above.
  * <b>Note:</b> A value greater than one will NOT really increase precision,
  * it will just <i>appear</i> to do so. It can be handy to show more equal
  * values when approaching the transit point from different sides (forward
  * or backward) or from different starting points.
  * @see #getPrecisionFactor()
  */
  public abstract void setPrecisionFactor(double pfac);
  /**
  * Returns the factor used to control stopping of the calculation
  * iterations.
  * @return The precision factor as set by the setPrecisionFactor()
  * method.
  * @see #setPrecisionFactor(double)
  */
  public abstract double getPrecisionFactor();




  //////////////////////////////////////////////////////////////////////////////


  // Rollover from 360 degrees to 0 degrees for planetary longitudinal positions
  // or similar, or continuous and unlimited values:
  protected boolean rollover = false; // We need a rollover of 360 degrees being
                                      // equal to 0 degrees for longitudinal
                                      // position transits only.
  protected final double rolloverVal = 360.; // if rollover, we roll over from 360 to 0
                                       // as default. Other values than 0.0 for the
                                       // minimum values are not supported for now.

  // These methods have to return the maxima of the first derivative of the
  // function, mathematically spoken...
  protected abstract double getMaxSpeed();
  protected abstract double getMinSpeed();

  // This method returns the precision in x-direction in an x-y-coordinate
  // system for the transit calculation routine.
  protected abstract double getDegreePrecision(double jdET);

  // This method returns the precision in y-direction in an x-y-coordinate
  // system from the x-direction precision.
  protected abstract double getTimePrecision(double degPrec);

  // This is the main routine, mathematically speaking: returning f(x):
  protected abstract double calc(double jdET);


  // This routine allows for changing jdET before starting calculations.
  double preprocessDate(double jdET, boolean back) {
    return jdET;
  }

  /**
   * Delta t for the ET&nbsp;&harr;&nbsp;UT conversions below, taken from the engine this
   * calculator was built with.
   * <p>
   * It used to be {@code SweDate.getDeltaT()} unconditionally, i.e. the pure Java value even
   * for a calculator driven by the native library. The two agree closely for modern dates but
   * not for older ones - 3.6 seconds at 1750 - and that difference showed up as an apparent
   * error of the transit search when its result was compared with
   * {@code swe_solcross_ut()}. Asking the engine keeps the conversion consistent with the
   * positions the search is actually iterating over.
   */
  protected double deltaT(double jd) {
    return sw.swe_deltat(jd);
  }
  // These routines check the result if it meets the stop condition
  protected boolean checkIdenticalResult(double offset, double val) {
    return val == offset;
  }
  protected boolean checkResult(double offset, double lastVal, double val, boolean above, boolean pxway) {
      return (// transits from higher deg. to lower deg.:
               ( above && val<=offset && !pxway) ||
               // transits from lower deg. to higher deg.:
               (!above && val>=offset &&  pxway)) ||
              (rollover && (
               // transits from above the transit degree via rollover over
               // 0 degrees to a higher degree:
               (offset<lastVal && val>.9*rolloverVal && lastVal<20. && !pxway) ||
               // transits from below the transit degree via rollover over
               // 360 degrees to a lower degree:
               (offset>lastVal && val<20. && lastVal>.9*rolloverVal &&  pxway) ||
               // transits from below the transit degree via rollover over
               // 0 degrees to a higher degree:
               (offset>val && val>.9*rolloverVal && lastVal<20. && !pxway) ||
               // transits from above the transit degree via rollover over
               // 360 degrees to a lower degree:
               (offset<val && val<20. && lastVal>.9*rolloverVal &&  pxway))
              );
  }

  // Find next reasonable point to probe.
  protected double getNextJD(double jdET, double val, double offset, double min, double max, boolean back) {
    double jdPlus  = 0;
    double jdMinus = 0;
    if (rollover) {
      // In most cases here we cannot find out for sure if the distance
      // is decreasing or increasing. We take the smaller one of these:
      jdPlus  = SMath.min(val-offset,rolloverVal-val+offset)/SMath.abs(max);
      jdMinus = SMath.min(val-offset,rolloverVal-val+offset)/SMath.abs(min);
      if (back) {
        jdET -= SMath.min(jdPlus,jdMinus);
      } else {
        jdET += SMath.min(jdPlus,jdMinus);
      }
    } else { // Latitude, distance and speed calculations...
      //jdPlus = (back?(val-offset):(offset-val))/max;
      //jdMinus = (back?(val-offset):(offset-val))/min;
      jdPlus = (offset-val)/max;
      jdMinus = (offset-val)/min;
      if (back) {
        if (jdPlus >= 0 && jdMinus >= 0) {
          throw new SwissephException(jdET, SwissephException.OUT_OF_TIME_RANGE,
              -1, "No transit in ephemeris time range."); // I mean: No transits possible...
        } else if (jdPlus >= 0) {
          jdET += jdMinus;
        } else { // if (jdMinus >= 0)
          jdET += jdPlus;
        }
      } else {
        if (jdPlus <= 0 && jdMinus <= 0) {
          throw new SwissephException(jdET, SwissephException.OUT_OF_TIME_RANGE,
              -1, "No transit in ephemeris time range."); // I mean: No transits possible...
        } else if (jdPlus <= 0) {
          jdET += jdMinus;
        } else { // if (jdMinus <= 0)
          jdET += jdPlus;
        }
      }
    }
    return jdET;
  }
  
  /**
   * Searches for the next or previous transit of a planet over a specified
   * longitude, latitude, distance or speed value with geocentric or topocentric
   * positions in a tropical or sidereal zodiac. Dates are interpreted as ET
   * (=UT&nbsp;+&nbsp;deltaT).<p>
   * See swisseph.TCPlanet or swisseph.TCPlanetPlanet below for examples on
   * how to use this method.<p>
   *
   * @param tc The TransitCalculator that should be used here.
   * @param jdET The date (and time) in ET, from where to start searching.
   * @param backwards If backward search should be performed.
   * @return return A double containing the julian day number for the next /
   * previous transit as ET.
   * @see swisseph.TCPlanet
   * @see swisseph.TCPlanetPlanet
   */
  protected static double getTransitET(TransitCalculator tc, double jdET, boolean backwards)
   throws IllegalArgumentException, SwissephException {
     return getTransitET(tc,
                         jdET,
                         backwards,
                         (backwards?-Double.MAX_VALUE:Double.MAX_VALUE));
   }
   /**
   * Searches for the next or previous transit of a planet over a specified
   * longitude, latitude, distance or speed value with geocentric or topocentric
   * positions in a tropical or sidereal zodiac. Dates are interpreted as ET
   * (=UT&nbsp;+&nbsp;deltaT).<p>
   * See swisseph.TCPlanet or swisseph.TCPlanetPlanet below for examples on
   * how to use this method.<p>
   *
   * @param tc The TransitCalculator that should be used here.
   * @param jdET The date (and time) in ET, from where to start searching.
   * @param backwards If backward search should be performed.
   * @param jdLimit This is the date, when the search for transits should be
   * stopped, even if no transit point had been found up to then.
   * @return return A double containing the julian day number for the next /
   * previous transit as ET.
   * @see swisseph.TCPlanet
   * @see swisseph.TCPlanetPlanet
   */
   protected static double getTransitET(TransitCalculator tc, double jdET, boolean backwards, double jdLimit)
   throws IllegalArgumentException, SwissephException {
     boolean calcUT = (tc instanceof TCHouses);
     return Extensions.getTransit(tc, jdET - (calcUT ? tc.deltaT(jdET) : 0), 
         backwards, jdLimit) + (calcUT ? tc.deltaT(jdET) : 0);
   }
   /**
   * Searches for the next or previous transit of a planet over a specified
   * longitude, latitude, distance or speed value with geocentric or topocentric
   * positions in a tropical or sidereal zodiac. Dates are interpreted as UT
   * (=ET&nbsp;-&nbsp;deltaT).<p>
   * See swisseph.TCPlanet or swisseph.TCPlanetPlanet below for examples on
   * how to use this method.<p>
   *
   * @param tc The TransitCalculator that should be used here.
   * @param jdUT The date (and time) in UT, from where to start searching.
   * @param backwards If backward search should be performed.
   * @return return A double containing the julian day number for the next /
   * previous transit as UT.
   * @see swisseph.TCPlanet
   * @see swisseph.TCPlanetPlanet
   */
   /**
    * The first instant at or after {@code jdUT} at which the value this calculator measures is
    * clear of its own offset by more than {@code tolerance} - i.e. unambiguously <b>past</b> the
    * transit rather than sitting on it.
    * <p>
    * A crossing is found to within an ULP of a julian day, which is as close as a double can
    * name it, and the value recomputed there lands a few 1e-9 of a degree either side of the
    * target. Which side is chance; what it <i>means</i> is not. For a graha moving forwards, a
    * longitude a hair below the boundary means "has not arrived"; for one moving backwards the
    * same number means "has just arrived, at the top of the segment below". A consumer given
    * only that longitude cannot tell the two apart - the direction of travel is the missing
    * fact, and stepping forward in time is the one operation that carries it, because later in
    * time is further along the way the graha is actually going, whichever way that is.
    * <p>
    * So this does not decide anything about the boundary. It hands back a moment at which the
    * question no longer arises.
    *
    * @param tolerance how far the value must be clear of the offset, in the calculator's own
    *                  unit - degrees for a longitude transit
    * @return the settled instant, or {@code jdUT} unchanged if the value will not leave the
    *         offset within a day, which is what a graha turning retrograde on the boundary does
    */
   public static double settleTransitUT(
           TransitCalculator tc,
           double jdUT,
           double tolerance) {
     final double offset = tc.getOffset();

     // 1e-7 of a day is about 8.6 ms - enough for the Moon at the first try, and doubling
     // reaches a slow graha in a handful of steps rather than guessing a constant per graha
     for (double step = 1e-7; step <= 1.; step += step) {
       final double jd = jdUT + step;
       if (tc.distanceFrom(offset, valueAtUT(tc, jd)) > tolerance) return jd;
     }

     return jdUT;
   }

   /**
    * The value this calculator measures, at an instant given as UT.
    * <p>
    * The transit machinery works in ET; this is the one conversion a caller outside this package
    * would otherwise have to repeat, and repeating it is how the search came to disagree with
    * {@code swe_solcross_ut()} once before.
    */
   public static double valueAtUT(TransitCalculator tc, double jdUT) {
     final boolean calcUT = (tc instanceof TCHouses);
     return tc.calc(jdUT + (calcUT ? 0 : tc.deltaT(jdUT)));
   }

   /**
    * How far a value stands from an offset, the shorter way round when this calculator rolls
    * over at 360 degrees.
    */
   protected double distanceFrom(final double offset, final double value) {
     final double distance = Math.abs(value - offset);
     return rollover ? Math.min(distance, rolloverVal - distance) : distance;
   }

   public static double getTransitUT(
           TransitCalculator tc,
           double jdUT,
           boolean backwards)
          throws IllegalArgumentException, SwissephException {
     boolean calcUT = (tc instanceof TCHouses);
     double jdET = Extensions.getTransit(
                           tc,
                           jdUT + (calcUT ? 0 : tc.deltaT(jdUT)),
                           backwards,
                           (backwards?-Double.MAX_VALUE:Double.MAX_VALUE));
     return jdET - (calcUT ? 0 : tc.deltaT(jdET));
   }
   /**
   * Searches for the next or previous transit of a planet over a specified
   * longitude, latitude, distance or speed value with geocentric or topocentric
   * positions in a tropical or sidereal zodiac. Dates are interpreted as UT
   * (=ET&nbsp;-&nbsp;deltaT).<p>
   * See swisseph.TCPlanet or swisseph.TCPlanetPlanet below for examples on
   * how to use this method.<p>
   *
   * @param tc The TransitCalculator that should be used here.
   * @param jdUT The date (and time) in UT, from where to start searching.
   * @param backwards If backward search should be performed.
   * @param jdLimit This is the date, when the search for transits should be
   * stopped, even if no transit point had been found up to then. It is
   * interpreted as UT time as well.
   * @return return A double containing the julian day number for the next /
   * previous transit as UT.
   * @see swisseph.TCPlanet
   * @see swisseph.TCPlanetPlanet
   */
   protected static double getTransitUT(
           TransitCalculator tc,
           double jdUT,
           boolean backwards,
           double jdLimit)
          throws IllegalArgumentException, SwissephException {
     double jdET = Extensions.getTransit(
                           tc,
                           jdUT + tc.deltaT(jdUT),
                           backwards,
                           jdLimit + tc.deltaT(jdLimit));
     return jdET - tc.deltaT(jdET);
   }
}
