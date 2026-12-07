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

/**
* A class to contain all the data that are relevant to houses in astrology.
* Does not seem to be relevant outside this package...
* <P><I><B>You will find the complete documentation for the original
* SwissEphemeris package at <A HREF="http://www.astro.ch/swisseph/sweph_g.htm">
* http://www.astro.ch/swisseph/sweph_g.htm</A>. By far most of the information 
* there is directly valid for this port to Java as well.</B></I>
* @version 1.0.0a
*/
final class Houses {
  /**
  * The twelve house cusps from cusp[1] to cusp[12] plus many additional
  * points.
  */
  final double cusp[]=new double[37];
  /**
  * The double value of the ascendant.
  */
  double ac;
  /**
  * The double value of the MC (=Medium Coeli = the midpoint of the heaven).
  */
  double mc;
  /**
  * The double value of the vertex.
  */
  double vertex;
  /**
  * The double value of the "equatorial ascendant".
  */
  double equasc;
  /**
  * The double value of the "co-ascendant" (Walter Koch).
  */
  double coasc1;
  /**
  * The double value of the "co-ascendant" (Michael Munkasey).
  */
  double coasc2;
  /**
  * The double value of the "polar ascendant" (Michael Munkasey).
  */
  double polasc;


  // 2026-11-23: the rest of struct houses of swisseph-2026 swehouse.c - the analytic speeds
  // (degrees per day), the Sunshine declination and the control flags.
  final double cusp_speed[]=new double[37];
  double ac_speed;
  double mc_speed;
  double armc_speed;
  double vertex_speed;
  double equasc_speed;
  double coasc1_speed;
  double coasc2_speed;
  double polasc_speed;
  /** declination of the Sun, for the Sunshine houses */
  double sundec;
  /** speeds of the ascmc points wanted */
  boolean do_speed;
  /** cusp speeds wanted */
  boolean do_hspeed;
  /** set by CalcH() when the cusp speeds have to be interpolated */
  boolean do_interpol;
  /** warning or error message of CalcH(), "" if none */
  String serr = "";
}
