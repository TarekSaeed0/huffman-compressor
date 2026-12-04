package com.github.tareksaeed0.data;

import java.util.Arrays;

public class ByteArray {
	private final byte[] bytes;

	public ByteArray(byte[] bytes) {
		this.bytes = bytes;
	}

	public byte[] getBytes() {
		return bytes;
	}

	public int length() {
		return bytes.length;
	}

	@Override
	public boolean equals(Object other) {
		if (this == other) {
			return true;
		}
		if (other == null) {
			return false;
		}
		if (!(other instanceof ByteArray)) {
			return false;
		}
		return Arrays.equals(bytes, ((ByteArray) other).bytes);
	}

	@Override
	public int hashCode() {
		return Arrays.hashCode(bytes);
	}
}

