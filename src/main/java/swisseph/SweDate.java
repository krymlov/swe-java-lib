/*
   This is a port of the Swiss Ephemeris Free Edition, Version 2.00.00
   of Astrodienst AG, Switzerland from the original C Code to Java. For
   copyright see the original copyright notices below and additional
   copyright notes in the file named LICENSE, or - if this file is not
   available - the copyright notes at http://www.astro.ch/swisseph/ and
   following.

   For any questions or comments regarding this port to Java, you should
   ONLY contact me and not Astrodienst, as the Astrodienst AG is not involved
   in this port in any way.

   Thomas Mack, mack@ifis.cs.tu-bs.de, 23rd of April 2001

*/
/*
   Updated to Swiss Ephemeris 2.10.04 and maintained in https://github.com/krymlov/swe-java-lib
   since 2021; licensed under the GNU AGPL v3 like the Swiss Ephemeris (see LICENSE and NOTICE).
*/
/* Copyright (C) 1997 - 2021 Astrodienst AG, Switzerland.  All rights reserved.

  License conditions
  ------------------

  This file is part of Swiss Ephemeris.

  Swiss Ephemeris is distributed with NO WARRANTY OF ANY KIND.  No author
  or distributor accepts any responsibility for the consequences of using it,
  or for whether it serves any particular purpose or works at all, unless he
  or she says so in writing.  

  Swiss Ephemeris is made available by its authors under a dual licensing
  system. The software developer, who uses any part of Swiss Ephemeris
  in his or her software, must choose between one of the two license models,
  which are
  a) GNU Affero General Public License (AGPL)
  b) Swiss Ephemeris Professional License

  The choice must be made before the software developer distributes software
  containing parts of Swiss Ephemeris to others, and before any public
  service using the developed software is activated.

  If the developer choses the AGPL software license, he or she must fulfill
  the conditions of that license, which includes the obligation to place his
  or her whole software project under the AGPL or a compatible license.
  See https://www.gnu.org/licenses/agpl-3.0.html

  If the developer choses the Swiss Ephemeris Professional license,
  he must follow the instructions as found in http://www.astro.com/swisseph/ 
  and purchase the Swiss Ephemeris Professional Edition from Astrodienst
  and sign the corresponding license contract.

  The License grants you the right to use, copy, modify and redistribute
  Swiss Ephemeris, but only under certain conditions described in the License.
  Among other things, the License requires that the copyright notices and
  this notice be preserved on all copies.

  Authors of the Swiss Ephemeris: Dieter Koch and Alois Treindl

  The authors of Swiss Ephemeris have no control or influence over any of
  the derived works, i.e. over software or services created by other
  programmers which use Swiss Ephemeris functions.

  The names of the authors or of the copyright holder (Astrodienst) must not
  be used for promoting any software, product or service which uses or contains
  the Swiss Ephemeris. This copyright notice is the ONLY place where the
  names of the authors can legally appear, except in cases where they have
  given special permission in writing.
*/
package swisseph;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.Calendar;
import java.util.Date;
import java.util.Objects;
import java.util.TimeZone;

import static swisseph.SweConst.SE_TIDAL_DEFAULT;

/**
* This class is a date class specialized for the use with the swisseph
* package. You will like to use it, if you need a Julian Day number or
* the deltaT for a date or a Julian Day or if like to convert from Gregorian
* to Julian calendar system or vice versa.<P>
* This is a port of the SwissEphemeris package to Java. See
* <A HREF="http://www.astro.ch">Astrodienst Z&uuml;rich</A>
* for more infos and the original authors.
* <P><I><B>You will find the complete documentation for the original
* SwissEphemeris package at <A HREF="http://www.astro.ch/swisseph/sweph_g.htm">
* http://www.astro.ch/swisseph/sweph_g.htm</A>. By far most of the information
* there is directly valid for this port to Java as well.</B></I>
* @author Thomas Mack / mack@ifis.cs.tu-bs.de
* @version 1.0.0c
*/
public class SweDate implements Serializable, org.swisseph.api.ISweDate {
  private static final long serialVersionUID = 2615570409330395346L;

  private static volatile transient SwissEph SW = null; // NO default

  public static final boolean SE_KEEP_DATE = true;
  public static final boolean SE_KEEP_JD = false;
  
  public static final boolean SE_JUL_CAL = false;
  public static final boolean SE_GREG_CAL = true;
  
  /**
   * Constant for weekdays. SUNDAY is equal to 0.
   */
  public static final int SUNDAY = 0;
  
  /**
   * Constant for weekdays. MONDAY is equal to 1.
   */
  public static final int MONDAY = 1;
  
  /**
   * Constant for weekdays. TUESDAY is equal to 2.
   */
  public static final int TUESDAY = 2;
  
  /**
   * Constant for weekdays. WEDNESDAY is equal to 3.
   */
  public static final int WEDNESDAY = 3;
  
  /**
   * Constant for weekdays. THURSDAY is equal to 4.
   */
  public static final int THURSDAY = 4;
  
  /**
   * Constant for weekdays. FRIDAY is equal to 5.
   */
  public static final int FRIDAY = 5;
  
  /**
   * Constant for weekdays. SATURDAY is equal to 6.
   */
  public static final int SATURDAY = 6;

  /**
   * The Julian day number of 1970 January 1.0.
   * Useful for conversions from or to a Date object.
   */
  public static final double JD0 = 2440587.5; /* 1970 January 1.0 */
  
  /**
   * The Julian day number for the start of the Gregorian calendar system (October 15, 1582)
   */
  public static final double JD_GC0 = 2299160.5;

  public static final IDate DT_GC0 = swe_revjul(JD_GC0, SE_GREG_CAL);

    // private static ThreadLocal<Integer> double = new ThreadLocal<Integer>() {
        // @Override protected Integer initialValue() { return SweConst.SE_TIDAL_DEFAULT; }
    // };

  private static double  TID_ACC = SE_TIDAL_DEFAULT;
  private static boolean IS_TID_ACC_MANUAL = false;
  
  private static boolean init_leapseconds_done=true;
  
  // JD for the start of the Gregorian calendar system (October 15, 1582):
  private double jdCO = JD_GC0;
  
  private boolean deltatIsValid=false;
  private boolean calType;
  private int year;
  private int month;
  private int day;
  private double hour;
  private double julDay;
  private double deltaT;

  //////////////////////////////////////////////////////////////////////////////
  // Constructors //////////////////////////////////////////////////////////////

  // The following constructors keep julian day in favor of date:
  /**
  * This constructs a new SweDate with a default of the current date
  * and current time at GMT.
  */
  public SweDate() {
    this(Calendar.getInstance(TimeZone.getTimeZone("GMT")));
  }

  protected SweDate(Calendar cal) {
    setFields(cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH),
            cal.get(Calendar.HOUR_OF_DAY) +
                    cal.get(Calendar.MINUTE)/60. +
                    cal.get(Calendar.SECOND)/3600. +
                    cal.get(Calendar.MILLISECOND)/3600000.,
            SE_GREG_CAL);
  }

  /**
  * This constructs a new SweDate with the given Julian Day number.
  * The calendar system will be Gregorian after October 15, 1582 or
  * Julian before that date.
  * @param jd Julian Day number
  */
  public SweDate(double jd) {
    initDateFromJD(jd, jdCO<=jd?SE_GREG_CAL:SE_JUL_CAL);
  }
  /**
  * This constructs a new SweDate with the given Julian Day number.
  * The dates will be calculated according to the given calendar system
  * (Gregorian or Julian calendar).
  * @param jd Julian Day number
  * @param calType calendar type (Gregorian or Julian calendar system)
  * @see #SE_GREG_CAL
  * @see #SE_JUL_CAL
  */
  public SweDate(double jd, boolean calType) {
    initDateFromJD(jd, calType);
  }

  /**
  * This constructs a new SweDate with the given date and time. The calendar
  * type is automatically adjusted to Julian calendar system before October 15,
  * 1582, and to Gregorian calendar system after and including that date. The
  * dates from October 5 to October 14, 1582 had been skipped during the
  * conversion to the Gregorian calendar, so we just convert any such date to
  * Julian calendar system even though no such date did exist.
  * @param year The year of the date
  * @param month The month of the date
  * @param day The day-number in a month of that date
  * @param hour The hour of the day
  */
  public SweDate(int year, int month, int day, double hour) {
    setFields(year, month, day, hour);
  }
  /**
  * This constructs a new SweDate with the given date and time. The
  * date numbers will be interpreted according to the given calendar
  * system (Gregorian or Julian calendar).
  * @param year The year of the date
  * @param month The month of the date
  * @param day The day-number of the date
  * @param hour The hour of the day
  * @param calType calendar type (Gregorian or Julian calendar system)
  * @see #SE_GREG_CAL
  * @see #SE_JUL_CAL
  */
  public SweDate(int year, int month, int day, double hour, boolean calType) {
     setFields(year, month, day, hour, calType);
   }
  // End of constructors
  //////////////////////////////////////////////////////////////////////////////


  //////////////////////////////////////////////////////////////////////////////
  //////////////////////////////////////////////////////////////////////////////
  //////////////////////////////////////////////////////////////////////////////
  // Public methods: ///////////////////////////////////////////////////////////


  //////////////////////////////////////////////////////////////////////////////
  // Access to private variables ///////////////////////////////////////////////
  // Read access: //
  /**
  * Queries the Julian Day number of this object.
  * @return Julian Day number
  */
  public double getJulDay() {
    return this.julDay;
  }
  /**
  * Queries the Julian Day number of the given date in Gregorian calendar
  * system - this is a static method.
  * @param year The year of the date
  * @param month The month of the date
  * @param day The day-number of the date
  * @param hour The hour of the day
  * @return Julian Day number
  */
  public static double getJulDay(int year, int month, int day, double hour) {
    return swe_julday(year, month, day, hour, SE_GREG_CAL);
  }
  /**
  * Queries the Julian Day number of the given date that is interpreted as
  * a date in the given calendar system - this is a static method.
  * @param year The year of the date
  * @param month The month of the date
  * @param day The day-number of the date
  * @param hour The hour of the day
  * @param calType calendar type (Gregorian or Julian calendar system)
  * @return Julian Day number
  * @see #SE_GREG_CAL
  * @see #SE_JUL_CAL
  */
  public static double getJulDay(int year, int month, int day, double hour,
                                 boolean calType) {
    return swe_julday(year, month, day, hour, calType);
  }

  // 0=Sunday, 1=Monday etc.
  /**
  * Queries the day of the week, i.e. Sunday to Saturday as represented by
  * an integer. Sunday is represented by 0, Saturday by 6. Any discontinuity
  * in the sequence of weekdays is <b>not</b> taken into account!
  * <B>Attention: the numbers are different from the numbers returned by the
  * java.awt.Calendar class!</B>
  * @return Number of the day of week
  * @see #SUNDAY
  * @see #MONDAY
  * @see #TUESDAY
  * @see #WEDNESDAY
  * @see #THURSDAY
  * @see #FRIDAY
  * @see #SATURDAY
  */
  public int getDayOfWeekNr() {
    return ((int)(this.julDay-5.5))%7;
  }
  /**
  * Queries the day of the week of the given Julian Day number (interpreted
  * in the gregorian calendar system!). Sunday is represented by 0, Saturday
  * by 6. Any discontinuity in the sequence of weekdays is <b>not</b> taken
  * into account! <B>Attention: the numbers are different from the numbers
  * returned by the java.awt.Calendar class!</B>
  * @param jd The Julian Day number of the date
  * @return Number of the day of week
  * @see #SUNDAY
  * @see #MONDAY
  * @see #TUESDAY
  * @see #WEDNESDAY
  * @see #THURSDAY
  * @see #FRIDAY
  * @see #SATURDAY
  */
  public static int getDayOfWeekNr(double jd) {
    return ((int)(jd-5.5))%7;
  }
  /**
  * Queries the day of the week of the given date that is interpreted as
  * being a date in the Gregorian or Julian calendar system depending on
  * the date, the switch from Julian to Gregorian calendar system occured.
  * Sunday is represented by 0, Saturday by 6. Any discontinuity in the
  * sequence of weekdays is <b>not</b> taken into account! <B>Attention:
  * the numbers are different from the numbers returned by the
  * java.awt.Calendar class!</B>
  * @return Number of the day of week
  * @param year The year of the date
  * @param month The month of the date
  * @param day The day-number of the date
  * @see #SUNDAY
  * @see #MONDAY
  * @see #TUESDAY
  * @see #WEDNESDAY
  * @see #THURSDAY
  * @see #FRIDAY
  * @see #SATURDAY
  */
  public static int getDayOfWeekNr(int year, int month, int day) {
    int sdow = ((int)(swe_julday(year, month, day, 0.0, SE_GREG_CAL)-5.5))%7;
    return sdow;
  }

  /**
  * Queries the day of the week of the given date that is interpreted as
  * being a date in the given calendar system. Sunday is represented by 0,
  * Saturday by 6. Any discontinuity in the sequence of weekdays is
  * <b>not</b> taken into account! <B>Attention: the numbers are different
  * from the numbers returned by the java.awt.Calendar class!</B>
  * @return Number of the day of week
  * @param year The year of the date
  * @param month The month of the date
  * @param day The day-number of the date
  * @param calType calendar type (Gregorian or Julian calendar system)
  * @see #SE_GREG_CAL
  * @see #SE_JUL_CAL
  * @see #SUNDAY
  * @see #MONDAY
  * @see #TUESDAY
  * @see #WEDNESDAY
  * @see #THURSDAY
  * @see #FRIDAY
  * @see #SATURDAY
  */
  public static int getDayOfWeekNr(int year, int month, int day,
                                   boolean calType) {
    int sdow = ((int)(swe_julday(year, month, day, 0.0, calType)-5.5))%7;
    return sdow;
  }

  /**
  * Queries the type of calendar in effect - Gregorian or Julian calendar.
  * This will effect what date you will get back for a given Julian Day.
  * @return Calendar type
  * @see #SE_GREG_CAL
  * @see #SE_JUL_CAL
  */
  public boolean getCalendarType() {
    return this.calType;
  }

  /**
  * Queries the year of this SweDate object.
  * @return year
  */
  public int getYear() {
    return this.year;
  }
//  int getYear(double jd /*, boolean calType ?*/) { swe_revjul(jd,calType); }

  /**
  * Queries the month of this SweDate object.
  * @return month <B>Attention:</B> The month ranges from 1 to 12, this is
  * different to the java.util.Calendar class!
  */
  public int getMonth() {
    return this.month;
  }

  /**
  * Queries the day of this SweDate object.
  * @return day number
  */
  public int getDay() {
    return this.day;
  }

  /**
  * Queries the hour of the day of this SweDate object.
  * @return hour
  */
  public double getHour() {
    return this.hour;
  }
  
  public double getTime() {
    return hour;
  }

  /**
  * Queries the delta T value for the date of this object.
  * @return delta T
  */
  public double getDeltaT() {
    if (deltatIsValid) { return this.deltaT; }
    this.deltaT=calc_deltaT(this.getJulDay());
    deltatIsValid=true;
    return this.deltaT;
  }

  /**
  * Queries the delta T value for the given Julian Day number - this is a static method.
  * Delta T is calculated with a tidal acceleration of SE_TIDAL_DEFAULT, or the one set with
  * swe_set_tid_acc(): <code>swe_deltat_ex(tjd, -1, NULL)</code> of swephlib.c, as swedate.c
  * and the sidereal time take it.
  * @param tjd Julian Day number
  * @return delta T
  * @see swisseph.SweConst#SE_TIDAL_DEFAULT
  */
  public static double getDeltaT(double tjd) {
    return calc_deltaT(tjd);
  }

  /**
  * Delta t as fixed by swe_set_delta_t_userdef(), in days, or SE_DELTAT_AUTOMATIC when the
  * model is in charge. Thread local for the same reason the rest of the state is: two
  * threads may be computing charts with different settings.
  */
  private static final ThreadLocal<Double> USER_DELTA_T =
      ThreadLocal.withInitial(() -> SweConst.SE_DELTAT_AUTOMATIC);

  /** @see #USER_DELTA_T */
  static void setUserDeltaT(double dt) {
    USER_DELTA_T.set(dt);
  }

  /** @see #USER_DELTA_T */
  static double getUserDeltaT() {
    return USER_DELTA_T.get();
  }

  /**
  * This will return a java.util.Date object with the date of this
  * SweDate object. This is needed often in internationalisation of date
  * and time formats. You can add an offset in milliseconds to account for
  * timezones or daylight savings time, as SweDate is meant to be in UT
  * time always.
  * @param offset An offset in milliseconds to be added to the current
  * date and time.
  * @return a Date object initialised by this object
  */
  public Date getDate(long offset) {
    long millis=(long)((getJulDay()-JD0)*24L*3600L*1000L)+offset;
    return new Date(millis);
  }

  /**
  * This will return a java.util.Date object from a julian day number.
  * @param jd The julian day number for which to create a Date object.
  * @return the Date object for the JD
  */
  public static Date getDate(double jd) {
    long millis=(long)((jd-JD0)*24L*3600L*1000L);
    return new Date(millis);
  }
  // End of read access //


  // Write access: //
  /**
  * Sets the new Julian Day for this object. This operation does NOT
  * change the calendar type (Gregorian or Julian calendar). Use methods
  * setCalendarType() or updateCalendarType() for this.
  * @param newJD Julian Day number
  */
  public void setJulDay(double newJD) {
    this.julDay=newJD;
    deltatIsValid=false;
    IDate dt=swe_revjul(newJD,this.calType);
    this.year=dt.year;
    this.month=dt.month;
    this.day=dt.day;
    this.hour=dt.hour;
  }

  /**
  * Sets the calendar type for this object.
  * @param newCalType Calendar type (Greogorian or Julian calendar)
  * @param keepDate Determines, if the date or the julian day should
  * be fix in this operation.
  * @see #SE_GREG_CAL
  * @see #SE_JUL_CAL
  * @see #SE_KEEP_DATE
  * @see #SE_KEEP_JD
  */
  public void setCalendarType(boolean newCalType, boolean keepDate) {
    if (this.calType != newCalType) {
      this.calType=newCalType;
      deltatIsValid=false;
      if (keepDate) {
        this.julDay=swe_julday(this.year, this.month, this.day,
                           this.hour, this.calType);
      } else {
        IDate dt=swe_revjul(this.julDay,newCalType);
        this.year=dt.year;
        this.month=dt.month;
        this.day=dt.day;
        this.hour=dt.hour;
      }
    }
  }

  /**
  * Update the calendar type according to the Gregorian calendar start
  * date and the date of this object.
  */
  public void updateCalendarType() {
    this.calType=(this.jdCO<=this.julDay?SE_GREG_CAL:SE_JUL_CAL);;
  }


  // Date:
  /**
  * Sets a new date for this object.
  * @param newYear the year-part of the new date
  * @param newMonth the month-part of the new date [1-12]
  * @param newDay the day-part of the new date [1-31]
  * @param newHour the hour of the new date
  * @return true
  */
  public boolean setDate(int newYear, int newMonth, int newDay,
                         double newHour) {
    this.year=newYear;
    this.month=newMonth;
    this.day=newDay;
    this.hour=newHour;
    deltatIsValid=false;
    this.julDay=swe_julday(this.year, this.month, this.day,
                       this.hour, this.calType);  // -> erzeugt JD
    return true;
  }

  /**
  * Sets a new date for this object. The input can be checked, if it is a
  * valid date and can be modified, if not. See parameter "check".
  * @param newYear the year-part of the new date
  * @param newMonth the month-part of the new date [1-12]
  * @param newDay the day-part of the new date [1-31]
  * @param newHour the hour of the new date
  * @param check if true it returns if the date is valid and converts the
  * the date into a valid date
  * @return true, if check==false, or if the date is valid. False otherwise
  */
  public boolean setDate(int newYear, int newMonth, int newDay, double newHour,
                         boolean check) {
    this.year=newYear;
    this.month=newMonth;
    this.day=newDay;
    this.hour=newHour;
    deltatIsValid=false;
    this.julDay=swe_julday(this.year, this.month, this.day,
                       this.hour, this.calType);
    if (check) {
      double oldMonth=newMonth;
      double oldDay=newDay;
      double oldHour=newHour;
      IDate dt=swe_revjul(this.julDay,this.calType);  // -> erzeugt neues Datum
      this.year=dt.year;
      this.month=dt.month;
      this.day=dt.day;
      this.hour=dt.hour;
      return (this.year==newYear &&
          this.month==oldMonth &&
          this.day==oldDay &&
          Math.abs(this.hour-oldHour)<1E-6);
    }
    return true;
  }


  // Year:
  /**
  * Sets the year-part of the date.
  * @param newYear The new year
  * @return true
  */
  public boolean setYear(int newYear) {
    this.year=newYear;
    deltatIsValid=false;
    this.julDay=swe_julday(this.year, this.month, this.day,
                       this.hour, this.calType);  // -> erzeugt JD
    return true;
  }

  /**
  * Sets the year-part of the date. The input can be checked, if the result
  * is a valid date and can be modified, if not. E.g., the date was 29th of
  * february 2004, and the year gets set to 2001. 2001 does not have a
  * 29th of february, so if parameter check is set to true, it will
  * return false and modify the date to 1st of march 2001.
  * @param newYear The new year
  * @param check check, if the resulting new date is a valid date and
  * adjust the values for day, month or year if necessary
  * @return true if check==false, or if the date is valid. False otherwise
  */
  public boolean setYear(int newYear, boolean check) {
    this.year=newYear;
    deltatIsValid=false;
    this.julDay=swe_julday(this.year, this.month, this.day,
                       this.hour, this.calType);  // -> erzeugt JD
    if (check) {
      double oldMonth=this.month;
      double oldDay=this.day;
      IDate dt=swe_revjul(this.julDay,this.calType);  // -> erzeugt neues Datum
      this.year=dt.year;
      this.month=dt.month;
      this.day=dt.day;
      this.hour=dt.hour;
      return (this.year==newYear && this.month==oldMonth && this.day==oldDay);
    }
    return true;
  }


  /**
  * Sets the month-part of the date.
  * @param newMonth The new month
  * @return true
  */
  public boolean setMonth(int newMonth) {
    this.month=newMonth;
    deltatIsValid=false;
    this.julDay=swe_julday(this.year, this.month, this.day,
                       this.hour, this.calType);  // -> erzeugt JD
    return true;
  }

  /**
  * Sets the year-part of the date. The input can be checked, if the result
  * is a valid date and can be modified, if not.
  * @param newMonth The new year
  * @param check check, if the resulting new date is a valid date and
  * adjust the values for day, month or year if necessary
  * @return true, if check==true, otherwise return true only, if the date is
  * valid
  * @see SweDate#setYear(int, boolean)
  */
  public boolean setMonth(int newMonth, boolean check) {
    this.month=newMonth;
    deltatIsValid=false;
    this.julDay=swe_julday(this.year, this.month, this.day,
                       this.hour, this.calType);  // -> erzeugt JD
    if (check) {
      double oldYear=this.year;
      double oldDay=this.day;
      IDate dt=swe_revjul(this.julDay,this.calType);  // -> erzeugt neues Datum
      this.year=dt.year;
      this.month=dt.month;
      this.day=dt.day;
      this.hour=dt.hour;
      return (this.year==oldYear && this.month==newMonth && this.day==oldDay);
    }
    return true;
  }


  // Tag:
  /**
  * Sets the day-part of the date.
  * @param newDay The new day
  * @return true
  */
  public boolean setDay(int newDay) {
    this.day=newDay;
    deltatIsValid=false;
    this.julDay=swe_julday(this.year, this.month, this.day,
                       this.hour, this.calType);
    return true;
  }

  /**
  * Sets the day-part of the date. The input can be checked, if the result
  * is a valid date and can be modified, if not.
  * @param newDay The new day
  * @param check check, if the resulting new date is a valid date and
  * adjust the values for day, month or year if necessary
  * @return true, if check==true, otherwise return true only, if the date is
  * valid
  * @see SweDate#setYear(int, boolean)
  */
  public boolean setDay(int newDay, boolean check) {
    this.day=newDay;
    deltatIsValid=false;
    this.julDay=swe_julday(this.year, this.month, this.day,
                       this.hour, this.calType);  // -> erzeugt JD
    if (check) {
      double oldYear=this.year;
      double oldMonth=this.month;
      IDate dt=swe_revjul(this.julDay,this.calType);  // -> erzeugt neues Datum
      this.year=dt.year;
      this.month=dt.month;
      this.day=dt.day;
      this.hour=dt.hour;
      return (this.year==oldYear && this.month==oldMonth && this.day==newDay);
    }
    return true;
  }


  // Time:
  /**
  * Sets a new hour.
  * @param newHour The new hour
  * @return true
  */
  public boolean setHour(double newHour) {
    this.hour=newHour;
    this.julDay=swe_julday(this.year, this.month, this.day,
                       this.hour, this.calType);
    return true;
  }


  // Datum ueberpruefen:
  /**
  * Checks the date to see, if it is a valid date.
  * @return true, if the date is valid, false, if not
  */
  public boolean checkDate() {
    boolean cd = checkDate(this.year, this.month, this.day, this.hour);
    return cd;
  }

  /**
  * Checks the given date to see, if it is a valid date.
  * @param year the year, for which is to be checked
  * @param month the month, for which is to be checked
  * @param day the day, for which is to be checked
  * @return true, if the date is valid, false, if not
  */
  public boolean checkDate(int year, int month, int day) {
    boolean cd = checkDate(year, month, day, 0.0);
    return cd;
  }

  /**
  * Checks the given date to see, if it is a valid date.
  * @param year the year, for which is to be checked
  * @param month the month, for which is to be checked
  * @param day the day, for which is to be checked
  * @param hour the hour, for which is to be checked
  * @return true, if the date is valid, false, if not
  */
  public boolean checkDate(int year, int month, int day, double hour) {
    double jd=swe_julday(year,month,day,hour,SE_GREG_CAL);
    IDate dt=swe_revjul(jd,SE_GREG_CAL);
    return (dt.year==year && dt.month==month && dt.day==day);
  }

  /**
  * Makes the date to be a valid date.
  */
  public void makeValidDate() {
    double jd=swe_julday(this.year,this.month,this.day,this.hour,SE_GREG_CAL);
    IDate dt=swe_revjul(jd,SE_GREG_CAL);
    this.year=dt.year;
    this.month=dt.month;
    this.day=dt.day;
    this.hour=dt.hour;
  }

  /**
  * Returns the julian day number on which the Gregorian calendar system
  * comes to be in effect.
  * @return Julian day number of the date, the Gregorian calendar started
  */
  public double getGregorianChange() {
    return this.jdCO;
  }

  /**
  * Changes the date of the start of the Gregorian calendar system.
  * This method will keep the date and change the julian day number
  * of the date of this SweDate object if required.
  * @param year The year (in Gregorian system) for the new start date
  * @param month The month (in Gregorian system) for the new start date.
  * Adversely to java.util.Calendar, the month is to be given in the
  * range of 1 for January to 12 for December!
  * @param day The day of the month (in Gregorian system, from 1 to 31)
  * for the new start date
  */
  public void setGregorianChange(int year, int month, int day) {
    this.year = year;
    this.month = month;
    this.day = day;
    deltatIsValid = false;
    this.calType = SE_GREG_CAL;
    if (this.year < year ||
        (this.year == year && this.month < month) ||
        (this.year == year && this.month == month && this.day < day)) {
      this.calType = SE_JUL_CAL;
    }
    this.jdCO = swe_julday(year, month, day, 0., SE_GREG_CAL);
    this.julDay = swe_julday(this.year, this.month, this.day, this.hour,
                         this.calType);
  }

  /**
  * Changes the date of the start of the Gregorian calendar system.
  * This method will keep the julian day number and change year,
  * month and day of the date of this SweDate object if required.
  * @param newJDCO The julian day number, on which the Gregorian calendar
  * came into effect.
  */
  public void setGregorianChange(double newJDCO) {
    this.jdCO = newJDCO;
    this.calType = (this.julDay>=this.jdCO?SE_GREG_CAL:SE_JUL_CAL);
    IDate dt = swe_revjul(this.julDay,this.calType);
    this.year = dt.year;
    this.month = dt.month;
    this.day = dt.day;
    this.hour = dt.hour;
  }
  // End of access to private variables ////////////////////////////////////////
  //////////////////////////////////////////////////////////////////////////////

  /**
  * Returns the tidal acceleration used in calculations of delta T.<br>
  * Was <code>double swe_get_tid_acc()</code> in the original C sources.
  * @return Tidal acceleration
  */
  public static double getGlobalTidalAcc() {
    return TID_ACC;
// return tid_acc.get();
  }

  /* function sets tidal acceleration of the Moon.
   * t_acc can be either
   * - the value of the tidal acceleration in arcsec/cty^2
   * - the DE number of an ephemeris; in this case the tidal acceleration
   *   of the Moon will be set consistent with that ephemeris.
   * - SE_TIDAL_AUTOMATIC, 
   */
  /**
  * @see #setGlobalTidalAcc(double)
  */
  static void swe_set_tid_acc(double t_acc) {
    setGlobalTidalAcc(t_acc);
  }
  /**
  * Sets the tidal acceleration used in calculations of delta T.
  * t_acc can be either<br>
  * - the value of the tidal acceleration in arcsec/cty^2. You might want to
  *   use the constants SE_TIDAL_* below<br>
  * - SE_TIDAL_AUTOMATIC, 
  * Corresponds to <code>void swe_set_tid_acc(double)</code> method in the original
  * C version.<br>
  * <b>ATTENTION: this method changes the tidal acceleration of the moon
  * globally, so <i>any</i> calculation of delta T following this call
  * will be affected.</b>
  * @param t_acc tidal acceleration
  * @see swisseph.SweConst#SE_TIDAL_DE403
  * @see swisseph.SweConst#SE_TIDAL_DE404
  * @see swisseph.SweConst#SE_TIDAL_DE405
  * @see swisseph.SweConst#SE_TIDAL_DE406
  * @see swisseph.SweConst#SE_TIDAL_DE421
  * @see swisseph.SweConst#SE_TIDAL_DE430
  * @see swisseph.SweConst#SE_TIDAL_DE431
  * @see swisseph.SweConst#SE_TIDAL_DE200
  * @see swisseph.SweConst#SE_TIDAL_26
  * @see swisseph.SweConst#SE_TIDAL_AUTOMATIC
  * @see swisseph.SweConst#SE_TIDAL_DEFAULT
  */
  public static void setGlobalTidalAcc(double t_acc) {
    if (t_acc == SweConst.SE_TIDAL_AUTOMATIC) {
      TID_ACC = SweConst.SE_TIDAL_DEFAULT;
// tid_acc.set(SweConst.SE_TIDAL_DEFAULT);
      IS_TID_ACC_MANUAL = false;
      return;
    }
    TID_ACC = t_acc;
// tid_acc.set(t_acc);
    IS_TID_ACC_MANUAL = true;
  }

  /**
  * @see #setGlobalTidalAcc(double, int, int)
  */
  static void swi_set_tid_acc(double tjd_ut, int iflag, int denum) {
    setGlobalTidalAcc(getSwissEph(), tjd_ut, iflag, denum);
  }

  /**
  * As {@link #swi_set_tid_acc(double, int, int)}, with the engine that is calculating. In C the
  * Moon file is looked up in the swed of the calling thread; here it was looked up in the first
  * SwissEph ever created in the JVM - another thread's, another ephemeris path, possibly
  * closed ("Ephemeris file is damaged") - whenever the date fell outside the Moon file, which
  * the Moshier fallback made reachable (2026-11-23).
  */
  static void swi_set_tid_acc(SwissEph sw, double tjd_ut, int iflag, int denum) {
    setGlobalTidalAcc(sw != null ? sw : getSwissEph(), tjd_ut, iflag, denum);
  }
  /**
  * Sets the tidal acceleration used in calculations of delta T.
  * Corresponds to <code>void swi_set_tid_acc(double, int, int)</code> method in the original
  * C version.
  * @param t_acc tidal acceleration
  * @param iflag
  * @param denum
  * @see #setGlobalTidalAcc(double)
  * @see swisseph.SweConst#SE_TIDAL_DE403
  * @see swisseph.SweConst#SE_TIDAL_DE404
  * @see swisseph.SweConst#SE_TIDAL_DE405
  * @see swisseph.SweConst#SE_TIDAL_DE406
  * @see swisseph.SweConst#SE_TIDAL_DE421
  * @see swisseph.SweConst#SE_TIDAL_DE430
  * @see swisseph.SweConst#SE_TIDAL_DE431
  * @see swisseph.SweConst#SE_TIDAL_DE200
  * @see swisseph.SweConst#SE_TIDAL_26
  * @see swisseph.SweConst#SE_TIDAL_AUTOMATIC
  * @see swisseph.SweConst#SE_TIDAL_DEFAULT
  */
  static void setGlobalTidalAcc(double tjd_ut, int iflag, int denum) {
    setGlobalTidalAcc(getSwissEph(), tjd_ut, iflag, denum);
  }

  /**
  * swi_set_tid_acc() of swephlib.c 2.10.03: unless it was set by hand, saves the tidal
  * acceleration of the ephemeris (iflag, denum) as the one in use. Until 2026-11-23 this was
  * the SE 2.07 version, which ran swe_calc() of the Moon (or Jupiter) to find the file and fell
  * back to DE404 when there was none; 2.10.03 only looks at what is open.
  */
  static synchronized void setGlobalTidalAcc(final SwissEph sw, double tjd_ut, int iflag, int denum) {
    /* manual tid_acc overrides automatic tid_acc */
    if (IS_TID_ACC_MANUAL)
      return;
    TID_ACC = swi_get_tid_acc(sw, tjd_ut, iflag, denum);
  }

  /**
  * swi_get_tid_acc() of swephlib.c 2.10.03, without the side effect: the tidal acceleration
  * of the ephemeris that iflag asks for, or of the DE number denum (0: the open file's). A
  * value set with swe_set_tid_acc() wins.
  */
  static double swi_get_tid_acc(final SwissEph sw, double tjd_ut, int iflag, int denum) {
    iflag &= SEFLG_EPHMASK;
    if (IS_TID_ACC_MANUAL) {
      return TID_ACC;
    }
    if (denum == 0) {
      if ((iflag & SweConst.SEFLG_MOSEPH) != 0) {
        return SweConst.SE_TIDAL_DE404;
      }
      if ((iflag & SweConst.SEFLG_JPLEPH) != 0) {
        if (sw.swed.jpl_file_is_open) {
          denum = sw.swed.jpldenum;
        }
      }
      /* SEFLG_SWIEPH wanted or SEFLG_JPLEPH failed: */
      if ((iflag & SweConst.SEFLG_SWIEPH) != 0) {
        if (sw.swed.fidat[SwephData.SEI_FILE_MOON].fptr != null) {
          denum = sw.swed.fidat[SwephData.SEI_FILE_MOON].sweph_denum;
        }
      }
    }
    switch(denum) {
      case 200: return SweConst.SE_TIDAL_DE200;
      case 403: return SweConst.SE_TIDAL_DE403;
      case 404: return SweConst.SE_TIDAL_DE404;
      case 405: return SweConst.SE_TIDAL_DE405;
      case 406: return SweConst.SE_TIDAL_DE406;
      case 421: return SweConst.SE_TIDAL_DE421;
      case 422: return SweConst.SE_TIDAL_DE422;
      case 430: return SweConst.SE_TIDAL_DE430;
      case 431: return SweConst.SE_TIDAL_DE431;
      case 440: return SweConst.SE_TIDAL_DE441;
      case 441: return SweConst.SE_TIDAL_DE441;
      default: return SweConst.SE_TIDAL_DEFAULT;
    }
  }

  private static final int SEFLG_EPHMASK = SweConst.SEFLG_JPLEPH | SweConst.SEFLG_SWIEPH | SweConst.SEFLG_MOSEPH;

  /**
  * swe_deltat_ex() of swephlib.c 2.10.03 for the engine sw: delta t in days, with the tidal
  * acceleration of the ephemeris that iflag names (saved as the one in use, as the C does), or
  * with the default one if iflag is -1 (nothing saved). A value set with swe_set_tid_acc() wins
  * over both, one set with swe_set_delta_t_userdef() over everything.
  * <p>
  * Until 2026-11-23 iflag was ignored: delta t took whatever tidal acceleration was saved
  * last, so swe_sidtime(), swe_houses() and the UTC conversions used the file's DE441 where the
  * C uses DE431, and swe_calc_ut() did not redo delta t for the Moshier fallback (0.11 deg on
  * the Moon at -3000).
  */
  static double swe_deltat_ex(final SwissEph sw, double tjd, int iflag, StringBuilder serr) {
    final double userDeltaT = USER_DELTA_T.get();
    if (userDeltaT != SweConst.SE_DELTAT_AUTOMATIC) {
      return userDeltaT;
    }
    if (serr != null) {
      serr.setLength(0);
    }
    final double tid_acc;
    /* with iflag == -1, we use default tid_acc */
    if (iflag == -1) {
      tid_acc = swi_get_tid_acc(sw, tjd, 0, 9999); /* for default tid_acc */
    /* otherwise we use tid_acc consistent with epheflag */
    } else {
      // The C also writes "Please call swe_set_ephe_path() ..." into serr when swed was not
      // initialised yet; a SwissEph is always initialised by its constructor.
      final int epheflag = iflag & SEFLG_EPHMASK;
      int denum = sw.swed.jpldenum;
      if ((epheflag & SweConst.SEFLG_SWIEPH) != 0) denum = sw.swed.fidat[SwephData.SEI_FILE_MOON].sweph_denum;
      setGlobalTidalAcc(sw, tjd, epheflag, denum);  /* _set_ saves tid_acc in swed */
      tid_acc = TID_ACC;
    }
    return calc_deltat(sw.swed, tjd, tid_acc);
  }

  /**
  * This method is needed to have a consistent global SwissData object "swed",
  * whose contents may determine the tidal acceleration. Called from the
  * SwissEph constructor only.
  * @param swiss The SwissEph object to be used
  */
  protected static synchronized void setSwissEphObject(SwissEph swiss) {
      if ( null == SW ) SW = swiss;
  }
  
  private static SwissEph getSwissEph() {
      if ( null != SW ) return SW;
      
      synchronized (dt) {
          if ( null != SW ) return SW;
          SW = new SwissEph();  
      }
      
      return SW;
  }

  /**
  * Returns the date, calendar type (gregorian / julian), julian day
  * number and the deltaT value of this object.
  * @return Infos about this object
  */
  public String toString() {
    double hour = getHour();
    String h = (hour<10?"0":"") + (int)hour + ":";
    hour = 60 * (hour - (int)hour);
    h += (hour<10?"0":"") + (int)hour + ":";
    hour = 60 * (hour - (int)hour);
    h += (hour<10?"0":"") + ((int)(hour*100))/100.;

    return "" + getYear() + "-" +
           (getMonth()<10?"0":"") + getMonth() + "-" +
           (getDay()<10?"0":"") + getDay() + " " +
           h + "h " +
           (getCalendarType()?"(greg)":"(jul)") + ", " +
           "JDN: " + getJulDay() + ", " +
           "DeltaT: " + getDeltaT();
  }
  
  public String toStringShort() {
      double hour = getHour();
      String h = (hour<10?"0":"") + (int)hour + ":";
      hour = 60 * (hour - (int)hour);
      h += (hour<10?"0":"") + (int)hour + ":";
      hour = 60 * (hour - (int)hour);
      h += (hour<10?"0":"") + ((int)(hour*100))/100.;

      return "" + getYear() + "-" +
         (getMonth()<10?"0":"") + getMonth() + "-" +
             (getDay()<10?"0":"") + getDay() + " " + h;
    }

  // End of public methods /////////////////////////////////////////////////////
  //////////////////////////////////////////////////////////////////////////////
  //////////////////////////////////////////////////////////////////////////////
  //////////////////////////////////////////////////////////////////////////////

  //////////////////////////////////////////////////////////////////////////////
  // Private methods: //////////////////////////////////////////////////////////
/*************** swe_julday ********************************************
 * This function returns the absolute Julian day number (JD)
 * for a given calendar date.
 * The arguments are a calendar date: day, month, year as integers,
 * hour as double with decimal fraction.
 * If gregflag = SE_GREG_CAL (1), Gregorian calendar is assumed,
 * if gregflag = SE_JUL_CAL (0),Julian calendar is assumed.

 The Julian day number is a system of numbering all days continously
 within the time range of known human history. It should be familiar
 to every astrological or astronomical programmer. The time variable
 in astronomical theories is usually expressed in Julian days or
 Julian centuries (36525 days per century) relative to some start day;
 the start day is called 'the epoch'.
 The Julian day number is a double representing the number of
 days since JD = 0.0 on 1 Jan -4712, 12:00 noon (in the Julian calendar).

 Midnight has always a JD with fraction .5, because traditionally
 the astronomical day started at noon. This was practical because
 then there was no change of date during a night at the telescope.
 From this comes also the fact the noon ephemerides were printed
 before midnight ephemerides were introduced early in the 20th century.

 NOTE: The Julian day number must not be confused with the Julian
 calendar system.

 Be aware the we always use astronomical year numbering for the years
 before Christ, not the historical year numbering.
 Astronomical years are done with negative numbers, historical
 years with indicators BC or BCE (before common era).
 Year 0 (astronomical)          = 1 BC
 year -1 (astronomical)         = 2 BC
 etc.

 Original author: Marc Pottenger, Los Angeles.
 with bug fix for year < -4711   15-aug-88 by Alois Treindl
 (The parameter sequence m,d,y still indicates the US origin,
  be careful because the similar function date_conversion() uses
  other parameter sequence and also Astrodienst relative juldate.)

 References: Oliver Montenbruck, Grundlagen der Ephemeridenrechnung,
             Verlag Sterne und Weltraum (1987), p.49 ff

 related functions: swe_revjul() reverse Julian day number: compute the
                               calendar date from a given JD
                    date_conversion() includes test for legal date values
                    and notifies errors like 32 January.
 ****************************************************************/
  public static double swe_julday(int year, int month, int day,
                                                double hour, boolean calType) {
    double jd;
    double u,u0,u1,u2;
    u = year;
    if (month < 3) { u -=1; }
    u0 = u + 4712.0;
    u1 = month + 1.0;
    if (u1 < 4) { u1 += 12.0; }
    jd = SMath.floor(u0*365.25)
       + SMath.floor(30.6*u1+0.000001)
       + day + hour/24.0 - 63.5;
    if (calType == SE_GREG_CAL) {
      u2 = SMath.floor(SMath.abs(u) / 100) - SMath.floor(SMath.abs(u) / 400);
      if (u < 0.0) {
        u2 = -u2;
      }
      jd = jd - u2 + 2;
      if ((u < 0.0) && (u/100 == SMath.floor(u/100)) &&
                          (u/400 != SMath.floor(u/400))) {
        jd -=1;
      }
    }
    return jd;
  }


  //////////////////////////////////////////////////////////////////////
  // Erzeugt aus einem jd/calType Jahr, Monat, Tag und Stunde.        //
  // It does NOT change any global variables.                         //
  //////////////////////////////////////////////////////////////////////
  public static final IDate swe_revjul(double jd, boolean calType) {
    final IDate dt = new IDate();
    double u0,u1,u2,u3,u4;

    u0 = jd + 32082.5;
    if (calType == SE_GREG_CAL) {
      u1 = u0 + SMath.floor (u0/36525.0) - SMath.floor (u0/146100.0) - 38.0;
      if (jd >= 1830691.5) {
        u1 +=1;
      }
      u0 = u0 + SMath.floor (u1/36525.0) - SMath.floor (u1/146100.0) - 38.0;
    }
    u2 = SMath.floor (u0 + 123.0);
    u3 = SMath.floor ( (u2 - 122.2) / 365.25);
    u4 = SMath.floor ( (u2 - SMath.floor (365.25 * u3) ) / 30.6001);
    dt.month = (int) (u4 - 1.0);
    if (dt.month > 12) {
      dt.month -= 12;
    }
    dt.day = (int) (u2 - SMath.floor (365.25 * u3) - SMath.floor (30.6001 * u4));
    dt.year = (int) (u3 + SMath.floor ( (u4 - 2.0) / 12.0) - 4800);
    dt.hour = (jd - SMath.floor (jd + 0.5) + 0.5) * 24.0;
    return dt;
  }

  ////////////////////////////////////////////////////////////////////////////
  /// deltaT:
  ////////////////////////////////////////////////////////////////////////////
  /* DeltaT = Ephemeris Time - Universal Time, in days.
   *
   * 1620 - today + a couple of years:
   * ---------------------------------
   * The tabulated values of deltaT, in hundredths of a second,
   * were taken from The Astronomical Almanac 1997, page K8.  The program
   * adjusts for a value of secular tidal acceleration ndot = -25.7376.
   * arcsec per century squared, the value used in JPL's DE403 ephemeris.
   * ELP2000 (and DE200) used the value -23.8946.
   * To change ndot, one can
   * either redefine SE_TIDAL_DEFAULT in swephexp.h
   * or use the routine swe_set_tid_acc() before calling Swiss
   * Ephemeris.
   * Bessel's interpolation formula is implemented to obtain fourth
   * order interpolated values at intermediate times.
   *
   * -1000 - 1620:
   * ---------------------------------
   * For dates between -500 and 1600, the table given by Morrison &
   * Stephenson (2004; p. 332) is used, with linear interpolation.
   * This table is based on an assumed value of ndot = -26.
   * The program adjusts for ndot = -25.7376.
   * For 1600 - 1620, a linear interpolation between the last value
   * of the latter and the first value of the former table is made.
   *
   * before -1000:
   * ---------------------------------
   * For times before -1100, a formula of Morrison & Stephenson (2004)
   * (p. 332) is used:
   * dt = 32 * t * t - 20 sec, where t is centuries from 1820 AD.
   * For -1100 to -1000, a transition from this formula to the Stephenson
   * table has been implemented in order to avoid a jump.
   *
   * future:
   * ---------------------------------
   * For the time after the last tabulated value, we use the formula
   * of Stephenson (1997; p. 507), with a modification that avoids a jump
   * at the end of the tabulated period. A linear term is added that
   * makes a slow transition from the table to the formula over a period
   * of 100 years. (Need not be updated, when table will be enlarged.)
   *
   * References:
   *
   * Stephenson, F. R., and L. V. Morrison, "Long-term changes
   * in the rotation of the Earth: 700 B.C. to A.D. 1980,"
   * Philosophical Transactions of the Royal Society of London
   * Series A 313, 47-70 (1984)
   *
   * Borkowski, K. M., "ELP2000-85 and the Dynamical Time
   * - Universal Time relation," Astronomy and Astrophysics
   * 205, L8-L10 (1988)
   * Borkowski's formula is derived from partly doubtful eclipses
   * going back to 2137 BC and uses lunar position based on tidal
   * coefficient of -23.9 arcsec/cy^2.
   *
   * Chapront-Touze, Michelle, and Jean Chapront, _Lunar Tables
   * and Programs from 4000 B.C. to A.D. 8000_, Willmann-Bell 1991
   * Their table agrees with the one here, but the entries are
   * rounded to the nearest whole second.
   *
   * Stephenson, F. R., and M. A. Houlden, _Atlas of Historical
   * Eclipse Maps_, Cambridge U. Press (1986)
   *
   * Stephenson, F.R. & Morrison, L.V., "Long-Term Fluctuations in
   * the Earth's Rotation: 700 BC to AD 1990", Philosophical
   * Transactions of the Royal Society of London,
   * Ser. A, 351 (1995), 165-202.
   *
   * Stephenson, F. Richard, _Historical Eclipses and Earth's
   * Rotation_, Cambridge U. Press (1997)
   *
   * Morrison, L. V., and F.R. Stephenson, "Historical Values of the Earth's
   * Clock Error DT and the Calculation of Eclipses", JHA xxxv (2004),
   * pp.327-336
   *
   * Table from AA for 1620 through today
   * Note, Stephenson and Morrison's table starts at the year 1630.
   * The Chapronts' table does not agree with the Almanac prior to 1630.
   * The actual accuracy decreases rapidly prior to 1780.
   *
   * Jean Meeus, Astronomical Algorithms, 2nd edition, 1998.
   *
   * For a comprehensive collection of publications and formulae, see:
   * http://www.phys.uu.nl/~vgent/deltat/deltat_modern.htm
   * http://www.phys.uu.nl/~vgent/deltat/deltat_old.htm
   *
   * For future values of delta t, the following data from the
   * Earth Orientation Department of the US Naval Observatory can be used:
   * (TAI-UTC) from: ftp://maia.usno.navy.mil/ser7/tai-utc.dat
   * (UT1-UTC) from: ftp://maia.usno.navy.mil/ser7/finals.all
   * file description in: ftp://maia.usno.navy.mil/ser7/readme.finals
   * Delta T = TAI-UT1 + 32.184 sec = (TAI-UTC) - (UT1-UTC) + 32.184 sec
   *
   * Also, there is the following file:
   * http://maia.usno.navy.mil/ser7/deltat.data, but it is about 3 months
   * behind (on 3 feb 2009); and predictions:
   * http://maia.usno.navy.mil/ser7/deltat.preds
   *
   * Last update of table dt[]: Dieter Koch, 18 Oct 2026.
   * ATTENTION: Whenever updating this table, do not forget to adjust
   * the macros TABEND and TABSIZ !
   */

  private static final int TABSTART=1620;
  private static final int TABEND=2033;
  private static final int TABSIZ=TABEND-TABSTART+1;

  /* we make the table greater for additional values read from external file */
  private static final int TABSIZ_SPACE=TABSIZ+100;

  private static final double dt[]=new double[] {
  // Table of Astronomical Almanac / IERS values, copied from swephlib.c of
  // Swiss Ephemeris 2.10.04 (measured values through 2025, extrapolation to 2033).
  /* 1620.0 - 1659.0 */
  124.00, 119.00, 115.00, 110.00, 106.00, 102.00, 98.00, 95.00, 91.00, 88.00,
  85.00, 82.00, 79.00, 77.00, 74.00, 72.00, 70.00, 67.00, 65.00, 63.00,
  62.00, 60.00, 58.00, 57.00, 55.00, 54.00, 53.00, 51.00, 50.00, 49.00,
  48.00, 47.00, 46.00, 45.00, 44.00, 43.00, 42.00, 41.00, 40.00, 38.00,
  /* 1660.0 - 1699.0 */
  37.00, 36.00, 35.00, 34.00, 33.00, 32.00, 31.00, 30.00, 28.00, 27.00,
  26.00, 25.00, 24.00, 23.00, 22.00, 21.00, 20.00, 19.00, 18.00, 17.00,
  16.00, 15.00, 14.00, 14.00, 13.00, 12.00, 12.00, 11.00, 11.00, 10.00,
  10.00, 10.00, 9.00, 9.00, 9.00, 9.00, 9.00, 9.00, 9.00, 9.00,
  /* 1700.0 - 1739.0 */
  9.00, 9.00, 9.00, 9.00, 9.00, 9.00, 9.00, 9.00, 10.00, 10.00,
  10.00, 10.00, 10.00, 10.00, 10.00, 10.00, 10.00, 11.00, 11.00, 11.00,
  11.00, 11.00, 11.00, 11.00, 11.00, 11.00, 11.00, 11.00, 11.00, 11.00,
  11.00, 11.00, 11.00, 11.00, 12.00, 12.00, 12.00, 12.00, 12.00, 12.00,
  /* 1740.0 - 1779.0 */
  12.00, 12.00, 12.00, 12.00, 13.00, 13.00, 13.00, 13.00, 13.00, 13.00,
  13.00, 14.00, 14.00, 14.00, 14.00, 14.00, 14.00, 14.00, 15.00, 15.00,
  15.00, 15.00, 15.00, 15.00, 15.00, 16.00, 16.00, 16.00, 16.00, 16.00,
  16.00, 16.00, 16.00, 16.00, 16.00, 17.00, 17.00, 17.00, 17.00, 17.00,
  /* 1780.0 - 1799.0 */
  17.00, 17.00, 17.00, 17.00, 17.00, 17.00, 17.00, 17.00, 17.00, 17.00,
  17.00, 17.00, 16.00, 16.00, 16.00, 16.00, 15.00, 15.00, 14.00, 14.00,
  /* 1800.0 - 1819.0 */
  13.70, 13.40, 13.10, 12.90, 12.70, 12.60, 12.50, 12.50, 12.50, 12.50,
  12.50, 12.50, 12.50, 12.50, 12.50, 12.50, 12.50, 12.40, 12.30, 12.20,
  /* 1820.0 - 1859.0 */
  12.00, 11.70, 11.40, 11.10, 10.60, 10.20, 9.60, 9.10, 8.60, 8.00,
  7.50, 7.00, 6.60, 6.30, 6.00, 5.80, 5.70, 5.60, 5.60, 5.60,
  5.70, 5.80, 5.90, 6.10, 6.20, 6.30, 6.50, 6.60, 6.80, 6.90,
  7.10, 7.20, 7.30, 7.40, 7.50, 7.60, 7.70, 7.70, 7.80, 7.80,
  /* 1860.0 - 1899.0 */
  7.88, 7.82, 7.54, 6.97, 6.40, 6.02, 5.41, 4.10, 2.92, 1.82,
  1.61, .10, -1.02, -1.28, -2.69, -3.24, -3.64, -4.54, -4.71, -5.11,
  -5.40, -5.42, -5.20, -5.46, -5.46, -5.79, -5.63, -5.64, -5.80, -5.66,
  -5.87, -6.01, -6.19, -6.64, -6.44, -6.47, -6.09, -5.76, -4.66, -3.74,
  /* 1900.0 - 1939.0 */
  -2.72, -1.54, -.02, 1.24, 2.64, 3.86, 5.37, 6.14, 7.75, 9.13,
  10.46, 11.53, 13.36, 14.65, 16.01, 17.20, 18.24, 19.06, 20.25, 20.95,
  21.16, 22.25, 22.41, 23.03, 23.49, 23.62, 23.86, 24.49, 24.34, 24.08,
  24.02, 24.00, 23.87, 23.95, 23.86, 23.93, 23.73, 23.92, 23.96, 24.02,
  /* 1940.0 - 1949.0 */
  24.33, 24.83, 25.30, 25.70, 26.24, 26.77, 27.28, 27.78, 28.25, 28.71,
  /* 1950.0 - 1959.0 */
  29.15, 29.57, 29.97, 30.36, 30.72, 31.07, 31.35, 31.68, 32.18, 32.68,
  /* 1960.0 - 1969.0 */
  33.15, 33.59, 34.00, 34.47, 35.03, 35.73, 36.54, 37.43, 38.29, 39.20,
  /* 1970.0 - 1979.0 */
  /* from 1974 on values (with 4-digit precision) were calculated from IERS data */
  40.18, 41.17, 42.23, 43.37, 44.4841, 45.4761, 46.4567, 47.5214, 48.5344, 49.5862,
  /* 1980.0 - 1989.0 */
  50.5387, 51.3808, 52.1668, 52.9565, 53.7882, 54.3427, 54.8713, 55.3222, 55.8197, 56.3000,
  /* 1990.0 - 1999.0 */
  56.8553, 57.5653, 58.3092, 59.1218, 59.9845, 60.7854, 61.6287, 62.2951, 62.9659, 63.4673,
  /* 2000.0 - 2009.0 */
  63.8285, 64.0908, 64.2998, 64.4734, 64.5736, 64.6876, 64.8452, 65.1464, 65.4574, 65.7768,
  /* 2010.0 - 2019.0 */
  66.0699, 66.3246, 66.6030, 66.9069, 67.2810, 67.6439, 68.1024, 68.5927, 68.9676, 69.2202,
  /* recent values (from https://maia.usno.navy.mil/ser7/deltat.data): */
  /* 2020.0 - 2025.0        */
  69.3612, 69.3594, 69.2945, 69.2093, 69.1752, 69.1377,
  /* extrapolated values, preliminary (from https://maia.usno.navy.mil/ser7/deltat.preds):
   * 2026.0 - 2029.0 */
  69.05,   69.14,   69.34,  69.63,
  /* 2030.0 - 2033.0 */
  69.97,   70.32,   70.62,   70.98,
  // JAVA ONLY: add 100 empty elements, see constant TABSIZ_SPACE above!
  0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0,
  0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0,
  0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0,
  0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0,
  0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0,
  };
/*#define DELTAT_ESPENAK_MEEUS_2006 TRUE*/
  private static final int TAB2_SIZ    = 27;
  private static final int TAB2_START  = -1000;
  private static final int TAB2_END    = 1600;
  private static final int TAB2_STEP   = 100;
  private static final int LTERM_EQUATION_YSTART = 1820;
  private static final int LTERM_EQUATION_COEFF = 32;
  /* Table for -1000 through 1600, from Morrison & Stephenson (2004).  */
  private static final short dt2[]=new short[] {
  /*-1000  -900  -800  -700  -600  -500  -400  -300  -200  -100*/
    25400,23700,22000,21000,19040,17190,15530,14080,12790,11640,
  /*    0   100   200   300   400   500   600   700   800   900*/
    10580, 9600, 8640, 7680, 6700, 5710, 4740, 3810, 2960, 2200,
  /* 1000  1100  1200  1300  1400  1500  1600,                 */
     1570, 1090,  740,  490,  320,  200,  120,
  };
  /* Table for -500 through 1600, from Stephenson (1997), the delta t model of SE 1.64 - 1.71 */
  private static final int TAB97_SIZ   = 43;
  private static final int TAB97_START = -500;
  private static final int TAB97_END   = 1600;
  private static final int TAB97_STEP  = 50;
  private static final short dt97[] = new short[] {
  /* -500  -450  -400  -350  -300  -250  -200  -150  -100   -50*/
    16800,16000,15300,14600,14000,13400,12800,12200,11600,11100,
  /*    0    50   100   150   200   250   300   350   400   450*/
    10600,10100, 9600, 9100, 8600, 8200, 7700, 7200, 6700, 6200,
  /*  500   550   600   650   700   750   800   850   900   950*/
     5700, 5200, 4700, 4300, 3800, 3400, 3000, 2600, 2200, 1900,
  /* 1000  1050  1100  1150  1200  1250  1300  1350  1400  1450*/
     1600, 1350, 1100,  900,  750,  600,  470,  380,  300,  230,
  /* 1500  1550  1600 */
      180,  140,  110,
  };

  /** deltat_stephenson_morrison_1997_1600() of swephlib.c 2.10.03 */
  private static double deltat_stephenson_morrison_1997_1600(double tjd, double tid_acc) {
    double ans = 0, ans2, ans3;
    double p, B, Y, dd;
    int iy;
    Y = 2000.0 + (tjd - SwephData.J2000)/365.25;
    /* before -500:
     * formula by Stephenson (1997; p. 508) but adjusted to fit the starting
     * point of table dt97 (Stephenson 1997). */
    if (Y < TAB97_START) {
      B = (Y - 1735) * 0.01;
      ans = -20 + 35 * B * B;
      ans = adjust_for_tidacc(ans, Y, tid_acc);
      /* transition from formula to table over 100 years */
      if (Y >= TAB97_START - 100) {
        /* starting value of table dt97: */
        ans2 = adjust_for_tidacc(dt97[0], TAB97_START, tid_acc);
        /* value of formula at epoch TAB97_START */
        B = (TAB97_START - 1735) * 0.01;
        ans3 = -20 + 35 * B * B;
        ans3 = adjust_for_tidacc(ans3, Y, tid_acc);
        dd = ans3 - ans2;
        B = (Y - (TAB97_START - 100)) * 0.01;
        /* fit to starting point of table dt97. */
        ans = ans - dd * B;
      }
    }
    /* between -500 and 1600:
     * linear interpolation between values of table dt97 (Stephenson 1997) */
    if (Y >= TAB97_START && Y < TAB2_END) {
      p = SMath.floor(Y);
      iy = (int) ((p - TAB97_START) / 50.0);
      dd = (Y - (TAB97_START + 50 * iy)) / 50.0;
      ans = dt97[iy] + (dt97[iy+1] - dt97[iy]) * dd;
      /* correction for tidal acceleration used by our ephemeris */
      ans = adjust_for_tidacc(ans, Y, tid_acc);
    }
    ans /= 86400.0;
    return ans;
  }

  /* returns DeltaT (ET - UT) in days
   * double tjd 	= 	julian day in UT
   */
  public static double calc_deltaT(double tjd) {
    // swe_deltat_ex(tjd, -1, NULL): the default tidal acceleration, nothing saved
    return swe_deltat_ex(getSwissEph(), tjd, -1, null);
  }

  /**
  * Delta t in days for the engine whose data swed is, with the default tidal acceleration (or
  * the one set with swe_set_tid_acc()): <code>swe_deltat_ex(tjd, -1, NULL)</code>, as
  * swephlib.c and swedate.c take it for the sidereal time and the UTC conversions. Unlike
  * {@link #getDeltaT(double)} it follows that engine's delta t model, not the first SwissEph's.
  */
  static double swi_deltat_default(final SwissData swed, double tjd) {
    final double userDeltaT = USER_DELTA_T.get();
    if (userDeltaT != SweConst.SE_DELTAT_AUTOMATIC) {
      return userDeltaT;
    }
    return calc_deltat(swed, tjd, swi_get_tid_acc(null, tjd, 0, 9999));
  }

  /**
  * Delta t in days of the engine's model, ignoring a user-defined delta t:
  * <code>calc_deltat(tjd, -1, &amp;dt, NULL)</code> of swephlib.c, as swe_sidtime0() takes it for
  * the offsets of the long-term sidereal time at 1850 and 2050 (upstream 255717a, 2026-12-02).
  */
  static double swi_deltat_model(final SwissData swed, double tjd) {
    return calc_deltat(swed, tjd, swi_get_tid_acc(null, tjd, 0, 9999));
  }

  /** calc_deltat() of swephlib.c 2.10.04, with the tidal acceleration already chosen */
  private static double calc_deltat(final SwissData swed, double tjd, double tid_acc) {
    double ans = 0;
    double B, Y, Ygreg, dd;
    int iy;
    int deltat_model = swed.astro_models[SweConst.SE_MODEL_DELTAT];
    if (deltat_model == 0) deltat_model = SweConst.SEMOD_DELTAT_DEFAULT;
    /* read additional values from swedelta.txt */
    /*AS_BOOL use_espenak_meeus = DELTAT_ESPENAK_MEEUS_2006;*/
    Y = 2000.0 + (tjd - SwephData.J2000)/365.25;
    Ygreg = 2000.0 + (tjd - SwephData.J2000)/365.2425;
    /* Before 1633 AD, if the macro DELTAT_ESPENAK_MEEUS_2006 is TRUE: 
     * Polynomials by Espenak & Meeus 2006, derived from Stephenson & Morrison 
     * 2004. 
     * Note, Espenak & Meeus use their formulae only from 2000 BC on.
     * However, they use the long-term formula of Morrison & Stephenson,
     * which can be used even for the remoter past.
     */
    /* Model for epochs before 1962, the default in Swiss Ephemeris since 2.10.04:
     * Morrison/Stephenson/Hohenkerk/Zawilski 2021. We switch over to Astronomical Almanac
     * K8-K9 and IERS at 1 Jan 1962, with a linear term over the 1000 days before that date
     * to keep the curve continuous. */
    if (deltat_model == SweConst.SEMOD_DELTAT_STEPHENSON_ETC_2020 && tjd < 2437665.5) {
      double d = deltat_stephenson_etc_2020(tjd, tid_acc);
      if (tjd >= 2436665.5) {
        d += (1.0 - (2437665.5 - tjd) / 1000.0) * 0.379071 / 86400.0;
      }
      return d;
    }
    /* Model for epochs before 1955, the default in Swiss Ephemeris 2.06 - 2.10.03:
     * Stephenson/Morrison/Hohenkerk 2016. We switch over to Astronomical Almanac K8-K9
     * and IERS at 1 Jan 1955, with a linear term over the 1000 days before that date to
     * keep the curve continuous. */
    if (deltat_model == SweConst.SEMOD_DELTAT_STEPHENSON_ETC_2016 && tjd < 2435108.5) {
      double d = deltat_stephenson_etc_2016(tjd, tid_acc);
      if (tjd >= 2434108.5) {
        d += (1.0 - (2435108.5 - tjd) / 1000.0) * 0.6610218 / 86400.0;
      }
      return d;
    }
    /*if (use_espenak_meeus && tjd < 2317746.13090277789) {*/
    if (deltat_model == SweConst.SEMOD_DELTAT_ESPENAK_MEEUS_2006 && tjd < 2317746.13090277789) {
      return deltat_espenak_meeus_1620(tjd, tid_acc);
    }
    /* delta t model used in SE 1.72 - 1.76:
     * Stephenson & Morrison 2004;
     * before 1620 */
    if (deltat_model == SweConst.SEMOD_DELTAT_STEPHENSON_MORRISON_2004 && Y < TABSTART) {
      // before 1600:
      if (Y < TAB2_END) {
        return deltat_stephenson_morrison_1600(tjd, tid_acc);
      } else {
        /* between 1600 and 1620:
         * linear interpolation between
         * end of table dt2 and start of table dt */
        if (Y >= TAB2_END) {
          B = TABSTART - TAB2_END;
          iy = (TAB2_END - TAB2_START) / TAB2_STEP;
          dd = (Y - TAB2_END) / B;
          ans = dt2[iy] + dd * (dt_of(swed)[0] - dt2[iy]);
          ans = adjust_for_tidacc(ans, Ygreg, tid_acc);
          return ans / 86400.0;
        }
      }
    }
    /* delta t model used in SE 1.64 - 1.71:
     * Stephenson 1997;
     * before 1620 */
    if (deltat_model == SweConst.SEMOD_DELTAT_STEPHENSON_1997 && Y < TABSTART) {
      // before 1600:
      if (Y < TAB97_END) {
        return deltat_stephenson_morrison_1997_1600(tjd, tid_acc);
      } else {
        /* between 1600 and 1620:
         * linear interpolation between
         * end of table dt97 and start of table dt */
        if (Y >= TAB97_END) {
          B = TABSTART - TAB97_END;
          iy = (TAB97_END - TAB97_START) / TAB97_STEP;
          dd = (Y - TAB97_END) / B;
          ans = dt97[iy] + dd * (dt_of(swed)[0] - dt97[iy]);
          ans = adjust_for_tidacc(ans, Ygreg, tid_acc);
          return ans / 86400.0;
        }
      }
    }
    /* delta t model used before SE 1.64:
     * Stephenson/Morrison 1984 with Borkowski 1988;
     * before 1620 */
    if (deltat_model == SweConst.SEMOD_DELTAT_STEPHENSON_MORRISON_1984 && Y < TABSTART) {
      if (Y >= 948.0) {
        /* Stephenson and Morrison, stated domain is 948 to 1600:
         * 25.5(centuries from 1800)^2 - 1.9159(centuries from 1955)^2 */
        B = 0.01 * (Y - 2000.0);
        ans = (23.58 * B + 100.3) * B + 101.6;
      } else {
        /* Borkowski, before 948 and between 1600 and 1620 */
        B = 0.01 * (Y - 2000.0) + 3.75;
        ans = 35.0 * B * B + 40.;
      }
      return ans / 86400.0;
    }
    /* 1620 - today + a few years (tabend):
     * Besselian interpolation from tabulated values in table dt.
     * See AA page K11.
     */
    if (Y >= TABSTART) {
      return deltat_aa(swed, tjd, tid_acc);
    }
    return ans / 86400.0;
  }

  private static double deltat_aa(final SwissData swed, double tjd, double tid_acc) {
    double ans = 0, ans2, ans3;
    double p, B, B2, Y, dd;
    double d[] = new double[6];
    int i, iy, k;
    /* read additional values from swedelta.txt */
    final double[] dt = init_dt(swed);
    int tabsiz = dt_tabsiz(dt);
    int tabend = TABSTART + tabsiz - 1;
    Y = 2000.0 + (tjd - 2451544.5)/365.25;
    if (Y <= tabend) {
      /* Index into the table.
       */
      p = SMath.floor(Y);
      iy = (int) (p - TABSTART);
      /* Zeroth order estimate is value at start of year */
      ans = dt[iy];
      k = iy + 1;
      if( k >= tabsiz )
        return deltat_aa_label_done(ans, Y, tid_acc); /* No data, can't go on. */
      /* The fraction of tabulation interval */
      p = Y - p;
      /* First order interpolated value */
      ans += p*(dt[k] - dt[iy]);
      if( (iy-1 < 0) || (iy+2 >= tabsiz) )
        return deltat_aa_label_done(ans, Y, tid_acc); /* can't do second differences */
      /* Make table of first differences */
      k = iy - 2;
      for( i=0; i<5; i++ ) {
        if( (k < 0) || (k+1 >= tabsiz) )
          d[i] = 0;
        else
	  d[i] = dt[k+1] - dt[k];
        k += 1;
      }
      /* Compute second differences */
      for( i=0; i<4; i++ )
        d[i] = d[i+1] - d[i];
      B = 0.25*p*(p-1.0);
      ans += B*(d[1] + d[2]);
      if( iy+2 >= tabsiz )
        return deltat_aa_label_done(ans, Y, tid_acc);
      /* Compute third differences */
      for( i=0; i<3; i++ )
        d[i] = d[i+1] - d[i];
      B = 2.0*B/3.0;
      ans += (p-0.5)*B*d[1];
      if( (iy-2 < 0) || (iy+3 > tabsiz) )
        return deltat_aa_label_done(ans, Y, tid_acc);
      /* Compute fourth differences */
      for( i=0; i<2; i++ )
        d[i] = d[i+1] - d[i];
      B = 0.125*B*(p+1.0)*(p-2.0);
      ans += B*(d[0] + d[1]);
      return deltat_aa_label_done(ans, Y, tid_acc); /* No data, can't go on. */
    }
    /* today - :
     * Formula Stephenson (1997; p. 507),
     * with modification to avoid jump at end of AA table,
     * similar to what Meeus 1998 had suggested.
     * Slow transition within 100 years.
     */
    int deltat_model = swed.astro_models[SweConst.SE_MODEL_DELTAT];
    if (deltat_model == 0) deltat_model = SweConst.SEMOD_DELTAT_DEFAULT;
    if (deltat_model == SweConst.SEMOD_DELTAT_STEPHENSON_ETC_2016
        || deltat_model == SweConst.SEMOD_DELTAT_STEPHENSON_ETC_2020) {
      /* 3rd degree polynomial based on data given by
       * Stephenson/Morrison/Hohenkerk 2016, http://astro.ukho.gov.uk/nao/lvm/
       * The pure Java port only had the Stephenson 1997 parabola below, which is why it
       * disagreed with the native engine by 122 seconds at the year 2099. */
      B = (Y - 2000);
      if (Y < 2500) {
        ans = B * B * B * 121.0 / 30000000.0 + B * B / 1250.0 + B * 521.0 / 3000.0 + 64.0;
        B2 = (tabend - 2000);
        ans2 = B2 * B2 * B2 * 121.0 / 30000000.0 + B2 * B2 / 1250.0 + B2 * 521.0 / 3000.0 + 64.0;
      } else {
        /* a parabola after 2500 */
        B = 0.01 * (Y - 2000);
        ans = B * B * 32.5 + 42.5;
        B2 = 0.01 * (tabend - 2000);
        ans2 = B2 * B2 * 32.5 + 42.5;
      }
    } else {
      B = 0.01 * (Y - 1820);
      ans = -20 + 31 * B * B;
      B2 = 0.01 * (tabend - 1820);
      ans2 = -20 + 31 * B2 * B2;
    }
    /* slow transition from tabulated values to the formula: */
    if (Y <= tabend+100) {
      ans3 = dt[tabsiz-1];
      dd = (ans2 - ans3);
      ans += dd * (Y - (tabend + 100)) * 0.01;
    }
    return ans / 86400.0;
  }

  private static final int NDTCF20 = 58;

  /**
   * Spline coefficients of Morrison/Zawilski/Hohenkerk/Stephenson, "Addendum 2020 to
   * 'Measurement of the Earth's rotation: 720 BC to AD 2015'", Royal Society Proceedings A,
   * 2021, taken verbatim from swephlib.c 2.10.04 (dtcf20). Columns: tjd start, tjd end, then
   * the four polynomial coefficients. Year numbers are UT, Julian calendar before 1582; the
   * values are based on a lunar tidal acceleration of SE_TIDAL_STEPHENSON_2020 (-25.82).
   */
  private static final double[][] dtcf20 = {
    {1458077.5, 1684532.5, 20371.848, -9999.586, 776.247, 409.160}, /* years -720 to -100 */
    {1684532.5, 1867157.5, 11557.668, -5822.270, 1303.151, -503.433}, /* years -100 to 400 */
    {1867157.5, 2086307.5, 6535.116, -5671.519, -298.291, 1085.087}, /* years 400 to 1000 */
    {2086307.5, 2141095.5, 1650.393, -753.210, 184.811, -25.346}, /* years 1000 to 1150 */
    {2141095.5, 2195882.5, 1056.647, -459.628, 108.771, -24.641}, /* years 1150 to 1300 */
    {2195882.5, 2268932.5, 681.149, -421.345, 61.953, -29.414}, /* years 1300 to 1500 */
    {2268932.5, 2305447.5, 292.343, -192.841, -6.572, 16.197}, /* years 1500 to 1600 */
    {2305447.5, 2323710.5, 109.127, -78.697, 10.505, 3.018}, /* years 1600 to 1650 */
    {2323710.5, 2349276.5, 43.952, -68.089, 38.333, -2.127}, /* years 1650 to 1720 */
    {2349276.5, 2378496.5, 12.068, 2.507, 41.731, -37.939}, /* years 1720 to 1800 */
    {2378496.5, 2382148.5, 18.367, -3.481, -1.126, 1.918}, /* years 1800 to 1810 */
    {2382148.5, 2385800.5, 15.678, 0.021, 4.629, -3.812}, /* years 1810 to 1820 */
    {2385800.5, 2389453.5, 16.516, -2.157, -6.806, 3.250}, /* years 1820 to 1830 */
    {2389453.5, 2393105.5, 10.804, -6.018, 2.944, -0.096}, /* years 1830 to 1840 */
    {2393105.5, 2396758.5, 7.634, -0.416, 2.658, -0.539}, /* years 1840 to 1850 */
    {2396758.5, 2398584.5, 9.338, 1.642, 0.261, -0.883}, /* years 1850 to 1855 */
    {2398584.5, 2400410.5, 10.357, -0.486, -2.389, 1.558}, /* years 1855 to 1860 */
    {2400410.5, 2402237.5, 9.040, -0.591, 2.284, -2.477}, /* years 1860 to 1865 */
    {2402237.5, 2404063.5, 8.255, -3.456, -5.148, 2.720}, /* years 1865 to 1870 */
    {2404063.5, 2405889.5, 2.371, -5.593, 3.011, -0.914}, /* years 1870 to 1875 */
    {2405889.5, 2407715.5, -1.126, -2.314, 0.269, -0.039}, /* years 1875 to 1880 */
    {2407715.5, 2409542.5, -3.210, -1.893, 0.152, 0.563}, /* years 1880 to 1885 */
    {2409542.5, 2411368.5, -4.388, 0.101, 1.842, -1.438}, /* years 1885 to 1890 */
    {2411368.5, 2413194.5, -3.884, -0.531, -2.474, 1.871}, /* years 1890 to 1895 */
    {2413194.5, 2415020.5, -5.017, 0.134, 3.138, -0.232}, /* years 1895 to 1900 */
    {2415020.5, 2416846.5, -1.977, 5.715, 2.443, -1.257}, /* years 1900 to 1905 */
    {2416846.5, 2418672.5, 4.923, 6.828, -1.329, 0.720}, /* years 1905 to 1910 */
    {2418672.5, 2420498.5, 11.142, 6.330, 0.831, -0.825}, /* years 1910 to 1915 */
    {2420498.5, 2422324.5, 17.479, 5.518, -1.643, 0.262}, /* years 1915 to 1920 */
    {2422324.5, 2424151.5, 21.617, 3.020, -0.856, 0.008}, /* years 1920 to 1925 */
    {2424151.5, 2425977.5, 23.789, 1.333, -0.831, 0.127}, /* years 1925 to 1930 */
    {2425977.5, 2427803.5, 24.418, 0.052, -0.449, 0.142}, /* years 1930 to 1935 */
    {2427803.5, 2429629.5, 24.164, -0.419, -0.022, 0.702}, /* years 1935 to 1940 */
    {2429629.5, 2431456.5, 24.426, 1.645, 2.086, -1.106}, /* years 1940 to 1945 */
    {2431456.5, 2433282.5, 27.050, 2.499, -1.232, 0.614}, /* years 1945 to 1950 */
    {2433282.5, 2434378.5, 28.932, 1.127, 0.220, -0.277}, /* years 1950 to 1953 */
    {2434378.5, 2435473.5, 30.002, 0.737, -0.610, 0.631}, /* years 1953 to 1956 */
    {2435473.5, 2436569.5, 30.760, 1.409, 1.282, -0.799}, /* years 1956 to 1959 */
    {2436569.5, 2437665.5, 32.652, 1.577, -1.115, 0.507}, /* years 1959 to 1962 */
    {2437665.5, 2438761.5, 33.621, 0.868, 0.406, 0.199}, /* years 1962 to 1965 */
    {2438761.5, 2439856.5, 35.093, 2.275, 1.002, -0.414}, /* years 1965 to 1968 */
    {2439856.5, 2440952.5, 37.956, 3.035, -0.242, 0.202}, /* years 1968 to 1971 */
    {2440952.5, 2442048.5, 40.951, 3.157, 0.364, -0.229}, /* years 1971 to 1974 */
    {2442048.5, 2443144.5, 44.244, 3.199, -0.323, 0.172}, /* years 1974 to 1977 */
    {2443144.5, 2444239.5, 47.291, 3.069, 0.193, -0.192}, /* years 1977 to 1980 */
    {2444239.5, 2445335.5, 50.361, 2.878, -0.384, 0.081}, /* years 1980 to 1983 */
    {2445335.5, 2446431.5, 52.936, 2.354, -0.140, -0.165}, /* years 1983 to 1986 */
    {2446431.5, 2447527.5, 54.984, 1.577, -0.637, 0.448}, /* years 1986 to 1989 */
    {2447527.5, 2448622.5, 56.373, 1.648, 0.708, -0.276}, /* years 1989 to 1992 */
    {2448622.5, 2449718.5, 58.453, 2.235, -0.121, 0.110}, /* years 1992 to 1995 */
    {2449718.5, 2450814.5, 60.678, 2.324, 0.210, -0.313}, /* years 1995 to 1998 */
    {2450814.5, 2451910.5, 62.898, 1.804, -0.729, 0.109}, /* years 1998 to 2001 */
    {2451910.5, 2453005.5, 64.083, 0.674, -0.402, 0.199}, /* years 2001 to 2004 */
    {2453005.5, 2454101.5, 64.553, 0.466, 0.194, -0.017}, /* years 2004 to 2007 */
    {2454101.5, 2455197.5, 65.197, 0.804, 0.144, -0.084}, /* years 2007 to 2010 */
    {2455197.5, 2456293.5, 66.061, 0.839, -0.109, 0.128}, /* years 2010 to 2013 */
    {2456293.5, 2457388.5, 66.920, 1.007, 0.277, -0.095}, /* years 2013 to 2016 */
    {2457388.5, 2458484.5, 68.109, 1.277, -0.007, -0.139}, /* years 2016 to 2019 */
  };

  /**
   * Delta t according to Morrison/Stephenson/Hohenkerk/Zawilski 2020, the model the native
   * library 2.10.04 uses by default for every date before 1 Jan 1962.
   * <p>
   * Ported from <code>deltat_stephenson_etc_2020()</code> in swephlib.c 2.10.04.
   */
  private static double deltat_stephenson_etc_2020(double tjd, double tid_acc) {
    double t, dt, dyear;
    int irec = -1;
    IDate d = swe_revjul(tjd, tjd >= 2299160.5);
    dyear = 2000.0 + (tjd - SwephData.J2000) / 365.25;
    // after the year -720 get value from spline curve
    for (int i = 0; i < NDTCF20; i++) {
      if (tjd < dtcf20[i][0]) break;
      if (tjd < dtcf20[i][1]) { irec = i; break; }
    }
    if (irec >= 0) {
      t = (tjd - dtcf20[irec][0]) / (dtcf20[irec][1] - dtcf20[irec][0]);
      dt = dtcf20[irec][2] + dtcf20[irec][3] * t + dtcf20[irec][4] * t * t
          + dtcf20[irec][5] * t * t * t;
    // for earlier epochs, use long term parabola
    } else if (d.year < -720) {
      // formula used by Horizons (T = Julian centuries since 1825 Jan 1.0, JD 2387627.5);
      // meets the curve above at -720 within 0.001 s
      t = (tjd - 2387627.5) / 36525.0;
      dt = 65.62 + 31.351922682 * t * t;
    // future: never reached, the future is handled in deltat_aa()
    } else {
      t = (dyear - 1825) / 100.0;
      dt = -320 + 32.5 * t * t; // from Stephenson & alii 2016
    }
    // the Stephenson 2020 curve is based on occultation data alone, not on IERS data:
    // the adjustment applies also after 1955
    dt = adjust_for_tidacc(dt, dyear, tid_acc, SweConst.SE_TIDAL_STEPHENSON_2020, true);
    dt /= 86400.0;
    return dt;
  }

  private static final int NDTCF16 = 54;

  /**
   * Spline coefficients of Stephenson/Morrison/Hohenkerk 2016, taken verbatim from
   * swephlib.c (dtcf16). Columns: tjd start, tjd end, then the four polynomial
   * coefficients in t = (tjd - start) / (end - start).
   */
  private static final double dtcf16[][] = new double[][] {
  /*00*/ {1458085.5, 1867156.5, 20550.593,-21268.478, 11863.418, -4541.129},   // -720 .. 400
  /*01*/ {1867156.5, 2086302.5,  6604.404, -5981.266,  -505.093,  1349.609},   // 400 .. 1000
  /*02*/ {2086302.5, 2268923.5,  1467.654, -2452.187,  2460.927, -1183.759},   // 1000 .. 1500
  /*03*/ {2268923.5, 2305447.5,   292.635,  -216.322,   -43.614,    56.681},   // 1500 .. 1600
  /*04*/ {2305447.5, 2323710.5,    89.380,   -66.754,    31.607,   -10.497},   // 1600 .. 1650
  /*05*/ {2323710.5, 2349276.5,    43.736,   -49.043,     0.227,    15.811},   // 1650 .. 1720
  /*06*/ {2349276.5, 2378496.5,    10.730,    -1.321,    62.250,   -52.946},   // 1720 .. 1800
  /*07*/ {2378496.5, 2382148.5,    18.714,    -4.457,    -1.509,     2.507},   // 1800 .. 1810
  /*08*/ {2382148.5, 2385800.5,    15.255,     0.046,     6.012,    -4.634},   // 1810 .. 1820
  /*09*/ {2385800.5, 2389453.5,    16.679,    -1.831,    -7.889,     3.799},   // 1820 .. 1830
  /*10*/ {2389453.5, 2393105.5,    10.758,    -6.211,     3.509,    -0.388},   // 1830 .. 1840
  /*11*/ {2393105.5, 2396758.5,     7.668,    -0.357,     2.345,    -0.338},   // 1840 .. 1850
  /*12*/ {2396758.5, 2398584.5,     9.317,     1.659,     0.332,    -0.932},   // 1850 .. 1855
  /*13*/ {2398584.5, 2400410.5,    10.376,    -0.472,    -2.463,     1.596},   // 1855 .. 1860
  /*14*/ {2400410.5, 2402237.5,     9.038,    -0.610,     2.325,    -2.497},   // 1860 .. 1865
  /*15*/ {2402237.5, 2404063.5,     8.256,    -3.450,    -5.166,     2.729},   // 1865 .. 1870
  /*16*/ {2404063.5, 2405889.5,     2.369,    -5.596,     3.020,    -0.919},   // 1870 .. 1875
  /*17*/ {2405889.5, 2407715.5,    -1.126,    -2.312,     0.264,    -0.037},   // 1875 .. 1880
  /*18*/ {2407715.5, 2409542.5,    -3.211,    -1.894,     0.154,     0.562},   // 1880 .. 1885
  /*19*/ {2409542.5, 2411368.5,    -4.388,     0.101,     1.841,    -1.438},   // 1885 .. 1890
  /*20*/ {2411368.5, 2413194.5,    -3.884,    -0.531,    -2.473,     1.870},   // 1890 .. 1895
  /*21*/ {2413194.5, 2415020.5,    -5.017,     0.134,     3.138,    -0.232},   // 1895 .. 1900
  /*22*/ {2415020.5, 2416846.5,    -1.977,     5.715,     2.443,    -1.257},   // 1900 .. 1905
  /*23*/ {2416846.5, 2418672.5,     4.923,     6.828,    -1.329,     0.720},   // 1905 .. 1910
  /*24*/ {2418672.5, 2420498.5,    11.142,     6.330,     0.831,    -0.825},   // 1910 .. 1915
  /*25*/ {2420498.5, 2422324.5,    17.479,     5.518,    -1.643,     0.262},   // 1915 .. 1920
  /*26*/ {2422324.5, 2424151.5,    21.617,     3.020,    -0.856,     0.008},   // 1920 .. 1925
  /*27*/ {2424151.5, 2425977.5,    23.789,     1.333,    -0.831,     0.127},   // 1925 .. 1930
  /*28*/ {2425977.5, 2427803.5,    24.418,     0.052,    -0.449,     0.142},   // 1930 .. 1935
  /*29*/ {2427803.5, 2429629.5,    24.164,    -0.419,    -0.022,     0.702},   // 1935 .. 1940
  /*30*/ {2429629.5, 2431456.5,    24.426,     1.645,     2.086,    -1.106},   // 1940 .. 1945
  /*31*/ {2431456.5, 2433282.5,    27.050,     2.499,    -1.232,     0.614},   // 1945 .. 1950
  /*32*/ {2433282.5, 2434378.5,    28.932,     1.127,     0.220,    -0.277},   // 1950 .. 1953
  /*33*/ {2434378.5, 2435473.5,    30.002,     0.737,    -0.610,     0.631},   // 1953 .. 1956
  /*34*/ {2435473.5, 2436569.5,    30.760,     1.409,     1.282,    -0.799},   // 1956 .. 1959
  /*35*/ {2436569.5, 2437665.5,    32.652,     1.577,    -1.115,     0.507},   // 1959 .. 1962
  /*36*/ {2437665.5, 2438761.5,    33.621,     0.868,     0.406,     0.199},   // 1962 .. 1965
  /*37*/ {2438761.5, 2439856.5,    35.093,     2.275,     1.002,    -0.414},   // 1965 .. 1968
  /*38*/ {2439856.5, 2440952.5,    37.956,     3.035,    -0.242,     0.202},   // 1968 .. 1971
  /*39*/ {2440952.5, 2442048.5,    40.951,     3.157,     0.364,    -0.229},   // 1971 .. 1974
  /*40*/ {2442048.5, 2443144.5,    44.244,     3.198,    -0.323,     0.172},   // 1974 .. 1977
  /*41*/ {2443144.5, 2444239.5,    47.291,     3.069,     0.193,    -0.192},   // 1977 .. 1980
  /*42*/ {2444239.5, 2445335.5,    50.361,     2.878,    -0.384,     0.081},   // 1980 .. 1983
  /*43*/ {2445335.5, 2446431.5,    52.936,     2.354,    -0.140,    -0.166},   // 1983 .. 1986
  /*44*/ {2446431.5, 2447527.5,    54.984,     1.577,    -0.637,     0.448},   // 1986 .. 1989
  /*45*/ {2447527.5, 2448622.5,    56.373,     1.649,     0.709,    -0.277},   // 1989 .. 1992
  /*46*/ {2448622.5, 2449718.5,    58.453,     2.235,    -0.122,     0.111},   // 1992 .. 1995
  /*47*/ {2449718.5, 2450814.5,    60.677,     2.324,     0.212,    -0.315},   // 1995 .. 1998
  /*48*/ {2450814.5, 2451910.5,    62.899,     1.804,    -0.732,     0.112},   // 1998 .. 2001
  /*49*/ {2451910.5, 2453005.5,    64.082,     0.675,    -0.396,     0.193},   // 2001 .. 2004
  /*50*/ {2453005.5, 2454101.5,    64.555,     0.463,     0.184,    -0.008},   // 2004 .. 2007
  /*51*/ {2454101.5, 2455197.5,    65.194,     0.809,     0.161,    -0.101},   // 2007 .. 2010
  /*52*/ {2455197.5, 2456293.5,    66.063,     0.828,    -0.142,     0.168},   // 2010 .. 2013
  /*53*/ {2456293.5, 2457388.5,    66.917,     1.046,     0.360,    -0.282},   // 2013 .. 2016
  };

  /**
   * Delta t according to Stephenson/Morrison/Hohenkerk 2016, the model the native library
   * uses by default for every date before 1 Jan 1955. The pure Java port had no equivalent
   * and fell back to Espenak &amp; Meeus 2006, which is why it disagreed with the native
   * engine by 94 seconds at the year 1000 and 97 seconds at 1500.
   * <p>
   * Ported from <code>deltat_stephenson_etc_2016()</code> in swephlib.c.
   */
  private static double deltat_stephenson_etc_2016(double tjd, double tid_acc) {
    double t, dt, Ygreg;
    int irec = -1;
    Ygreg = 2000.0 + (tjd - SwephData.J2000) / 365.2425;
    // after the year -720 get the value from the spline curve
    for (int i = 0; i < NDTCF16; i++) {
      if (tjd < dtcf16[i][0]) break;
      if (tjd < dtcf16[i][1]) { irec = i; break; }
    }
    if (irec >= 0) {
      t = (tjd - dtcf16[irec][0]) / (dtcf16[irec][1] - dtcf16[irec][0]);
      dt = dtcf16[irec][2] + dtcf16[irec][3] * t + dtcf16[irec][4] * t * t
          + dtcf16[irec][5] * t * t * t;
    // for earlier epochs, use the long term parabola
    } else if (Ygreg < -720) {
      t = (Ygreg - 1825) / 100.0;
      dt = -320 + 32.5 * t * t;
      dt -= 179.7337208;   // to make curve continuous at -720
    // for later epochs, use the long term parabola
    } else {
      t = (Ygreg - 1825) / 100.0;
      dt = -320 + 32.5 * t * t;
      dt += 269.4790417;   // to make curve continous on 1 Jan 2016 (D. Koch)
    }
    // The parameters of the above formulae are for a tidal acceleration of
    // SE_TIDAL_STEPHENSON_2016, and the adjustment is applied for all epochs, not only
    // before 1955.
    dt = adjust_for_tidacc(dt, Ygreg, tid_acc, SweConst.SE_TIDAL_STEPHENSON_2016, true);
    dt /= 86400.0;
    return dt;
  }

  private static double deltat_longterm_morrison_stephenson(double tjd) {
    double Ygreg =  2000.0 + (tjd - SwephData.J2000)/365.2425;
    double u = (Ygreg  - 1820) / 100.0;
    return (-20 + 32 * u * u);
  }

  private static double deltat_stephenson_morrison_1600(double tjd, double tid_acc) {
    double ans = 0, ans2, ans3;
    double p, B, dd;
    double tjd0;
    int iy;
    /* read additional values from swedelta.txt */
    double Y = 2000.0 + (tjd - SwephData.J2000)/365.2425;
    /* double Y = 2000.0 + (tjd - J2000)/365.25;*/
    /* before -1000:
     * formula by Stephenson&Morrison (2004; p. 335) but adjusted to fit the 
     * starting point of table dt2. */
    if( Y < TAB2_START ) {
      /*B = (Y - LTERM_EQUATION_YSTART) * 0.01;
      ans = -20 + LTERM_EQUATION_COEFF * B * B;*/
      ans = deltat_longterm_morrison_stephenson(tjd);
      ans = adjust_for_tidacc(ans, Y, tid_acc);
      /* transition from formula to table over 100 years */
      if (Y >= TAB2_START - 100) {
        /* starting value of table dt2: */
        ans2 = adjust_for_tidacc(dt2[0], TAB2_START, tid_acc);
        /* value of formula at epoch TAB2_START */
        /* B = (TAB2_START - LTERM_EQUATION_YSTART) * 0.01;
        ans3 = -20 + LTERM_EQUATION_COEFF * B * B;*/
        tjd0 = (TAB2_START - 2000) * 365.2425 + SwephData.J2000;
        ans3 = deltat_longterm_morrison_stephenson(tjd0);
        ans3 = adjust_for_tidacc(ans3, Y, tid_acc);
        dd = ans3 - ans2;
        B = (Y - (TAB2_START - 100)) * 0.01;
        /* fit to starting point of table dt2. */
        ans = ans - dd * B;
      }
    }
    /* between -1000 and 1600: 
     * linear interpolation between values of table dt2 (Stephenson&Morrison 2004) */
    if (Y >= TAB2_START && Y < TAB2_END) { 
      double Yjul = 2000 + (tjd - 2451557.5) / 365.25;
      p = SMath.floor(Yjul);
      iy = (int) ((p - TAB2_START) / TAB2_STEP);
      dd = (Yjul - (TAB2_START + TAB2_STEP * iy)) / TAB2_STEP;
      ans = dt2[iy] + (dt2[iy+1] - dt2[iy]) * dd;
      /* correction for tidal acceleration used by our ephemeris */
      ans = adjust_for_tidacc(ans, Y, tid_acc);
    }
    ans /= 86400.0;
    return ans;
  }

  private static double deltat_espenak_meeus_1620(double tjd, double tid_acc) {
    double ans = 0;
    double Ygreg;
    double u;
    /* double Y = 2000.0 + (tjd - J2000)/365.25;*/
    Ygreg = 2000.0 + (tjd - SwephData.J2000)/365.2425;
    if (Ygreg < -500) {
      ans = deltat_longterm_morrison_stephenson(tjd);
    } else if (Ygreg < 500) {
      u = Ygreg / 100.0;
      ans = (((((0.0090316521 * u + 0.022174192) * u - 0.1798452) * u - 5.952053) * u+ 33.78311) * u - 1014.41) * u + 10583.6;
    } else if (Ygreg < 1600) {
      u = (Ygreg - 1000) / 100.0;
      ans = (((((0.0083572073 * u - 0.005050998) * u - 0.8503463) * u + 0.319781) * u + 71.23472) * u - 556.01) * u + 1574.2;
    } else if (Ygreg < 1700) {
      u = Ygreg - 1600;
      ans = 120 - 0.9808 * u - 0.01532 * u * u + u * u * u / 7129.0;
    } else if (Ygreg < 1800) {
      u = Ygreg - 1700;
      ans = (((-u / 1174000.0 + 0.00013336) * u - 0.0059285) * u + 0.1603) * u + 8.83;
    } else if (Ygreg < 1860) {
      u = Ygreg - 1800;
      ans = ((((((0.000000000875 * u - 0.0000001699) * u + 0.0000121272) * u - 0.00037436) * u + 0.0041116) * u + 0.0068612) * u - 0.332447) * u + 13.72;
    } else if (Ygreg < 1900) {
      u = Ygreg - 1860;
      ans = ((((u / 233174.0 - 0.0004473624) * u + 0.01680668) * u - 0.251754) * u + 0.5737) * u + 7.62;
    } else if (Ygreg < 1920) {
      u = Ygreg - 1900;
      ans = (((-0.000197 * u + 0.0061966) * u - 0.0598939) * u + 1.494119) * u -2.79;
    } else if (Ygreg < 1941) {
      u = Ygreg - 1920;
      ans = 21.20 + 0.84493 * u - 0.076100 * u * u + 0.0020936 * u * u * u;
    } else if (Ygreg < 1961) {
      u = Ygreg - 1950;
      ans = 29.07 + 0.407 * u - u * u / 233.0 + u * u * u / 2547.0;
    } else if (Ygreg < 1986) {
      u = Ygreg - 1975;
      ans = 45.45 + 1.067 * u - u * u / 260.0 - u * u * u / 718.0;
    } else if (Ygreg < 2005) {
      u = Ygreg - 2000;
      ans = ((((0.00002373599 * u + 0.000651814) * u + 0.0017275) * u - 0.060374) * u + 0.3345) * u + 63.86;
    }
    ans = adjust_for_tidacc(ans, Ygreg, tid_acc);
    ans /= 86400.0;
    return ans;
  }

  private static double deltat_aa_label_done(double ans, double Y, double tid_acc) {
    ans = adjust_for_tidacc(ans, Y, tid_acc);
    return ans / 86400.0;
  }


  /** Parsed swe_deltat.txt tables per ephemeris path (the built-in table where there is none). */
  private static final java.util.concurrent.ConcurrentHashMap<String, double[]> DT_BY_PATH =
      new java.util.concurrent.ConcurrentHashMap<>();

  /**
   * dt[] of the calling thread with swe_deltat.txt applied; null = init_dt() not yet done on it.
   * In the C, dt[] and swed.init_dt_done are thread-local (TLS) and init_dt_done is never reset
   * (neither swe_close() nor swe_set_ephe_path() touch it), so one table per thread here too,
   * whatever engine computes Delta T on it: Java = C.
   */
  private static final ThreadLocal<double[]> DT_TLS = new ThreadLocal<>();

  /**
   * The table dt[] of the calling thread, as init_dt() of swephlib.c 2.10.04: at the first
   * Delta T on the thread, swe_deltat.txt (else sedeltat.txt) is looked up in the ephemeris path
   * of the engine computing it, and every line "year value" (seconds) overrides
   * dt[year - 1620]; lines starting with '#' are skipped. Done once per thread and never
   * repeated, as in the C.
   */
  private static double[] init_dt(final SwissData swed) {
    double[] t = DT_TLS.get();
    if (t == null) {
      final String path = (swed == null || swed.ephepath == null) ? "" : swed.ephepath;
      t = DT_BY_PATH.computeIfAbsent(path, SweDate::read_dt);
      DT_TLS.set(t);
    }
    return t;
  }

  /** dt[] of the thread if its init_dt() is done, else the built-in one (dt[0] read without init_dt() in the C) */
  private static double[] dt_of(final SwissData swed) {
    final double[] t = DT_TLS.get();
    return t != null ? t : dt;
  }

  /** Table size as at the end of init_dt(): from 2001 on, up to the first zero. */
  private static int dt_tabsiz(final double[] t) {
    int tabsiz = 2001 - TABSTART + 1;
    for (int i = tabsiz - 1; i < TABSIZ_SPACE; i++) {
      if (t[i] == 0)
        break;
      else
        tabsiz++;
    }
    tabsiz--;
    return tabsiz;
  }

  private static double[] read_dt(final String ephepath) {
    java.io.File f = find_in_path(ephepath, "swe_deltat.txt");
    if (f == null) f = find_in_path(ephepath, "sedeltat.txt");
    if (f == null) return dt;   /* no error message if file is missing */
    final double[] t = dt.clone();
    try (java.io.BufferedReader r = new java.io.BufferedReader(new java.io.InputStreamReader(
        new java.io.FileInputStream(f), java.nio.charset.StandardCharsets.ISO_8859_1))) {
      String s;
      while ((s = r.readLine()) != null) {
        int sp = 0;
        while (sp < s.length() && (s.charAt(sp) == ' ' || s.charAt(sp) == '\t')) sp++;
        if (sp >= s.length() || s.charAt(sp) == '#' || s.charAt(sp) == '\r')
          continue;
        final int year = SwissLib.atoi(s.trim());
        final int tab_index = year - TABSTART;
        /* table space is limited. no error msg, if exceeded */
        if (tab_index >= TABSIZ_SPACE || tab_index < 0)
          continue;
        sp += 4;
        while (sp < s.length() && (s.charAt(sp) == ' ' || s.charAt(sp) == '\t')) sp++;
        t[tab_index] = sp < s.length() ? SwissLib.atof(s.substring(sp).trim()) : 0;
      }
    } catch (java.io.IOException e) {
      return dt;
    }
    return t;
  }

  /** The first readable file fname in the directories of ephepath (as swi_fopen() looks). */
  private static java.io.File find_in_path(final String ephepath, final String fname) {
    if (ephepath == null) return null;
    int b = 0;
    for (int i = 0; i <= ephepath.length(); i++) {
      if (i < ephepath.length() && SwissData.PATH_SEPARATOR.indexOf(ephepath.charAt(i)) < 0) continue;
      final String dir = ephepath.substring(b, i);
      b = i + 1;
      final java.io.File f = (dir.isEmpty() || dir.equals(".")) ? new java.io.File(fname) : new java.io.File(dir, fname);
      if (f.isFile() && f.canRead()) return f;
    }
    return null;
  }

  /* Astronomical Almanac table is corrected by adding the expression
   *     -0.000091 (ndot + 26)(year-1955)^2  seconds
   * to entries prior to 1955 (AA page K8), where ndot is the secular
   * tidal term in the mean motion of the Moon.
   *
   * Entries after 1955 are referred to atomic time standards and
   * are not affected by errors in Lunar or planetary theory.
   */
  private static double adjust_for_tidacc(double ans, double Y, double tid_acc) {
    return adjust_for_tidacc(ans, Y, tid_acc, SweConst.SE_TIDAL_26, false);
  }

  /**
   * Generalised form, matching <code>adjust_for_tidacc()</code> in swephlib.c: the tidal
   * acceleration the tabulated values were derived with is a parameter, and models such as
   * Stephenson/Morrison/Hohenkerk 2016 need the correction applied after 1955 as well.
   */
  private static double adjust_for_tidacc(double ans, double Y, double tid_acc, double tid_acc0,
      boolean adjust_after_1955) {
    double B;
    // version of SE 3.0 and SE 2.10.04 (before: Y < 1955.0, B = Y - 1955.0, -0.000091),
    // according to https://webspace.science.uu.nl/~gent0113/deltat/deltat_modern.htm
    if (Y < 1955.5 || adjust_after_1955) {
      B = (Y - 1955.5);
      ans += -0.000091072 * (tid_acc - tid_acc0) * B * B;
    }
    return ans;
  }

  /**
  * Sets the year, month, day, hour, calType and jd fields of this
  * SweDate instance.
  */
  private void initDateFromJD(double jd, boolean calType) {
    this.julDay=jd;
    this.calType=calType;
    IDate dt=swe_revjul(jd, calType);
    this.year=dt.year;
    this.month=dt.month;
    this.day=dt.day;
    this.hour=dt.hour;
  }

  /**
  * Sets the year, month, day, hour, calType and jd fields of this
  * object.
  */
  private void setFields(int year, int month, int day, double hour) {
    // Get year, month, day of jdCO and compare to given date to find out about the calendar system:
    IDate dt = DT_GC0;
    if ( jdCO != JD_GC0 ) dt = swe_revjul(jdCO, SE_GREG_CAL);
      
    boolean calType = SE_GREG_CAL;
    if (dt.year > year || (dt.year == year && dt.month > month) ||
       (dt.year == year && dt.month == month && dt.day > day)) {
      calType = SE_JUL_CAL;
    }
    
    setFields(year, month, day, hour, calType);
  }

  /**
  * Sets the year, month, day, hour, calType and jd fields of this
  * object.
  */
  protected void setFields(int year, int month, int day, double hour, boolean calType) {
    this.year=year;
    this.month=month;
    this.day=day;
    this.hour=hour;
    this.calType=calType;
    this.julDay=swe_julday(year, month, day, hour, calType);
  }


  /** Transform local time to UTC.
  *
  * For time zones east of Greenwich, d_timezone is positive.
  * For time zones west of Greenwich, d_timezone is negative.
  *
  * @param iyear Year of the input date (UTC)
  * @param imonth Month of the input date (UTC, 1 to 12)
  * @param iday Day of the input date (UTC, 1 to 31)
  * @param ihour Hour of the input date (UTC, 0 to 23)
  * @param imin Minute of the input date (UTC, 0 to 59)
  * @param dsec Second of the input date (UTC, 0.0 to less than 61.0)
  * @param d_timezone Timezone in hours
  * @return The converted date fields
  * @see #getLocalTimeFromUTC(int, int, int, int, int, double, double)
  */
  public static SDate getUTCFromLocalTime(int iyear, int imonth, int iday,
  int ihour, int imin, double dsec, double d_timezone) {
    return getLocalTimeFromUTC(iyear, imonth, iday, ihour, imin, dsec, -d_timezone);
  };
  
  /* transform local time to UTC or UTC to local time
   *
   * input
   *   iyear ... dsec     date and time
   *   d_timezone		timezone offset
   * output
   *   iyear_out ... dsec_out
   *
   * For time zones east of Greenwich, d_timezone is positive.
   * For time zones west of Greenwich, d_timezone is negative.
   *
   * For conversion from local time to utc, use +d_timezone.
   * For conversion from utc to local time, use -d_timezone.
   */
  /** Transform UTC to local time. This method is identical to
  * the swe_utc_time_zone() method in the original API from
  * AstroDienst Zurich.
  *
  * For time zones east of Greenwich, d_timezone is positive.
  * For time zones west of Greenwich, d_timezone is negative.
  *
  * @param iyear Year of the input date (UTC)
  * @param imonth Month of the input date (UTC, 1 to 12)
  * @param iday Day of the input date (UTC, 1 to 31)
  * @param ihour Hour of the input date (UTC, 0 to 23)
  * @param imin Minute of the input date (UTC, 0 to 59)
  * @param dsec Second of the input date (UTC, 0.0 to less than 61.0)
  * @param d_timezone Timezone in hours. You can use -d_timezone
  * to reverse the conversion, but you may also use the
  * getUTCFromLocalTime() method for this.
  * @return The converted date fields
  * @see #getUTCFromLocalTime(int, int, int, int, int, double, double)
  * @see swe_utc_time_zone
  */
  public static SDate getLocalTimeFromUTC(int iyear, int imonth, int iday,
  int ihour, int imin, double dsec, double d_timezone) {
    int iyear_out, imonth_out, iday_out, ihour_out, imin_out;
    double dsec_out;
    double tjd, d;
    boolean have_leapsec = false;
    double dhour;
    if (dsec >= 60.0) {
      have_leapsec = true;
      dsec -= 1.0;
    }
    dhour = ((double) ihour) + ((double) imin) / 60.0 + dsec / 3600.0;
    tjd = swe_julday(iyear, imonth, iday, 0, SE_GREG_CAL);
    dhour -= d_timezone;
    if (dhour < 0.0) {
      tjd -= 1.0;
      dhour += 24.0;
    }
    if (dhour >= 24.0) {
      tjd += 1.0;
      dhour -= 24.0;
    }

    IDate dt = swe_revjul(tjd + 0.001, SE_GREG_CAL);
    iyear_out = dt.year;
    imonth_out = dt.month;
    iday_out = dt.day;
    ihour_out = (int) dhour;
    d = (dhour - (double) ihour_out) * 60;
    imin_out = (int) d;
    dsec_out = (d - (double) imin_out) * 60;
    if (have_leapsec) dsec_out += 1.0;

    return new SDate(iyear_out, imonth_out, iday_out, ihour_out, imin_out, dsec_out);
  }

  /*
   * functions for the handling of UTC
   */

  /* Leap seconds were inserted at the end of the following days:*/
  private static final int NLEAP_SECONDS = 27;
  private static final int NLEAP_SECONDS_SPACE = 100;
  private static final int leap_seconds[] = new int[] {
  19720630,
  19721231,
  19731231,
  19741231,
  19751231,
  19761231,
  19771231,
  19781231,
  19791231,
  19810630,
  19820630,
  19830630,
  19850630,
  19871231,
  19891231,
  19901231,
  19920630,
  19930630,
  19940630,
  19951231,
  19970630,
  19981231,
  20051231,
  20081231,
  20120630,
  20150630,
  20161231,
  0,  /* keep this 0 as end mark */
  // JAVA ONLY to have the array extended to NLEAP_SECONDS_SPACE elements:
  0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0,
  0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0,
  0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0,
  0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0,
  };
  private static final double J1972 = 2441317.5;
  private static final int NLEAP_INIT = 10;

  /* Read additional leap second dates from external file, if given.
   */
  private static int init_leapsec() {
    FilePtr fp = null;
    int ndat, ndat_last;
    int tabsiz = 0;
    int i;
    String s;
    if (!init_leapseconds_done) {
      init_leapseconds_done = true;
      tabsiz = NLEAP_SECONDS;
      ndat_last = leap_seconds[NLEAP_SECONDS - 1];
      /* no error message if file is missing */
      try {
        final SwissEph sw = getSwissEph();
        if ((fp = sw.swi_fopen(-1, "seleapsec.txt", sw.swed.ephepath, null)) == null)
          return NLEAP_SECONDS;
        while ((s=fp.readLine()) != null) {
          s = s.trim();
          if (s.startsWith("#") || s.length() == 0)
            continue;
          ndat = SwissLib.atoi(s);
          if (ndat <= ndat_last)
            continue;
          /* table space is limited. no error msg, if exceeded */
          if (tabsiz >= NLEAP_SECONDS_SPACE)
            return tabsiz;
          leap_seconds[tabsiz] = ndat;
          tabsiz++;
        }
        if (tabsiz > NLEAP_SECONDS) leap_seconds[tabsiz] = 0; /* end mark */
        fp.close();
      } catch (java.io.IOException e) {
      } catch (SwissephException e) {
        return tabsiz;
      }
      try { fp.close(); } catch (java.io.IOException e) {}
      return tabsiz;
    }
    /* find table size */
    tabsiz = NLEAP_SECONDS;
    for (i = NLEAP_SECONDS; i < NLEAP_SECONDS_SPACE; i++) {
      if (leap_seconds[i] == 0)
        break;
      else
        tabsiz++;
    }
    return tabsiz;
  }

  /**
  * Determines, if the year, month, day, hour, minute and second fields
  * describe a valid date.
  * @param iyear Year of the input date (UTC)
  * @param imonth Month of the input date (UTC, 1 to 12)
  * @param iday Day of the input date (UTC, 1 to 31)
  * @param ihour Hour of the input date (UTC, 0 to 23)
  * @param imin Minute of the input date (UTC, 0 to 59)
  * @param dsec Second of the input date (UTC, 1.0 to less than 61.0)
  * @param gregflag true == Gregorian calendar, false == Julian calendar
  * @return true, if the date is valid, false otherwise.
  */
  public static boolean isValidUTCDate(int iyear, int imonth, int iday, int ihour, int imin, double dsec, boolean gregflag) {
    return getInvalidUTCDateError(iyear, imonth, iday, ihour, imin, dsec, gregflag) == null;
  }
  /**
  * Returns a String error message, if the year, month, day, hour, minute and
  * second fields do not describe a valid date.
  * @param iyear Year of the input date (UTC)
  * @param imonth Month of the input date (UTC, 1 to 12)
  * @param iday Day of the input date (UTC, 1 to 31)
  * @param ihour Hour of the input date (UTC, 0 to 23)
  * @param imin Minute of the input date (UTC, 0 to 59)
  * @param dsec Second of the input date (UTC, 1.0 to less than 61.0)
  * @param gregflag true == Gregorian calendar, false == Julian calendar
  * @return null, if the date is valid, otherwise it returns a message in english, describing the error field.
  */
  public static String getInvalidUTCDateError(int iyear, int imonth, int iday, int ihour, int imin, double dsec, boolean gregflag) {
    final StringBuilder serr = new StringBuilder();
    return utc_to_jd(getSwissEph().swed, iyear, imonth, iday, ihour, imin, dsec, gregflag, true,
        new double[2], serr) == SweConst.ERR ? serr.toString() : null;
  }
  /**
  * Calculates the julian day numbers (TT (==ET) and UT1) from a given date.
  * @param iyear Year of the input date (UTC)
  * @param imonth Month of the input date (UTC, 1 to 12)
  * @param iday Day of the input date (UTC, 1 to 31)
  * @param ihour Hour of the input date (UTC, 0 to 23)
  * @param imin Minute of the input date (UTC, 0 to 59)
  * @param dsec Second of the input date (UTC, 1.0 to less than 61.0)
  * @param gregflag true == Gregorian calendar, false == Julian calendar
  * @param checkValidInput if true, throws SwissephException, when any of month,
  * day, hour, minute or second are out of their valid ranges. If false, it
  * doesn't care about invalid values (e.g. month = 13 or second = 61, even
  * though there is no leap second on that date and time).
  * @return an array of two doubles<br>
  *         first value = Julian day number TT (ET)<br>
  *         second value = Julian day number UT1<p>
  *
  * Note:<pre>
  * - Before 1972, swe_utc_to_jd() treats its input time as UT1.
  *   Note: UTC was introduced in 1961. From 1961 - 1971, the length of the
  *   UTC second was regularly changed, so that UTC remained very close to UT1.
  * - From 1972 on, input time is treated as UTC.
  * - If delta_t - nleap - 32.184 &gt; 1, the input time is treated as UT1.
  *   Note: Like this we avoid errors greater than 1 second in case that
  *   the leap seconds table (or the Swiss Ephemeris version) is not updated
  *   for a long time.</pre>
  * @see #getUTCfromJDET(double, boolean)
  * @see #getUTCfromJDUT1(double, boolean)
  * @see #SE_GREG_CAL
  * @see #SE_JUL_CAL
  */
  /*
   * Input:  Clock time UTC, year, month, day, hour, minute, second (decimal).
   *         gregflag  Calendar flag
   *         serr      error string
   * Output: An array of doubles:
   *         dret[0] = Julian day number TT (ET)
   *         dret[1] = Julian day number UT1
   *
   * Function returns OK or Error.
   *
   * - Before 1972, swe_utc_to_jd() treats its input time as UT1.
   *   Note: UTC was introduced in 1961. From 1961 - 1971, the length of the
   *   UTC second was regularly changed, so that UTC remained very close to UT1.
   * - From 1972 on, input time is treated as UTC.
   * - If delta_t - nleap - 32.184 > 1, the input time is treated as UT1.
   *   Note: Like this we avoid errors greater than 1 second in case that
   *   the leap seconds table (or the Swiss Ephemeris version) is not updated
   *   for a long time.
  */
  static double[] getJDfromUTC(final SwissData swed, int iyear,
      int imonth,
      int iday,
      int ihour,
      int imin,
      double dsec,
      boolean gregflag,
      boolean checkValidInput) throws SwissephException {
    final double[] dret = new double[2];
    final StringBuilder serr = new StringBuilder();
    if (utc_to_jd(swed, iyear, imonth, iday, ihour, imin, dsec, gregflag, checkValidInput,
        dret, serr) == SweConst.ERR) {
      throw new SwissephException(swe_julday(iyear, imonth, iday, ihour + imin / 60. + dsec / 3600., gregflag),
          SwissephException.INVALID_DATE, serr.toString());
    }
    return dret;
  }

  /**
  * swe_utc_to_jd() of swedate.c 2.10.03.
  * @param check false: an impossible date or time is accepted and normalised, which C never does
  * @param dret [0]: Julian day number TT (ET), [1]: Julian day number UT1; not touched when ERR
  * @return SweConst.OK, or SweConst.ERR with the reason in serr
  */
  static int utc_to_jd(final SwissData swed, int iyear, int imonth, int iday, int ihour, int imin,
                       double dsec, boolean gregflag, boolean check, double[] dret, StringBuilder serr) {
    double tjd_ut1, tjd_et, tjd_et_1972, dhour, d;
    int i, ndat, nleap, tabsiz_nleap;
    /*
     * error handling: invalid iyear etc.
     */
    tjd_ut1 = swe_julday(iyear, imonth, iday, 0, gregflag);
    if (check) {
      final IDate dt = swe_revjul(tjd_ut1, gregflag);
      if (iyear != dt.year || imonth != dt.month || iday != dt.day) {
        if (serr != null) {
          serr.setLength(0);
          serr.append("invalid date: year = ").append(iyear).append(", month = ").append(imonth)
              .append(", day = ").append(iday);
        }
        return SweConst.ERR;
      }
      if (ihour < 0 || ihour > 23
       || imin < 0 || imin > 59
       || dsec < 0 || dsec >= 61
       || (dsec >= 60 && (imin < 59 || ihour < 23 || tjd_ut1 < J1972))) {
        if (serr != null) {
          serr.setLength(0);
          serr.append("invalid time: ").append(ihour).append(':').append(imin).append(':')
              .append(Swecl.fixed(dsec, 2));
        }
        return SweConst.ERR;
      }
    }
    dhour = (double) ihour + ((double) imin) / 60.0 + dsec / 3600.0;
    /*
     * before 1972, we treat input date as UT1
     */
    if (tjd_ut1 < J1972) {
      dret[1] = swe_julday(iyear, imonth, iday, dhour, gregflag);
      dret[0] = dret[1] + swi_deltat_default(swed, dret[1]);
      return SweConst.OK;
    }
    /*
     * if gregflag = Julian calendar, convert to gregorian calendar
     */
    if (gregflag == SE_JUL_CAL) {
      final IDate dt = swe_revjul(tjd_ut1, SE_GREG_CAL);
      iyear = dt.year;
      imonth = dt.month;
      iday = dt.day;
    }
    /*
     * number of leap seconds since 1972:
     */
    tabsiz_nleap = init_leapsec();
    nleap = NLEAP_INIT; /* initial difference between UTC and TAI in 1972 */
    ndat = iyear * 10000 + imonth * 100 + iday;
    for (i = 0; i < tabsiz_nleap; i++) {
      if (ndat <= leap_seconds[i])
        break;
      nleap++;
    }
    /*
     * For input dates > today:
     * If leap seconds table is not up to date, we'd better interpret the
     * input time as UT1, not as UTC. How do we find out?
     * Check, if delta_t - nleap - 32.184 > 0.9
     */
    d = swi_deltat_default(swed, tjd_ut1) * 86400.0;
    if (d - (double) nleap - 32.184 >= 1.0) {
      dret[1] = tjd_ut1 + dhour / 24.0;
      dret[0] = dret[1] + swi_deltat_default(swed, dret[1]);
      return SweConst.OK;
    }
    /*
     * if input second is 60: is it a valid leap second ?
     */
    if (check && dsec >= 60) {
      boolean valid = false;
      for (i = 0; i < tabsiz_nleap && !valid; i++) {
        valid = ndat == leap_seconds[i];
      }
      if (!valid) {
        if (serr != null) {
          serr.setLength(0);
          serr.append("invalid time (no leap second!): ").append(ihour).append(':').append(imin)
              .append(':').append(Swecl.fixed(dsec, 2));
        }
        return SweConst.ERR;
      }
    }
    /*
     * convert UTC to ET and UT1
     */
    /* the number of days between input date and 1 jan 1972: */
    d = tjd_ut1 - J1972;
    /* SI time since 1972, ignoring leap seconds: */
    d += (double) ihour / 24.0 + (double) imin / 1440.0 + dsec / 86400.0;
    /* ET (TT) */
    tjd_et_1972 = J1972 + (32.184 + NLEAP_INIT) / 86400.0;
    tjd_et = tjd_et_1972 + d + ((double) (nleap - NLEAP_INIT)) / 86400.0;
    d = swi_deltat_default(swed, tjd_et);
    tjd_ut1 = tjd_et - swi_deltat_default(swed, tjd_et - d);
    tjd_ut1 = tjd_et - swi_deltat_default(swed, tjd_ut1);
    dret[0] = tjd_et;
    dret[1] = tjd_ut1;
    return SweConst.OK;
  }

  /**
  * Calculates the UTC date from ET Julian day number.
  * @param tjd_et Julian day number (ET) to be converted.
  * @param gregflag true == Gregorian calendar, false == Julian calendar
  * @return The UTC date as SDate object.
  *
  * Note:<pre>
  * - Before 1 jan 1972 UTC, output UT1.
  *   Note: UTC was introduced in 1961. From 1961 - 1971, the length of the
  *   UTC second was regularly changed, so that UTC remained very close to UT1.
  * - From 1972 on, output is UTC.
  * - If delta_t - nleap - 32.184 &gt; 1, the output is UT1.
  *   Note: Like this we avoid errors greater than 1 second in case that
  *   the leap seconds table (or the Swiss Ephemeris version) has not been
  *   updated for a long time.</pre>
  * @see #getUTCfromJDUT1(double, boolean)
  * @see swisseph.SDate
  * @see #SE_GREG_CAL
  * @see #SE_JUL_CAL
  */
  /*
   * Input:  tjd_et   Julian day number, terrestrial time (ephemeris time).
   *         gregfalg Calendar flag
   * Output: UTC year, month, day, hour, minute, second (decimal).
   *
   * - Before 1 jan 1972 UTC, output UT1.
   *   Note: UTC was introduced in 1961. From 1961 - 1971, the length of the
   *   UTC second was regularly changed, so that UTC remained very close to UT1.
   * - From 1972 on, output is UTC.
   * - If delta_t - nleap - 32.184 > 1, the output is UT1.
   *   Note: Like this we avoid errors greater than 1 second in case that
   *   the leap seconds table (or the Swiss Ephemeris version) has not been
   *   updated for a long time.
   */
  static SDate getUTCfromJDET(final SwissData swed, double tjd_et, boolean gregflag) {
    int i;
    int second_60 = 0;
    int iyear, imonth, iday, ihour, imin, iyear2, imonth2, iday2, nleap, ndat, tabsiz_nleap;
    double dsec, d, tjd, tjd_et_1972, tjd_ut, dret[];
    /*
     * if tjd_et is before 1 jan 1972 UTC, return UT1
     */
    tjd_et_1972 = J1972 + (32.184 + NLEAP_INIT) / 86400.0;
    d = swi_deltat_default(swed, tjd_et);
    tjd_ut = tjd_et - swi_deltat_default(swed, tjd_et - d);
    tjd_ut = tjd_et - swi_deltat_default(swed, tjd_ut);
    if (tjd_et < tjd_et_1972) {
//     swe_revjul(tjd_ut, gregflag, iyear, imonth, iday, &d);
      IDate dt=swe_revjul(tjd_ut, gregflag);
      return new SDate(dt.year, dt.month, dt.day, dt.hour);
    }
    /*
     * minimum number of leap seconds since 1972; we may be missing one leap
     * second
     */
    tabsiz_nleap = init_leapsec();
//   swe_revjul(tjd_ut-1, SE_GREG_CAL, &iyear2, &imonth2, &iday2, &d);
    IDate dt=swe_revjul(tjd_ut-1, SE_GREG_CAL);
    iyear2 = dt.year;
    imonth2 = dt.month;
    iday2 = dt.day;
    d = dt.hour;
    ndat = iyear2 * 10000 + imonth2 * 100 + iday2;
    nleap = 0;
    for (i = 0; i < tabsiz_nleap; i++) {
      if (ndat <= leap_seconds[i])
        break;
      nleap++;
    }
    /* date of potentially missing leapsecond */
    if (nleap < tabsiz_nleap) {
      i = leap_seconds[nleap];
      iyear2 = i / 10000;
      imonth2 = (i % 10000) / 100;;
      iday2 = i % 100;
      tjd = swe_julday(iyear2, imonth2, iday2, 0, SE_GREG_CAL);
//     swe_revjul(tjd+1, SE_GREG_CAL, &iyear2, &imonth2, &iday2, &d);
      dt=swe_revjul(tjd+1, SE_GREG_CAL);
      iyear2 = dt.year;
      imonth2 = dt.month;
      iday2 = dt.day;
      d = dt.hour;
      dret = getJDfromUTC(swed, iyear2,imonth2,iday2, 0, 0, 0, SE_GREG_CAL, false);
      d = tjd_et - dret[0];
      if (d >= 0) {
        nleap++;
      } else if (d < 0 && d > -1.0/86400.0) {
        second_60 = 1;
      }
    }
    /*
     * UTC, still unsure about one leap second
     */
    tjd = J1972 + (tjd_et - tjd_et_1972) - ((double) nleap + second_60) / 86400.0;
//   swe_revjul(tjd, SE_GREG_CAL, iyear, imonth, iday, &d);
    dt=swe_revjul(tjd, SE_GREG_CAL);
    iyear = dt.year;
    imonth = dt.month;
    iday = dt.day;
    d = dt.hour;
    ihour = (int) d;
    d -= (double) ihour;
    d *= 60;
    imin = (int) d;
    dsec = (d - (double) imin) * 60.0 + second_60;
    /*
     * For input dates > today:
     * If leap seconds table is not up to date, we'd better interpret the
     * input time as UT1, not as UTC. How do we find out?
     * Check, if delta_t - nleap - 32.184 > 0.9
     */
    d = swi_deltat_default(swed, tjd_et);
    d = swi_deltat_default(swed, tjd_et - d);
    if (d * 86400.0 - (double) (nleap + NLEAP_INIT) - 32.184 >= 1.0) {
//     swe_revjul(tjd_et - d, SE_GREG_CAL, iyear, imonth, iday, &d);
      dt=swe_revjul(tjd_et - d, SE_GREG_CAL);
      iyear = dt.year;
      imonth = dt.month;
      iday = dt.day;
      d = dt.hour;
      ihour = (int) d;
      d -= (double) ihour;
      d *= 60;
      imin = (int) d;
      dsec = (d - (double) imin) * 60.0;
    }
    if (gregflag == SE_JUL_CAL) {
      tjd = swe_julday(iyear, imonth, iday, 0, SE_GREG_CAL);
//     swe_revjul(tjd, gregflag, iyear, imonth, iday, &d);
      dt=swe_revjul(tjd, gregflag);
      return new SDate(dt.year, dt.month, dt.day, ihour, imin, dsec);
    }
    return new SDate(iyear, imonth, iday, ihour, imin, dsec);
  }

  /**
  * Calculates the UTC date from UT1 (universal time) Julian day number.
  * @param tjd_ut Julian day number (UT1) to be converted.
  * @param gregflag true == Gregorian calendar, false == Julian calendar
  * @return The UTC date as SDate object.
  *
  * Note:<pre>
  * - Before 1 jan 1972 UTC, output UT1.
  *   Note: UTC was introduced in 1961. From 1961 - 1971, the length of the
  *   UTC second was regularly changed, so that UTC remained very close to UT1.
  * - From 1972 on, output is UTC.
  * - If delta_t - nleap - 32.184 &gt; 1, the output is UT1.
  *   Note: Like this we avoid errors greater than 1 second in case that
  *   the leap seconds table (or the Swiss Ephemeris version) has not been
  *   updated for a long time.</pre>
  * @see #getUTCfromJDET(double, boolean)
  * @see swisseph.SDate
  * @see #SE_GREG_CAL
  * @see #SE_JUL_CAL
  */
  /*
   * Input:  tjd_ut   Julian day number, universal time (UT1).
   *         gregfalg Calendar flag
   * Output: UTC year, month, day, hour, minute, second (decimal).
   *
   * - Before 1 jan 1972 UTC, output UT1.
   *   Note: UTC was introduced in 1961. From 1961 - 1971, the length of the
   *   UTC second was regularly changed, so that UTC remained very close to UT1.
   * - From 1972 on, output is UTC.
   * - If delta_t - nleap - 32.184 > 1, the output is UT1.
   *   Note: Like this we avoid errors greater than 1 second in case that
   *   the leap seconds table (or the Swiss Ephemeris version) has not been
   *   updated for a long time.
   */
  static SDate getUTCfromJDUT1(final SwissData swed, double tjd_ut, boolean gregflag) {
    double tjd_et = tjd_ut + swi_deltat_default(swed, tjd_ut);
    return getUTCfromJDET(swed, tjd_et, gregflag);
  }

  /**
  * getJDfromUTC() for the first SwissEph of the JVM: delta t with its delta t model. A
  * SwissEph converts with its own (swe_utc_to_jd()).
  */
  public static double[] getJDfromUTC(int iyear, int imonth, int iday, int ihour, int imin,
      double dsec, boolean gregflag, boolean checkValidInput) throws SwissephException {
    return getJDfromUTC(getSwissEph().swed, iyear, imonth, iday, ihour, imin, dsec, gregflag,
        checkValidInput);
  }

  /**
  * getUTCfromJDET() for the first SwissEph of the JVM: delta t with its delta t model. A
  * SwissEph converts with its own (swe_jdet_to_utc()).
  */
  public static SDate getUTCfromJDET(double tjd_et, boolean gregflag) {
    return getUTCfromJDET(getSwissEph().swed, tjd_et, gregflag);
  }

  /**
  * getUTCfromJDUT1() for the first SwissEph of the JVM: delta t with its delta t model. A
  * SwissEph converts with its own (swe_jdut1_to_utc()).
  */
  public static SDate getUTCfromJDUT1(double tjd_ut, boolean gregflag) {
    return getUTCfromJDUT1(getSwissEph().swed, tjd_ut, gregflag);
  }

  /**
  * Returns a LocalDateTime object to be used with DateTimeFormatters.
  * E.g.:
  * <pre>
  * DateTimeFormatter dtf = DateTimeFormatter.ofPattern("yyyy/MM/dd-hh:mm:ss-a (HH:mm:ss'h')");

  * SweDate sd = new SweDate();
  * System.out.println(SweDate.getLocalDateTime(sd).format(dtf));
  * </pre>
  * @return The java.time.LocalDateTime object for the SweDate object
  */
  public static LocalDateTime getLocalDateTime(SweDate sd) {
    double hour = sd.getHour();
    double minute = ((hour % 1) * 60);
    double second = ((minute % 1) * 60);
    double nano = ((second % 1) * 1E9);

    return LocalDateTime.of(sd.getYear(),
        sd.getMonth(),
        sd.getDay(),
        (int)hour,
        (int)minute,
        (int)second,
        (int)nano);
  }
  
  /**
  * Returns a LocalDateTime object to be used with DateTimeFormatters.
  * E.g.:
  * <pre>
  * DateTimeFormatter dtf = DateTimeFormatter.ofPattern("yyyy/MM/dd-hh:mm:ss-a (HH:mm:ss'h')");

  * System.out.println(new SweDate(2016, 5, 31, 0 + 9/60. + 53/3600.).getLocalDateTime().format(dtf));
  * </pre>
  * @return The java.time.LocalDateTime object for this SweDate object
  */
  public LocalDateTime getLocalDateTime() {
    return getLocalDateTime(this);
  }

  @Override
  public boolean equals(Object another) {
    if (this == another) return true;
    if (!(another instanceof SweDate)) return false;
    return Double.compare(((SweDate) another).julDay, julDay) == 0;
  }

  @Override
  public int hashCode() {
    return Objects.hash(julDay);
  }

  static final class IDate {
        int year, month, day;
        double hour;
    }

} // end of class SweDate

