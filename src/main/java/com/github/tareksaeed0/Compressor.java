package com.github.tareksaeed0;

import java.io.OutputStream;
import com.github.tareksaeed0.io.InputSource;
import java.io.IOException;

public interface Compressor {
	void compress(InputSource inputSource, OutputStream outputStream)
			throws IOException;
}
