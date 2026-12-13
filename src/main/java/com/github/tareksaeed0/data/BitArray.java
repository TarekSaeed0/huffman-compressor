package com.github.tareksaeed0.data;

import java.util.Arrays;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

public class BitArray implements Cloneable {
	private long[] words;
	private int size;

	private static final int ADDRESS_BITS_PER_WORD = 6;
	private static final int BITS_PER_WORD = 64;

	public BitArray() {
		words = new long[0];
		size = 0;
	}

	public BitArray(int initialCapacity) {
		if (initialCapacity < 0) {
			throw new IllegalArgumentException(
					"Can't create bit array with negative capacity " + initialCapacity);
		}

		int requiredWords =
				(initialCapacity + BITS_PER_WORD - 1) >> ADDRESS_BITS_PER_WORD;
		words = requiredWords > 0 ? new long[requiredWords] : new long[0];
		size = 0;
	}

	private BitArray(long[] words, int size) {
		this.words = words;
		this.size = size;
	}

	public boolean get(int index) {
		checkIndex(index);

		int wordIndex = index >> ADDRESS_BITS_PER_WORD;
		int bitIndex = index & (BITS_PER_WORD - 1);

		return (words[wordIndex] & (1L << (BITS_PER_WORD - bitIndex - 1))) != 0;
	}

	public void set(int index, boolean bit) {
		checkIndex(index);

		int wordIndex = index >> ADDRESS_BITS_PER_WORD;
		int bitIndex = index & (BITS_PER_WORD - 1);

		if (bit) {
			words[wordIndex] |= (1L << (BITS_PER_WORD - bitIndex - 1));
		} else {
			words[wordIndex] &= ~(1L << (BITS_PER_WORD - bitIndex - 1));
		}
	}

	public void set(int index, int bit) {
		if (bit != 0 && bit != 1) {
			throw new IllegalArgumentException("Bit must be 0 or 1");
		}

		set(index, bit == 1);
	}

	public BitArray add(boolean bit) {
		ensureCapacity(size + 1);

		if (bit) {
			int wordIndex = size >> ADDRESS_BITS_PER_WORD;
			int bitIndex = size & (BITS_PER_WORD - 1);
			words[wordIndex] |= (1L << (BITS_PER_WORD - bitIndex - 1));
		}

		size++;

		return this;
	}

	public BitArray add(int bit) {
		if (bit != 0 && bit != 1) {
			throw new IllegalArgumentException("Bit must be 0 or 1");
		}

		return add(bit == 1);
	}


	public int size() {
		return size;
	}

	public long[] getWords() {
		return words;
	}

	private void ensureCapacity(int requiredCapacity) {
		int requiredWords =
				(requiredCapacity + BITS_PER_WORD - 1) >> ADDRESS_BITS_PER_WORD;
		if (requiredWords <= words.length) {
			return;
		}

		int newCapacity = Math.max(Math.max(words.length, 1) * 2, requiredWords);
		words = Arrays.copyOf(words, newCapacity);

	}

	private void checkIndex(int index) {
		if (index < 0 || index >= size) {
			throw new IndexOutOfBoundsException(
					"Can't index bit " + index + " of bit array of size " + size);
		}
	}

	@Override
	public BitArray clone() {
		return new BitArray(words.clone(), size);
	}

	@Override
	public String toString() {
		return IntStream.range(0, size).boxed().map((i) -> get(i) ? "1" : "0")
				.collect(Collectors.joining());
	}
}

