package com.github.tareksaeed0;

import java.io.OutputStream;
import com.github.tareksaeed0.io.InputSource;
import java.io.IOException;

public interface Decompressor {
	void decompress(InputSource inputSource, OutputStream outputStream)
			throws IOException;
}
