package com.github.tareksaeed0.io;

import java.io.IOException;
import java.io.OutputStream;
import java.util.Objects;

public class BitOutputStream extends OutputStream {
	private final OutputStream outputStream;
	private int currentByte;
	private int bitsInCurrentByte;

	public BitOutputStream(OutputStream outputStream) {
		this.outputStream = Objects.requireNonNull(outputStream);
		this.currentByte = 0;
		this.bitsInCurrentByte = 0;
	}

	public void writeBit(boolean bit) throws IOException {
		currentByte = (currentByte << 1) | (bit ? 1 : 0);
		bitsInCurrentByte++;
		if (bitsInCurrentByte == 8) {
			outputStream.write(currentByte);
			currentByte = 0;
			bitsInCurrentByte = 0;
		}
	}

	public void writeBit(int bit) throws IOException {
		if (bit != 0 && bit != 1) {
			throw new IllegalArgumentException("Bit must be 0 or 1");
		}

		writeBit(bit == 1);
	}

	@Override
	public void write(int b) throws IOException {
		b &= 0xFF;

		if (bitsInCurrentByte == 0) {
			outputStream.write(b);
			return;
		}

		outputStream.write(
				(currentByte << (8 - bitsInCurrentByte)) | (b >>> bitsInCurrentByte));
		currentByte = b & ((1 << bitsInCurrentByte) - 1);
	}

	@Override
	public void write(byte[] bytes, int offset, int length) throws IOException {
		Objects.checkFromIndexSize(offset, length, bytes.length);

		if (bitsInCurrentByte == 0) {
			outputStream.write(bytes, offset, length);
			return;
		}

		for (int i = 0; i < length; i++) {
			write(bytes[offset + i]);
		}
	}

	public void alignToByte() throws IOException {
		if (bitsInCurrentByte > 0) {
			outputStream.write(currentByte << (8 - bitsInCurrentByte));
			currentByte = 0;
			bitsInCurrentByte = 0;
		}
	}

	@Override
	public void flush() throws IOException {
		outputStream.flush();
	}

	@Override
	public void close() throws IOException {
		try {
			alignToByte();
			outputStream.flush();
		} finally {
			outputStream.close();
		}
	}
}
