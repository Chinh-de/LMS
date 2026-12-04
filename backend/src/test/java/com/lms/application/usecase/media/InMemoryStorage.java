package com.lms.application.usecase.media;

import com.lms.application.port.media.MediaStorage;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.OptionalLong;

class InMemoryStorage implements MediaStorage {

    final Map<String, byte[]> objects = new HashMap<>();
    final List<String> uploads = new ArrayList<>();

    public URI presignUpload(String key, String contentType, long size, Duration ttl) {
        return URI.create("http://storage.test/" + key);
    }

    public String startMultipart(String key, String contentType) {
        return "upload-" + key;
    }

    public URI presignPart(String key, String uploadId, int partNumber, long size, Duration ttl) {
        return URI.create("http://storage.test/" + key + "?part=" + partNumber);
    }

    public void completeMultipart(String key, long expectedSize) {
    }

    public URI presignDownload(String key, Duration ttl, String downloadName) {
        return URI.create("http://storage.test/" + key + "?signed");
    }

    public String readText(String key) {
        return new String(objects.get(key), java.nio.charset.StandardCharsets.UTF_8);
    }

    public OptionalLong size(String key) {
        var bytes = objects.get(key);
        return bytes == null ? OptionalLong.empty() : OptionalLong.of(bytes.length);
    }

    public byte[] readHead(String key, int length) {
        var bytes = objects.get(key);
        return Arrays.copyOf(bytes, Math.min(length, bytes.length));
    }

    public void copy(String fromKey, String toKey) {
        objects.put(toKey, objects.get(fromKey));
    }

    public void delete(String key) {
        objects.remove(key);
    }

    public void download(String key, Path target) {
        try {
            Files.write(target, objects.get(key));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    public void upload(String key, Path source, String contentType) {
        try {
            objects.put(key, Files.readAllBytes(source));
            uploads.add(key);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
