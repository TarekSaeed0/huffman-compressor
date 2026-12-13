package com.github.tareksaeed0.io;

import java.io.IOException;
import java.io.InputStream;
import java.util.Objects;

public class BitInputStream extends InputStream {
	private static final int BITS_PER_BYTE = 8;

	private final InputStream inputStream;

	private int pendingBits;
	private int pendingBitCount;

	public BitInputStream(InputStream inputStream) {
		this.inputStream = Objects.requireNonNull(inputStream);
		this.pendingBits = 0;
		this.pendingBitCount = 0;
	}

	public int readBit() throws IOException {
		if (pendingBitCount == 0) {
			pendingBits = inputStream.read();
			if (pendingBits == -1) {
				return -1;
			}

			pendingBitCount = 8;
		}

		pendingBitCount--;

		return (pendingBits >>> pendingBitCount) & 1;
	}

	@Override
	public int read() throws IOException {
		if (pendingBitCount == 0) {
			return inputStream.read();
		}

		int nextByte = inputStream.read();
		if (nextByte == -1) {
			return -1;
		}

		int b = ((pendingBits & ((1 << pendingBitCount) - 1)) << (BITS_PER_BYTE
				- pendingBitCount)) | (nextByte >>> pendingBitCount);

		pendingBits = nextByte;

		return b;
	}

	@Override
	public int read(byte[] bytes, int offset, int length) throws IOException {
		Objects.checkFromIndexSize(offset, length, bytes.length);

		if (length == 0) {
			return 0;
		}

		if (pendingBitCount == 0) {
			return inputStream.read(bytes, offset, length);
		}

		int bytesRead = 0;
		while (bytesRead < length) {
			int value = read();
			if (value == -1) {
				break;
			}
			bytes[offset + bytesRead++] = (byte) value;
		}

		return bytesRead == 0 ? -1 : bytesRead;
	}

	@Override
	public int available() throws IOException {
		return inputStream.available();
	}

	public void alignToByte() {
		pendingBitCount = 0;
	}

	@Override
	public void close() throws IOException {
		inputStream.close();
	}
}
