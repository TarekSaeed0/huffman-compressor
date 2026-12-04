package com.github.tareksaeed0;

import java.io.InputStream;
import java.io.OutputStream;
import java.util.function.Supplier;
import java.io.IOException;

public interface Compressor {
	void compress(Supplier<InputStream> inputStreamSupplier,
			OutputStream outputStream) throws IOException;
}
