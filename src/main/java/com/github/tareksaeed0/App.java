package com.github.tareksaeed0;

import java.io.BufferedInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

public class App {
	public static void main(String[] args) {
		if (args.length < 2) {
			printUsage();
			System.exit(1);
		}

		String command = args[0];
		Path inputFilePath = Paths.get(args[1]);

		if (!Files.exists(inputFilePath) || !Files.isRegularFile(inputFilePath)) {
			System.err
					.println("error: input file does not exist or is not a valid file: "
							+ inputFilePath);
			System.exit(1);
		}

		try {
			if (command.equalsIgnoreCase("c")) {
				if (args.length != 3) {
					System.err.println(
							"error: compression 'c' requires the number of bytes per group <n>.");
					printUsage();
					System.exit(1);
				}

				int byteGroupSize;
				try {
					byteGroupSize = Integer.parseInt(args[2]);
					if (byteGroupSize <= 0) {
						System.err
								.println("error: argument <n> must be a positive integer.");
						System.exit(1);
					}

					compressFile(inputFilePath, byteGroupSize);
				} catch (NumberFormatException e) {
					System.err
							.println("error: invalid integer value for <n>: " + args[2]);
					System.exit(1);
				}
			} else if (command.equalsIgnoreCase("d")) {
				if (args.length != 2) {
					System.err
							.println("error: decompression 'd' takes only the file path.");
					printUsage();
					System.exit(1);
				}

				decompressFile(inputFilePath);

			} else {
				System.err.println("error: unknown command '" + command + "'.");
				printUsage();
				System.exit(1);
			}
		} catch (Exception e) {
			System.err
					.println("fatal: an unexpected error occurred during execution: "
							+ e.getMessage());
			e.printStackTrace();
			System.exit(1);
		}
	}

	private static void compressFile(Path filePath, int byteGroupSize) {
		System.out.println("Compressing file: " + filePath.toAbsolutePath()
				+ " with n = " + byteGroupSize);
	}

	private static void decompressFile(Path inputFilePath) {
		System.out.println("Decompressing file: " + inputFilePath.toAbsolutePath());
	}

	private static void printUsage() {
		System.err
				.println("Usage: java -jar huffman_23010497.jar <command> [<args>]");
		System.err.println();
		System.err.println("Commands:");
		System.err.println(
				"  c <input-file> <n>    Compress the input file using byte group size <n>");
		System.err.println("  d <input-file>        Decompress the input file");
	}
}
