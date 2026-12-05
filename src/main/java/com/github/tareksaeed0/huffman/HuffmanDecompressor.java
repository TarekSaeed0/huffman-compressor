package com.github.tareksaeed0.huffman;

import java.io.IOException;
import java.io.OutputStream;
import com.github.tareksaeed0.Decompressor;
import com.github.tareksaeed0.huffman.header.HuffmanHeader;
import com.github.tareksaeed0.huffman.header.HuffmanHeaderReader;
import com.github.tareksaeed0.io.BitInputStream;
import com.github.tareksaeed0.io.InputSource;

public class HuffmanDecompressor implements Decompressor {
	@Override
	public void decompress(InputSource inputSource, OutputStream outputStream)
			throws IOException {
		try (BitInputStream bitInputStream =
				new BitInputStream(inputSource.open())) {

			final HuffmanHeaderReader reader =
					new HuffmanHeaderReader(bitInputStream);
			final HuffmanHeader header = reader.read();

			final HuffmanDecoder decoder = new HuffmanDecoder(header.getTree());

			final int byteGroupSize = header.getByteGroupSize();

			long remaining = header.getFileSize();
			while (remaining > 0) {
				final byte[] symbol = decoder.decode(bitInputStream);

				final int length = (int) Math.min(byteGroupSize, remaining);
				outputStream.write(symbol, 0, length);
				remaining -= length;
			}

			outputStream.flush();
		}
	}
}
