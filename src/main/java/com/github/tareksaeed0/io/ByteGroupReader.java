package com.github.tareksaeed0.io;

import java.io.IOException;
import java.io.InputStream;
import java.util.Arrays;
import java.util.Objects;

public class ByteGroupReader {
	private final InputStream inputStream;
	private final int byteGroupSize;
	private final byte[] byteGroupBuffer;

	public ByteGroupReader(InputStream inputStream, int byteGroupSize) {
		if (byteGroupSize <= 0) {
			throw new IllegalArgumentException("Byte group size must be positive");
		}

		this.inputStream = Objects.requireNonNull(inputStream);
		this.byteGroupSize = byteGroupSize;
		this.byteGroupBuffer = new byte[byteGroupSize];
	}

	public byte[] read() throws IOException {
		int bytesRead = inputStream.readNBytes(byteGroupBuffer, 0, byteGroupSize);
		if (bytesRead <= 0) {
			return null;
		}

		if (bytesRead < byteGroupSize) {
			Arrays.fill(byteGroupBuffer, bytesRead, byteGroupSize, (byte) 0);
		}

		return byteGroupBuffer;
	}
}
