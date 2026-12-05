package com.github.tareksaeed0.formatting;

import java.util.LinkedHashMap;
import java.util.Map;

public final class DurationFormatter {
	private static final long NANO_PER_MICRO = 1000L;
	private static final long NANO_PER_MILLI = 1000L * NANO_PER_MICRO;
	private static final long NANO_PER_SECOND = 1000L * NANO_PER_MILLI;
	private static final long NANO_PER_MINUTE = 60L * NANO_PER_SECOND;
	private static final long NANO_PER_HOUR = 60L * NANO_PER_MINUTE;
	private static final long NANO_PER_DAY = 24L * NANO_PER_HOUR;

	private DurationFormatter() {}

	public static String format(long nanoSeconds) {
		if (nanoSeconds < 0) {
			throw new IllegalArgumentException("Duration must be non-negative");
		}

		if (nanoSeconds == 0) {
			return "0ns";
		}

		Map<String, Long> units = new LinkedHashMap<>();
		long remaining = nanoSeconds;
		units.put("d", remaining / NANO_PER_DAY);
		remaining %= NANO_PER_DAY;
		units.put("h", remaining / NANO_PER_HOUR);
		remaining %= NANO_PER_HOUR;
		units.put("m", remaining / NANO_PER_MINUTE);
		remaining %= NANO_PER_MINUTE;
		units.put("s", remaining / NANO_PER_SECOND);
		remaining %= NANO_PER_SECOND;
		units.put("ms", remaining / NANO_PER_MILLI);
		remaining %= NANO_PER_MILLI;
		units.put("µs", remaining / NANO_PER_MICRO);
		remaining %= NANO_PER_MICRO;
		units.put("ns", remaining);

		StringBuilder builder = new StringBuilder();
		int shown = 0;
		for (var entry : units.entrySet()) {
			if (entry.getValue() == 0) {
				continue;
			}

			if (builder.length() > 0) {
				builder.append(' ');
			}

			builder.append(entry.getValue()).append(entry.getKey());

			if (++shown == 2) {
				break;
			}
		}
		return builder.toString();
	}

}
