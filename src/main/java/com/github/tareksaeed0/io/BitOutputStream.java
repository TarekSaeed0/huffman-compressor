package com.github.tareksaeed0.io;

import java.io.IOException;
import java.io.OutputStream;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.VarHandle;
import java.nio.ByteOrder;
import java.util.Objects;

public class BitOutputStream extends OutputStream {
	private static final int BITS_PER_BYTE = 8;
	private static final int BYTES_PER_WORD = 8;
	private static final int BITS_PER_WORD = BITS_PER_BYTE * BYTES_PER_WORD;

	private final OutputStream outputStream;

	private static final VarHandle WORD_BYES_VIEW =
			MethodHandles.byteArrayViewVarHandle(long[].class, ByteOrder.BIG_ENDIAN);
	private final byte[] wordBytes = new byte[BYTES_PER_WORD];

	private long pendingBits;
	private int pendingBitCount;

	public BitOutputStream(OutputStream outputStream) {
		this.outputStream = Objects.requireNonNull(outputStream);
		this.pendingBits = 0;
		this.pendingBitCount = 0;
	}

	public void writeBits(long bits, int bitCount) throws IOException {
		if (bitCount < 0) {
			throw new IllegalArgumentException("Bit count must be non-negative");
		}

		if (bitCount > BITS_PER_WORD) {
			throw new IllegalArgumentException(
					"Bit count must be less than or equal to 64");
		}

		if (bitCount == 0) {
			return;
		}

		bits &= (-1L >>> (BITS_PER_WORD - bitCount));

		final int freeBitCount = BITS_PER_WORD - pendingBitCount;

		if (bitCount < freeBitCount) {
			pendingBits = (pendingBits << bitCount) | bits;
			pendingBitCount += bitCount;
			return;
		}

		final int leftoverBitCount = bitCount - freeBitCount;

		writeBytes((pendingBits << freeBitCount) | (bits >>> leftoverBitCount),
				BYTES_PER_WORD);

		pendingBits = bits & ((1L << leftoverBitCount) - 1);
		pendingBitCount = leftoverBitCount;
	}

	public void writeBits(long[] bits, int bitCount) throws IOException {
		final int fullWordCount = bitCount / BITS_PER_WORD;

		for (int i = 0; i < fullWordCount; i++) {
			writeBits(bits[i], BITS_PER_WORD);
		}

		final int remainingBitCount = bitCount % BITS_PER_WORD;
		if (remainingBitCount > 0) {
			writeBits(bits[fullWordCount] >>> (BITS_PER_WORD - remainingBitCount),
					remainingBitCount);
		}
	}

	public void writeBit(boolean bit) throws IOException {
		writeBits(bit ? 1 : 0, 1);
	}

	public void writeBit(int bit) throws IOException {
		if (bit != 0 && bit != 1) {
			throw new IllegalArgumentException("Bit must be 0 or 1");
		}

		writeBits(bit, 1);
	}

	@Override
	public void write(int b) throws IOException {
		writeBits(b & 0xFF, BITS_PER_BYTE);
	}

	@Override
	public void write(byte[] bytes, int offset, int length) throws IOException {
		Objects.checkFromIndexSize(offset, length, bytes.length);

		if (pendingBitCount == 0) {
			outputStream.write(bytes, offset, length);
			return;
		}

		for (int index = 0; index < length; index++) {
			writeBits(bytes[offset + index] & 0xFF, BITS_PER_BYTE);
		}
	}

	public void alignToByte() throws IOException {
		if (pendingBitCount == 0) {
			return;
		}

		final int byteCount = (pendingBitCount + BITS_PER_BYTE - 1) / BITS_PER_BYTE;
		final long leftAlignedBits =
				pendingBits << (BITS_PER_WORD - pendingBitCount);
		writeBytes(leftAlignedBits, byteCount);

		pendingBits = 0;
		pendingBitCount = 0;
	}

	/**
	 * Writes out every complete byte written so far and flushes the underlying
	 * stream. Fewer than 8 bits may stay pending, because a partial byte can't be
	 * written without padding.
	 */
	@Override
	public void flush() throws IOException {
		final int completeByteCount = pendingBitCount / BITS_PER_BYTE;

		if (completeByteCount > 0) {
			final long leftAlignedBits =
					pendingBits << (BITS_PER_WORD - pendingBitCount);
			writeBytes(leftAlignedBits, completeByteCount);

			pendingBitCount -= completeByteCount * BITS_PER_BYTE;
			pendingBits &= (1L << pendingBitCount) - 1;
		}

		outputStream.flush();
	}

	@Override
	public void close() throws IOException {
		try {
			alignToByte();
			flush();
		} finally {
			outputStream.close();
		}
	}

	private void writeBytes(long bytes, int byteCount) throws IOException {
		WORD_BYES_VIEW.set(wordBytes, 0, bytes);
		outputStream.write(wordBytes, 0, byteCount);
	}
}
