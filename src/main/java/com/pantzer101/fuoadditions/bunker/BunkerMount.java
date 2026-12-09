package com.pantzer101.fuoadditions.bunker;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.NonWritableChannelException;
import java.nio.channels.SeekableByteChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;

import dan200.computercraft.api.filesystem.FileAttributes;
import dan200.computercraft.api.filesystem.FileOperationException;
import dan200.computercraft.api.filesystem.Mount;

/** The bunker's clue files, shown read-only as a folder on the computer next to the lock. */
public class BunkerMount implements Mount {
    private final Map<String, byte[]> files = new LinkedHashMap<>();

    public BunkerMount(Map<String, String> files) {
        files.forEach((path, text) -> this.files.put(path, text.getBytes(StandardCharsets.UTF_8)));
    }

    @Override
    public boolean exists(String path) {
        return files.containsKey(path) || isDirectory(path);
    }

    @Override
    public boolean isDirectory(String path) {
        if (path.isEmpty()) return true;
        String prefix = path + "/";
        return files.keySet().stream().anyMatch(p -> p.startsWith(prefix));
    }

    @Override
    public void list(String path, List<String> contents) throws IOException {
        if (!isDirectory(path)) throw new FileOperationException(path, "Not a directory");
        String prefix = path.isEmpty() ? "" : path + "/";
        TreeSet<String> names = new TreeSet<>();
        for (String file : files.keySet()) {
            if (!file.startsWith(prefix)) continue;
            String rest = file.substring(prefix.length());
            int slash = rest.indexOf('/');
            names.add(slash < 0 ? rest : rest.substring(0, slash));
        }
        contents.addAll(names);
    }

    @Override
    public long getSize(String path) throws IOException {
        if (isDirectory(path)) return 0;
        byte[] data = files.get(path);
        if (data == null) throw new FileOperationException(path, "No such file");
        return data.length;
    }

    @Override
    public BasicFileAttributes getAttributes(String path) throws IOException {
        if (!exists(path)) throw new FileOperationException(path, "No such file");
        return new FileAttributes(isDirectory(path), getSize(path));
    }

    @Override
    public SeekableByteChannel openForRead(String path) throws IOException {
        byte[] data = files.get(path);
        if (data == null) throw new FileOperationException(path, "No such file");
        return new ReadOnlyChannel(data);
    }

    /** A read-only channel over a byte array. */
    private static final class ReadOnlyChannel implements SeekableByteChannel {
        private final byte[] data;
        private int position;
        private boolean open = true;

        ReadOnlyChannel(byte[] data) {
            this.data = data;
        }

        @Override
        public int read(ByteBuffer dst) {
            if (position >= data.length) return -1;
            int count = Math.min(dst.remaining(), data.length - position);
            dst.put(data, position, count);
            position += count;
            return count;
        }

        @Override
        public int write(ByteBuffer src) {
            throw new NonWritableChannelException();
        }

        @Override
        public long position() {
            return position;
        }

        @Override
        public SeekableByteChannel position(long newPosition) {
            position = (int) Math.clamp(newPosition, 0, data.length);
            return this;
        }

        @Override
        public long size() {
            return data.length;
        }

        @Override
        public SeekableByteChannel truncate(long size) {
            throw new NonWritableChannelException();
        }

        @Override
        public boolean isOpen() {
            return open;
        }

        @Override
        public void close() {
            open = false;
        }
    }
}
