package com.delverlab.server.file.repository;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.DigestInputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

import com.delverlab.server.file.model.StorageProperties;
import org.springframework.stereotype.Component;

@Component
public class LocalBlobStorage implements BlobStorage {

	private static final HexFormat HEX = HexFormat.of();

	private final Path rootDir;

	public LocalBlobStorage(StorageProperties properties) {
		this.rootDir = Path.of(properties.localPath()).toAbsolutePath().normalize();
	}

	@Override
	public StoredBlob store(String storageKey, InputStream content) throws IOException {
		Path target = resolveSafePath(storageKey);
		Files.createDirectories(target.getParent());
		Path temp = Files.createTempFile(target.getParent(), ".upload-", ".tmp");
		MessageDigest digest = sha256Digest();
		long bytesCopied = 0L;
		try (DigestInputStream in = new DigestInputStream(content, digest);
		     OutputStream out = Files.newOutputStream(temp)) {
			bytesCopied = in.transferTo(out);
		} catch (IOException ex) {
			Files.deleteIfExists(temp);
			throw ex;
		}
		Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
		return new StoredBlob(bytesCopied, HEX.formatHex(digest.digest()));
	}

	@Override
	public InputStream open(String storageKey) throws IOException {
		return Files.newInputStream(resolveSafePath(storageKey));
	}

	@Override
	public void delete(String storageKey) throws IOException {
		Files.deleteIfExists(resolveSafePath(storageKey));
	}

	@Override
	public boolean exists(String storageKey) {
		return Files.exists(resolveSafePath(storageKey));
	}

	private Path resolveSafePath(String storageKey) {
		Path resolved = rootDir.resolve(storageKey).normalize();
		if (!resolved.startsWith(rootDir)) {
			throw new IllegalArgumentException("Invalid storage key path: " + storageKey);
		}
		return resolved;
	}

	private static MessageDigest sha256Digest() {
		try {
			return MessageDigest.getInstance("SHA-256");
		} catch (NoSuchAlgorithmException ex) {
			throw new IllegalStateException("SHA-256 unavailable", ex);
		}
	}

}
