# Debug Power Load

[Contents](../README.en.md) · [简体中文](../zh/power-debug.md)

A creative-only, single-face ordinary GT EU sink. Consumes received energy without storing or emitting it. Obtain with `/give player structureterminal:power_debug`; no survival recipe.

Right-click for Start/Stop, input facing and Reset stats. It starts disabled. The GUI shows completed 1/5/60-second, 5-minute, 60-minute and 24-hour windows, refreshing once per game second. No per-tick row or voltage range is shown. The two longest windows end at the last completed game minute. Twenty ticks equal one game second; idle time counts and partially populated windows use available elapsed time.

Current is average packets per tick. Voltage is packet-weighted. The colored equivalent below voltage describes **one average packet**, not the actual total current: 2,097,152 V becomes `1.00 A UHV`. The coefficient is normalized to [0.50, 2.00), switching to the next tier at 2.00; ULV permits smaller coefficients. Native GT tier names and formatting are used. MAX+1, MAX+2 etc. continue in factors of four and reuse native MAX+ formatting.

Numbers have two decimal places. M/G/T/P/E mean 10^6/10^9/10^12/10^15/10^18. At 10^21, scientific notation is used (e.g. `1.23e21`). Accounting remains exact BigInteger arithmetic.

No device voltage or per-tick amperage cap is imposed; individual inputs use positive longs. Upstream cable ratings and wireless losses still apply. No lasers or direct GT wireless-pool withdrawals. Enabled state/facing persist; history resets on chunk unload or restart.

[Developer notes](../../development/POWER_DEBUG_LOAD.md)
