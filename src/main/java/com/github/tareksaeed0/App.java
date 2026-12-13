package com.github.tareksaeed0;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import com.github.tareksaeed0.huffman.HuffmanCompressor;
import com.github.tareksaeed0.huffman.HuffmanDecompressor;
import com.github.tareksaeed0.io.InputSource;
import com.github.tareksaeed0.formatting.ByteSizeFormatter;
import com.github.tareksaeed0.formatting.DurationFormatter;

public class App {
	private static final String ID = "23010497";
	private static final String COMPRESSION_SUFFIX = ".hc";
	private static final String DECOMPRESSION_PREFIX = "extracted.";

	public static void main(String[] args) {
		if (args.length < 2) {
			printUsage();
			System.exit(1);
		}

		String command = args[0];
		Path inputFilePath = Paths.get(args[1]);

		if (!Files.exists(inputFilePath) || !Files.isRegularFile(inputFilePath)) {
			System.err
					.println("Error: Input file does not exist or is not a valid file: "
							+ inputFilePath);
			System.exit(1);
		}

		try {
			if (command.equalsIgnoreCase("c")) {
				if (args.length != 3) {
					System.err.println(
							"Error: Compression 'c' requires the number of bytes per group <n>.");
					printUsage();
					System.exit(1);
				}

				int byteGroupSize;
				try {
					byteGroupSize = Integer.parseInt(args[2]);
					if (byteGroupSize <= 0) {
						System.err
								.println("Error: Argument <n> must be a positive integer.");
						System.exit(1);
					}

					compressFile(inputFilePath, byteGroupSize);
				} catch (NumberFormatException e) {
					System.err
							.println("Error: Invalid integer value for <n>: " + args[2]);
					System.exit(1);
				}
			} else if (command.equalsIgnoreCase("d")) {
				if (args.length != 2) {
					System.err
							.println("Error: Decompression 'd' takes only the file path.");
					printUsage();
					System.exit(1);
				}

				decompressFile(inputFilePath);

			} else {
				System.err.println("Error: Unknown command '" + command + "'.");
				printUsage();
				System.exit(1);
			}
		} catch (Exception e) {
			System.err
					.println("Fatal: An unexpected error occurred during execution: "
							+ e.getMessage());
			e.printStackTrace();
			System.exit(1);
		}
	}

	private static void compressFile(Path inputFilePath, int byteGroupSize)
			throws IOException {
		final Path outputFilePath =
				inputFilePath.resolveSibling(ID + "." + byteGroupSize + "."
						+ inputFilePath.getFileName() + COMPRESSION_SUFFIX);

		System.out.println("Compressing file: " + inputFilePath.toAbsolutePath()
				+ " with n = " + byteGroupSize);

		final InputSource inputSource =
				() -> new BufferedInputStream(Files.newInputStream(inputFilePath));

		final long startTime = System.nanoTime();

		final Compressor compressor = new HuffmanCompressor(byteGroupSize);

		try (OutputStream outputStream =
				new BufferedOutputStream(Files.newOutputStream(outputFilePath))) {
			compressor.compress(inputSource, outputStream);
		} catch (IOException | RuntimeException e) {
			Files.deleteIfExists(outputFilePath);
			throw e;
		}

		final long endTime = System.nanoTime();
		final long elapsedNanoSeconds = endTime - startTime;

		final long originalSize = Files.size(inputFilePath);
		final long compressedSize = Files.size(outputFilePath);
		final double compressionRatio = (double) compressedSize / originalSize;

		System.out.println("Compressed file:   " + outputFilePath.toAbsolutePath());
		System.out
				.println("Original size:     " + ByteSizeFormatter.format(originalSize)
						+ " (" + originalSize + " bytes)");
		System.out.println(
				"Compressed size:   " + ByteSizeFormatter.format(compressedSize) + " ("
						+ compressedSize + " bytes)");
		System.out.println("Compression ratio: " + (originalSize == 0 ? "N/A"
				: String.format("%.4f", compressionRatio)));
		System.out.println(
				"Compression time:  " + DurationFormatter.format(elapsedNanoSeconds)
						+ " (" + elapsedNanoSeconds + "ns)");
	}

	private static void decompressFile(Path inputFilePath) throws IOException {
		final String inputFileName = inputFilePath.getFileName().toString();

		if (!inputFileName.endsWith(COMPRESSION_SUFFIX)
				|| inputFileName.length() == COMPRESSION_SUFFIX.length()) {
			System.err.println("Error: Expected a compressed file with the '"
					+ COMPRESSION_SUFFIX + "' extension: " + inputFilePath);
			System.exit(1);
		}

		final Path outputFilePath = inputFilePath
				.resolveSibling(DECOMPRESSION_PREFIX + inputFileName.substring(0,
						inputFileName.length() - COMPRESSION_SUFFIX.length()));

		System.out.println("Decompressing file: " + inputFilePath.toAbsolutePath());

		final InputSource inputSource =
				() -> new BufferedInputStream(Files.newInputStream(inputFilePath));

		final long startTime = System.nanoTime();

		final Decompressor decompressor = new HuffmanDecompressor();

		try (OutputStream outputStream =
				new BufferedOutputStream(Files.newOutputStream(outputFilePath))) {
			decompressor.decompress(inputSource, outputStream);
		} catch (IOException | RuntimeException e) {
			Files.deleteIfExists(outputFilePath);
			throw e;
		}

		final long endTime = System.nanoTime();
		final long elapsedNanoSeconds = endTime - startTime;

		System.out
				.println("Extracted file:      " + outputFilePath.toAbsolutePath());
		System.out.println(
				"Decompression time:  " + DurationFormatter.format(elapsedNanoSeconds)
						+ " (" + elapsedNanoSeconds + "ns)");
	}

	private static void printUsage() {
		System.err
				.println("Usage: java -jar huffman_" + ID + ".jar <command> [<args>]");
		System.err.println();
		System.err.println("Commands:");
		System.err.println(
				"  c <input-file> <n>    Compress the input file using byte group size <n>");
		System.err.println("  d <input-file>        Decompress the input file");
	}
}
