package com.delverlab.server.file.repository;

import java.io.IOException;
import java.io.InputStream;

public interface BlobStorage {

	StoredBlob store(String storageKey, InputStream content) throws IOException;

	InputStream open(String storageKey) throws IOException;

	void delete(String storageKey) throws IOException;

	boolean exists(String storageKey);

	record StoredBlob(long sizeBytes, String sha256) {
	}

}
