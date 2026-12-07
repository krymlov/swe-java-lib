# swe-java-lib

swe-java-lib is based on sources of Swiss Ephemeris (Astrodienst AG) 

Sources copied from: 
- http://www.astro.com/ftp/swisseph
- http://www.th-mack.de/international/download/

Added files to:
- src/main/java/org/swisseph

Modified some files within:
- src/main/java/swisseph

## Ephemeris files

Do not mix `sepl*` / `seas*` files of different Swiss Ephemeris releases in one ephemeris
folder (or in one `swe_set_ephe_path()` / `SE_EPHE_PATH`). The files of 2.10.04 have a different
layout (Jupiter and Saturn of order 40, 6000-day Saturn segments); with the stale-segment defect
of the library after a file switch, a mixed set gives Jupiter and Saturn wrong by degrees
(confirmed by Astrodienst, November 2026). Replace the whole set at once. This repository ships no ephemeris files; the tests read the 2.10.04 set from
`$SWISSEPH_HOME/ephe` (Maven property `swe.ephe.dir`).


## License

This project is licensed under the GNU Affero General Public License v3.0 or later (SPDX: AGPL-3.0-or-later): see [LICENSE](LICENSE) and [NOTICE](NOTICE).

It uses the [Swiss Ephemeris](https://github.com/aloistr/swisseph) (Copyright (C) Astrodienst AG, Switzerland),
which is dual-licensed: GNU AGPL or Swiss Ephemeris Professional License. This project uses it under the AGPL.
Software that includes this project must be distributed under the AGPL with its complete source code
(for network services too, AGPL section 13), unless the Swiss Ephemeris Professional License applies:
see https://www.astro.com/swisseph/swephinfo_e.htm.
