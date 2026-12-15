package com.delverlab.server.file.model;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "delverlab.storage")
public record StorageProperties(String localPath) {

	public StorageProperties {
		if (localPath == null || localPath.isBlank()) {
			localPath = "./data/blobs";
		}
	}

}
