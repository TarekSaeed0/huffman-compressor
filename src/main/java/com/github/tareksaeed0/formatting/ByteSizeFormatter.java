package com.github.tareksaeed0.formatting;

public final class ByteSizeFormatter {
	private ByteSizeFormatter() {}

	public static String format(long byteSize) {
		if (byteSize < 0) {
			throw new IllegalArgumentException("Byte size must be non-negative");
		}

		if (byteSize < 1024) {
			return byteSize + " B";
		}

		int zeros = (63 - Long.numberOfLeadingZeros(byteSize)) / 10;
		return String.format("%.1f %sB", Math.scalb(byteSize, zeros * -10),
				" KMGTPE".charAt(zeros));
	}


}
