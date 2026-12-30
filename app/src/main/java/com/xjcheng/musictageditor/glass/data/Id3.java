package com.xjcheng.musictageditor.glass.data;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.Charset;
import java.nio.charset.CodingErrorAction;
import java.util.Locale;

public final class Id3 {
    private static final int MAX_TAG_BYTES = 50331648;
    private static final int WRITE_PADDING = 1024;

    public static class Tag {
        public String title = "";
        public String artist = "";
        public String album = "";
        public String albumArtist = "";
        public String year = "";
        public String track = "";
        public String disc = "";
        public String genre = "";
        public String lyricist = "";
        public String composer = "";
        public String comment = "";
        public String lyrics = "";
        public byte[] cover = null;
    }

    private Id3() {
    }

    public static Tag read(File file) throws IOException {
        Tag tag = new Tag();
        byte[] readTagRegion = readTagRegion(file);
        if (readTagRegion == null) {
            return tag;
        }
        try {
            parseTag(readTagRegion, tag);
        } catch (Throwable unused) {
        }
        return tag;
    }

    public static byte[] readCoverOnly(File file) {
        try {
            return read(file).cover;
        } catch (Throwable unused) {
            return null;
        }
    }

    private static byte[] readTagRegion(File file) throws IOException {
        RandomAccessFile randomAccessFile = new RandomAccessFile(file, "r");
        try {
            long length = randomAccessFile.length();
            if (length < 10) {
                return null;
            }
            byte[] bArr = new byte[10];
            randomAccessFile.readFully(bArr);
            if (bArr[0] == 73 && bArr[1] == 68 && bArr[2] == 51) {
                int i = bArr[3] & 255;
                if (i >= 2 && i <= 4) {
                    int syncsafe = syncsafe(bArr, 6);
                    if (syncsafe > 0 && syncsafe <= MAX_TAG_BYTES) {
                        int min = (int) Math.min(syncsafe, length - 10);
                        byte[] bArr2 = new byte[min + 10];
                        System.arraycopy(bArr, 0, bArr2, 0, 10);
                        if (min > 0) {
                            randomAccessFile.readFully(bArr2, 10, min);
                        }
                        return bArr2;
                    }
                    return null;
                }
                return null;
            }
            return null;
        } finally {
            randomAccessFile.close();
        }
    }

    private static void parseTag(byte[] bArr, Tag tag) {
        byte[] data = bArr;
        int version = data[3] & 255;
        int flags = data[5] & 255;
        int end = Math.min(data.length, syncsafe(data, 6) + 10);
        int pos = 10;
        if ((flags & 0x40) != 0) {
            int extSize = 0;
            try {
                extSize = version >= 4 ? syncsafe(data, 10) : be32(data, 10) + 4;
            } catch (Throwable ignored) {
            }
            if (extSize > 0) {
                pos = extSize + 10;
                if ((flags & 0x80) != 0) {
                    ByteArrayOutputStream out = new ByteArrayOutputStream(Math.max(0, end - pos));
                    while (pos < end) {
                        out.write(data[pos]);
                        if ((data[pos] & 255) == 255 && pos + 1 < end && data[pos + 1] == 0) {
                            pos++;
                        }
                        pos++;
                    }
                    data = out.toByteArray();
                    end = data.length;
                    pos = 0;
                }
            }
        } else if ((flags & 0x80) != 0) {
            ByteArrayOutputStream out = new ByteArrayOutputStream(Math.max(0, end - 10));
            int p = 10;
            while (p < end) {
                out.write(data[p]);
                if ((data[p] & 255) == 255 && p + 1 < end && data[p + 1] == 0) {
                    p++;
                }
                p++;
            }
            data = out.toByteArray();
            end = data.length;
            pos = 0;
        }
        if (version == 2) {
            while (pos + 6 <= end) {
                if (data[pos] == 0) {
                    return;
                }
                String id = new String(data, pos, 3, Charset.forName("ISO-8859-1"));
                int size = ((data[pos + 3] & 255) << 16) | ((data[pos + 4] & 255) << 8) | (data[pos + 5] & 255);
                int dataOff = pos + 6;
                if (size <= 0 || dataOff + size > end) {
                    return;
                }
                pos = dataOff + size;
                if ("TT2".equals(id)) {
                    tag.title = decodeText(data, dataOff, size);
                } else if ("TP1".equals(id)) {
                    tag.artist = decodeText(data, dataOff, size);
                } else if ("TAL".equals(id)) {
                    tag.album = decodeText(data, dataOff, size);
                } else if ("TP2".equals(id)) {
                    tag.albumArtist = decodeText(data, dataOff, size);
                } else if ("TYE".equals(id)) {
                    tag.year = takeYear(decodeText(data, dataOff, size));
                } else if ("TRK".equals(id)) {
                    tag.track = decodeText(data, dataOff, size);
                } else if ("TPA".equals(id)) {
                    tag.disc = decodeText(data, dataOff, size);
                } else if ("TCO".equals(id)) {
                    tag.genre = decodeText(data, dataOff, size);
                } else if ("TXT".equals(id)) {
                    tag.lyricist = decodeText(data, dataOff, size);
                } else if ("TCM".equals(id)) {
                    tag.composer = decodeText(data, dataOff, size);
                } else if ("TXX".equals(id)) {
                    parseTxxx(data, dataOff, size, tag);
                } else if ("COM".equals(id)) {
                    if (tag.comment.isEmpty()) {
                        tag.comment = decodeUslt(data, dataOff, size);
                    }
                    if (tag.lyrics.isEmpty() && looksLikeLyrics(tag.comment)) {
                        tag.lyrics = tag.comment;
                    }
                } else if ("ULT".equals(id)) {
                    if (tag.lyrics.isEmpty()) {
                        tag.lyrics = decodeUslt(data, dataOff, size);
                    }
                } else if ("PIC".equals(id)) {
                    if (tag.cover == null) {
                        parsePicV22(data, dataOff, size, tag);
                    }
                }
            }
            return;
        }
        while (pos + 10 <= end) {
            if (data[pos] == 0) {
                return;
            }
            String id = new String(data, pos, 4, Charset.forName("ISO-8859-1"));
            int size = version >= 4 ? syncsafe(data, pos + 4) : be32(data, pos + 4);
            int frameFlags = ((data[pos + 8] & 255) << 8) | (data[pos + 9] & 255);
            int next = pos + 10 + size;
            if (size <= 0 || next > end) {
                return;
            }
            int skip = 0;
            if (version < 4) {
                if ((frameFlags & 0xC0) == 0 && (frameFlags & 0x20) != 0) {
                    skip = 1;
                }
            } else if ((frameFlags & 8) == 0 && (frameFlags & 64) == 0) {
                if ((frameFlags & 1) != 0) {
                    skip = 4;
                }
                if ((frameFlags & 32) != 0) {
                    skip++;
                }
            }
            int dataOff = pos + 10 + skip;
            int dataLen = size - skip;
            pos = next;
            if (dataLen <= 0) {
                continue;
            }
            if ("TIT2".equals(id)) {
                tag.title = decodeText(data, dataOff, dataLen);
            } else if ("TPE1".equals(id)) {
                tag.artist = decodeText(data, dataOff, dataLen);
            } else if ("TALB".equals(id)) {
                tag.album = decodeText(data, dataOff, dataLen);
            } else if ("TPE2".equals(id)) {
                tag.albumArtist = decodeText(data, dataOff, dataLen);
            } else if ("TDRC".equals(id) || "TYER".equals(id)) {
                if (tag.year.isEmpty()) {
                    tag.year = takeYear(decodeText(data, dataOff, dataLen));
                }
            } else if ("TRCK".equals(id)) {
                tag.track = decodeText(data, dataOff, dataLen);
            } else if ("TPOS".equals(id)) {
                tag.disc = decodeText(data, dataOff, dataLen);
            } else if ("TCON".equals(id)) {
                tag.genre = decodeText(data, dataOff, dataLen);
            } else if ("TEXT".equals(id)) {
                tag.lyricist = decodeText(data, dataOff, dataLen);
            } else if ("TCOM".equals(id)) {
                tag.composer = decodeText(data, dataOff, dataLen);
            } else if ("TXXX".equals(id)) {
                parseTxxx(data, dataOff, dataLen, tag);
            } else if ("COMM".equals(id)) {
                if (tag.comment.isEmpty()) {
                    tag.comment = decodeUslt(data, dataOff, dataLen);
                }
                if (tag.lyrics.isEmpty() && looksLikeLyrics(tag.comment)) {
                    tag.lyrics = tag.comment;
                }
            } else if ("USLT".equals(id)) {
                if (tag.lyrics.isEmpty()) {
                    String u = decodeUslt(data, dataOff, dataLen);
                    if (u != null && !u.trim().isEmpty()) {
                        tag.lyrics = u;
                    }
                }
            } else if ("APIC".equals(id)) {
                if (tag.cover == null) {
                    parseApic(data, dataOff, dataLen, tag);
                }
            }
        }
    }

    private static String takeYear(String str) {
        if (str == null) {
            return "";
        }
        String trim = str.trim();
        if (trim.length() >= 4) {
            String substring = trim.substring(0, 4);
            if (Character.isDigit(substring.charAt(0)) && Character.isDigit(substring.charAt(1)) && Character.isDigit(substring.charAt(2)) && Character.isDigit(substring.charAt(3))) {
                return substring;
            }
        }
        return trim;
    }

    private static boolean looksLikeLyrics(String str) {
        return str != null && str.length() >= 4 && str.contains("[") && str.contains(":") && str.contains("]");
    }

    private static String decodeText(byte[] bArr, int i, int i2) {
        if (i2 <= 1) {
            return "";
        }
        int i3 = bArr[i] & 255;
        String text;
        if (i3 == 0) {
            text = decodeUnknown(bArr, i + 1, i2 - 1);
        } else if (i3 == 1) {
            text = decodeUtf16Smart(bArr, i + 1, i2 - 1);
        } else if (i3 == 2) {
            text = new String(bArr, i + 1, i2 - 1, Charset.forName("UTF-16BE"));
        } else if (i3 == 3) {
            text = new String(bArr, i + 1, i2 - 1, Charset.forName("UTF-8"));
        } else {
            text = new String(bArr, i + 1, i2 - 1, Charset.forName("ISO-8859-1"));
        }
        return cleanText(text);
    }

    private static String cleanText(String str) {
        if (str == null) {
            return "";
        }
        String trimNul = trimNul(str);
        if (trimNul.indexOf(0) < 0) {
            return trimNul;
        }
        String[] split = trimNul.split("\\u0000+");
        StringBuilder sb = new StringBuilder();
        for (String str2 : split) {
            String trim = str2.trim();
            if (!trim.isEmpty()) {
                if (sb.length() > 0) {
                    sb.append(" / ");
                }
                sb.append(trim);
            }
        }
        return sb.toString();
    }

    private static String decodeUnknown(byte[] bArr, int i, int i2) {
        for (int i3 = i; i3 < i + i2; i3++) {
            if ((bArr[i3] & 128) != 0) {
                try {
                    return Charset.forName("UTF-8").newDecoder().onMalformedInput(CodingErrorAction.REPORT).onUnmappableCharacter(CodingErrorAction.REPORT).decode(ByteBuffer.wrap(bArr, i, i2)).toString();
                } catch (CharacterCodingException unused) {
                    return new String(bArr, i, i2, Charset.forName("GBK"));
                }
            }
        }
        return new String(bArr, i, i2, Charset.forName("ISO-8859-1"));
    }

    private static String decodeUtf16Smart(byte[] bArr, int i, int i2) {
        if (i2 < 2) {
            return "";
        }
        int i3 = bArr[i] & 255;
        int i4 = bArr[i + 1] & 255;
        try {
            if (i3 == 255 && i4 == 254) {
                return new String(bArr, i + 2, i2 - 2, "UTF-16LE");
            }
            if (i3 == 254 && i4 == 255) {
                return new String(bArr, i + 2, i2 - 2, "UTF-16BE");
            }
            String str = new String(bArr, i, i2, "UTF-16BE");
            String str2 = new String(bArr, i, i2, "UTF-16LE");
            return scoreReadable(str2) >= scoreReadable(str) ? str2 : str;
        } catch (Exception unused) {
            return "";
        }
    }

    private static int scoreReadable(String str) {
        int min = Math.min(str.length(), 400);
        int i = 0;
        for (int i2 = 0; i2 < min; i2++) {
            char charAt = str.charAt(i2);
            if (charAt == 0 || charAt == 65533) {
                i -= 4;
            } else if (charAt < ' ' || charAt > '~') {
                if (charAt != '\n' && charAt != '\r' && charAt != '\t') {
                    if ((charAt >= 19968 && charAt <= 40959) || ((charAt >= 12288 && charAt <= 12351) || ((charAt >= 65280 && charAt <= 65519) || ((charAt >= 12352 && charAt <= 12543) || (charAt >= 44032 && charAt <= 55215))))) {
                        i += 3;
                    } else if (charAt < ' ' || (charAt >= 57344 && charAt <= 63743)) {
                        i -= 3;
                    }
                }
                i++;
            } else {
                i += 2;
            }
        }
        return i;
    }

    private static String decodeUslt(byte[] bArr, int i, int i2) {
        if (i2 < 5) {
            return "";
        }
        int i3 = bArr[i] & 255;
        int i4 = i2 + i;
        int i5 = i + 4;
        if (i3 == 0 || i3 == 3) {
            while (i5 < i4 && bArr[i5] != 0) {
                i5++;
            }
            int i6 = i5 + 1;
            if (i6 >= i4) {
                return "";
            }
            if (i3 == 3) {
                return trimNul(new String(bArr, i6, i4 - i6, Charset.forName("UTF-8")));
            }
            return trimNul(decodeUnknown(bArr, i6, i4 - i6));
        }
        while (true) {
            int i7 = i5 + 1;
            if (i7 < i4) {
                if (bArr[i5] == 0 && bArr[i7] == 0) {
                    i5 += 2;
                    break;
                }
                i5 += 2;
            } else {
                break;
            }
        }
        if (i5 >= i4) {
            return "";
        }
        String decodeUtf16Smart = decodeUtf16Smart(bArr, i5, i4 - i5);
        if (decodeUtf16Smart.startsWith("\ufeff")) {
            decodeUtf16Smart = decodeUtf16Smart.substring(1);
        }
        return trimNul(decodeUtf16Smart);
    }

    private static void parseTxxx(byte[] bArr, int i, int i2, Tag tag) {
        int i3;
        int min;
        String decodeUtf16Smart;
        String decodeUtf16Smart2;
        String str;
        if (i2 < 2) {
            return;
        }
        int i4 = bArr[i] & 255;
        int i5 = i2 + i;
        int i6 = i + 1;
        if (i4 == 0 || i4 == 3) {
            i3 = i6;
            while (i3 < i5 && bArr[i3] != 0) {
                i3++;
            }
            min = Math.min(i5, i3 + 1);
        } else {
            i3 = i6;
            while (true) {
                int i7 = i3 + 1;
                if (i7 >= i5 || (bArr[i3] == 0 && bArr[i7] == 0)) {
                    break;
                } else {
                    i3 += 2;
                }
            }
            min = Math.min(i5, i3 + 2);
        }
        if (min >= i5) {
            return;
        }
        if (i4 == 0) {
            decodeUtf16Smart = decodeUnknown(bArr, i6, Math.max(0, (i3 - i) - 1));
        } else if (i4 == 3) {
            decodeUtf16Smart = trimNul(new String(bArr, i6, Math.max(0, (i3 - i) - 1), Charset.forName("UTF-8")));
        } else {
            decodeUtf16Smart = decodeUtf16Smart(bArr, i6, Math.max(0, (i3 - i) - 1));
        }
        String upperCase = decodeUtf16Smart == null ? "" : decodeUtf16Smart.toUpperCase(Locale.ROOT);
        if (tag.lyrics.isEmpty()) {
            if (upperCase.contains("LYRIC") || upperCase.contains("UNSYNCED")) {
                if (i4 == 0) {
                    decodeUtf16Smart2 = decodeUnknown(bArr, min, i5 - min);
                } else if (i4 == 3) {
                    decodeUtf16Smart2 = new String(bArr, min, i5 - min, Charset.forName("UTF-8"));
                } else if (i4 == 2) {
                    decodeUtf16Smart2 = new String(bArr, min, i5 - min, Charset.forName("UTF-16BE"));
                } else {
                    decodeUtf16Smart2 = decodeUtf16Smart(bArr, min, i5 - min);
                }
                String trimNul = trimNul(decodeUtf16Smart2);
                if (trimNul.startsWith("\ufeff")) {
                    trimNul = trimNul.substring(1);
                }
                if (trimNul.trim().length() > 0) {
                    tag.lyrics = trimNul;
                }
            }
        }
    }

    private static void parseApic(byte[] bArr, int i, int i2, Tag tag) {
        int i3;
        int i4 = i2 + i;
        int i5 = bArr[i] & 255;
        do {
            i++;
            if (i >= i4) {
                break;
            }
        } while (bArr[i] != 0);
        if (i + 1 >= i4) {
            return;
        }
        int i6 = i + 2;
        if (i5 != 0 && i5 != 3) {
            while (true) {
                int i7 = i6 + 1;
                if (i7 < i4) {
                    if (bArr[i6] == 0 && bArr[i7] == 0) {
                        i6 += 2;
                        break;
                    }
                    i6 += 2;
                } else {
                    break;
                }
            }
        } else {
            while (i6 < i4 && bArr[i6] != 0) {
                i6++;
            }
            i6++;
        }
        if (i6 >= i4 || (i3 = i4 - i6) < 50) {
            return;
        }
        byte[] bArr2 = new byte[i3];
        System.arraycopy(bArr, i6, bArr2, 0, i3);
        tag.cover = bArr2;
    }

    private static void parsePicV22(byte[] bArr, int i, int i2, Tag tag) {
        int i3;
        int i4 = i2 + i;
        int i5 = bArr[i] & 255;
        if (i + 4 > i4) {
            return;
        }
        int i6 = i + 5;
        if (i5 != 0 && i5 != 3) {
            while (true) {
                int i7 = i6 + 1;
                if (i7 < i4) {
                    if (bArr[i6] == 0 && bArr[i7] == 0) {
                        i6 += 2;
                        break;
                    }
                    i6 += 2;
                } else {
                    break;
                }
            }
        } else {
            while (i6 < i4 && bArr[i6] != 0) {
                i6++;
            }
            i6++;
        }
        if (i6 >= i4 || (i3 = i4 - i6) < 50) {
            return;
        }
        byte[] bArr2 = new byte[i3];
        System.arraycopy(bArr, i6, bArr2, 0, i3);
        tag.cover = bArr2;
    }

    public static void writeMp3(File file, Tag tag) throws IOException {
        writeMp3(file, tag, 3);
    }

    public static void writeMp3(File file, Tag tag, int id3Version) throws IOException {
        int version = id3Version == 4 ? 4 : 3;
        if (file == null || !file.isFile()) {
            throw new IOException("文件不存在");
        }
        if (!file.canWrite() || (file.getParentFile() != null && !file.getParentFile().canWrite())) {
            throw new IOException("文件所在目录是只读的，无法写入");
        }
        byte[] buildTag = buildTag(tag, 0, version);
        long audioStart = 0;
        RandomAccessFile raf = new RandomAccessFile(file, "r");
        try {
            long len = raf.length();
            if (len >= 10) {
                byte[] hdr = new byte[10];
                raf.readFully(hdr);
                if (hdr[0] == 73 && hdr[1] == 68 && hdr[2] == 51) {
                    int ver = hdr[3] & 255;
                    int size = syncsafe(hdr, 6);
                    long tagEnd = size + 10L;
                    if (ver >= 4 && (hdr[5] & 16) != 0) {
                        tagEnd += 10;
                    }
                    if (size > 0 && tagEnd <= len) {
                        audioStart = tagEnd;
                    }
                }
            }
        } finally {
            raf.close();
        }
        if (audioStart >= buildTag.length && audioStart <= 2147483647L) {
            int pad = (int) (audioStart - buildTag.length);
            if (pad > 0) {
                buildTag = buildTag(tag, pad, version);
            }
            RandomAccessFile rw = new RandomAccessFile(file, "rw");
            try {
                rw.seek(0L);
                rw.write(buildTag);
            } finally {
                rw.close();
            }
            return;
        }
        byte[] newTag = buildTag(tag, WRITE_PADDING, version);
        File tmp = new File(file.getParentFile() != null ? file.getParentFile() : new File("."), ".mtg_" + System.nanoTime() + ".tmp");
        FileInputStream in = new FileInputStream(file);
        FileOutputStream out = new FileOutputStream(tmp);
        try {
            out.write(newTag);
            FileChannel chIn = in.getChannel();
            long total = chIn.size();
            long pos = audioStart;
            while (pos < total) {
                long n = chIn.transferTo(pos, Math.min(8388608L, total - pos), out.getChannel());
                if (n <= 0) {
                    break;
                }
                pos += n;
            }
        } finally {
            try { out.close(); } catch (Throwable ignored) {}
            try { in.close(); } catch (Throwable ignored) {}
        }
        if (tmp.renameTo(file)) {
            return;
        }
        try {
            copyFile(tmp, file);
        } finally {
            tmp.delete();
        }
    }

    private static void copyFile(File file, File file2) throws IOException {
        FileInputStream fileInputStream = new FileInputStream(file);
        try {
            FileOutputStream fileOutputStream = new FileOutputStream(file2);
            try {
                byte[] bArr = new byte[65536];
                while (true) {
                    int read = fileInputStream.read(bArr);
                    if (read <= 0) {
                        return;
                    } else {
                        fileOutputStream.write(bArr, 0, read);
                    }
                }
            } finally {
                fileOutputStream.close();
            }
        } finally {
            fileInputStream.close();
        }
    }

    public static byte[] buildTag(Tag tag, int i) throws IOException {
        return buildTag(tag, i, 3);
    }

    public static byte[] buildTag(Tag tag, int i, int id3Version) throws IOException {
        int version = id3Version == 4 ? 4 : 3;
        ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
        addTextFrame(byteArrayOutputStream, "TIT2", tag.title);
        addTextFrame(byteArrayOutputStream, "TPE1", tag.artist);
        addTextFrame(byteArrayOutputStream, "TALB", tag.album);
        addTextFrame(byteArrayOutputStream, "TPE2", tag.albumArtist);
        addTextFrame(byteArrayOutputStream, version >= 4 ? "TDRC" : "TYER", tag.year);
        addTextFrame(byteArrayOutputStream, "TRCK", tag.track);
        addTextFrame(byteArrayOutputStream, "TPOS", tag.disc);
        addTextFrame(byteArrayOutputStream, "TCON", tag.genre);
        addTextFrame(byteArrayOutputStream, "TEXT", tag.lyricist);
        addTextFrame(byteArrayOutputStream, "TCOM", tag.composer);
        if (tag.comment != null && tag.comment.trim().length() > 0) {
            addCommFrame(byteArrayOutputStream, tag.comment);
        }
        if (tag.lyrics != null && tag.lyrics.trim().length() > 0) {
            addUsltFrame(byteArrayOutputStream, tag.lyrics);
        }
        if (tag.cover != null && tag.cover.length > 0) {
            addApicFrame(byteArrayOutputStream, tag.cover);
        }
        byte[] byteArray = byteArrayOutputStream.toByteArray();
        int length = byteArray.length + Math.max(0, i);
        byte[] bArr = new byte[length + 10];
        bArr[0] = 73;
        bArr[1] = 68;
        bArr[2] = 51;
        bArr[3] = (byte) version;
        bArr[4] = 0;
        bArr[5] = 0;
        bArr[6] = (byte) ((length >> 21) & 127);
        bArr[7] = (byte) ((length >> 14) & 127);
        bArr[8] = (byte) ((length >> 7) & 127);
        bArr[9] = (byte) (length & 127);
        System.arraycopy(byteArray, 0, bArr, 10, byteArray.length);
        return bArr;
    }

    private static void addTextFrame(ByteArrayOutputStream byteArrayOutputStream, String str, String str2) throws IOException {
        if (str2 == null || str2.trim().length() == 0) {
            return;
        }
        byte[] bytes = str2.getBytes("UTF-16");
        int length = bytes.length + 1;
        byteArrayOutputStream.write(str.getBytes("ISO-8859-1"), 0, 4);
        writeBe32(byteArrayOutputStream, length);
        byteArrayOutputStream.write(0);
        byteArrayOutputStream.write(0);
        byteArrayOutputStream.write(1);
        byteArrayOutputStream.write(bytes);
    }

    private static void addCommFrame(ByteArrayOutputStream byteArrayOutputStream, String str) throws IOException {
        byte[] bytes = str.getBytes("UTF-16");
        int length = bytes.length + 8;
        byteArrayOutputStream.write("COMM".getBytes("ISO-8859-1"), 0, 4);
        writeBe32(byteArrayOutputStream, length);
        byteArrayOutputStream.write(0);
        byteArrayOutputStream.write(0);
        byteArrayOutputStream.write(1);
        byteArrayOutputStream.write(101);
        byteArrayOutputStream.write(110);
        byteArrayOutputStream.write(103);
        byteArrayOutputStream.write(255);
        byteArrayOutputStream.write(254);
        byteArrayOutputStream.write(0);
        byteArrayOutputStream.write(0);
        byteArrayOutputStream.write(bytes);
    }

    private static void addUsltFrame(ByteArrayOutputStream byteArrayOutputStream, String str) throws IOException {
        byte[] bytes = str.getBytes("UTF-16");
        int length = bytes.length + 8;
        byteArrayOutputStream.write("USLT".getBytes("ISO-8859-1"), 0, 4);
        writeBe32(byteArrayOutputStream, length);
        byteArrayOutputStream.write(0);
        byteArrayOutputStream.write(0);
        byteArrayOutputStream.write(1);
        byteArrayOutputStream.write(101);
        byteArrayOutputStream.write(110);
        byteArrayOutputStream.write(103);
        byteArrayOutputStream.write(255);
        byteArrayOutputStream.write(254);
        byteArrayOutputStream.write(0);
        byteArrayOutputStream.write(0);
        byteArrayOutputStream.write(bytes);
    }

    private static void addApicFrame(ByteArrayOutputStream byteArrayOutputStream, byte[] bArr) throws IOException {
        String str;
        if (bArr.length > 4 && (bArr[0] & 255) == 137 && bArr[1] == 80 && bArr[2] == 78 && bArr[3] == 71) {
            str = "image/png";
        } else {
            str = "image/jpeg";
        }
        byte[] bytes = str.concat("\u0000").getBytes("ISO-8859-1");
        int length = bytes.length + 3 + bArr.length;
        byteArrayOutputStream.write("APIC".getBytes("ISO-8859-1"), 0, 4);
        writeBe32(byteArrayOutputStream, length);
        byteArrayOutputStream.write(0);
        byteArrayOutputStream.write(0);
        byteArrayOutputStream.write(0);
        byteArrayOutputStream.write(bytes);
        byteArrayOutputStream.write(3);
        byteArrayOutputStream.write(0);
        byteArrayOutputStream.write(bArr);
    }

    private static void writeBe32(ByteArrayOutputStream byteArrayOutputStream, int i) {
        byteArrayOutputStream.write((i >> 24) & 255);
        byteArrayOutputStream.write((i >> 16) & 255);
        byteArrayOutputStream.write((i >> 8) & 255);
        byteArrayOutputStream.write(i & 255);
    }

    public static int syncsafe(byte[] bArr, int i) {
        return (bArr[i + 3] & Byte.MAX_VALUE) | ((bArr[i] & Byte.MAX_VALUE) << 21) | ((bArr[i + 1] & Byte.MAX_VALUE) << 14) | ((bArr[i + 2] & Byte.MAX_VALUE) << 7);
    }

    public static int be32(byte[] bArr, int i) {
        return (bArr[i + 3] & 255) | ((bArr[i] & 255) << 24) | ((bArr[i + 1] & 255) << 16) | ((bArr[i + 2] & 255) << 8);
    }

    private static String trimNul(String str) {
        if (str == null) {
            return "";
        }
        int length = str.length();
        while (length > 0 && str.charAt(length - 1) == 0) {
            length--;
        }
        return str.substring(0, length);
    }
}
