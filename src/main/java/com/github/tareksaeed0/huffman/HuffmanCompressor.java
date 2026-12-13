package com.github.tareksaeed0.huffman;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import com.github.tareksaeed0.Compressor;
import com.github.tareksaeed0.data.BitArray;
import com.github.tareksaeed0.huffman.frequency.SymbolFrequencyTable;
import com.github.tareksaeed0.huffman.frequency.SymbolFrequencyTableFactory;
import com.github.tareksaeed0.huffman.header.HuffmanHeader;
import com.github.tareksaeed0.huffman.header.HuffmanHeaderWriter;
import com.github.tareksaeed0.huffman.tree.HuffmanTreeBuilder;
import com.github.tareksaeed0.huffman.tree.HuffmanTreeNode;
import com.github.tareksaeed0.io.BitOutputStream;
import com.github.tareksaeed0.io.ByteCountingInputStream;
import com.github.tareksaeed0.io.ByteGroupReader;
import com.github.tareksaeed0.io.InputSource;

public class HuffmanCompressor implements Compressor {
	private final int byteGroupSize;

	public HuffmanCompressor(int byteGroupSize) {
		if (byteGroupSize <= 0) {
			throw new IllegalArgumentException("Byte group size must be positive");
		}

		this.byteGroupSize = byteGroupSize;
	}


	@Override
	public void compress(InputSource inputSource, OutputStream outputStream)
			throws IOException {
		final SymbolFrequencyTable table =
				SymbolFrequencyTableFactory.create(byteGroupSize);

		final long byteCount;
		try (ByteCountingInputStream inputStream =
				new ByteCountingInputStream(inputSource.open())) {

			ByteGroupReader reader = new ByteGroupReader(inputStream, byteGroupSize);
			byte[] group;
			while ((group = reader.read()) != null) {
				table.add(group);
			}

			byteCount = inputStream.getByteCount();
		}

		final HuffmanTreeNode tree = HuffmanTreeBuilder.build(table);

		final BitOutputStream bitOutputStream = new BitOutputStream(outputStream);

		final HuffmanHeader header =
				new HuffmanHeader(byteCount, byteGroupSize, tree);
		final HuffmanHeaderWriter writer = new HuffmanHeaderWriter(bitOutputStream);
		writer.write(header);

		try (InputStream inputStream = inputSource.open()) {
			final HuffmanEncoder encoder =
					new HuffmanEncoder(tree, byteGroupSize, table.size());

			final ByteGroupReader reader =
					new ByteGroupReader(inputStream, byteGroupSize);

			byte[] group;
			while ((group = reader.read()) != null) {
				final BitArray code = encoder.encode(group);
				if (code == null) {
					throw new IOException("Input changed between the two passes");
				}

				bitOutputStream.writeBits(code.getWords(), code.size());
			}
		}

		bitOutputStream.alignToByte();
		bitOutputStream.flush();
	}
}
