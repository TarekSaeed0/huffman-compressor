package com.github.tareksaeed0.io;

import java.io.IOException;
import java.io.InputStream;

@FunctionalInterface
public interface InputSource {
	InputStream open() throws IOException;
}
