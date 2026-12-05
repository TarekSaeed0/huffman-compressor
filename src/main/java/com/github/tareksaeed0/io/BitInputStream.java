package com.github.tareksaeed0.io;

import java.io.IOException;
import java.io.InputStream;
import java.util.Objects;

public class BitInputStream extends InputStream {
	private final InputStream inputStream;
	private int currentByte;
	private int bitsInCurrentByte;

	public BitInputStream(InputStream inputStream) {
		this.inputStream = Objects.requireNonNull(inputStream);
		this.currentByte = 0;
		this.bitsInCurrentByte = 0;
	}

	public int readBit() throws IOException {
		if (bitsInCurrentByte == 0) {
			currentByte = inputStream.read();
			if (currentByte == -1) {
				return -1;
			}

			bitsInCurrentByte = 8;
		}

		bitsInCurrentByte--;

		return (currentByte >>> bitsInCurrentByte) & 1;
	}

	@Override
	public int read() throws IOException {
		if (bitsInCurrentByte == 0) {
			return inputStream.read();
		}

		int nextByte = inputStream.read();
		if (nextByte == -1) {
			return -1;
		}

		int b = ((currentByte & ((1 << bitsInCurrentByte) - 1)) << (8
				- bitsInCurrentByte)) | (nextByte >>> bitsInCurrentByte);

		currentByte = nextByte;

		return b;
	}

	@Override
	public int read(byte[] bytes, int offset, int length) throws IOException {
		Objects.checkFromIndexSize(offset, length, bytes.length);

		if (length == 0) {
			return 0;
		}

		if (bitsInCurrentByte == 0) {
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
		bitsInCurrentByte = 0;
	}

	@Override
	public void close() throws IOException {
		inputStream.close();
	}
}
