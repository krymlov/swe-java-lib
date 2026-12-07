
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
/* SWISSEPH
   $Header: /home/dieter/sweph/RCS/swephlib.c,v 1.75 2009/11/27 11:00:57 dieter Exp $

   SWISSEPH modules that may be useful for other applications
   e.g. chopt.c, venus.c, swetest.c

  Authors: Dieter Koch and Alois Treindl, Astrodienst Zurich

   coordinate transformations
   obliquity of ecliptic
   nutation
   precession
   delta t
   sidereal time
   setting or getting of tidal acceleration of moon
   chebyshew interpolation
   ephemeris file name generation
   cyclic redundancy checksum CRC
   modulo and normalization functions

**************************************************************/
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

import java.util.StringTokenizer;

/**
* This class offers many routines that might be interesting to a programmer.<p>
* One important note: in all this package, negative longitudes are considered
* to be <b>west</b> of Greenwich, positive longitudes are seen as <b>east</b>
* of Greenwich. Especially America often uses a different notation!<p> 
* Probably most interesting are the functions swe_sidtime() (calculate the
* sidereal time) and swe_degnorm() (normalize a position to the range of
* 0.0&nbsp;&lt;=&nbsp;x&nbsp;&lt;&nbsp;360.0) and others.
*/
final class SwissLib {
  static final double PREC_IAU_1976_CTIES	= 2.0;        /* J2000 +/- two centuries */
  static final double PREC_IAU_2000_CTIES	= 2.0;        /* J2000 +/- two centuries */
/* we use P03 for whole ephemeris */
  static final double PREC_IAU_2006_CTIES	= 75.0;       /* J2000 +/- 75 centuries */

  /* For reproducing JPL Horizons to 2 mas (SEFLG_JPLHOR): 
   * The user has to keep the following files up to date which contain
   * the earth orientation parameters related to the IAU 1980 nutation
   * theory. 
   * Download the file 
   * datacenter.iers.org/eop/-/somos/5Rgv/document/tx13iers.u24/eopc04_08.62-now
   * and rename it as eop_1962_today.txt. For current data and estimations for
   * the near future, also download maia.usno.navy.mil/ser7/finals.all and 
   * rename it as eop_finals.txt */
  public static final String DPSI_DEPS_IAU1980_FILE_EOPC04  = "eop_1962_today.txt";
  public static final String DPSI_DEPS_IAU1980_FILE_FINALS  = "eop_finals.txt";
  public static final double DPSI_DEPS_IAU1980_TJD0_HORIZONS = 2437684.5;
  public static final double HORIZONS_TJD0_DPSI_DEPS_IAU1980 = 2437684.5;

  /* public static final boolean INCLUDE_CODE_FOR_DPSI_DEPS_IAU1980  = true; */

  /* public static final boolean INCLUDE_CODE_FOR_DPSI_DEPS_IAU1980  = true; */
  /* You can set the latter false if you do not want to compile the
   * code required to reproduce JPL Horizons.
   * Keep it TRUE in order to reproduce JPL Horizons following
   * IERS Conventions 1996 (1992), p. 22. Call swe_calc_ut() with 
   * iflag|SEFLG_JPLHOR.  This options runs only, if the files 
   * DPSI_DEPS_IAU1980_FILE_EOPC04 and DPSI_DEPS_IAU1980_FILE_FINALS
   * are in the ephemeris path.
   */

  /* If the above define INCLUDE_CODE_FOR_DPSI_DEPS_IAU1980 is FALSE or 
   * the software does not find the earth orientation files (see above)
   * in the ephemeris path, then SEFLG_JPLHOR will run as 
   * SEFLG_JPLHOR_APPROX.
   * The following define APPROXIMATE_HORIZONS_ASTRODIENST defines 
   * the handling of SEFLG_JPLHOR_APPROX.
   * With this flag, planetary positions are always calculated 
   * using a recent precession/nutation model.  
   * If APPROXIMATE_HORIZONS_ASTRODIENST is FALSE, then the 
   * frame bias as recommended by IERS Conventions 2003 and 2010
   * is *not* applied. Instead, dpsi_bias and deps_bias are added to 
   * nutation. This procedure is found in some older astronomical software.
   * Equatorial apparent positions will be close to JPL Horizons 
   * (within a few mas) beetween 1962 and current years. Ecl. longitude 
   * will be good, latitude bad.
   * If APPROXIMATE_HORIZONS_ASTRODIENST is TRUE, the approximation of 
   * JPL Horizons is even better. Frame bias matrix is applied with
   * some correction to RA and another correction is added to epsilon.
   */
  /* public static final boolean APPROXIMATE_HORIZONS_ASTRODIENST = true; */

  /* public static final boolean USE_HORIZONS_METHOD_BEFORE_1980 = true;   * Horizons method before 20-jan-1962 */
  /* The latter, if combined with SEFLG_JPLHOR provides good agreement 
   * with JPL Horizons for 1800 - today. However, Horizons uses correct
   * dpsi and deps only after 20-jan-1962. For all dates before that
   * it uses dpsi and deps of 20-jan-1962, which provides a continuous 
   * ephemeris, but does not make sense otherwise. 
   * Before 1800, even this option does not provide agreement with Horizons,
   * because Horizons uses a different precession model (Owen 1986) 
   * before 1800, which is not included in the Swiss Ephemeris.
   * If this macro is FALSE then the program defaults to SEFLG_JPLHOR_APPROX
   * outside the time range of correction data dpsi and deps.
   * Note that this will result in a non-continuous ephemeris near
   * 20-jan-1962 and current years.
   */

  final SwissData swed;

  public SwissLib(SwissData swed) {
    this.swed = swed;
  }


//////////////////////////////////////////////////////////////////////////////
// Public methods: ///////////////////////////////////////////////////////////
//////////////////////////////////////////////////////////////////////////////
  public static double square_sum(double x[]) {
////#ifdef TRACE0
//    Trace.level++;
//    Trace.log("SwissLib.square_sum(double[])");
////#ifdef TRACE1
//    Trace.logDblArr("x", x);
////#endif /* TRACE1 */
//    Trace.level--;
////#endif /* TRACE0 */
    return x[0]*x[0]+x[1]*x[1]+x[2]*x[2];
  }

  public static double square_sum(double x[], int offset) {
////#ifdef TRACE0
//    Trace.level++;
//    Trace.log("SwissLib.square_sum(double[], int)");
////#ifdef TRACE1
//    Trace.logDblArr("x", x);
//    Trace.log("   offset: " + offset);
////#endif /* TRACE1 */
//    Trace.level--;
////#endif /* TRACE0 */
    return x[offset]*x[offset]+x[1+offset]*x[1+offset]+x[2+offset]*x[2+offset];
  }



  /* Reduce x modulo 360 degrees
   */
  /**
  * Normalizes a double to the range of 0.0 &gt;= x &lt; 360.0.
  * @param x input double
  * @return normalized value to a range of 0 .. &lt; 360
  */
  public static double swe_degnorm(double x) {
    double y;
    y = x%360.0;
    if (SMath.abs(y) < 1e-13) {
      y = 0;   /* Alois fix 11-dec-1999 */
    }
    if( y < 0.0 ) {
      y += 360.0;
    }
    return(y);
  }

// Well: used by Swetest.java... //#ifndef ASTROLOGY
  /* Reduce x modulo TWOPI degrees
   */
  /**
  * Normalizes a double to the range 0.0 &gt;= x &lt; 2*PI.
  * @param x input double
  * @return normalized value to a range of 0 .. &lt; 2*PI
  */
  public static double swe_radnorm(double x) {
    double y;
    y = x % SwephData.TWOPI;
    if (SMath.abs(y) < 1e-13) {
      y = 0;   /* Alois fix 11-dec-1999 */
    }
    if( y < 0.0 ) {
      y += SwephData.TWOPI;
    }
    return(y);
  }
// Well: used by Swetest.java... //#endif /* ASTROLOGY */

// Well: used by Swetest.java... //#ifndef ASTROLOGY
  public static double swe_deg_midp(double x1, double x0) {
    double d, y;
    d = swe_difdeg2n(x1, x0);	/* arc from x0 to x1 */
    y = swe_degnorm(x0 + d / 2);
    return(y);
  }
// Well: used by Swetest.java... //#endif /* ASTROLOGY */

// Well: used by Swetest.java... //#ifndef ASTROLOGY
  public static double swe_rad_midp(double x1, double x0) {
    return SwissData.DEGTORAD * swe_deg_midp(x1 * SwissData.RADTODEG, x0 * SwissData.RADTODEG);
  }
// Well: used by Swetest.java... //#endif /* ASTROLOGY */

  /* Reduce x modulo 2*PI
   */
  public static double swi_mod2PI(double x) {
    double y;
    y = x%SwephData.TWOPI;
    if( y < 0.0 ) {
      y += SwephData.TWOPI;
    }
    return(y);
  }


  public static double swi_angnorm(double x) {
    if (x < 0.0 ) {
      return x + SwephData.TWOPI;
    } else if (x >= SwephData.TWOPI) {
      return x - SwephData.TWOPI;
    } else {
      return x;
    }
  }

  public static void swi_cross_prod(double a[], int aOffs, double b[], int bOffs,
                             double x[], int xOffs) {
    x[0+xOffs] = a[1+aOffs]*b[2+bOffs] - a[2+aOffs]*b[1+bOffs];
    x[1+xOffs] = a[2+aOffs]*b[0+bOffs] - a[0+aOffs]*b[2+bOffs];
    x[2+xOffs] = a[0+aOffs]*b[1+bOffs] - a[1+aOffs]*b[0+bOffs];
  }

  /*  Evaluates a given chebyshev series coef[0..ncf-1]
   *  with ncf terms at x in [-1,1]. Communications of the ACM, algorithm 446,
   *  April 1973 (vol. 16 no.4) by Dr. Roger Broucke.
   */
  public static double swi_echeb(double x, double coef[], int offs, int ncf) {
    int j;
    double x2, br, brp2, brpp;

    x2 = x * 2.;
    br = 0.;
    brp2 = 0.;    /* dummy assign to silence gcc warning */
    brpp = 0.;
    for (j = ncf - 1; j >= 0; j--) {
      brp2 = brpp;
      brpp = br;
      br = x2 * brpp - brp2 + coef[j+offs];
    }
    return (br - brp2) * .5;
  }

  /*
   * evaluates derivative of chebyshev series, see echeb
   */
  public static double swi_edcheb(double x, double coef[], int offs, int ncf) {
    double bjpl, xjpl;
    int j;
    double x2, bf, bj, dj, xj, bjp2, xjp2;
    x2 = x * 2.;
    bf = 0.;      /* dummy assign to silence gcc warning */
    bj = 0.;      /* dummy assign to silence gcc warning */
    xjp2 = 0.;
    xjpl = 0.;
    bjp2 = 0.;
    bjpl = 0.;
    for (j = ncf - 1; j >= 1; j--) {
      dj = (double) (j + j);
      xj = coef[j+offs] * dj + xjp2;
      bj = x2 * bjpl - bjp2 + xj;
      bf = bjp2;
      bjp2 = bjpl;
      bjpl = bj;
      xjp2 = xjpl;
      xjpl = xj;
    }
    return (bj - bf) * .5;
  }

  /*
   * conversion between ecliptical and equatorial polar coordinates.
   * for users of SWISSEPH, not used by our routines.
   * for ecl. to equ.  eps must be negative.
   * for equ. to ecl.  eps must be positive.
   * xpo, xpn are arrays of 3 doubles containing position.
   * attention: input must be in degrees!
   */
  public static void swe_cotrans(double xpo[],double xpn[],double eps) {
    swe_cotrans(xpo, 0, xpn, 0, eps);
  }
  public static void swe_cotrans(double xpo[],int oOffs, double xpn[], int nOffs, double eps) {
    int i;
    double x[]=new double[6], e = eps * SwissData.DEGTORAD;
    for(i = 0; i <= 1; i++)
      x[i] = xpo[i+oOffs];
    x[0] *= SwissData.DEGTORAD;
    x[1] *= SwissData.DEGTORAD;
    x[2] = 1;
    for(i = 3; i <= 5; i++)
      x[i] = 0;
    swi_polcart(x, x);
    swi_coortrf(x, x, e);
    swi_cartpol(x, x);
    xpn[  nOffs] = x[0] * SwissData.RADTODEG;
    xpn[1+nOffs] = x[1] * SwissData.RADTODEG;
    xpn[2+nOffs] = xpo[2+oOffs];
  }

  /*
   * conversion between ecliptical and equatorial polar coordinates
   * with speed.
   * for users of SWISSEPH, not used by our routines.
   * for ecl. to equ.  eps must be negative.
   * for equ. to ecl.  eps must be positive.
   * xpo, xpn are arrays of 6 doubles containing position and speed.
   * attention: input must be in degrees!
   */
  public static void swe_cotrans_sp(double xpo[], double xpn[], double eps) {
    int i;
    double x[]=new double[6], e = eps * SwissData.DEGTORAD;
    for (i = 0; i <= 5; i++)
      x[i] = xpo[i];
    x[0] *= SwissData.DEGTORAD;
    x[1] *= SwissData.DEGTORAD;
    x[2] = 1;     /* avoids problems with polcart(), if x[2] = 0 */
    x[3] *= SwissData.DEGTORAD;
    x[4] *= SwissData.DEGTORAD;
    swi_polcart_sp(x, x);
    swi_coortrf(x, x, e);
    swi_coortrf(x, 3, x, 3, e);
    swi_cartpol_sp(x, xpn);
    xpn[0] *= SwissData.RADTODEG;
    xpn[1] *= SwissData.RADTODEG;
    xpn[2] = xpo[2];
    xpn[3] *= SwissData.RADTODEG;
    xpn[4] *= SwissData.RADTODEG;
    xpn[5] = xpo[5];
  }

  /*
   * conversion between ecliptical and equatorial cartesian coordinates
   * for ecl. to equ.  eps must be negative
   * for equ. to ecl.  eps must be positive
   */
  public static void swi_coortrf(double xpo[], double xpn[], double eps) {
    swi_coortrf(xpo, 0, xpn, 0, eps);
  }

  public static void swi_coortrf(double xpo[], int oOffs, double xpn[], int nOffs, double eps) {
    double sineps, coseps;
    double x[]=new double[3];
    sineps = SMath.sin(eps);
    coseps = SMath.cos(eps);
    x[0] = xpo[oOffs];
    x[1] = xpo[1+oOffs] * coseps + xpo[2+oOffs] * sineps;
    x[2] = -xpo[1+oOffs] * sineps + xpo[2+oOffs] * coseps;
    xpn[0+nOffs] = x[0];
    xpn[1+nOffs] = x[1];
    xpn[2+nOffs] = x[2];
  }

  /*
   * conversion between ecliptical and equatorial cartesian coordinates
   * sineps            sin(eps)
   * coseps            cos(eps)
   * for ecl. to equ.  sineps must be -sin(eps)
   */
  public static void swi_coortrf2(double xpo[], double xpn[], double sineps, double coseps) {
    swi_coortrf2(xpo, 0, xpn, 0, sineps, coseps);
  }
  public static void swi_coortrf2(double xpo[], int oOffs, double xpn[], int nOffs, double sineps, double coseps) {
    double x[]=new double[3];
    x[0] = xpo[0+oOffs];
    x[1] = xpo[1+oOffs] * coseps + xpo[2+oOffs] * sineps;
    x[2] = -xpo[1+oOffs] * sineps + xpo[2+oOffs] * coseps;
    xpn[0+nOffs] = x[0];
    xpn[1+nOffs] = x[1];
    xpn[2+nOffs] = x[2];
  }

  /* conversion of cartesian (x[3]) to polar coordinates (l[3]).
   * x = l is allowed.
   * if |x| = 0, then lon, lat and rad := 0.
   */
  public static void swi_cartpol(double x[], double l[]) {
    swi_cartpol(x, 0, l, 0);
  }

  public static void swi_cartpol(double x[], int xOffs, double l[], int lOffs) {
    double rxy;
    double ll[]=new double[3];
    if (x[0+xOffs] == 0 && x[1+xOffs] == 0 && x[2+xOffs] == 0) {
      l[0+lOffs] = l[1+lOffs] = l[2+lOffs] = 0;
      return;
    }
    rxy = x[0+xOffs]*x[0+xOffs] + x[1+xOffs]*x[1+xOffs];
    ll[2] = SMath.sqrt(rxy + x[2+xOffs]*x[2+xOffs]);
    rxy = SMath.sqrt(rxy);
    ll[0] = SMath.atan2(x[1+xOffs], x[0+xOffs]);
    if (ll[0] < 0.0) {
      ll[0] += SwephData.TWOPI;
    }
    ll[1] = SMath.atan(x[2+xOffs] / rxy);
    l[0+lOffs] = ll[0];
    l[1+lOffs] = ll[1];
    l[2+lOffs] = ll[2];
  }

  /* conversion from polar (l[3]) to cartesian coordinates (x[3]).
   * x = l is allowed.
   */
  public static void swi_polcart(double l[], double x[]) {
    swi_polcart(l, 0, x, 0);
  }
  public static void swi_polcart(double l[], int lOffs, double x[], int xOffs) {
    double xx[]=new double[3];
    double cosl1;
    cosl1 = SMath.cos(l[lOffs+1]);
    xx[0] = l[lOffs+2] * cosl1 * SMath.cos(l[lOffs]);
    xx[1] = l[lOffs+2] * cosl1 * SMath.sin(l[lOffs]);
    xx[2] = l[lOffs+2] * SMath.sin(l[lOffs+1]);
    x[xOffs] = xx[0];
    x[xOffs+1] = xx[1];
    x[xOffs+2] = xx[2];
  }

  /* conversion of position and speed.
   * from cartesian (x[6]) to polar coordinates (l[6]).
   * x = l is allowed.
   * if position is 0, function returns direction of
   * motion.
   */
  public static void swi_cartpol_sp(double x[], double l[]) {
    swi_cartpol_sp(x, 0, l, 0);
  }
  public static void swi_cartpol_sp(double x[], int xOffs, double l[], int lOffs) {
    double xx[]=new double[6], ll[]=new double[6];
    double rxy, coslon, sinlon, coslat, sinlat;
    /* zero position */
    if (x[0+xOffs] == 0 && x[1+xOffs] == 0 && x[2+xOffs] == 0) {
      l[0+lOffs] = l[1+lOffs] = l[3+lOffs] = l[4+lOffs] = 0;
      l[5+lOffs] = SMath.sqrt(square_sum(x, 3+xOffs));
      swi_cartpol(x, 3+xOffs, l, 0+lOffs);
      l[2+lOffs] = 0;
      return;
    }
    /* zero speed */
    if (x[3+xOffs] == 0 && x[4+xOffs] == 0 && x[5+xOffs] == 0) {
      l[3+lOffs] = l[4+lOffs] = l[5+lOffs] = 0;
      swi_cartpol(x, xOffs, l, lOffs);
      return;
    }
    /* position */
    rxy = x[0+xOffs]*x[0+xOffs] + x[1+xOffs]*x[1+xOffs];
    ll[2] = SMath.sqrt(rxy + x[2+xOffs]*x[2+xOffs]);
    rxy = SMath.sqrt(rxy);
    ll[0] = SMath.atan2(x[1+xOffs], x[0+xOffs]);
    if (ll[0] < 0.0) {
      ll[0] += SwephData.TWOPI;
    }
    ll[1] = SMath.atan(x[2+xOffs] / rxy);
    /* speed:
     * 1. rotate coordinate system by longitude of position about z-axis,
     *    so that new x-axis = position radius projected onto x-y-plane.
     *    in the new coordinate system
     *    vy'/r = dlong/dt, where r = sqrt(x^2 +y^2).
     * 2. rotate coordinate system by latitude about new y-axis.
     *    vz"/r = dlat/dt, where r = position radius.
     *    vx" = dr/dt
     */
    coslon = x[0+xOffs] / rxy;          /* cos(l[0]); */
    sinlon = x[1+xOffs] / rxy;          /* sin(l[0]); */
    coslat = rxy / ll[2];         /* cos(l[1]); */
    sinlat = x[2+xOffs] / ll[2];        /* sin(ll[1]); */
    xx[3] = x[3+xOffs] * coslon + x[4+xOffs] * sinlon;
    xx[4] = -x[3+xOffs] * sinlon + x[4+xOffs] * coslon;
    l[3+lOffs] = xx[4] / rxy;           /* speed in longitude */
    xx[4] = -sinlat * xx[3] + coslat * x[5+xOffs];
    xx[5] =  coslat * xx[3] + sinlat * x[5+xOffs];
    l[4+lOffs] = xx[4] / ll[2];         /* speed in latitude */
    l[5+lOffs] = xx[5];                 /* speed in radius */
    l[0+lOffs] = ll[0];                 /* return position */
    l[1+lOffs] = ll[1];
    l[2+lOffs] = ll[2];
  }

  /* conversion of position and speed
   * from polar (l[6]) to cartesian coordinates (x[6])
   * x = l is allowed
   * explanation s. swi_cartpol_sp()
   */
  public static void swi_polcart_sp(double l[], double x[]) {
    swi_polcart_sp(l, 0, x, 0);
  }
  public static void swi_polcart_sp(double l[], int lOffs, double x[], int xOffs) {
    double sinlon, coslon, sinlat, coslat;
    double xx[]=new double[6], rxy, rxyz;
    /* zero speed */
    if (l[3+lOffs] == 0 && l[4+lOffs] == 0 && l[5+lOffs] == 0) {
      x[3+xOffs] = x[4+xOffs] = x[5+xOffs] = 0;
      swi_polcart(l, lOffs, x, xOffs);
      return;
    }
    /* position */
    coslon = SMath.cos(l[0+lOffs]);
    sinlon = SMath.sin(l[0+lOffs]);
    coslat = SMath.cos(l[1+lOffs]);
    sinlat = SMath.sin(l[1+lOffs]);
    xx[0] = l[2+lOffs] * coslat * coslon;
    xx[1] = l[2+lOffs] * coslat * sinlon;
    xx[2] = l[2+lOffs] * sinlat;
    /* speed; explanation s. swi_cartpol_sp(), same method the other way round*/
    rxyz = l[2+lOffs];
    rxy = SMath.sqrt(xx[0] * xx[0] + xx[1] * xx[1]);
    xx[5] = l[5+lOffs];
    xx[4] = l[4+lOffs] * rxyz;
    x[5+xOffs] = sinlat * xx[5] + coslat * xx[4];       /* speed z */
    xx[3] = coslat * xx[5] - sinlat * xx[4];
    xx[4] = l[3+lOffs] * rxy;
    x[3+xOffs] = coslon * xx[3] - sinlon * xx[4];       /* speed x */
    x[4+xOffs] = sinlon * xx[3] + coslon * xx[4];       /* speed y */
    x[0+xOffs] = xx[0];                                 /* return position */
    x[1+xOffs] = xx[1];
    x[2+xOffs] = xx[2];
  }

  public static double swi_dot_prod_unit(double[] x, double[] y) {
    double dop = x[0]*y[0]+x[1]*y[1]+x[2]*y[2];
    double e1 = SMath.sqrt(x[0]*x[0]+x[1]*x[1]+x[2]*x[2]);
    double e2 = SMath.sqrt(y[0]*y[0]+y[1]*y[1]+y[2]*y[2]);
    dop /= e1;
    dop /= e2;
    if (dop > 1) {
      dop = 1;
    }
    if (dop < -1) {
      dop = -1;
    }
    return dop;
  }

  /* functions for precession and ecliptic obliquity according to Vondrk et alii, 2011 */
  static final double AS2R = (SwissData.DEGTORAD / 3600.0);
  static final double D2PI = SwephData.TWOPI;
  static final double EPS0 = (84381.406 * AS2R);
  static final int NPOL_PEPS = 4;
  static final int NPER_PEPS = 10;
  static final int NPOL_PECL = 4;
  static final int NPER_PECL = 8;
  static final int NPOL_PEQU = 4;
  static final int NPER_PEQU = 14;

  /* for pre_peps(): */
  /* polynomials */
  private static final double pepol[][] = new double[][] {
    {+8134.017132, +84028.206305},
    {+5043.0520035, +0.3624445},
    {-0.00710733, -0.00004039},
    {+0.000000271, -0.000000110}
  };

  /* periodics */
  private static final double peper[][] = new double[][] {
    {+409.90, +396.15, +537.22, +402.90, +417.15, +288.92, +4043.00, +306.00, +277.00, +203.00},
    {-6908.287473, -3198.706291, +1453.674527, -857.748557, +1173.231614, -156.981465, +371.836550, -216.619040, +193.691479, +11.891524},
    {+753.872780, -247.805823, +379.471484, -53.880558, -90.109153, -353.600190, -63.115353, -28.248187, +17.703387, +38.911307},
    {-2845.175469, +449.844989, -1255.915323, +886.736783, +418.887514, +997.912441, -240.979710, +76.541307, -36.788069, -170.964086},
    {-1704.720302, -862.308358, +447.832178, -889.571909, +190.402846, -56.564991, -296.222622, -75.859952, +67.473503, +3.014055}
  };

  /* for pre_pecl(): */
  /* polynomials */
  private static final double pqpol[][] = new double[][] {
    {+5851.607687, -1600.886300},
    {-0.1189000, +1.1689818},
    {-0.00028913, -0.00000020},
    {+0.000000101, -0.000000437}
  };

  /* periodics */
  private static final double pqper[][] = new double[][] {
    {708.15, 2309, 1620, 492.2, 1183, 622, 882, 547},
    {-5486.751211, -17.127623, -617.517403, 413.44294, 78.614193, -180.732815, -87.676083, 46.140315},
    {-684.66156, 2446.28388, 399.671049, -356.652376, -186.387003, -316.80007, 198.296701, 101.135679}, /* typo in publication fixed */
    {667.66673, -2354.886252, -428.152441, 376.202861, 184.778874, 335.321713, -185.138669, -120.97283},
    {-5523.863691, -549.74745, -310.998056, 421.535876, -36.776172, -145.278396, -34.74445, 22.885731}
  };

  /* for pre_pequ(): */
  /* polynomials */
  private static final double xypol[][] = new double[][] {
    {+5453.282155, -73750.930350},
    {+0.4252841, -0.7675452},
    {-0.00037173, -0.00018725},
    {-0.000000152, +0.000000231}
  };

  /* periodics */
  private static final double xyper[][] = new double[][] {
    {256.75, 708.15, 274.2, 241.45, 2309, 492.2, 396.1, 288.9, 231.1, 1610, 620, 157.87, 220.3, 1200},
    {-819.940624, -8444.676815, 2600.009459, 2755.17563, -167.659835, 871.855056, 44.769698, -512.313065, -819.415595, -538.071099, -189.793622, -402.922932, 179.516345, -9.814756},
    {75004.344875, 624.033993, 1251.136893, -1102.212834, -2660.66498, 699.291817, 153.16722, -950.865637, 499.754645, -145.18821, 558.116553, -23.923029, -165.405086, 9.344131},
    {81491.287984, 787.163481, 1251.296102, -1257.950837, -2966.79973, 639.744522, 131.600209, -445.040117, 584.522874, -89.756563, 524.42963, -13.549067, -210.157124, -44.919798},
    {1558.515853, 7774.939698, -2219.534038, -2523.969396, 247.850422, -846.485643, -1393.124055, 368.526116, 749.045012, 444.704518, 235.934465, 374.049623, -171.33018, -22.899655}
  };

  static void swi_ldp_peps(double tjd, double[] dpre, double[] deps) {
    int i;
    int npol = NPOL_PEPS;
    int nper = NPER_PEPS;
    double t, p, q, w, a, s, c;
    t = (tjd - SwephData.J2000) / 36525.0;
    p = 0;
    q = 0;
    /* periodic terms */
    for (i = 0; i < nper; i++) {
      w = D2PI * t;
      a = w / peper[0][i];
      s = SMath.sin(a);
      c = SMath.cos(a);
      p += c * peper[1][i] + s * peper[3][i];
      q += c * peper[2][i] + s * peper[4][i];
    }
    /* polynomial terms */
    w = 1;
    for (i = 0; i < npol; i++) {
      p += pepol[i][0] * w;
      q += pepol[i][1] * w;
      w *= t;
    }
    /* both to radians */
    p *= AS2R;
    q *= AS2R;
    /* return */
    if (dpre != null && dpre.length > 0)
      dpre[0] = p;
    if (deps != null && deps.length > 0)
      deps[0] = q;
  } 

  /*
   * Long term high precision precession,
   * according to Vondrak/Capitaine/Wallace, "New precession expressions, valid
   * for long time intervals", in A&A 534, A22(2011).
   */
  /* precession of the ecliptic */
  private static void pre_pecl(double tjd, double[] vec) {
    int i;
    int npol = NPOL_PECL;
    int nper = NPER_PECL;
    double t, p, q, w, a, s, c, z;
    t = (tjd - SwephData.J2000) / 36525.0;
    p = 0;
    q = 0;
    /* periodic terms */
    for (i = 0; i < nper; i++) {
      w = D2PI * t;
      a = w / pqper[0][i];
      s = SMath.sin(a);
      c = SMath.cos(a);
      p += c * pqper[1][i] + s * pqper[3][i];
      q += c * pqper[2][i] + s * pqper[4][i];
    }
    /* polynomial terms */
    w = 1;
    for (i = 0; i < npol; i++) {
      p += pqpol[i][0] * w;
      q += pqpol[i][1] * w;
      w *= t;
    }
    /* both to radians */
    p *= AS2R;
    q *= AS2R;
    /* ecliptic pole vector */
    z = 1 - p * p - q * q;
    if (z < 0)
      z = 0;
    else
      z = SMath.sqrt(z);
    s = SMath.sin(EPS0);
    c = SMath.cos(EPS0);
    vec[0] = p;
    vec[1] = - q * c - z * s;
    vec[2] = - q * s + z * c;
  }

  /* precession of the equator */
  private static void pre_pequ(double tjd, double[] veq) {
    int i;
    int npol = NPOL_PEQU;
    int nper = NPER_PEQU;
    double t, x, y, w, a, s, c;
    t = (tjd - SwephData.J2000) / 36525.0;
    x = 0;
    y = 0;
    for (i = 0; i < nper; i++) {
      w = D2PI * t;
      a = w / xyper[0][i];
      s = SMath.sin(a);
      c = SMath.cos(a);
      x += c * xyper[1][i] + s * xyper[3][i];
      y += c * xyper[2][i] + s * xyper[4][i];
    }
    /* polynomial terms */
    w = 1;
    for (i = 0; i < npol; i++) {
      x += xypol[i][0] * w;
      y += xypol[i][1] * w;
      w *= t;
    }
    x *= AS2R;
    y *= AS2R;
    /* equator pole vector */
    veq[0] = x;
    veq[1] = y;
    w = x * x + y * y;
    if (w < 1)
      veq[2] = SMath.sqrt(1 - w);
    else
      veq[2] = 0;
  }


  /* precession matrix */
  private static void pre_pmat(double tjd, double[] rp) {
    double peqr[] = new double[3], pecl[] = new double[3], v[] = new double[3], w, eqx[] = new double[3];
    /*equator pole */
    pre_pequ(tjd, peqr);
    /* ecliptic pole */
    pre_pecl(tjd, pecl);
    /* equinox */
    swi_cross_prod(peqr, 0, pecl, 0, v, 0);
    w = SMath.sqrt(v[0] * v[0] + v[1] * v[1] + v[2] * v[2]);
    eqx[0] = v[0] / w;
    eqx[1] = v[1] / w;
    eqx[2] = v[2] / w;
    swi_cross_prod(peqr, 0, eqx, 0, v, 0);
    rp[0] = eqx[0];
    rp[1] = eqx[1];
    rp[2] = eqx[2];
    rp[3] = v[0];
    rp[4] = v[1];
    rp[5] = v[2];
    rp[6] = peqr[0];
    rp[7] = peqr[1];
    rp[8] = peqr[2];
  }


  /* Obliquity of the ecliptic at Julian date J
   *
   * IAU Coefficients are from:
   * J. H. Lieske, T. Lederle, W. Fricke, and B. Morando,
   * "Expressions for the Precession Quantities Based upon the IAU
   * (1976) System of Astronomical Constants,"  Astronomy and Astrophysics
   * 58, 1-16 (1977).
   *
   * Before or after 200 years from J2000, the formula used is from:
   * J. Laskar, "Secular terms of classical planetary theories
   * using the results of general theory," Astronomy and Astrophysics
   * 157, 59070 (1986).
   *
   * Bretagnon, P. et al.: 2003, "Expressions for Precession Consistent with 
   * the IAU 2000A Model". A&A 400,785
   *B03   84381.4088      -46.836051*t    -1667*10-7*t2   +199911*10-8*t3         -523*10-9*t4    -248*10-10*t5   -3*10-11*t6
   *C03   84381.406       -46.836769*t    -1831*10-7*t2   +20034*10-7*t3          -576*10-9*t4    -434*10-10*t5
   *
   *  See precess and page B18 of the Astronomical Almanac.
   */
  static final double OFFSET_EPS_JPLHORIZONS = (35.95);
  static final double DCOR_EPS_JPL_TJD0 = 2437846.5;
  static final int NDCOR_EPS_JPL = 51;
  static final double[] dcor_eps_jpl = new double[] {
    36.726, 36.627, 36.595, 36.578, 36.640, 36.659, 36.731, 36.765,
    36.662, 36.555, 36.335, 36.321, 36.354, 36.227, 36.289, 36.348, 36.257, 36.163,
    35.979, 35.896, 35.842, 35.825, 35.912, 35.950, 36.093, 36.191, 36.009, 35.943,
    35.875, 35.771, 35.788, 35.753, 35.822, 35.866, 35.771, 35.732, 35.543, 35.498,
    35.449, 35.409, 35.497, 35.556, 35.672, 35.760, 35.596, 35.565, 35.510, 35.394,
    35.385, 35.375, 35.415,
  };
  /** dpsi and deps of IAU 1980 on that day, in arc seconds */
  private static final double DPSI_IAU1980_TJD0 = (64.284 / 1000.0);
  private static final double DEPS_IAU1980_TJD0 = (6.151 / 1000.0);

  /* precession according to Owen 1990:
   * Owen, William M., Jr., (JPL) "A Theory of the Earth's Precession
   * Relative to the Invariable Plane of the Solar System", Ph.D.
   * Dissertation, University of Florida, 1990.
   * Implemented for time range -18000 to 14000.
   *
   * p. 177: central time Tc = -160, covering time span -200 <= T <= -120
   * p. 178: central time Tc = -80, covering time span -120 <= T <= -40
   * p. 179: central time Tc = 0, covering time span -40 <= T <= +40
   * p. 180: central time Tc = 80, covering time span 40 <= T <= 120
   * p. 181: central time Tc = 160, covering time span 120 <= T <= 200
   * (tables extracted from swephlib.c 2.10.03 by a script)
   */
  private static final double owen_eps0_coef[][] = new double[][] {
    {23.699391439256386, 5.2330816033981775e-1, -5.6259493384864815e-2, -8.2033318431602032e-3, 6.6774163554156385e-4, 2.4931584012812606e-5, -3.1313623302407878e-6, 2.0343814827951515e-7, 2.9182026615852936e-8, -4.1118760893281951e-9,},
    {24.124759551704588, -1.2094875596566286e-1, -8.3914869653015218e-2, 3.5357075322387405e-3, 6.4557467824807032e-4, -2.5092064378707704e-5, -1.7631607274450848e-6, 1.3363622791424094e-7, 1.5577817511054047e-8, -2.4613907093017122e-9,},
    {23.439103144206208, -4.9386077073143590e-1, -2.3965445283267805e-4, 8.6637485629656489e-3, -5.2828151901367600e-5, -4.3951004595359217e-5, -1.1058785949914705e-6, 6.2431490022621172e-8, 3.4725376218710764e-8, 1.3658853127005757e-9,},
    {22.724671295125046, -1.6041813558650337e-1, 7.0646783888132504e-2, 1.4967806745062837e-3, -6.6857270989190734e-4, 5.7578378071604775e-6, 3.3738508454638728e-6, -2.2917813537654764e-7, -2.1019907929218137e-8, 4.3139832091694682e-9,},
    {22.914636050333696, 3.2123508304962416e-1, 3.6633220173792710e-2, -5.9228324767696043e-3, -1.882379107379328e-4, 3.2274552870236244e-5, 4.9052463646336507e-7, -5.9064298731578425e-8, -2.0485712675098837e-8, -6.2163304813908160e-10,},
  };

  private static final double owen_psia_coef[][] = new double[][] {
    {-218.57864954903122, 51.752257487741612, 1.3304715765661958e-1, 9.2048123521890745e-2, -6.0877528127241278e-3, -7.0013893644531700e-5, -4.9217728385458495e-5, -1.8578234189053723e-6, 7.4396426162029877e-7, -5.9157528981843864e-9,},
    {-111.94350527506128, 55.175558131675861, 4.7366115762797613e-1, -4.7701750975398538e-2, -9.2445765329325809e-3, 7.0962838707454917e-4, 1.5140455277814658e-4, -7.7813159018954928e-7, -2.4729402281953378e-6, -1.0898887008726418e-7,},
    {-2.041452011529441e-1, 55.969995858494106, -1.9295093699770936e-1, -5.6819574830421158e-3, 1.1073687302518981e-2, -9.0868489896815619e-5, -1.1999773777895820e-4, 9.9748697306154409e-6, 5.7911493603430550e-7, -2.3647526839778175e-7,},
    {111.61366860604471, 56.404525305162447, 4.4403302410703782e-1, 7.1490030578883907e-2, -4.9184559079790816e-3, -1.3912698949042046e-3, -6.8490613661884005e-5, 1.2394328562905297e-6, 1.7719847841480384e-6, 2.4889095220628068e-7,},
    {228.40683531269390, 60.056143904919826, 2.9583200718478960e-2, -1.5710838319490748e-1, -7.0017356811600801e-3, 3.3009615142224537e-3, 2.0318123852537664e-4, -6.5840216067828310e-5, -5.9077673352976155e-6, 1.3983942185303064e-6,},
  };

  private static final double owen_oma_coef[][] = new double[][] {
    {25.541291140949806, 2.377889511272162e-1, -3.7337334723142133e-1, 2.4579295485161534e-2, 4.3840999514263623e-3, -3.1126873333599556e-4, -9.8443045771748915e-6, -7.9403103080496923e-7, 1.0840116743893556e-9, 9.2865105216887919e-9,},
    {24.429357654237926, -9.5205745947740161e-1, 8.6738296270534816e-2, 3.0061543426062955e-2, -4.1532480523019988e-3, -3.7920928393860939e-4, 3.5117012399609737e-5, 4.6811877283079217e-6, -8.1836046585546861e-8, -6.1803706664211173e-8,},
    {23.450465062489337, -9.7259278279739817e-2, 1.1082286925130981e-2, -3.1469883339372219e-2, -1.0041906996819648e-4, 5.6455168475133958e-4, -8.4403910211030209e-6, -3.8269157371098435e-6, 3.1422585261198437e-7, 9.3481729116773404e-9,},
    {22.581778052947806, -8.7069701538602037e-1, -9.8140710050197307e-2, 2.6025931340678079e-2, 4.8165322168786755e-3, -1.906558772193363e-4, -4.6838759635421777e-5, -1.6608525315998471e-6, -3.2347811293516124e-8, 2.8104728109642000e-9,},
    {21.518861835737142, 2.0494789509441385e-1, 3.5193604846503161e-1, 1.5305977982348925e-2, -7.5015367726336455e-3, -4.0322553186065610e-4, 1.0655320434844041e-4, 7.1792339586935752e-6, -1.603874697543020e-6, -1.613563462813512e-7,},
  };

  private static final double owen_chia_coef[][] = new double[][] {
    {8.2378850337329404e-1, -3.7443109739678667, 4.0143936898854026e-1, 8.1822830214590811e-2, -8.5978790792656293e-3, -2.8350488448426132e-5, -4.2474671728156727e-5, -1.6214840884656678e-6, 7.8560442001953050e-7, -1.032016641696707e-8,},
    {-2.1726062070318606, 7.8470515033132925e-1, 4.4044931004195718e-1, -8.0671247169971653e-2, -8.9672662444325007e-3, 9.2248978383109719e-4, 1.5143472266372874e-4, -1.6387009056475679e-6, -2.4405558979328144e-6, -1.0148113464009015e-7,},
    {-4.8518673570735556e-1, 1.0016737299946743e-1, -4.7074888613099918e-1, -5.8604054305076092e-3, 1.4300208240553435e-2, -6.7127991650300028e-5, -1.3703764889645475e-4, 9.0505213684444634e-6, 6.0368690647808607e-7, -2.2135404747652171e-7,},
    {-2.0950740076326087, -9.4447359463206877e-1, 4.0940512860493755e-1, 1.0261699700263508e-1, -5.3133241571955160e-3, -1.6634631550720911e-3, -5.9477519536647907e-5, 2.9651387319208926e-6, 1.6434499452070584e-6, 2.3720647656961084e-7,},
    {6.3315163285678715e-1, 3.5241082918420464, 2.1223076605364606e-1, -1.5648122502767368e-1, -9.1964075390801980e-3, 3.3896161239812411e-3, 2.1485178626085787e-4, -6.6261759864793735e-5, -5.9257969712852667e-6, 1.3918759086160525e-6,},
  };

  private static final double owen_t0s[] = new double[] {
    -3392455.5, -470455.5, 2451544.5, 5373544.5, 8295544.5, };

  /** get_owen_t0_icof() of swephlib.c: the index of the coefficients; t0 is owen_t0s[icof] */
  private static int get_owen_icof(double tjd) {
    int j = 0;
    for (int i = 1; i < 5; i++) {
      if (!(tjd < (owen_t0s[i - 1] + owen_t0s[i]) / 2)) {
        j++;
      }
    }
    return j;
  }

  /** the Chebyshev polynomials both Owen series are summed over */
  private static double[] owen_k(double tjd, int icof) {
    final double k[] = new double[10], tau[] = new double[10];
    tau[0] = 0;
    tau[1] = (tjd - owen_t0s[icof]) / 36525.0 / 40.0;
    for (int i = 2; i <= 9; i++) {
      tau[i] = tau[1] * tau[i - 1];
    }
    k[0] = 1;
    k[1] = tau[1];
    k[2] = 2 * tau[2] - 1;
    k[3] = 4 * tau[3] - 3 * tau[1];
    k[4] = 8 * tau[4] - 8 * tau[2] + 1;
    k[5] = 16 * tau[5] - 20 * tau[3] + 5 * tau[1];
    k[6] = 32 * tau[6] - 48 * tau[4] + 18 * tau[2] - 1;
    k[7] = 64 * tau[7] - 112 * tau[5] + 56 * tau[3] - 7 * tau[1];
    k[8] = 128 * tau[8] - 256 * tau[6] + 160 * tau[4] - 32 * tau[2] + 1;
    k[9] = 256 * tau[9] - 576 * tau[7] + 432 * tau[5] - 120 * tau[3] + 9 * tau[1];
    return k;
  }

  /* precession matrix Owen 1990 */
  private static void owen_pre_matrix(double tjd, double rp[], int iflag) {
    double eps0, chia = 0, psia = 0, oma = 0;
    double coseps0, sineps0, coschia, sinchia, cospsia, sinpsia, cosoma, sinoma;
    final int icof = get_owen_icof(tjd);
    final double k[] = owen_k(tjd, icof);
    for (int i = 0; i < 10; i++) {
      psia += (k[i] * owen_psia_coef[icof][i]);
      oma  += (k[i] * owen_oma_coef[icof][i]);
      chia += (k[i] * owen_chia_coef[icof][i]);
    }
    if ((iflag & (SweConst.SEFLG_JPLHOR | SweConst.SEFLG_JPLHOR_APPROX)) != 0) {
      /*
       * In comparison with JPL Horizons we have an almost constant offset
       * almost constant offset in ecl. longitude of about -0.000019 deg.
       * We fix this as follows: */
      psia += -0.000018560;
    }
    eps0 = 84381.448 / 3600.0;
    eps0 *= SwissData.DEGTORAD;
    psia *= SwissData.DEGTORAD;
    chia *= SwissData.DEGTORAD;
    oma *= SwissData.DEGTORAD;
    coseps0 = SMath.cos(eps0);
    sineps0 = SMath.sin(eps0);
    coschia = SMath.cos(chia);
    sinchia = SMath.sin(chia);
    cospsia = SMath.cos(psia);
    sinpsia = SMath.sin(psia);
    cosoma = SMath.cos(oma);
    sinoma = SMath.sin(oma);
    rp[0] = coschia * cospsia + sinchia * cosoma * sinpsia;
    rp[1] = (-coschia * sinpsia + sinchia * cosoma * cospsia) * coseps0 + sinchia * sinoma * sineps0;
    rp[2] = (-coschia * sinpsia + sinchia * cosoma * cospsia) * sineps0 - sinchia * sinoma * coseps0;
    rp[3] = -sinchia * cospsia + coschia * cosoma * sinpsia;
    rp[4] = (sinchia * sinpsia + coschia * cosoma * cospsia) * coseps0 + coschia * sinoma * sineps0;
    rp[5] = (sinchia * sinpsia + coschia * cosoma * cospsia) * sineps0 - coschia * sinoma * coseps0;
    rp[6] = sinoma * sinpsia;
    rp[7] = sinoma * cospsia * coseps0 - cosoma * sineps0;
    rp[8] = sinoma * cospsia * sineps0 + cosoma * coseps0;
  }

  /** the obliquity of Owen 1990 in degrees (named 1986 in swephlib.c) */
  private static double epsiln_owen_1986(double tjd) {
    double eps = 0;
    final int icof = get_owen_icof(tjd);
    final double k[] = owen_k(tjd, icof);
    for (int i = 0; i < 10; i++) {
      eps += (k[i] * owen_eps0_coef[icof][i]);
    }
    return eps;
  }

  /**
   * JPL Horizons' own method is asked for: always with SEFLG_JPLHOR, with SEFLG_JPLHOR_APPROX
   * in mode SEMOD_JPLHORA_3 before 20-jan-1962. The same lines open swi_epsiln(),
   * swi_precess() and calc_nutation() of swephlib.c.
   */
  private static boolean is_jplhor(double J, int iflag, int jplhora_model) {
    return (iflag & SweConst.SEFLG_JPLHOR) != 0
        || ((iflag & SweConst.SEFLG_JPLHOR_APPROX) != 0
            && jplhora_model == SweConst.SEMOD_JPLHORA_3
            && J <= HORIZONS_TJD0_DPSI_DEPS_IAU1980);
  }

  double swi_epsiln(double J, int iflag) {
    double T, eps;
    double tofs, dofs, t0, t1;
    int prec_model = swed.astro_models[SweConst.SE_MODEL_PREC_LONGTERM];
    int prec_model_short = swed.astro_models[SweConst.SE_MODEL_PREC_SHORTTERM];
    int jplhora_model = swed.astro_models[SweConst.SE_MODEL_JPLHORA_MODE];
    if (prec_model == 0) prec_model = SweConst.SEMOD_PREC_DEFAULT;
    if (prec_model_short == 0) prec_model_short = SweConst.SEMOD_PREC_DEFAULT_SHORT;
    if (jplhora_model == 0) jplhora_model = SweConst.SEMOD_JPLHORA_DEFAULT;
    T = (J - 2451545.0)/36525.0;
    if (is_jplhor(J, iflag, jplhora_model)) {
      if (J > 2378131.5 && J < 2525323.5) { // between 1.1.1799 and 1.1.2202
        eps = (((1.813e-3*T-5.9e-4)*T-46.8150)*T+84381.448)*SwissData.DEGTORAD/3600;
      } else {
        eps = epsiln_owen_1986(J);
        eps *= SwissData.DEGTORAD;
      }
    } else if ((iflag & SweConst.SEFLG_JPLHOR_APPROX) != 0 && jplhora_model == SweConst.SEMOD_JPLHORA_2) {
      eps = (((1.813e-3*T-5.9e-4)*T-46.8150)*T+84381.448)*SwissData.DEGTORAD/3600;
    } else if (prec_model_short == SweConst.SEMOD_PREC_IAU_1976 && SMath.abs(T) <= PREC_IAU_1976_CTIES ) {
      eps = (((1.813e-3*T-5.9e-4)*T-46.8150)*T+84381.448)*SwissData.DEGTORAD/3600;
    } else if (prec_model == SweConst.SEMOD_PREC_IAU_1976) {
      eps = (((1.813e-3*T-5.9e-4)*T-46.8150)*T+84381.448)*SwissData.DEGTORAD/3600;
    } else if (prec_model_short == SweConst.SEMOD_PREC_IAU_2000 && SMath.abs(T) <= PREC_IAU_2000_CTIES ) {
      eps = (((1.813e-3*T-5.9e-4)*T-46.84024)*T+84381.406)*SwissData.DEGTORAD/3600;
    } else if (prec_model == SweConst.SEMOD_PREC_IAU_2000) {
      eps = (((1.813e-3*T-5.9e-4)*T-46.84024)*T+84381.406)*SwissData.DEGTORAD/3600;
    } else if (prec_model_short == SweConst.SEMOD_PREC_IAU_2006 && SMath.abs(T) <= PREC_IAU_2006_CTIES) {
      eps =  (((((-4.34e-8 * T -5.76e-7) * T +2.0034e-3) * T -1.831e-4) * T -46.836769) * T + 84381.406) * SwissData.DEGTORAD / 3600.0; 
    } else if (prec_model == SweConst.SEMOD_PREC_IAU_2006) {
      eps =  (((((-4.34e-8 * T -5.76e-7) * T +2.0034e-3) * T -1.831e-4) * T -46.836769) * T + 84381.406) * SwissData.DEGTORAD / 3600.0; 
    } else if (prec_model == SweConst.SEMOD_PREC_NEWCOMB) {
      double Tn = (J - 2396758.0)/36525.0;
      eps = (0.0017 * Tn * Tn * Tn - 0.0085 * Tn * Tn - 46.837 * Tn + 84451.68) * SwissData.DEGTORAD / 3600.0;
    } else if (prec_model == SweConst.SEMOD_PREC_BRETAGNON_2003) {
      eps =  ((((((-3e-11 * T - 2.48e-8) * T -5.23e-7) * T +1.99911e-3) * T -1.667e-4) * T -46.836051) * T + 84381.40880) * SwissData.DEGTORAD / 3600.0;/* */
    } else if (prec_model == SweConst.SEMOD_PREC_SIMON_1994) {
      eps =  (((((2.5e-8 * T -5.1e-7) * T +1.9989e-3) * T -1.52e-4) * T -46.80927) * T + 84381.412) * SwissData.DEGTORAD / 3600.0;/* */
    } else if (prec_model == SweConst.SEMOD_PREC_WILLIAMS_1994) {
      eps =  ((((-1.0e-6 * T +2.0e-3) * T -1.74e-4) * T -46.833960) * T + 84381.409) * SwissData.DEGTORAD / 3600.0;/* */
    } else if (prec_model == SweConst.SEMOD_PREC_LASKAR_1986 || prec_model == SweConst.SEMOD_PREC_WILL_EPS_LASK) {
      T /= 10.0;
      eps = ((((((((( 2.45e-10*T + 5.79e-9)*T + 2.787e-7)*T
      + 7.12e-7)*T - 3.905e-5)*T - 2.4967e-3)*T
      - 5.138e-3)*T + 1.99925)*T - 0.0155)*T - 468.093)*T
      + 84381.448;
      eps *= SwissData.DEGTORAD/3600.0;
    } else if (prec_model == SweConst.SEMOD_PREC_OWEN_1990) {
      eps = epsiln_owen_1986(J);
      eps *= SwissData.DEGTORAD;
    } else { /* SEMOD_PREC_VONDRAK_2011 */
      double[] ar_eps = new double[1];
      swi_ldp_peps(J, null, ar_eps);
      eps = ar_eps[0];
      if ((iflag & SweConst.SEFLG_JPLHOR_APPROX) != 0 && jplhora_model != SweConst.SEMOD_JPLHORA_2) {
        tofs = (J - DCOR_EPS_JPL_TJD0) / 365.25;
        dofs = OFFSET_EPS_JPLHORIZONS;
        if (tofs < 0) {
	  tofs = 0;
	  dofs = dcor_eps_jpl[0];
        } else if (tofs >= NDCOR_EPS_JPL - 1) {
	  tofs = NDCOR_EPS_JPL;
	  dofs = dcor_eps_jpl[NDCOR_EPS_JPL - 1];
        } else {
	  t0 = (int) tofs;
	  t1 = t0 + 1;
	  dofs = dcor_eps_jpl[(int)t0];
	  dofs = (tofs - t0) * (dcor_eps_jpl[(int)t0] - dcor_eps_jpl[(int)t1]) + dcor_eps_jpl[(int)t0];
        }
        dofs /= (1000.0 * 3600.0);
        eps += dofs * SwissData.DEGTORAD;
      }
    }
    return(eps);
  }

  /* Precession of the equinox and ecliptic
   * from epoch Julian date J to or from J2000.0
   *
   * Original program by Steve Moshier.
   * Changes in program structure and implementation of IAU 2003 (P03) and
   * Vondrak 2011 by Dieter Koch.
   * 
   * SEMOD_PREC_VONDRAK_2011 1
   * J. Vondrk, N. Capitaine, and P. Wallace, "New precession expressions,
   * valid for long time intervals", A&A 534, A22 (2011)
   * 
   * SEMOD_PREC_IAU_2006 0
   * N. Capitaine, P.T. Wallace, and J. Chapront, "Expressions for IAU 2000
   * precession quantities", 2003, A&A 412, 567-568 (2003).
   * This is a "short" term model, that can be combined with other models
   *
   * SEMOD_PREC_WILLIAMS_1994 0
   * James G. Williams, "Contributions to the Earth's obliquity rate,
   * precession, and nutation,"  Astron. J. 108, 711-724 (1994).
   *
   * SEMOD_PREC_SIMON_1994 0
   * J. L. Simon, P. Bretagnon, J. Chapront, M. Chapront-Touze', G. Francou,
   * and J. Laskar, "Numerical Expressions for precession formulae and
   * mean elements for the Moon and the planets," Astronomy and Astrophysics
   * 282, 663-683 (1994).
   *
   * SEMOD_PREC_IAU_1976 0
   * IAU Coefficients are from:
   * J. H. Lieske, T. Lederle, W. Fricke, and B. Morando,
   * "Expressions for the Precession Quantities Based upon the IAU
   * (1976) System of Astronomical Constants,"  Astronomy and
   * Astrophysics 58, 1-16 (1977).
   * This is a "short" term model, that can be combined with other models
   *
   * SEMOD_PREC_LASKAR_1986 0
   * Newer formulas that cover a much longer time span are from:
   * J. Laskar, "Secular terms of classical planetary theories
   * using the results of general theory," Astronomy and Astrophysics
   * 157, 59070 (1986).
   *
   * See also:
   * P. Bretagnon and G. Francou, "Planetary theories in rectangular
   * and spherical variables. VSOP87 solutions," Astronomy and
   * Astrophysics 202, 309-315 (1988).
   *
   * Bretagnon and Francou's expansions for the node and inclination
   * of the ecliptic were derived from Laskar's data but were truncated
   * after the term in T**6. I have recomputed these expansions from
   * Laskar's data, retaining powers up to T**10 in the result.
   *
   */

  private int precess_1(double[] R, double J, int direction, int prec_method) {
    return precess_1(R, 0, J, direction, prec_method);
  }
  private static int precess_1(double[] R, int rOffs, double J, int direction, int prec_method) {
    double T, Z = 0, z = 0, TH = 0;
    int i;
    double x[] = new double[3];
    double sinth, costh, sinZ, cosZ, sinz, cosz, A, B;
    if( J == SwephData.J2000 ) {
      return(0);
    }
    T = (J - SwephData.J2000)/36525.0;
    if (prec_method == SweConst.SEMOD_PREC_IAU_1976) {
      Z =  (( 0.017998*T + 0.30188)*T + 2306.2181)*T*SwissData.DEGTORAD/3600;
      z =  (( 0.018203*T + 1.09468)*T + 2306.2181)*T*SwissData.DEGTORAD/3600;
      TH = ((-0.041833*T - 0.42665)*T + 2004.3109)*T*SwissData.DEGTORAD/3600;
    } else if (prec_method == SweConst.SEMOD_PREC_IAU_2000) {
      /* AA 2006 B28:*/
      Z =  (((((- 0.0000002*T - 0.0000327)*T + 0.0179663)*T + 0.3019015)*T + 2306.0809506)*T + 2.5976176)*SwissData.DEGTORAD/3600;
      z =  (((((- 0.0000003*T - 0.000047)*T + 0.0182237)*T + 1.0947790)*T + 2306.0803226)*T - 2.5976176)*SwissData.DEGTORAD/3600;
      TH = ((((-0.0000001*T - 0.0000601)*T - 0.0418251)*T - 0.4269353)*T + 2004.1917476)*T*SwissData.DEGTORAD/3600;
    } else if (prec_method == SweConst.SEMOD_PREC_IAU_2006) {
      T = (J - SwephData.J2000)/36525.0;
      Z =  (((((- 0.0000003173*T - 0.000005971)*T + 0.01801828)*T + 0.2988499)*T + 2306.083227)*T + 2.650545)*SwissData.DEGTORAD/3600;
      z =  (((((- 0.0000002904*T - 0.000028596)*T + 0.01826837)*T + 1.0927348)*T + 2306.077181)*T - 2.650545)*SwissData.DEGTORAD/3600;
      TH = ((((-0.00000011274*T - 0.000007089)*T - 0.04182264)*T - 0.4294934)*T + 2004.191903)*T*SwissData.DEGTORAD/3600;
    } else if (prec_method == SweConst.SEMOD_PREC_BRETAGNON_2003) {
      Z =  ((((((-0.00000000013*T - 0.0000003040)*T - 0.000005708)*T + 0.01801752)*T + 0.3023262)*T + 2306.080472)*T + 2.72767)*SwissData.DEGTORAD/3600;
      z =  ((((((-0.00000000005*T - 0.0000002486)*T - 0.000028276)*T + 0.01826676)*T + 1.0956768)*T + 2306.076070)*T - 2.72767)*SwissData.DEGTORAD/3600;
      TH = ((((((0.000000000009*T + 0.00000000036)*T -0.0000001127)*T - 0.000007291)*T - 0.04182364)*T - 0.4266980)*T + 2004.190936)*T*SwissData.DEGTORAD/3600;
    } else if (prec_method == SweConst.SEMOD_PREC_NEWCOMB) {
      // Newcomb according to Kinoshita 1975, as swephlib.c 2.10.03 (its "#if 1" variant);
      // needed by the ayanamsa precession correction of Fagan, Raman, Krishnamurti, ...
      final double mills = 365242.198782; // trop. millennia
      final double t1 = (SwephData.J2000 - SwephData.B1850) / mills;
      final double t2 = (J - SwephData.B1850) / mills;
      final double Tn = t2 - t1;
      final double T2 = Tn * Tn, T3 = T2 * Tn;
      final double Z1 = 23035.5548 + 139.720 * t1 + 0.069 * t1 * t1;
      Z = Z1 * Tn + (30.242 - 0.269 * t1) * T2 + 17.996 * T3;
      z = Z1 * Tn + (109.478 - 0.387 * t1) * T2 + 18.324 * T3;
      TH = (20051.125 - 85.294 * t1 - 0.365 * t1 * t1) * Tn + (-42.647 - 0.365 * t1) * T2 - 41.802 * T3;
      Z *= (SwissData.DEGTORAD/3600.0);
      z *= (SwissData.DEGTORAD/3600.0);
      TH *= (SwissData.DEGTORAD/3600.0);
    } else {
      return 0;
    }
    sinth = SMath.sin(TH);
    costh = SMath.cos(TH);
    sinZ = SMath.sin(Z);
    cosZ = SMath.cos(Z);
    sinz = SMath.sin(z);
    cosz = SMath.cos(z);
    A = cosZ*costh;
    B = sinZ*costh;
    if( direction < 0 ) { /* From J2000.0 to J */
      x[0] =    (A*cosz - sinZ*sinz)*R[0+rOffs]
              - (B*cosz + cosZ*sinz)*R[1+rOffs]
                        - sinth*cosz*R[2+rOffs];
      x[1] =    (A*sinz + sinZ*cosz)*R[0+rOffs]
              - (B*sinz - cosZ*cosz)*R[1+rOffs]
                        - sinth*sinz*R[2+rOffs];
      x[2] =              cosZ*sinth*R[0+rOffs]
                        - sinZ*sinth*R[1+rOffs]
                        + costh*R[2+rOffs];
    } else { /* From J to J2000.0 */
      x[0] =    (A*cosz - sinZ*sinz)*R[0+rOffs]
              + (A*sinz + sinZ*cosz)*R[1+rOffs]
                        + cosZ*sinth*R[2+rOffs];
      x[1] =  - (B*cosz + cosZ*sinz)*R[0+rOffs]
              - (B*sinz - cosZ*cosz)*R[1+rOffs]
                        - sinZ*sinth*R[2+rOffs];
      x[2] =            - sinth*cosz*R[0+rOffs]
                        - sinth*sinz*R[1+rOffs]
                        + costh*R[2+rOffs];
    }
    for( i=0; i<3; i++ )
      R[i+rOffs] = x[i];
    return(0);
  }

  /* In WILLIAMS and SIMON, Laskar's terms of order higher than t^4
     have been retained, because Simon et al mention that the solution
     is the same except for the lower order terms.  */

  /* SEMOD_PREC_WILLIAMS_1994 */
  private final double pAcof_williams[] = new double[] {
   -8.66e-10, -4.759e-8, 2.424e-7, 1.3095e-5, 1.7451e-4, -1.8055e-3,
   -0.235316, 0.076, 110.5407, 50287.70000 };
  private final double nodecof_williams[] = new double[] {
    6.6402e-16, -2.69151e-15, -1.547021e-12, 7.521313e-12, 1.9e-10, 
    -3.54e-9, -1.8103e-7,  1.26e-7,  7.436169e-5,
    -0.04207794833,  3.052115282424};
  private final double inclcof_williams[] = new double[] {
    1.2147e-16, 7.3759e-17, -8.26287e-14, 2.503410e-13, 2.4650839e-11, 
    -5.4000441e-11, 1.32115526e-9, -6.012e-7, -1.62442e-5,
    0.00227850649, 0.0 };

  /* SEMOD_PREC_SIMON_1994 */
  /* Precession coefficients from Simon et al: */
  private final double pAcof_simon[] = new double[] {
    -8.66e-10, -4.759e-8, 2.424e-7, 1.3095e-5, 1.7451e-4, -1.8055e-3,
    -0.235316, 0.07732, 111.2022, 50288.200 };
  private final double nodecof_simon[] = new double[] {
    6.6402e-16, -2.69151e-15, -1.547021e-12, 7.521313e-12, 1.9e-10, 
    -3.54e-9, -1.8103e-7, 2.579e-8, 7.4379679e-5,
    -0.0420782900, 3.0521126906};
  private final double inclcof_simon[] = new double[] {
    1.2147e-16, 7.3759e-17, -8.26287e-14, 2.503410e-13, 2.4650839e-11, 
    -5.4000441e-11, 1.32115526e-9, -5.99908e-7, -1.624383e-5,
    0.002278492868, 0.0 };

  /* SEMOD_PREC_LASKAR_1986 */
  /* Precession coefficients taken from Laskar's paper: */
  private final double pAcof_laskar[] = new double[] {
    -8.66e-10, -4.759e-8, 2.424e-7, 1.3095e-5, 1.7451e-4, -1.8055e-3,
    -0.235316, 0.07732, 111.1971, 50290.966 };
  /* Node and inclination of the earth's orbit computed from
   * Laskar's data as done in Bretagnon and Francou's paper.
   * Units are radians.
   */
  private final double nodecof_laskar[] = new double[] {
    6.6402e-16, -2.69151e-15, -1.547021e-12, 7.521313e-12, 6.3190131e-10, 
    -3.48388152e-9, -1.813065896e-7, 2.75036225e-8, 7.4394531426e-5,
    -0.042078604317, 3.052112654975 };
  private final double inclcof_laskar[] = new double[] {
    1.2147e-16, 7.3759e-17, -8.26287e-14, 2.503410e-13, 2.4650839e-11, 
    -5.4000441e-11, 1.32115526e-9, -5.998737027e-7, -1.6242797091e-5,
    0.002278495537, 0.0 };

  private int precess_2(double[] R, double J, int iflag, int direction, int prec_method) {
    return precess_2(R, 0, J, iflag, direction, prec_method);
  }
  private int precess_2(double[] R, int rOffs, double J, int iflag, int direction, int prec_method) {
    int i;
    double T, z;
    double eps, sineps, coseps;
    double x[] = new double[3];
    // double *p; Pointer to double[], using pn to point to index in array instead
int pn = 0;
    double A, B, pA, W;
    double pAcof[] = null, inclcof[] = null, nodecof[] = null;
    if( J == SwephData.J2000 ) 
      return(0);
    if (prec_method == SweConst.SEMOD_PREC_LASKAR_1986) {
      pAcof = pAcof_laskar;
      nodecof = nodecof_laskar;
      inclcof = inclcof_laskar;
    } else if (prec_method == SweConst.SEMOD_PREC_SIMON_1994) {
      pAcof = pAcof_simon;
      nodecof = nodecof_simon;
      inclcof = inclcof_simon;
    } else if (prec_method == SweConst.SEMOD_PREC_WILLIAMS_1994) {
      pAcof = pAcof_williams;
      nodecof = nodecof_williams;
      inclcof = inclcof_williams;
    } else {	/* default, to satisfy compiler */
      pAcof = pAcof_laskar;
      nodecof = nodecof_laskar;
      inclcof = inclcof_laskar;
    }
    T = (J - SwephData.J2000)/36525.0;
    /* Implementation by elementary rotations using Laskar's expansions.
     * First rotate about the x axis from the initial equator
     * to the ecliptic. (The input is equatorial.)
     */
    if( direction == 1 ) {
      eps = swi_epsiln(J, iflag); /* To J2000 */
    } else {
      eps = swi_epsiln(SwephData.J2000, iflag); /* From J2000 */
    }
    sineps = SMath.sin(eps);
    coseps = SMath.cos(eps);
    x[0] = R[0+rOffs];
    z = coseps*R[1+rOffs] + sineps*R[2+rOffs];
    x[2] = -sineps*R[1+rOffs] + coseps*R[2+rOffs];
    x[1] = z;
    /* Precession in longitude */
    T /= 10.0; /* thousands of years */
    pn=0; //p = pAcof;
    pA = pAcof[pn]; pn++;
    for( i=0; i<9; i++ ) {
      pA = pA * T + pAcof[pn]; pn++;
    }
    pA *= SwissData.DEGTORAD/3600 * T;
    /* Node of the moving ecliptic on the J2000 ecliptic.
     */
    pn=0; // p = nodecof;
    W = nodecof[pn]; pn++;
    for( i=0; i<10; i++ ) {
      W = W * T + nodecof[pn]; pn++;
    }
    /* Rotate about z axis to the node.
     */
    if( direction == 1 ) {
      z = W + pA;
    } else {
      z = W;
    }
    B = SMath.cos(z);
    A = SMath.sin(z);
    z = B * x[0] + A * x[1];
    x[1] = -A * x[0] + B * x[1];
    x[0] = z;
    /* Rotate about new x axis by the inclination of the moving
     * ecliptic on the J2000 ecliptic.
     */
    pn=0; // p = inclcof;
    z = inclcof[pn]; pn++;
    for( i=0; i<10; i++ ) {
      z = z * T + inclcof[pn]; pn++;
    }
    if( direction == 1 ) {
      z = -z;
    }
    B = SMath.cos(z);
    A = SMath.sin(z);
    z = B * x[1] + A * x[2];
    x[2] = -A * x[1] + B * x[2];
    x[1] = z;
    /* Rotate about new z axis back from the node.
     */
    if( direction == 1 ) {
      z = -W;
    } else {
      z = -W - pA;
    }
    B = SMath.cos(z);
    A = SMath.sin(z);
    z = B * x[0] + A * x[1];
    x[1] = -A * x[0] + B * x[1];
    x[0] = z;
    /* Rotate about x axis to final equator.
     */
    if( direction == 1 ) {
      eps = swi_epsiln(SwephData.J2000, iflag);
    } else {
      eps = swi_epsiln(J, iflag);
    }
    sineps = SMath.sin(eps);
    coseps = SMath.cos(eps);
    z = coseps * x[1] - sineps * x[2];
    x[2] = sineps * x[1] + coseps * x[2];
    x[1] = z;
    for( i=0; i<3; i++ )
      R[i+rOffs] = x[i];
    return(0);
  }

  private static int precess_3(double R[], int rOffs, double J, int direction, int iflag, int prec_meth) {
    double x[] = new double[3], pmat[] = new double[9];
    int i, j;
    if( J == SwephData.J2000 ) 
      return(0);
    if (prec_meth == SweConst.SEMOD_PREC_OWEN_1990)
      owen_pre_matrix(J, pmat, iflag);
    else
      pre_pmat(J, pmat);
    if (direction == -1) {
      for (i = 0, j = 0; i <= 2; i++, j = i * 3) {
        x[i] = R[0+rOffs] *  pmat[j + 0] +
	        R[1+rOffs] * pmat[j + 1] +
	      R[2+rOffs] * pmat[j + 2];
      }
    } else {
      for (i = 0, j = 0; i <= 2; i++, j = i * 3) {
        x[i] = R[0+rOffs] * pmat[i + 0] +
	        R[1+rOffs] * pmat[i + 3] +
	        R[2+rOffs] * pmat[i + 6];
      }
    }
    for (i = 0; i < 3; i++)
      R[i+rOffs] = x[i];
    return(0);
  }

  /* Subroutine arguments:
   *
   * R = rectangular equatorial coordinate vector to be precessed.
   *     The result is written back into the input vector.
   * J = Julian date
   * direction =
   *      Precess from J to J2000: direction = 1
   *      Precess from J2000 to J: direction = -1
   * Note that if you want to precess from J1 to J2, you would
   * first go from J1 to J2000, then call the program again
   * to go from J2000 to J2.
   */
  int swi_precess(double R[], double J, int iflag, int direction ) {
    return swi_precess(R, 0, J, iflag, direction);
  }
  int swi_precess(double R[], int rOffs, double J, int iflag, int direction ) {
    double T = (J - SwephData.J2000)/36525.0;
    int prec_model = swed.astro_models[SweConst.SE_MODEL_PREC_LONGTERM];
    int prec_model_short = swed.astro_models[SweConst.SE_MODEL_PREC_SHORTTERM];
    int jplhora_model = swed.astro_models[SweConst.SE_MODEL_JPLHORA_MODE];
    if (prec_model == 0) prec_model = SweConst.SEMOD_PREC_DEFAULT;
    if (prec_model_short == 0) prec_model_short = SweConst.SEMOD_PREC_DEFAULT_SHORT;
    if (jplhora_model == 0) jplhora_model = SweConst.SEMOD_JPLHORA_DEFAULT;
    /* JPL Horizons uses precession IAU 1976 and nutation IAU 1980 plus
     * some correction to nutation, arriving at extremely high precision */
    if (is_jplhor(J, iflag, jplhora_model)) {
      if (J > 2378131.5 && J < 2525323.5) { // between 1.1.1799 and 1.1.2202
        return precess_1(R, rOffs, J, direction, SweConst.SEMOD_PREC_IAU_1976);
      } else {
        return precess_3(R, rOffs, J, direction, iflag, SweConst.SEMOD_PREC_OWEN_1990);
      }
    /* Use IAU 1976 formula for a few centuries.  */
    } else if (prec_model_short == SweConst.SEMOD_PREC_IAU_1976 && SMath.abs(T) <= PREC_IAU_1976_CTIES) {
      return precess_1(R, rOffs, J, direction, SweConst.SEMOD_PREC_IAU_1976);
    } else if (prec_model == SweConst.SEMOD_PREC_IAU_1976) {
      return precess_1(R, rOffs, J, direction, SweConst.SEMOD_PREC_IAU_1976);
    /* Use IAU 2000 formula for a few centuries.  */
    } else if (prec_model_short == SweConst.SEMOD_PREC_IAU_2000 && SMath.abs(T) <= PREC_IAU_2000_CTIES) {
      return precess_1(R, rOffs, J, direction, SweConst.SEMOD_PREC_IAU_2000);
    } else if (prec_model == SweConst.SEMOD_PREC_IAU_2000) {
      return precess_1(R, rOffs, J, direction, SweConst.SEMOD_PREC_IAU_2000);
    /* Use IAU 2006 formula for a few centuries.  */
    } else if (prec_model_short == SweConst.SEMOD_PREC_IAU_2006 && SMath.abs(T) <= PREC_IAU_2006_CTIES) {
      return precess_1(R, rOffs, J, direction, SweConst.SEMOD_PREC_IAU_2006);
    } else if (prec_model == SweConst.SEMOD_PREC_IAU_2006) {
      return precess_1(R, rOffs, J, direction, SweConst.SEMOD_PREC_IAU_2006);
    } else if (prec_model == SweConst.SEMOD_PREC_BRETAGNON_2003) {
      return precess_1(R, rOffs, J, direction, SweConst.SEMOD_PREC_BRETAGNON_2003);
    } else if (prec_model == SweConst.SEMOD_PREC_NEWCOMB) {
      return precess_1(R, rOffs, J, direction, SweConst.SEMOD_PREC_NEWCOMB);
    } else if (prec_model == SweConst.SEMOD_PREC_LASKAR_1986) {
      return precess_2(R, rOffs, J, iflag, direction, SweConst.SEMOD_PREC_LASKAR_1986);
    } else if (prec_model == SweConst.SEMOD_PREC_SIMON_1994) {
      return precess_2(R, rOffs, J, iflag, direction, SweConst.SEMOD_PREC_SIMON_1994);
    } else if (prec_model == SweConst.SEMOD_PREC_WILLIAMS_1994 || prec_model == SweConst.SEMOD_PREC_WILL_EPS_LASK) {
      return precess_2(R, rOffs, J, iflag, direction, SweConst.SEMOD_PREC_WILLIAMS_1994);
    } else if (prec_model == SweConst.SEMOD_PREC_OWEN_1990) {
      return precess_3(R, rOffs, J, direction, iflag, SweConst.SEMOD_PREC_OWEN_1990);
    } else { /* SEMOD_PREC_VONDRAK_2011 */
      return precess_3(R, rOffs, J, direction, iflag, SweConst.SEMOD_PREC_VONDRAK_2011);
    }
  }

  /* Nutation in longitude and obliquity
   * computed at Julian date J.
   *
   * References:
   * "Summary of 1980 IAU Theory of Nutation (Final Report of the
   * IAU Working Group on Nutation)", P. K. Seidelmann et al., in
   * Transactions of the IAU Vol. XVIII A, Reports on Astronomy,
   * P. A. Wayman, ed.; D. Reidel Pub. Co., 1982.
   *
   * "Nutation and the Earth's Rotation",
   * I.A.U. Symposium No. 78, May, 1977, page 256.
   * I.A.U., 1980.
   *
   * Woolard, E.W., "A redevelopment of the theory of nutation",
   * The Astronomical Journal, 58, 1-3 (1953).
   *
   * This program implements all of the 1980 IAU nutation series.
   * Results checked at 100 points against the 1986 AA; all agreed.
   *
   *
   * - S. L. Moshier, November 1987
   *   October, 1992 - typo fixed in nutation matrix
   *
   * - D. Koch, November 1995: small changes in structure,
   *   Corrections to IAU 1980 Series added from Expl. Suppl. p. 116
   *
   * Each term in the expansion has a trigonometric
   * argument given by
   *   W = i*MM + j*MS + k*FF + l*DD + m*OM
   * where the variables are defined below.
   * The nutation in longitude is a sum of terms of the
   * form (a + bT) * sin(W). The terms for nutation in obliquity
   * are of the form (c + dT) * cos(W).  The coefficients
   * are arranged in the tabulation as follows:
   *
   * Coefficient:
   * i  j  k  l  m      a      b      c     d
   * 0, 0, 0, 0, 1, -171996, -1742, 92025, 89,
   * The first line of the table, above, is done separately
   * since two of the values do not fit into 16 bit integers.
   * The values a and c are arc seconds times 10000.  b and d
   * are arc seconds per Julian century times 100000.  i through m
   * are integers.  See the program for interpretation of MM, MS,
   * etc., which are mean orbital elements of the Sun and Moon.
   *
   * If terms with coefficient less than X are omitted, the peak
   * errors will be:
   *
   *   omit       error,            omit  error,
   *   a &lt;        longitude         c &lt;   obliquity
   * .0005"       .0100"          .0008"  .0094"
   * .0046        .0492           .0095   .0481
   * .0123        .0880           .0224   .0905
   * .0386        .1808           .0895   .1129
   */
  static final short ENDMARK=-99;
  static final short nt[] = {
    /* LS and OC are units of 0.0001"
     *LS2 and OC2 are units of 0.00001"
     *MM,MS,FF,DD,OM, LS, LS2,OC, OC2 */
     0, 0, 0, 0, 2,  2062,  2, -895,  5,
    -2, 0, 2, 0, 1,    46,  0,  -24,  0,
     2, 0,-2, 0, 0,    11,  0,    0,  0,
    -2, 0, 2, 0, 2,    -3,  0,    1,  0,
     1,-1, 0,-1, 0,    -3,  0,    0,  0,
     0,-2, 2,-2, 1,    -2,  0,    1,  0,
     2, 0,-2, 0, 1,     1,  0,    0,  0,
     0, 0, 2,-2, 2,-13187,-16, 5736,-31,
     0, 1, 0, 0, 0,  1426,-34,   54, -1,
     0, 1, 2,-2, 2,  -517, 12,  224, -6,
     0,-1, 2,-2, 2,   217, -5,  -95,  3,
     0, 0, 2,-2, 1,   129,  1,  -70,  0,
     2, 0, 0,-2, 0,    48,  0,    1,  0,
     0, 0, 2,-2, 0,   -22,  0,    0,  0,
     0, 2, 0, 0, 0,    17, -1,    0,  0,
     0, 1, 0, 0, 1,   -15,  0,    9,  0,
     0, 2, 2,-2, 2,   -16,  1,    7,  0,
     0,-1, 0, 0, 1,   -12,  0,    6,  0,
    -2, 0, 0, 2, 1,    -6,  0,    3,  0,
     0,-1, 2,-2, 1,    -5,  0,    3,  0,
     2, 0, 0,-2, 1,     4,  0,   -2,  0,
     0, 1, 2,-2, 1,     4,  0,   -2,  0,
     1, 0, 0,-1, 0,    -4,  0,    0,  0,
     2, 1, 0,-2, 0,     1,  0,    0,  0,
     0, 0,-2, 2, 1,     1,  0,    0,  0,
     0, 1,-2, 2, 0,    -1,  0,    0,  0,
     0, 1, 0, 0, 2,     1,  0,    0,  0,
    -1, 0, 0, 1, 1,     1,  0,    0,  0,
     0, 1, 2,-2, 0,    -1,  0,    0,  0,
     0, 0, 2, 0, 2, -2274, -2,  977, -5,
     1, 0, 0, 0, 0,   712,  1,   -7,  0,
     0, 0, 2, 0, 1,  -386, -4,  200,  0,
     1, 0, 2, 0, 2,  -301,  0,  129, -1,
     1, 0, 0,-2, 0,  -158,  0,   -1,  0,
    -1, 0, 2, 0, 2,   123,  0,  -53,  0,
     0, 0, 0, 2, 0,    63,  0,   -2,  0,
     1, 0, 0, 0, 1,    63,  1,  -33,  0,
    -1, 0, 0, 0, 1,   -58, -1,   32,  0,
    -1, 0, 2, 2, 2,   -59,  0,   26,  0,
     1, 0, 2, 0, 1,   -51,  0,   27,  0,
     0, 0, 2, 2, 2,   -38,  0,   16,  0,
     2, 0, 0, 0, 0,    29,  0,   -1,  0,
     1, 0, 2,-2, 2,    29,  0,  -12,  0,
     2, 0, 2, 0, 2,   -31,  0,   13,  0,
     0, 0, 2, 0, 0,    26,  0,   -1,  0,
    -1, 0, 2, 0, 1,    21,  0,  -10,  0,
    -1, 0, 0, 2, 1,    16,  0,   -8,  0,
     1, 0, 0,-2, 1,   -13,  0,    7,  0,
    -1, 0, 2, 2, 1,   -10,  0,    5,  0,
     1, 1, 0,-2, 0,    -7,  0,    0,  0,
     0, 1, 2, 0, 2,     7,  0,   -3,  0,
     0,-1, 2, 0, 2,    -7,  0,    3,  0,
     1, 0, 2, 2, 2,    -8,  0,    3,  0,
     1, 0, 0, 2, 0,     6,  0,    0,  0,
     2, 0, 2,-2, 2,     6,  0,   -3,  0,
     0, 0, 0, 2, 1,    -6,  0,    3,  0,
     0, 0, 2, 2, 1,    -7,  0,    3,  0,
     1, 0, 2,-2, 1,     6,  0,   -3,  0,
     0, 0, 0,-2, 1,    -5,  0,    3,  0,
     1,-1, 0, 0, 0,     5,  0,    0,  0,
     2, 0, 2, 0, 1,    -5,  0,    3,  0,
     0, 1, 0,-2, 0,    -4,  0,    0,  0,
     1, 0,-2, 0, 0,     4,  0,    0,  0,
     0, 0, 0, 1, 0,    -4,  0,    0,  0,
     1, 1, 0, 0, 0,    -3,  0,    0,  0,
     1, 0, 2, 0, 0,     3,  0,    0,  0,
     1,-1, 2, 0, 2,    -3,  0,    1,  0,
    -1,-1, 2, 2, 2,    -3,  0,    1,  0,
    -2, 0, 0, 0, 1,    -2,  0,    1,  0,
     3, 0, 2, 0, 2,    -3,  0,    1,  0,
     0,-1, 2, 2, 2,    -3,  0,    1,  0,
     1, 1, 2, 0, 2,     2,  0,   -1,  0,
    -1, 0, 2,-2, 1,    -2,  0,    1,  0,
     2, 0, 0, 0, 1,     2,  0,   -1,  0,
     1, 0, 0, 0, 2,    -2,  0,    1,  0,
     3, 0, 0, 0, 0,     2,  0,    0,  0,
     0, 0, 2, 1, 2,     2,  0,   -1,  0,
    -1, 0, 0, 0, 2,     1,  0,   -1,  0,

     1, 0, 0,-4, 0,    -1,  0,    0,  0,
    -2, 0, 2, 2, 2,     1,  0,   -1,  0,
    -1, 0, 2, 4, 2,    -2,  0,    1,  0,
     2, 0, 0,-4, 0,    -1,  0,    0,  0,
     1, 1, 2,-2, 2,     1,  0,   -1,  0,
     1, 0, 2, 2, 1,    -1,  0,    1,  0,
    -2, 0, 2, 4, 2,    -1,  0,    1,  0,
    -1, 0, 4, 0, 2,     1,  0,    0,  0,
     1,-1, 0,-2, 0,     1,  0,    0,  0,
     2, 0, 2,-2, 1,     1,  0,   -1,  0,
     2, 0, 2, 2, 2,    -1,  0,    0,  0,
     1, 0, 0, 2, 1,    -1,  0,    0,  0,
     0, 0, 4,-2, 2,     1,  0,    0,  0,
     3, 0, 2,-2, 2,     1,  0,    0,  0,
     1, 0, 2,-2, 0,    -1,  0,    0,  0,
     0, 1, 2, 0, 1,     1,  0,    0,  0,
    -1,-1, 0, 2, 1,     1,  0,    0,  0,
     0, 0,-2, 0, 1,    -1,  0,    0,  0,
     0, 0, 2,-1, 2,    -1,  0,    0,  0,
     0, 1, 0, 2, 0,    -1,  0,    0,  0,
     1, 0,-2,-2, 0,    -1,  0,    0,  0,
     0,-1, 2, 0, 1,    -1,  0,    0,  0,
     1, 1, 0,-2, 1,    -1,  0,    0,  0,
     1, 0,-2, 2, 0,    -1,  0,    0,  0,
     2, 0, 0, 2, 0,     1,  0,    0,  0,
     0, 0, 2, 4, 2,    -1,  0,    0,  0,
     0, 1, 0, 1, 0,     1,  0,    0,  0,
  /*#if NUT_CORR_1987  switch is handled in function swi_nutation_iau1980() */
    /* corrections to IAU 1980 nutation series by Herring 1987
     *             in 0.00001" !!!
     *              LS      OC      */
     101, 0, 0, 0, 1,-725, 0, 213, 0,
     101, 1, 0, 0, 0, 523, 0, 208, 0,
     101, 0, 2,-2, 2, 102, 0, -41, 0,
     101, 0, 2, 0, 2, -81, 0,  32, 0,
    /*              LC      OS !!!  */
     102, 0, 0, 0, 1, 417, 0, 224, 0,
     102, 1, 0, 0, 0,  61, 0, -24, 0,
     102, 0, 2,-2, 2,-118, 0, -47, 0,
  /*#endif*/
     ENDMARK,
  };

  private int swi_nutation_iau1980(double J, double nutlo[]) {
    /* arrays to hold sines and cosines of multiple angles */
    double ss[][]=new double[5][8];
    double cc[][]=new double[5][8];
    double arg;
    double args[]=new double[5];
    double f, g, T, T2;
    double MM, MS, FF, DD, OM;
    double cu, su, cv, sv, sw, s;
    double C, D;
    int i, j, k, k1, m, n;
    int ns[]=new int[5];
    int pn;
    int nut_model = swed.astro_models[SweConst.SE_MODEL_NUT];
    if (nut_model == 0) nut_model = SweConst.SEMOD_NUT_DEFAULT;
    /* Julian centuries from 2000 January 1.5,
     * barycentric dynamical time
     */
    T = (J - 2451545.0) / 36525.0;
    T2 = T * T;
    /* Fundamental arguments in the FK5 reference system.
     * The coefficients, originally given to 0.001",
     * are converted here to degrees.
     */
    /* longitude of the mean ascending node of the lunar orbit
     * on the ecliptic, measured from the mean equinox of date
     */
    OM = -6962890.539 * T + 450160.280 + (0.008 * T + 7.455) * T2;
    OM = swe_degnorm(OM/3600) * SwissData.DEGTORAD;
    /* mean longitude of the Sun minus the
     * mean longitude of the Sun's perigee
     */
    MS = 129596581.224 * T + 1287099.804 - (0.012 * T + 0.577) * T2;
    MS = swe_degnorm(MS/3600) * SwissData.DEGTORAD;
    /* mean longitude of the Moon minus the
     * mean longitude of the Moon's perigee
     */
    MM = 1717915922.633 * T + 485866.733 + (0.064 * T + 31.310) * T2;
    MM = swe_degnorm(MM/3600) * SwissData.DEGTORAD;
    /* mean longitude of the Moon minus the
     * mean longitude of the Moon's node
     */
    FF = 1739527263.137 * T + 335778.877 + (0.011 * T - 13.257) * T2;
    FF = swe_degnorm(FF/3600) * SwissData.DEGTORAD;
    /* mean elongation of the Moon from the Sun.
     */
    DD = 1602961601.328 * T + 1072261.307 + (0.019 * T - 6.891) * T2;
    DD = swe_degnorm(DD/3600) * SwissData.DEGTORAD;
    args[0] = MM;
    ns[0] = 3;
    args[1] = MS;
    ns[1] = 2;
    args[2] = FF;
    ns[2] = 4;
    args[3] = DD;
    ns[3] = 4;
    args[4] = OM;
    ns[4] = 2;
    /* Calculate sin( i*MM ), etc. for needed multiple angles
     */
    for (k = 0; k <= 4; k++) {
      arg = args[k];
      n = ns[k];
      su = SMath.sin(arg);
      cu = SMath.cos(arg);
      ss[k][0] = su;                      /* sin(L) */
      cc[k][0] = cu;                      /* cos(L) */
      sv = 2.0*su*cu;
      cv = cu*cu - su*su;
      ss[k][1] = sv;                      /* sin(2L) */
      cc[k][1] = cv;
      for( i=2; i<n; i++ ) {
        s =  su*cv + cu*sv;
        cv = cu*cv - su*sv;
        sv = s;
        ss[k][i] = sv;            /* sin( i+1 L ) */
        cc[k][i] = cv;
      }
    }
    /* first terms, not in table: */
    C = (-0.01742*T - 17.1996)*ss[4][0];  /* sin(OM) */
    D = ( 0.00089*T +  9.2025)*cc[4][0];  /* cos(OM) */
    for(pn = 0; nt[pn] != ENDMARK; pn += 9) {
      if (nut_model != SweConst.SEMOD_NUT_IAU_CORR_1987 && (nt[pn] == 101 || nt[pn] == 102))
        continue;
      /* argument of sine and cosine */
      k1 = 0;
      cv = 0.0;
      sv = 0.0;
      for( m=0; m<5; m++ ) {
        j = nt[pn+m];
        if (j > 100) {
          j = 0; /* p[0] is a flag */
        }
        if( j!=0 ) {
          k = j;
          if( j < 0 ) {
            k = -k;
          }
          su = ss[m][k-1]; /* sin(k*angle) */
          if( j < 0 ) {
            su = -su;
          }
          cu = cc[m][k-1];
          if( k1 == 0 ) { /* set first angle */
            sv = su;
            cv = cu;
            k1 = 1;
          }
          else {          /* combine angles */
            sw = su*cv + cu*sv;
            cv = cu*cv - su*sv;
            sv = sw;
          }
        }
      }
      /* longitude coefficient, in 0.0001" */
      f  = nt[pn+5] * 0.0001;
      if( nt[pn+6] != 0 ) {
        f += 0.00001 * T * nt[pn+6];
      }
      /* obliquity coefficient, in 0.0001" */
      g = nt[pn+7] * 0.0001;
      if( nt[pn+8] != 0 ) {
        g += 0.00001 * T * nt[pn+8];
      }
      if (nt[pn] >= 100) {    /* coefficients in 0.00001" */
        f *= 0.1;
        g *= 0.1;
      }
      /* accumulate the terms */
      if (nt[pn] != 102) {
        C += f * sv;
        D += g * cv;
      }
      else {              /* cos for nutl and sin for nuto */
        C += f * cv;
        D += g * sv;
      }
    }
    /* Save answers, expressed in radians */
    nutlo[0] = SwissData.DEGTORAD * C / 3600.0;
    nutlo[1] = SwissData.DEGTORAD * D / 3600.0;
  /*  nutlo[0] += (-0.071590 / 3600.0) * SwissData.DEGTORAD;
    nutlo[1] += (-0.008000 / 3600.0) * SwissData.DEGTORAD;*/
  /* nutlo[0] += (-0.047878 / 3600.0) * SwissData.DEGTORAD;
    nutlo[1] += (-0.004035 / 3600.0) * SwissData.DEGTORAD;*/
    return(0);
  }

  /* Nutation IAU 2000A model
   * (MHB2000 luni-solar and planetary nutation, without free core nutation)
   *
   * Function returns nutation in longitude and obliquity in radians with
   * respect to the equinox of date. For the obliquity of the ecliptic
   * the calculation of Lieske & al. (1977) must be used.
   *
   * The precision in recent years is about 0.001 arc seconds.
   *
   * The calculation includes luni-solar and planetary nutation.
   * Free core nutation, which cannot be predicted, is omitted,
   * the error being of the order of a few 0.0001 arc seconds.
   *
   * References:
   *
   * Capitaine, N., Wallace, P.T., Chapront, J., A & A 432, 366 (2005).
   *
   * Chapront, J., Chapront-Touze, M. & Francou, G., A & A 387, 700 (2002).
   *
   * Lieske, J.H., Lederle, T., Fricke, W. & Morando, B., "Expressions
   * for the precession quantities based upon the IAU (1976) System of
   * Astronomical Constants", A & A 58, 1-16 (1977).
   *
   * Mathews, P.M., Herring, T.A., Buffet, B.A., "Modeling of nutation
   * and precession   New nutation series for nonrigid Earth and
   * insights into the Earth's interior", J.Geophys.Res., 107, B4,
   * 2002.
   *
   * Simon, J.-L., Bretagnon, P., Chapront, J., Chapront-Touze, M.,
   * Francou, G., Laskar, J., A & A 282, 663-683 (1994).
   *
   * Souchay, J., Loysel, B., Kinoshita, H., Folgueira, M., A & A Supp.
   * Ser. 135, 111 (1999).
   *
   * Wallace, P.T., "Software for Implementing the IAU 2000
   * Resolutions", in IERS Workshop 5.1 (2002).
   *
   * Nutation IAU 2000A series in:
   * Kaplan, G.H., United States Naval Observatory Circular No. 179 (Oct. 2005)
   * aa.usno.navy.mil/publications/docs/Circular_179.html
   *
   * MHB2000 code at
   * - ftp://maia.usno.navy.mil/conv2000/chapter5/IAU2000A.
   * - http://www.iau-sofa.rl.ac.uk/2005_0901/Downloads.html
   */
  private int swi_nutation_iau2000ab(double J, double nutlo[]) {
    int i, j, k, inls;
    double M, SM, F, D, OM;
    double AL, ALSU, AF, AD, AOM, APA;
    double ALME, ALVE, ALEA, ALMA, ALJU, ALSA, ALUR, ALNE;
    double darg, sinarg, cosarg;
    double dpsi = 0, deps = 0;
    double T = (J - SwephData.J2000 ) / 36525.0;
    int nut_model = swed.astro_models[SweConst.SE_MODEL_NUT];
    if (nut_model == 0) nut_model = SweConst.SEMOD_NUT_DEFAULT;
    /* luni-solar nutation */
    /* Fundamental arguments, Simon & al. (1994) */
    /* Mean anomaly of the Moon. */
    M  = swe_degnorm(( 485868.249036 +
                T*( 1717915923.2178 +
                T*(         31.8792 +
                T*(          0.051635 +
                T*(        - 0.00024470 ))))) / 3600.0) * SwissData.DEGTORAD;
    /* Mean anomaly of the Sun */
    SM = swe_degnorm((1287104.79305 +
                T*(  129596581.0481 +
                T*(        - 0.5532 +
                T*(          0.000136 +
                T*(        - 0.00001149 ))))) / 3600.0) * SwissData.DEGTORAD;
    /* Mean argument of the latitude of the Moon. */
    F   = swe_degnorm(( 335779.526232 +
                T*( 1739527262.8478 +
                T*(       - 12.7512 +
                T*(       -  0.001037 +
                T*(          0.00000417 ))))) / 3600.0) * SwissData.DEGTORAD;
    /* Mean elongation of the Moon from the Sun. */
    D   = swe_degnorm((1072260.70369 +
                T*( 1602961601.2090 +
                T*(        - 6.3706 +
                T*(          0.006593 +
                T*(        - 0.00003169 ))))) / 3600.0) * SwissData.DEGTORAD;
    /* Mean longitude of the ascending node of the Moon. */
    OM  = swe_degnorm(( 450160.398036 +
                T*(  - 6962890.5431 +
                T*(          7.4722 +
                T*(          0.007702 +
                T*(        - 0.00005939 ))))) / 3600.0) * SwissData.DEGTORAD;
    /* luni-solar nutation series, in reverse order, starting with small terms */
    if (nut_model == SweConst.SEMOD_NUT_IAU_2000B)
      inls = Swenut2000a.NLS_2000B;
    else
      inls = Swenut2000a.NLS;
    for (i = inls - 1; i >= 0; i--) {
      j = i * 5;
      darg = swe_radnorm((double) Swenut2000aNls.nls[j + 0] * M  +
                         (double) Swenut2000aNls.nls[j + 1] * SM +
                         (double) Swenut2000aNls.nls[j + 2] * F   +
                         (double) Swenut2000aNls.nls[j + 3] * D   +
                         (double) Swenut2000aNls.nls[j + 4] * OM);
      sinarg = SMath.sin(darg);
      cosarg = SMath.cos(darg);
      k = i * 6;
      dpsi += (Swenut2000a_cls.cls[k+0] + Swenut2000a_cls.cls[k+1] * T) * sinarg + Swenut2000a_cls.cls[k+2] * cosarg;
      deps += (Swenut2000a_cls.cls[k+3] + Swenut2000a_cls.cls[k+4] * T) * cosarg + Swenut2000a_cls.cls[k+5] * sinarg;
    }
    nutlo[0] = dpsi * Swenut2000a.O1MAS2DEG;
    nutlo[1] = deps * Swenut2000a.O1MAS2DEG;
    if (nut_model == SweConst.SEMOD_NUT_IAU_2000A) {
      /* planetary nutation
       * note: The MHB2000 code computes the luni-solar and planetary nutation
       * in different routines, using slightly different Delaunay
       * arguments in the two cases.  This behaviour is faithfully
       * reproduced here.  Use of the Simon et al. expressions for both
       * cases leads to negligible changes, well below 0.1 microarcsecond.*/
      /* Mean anomaly of the Moon.*/
      AL = swe_radnorm(2.35555598 + 8328.6914269554 * T);
      /* Mean anomaly of the Sun.*/
      ALSU = swe_radnorm(6.24006013 + 628.301955 * T);
      /* Mean argument of the latitude of the Moon. */
      AF = swe_radnorm(1.627905234 + 8433.466158131 * T);
      /* Mean elongation of the Moon from the Sun. */
      AD = swe_radnorm(5.198466741 + 7771.3771468121 * T);
      /* Mean longitude of the ascending node of the Moon. */
      AOM = swe_radnorm(2.18243920 - 33.757045 * T);
      /* Planetary longitudes, Mercury through Neptune (Souchay et al. 1999). */
      ALME = swe_radnorm(4.402608842 + 2608.7903141574 * T);
      ALVE = swe_radnorm(3.176146697 + 1021.3285546211 * T);
      ALEA = swe_radnorm(1.753470314 +  628.3075849991 * T);
      ALMA = swe_radnorm(6.203480913 +  334.0612426700 * T);
      ALJU = swe_radnorm(0.599546497 +   52.9690962641 * T);
      ALSA = swe_radnorm(0.874016757 +   21.3299104960 * T);
      ALUR = swe_radnorm(5.481293871 +    7.4781598567 * T);
      ALNE = swe_radnorm(5.321159000 +    3.8127774000 * T);
      /* General accumulated precession in longitude. */
      APA = (0.02438175 + 0.00000538691 * T) * T;
      /* planetary nutation series (in reverse order).*/
      dpsi = 0;
      deps = 0;
      for (i = Swenut2000a.NPL - 1; i >= 0; i--) {
        j = i * 14;
        darg = swe_radnorm((double) Swenut2000a_npl.npl[j + 0] * AL   +
            (double) Swenut2000a_npl.npl[j + 1] * ALSU +
            (double) Swenut2000a_npl.npl[j + 2] * AF   +
            (double) Swenut2000a_npl.npl[j + 3] * AD   +
            (double) Swenut2000a_npl.npl[j + 4] * AOM  +
            (double) Swenut2000a_npl.npl[j + 5] * ALME +
            (double) Swenut2000a_npl.npl[j + 6] * ALVE +
            (double) Swenut2000a_npl.npl[j + 7] * ALEA +
            (double) Swenut2000a_npl.npl[j + 8] * ALMA +
            (double) Swenut2000a_npl.npl[j + 9] * ALJU +
            (double) Swenut2000a_npl.npl[j +10] * ALSA +
            (double) Swenut2000a_npl.npl[j +11] * ALUR +
            (double) Swenut2000a_npl.npl[j +12] * ALNE +
            (double) Swenut2000a_npl.npl[j +13] * APA);
        k = i * 4;
        sinarg = SMath.sin(darg);
        cosarg = SMath.cos(darg);
        dpsi += (double) Swenut2000a.icpl[k+0] * sinarg + (double) Swenut2000a.icpl[k+1] * cosarg;
        deps += (double) Swenut2000a.icpl[k+2] * sinarg + (double) Swenut2000a.icpl[k+3] * cosarg;
      }
      nutlo[0] += dpsi * Swenut2000a.O1MAS2DEG;
      nutlo[1] += deps * Swenut2000a.O1MAS2DEG;
      /* changes required by adoption of P03 precession
       * according to Capitaine et al. A & A 412, 366 (2005) = IAU 2006 */
      dpsi = -8.1 * SMath.sin(OM) - 0.6 * SMath.sin(2 * F - 2 * D + 2 * OM);
      dpsi += T * (47.8 * SMath.sin(OM) + 3.7 * SMath.sin(2 * F - 2 * D + 2 * OM) + 0.6 * SMath.sin(2 * F + 2 * OM) - 0.6 * SMath.sin(2 * OM));
      deps = T * (-25.6 * SMath.cos(OM) - 1.6 * SMath.cos(2 * F - 2 * D + 2 * OM));
      nutlo[0] += dpsi / (3600.0 * 1000000.0);
      nutlo[1] += deps / (3600.0 * 1000000.0);
    } /* NUT_IAU_2000A */ // Well, the C #define is a constant here
    nutlo[0] *= SwissData.DEGTORAD;
    nutlo[1] *= SwissData.DEGTORAD;
    return 0;
  }

  private static final  double bessel(double v[], int n, double t) {
    int i, iy, k;
    double ans, p, B, d[] = new double[6];
    if (t <= 0) {
      ans = v[0]; 
//      goto done;
      return ans;
    } 
    if (t >= n - 1) {
      ans = v[n - 1]; 
//      goto done;
      return ans;
    }
    p = SMath.floor(t);
    iy = (int) t;
    /* Zeroth order estimate is value at start of year */
    ans = v[iy];
    k = iy + 1;
    if (k >= n)
//      goto done;
      return ans;
    /* The fraction of tabulation interval */
    p = t - p;
    ans += p * (v[k] - v[iy]);
    if( (iy - 1 < 0) || (iy + 2 >= n) )
//      goto done; /* can't do second differences */
      return ans;
    /* Make table of first differences */
    k = iy - 2;
    for (i = 0; i < 5; i++) {
      if((k < 0) || (k + 1 >= n)) 
        d[i] = 0;
      else
        d[i] = v[k+1] - v[k];
      k += 1;
    }
    /* Compute second differences */
    for (i = 0; i < 4; i++ )
      d[i] = d[i+1] - d[i];
    B = 0.25 * p * (p - 1.0);
    ans += B * (d[1] + d[2]);
    if (iy + 2 >= n)
//      goto done;
      return ans;
    /* Compute third differences */
    for (i = 0; i < 3; i++ )
      d[i] = d[i + 1] - d[i];
    B = 2.0 * B / 3.0;
    ans += (p - 0.5) * B * d[1];
    if ((iy - 2 < 0) || (iy + 3 > n))
//      goto done;
      return ans;
    /* Compute fourth differences */
    for (i = 0; i < 2; i++)
      d[i] = d[i + 1] - d[i];
    B = 0.125 * B * (p + 1.0) * (p - 2.0);
    ans += B * (d[0] + d[1]);
//done:
    return ans;
  }

  /**
   * Nutation. With swe_set_interpolate_nut() it is interpolated between three dates in 1-day
   * steps; the maximum error is about 3 mas (swi_nutation() in swephlib.c).
   */
  int swi_nutation(double tjd, int iflag, double nutlo[]) {
    if (!swed.do_interpolate_nut)
      return calc_nutation(tjd, iflag, nutlo);
    final Interpol ip = swed.interpol;
    if (tjd < ip.tjd_nut2 && tjd > ip.tjd_nut0) {
      /* precalculated data points available */
      final double dx = (tjd - ip.tjd_nut0) - 1.0;
      nutlo[0] = quadratic_intp(ip.nut_dpsi0, ip.nut_dpsi1, ip.nut_dpsi2, dx);
      nutlo[1] = quadratic_intp(ip.nut_deps0, ip.nut_deps1, ip.nut_deps2, dx);
      return SweConst.OK;
    }
    final double[] dnut = new double[2];
    ip.tjd_nut0 = tjd - 1.0; /* one day earlier */
    ip.tjd_nut2 = tjd + 1.0; /* one day later */
    int retc = calc_nutation(ip.tjd_nut0, iflag, dnut);
    if (retc == SweConst.ERR) return SweConst.ERR;
    ip.nut_dpsi0 = dnut[0];
    ip.nut_deps0 = dnut[1];
    retc = calc_nutation(ip.tjd_nut2, iflag, dnut);
    if (retc == SweConst.ERR) return SweConst.ERR;
    ip.nut_dpsi2 = dnut[0];
    ip.nut_deps2 = dnut[1];
    retc = calc_nutation(tjd, iflag, nutlo);
    if (retc == SweConst.ERR) return SweConst.ERR;
    ip.nut_dpsi1 = nutlo[0];
    ip.nut_deps1 = nutlo[1];
    return retc;
  }

  private static double quadratic_intp(double ym, double y0, double yp, double x) {
    final double b = (yp - ym) / 2.0;
    final double a = (yp + ym) / 2.0 - y0;
    return a * x * x + b * x + y0;
  }

  /**
   * calc_nutation_woolard() of swephlib.c: the nutation of Woolard 1953, the one that goes with
   * the Newcomb precession (SE_SIDBIT_PREC_ORIG). C truncates with (long), 64 bits on LP64; the
   * Windows DLL's 32-bit long overflows for |t| beyond 162 centuries from 1900, where this and
   * the DLL part.
   */
  private static void calc_nutation_woolard(double J, double nutlo[]) {
    double ls, ld;       /* sun's mean longitude, moon's mean longitude */
    double ms, md;       /* sun's mean anomaly, moon's mean anomaly */
    double nm;           /* longitude of moon's ascending node */
    double t, t2;        /* number of Julian centuries of 36525 days since Jan 0.5 1900 */
    double tls, tnm, tld;  /* twice above */
    double a, b;
    double dpsi, deps;
    double mjd = J - SwephData.J1900;
    t = mjd / 36525.;
    t2 = t * t;
    a = 100.0021358 * t;
    b = 360. * (a - (long) a);
    ls = 279.697 + .000303 * t2 + b;
    a = 1336.855231 * t;
    b = 360. * (a - (long) a);
    ld = 270.434 - .001133 * t2 + b;
    a = 99.99736056000026 * t;
    b = 360. * (a - (long) a);
    ms = 358.476 - .00015 * t2 + b;
    a = 13255523.59 * t;
    b = 360. * (a - (long) a);
    md = 296.105 + .009192 * t2 + b;
    a = 5.372616667 * t;
    b = 360. * (a - (long) a);
    nm = 259.183 + .002078 * t2 - b;
    /* convert to radian forms for use with trig functions. */
    tls = 2 * ls * SwissData.DEGTORAD;
    nm = nm * SwissData.DEGTORAD;
    tnm = 2 * nm;
    ms = ms * SwissData.DEGTORAD;
    tld = 2 * ld * SwissData.DEGTORAD;
    md = md * SwissData.DEGTORAD;
    /* find delta psi and eps, in arcseconds. */
    dpsi = (-17.2327-.01737*t)*SMath.sin(nm)+(-1.2729-.00013*t)*SMath.sin(tls)
           +.2088*SMath.sin(tnm)-.2037*SMath.sin(tld)+(.1261-.00031*t)*SMath.sin(ms)
           +.0675*SMath.sin(md)-(.0497-.00012*t)*SMath.sin(tls+ms)
           -.0342*SMath.sin(tld-nm)-.0261*SMath.sin(tld+md)+.0214*SMath.sin(tls-ms)
           -.0149*SMath.sin(tls-tld+md)+.0124*SMath.sin(tls-nm)+.0114*SMath.sin(tld-md);
    deps = (9.21+.00091*t)*SMath.cos(nm)+(.5522-.00029*t)*SMath.cos(tls)
           -.0904*SMath.cos(tnm)+.0884*SMath.cos(tld)+.0216*SMath.cos(tls+ms)
           +.0183*SMath.cos(tld-nm)+.0113*SMath.cos(tld+md)-.0093*SMath.cos(tls-ms)
           -.0066*SMath.cos(tls-nm);
    /* convert to radians. */
    dpsi = dpsi / 3600.0 * SwissData.DEGTORAD;
    deps = deps / 3600.0 * SwissData.DEGTORAD;
    nutlo[1] = deps;
    nutlo[0] = dpsi;
  }

  private int calc_nutation(double J, int iflag, double nutlo[]) {
    int n;
    double dpsi, deps, J2;
    int nut_model = swed.astro_models[SweConst.SE_MODEL_NUT];
    int jplhora_model = swed.astro_models[SweConst.SE_MODEL_JPLHORA_MODE];
    if (nut_model == 0) nut_model = SweConst.SEMOD_NUT_DEFAULT;
    if (jplhora_model == 0) jplhora_model = SweConst.SEMOD_JPLHORA_DEFAULT;
    if (is_jplhor(J, iflag, jplhora_model)) {
      swi_nutation_iau1980(J, nutlo);
      if ((iflag & SweConst.SEFLG_JPLHOR) != 0) {
        n = (int) (swed.eop_tjd_end - swed.eop_tjd_beg + 0.000001);
        J2 = J;
        if (J < swed.eop_tjd_beg_horizons)
          J2 = swed.eop_tjd_beg_horizons;
        dpsi = bessel(swed.dpsi, n + 1, J2 - swed.eop_tjd_beg);
        deps = bessel(swed.deps, n + 1, J2 - swed.eop_tjd_beg);
        nutlo[0] += dpsi / 3600.0 * SwissData.DEGTORAD;
        nutlo[1] += deps / 3600.0 * SwissData.DEGTORAD;
      } else {
        nutlo[0] += DPSI_IAU1980_TJD0 / 3600.0 * SwissData.DEGTORAD;
        nutlo[1] += DEPS_IAU1980_TJD0 / 3600.0 * SwissData.DEGTORAD;
      }
    } else if (nut_model == SweConst.SEMOD_NUT_IAU_1980 || nut_model == SweConst.SEMOD_NUT_IAU_CORR_1987) {
      swi_nutation_iau1980(J, nutlo);
    } else if (nut_model == SweConst.SEMOD_NUT_IAU_2000A || nut_model == SweConst.SEMOD_NUT_IAU_2000B) {
      swi_nutation_iau2000ab(J, nutlo);
      if ((iflag & SweConst.SEFLG_JPLHOR_APPROX) != 0 && jplhora_model == SweConst.SEMOD_JPLHORA_2) {
        nutlo[0] += -41.7750 / 3600.0 / 1000.0 * SwissData.DEGTORAD;
        nutlo[1] += -6.8192 / 3600.0 / 1000.0 * SwissData.DEGTORAD;
      }
    } else if (nut_model == SweConst.SEMOD_NUT_WOOLARD) {
      calc_nutation_woolard(J, nutlo);
    }
    return SweConst.OK;
  }

  static final double OFFSET_JPLHORIZONS = -52.3;
  static final double DCOR_RA_JPL_TJD0 = 2437846.5;
  static final int NDCOR_RA_JPL = 51;
  static final double dcor_ra_jpl[] = new double[] {
    -51.257, -51.103, -51.065, -51.503, -51.224, -50.796, -51.161, -51.181,
    -50.932, -51.064, -51.182, -51.386, -51.416, -51.428, -51.586, -51.766, -52.038, -52.370,
    -52.553, -52.397, -52.340, -52.676, -52.348, -51.964, -52.444, -52.364, -51.988, -52.212,
    -52.370, -52.523, -52.541, -52.496, -52.590, -52.629, -52.788, -53.014, -53.053, -52.902,
    -52.850, -53.087, -52.635, -52.185, -52.588, -52.292, -51.796, -51.961, -52.055, -52.134,
    -52.165, -52.141, -52.255,
  };

  private void swi_approx_jplhor(double x[], double tjd, int iflag, boolean backward) {
    double t0, t1;
    double t = (tjd - DCOR_RA_JPL_TJD0) / 365.25;
    double dofs = OFFSET_JPLHORIZONS;
    int jplhora_model = swed.astro_models[SweConst.SE_MODEL_JPLHORA_MODE];
    if (jplhora_model == 0) jplhora_model = SweConst.SEMOD_JPLHORA_DEFAULT;
    if ((iflag & SweConst.SEFLG_JPLHOR_APPROX) == 0)
      return;
    if (jplhora_model == SweConst.SEMOD_JPLHORA_2)
      return;
    if (t < 0) {
      t = 0;
      dofs = dcor_ra_jpl[0];
    } else if (t >= NDCOR_RA_JPL - 1) {
      t = NDCOR_RA_JPL;
      dofs = dcor_ra_jpl[NDCOR_RA_JPL - 1];
    } else {
      t0 = (int) t;
      t1 = t0 + 1;
      dofs = dcor_ra_jpl[(int)t0];
      dofs = (t - t0) * (dcor_ra_jpl[(int)t0] - dcor_ra_jpl[(int)t1]) + dcor_ra_jpl[(int)t0];
    }
    dofs /= (1000.0 * 3600.0);
    swi_cartpol(x, x);
    if (backward) 
      x[0] -= dofs * SwissData.DEGTORAD;
    else
      x[0] += dofs * SwissData.DEGTORAD;
    swi_polcart(x, x);
  }

  /* GCRS to J2000 */
  void swi_bias(double[] x, double tjd, int iflag, boolean backward) {
    double xx[]=new double[6], rb[][]=new double[3][3];
    int i;
    int bias_model = swed.astro_models[SweConst.SE_MODEL_BIAS];
    int jplhora_model = swed.astro_models[SweConst.SE_MODEL_JPLHORA_MODE];
    if (bias_model == 0) bias_model = SweConst.SEMOD_BIAS_DEFAULT;
    if (jplhora_model == 0) jplhora_model = SweConst.SEMOD_JPLHORA_DEFAULT;
    if (bias_model == SweConst.SEMOD_BIAS_NONE)
      return;
    if ((iflag & SweConst.SEFLG_JPLHOR_APPROX) != 0) {
      if (jplhora_model == SweConst.SEMOD_JPLHORA_2)
        return;
      if (jplhora_model == SweConst.SEMOD_JPLHORA_3 && tjd < DPSI_DEPS_IAU1980_TJD0_HORIZONS)
        return;
    }
/* #if FRAME_BIAS_IAU2006 * frame bias 2006 */
    if (bias_model == SweConst.SEMOD_BIAS_IAU2006) {
      rb[0][0] = +0.99999999999999412;
      rb[1][0] = -0.00000007078368961;
      rb[2][0] = +0.00000008056213978;
      rb[0][1] = +0.00000007078368695;
      rb[1][1] = +0.99999999999999700;
      rb[2][1] = +0.00000003306428553;
      rb[0][2] = -0.00000008056214212;
      rb[1][2] = -0.00000003306427981;
      rb[2][2] = +0.99999999999999634;
/* #else * frame bias 2000, makes no differentc in result */
    } else {
      rb[0][0] = +0.9999999999999942;
      rb[1][0] = -0.0000000707827974;
      rb[2][0] = +0.0000000805621715;
      rb[0][1] = +0.0000000707827948;
      rb[1][1] = +0.9999999999999969;
      rb[2][1] = +0.0000000330604145;
      rb[0][2] = -0.0000000805621738;
      rb[1][2] = -0.0000000330604088;
      rb[2][2] = +0.9999999999999962;
    }
/*#endif*/
    if (backward) {
      swi_approx_jplhor(x, tjd, iflag, true);
      for (i = 0; i <= 2; i++) {
        xx[i] = x[0] * rb[i][0] +
                x[1] * rb[i][1] +
                x[2] * rb[i][2];
        if ((iflag & SweConst.SEFLG_SPEED) != 0)
          xx[i+3] = x[3] * rb[i][0] +
                x[4] * rb[i][1] +
                x[5] * rb[i][2];
      }
    } else {
      for (i = 0; i <= 2; i++) {
        xx[i] = x[0] * rb[0][i] +
                x[1] * rb[1][i] +
                x[2] * rb[2][i];
        if ((iflag & SweConst.SEFLG_SPEED) != 0)
          xx[i+3] = x[3] * rb[0][i] +
                x[4] * rb[1][i] +
                x[5] * rb[2][i];
      }
      swi_approx_jplhor(xx, tjd, iflag, false);
    }
    for (i = 0; i <= 2; i++) x[i] = xx[i];
    if ((iflag & SweConst.SEFLG_SPEED) != 0) {
      for (i = 3; i <= 5; i++) x[i] = xx[i];
    }
  }

  /* GCRS to FK5 */
  static void swi_icrs2fk5(double[] x, int iflag, boolean backward) {
    double xx[]=new double[6], rb[][]=new double[3][3];
    int i;
    rb[0][0] = +0.9999999999999928;
    rb[0][1] = +0.0000001110223287;
    rb[0][2] = +0.0000000441180557;
    rb[1][0] = -0.0000001110223330;
    rb[1][1] = +0.9999999999999891;
    rb[1][2] = +0.0000000964779176;
    rb[2][0] = -0.0000000441180450;
    rb[2][1] = -0.0000000964779225;
    rb[2][2] = +0.9999999999999943;
    if (backward) {
      for (i = 0; i <= 2; i++) {
        xx[i] = x[0] * rb[i][0] +
                x[1] * rb[i][1] +
                x[2] * rb[i][2];
        if ((iflag & SweConst.SEFLG_SPEED) != 0)
          xx[i+3] = x[3] * rb[i][0] +
                x[4] * rb[i][1] +
                x[5] * rb[i][2];
      }
    } else {
      for (i = 0; i <= 2; i++) {
        xx[i] = x[0] * rb[0][i] +
                x[1] * rb[1][i] +
                x[2] * rb[2][i];
        if ((iflag & SweConst.SEFLG_SPEED) != 0)
          xx[i+3] = x[3] * rb[0][i] +
                x[4] * rb[1][i] +
                x[5] * rb[2][i];
      }
    }
    for (i = 0; i <= 5; i++) x[i] = xx[i];
  }

  /*
   * The time range of DE431 requires a new calculation of sidereal time that 
   * gives sensible results for the remote past and future.
   * The algorithm is based on the formula of the mean earth by Simon & alii,
   * "Precession formulae and mean elements for the Moon and the Planets",
   * A&A 282 (1994), p. 675/678.
   * The longitude of the mean earth relative to the mean equinox J2000
   * is calculated and then precessed to the equinox of date, using the
   * default precession model of the Swiss Ephmeris. Afte that,
   * sidereal time is derived.
   * The algoritm provides exact agreement for epoch 1 Jan. 2003 with the 
   * definition of sidereal time as given in the IERS Convention 2010.
   */
/* define SIDT_LTERM   TRUE
 if SIDT_LTERM*/
  // deltat = Delta T in days at tjd_ut (swephlib.c upstream 255717a, 2026-12-02)
  private double sidtime_long_term(double tjd_ut, double deltat, double eps, double nut) {
    double tsid = 0, tjd_et;
    double dlon, xs[] = new double[6], xobl[] = new double[6], dhour, nutlo[] = new double[2];
    double dlt = SwephData.AUNIT / SwephData.CLIGHT / 86400.0;
    double t, t2, t3;
    // eps and nut arrive in degrees, as swe_sidtime0() documents and every caller passes them
    // (swephlib.c 2.10.03 uses them as is). The 2.01.00 port converted them with RADTODEG a
    // second time, which scrambled the equation of the equinoxes outside 1850-2050: the
    // pure-Java lagna was 8"-240" off swetest there (fixed 2026-11-22).
    tjd_et = tjd_ut + deltat;
    t = (tjd_et - SwephData.J2000) / 365250.0;
    t2 = t * t; t3 = t * t2;
    /* mean longitude of earth J2000 */
    dlon = 100.46645683 + (1295977422.83429 * t - 2.04411 * t2 - 0.00523 * t3) / 3600.0;
    /* light time sun-earth */
    dlon = swe_degnorm(dlon - dlt * 360.0 / 365.2425);
    xs[0] = dlon * SwissData.DEGTORAD; xs[1] = 0; xs[2] = 1;
    /* to mean equator J2000, cartesian */
    xobl[0] = 23.45; xobl[1] = 23.45;
    xobl[1] = swi_epsiln(SwephData.J2000 + SweDate.swi_deltat_default(swed, SwephData.J2000), 0) * SwissData.RADTODEG;
    swi_polcart(xs, xs);
    swi_coortrf(xs, xs, -xobl[1] * SwissData.DEGTORAD);
    /* precess to mean equinox of date */
    swi_precess(xs, tjd_et, 0, -1);
    /* to mean equinox of date */
    xobl[1] = swi_epsiln(tjd_et, 0) * SwissData.RADTODEG;
    swi_nutation(tjd_et, 0, nutlo);
    xobl[0] = xobl[1] + nutlo[1] * SwissData.RADTODEG;
    xobl[2] = nutlo[0] * SwissData.RADTODEG;
    swi_coortrf(xs, xs, xobl[1] * SwissData.DEGTORAD);
    swi_cartpol(xs, xs);
    xs[0] *= SwissData.RADTODEG;
    dhour = ((tjd_ut - 0.5) % 1) * 360;
    /* mean to true (if nut != 0) */ 
    if (eps == 0)
      xs[0] += xobl[2] * SMath.cos(xobl[0] * SwissData.DEGTORAD);
    else
      xs[0] += nut * SMath.cos(eps * SwissData.DEGTORAD);
    /* add hour */
    xs[0] = swe_degnorm(xs[0] + dhour);
    tsid = xs[0] / 15;
    return tsid;
  }
/*#endif * SIDT_LTERM */

  /* ************************************************************
  cut the string s at any char in cutlist; put pointers to partial strings
  into cpos[0..n-1], return number of partial strings;
  if less than nmax fields are found, the first empty pointer is
  set to NULL.
  More than one character of cutlist in direct sequence count as one
  separator only! cut_str_any("word,,,word2",","..) cuts only two parts,
  cpos[0] = "word" and cpos[1] = "word2".
  If more than nmax fields are found, nmax is returned and the
  last field nmax-1 rmains un-cut.
  **************************************************************/
  /**
  * Cut the String s at any character in cutlist and put the resulting
  * Strings into String cpos[].
  * @param s The input string.
  * @param cutlist A String specifying all characters, where the input string
  * should be cut.
  * @param cpos Input and output paramater: a String[] containing maximum
  * 'nmax' Strings.
  * @param nmax The size of the cpos array. A relict from the C version...
  * @return Number of generated Strings
  */
  public static int swi_cutstr(String s, String cutlist, String cpos[], int nmax) {
////#ifdef TRACE0
//    Trace.level++;
//    Trace.log("SwissLib.swi_cutstr(String, String, String[], int)");
////#ifdef TRACE1
//    Trace.log("   s: " + s + "\n    cutlist: " + cutlist);
//    for(int z = 0; z < cpos.length; z++) {
//      Trace.log("   cpos[" + z + "]: " + cpos[z]);
//    }
//    Trace.log("   nmax: " + nmax);
////#endif /* TRACE1 */
////#endif /* TRACE0 */
    /* as in the C: an empty first field stays, a run of separators counts as one, the last of nmax
     * fields takes the rest, a nl or cr is like the end of the string, a backslash is nothing special */
    int n = 1, start = 0, i = 0;
    final int len = s.length();
    for (; i < len; i++) {
      if (cutlist.indexOf(s.charAt(i)) >= 0 && n < nmax) {
        cpos[n - 1] = s.substring(start, i);
        while (i + 1 < len && cutlist.indexOf(s.charAt(i + 1)) >= 0) {
          i++;
        }
        start = i + 1;
        n++;
        continue;
      }
      if (s.charAt(i) == '\n' || s.charAt(i) == '\r') {
        break;
      }
    }
    cpos[n - 1] = s.substring(Math.min(start, i), i);
    if (n < nmax) {
      cpos[n] = null;
    }
    return n;
  }       /* cutstr */

  /* Apparent Sidereal Time at Greenwich with equation of the equinoxes
   *  ERA-based expression for for Greenwich Sidereal Time (GST) based 
   *  on the IAU 2006 precession and IAU 2000A_R06 nutation 
   *  ftp://maia.usno.navy.mil/conv2010/chapter5/tab5.2e.txt
   *
   * returns sidereal time in hours.
   *
   * program returns sidereal hours since sidereal midnight
   * tjd          julian day UT
   * eps          obliquity of ecliptic, degrees
   * nut          nutation, degrees
   */
  /*  C'_{s,j})_i     C'_{c,j})_i */
  static final int SIDTNTERM = 33;
  private static final double[] stcf = new double[] {
    2640.96,-0.39,
    63.52,-0.02,
    11.75,0.01,
    11.21,0.01,
    -4.55,0.00,
    2.02,0.00,
    1.98,0.00,
    -1.72,0.00,
    -1.41,-0.01,
    -1.26,-0.01,
    -0.63,0.00,
    -0.63,0.00,
    0.46,0.00,
    0.45,0.00,
    0.36,0.00,
    -0.24,-0.12,
    0.32,0.00,
    0.28,0.00,
    0.27,0.00,
    0.26,0.00,
    -0.21,0.00,
    0.19,0.00,
    0.18,0.00,
    -0.10,0.05,
    0.15,0.00,
    -0.14,0.00,
    0.14,0.00,
    -0.14,0.00,
    0.14,0.00,
    0.13,0.00,
    -0.11,0.00,
    0.11,0.00,
    0.11,0.00,
  };
  static final int SIDTNARG = 14;
  /* l    l'   F    D   Om   L_Me L_Ve L_E  L_Ma L_J  L_Sa L_U  L_Ne p_A*/
  private static final int[] stfarg = new int[] {
     0,   0,   0,   0,   1,   0,   0,   0,   0,   0,   0,   0,   0,   0,
     0,   0,   0,   0,   2,   0,   0,   0,   0,   0,   0,   0,   0,   0,
     0,   0,   2,  -2,   3,   0,   0,   0,   0,   0,   0,   0,   0,   0,
     0,   0,   2,  -2,   1,   0,   0,   0,   0,   0,   0,   0,   0,   0,
     0,   0,   2,  -2,   2,   0,   0,   0,   0,   0,   0,   0,   0,   0,
     0,   0,   2,   0,   3,   0,   0,   0,   0,   0,   0,   0,   0,   0,
     0,   0,   2,   0,   1,   0,   0,   0,   0,   0,   0,   0,   0,   0,
     0,   0,   0,   0,   3,   0,   0,   0,   0,   0,   0,   0,   0,   0,
     0,   1,   0,   0,   1,   0,   0,   0,   0,   0,   0,   0,   0,   0,
     0,   1,   0,   0,  -1,   0,   0,   0,   0,   0,   0,   0,   0,   0,
     1,   0,   0,   0,  -1,   0,   0,   0,   0,   0,   0,   0,   0,   0,
     1,   0,   0,   0,   1,   0,   0,   0,   0,   0,   0,   0,   0,   0,
     0,   1,   2,  -2,   3,   0,   0,   0,   0,   0,   0,   0,   0,   0,
     0,   1,   2,  -2,   1,   0,   0,   0,   0,   0,   0,   0,   0,   0,
     0,   0,   4,  -4,   4,   0,   0,   0,   0,   0,   0,   0,   0,   0,
     0,   0,   1,  -1,   1,   0,  -8,  12,   0,   0,   0,   0,   0,   0,
     0,   0,   2,   0,   0,   0,   0,   0,   0,   0,   0,   0,   0,   0,
     0,   0,   2,   0,   2,   0,   0,   0,   0,   0,   0,   0,   0,   0,
     1,   0,   2,   0,   3,   0,   0,   0,   0,   0,   0,   0,   0,   0,
     1,   0,   2,   0,   1,   0,   0,   0,   0,   0,   0,   0,   0,   0,
     0,   0,   2,  -2,   0,   0,   0,   0,   0,   0,   0,   0,   0,   0,
     0,   1,  -2,   2,  -3,   0,   0,   0,   0,   0,   0,   0,   0,   0,
     0,   1,  -2,   2,  -1,   0,   0,   0,   0,   0,   0,   0,   0,   0,
     0,   0,   0,   0,   0,   0,   8, -13,   0,   0,   0,   0,   0,  -1,
     0,   0,   0,   2,   0,   0,   0,   0,   0,   0,   0,   0,   0,   0,
     2,   0,  -2,   0,  -1,   0,   0,   0,   0,   0,   0,   0,   0,   0,
     1,   0,   0,  -2,   1,   0,   0,   0,   0,   0,   0,   0,   0,   0,
     0,   1,   2,  -2,   2,   0,   0,   0,   0,   0,   0,   0,   0,   0,
     1,   0,   0,  -2,  -1,   0,   0,   0,   0,   0,   0,   0,   0,   0,
     0,   0,   4,  -2,   4,   0,   0,   0,   0,   0,   0,   0,   0,   0,
     0,   0,   2,  -2,   4,   0,   0,   0,   0,   0,   0,   0,   0,   0,
     1,   0,  -2,   0,  -3,   0,   0,   0,   0,   0,   0,   0,   0,   0,
     1,   0,  -2,   0,  -1,   0,   0,   0,   0,   0,   0,   0,   0,   0,
  };

  private static double sidtime_non_polynomial_part(double tt) {
    int i, j;
    double[] delm = new double[SIDTNARG];
    double dadd, darg;
    /* L Mean anomaly of the Moon.*/
    delm[0] = swe_radnorm(2.35555598 + 8328.6914269554 * tt);
    /* LSU Mean anomaly of the Sun.*/
    delm[1] = swe_radnorm(6.24006013 + 628.301955 * tt);
    /* F Mean argument of the latitude of the Moon. */
    delm[2] = swe_radnorm(1.627905234 + 8433.466158131 * tt);
    /* D Mean elongation of the Moon from the Sun. */
    delm[3] = swe_radnorm(5.198466741 + 7771.3771468121 * tt);
    /* OM Mean longitude of the ascending node of the Moon. */
    delm[4] = swe_radnorm(2.18243920 - 33.757045 * tt);
    /* Planetary longitudes, Mercury through Neptune (Souchay et al. 1999). 
     * LME, LVE, LEA, LMA, LJU, LSA, LUR, LNE */
    delm[5] = swe_radnorm(4.402608842 + 2608.7903141574 * tt);
    delm[6] = swe_radnorm(3.176146697 + 1021.3285546211 * tt);
    delm[7] = swe_radnorm(1.753470314 +  628.3075849991 * tt);
    delm[8] = swe_radnorm(6.203480913 +  334.0612426700 * tt);
    delm[9] = swe_radnorm(0.599546497 +   52.9690962641 * tt);
    delm[10] = swe_radnorm(0.874016757 +   21.3299104960 * tt);
    delm[11] = swe_radnorm(5.481293871 +    7.4781598567 * tt);
    delm[12] = swe_radnorm(5.321159000 +    3.8127774000 * tt);
    /* PA General accumulated precession in longitude. */
    delm[13] = (0.02438175 + 0.00000538691 * tt) * tt;
    dadd = -0.87 * SMath.sin(delm[4]) * tt;
    for (i = 0; i < SIDTNTERM; i++) {
      darg = 0;
      for (j = 0; j < SIDTNARG; j++) {
        darg += stfarg[i * SIDTNARG + j] * delm[j];
      }
      dadd += stcf[i * 2] * SMath.sin(darg) + stcf[i * 2 + 1] * SMath.cos(darg);
    }
    dadd /= (3600.0 * 1000000.0);
    return dadd;
  }

  /*#define SIDT_IERS_CONV_2010 TRUE*/
  /* sidtime_long_term() is not used between the following two dates */
  static final double SIDT_LTERM_T0 = 2396758.5;  /* 1 Jan 1850  */
  static final double SIDT_LTERM_T1 = 2469807.5;  /* 1 Jan 2050  */

  /* mean sidereal time in hours, ERA-based expression for Greenwich Sidereal
   * Time based on the IAU 2006 precession (IERS Conventions 2010), without
   * the equation of the equinoxes; deltat = Delta T in days at tjd */
  private static double sidtime_iers_mean(double tjd, double deltat) {
    double jdrel = tjd - SwephData.J2000;
    double tt = (tjd + deltat - SwephData.J2000) / 36525.0;
    double gmst = swe_degnorm((0.7790572732640 + 1.00273781191135448 * jdrel) * 360);
    gmst += (0.014506 + tt * (4612.156534 +  tt * (1.3915817 + tt * (-0.00000044 + tt * (-0.000029956 + tt * -0.0000000368))))) / 3600.0;
    gmst = swe_degnorm(gmst + sidtime_non_polynomial_part(tt));
    return gmst / 15.0;
  }

  // The step that joins sidtime_long_term() to the short-term formula at T0 and T1, in hours.
  // Until upstream 255717a (2026-12-02) the constants 0.000378172 / 15 and 0.001385646 / 15,
  // fitted to an old Delta T: sidereal time jumped by -0.105" at 1850 and -1.875" at 2050.
  // Now computed at T0 / T1 from both expressions with the Delta T of the current model (not a
  // user-defined one) and the current precession models.
  // The cache is per thread, not per engine, exactly as the C statics are TLS: computing the
  // offset calls swi_nutation() at 1850/2050, and with swe_set_interpolate_nut(1) that moves the
  // nutation interpolation points, so a result depends on whether the offset was already cached.
  // A per-engine cache made a fresh SwissEph recompute it where the native library did not
  // (TropicalParityTest, Sun at 2300 topocentric: 1.2e-10 deg).
  // The 2.01.00 constants (0.032828635 / 15.0 and -0.065393299 / 15.0) matched the
  // double-converted eps/nut (fixed 2026-11-22).
  private static final class SidtLtermCache {
    final double[] dtSave = {-1e10, -1e10}, ofsSave = new double[2];
    final int[] precSave = {-1, -1}, precShortSave = {-1, -1};
  }
  private static final ThreadLocal<SidtLtermCache> SIDT_LTERM_CACHE =
      ThreadLocal.withInitial(SidtLtermCache::new);

  private double sidt_lterm_offset(int i) {
    final SidtLtermCache c = SIDT_LTERM_CACHE.get();
    double tjd = (i == 0) ? SIDT_LTERM_T0 : SIDT_LTERM_T1;
    double dt, d;
    int prec = swed.astro_models[SweConst.SE_MODEL_PREC_LONGTERM];
    int prec_short = swed.astro_models[SweConst.SE_MODEL_PREC_SHORTTERM];
    dt = SweDate.swi_deltat_model(swed, tjd);
    if (dt != c.dtSave[i] || prec != c.precSave[i] || prec_short != c.precShortSave[i]) {
      /* mean sidereal time: eps != 0 and nut = 0 */
      d = sidtime_long_term(tjd, dt, 1, 0) - sidtime_iers_mean(tjd, dt);
      if (d > 12) d -= 24;
      if (d < -12) d += 24;
      c.ofsSave[i] = d;
      c.dtSave[i] = dt;
      c.precSave[i] = prec;
      c.precShortSave[i] = prec_short;
    }
    return c.ofsSave[i];
  }
  /**
  * This calculates the sidereal time from a Julian day number, the
  * obliquity of the eclipse and the nutation (in degrees). You might
  * want to use swe_sidtime(double), if you have just the Julian day
  * number available.<p>
  * @param tjd The Julian day number
  * @param eps Obliquity of the ecliptic
  * @param nut Nutation in degrees
  * @return Sidereal time in degrees.
  * @see #swe_sidtime(double)
  */
  public double swe_sidtime0( double tjd, double eps, double nut ) {
    double jd0;           /* Julian day at midnight Universal Time */
    double secs;          /* Time of day, UT seconds since UT midnight */
    double eqeq, jd, tu, tt, msday;
    double gmst;
    int sidt_model = swed.astro_models[SweConst.SE_MODEL_SIDT];
    if (sidt_model == 0) sidt_model = SweConst.SEMOD_SIDT_DEFAULT;
    if (true && sidt_model == SweConst.SEMOD_SIDT_LONGTERM) {
      if (tjd <= SIDT_LTERM_T0 || tjd >= SIDT_LTERM_T1) {
        gmst = sidtime_long_term(tjd, SweDate.swi_deltat_default(swed, tjd), eps, nut);
        if (tjd <= SIDT_LTERM_T0)
	  gmst -= sidt_lterm_offset(0);
        else if (tjd >= SIDT_LTERM_T1)
	  gmst -= sidt_lterm_offset(1);
        if (gmst >= 24) gmst -= 24;
        if (gmst < 0) gmst += 24;
//        goto sidtime_done;
        return gmst;
      }
    }
    /* Julian day at given UT */
    jd = tjd;
    jd0 = SMath.floor(jd);
    secs = tjd - jd0;
    if( secs < 0.5 ) {
      jd0 -= 0.5;
      secs += 0.5;
    } else {
      jd0 += 0.5;
      secs -= 0.5;
    }
    secs *= 86400.0;
    tu = (jd0 - SwephData.J2000)/36525.0; /* UT1 in centuries after J2000 */
    // swephlib.c 2.10.03: the long-term model uses the ERA expression between T0 and T1 too.
    // The 2.01.00 port fell through to the IAU 2006 GMST polynomial here, 0.0025" off.
    if (sidt_model == SweConst.SEMOD_SIDT_IERS_CONV_2010 || sidt_model == SweConst.SEMOD_SIDT_LONGTERM) {
      /*  ERA-based expression for for Greenwich Sidereal Time (GST) based
       *  on the IAU 2006 precession */
      gmst = sidtime_iers_mean(tjd, SweDate.swi_deltat_default(swed, tjd)) * 3600.0;
    /* sidt_model == SEMOD_SIDT_IAU_2006, older standards according to precession model */
    } else if (sidt_model == SweConst.SEMOD_SIDT_IAU_2006) {
      tt = (jd0 + SweDate.swi_deltat_default(swed, jd0) - SwephData.J2000)/36525.0; /* TT in centuries after J2000 */
      gmst = (((-0.000000002454*tt - 0.00000199708)*tt - 0.0000002926)*tt + 0.092772110)*tt*tt + 307.4771013*(tt-tu) + 8640184.79447825*tu + 24110.5493771;
      /* mean solar days per sidereal day at date tu;
       * for the derivative of gmst, we can assume UT1 =~ TT */
      msday = 1 + ((((-0.000000012270*tt - 0.00000798832)*tt - 0.0000008778)*tt + 0.185544220)*tt + 8640184.79447825)/(86400.*36525.);
      gmst += msday * secs;
    /* SEMOD_SIDT_IAU_1976 */
    } else {  /* IAU 1976 formula */
        /* Greenwich Mean Sidereal Time at 0h UT of date */
      gmst = (( -6.2e-6*tu + 9.3104e-2)*tu + 8640184.812866)*tu + 24110.54841;
      /* mean solar days per sidereal day at date tu, = 1.00273790934 in 1986 */
      msday = 1.0 + ((-1.86e-5*tu + 0.186208)*tu + 8640184.812866)/(86400.*36525.);
      gmst += msday * secs;
    }
    /* Local apparent sidereal time at given UT at Greenwich */
    eqeq = 240.0 * nut * SMath.cos(eps * SwissData.DEGTORAD);
    gmst = gmst + eqeq  /* + 240.0*tlong */;
    /* Sidereal seconds modulo 1 sidereal day */
    gmst = gmst - 86400.0 * SMath.floor( gmst/86400.0 );
    /* return in hours */
    gmst /= 3600;
    return gmst;
  }


  /* sidereal time, without eps and nut as parameters.
   * tjd must be UT !!!
   * for more information, see comment with swe_sidtime0()
   */
  /**
  * This calculates the sidereal time from a Julian day number.<p>
  * @param tjd_ut The Julian day number (in UT)
  * @return Sidereal time in degrees.
  * @see #swe_sidtime0(double, double, double)
  */
  public double swe_sidtime(double tjd_ut) {
    int i;
    double eps, nutlo[]=new double[2], tsid;
    double tjde = tjd_ut + SweDate.swi_deltat_default(swed, tjd_ut);
    eps = swi_epsiln(tjde, 0) * SwissData.RADTODEG;
    swi_nutation(tjde, 0, nutlo);
    for (i = 0; i < 2; i++)
      nutlo[i] *= SwissData.RADTODEG;
    tsid = swe_sidtime0(tjd_ut, eps + nutlo[1], nutlo[0]);
    return tsid;
  }


  /* SWISSEPH
   * generates name of ephemeris file
   * file name looks as follows:
   * swephpl.m30, where
   *
   * "sweph"                      "swiss ephemeris"
   * "pl","mo","as"               planet, moon, or asteroid
   * "m"  or "_"                  BC or AD
   *
   * "30"                         start century
   * tjd          = ephemeris file for which julian day
   * ipli         = number of planet
   * fname        = ephemeris file name
   */
////  String swi_gen_filename(double tjd, int ipli, String fname)
  // For backwards compatibility only:
  public static String swi_gen_filename(SweDate sd, int ipli) {
    return swi_gen_filename(sd.getJulDay(), ipli);
  }
  public static String swi_gen_filename(double jd, int ipli) {
////#ifdef TRACE0
//    Trace.level++;
//    Trace.log("SwissLib.swi_gen_filename(SweDate, int)");
////#ifdef TRACE1
//    Trace.log("   sd: " + sd + "\n    ipli: " + ipli);
////#endif /* TRACE1 */
////#endif /* TRACE0 */
    int icty;
    int ncties = (int) SwephData.NCTIES;
    int sgn;
    String fname;
////#ifdef ORIGINAL
//    CFmt cv=new CFmt();
////#endif /* ORIGINAL */

    switch(ipli) {
      case SwephData.SEI_MOON:
        fname="semo";
        break;
      case SwephData.SEI_EMB:
      case SwephData.SEI_MERCURY:
      case SwephData.SEI_VENUS:
      case SwephData.SEI_MARS:
      case SwephData.SEI_JUPITER:
      case SwephData.SEI_SATURN:
      case SwephData.SEI_URANUS:
      case SwephData.SEI_NEPTUNE:
      case SwephData.SEI_PLUTO:
      case SwephData.SEI_SUNBARY:
        fname="sepl";
        break;
      case SwephData.SEI_CERES:
      case SwephData.SEI_PALLAS:
      case SwephData.SEI_JUNO:
      case SwephData.SEI_VESTA:
      case SwephData.SEI_CHIRON:
      case SwephData.SEI_PHOLUS:
        fname="seas";
        break;
      default:    /* asteroid */
        String iplNr="00000" + (ipli - SweConst.SE_AST_OFFSET);
        iplNr = iplNr.substring(iplNr.length()-6);
        String prefix = "s";
        if ((ipli - SweConst.SE_AST_OFFSET <= 99999)) {
          iplNr = iplNr.substring(1);
          prefix = "se";
        }
        fname = "ast" + (int)((ipli - SweConst.SE_AST_OFFSET) / 1000) +
                SwissData.DIR_GLUE + prefix + iplNr + "." + SwephData.SE_FILE_SUFFIX;
////#ifdef TRACE0
//        Trace.level--;
////#endif /* TRACE0 */
        return fname;   /* asteroids: only one file 3000 bc - 3000 ad */
        /* break; */
    }
    /* century of tjd */
    /* if sd.tjd > 1600 then gregorian calendar */
SweDate sd = new SweDate(jd);
    if (sd.getJulDay() >= 2305447.5) {
      sd.setCalendarType(SweDate.SE_GREG_CAL, SweDate.SE_KEEP_JD);
    /* else julian calendar */
    } else {
      sd.setCalendarType(SweDate.SE_JUL_CAL, SweDate.SE_KEEP_JD);
    }
    /* start century of file containing tjd */
    int year = sd.getYear();
    if (year < 0) {
      sgn = -1;
    } else {
      sgn = 1;
    }
    icty = year / 100;
    if (sgn < 0 && year % 100 != 0) {
      icty -=1;
    }
    while(icty % ncties != 0) {
      icty--;
    }
    /* B.C. or A.D. */
    if (icty < 0) {
      fname+="m";
    } else {
      fname+="_";
    }
    icty = SMath.abs(icty);
//  sprintf(fname + strlen(fname), "%02d.%s", icty, SE_FILE_SUFFIX);
    fname+=(icty<10?"0":"")+icty+"."+SwephData.SE_FILE_SUFFIX;
////#ifdef TRACE0
//    Trace.level--;
////#endif /* TRACE0 */
    return fname;
  }

  /* *******************************************************
   *  function for splitting centiseconds into             *
   *  ideg        degrees,
   *  imin        minutes,
   *  isec        seconds,
   *  dsecfr      fraction of seconds
   *  isgn        zodiac sign number;
   *              or +/- sign
   *
   *********************************************************/
  /**
  * Method to split centiseconds into:
  * <pre>
  *  ideg        degrees,
  *  imin        minutes,
  *  isec        seconds,
  *  dsecfr      fraction of seconds
  *  isgn        zodiac sign number;
  * </pre>
  * @param ddeg Input value in centiseconds
  * @param roundflag Flag for rounding, one of [SweConst.SE_SPLIT_DEG_ROUND_DEG | SweConst.SE_SPLIT_DEG_ROUND_MIN | SweConst.SE_SPLIT_DEG_ROUND_SEC] in combination with [SweConst.SE_SPLIT_DEG_KEEP_DEG | SweConst.SE_SPLIT_DEG_KEEP_SIGN | SweConst.SE_SPLIT_DEG_ZODIACAL]
  * @param ideg Output value, degree
  * @param imin Output value, minutes
  * @param isec Output value, seconds
  * @param dsecfr Output value, fraction of seconds
  * @param isgn Output value, sign of value
  * @see swisseph.SweConst#SE_SPLIT_DEG_ROUND_DEG
  * @see swisseph.SweConst#SE_SPLIT_DEG_ROUND_MIN
  * @see swisseph.SweConst#SE_SPLIT_DEG_ROUND_SEC
  * @see swisseph.SweConst#SE_SPLIT_DEG_KEEP_DEG
  * @see swisseph.SweConst#SE_SPLIT_DEG_ZODIACAL
  */
  public static void swe_split_deg(double ddeg, int roundflag, IntObj ideg,
                            IntObj imin, IntObj isec, DblObj dsecfr,
                            IntObj isgn) {
    swe_split_deg(ddeg, roundflag, 0, ideg, imin, isec, dsecfr, isgn);
  }

  /**
  * {@link #swe_split_deg(double, int, IntObj, IntObj, IntObj, DblObj, IntObj)} with the
  * sidereal mode that swephlib.c reads from swed.sidd.sid_mode: with
  * SE_SPLIT_DEG_NAKSHATRA, the True Sheoran mode shifts 0 Aries to 3°20' Ashvini.
  * Ported from swephlib.c 2.10.03 (2026-11-22). The 2.01.00 port had no
  * SE_SPLIT_DEG_NAKSHATRA, returned sign 12 for a value rounded up to 360°, and did not
  * clear the seconds, minutes and second fraction that the rounding flags discard.
  */
  public static void swe_split_deg(double ddeg, int roundflag, int sidMode, IntObj ideg,
                            IntObj imin, IntObj isec, DblObj dsecfr,
                            IntObj isgn) {
    double dadd = 0;
    isgn.val = 1;
    if (ddeg < 0) {
      isgn.val = -1;
      ddeg = -ddeg;
    } else if ((roundflag & SweConst.SE_SPLIT_DEG_NAKSHATRA)!=0) {
      split_deg_nakshatra(ddeg, roundflag, sidMode, ideg, imin, isec, dsecfr, isgn);
      return;
    }
    if ((roundflag & SweConst.SE_SPLIT_DEG_ROUND_DEG)!=0) {
      dadd = 0.5;
    } else if ((roundflag & SweConst.SE_SPLIT_DEG_ROUND_MIN)!=0) {
      dadd = 0.5 / 60.0;
    } else if ((roundflag & SweConst.SE_SPLIT_DEG_ROUND_SEC)!=0) {
      dadd = 0.5 / 3600.0;
    }
    if ((roundflag & SweConst.SE_SPLIT_DEG_KEEP_DEG)!=0) {
      if ((int) (ddeg + dadd) - (int) ddeg > 0) {
        dadd = 0;
      }
    } else if ((roundflag & SweConst.SE_SPLIT_DEG_KEEP_SIGN)!=0) {
      if ((ddeg % 30) + dadd >= 30) {
        dadd = 0;
      }
    }
    ddeg += dadd;
    if ((roundflag & SweConst.SE_SPLIT_DEG_ZODIACAL)!=0) {
      isgn.val = (int) (ddeg / 30);
      if (isgn.val == 12) // 360° = 0°
        isgn.val = 0;
      ddeg = ddeg % 30;
    }
    ideg.val = (int) ddeg;
    ddeg -= ideg.val;
    imin.val = (int) (ddeg * 60);
    ddeg -= imin.val / 60.0;
    isec.val = (int) (ddeg * 3600);
    if ((roundflag & (SweConst.SE_SPLIT_DEG_ROUND_DEG | SweConst.SE_SPLIT_DEG_ROUND_MIN | SweConst.SE_SPLIT_DEG_ROUND_SEC))==0) {
      dsecfr.val = ddeg * 3600 - isec.val;
    } else {
      dsecfr.val = 0;
    }
    if ((roundflag & SweConst.SE_SPLIT_DEG_ROUND_DEG)!=0)
      imin.val = 0;
    if ((roundflag & (SweConst.SE_SPLIT_DEG_ROUND_DEG | SweConst.SE_SPLIT_DEG_ROUND_MIN))!=0)
      isec.val = 0;
  }  /* end split_deg */

  /* swephlib.c 2.10.03 split_deg_nakshatra(); isgn returns the nakshatra index 0..26 */
  private static void split_deg_nakshatra(double ddeg, int roundflag, int sidMode, IntObj ideg,
                            IntObj imin, IntObj isec, DblObj dsecfr, IntObj inak) {
    double dadd = 0;
    double dnakshsize = 13.33333333333333;
    double ddeghelp = ddeg % dnakshsize;
    inak.val = 1;
    if (ddeg < 0) {
      inak.val = -1;
      ddeg = 0;
    }
    // Sheoran "Vedic" ayanamsha: 0 Aries = 3°20 Ashvini
    if ((sidMode & SweConst.SE_SIDM_TRUE_SHEORAN) == SweConst.SE_SIDM_TRUE_SHEORAN)
      ddeg = swe_degnorm(ddeg + 3.33333333333333);
    if ((roundflag & SweConst.SE_SPLIT_DEG_ROUND_DEG)!=0) {
      dadd = 0.5;
    } else if ((roundflag & SweConst.SE_SPLIT_DEG_ROUND_MIN)!=0) {
      dadd = 0.5 / 60;
    } else if ((roundflag & SweConst.SE_SPLIT_DEG_ROUND_SEC)!=0) {
      dadd = 0.5 / 3600;
    }
    if ((roundflag & SweConst.SE_SPLIT_DEG_KEEP_DEG)!=0) {
      if ((int) (ddeghelp + dadd) - (int) ddeghelp > 0)
        dadd = 0;
    } else if ((roundflag & SweConst.SE_SPLIT_DEG_KEEP_SIGN)!=0) {
      if (ddeghelp + dadd >= dnakshsize)
        dadd = 0;
    }
    ddeg += dadd;
    inak.val = (int) (ddeg / dnakshsize);
    if (inak.val == 27) inak.val = 0; // with rounding up from 359.9999
    ddeg = ddeg % dnakshsize;
    ideg.val = (int) ddeg;
    ddeg -= ideg.val;
    imin.val = (int) (ddeg * 60);
    ddeg -= imin.val / 60.0;
    isec.val = (int) (ddeg * 3600);
    if ((roundflag & (SweConst.SE_SPLIT_DEG_ROUND_DEG | SweConst.SE_SPLIT_DEG_ROUND_MIN | SweConst.SE_SPLIT_DEG_ROUND_SEC))==0) {
      dsecfr.val = ddeg * 3600 - isec.val;
    } else {
      dsecfr.val = 0;
    }
    if ((roundflag & SweConst.SE_SPLIT_DEG_ROUND_DEG)!=0)
      imin.val = 0;
    if ((roundflag & (SweConst.SE_SPLIT_DEG_ROUND_DEG | SweConst.SE_SPLIT_DEG_ROUND_MIN))!=0)
      isec.val = 0;
  }  /* end split_deg_nakshatra */

  public static double swi_kepler(double E, double M, double ecce) {
    double dE = 1, E0;
    double x;
    /* simple formula for small eccentricities */
    if (ecce < 0.4) {
      while(dE > 1e-12) {
        E0 = E;
        E = M + ecce * SMath.sin(E0);
        dE = SMath.abs(E - E0);
      }
    /* complicated formula for high eccentricities */
    } else {
      while(dE > 1e-12) {
        E0 = E;
        /*
         * Alois 21-jul-2000: workaround an optimizer problem in gcc
         * swi_mod2PI sees very small negative argument e-322 and returns +2PI;
         * we avoid swi_mod2PI for small x.
         */
        x = (M + ecce * SMath.sin(E0) - E0) / (1 - ecce * SMath.cos(E0));
        dE = SMath.abs(x);
        if (dE < 1e-2) {
          E = E0 + x;
        } else {
          E = swi_mod2PI(E0 + x);
          dE = SMath.abs(E - E0);
        }
      }
    }
    return E;
  }

/**
 * The models as numbers, indexed by SE_MODEL_*; 0 is the default model of a slot. Java port
 * only; {@link SwissEph#swe_set_astro_models(StringBuilder, int)} is the API of swephexp.h.
 * The values are copied (until 2026-11-23 the array itself became the engine's).
 */
public void swe_set_astro_models(int[] imodel) {
  System.arraycopy(imodel, 0, swed.astro_models, 0, Math.min(imodel.length, swed.astro_models.length));
}


  /**
   * swephlib.c 2.10.03: the position and the speed are converted (swi_cartpol_sp); a star given
   * with zero speed keeps zero speed. Until 2026-11-23 only the position was converted, and
   * xp[3] got the polar correction added to the Cartesian speed - harmless while the old fixstar
   * zeroed the speed, 1e-2 deg at 0 CE for a 1950 star with a radial velocity (Apex) since.
   */
  public static void swi_FK4_FK5(double xp[], double tjd) {
    boolean correct_speed = true;
    if (xp[0] == 0 && xp[1] == 0 && xp[2] == 0) {
      return;
    }
    /* with zero speed, we assume that it should be really zero */
    if (xp[3] == 0) {
      correct_speed = false;
    }
    swi_cartpol_sp(xp, xp);
    /* according to Expl.Suppl., p. 167f. */
    xp[0] += (0.035 + 0.085 * (tjd - SwephData.B1950) / 36524.2198782) / 3600 * 15 * SwissData.DEGTORAD;
    if (correct_speed) {
      xp[3] += (0.085 / 36524.2198782) / 3600 * 15 * SwissData.DEGTORAD;
    }
    swi_polcart_sp(xp, xp);
  }

  public static void swi_FK5_FK4(double[] xp, double tjd) {
    if (xp[0] == 0 && xp[1] == 0 && xp[2] == 0) {
      return;
    }
    swi_cartpol_sp(xp, xp);
    /* according to Expl.Suppl., p. 167f. */
    xp[0] -= (0.035 + 0.085 * (tjd - SwephData.B1950) / 36524.2198782) / 3600 * 15 * SwissData.DEGTORAD;
    xp[3] -= (0.085 / 36524.2198782) / 3600 * 15 * SwissData.DEGTORAD;
    swi_polcart_sp(xp, xp);
  }

  static String swi_strcpy(String to, String from) {
    return from;
  }

  static String swi_strncpy(String to, String from, int n) {
    return from.substring(0, Math.min(from.length(), n));
  }
//////////////////////////////////////////////////////////////////////////////
// swejpl.c: /////////////////////////////////////////////////////////////////
//////////////////////////////////////////////////////////////////////////////

  /* ***********************************
  double to int32 with rounding, no overflow check
  *************************************/
  /**
  * Round double to integer; negative double will get rounded as: - Math.abs(x)
  * @param x The double value to round to an integer
  * @return Integer value
  */
  public static int swe_d2l(double x) {
    if (x >=0.) {
      return ((int) (x + 0.5));
    } else {
      return (- (int) (0.5 - x));
    }
  }

  /**
  * This calculates the difference of the two angles p1, p2 and normalizes
  * them to a range of -180.0 &lt;= x &lt; 180.0 degrees.
  * @param p1 The angle of point 1
  * @param p2 The angle of point 2
  * @return The normalized difference between p1, p2
  */
  public static double swe_difdeg2n(double p1, double p2) {
    double dif;
    dif = swe_degnorm(p1 - p2);
    if (dif  >= 180.0) {
      return (dif - 360.0);
    }
    return (dif);
  }

// Well: used by Swetest.java... //#ifndef ASTROLOGY
  public static double swe_difrad2n(double p1, double p2) {
    double dif;
    dif = swe_radnorm(p1 - p2);
    if (dif  >= SwephData.TWOPI / 2) {
      return (dif - SwephData.TWOPI);
    }
    return (dif);
  }
// Well: used by Swetest.java... //#endif /* ASTROLOGY */

//////////////////////////////////////////////////////////////////////////////
// In this Java port only: ///////////////////////////////////////////////////
//////////////////////////////////////////////////////////////////////////////
  /**
  * This method emulates the C version of atof() allowing <i>any</i> string
  * to be parsed into a number.
  * @param src String to parse to a double
  * @return Double value
  */
  public static double atof(String src) {
    // atof() (in C) allows extra strings after the number, and even no number
    // at all, so we have to work around this...
    int idx=0;
    src=src.trim();
    while(idx<src.length() &&
         (Character.isDigit(src.charAt(idx)) || src.charAt(idx)=='.')) {
      idx++;
    }
    String sout=src.substring(0,idx).trim();
    if (sout.length()==0 || sout.replace('.',' ').trim().length()==0) {
      return 0.;
    }
    return Double.parseDouble(sout);
  }

  /**
  * This method emulates the C version of atoi() allowing <i>any</i> string
  * to be parsed into an integer.
  * @param src String to parse to an integer
  * @return Integer value
  */
  public static int atoi(String src) {
    // atoi() (in C) allows extra strings after the number, and even no number
    // at all, so we have to work around this...
    int idx=0;
    src=src.trim();
    while(idx<src.length() && Character.isDigit(src.charAt(idx))) {
      idx++;
    }
    String sout=src.substring(0,idx).trim();
    if (sout.length()==0 || sout.replace('.',' ').trim().length()==0) {
      return 0;
    }
    return Integer.valueOf(sout);
  }

static final double PREC_IAU_CTIES=2.0; // J2000 +/- two centuries

//////////////////////////////////////////////////////////////////////////////
// other functions from swephlib.c: //////////////////////////////////////////
// they are not needed for Swiss Ephemeris, but may be useful to former ///////
// Placalc users. a centisec is an int holding 1/100 of an arc second ////////
//////////////////////////////////////////////////////////////////////////////

  /** 360 degrees expressed in centiseconds */
  public static final int DEG360 = 360 * 360000;
  /** 180 degrees expressed in centiseconds */
  public static final int DEG180 = 180 * 360000;
  /** 30 degrees expressed in centiseconds */
  public static final int DEG30 = 30 * 360000;

  /**
  * Normalizes a centisec value into the interval [0..DEG360[.
  * @param p centiseconds
  * @return normalized centiseconds
  */
  public static int swe_csnorm(int p) {
    if (p < 0) {
      do { p += DEG360; } while (p < 0);
    } else if (p >= DEG360) {
      do { p -= DEG360; } while (p >= DEG360);
    }
    return p;
  }

  /**
  * Distance in centisecs p1 - p2, normalized to [0..360[.
  */
  public static int swe_difcsn(int p1, int p2) {
    return swe_csnorm(p1 - p2);
  }

  /**
  * Distance in degrees p1 - p2, normalized to [0..360[.
  */
  public static double swe_difdegn(double p1, double p2) {
    return swe_degnorm(p1 - p2);
  }

  /**
  * Distance in centisecs p1 - p2, normalized to [-180..180[.
  */
  public static int swe_difcs2n(int p1, int p2) {
    int dif = swe_csnorm(p1 - p2);
    if (dif >= DEG180) return dif - DEG360;
    return dif;
  }

  /**
  * Rounds centiseconds to whole seconds, but at 29.5959 always downwards,
  * so that a value never rounds up into the next sign.
  */
  public static int swe_csroundsec(int x) {
    int t = (x + 50) / 100 * 100;       /* round to seconds */
    if (t > x && t % DEG30 == 0) {      /* was rounded up to next sign */
      t = x / 100 * 100;                /* round last second of sign downwards */
    }
    return t;
  }

  /**
  * Day of week for a julian day number: monday = 0, ... sunday = 6.
  */
  public static int swe_day_of_week(double jd) {
    return (((int) SMath.floor(jd - 2433282 - 1.5) % 7) + 7) % 7;
  }

  /**
  * Centiseconds of time to "hh:mm:ss".
  * @param t centiseconds of time
  * @param sep separator placed between the fields
  * @param suppressZero drop ":ss" when the seconds are zero
  */
  public static String swe_cs2timestr(int t, int sep, boolean suppressZero) {
    final char[] a = "        ".toCharArray();
    a[2] = a[5] = (char) sep;

    t = ((t + 50) / 100) % (24 * 3600);  /* round to seconds */
    int s = t % 60;
    int m = (t / 60) % 60;
    int h = t / 3600 % 100;

    int len = 8;
    if (s == 0 && suppressZero) {
      len = 5;
    } else {
      a[6] = (char) (s / 10 + '0');
      a[7] = (char) (s % 10 + '0');
    }

    a[0] = (char) (h / 10 + '0');
    a[1] = (char) (h % 10 + '0');
    a[3] = (char) (m / 10 + '0');
    a[4] = (char) (m % 10 + '0');
    return new String(a, 0, len);
  }

  /**
  * Centiseconds of arc to "dddPmm'ss", leading blanks stripped.
  * @param t centiseconds of arc
  * @param pchar direction character used when t is positive
  * @param mchar direction character used when t is negative
  */
  public static String swe_cs2lonlatstr(int t, char pchar, char mchar) {
    final char[] a = "      '  ".toCharArray();
    /* mask     dddEmm'ss" */
    if (t < 0) pchar = mchar;

    t = (SMath.abs(t) + 50) / 100;       /* round to seconds */
    int s = t % 60;
    int m = t / 60 % 60;
    int h = t / 3600 % 1000;

    int len = 9;
    if (s == 0) {
      len = 6;                           /* cut off seconds */
    } else {
      a[7] = (char) (s / 10 + '0');
      a[8] = (char) (s % 10 + '0');
    }

    a[3] = pchar;
    if (h > 99) a[0] = (char) (h / 100 + '0');
    if (h > 9) a[1] = (char) (h % 100 / 10 + '0');
    a[2] = (char) (h % 10 + '0');
    a[4] = (char) (m / 10 + '0');
    a[5] = (char) (m % 10 + '0');

    int from = 0;
    while (from < len && a[from] == ' ') from++;
    return new String(a, from, len - from);
  }

  /**
  * Centiseconds of arc to "dd&deg;mm'ss" within a sign, degrees 0..29.
  * Leading zeros in the degrees are suppressed (the field is blank padded).
  */
  public static String swe_cs2degstr(int t) {
    t = t / 100 % (30 * 3600);           /* truncate to seconds */
    int s = t % 60;
    int m = t / 60 % 60;
    int h = t / 3600 % 100;              /* only 0..99 degrees */
    return String.format("%2d%s%02d'%02d", h, String.valueOf(SweConst.ODEGREE_CHAR), m, s);
  }

} // End of class SwissLib.
