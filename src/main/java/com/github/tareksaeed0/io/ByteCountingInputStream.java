package com.github.tareksaeed0.io;

import java.io.FilterInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Objects;

public class ByteCountingInputStream extends FilterInputStream {
	private long byteCount = 0;

	public ByteCountingInputStream(InputStream inputStream) {
		super(Objects.requireNonNull(inputStream));
	}

	public long getByteCount() {
		return byteCount;
	}

	@Override
	public int read() throws IOException {
		int b = in.read();
		if (b != -1) {
			byteCount++;
		}

		return b;
	}

	@Override
	public int read(byte[] bytes, int offset, int length) throws IOException {
		int bytesRead = in.read(bytes, offset, length);
		if (bytesRead > 0) {
			byteCount += bytesRead;
		}

		return bytesRead;
	}

	@Override
	public long skip(long n) throws IOException {
		long bytesSkipped = in.skip(n);
		byteCount += bytesSkipped;

		return bytesSkipped;
	}

	@Override
	public boolean markSupported() {
		return false;
	}

	@Override
	public void mark(int readlimit) {}

	@Override
	public void reset() throws IOException {
		throw new IOException("mark/reset is not supported");
	}
}
