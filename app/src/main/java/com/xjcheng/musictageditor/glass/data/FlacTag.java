package com.xjcheng.musictageditor.glass.data;

import com.xjcheng.musictageditor.glass.data.Id3;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.channels.FileChannel;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;

public final class FlacTag {
    private static final int BLOCK_PADDING = 1;
    private static final int BLOCK_PICTURE = 6;
    private static final int BLOCK_STREAMINFO = 0;
    private static final int BLOCK_VORBIS_COMMENT = 4;
    private static final String[] MANAGED = {"TITLE", "ARTIST", "ALBUM", "ALBUMARTIST", "ALBUM_ARTIST", "ALBUM ARTIST", "DATE", "YEAR", "TRACKNUMBER", "TRACK", "DISCNUMBER", "DISC", "GENRE", "LYRICIST", "COMPOSER", "COMMENT", "DESCRIPTION", "LYRICS", "UNSYNCEDLYRICS", "LYRIC"};
    private static final int WRITE_PADDING = 4096;

    public static class Info {
        public int bits;
        public int channels;
        public long durationMs;
        public int sampleRate;
    }

    private FlacTag() {
    }

    private static class Block {
        byte[] data;
        int type;

        private Block() {
        }
    }

    private static boolean isManaged(String str) {
        String upperCase = str.toUpperCase(Locale.ROOT);
        String[] strArr = MANAGED;
        int length = strArr.length;
        for (int i = BLOCK_STREAMINFO; i < length; i += BLOCK_PADDING) {
            if (strArr[i].equals(upperCase)) {
                return true;
            }
        }
        return false;
    }

    public static Id3.Tag read(File file) throws IOException {
        Id3.Tag tag = new Id3.Tag();
        try {
            RandomAccessFile raf = new RandomAccessFile(file, "r");
            try {
                if (isFlac(raf)) {
                    applyBlocks(readBlocks(raf), tag);
                }
            } finally {
                raf.close();
            }
        } catch (IOException e) {
            throw e;
        } catch (Throwable unused) {
        }
        return tag;
    }

    public static byte[] readCoverOnly(File file) {
        byte[] pictureData;
        try {
            RandomAccessFile raf = new RandomAccessFile(file, "r");
            try {
                if (!isFlac(raf)) {
                    return null;
                }
                for (Block block : readBlocks(raf)) {
                    if (block.type == 6 && (pictureData = pictureData(block.data)) != null && pictureData.length > 0) {
                        return pictureData;
                    }
                }
                return null;
            } finally {
                raf.close();
            }
        } catch (Throwable unused) {
            return null;
        }
    }

    public static Info readInfo(File file) {
        try {
            RandomAccessFile raf = new RandomAccessFile(file, "r");
            try {
                if (!isFlac(raf)) {
                    return null;
                }
                for (Block block : readBlocks(raf)) {
                    if (block.type == 0 && block.data.length >= 18) {
                        byte[] bArr = block.data;
                        Info info = new Info();
                        info.sampleRate = ((bArr[10] & 255) << 12) | ((bArr[11] & 255) << 4) | ((bArr[12] & 240) >> 4);
                        info.channels = ((bArr[12] >> 1) & 7) + 1;
                        info.bits = (((bArr[12] & 1) << 4) | ((bArr[13] & 240) >> 4)) + 1;
                        long totalSamples = ((bArr[13] & 15L) << 32) | ((bArr[14] & 255L) << 24) | ((bArr[15] & 255L) << 16) | ((bArr[16] & 255L) << 8) | (bArr[17] & 255L);
                        if (info.sampleRate > 0) {
                            info.durationMs = (totalSamples * 1000L) / info.sampleRate;
                        }
                        return info;
                    }
                }
                return null;
            } finally {
                raf.close();
            }
        } catch (Throwable unused) {
            return null;
        }
    }

    private static boolean isFlac(RandomAccessFile randomAccessFile) throws IOException {
        if (randomAccessFile.length() < 8) {
            return false;
        }
        byte[] bArr = new byte[BLOCK_VORBIS_COMMENT];
        randomAccessFile.seek(0L);
        randomAccessFile.readFully(bArr);
        return bArr[BLOCK_STREAMINFO] == 102 && bArr[BLOCK_PADDING] == 76 && bArr[2] == 97 && bArr[3] == 67;
    }

    private static List<Block> readBlocks(RandomAccessFile randomAccessFile) throws IOException {
        boolean z;
        ArrayList arrayList = new ArrayList();
        randomAccessFile.seek(4L);
        do {
            int read = randomAccessFile.read();
            if (read < 0) {
                break;
            }
            z = (read & 128) != 0;
            int i = read & 127;
            byte[] bArr = new byte[3];
            randomAccessFile.readFully(bArr);
            int i2 = ((bArr[BLOCK_PADDING] & 255) << 8) | ((bArr[BLOCK_STREAMINFO] & 255) << 16) | (bArr[2] & 255);
            if (i2 < 0 || i2 > 67108864) {
                break;
            }
            byte[] bArr2 = new byte[i2];
            randomAccessFile.readFully(bArr2);
            Block block = new Block();
            block.type = i;
            block.data = bArr2;
            arrayList.add(block);
        } while (!z);
        return arrayList;
    }

    private static void applyBlocks(List<Block> list, Id3.Tag tag) {
        byte[] pictureData;
        for (Block block : list) {
            if (block.type == BLOCK_VORBIS_COMMENT) {
                parseVorbisComment(block.data, tag);
            } else if (block.type == 6 && tag.cover == null && (pictureData = pictureData(block.data)) != null && pictureData.length > 0) {
                tag.cover = pictureData;
            }
        }
    }

    private static class Comment {
        String key;
        String value;

        private Comment() {
        }
    }

    private static List<Comment> parseComments(byte[] bArr, String[] strArr) {
        int le32;
        int le322;
        int i;
        ArrayList arrayList = new ArrayList();
        try {
            if (bArr.length >= 8 && (le32 = le32(bArr, BLOCK_STREAMINFO)) >= 0) {
                int i2 = le32 + BLOCK_VORBIS_COMMENT;
                int i3 = le32 + 8;
                if (i3 <= bArr.length) {
                    if (strArr != null && strArr.length > 0) {
                        strArr[BLOCK_STREAMINFO] = new String(bArr, BLOCK_VORBIS_COMMENT, le32, "UTF-8");
                    }
                    int le323 = le32(bArr, i2);
                    int i4 = BLOCK_STREAMINFO;
                    while (i4 < le323) {
                        int i5 = i3 + BLOCK_VORBIS_COMMENT;
                        if (i5 > bArr.length || (le322 = le32(bArr, i3)) < 0 || (i = i5 + le322) > bArr.length) {
                            break;
                        }
                        String str = new String(bArr, i5, le322, "UTF-8");
                        int indexOf = str.indexOf(61);
                        if (indexOf > 0) {
                            Comment comment = new Comment();
                            comment.key = str.substring(BLOCK_STREAMINFO, indexOf);
                            comment.value = str.substring(indexOf + BLOCK_PADDING);
                            arrayList.add(comment);
                        }
                        i4 += BLOCK_PADDING;
                        i3 = i;
                    }
                }
            }
        } catch (Throwable unused) {
        }
        return arrayList;
    }

    private static void parseVorbisComment(byte[] bArr, Id3.Tag tag) {
        for (Comment comment : parseComments(bArr, null)) {
            String upperCase = comment.key.toUpperCase(Locale.ROOT);
            String trim = comment.value == null ? "" : comment.value.trim();
            if (!trim.isEmpty()) {
                upperCase.hashCode();
                switch (upperCase) {
                    case "LYRICS":
                    case "UNSYNCEDLYRICS":
                    case "LYRIC":
                        if (tag.lyrics.isEmpty()) {
                            tag.lyrics = comment.value;
                            break;
                        } else {
                            break;
                        }
                    case "ALBUM ARTIST":
                    case "ALBUM_ARTIST":
                    case "ALBUMARTIST":
                        if (tag.albumArtist.isEmpty()) {
                            tag.albumArtist = trim;
                            break;
                        } else {
                            break;
                        }
                    case "LYRICIST":
                        tag.lyricist = trim;
                        break;
                    case "TRACKNUMBER":
                    case "TRACK":
                        if (tag.track.isEmpty()) {
                            tag.track = trim;
                            break;
                        } else {
                            break;
                        }
                    case "DATE":
                    case "YEAR":
                        if (tag.year.isEmpty()) {
                            if (trim.length() >= BLOCK_VORBIS_COMMENT) {
                                trim = trim.substring(BLOCK_STREAMINFO, BLOCK_VORBIS_COMMENT);
                            }
                            tag.year = trim;
                            break;
                        } else {
                            break;
                        }
                    case "DISC":
                    case "DISCNUMBER":
                        if (tag.disc.isEmpty()) {
                            tag.disc = trim;
                            break;
                        } else {
                            break;
                        }
                    case "ALBUM":
                        tag.album = trim;
                        break;
                    case "GENRE":
                        tag.genre = trim;
                        break;
                    case "TITLE":
                        tag.title = trim;
                        break;
                    case "COMPOSER":
                        tag.composer = trim;
                        break;
                    case "DESCRIPTION":
                    case "COMMENT":
                        if (tag.comment.isEmpty()) {
                            tag.comment = trim;
                            break;
                        } else {
                            break;
                        }
                    case "ARTIST":
                        if (tag.artist.isEmpty()) {
                            tag.artist = trim;
                            break;
                        } else if (tag.artist.contains(trim)) {
                            break;
                        } else {
                            tag.artist += " / " + trim;
                            break;
                        }
                }
            }
        }
    }

    private static byte[] pictureData(byte[] bArr) {
        int be32;
        int i;
        int i2;
        int be322;
        try {
            if (bArr.length >= 32 && (be32 = be32(bArr, BLOCK_VORBIS_COMMENT)) >= 0 && (i = 8 + be32) <= bArr.length) {
                int be323 = be32(bArr, i);
                int i3 = be32 + 12;
                if (be323 >= 0 && (i2 = i3 + be323) <= bArr.length) {
                    int i4 = i2 + 16;
                    int i5 = i2 + 20;
                    if (i5 <= bArr.length && (be322 = be32(bArr, i4)) > 0 && i5 + be322 <= bArr.length) {
                        byte[] bArr2 = new byte[be322];
                        System.arraycopy(bArr, i5, bArr2, BLOCK_STREAMINFO, be322);
                        return bArr2;
                    }
                }
            }
        } catch (Throwable unused) {
        }
        return null;
    }

    public static void write(File file, Id3.Tag tag) throws IOException {
        String str;
        if (file == null || !file.isFile()) {
            throw new IOException("文件不存在");
        }
        if (!file.canWrite() || (file.getParentFile() != null && !file.getParentFile().canWrite())) {
            throw new IOException("文件所在目录是只读的，无法写入");
        }
        List arrayList = new ArrayList();
        RandomAccessFile randomAccessFile = new RandomAccessFile(file, "r");
        try {
            if (!isFlac(randomAccessFile)) {
                throw new IOException("不是有效的 FLAC 文件");
            }
            List<Block> readBlocks = readBlocks(randomAccessFile);
            long filePointer = randomAccessFile.getFilePointer();
            randomAccessFile.close();
            Iterator<Block> it = readBlocks.iterator();
            while (true) {
                str = "MusicTag Glass";
                if (!it.hasNext()) {
                    break;
                }
                Block next = it.next();
                if (next.type == BLOCK_VORBIS_COMMENT) {
                    String[] strArr = new String[BLOCK_PADDING];
                    List parseComments = parseComments(next.data, strArr);
                    String str2 = strArr[BLOCK_STREAMINFO];
                    if (str2 != null && str2.length() > 0) {
                        str = strArr[BLOCK_STREAMINFO];
                    }
                    arrayList = parseComments;
                }
            }
            ArrayList arrayList2 = new ArrayList();
            ArrayList arrayList3 = new ArrayList();
            Block block = null;
            for (Block block2 : readBlocks) {
                if (block2.type == 0) {
                    block = block2;
                } else if (block2.type != BLOCK_VORBIS_COMMENT && block2.type != 6 && block2.type != BLOCK_PADDING) {
                    arrayList3.add(block2);
                }
            }
            if (block != null) {
                arrayList2.add(block);
            }
            arrayList2.addAll(arrayList3);
            Block block3 = new Block();
            block3.type = BLOCK_VORBIS_COMMENT;
            block3.data = buildVorbisComment(str, arrayList, tag);
            arrayList2.add(block3);
            if (tag.cover != null && tag.cover.length > 0) {
                Block block4 = new Block();
                block4.type = 6;
                block4.data = buildPicture(tag.cover);
                arrayList2.add(block4);
            }
            long j = 4;
            for (Object obj : arrayList2) {
                j += ((Block) obj).data.length + BLOCK_VORBIS_COMMENT;
            }
            long j2 = filePointer - j;
            if (j2 == 0 || j2 >= 4) {
                if (j2 >= 4) {
                    Block block5 = new Block();
                    block5.type = BLOCK_PADDING;
                    block5.data = new byte[(int) (j2 - 4)];
                    arrayList2.add(block5);
                }
                writeMetadata(file, arrayList2, filePointer, -1L);
                return;
            }
            Block block6 = new Block();
            block6.type = BLOCK_PADDING;
            block6.data = new byte[WRITE_PADDING];
            arrayList2.add(block6);
            writeShifted(file, new File(file.getParentFile() != null ? file.getParentFile() : new File("."), ".mtg_" + System.nanoTime() + ".tmp"), arrayList2, filePointer);
        } catch (Throwable th) {
            randomAccessFile.close();
            throw th;
        }
    }

    private static void writeShifted(File file, File file2, List<Block> list, long j) throws IOException {
        FileInputStream fileInputStream = new FileInputStream(file);
        try {
            FileOutputStream fileOutputStream = new FileOutputStream(file2);
            try {
                fileOutputStream.write(buildMeta(list));
                FileChannel channel = fileInputStream.getChannel();
                long size = channel.size();
                while (j < size) {
                    long transferTo = channel.transferTo(j, Math.min(8388608L, size - j), fileOutputStream.getChannel());
                    if (transferTo <= 0) {
                        break;
                    } else {
                        j += transferTo;
                    }
                }
                fileInputStream.close();
                if (file2.renameTo(file)) {
                    return;
                }
                try {
                    fileInputStream = new FileInputStream(file2);
                    try {
                        fileOutputStream = new FileOutputStream(file);
                        try {
                            byte[] bArr = new byte[65536];
                            while (true) {
                                int read = fileInputStream.read(bArr);
                                if (read <= 0) {
                                    return;
                                } else {
                                    fileOutputStream.write(bArr, BLOCK_STREAMINFO, read);
                                }
                            }
                        } finally {
                        }
                    } finally {
                    }
                } finally {
                    file2.delete();
                }
            } finally {
            }
        } finally {
        }
    }

    private static void writeMetadata(File file, List<Block> list, long j, long j2) throws IOException {
        byte[] buildMeta = buildMeta(list);
        RandomAccessFile randomAccessFile = new RandomAccessFile(file, "rw");
        try {
            randomAccessFile.seek(0L);
            randomAccessFile.write(buildMeta);
            if (j > 0 && buildMeta.length != j) {
                throw new IOException("FLAC 元数据大小不一致");
            }
        } finally {
            randomAccessFile.close();
        }
    }

    private static byte[] buildMeta(List<Block> list) throws IOException {
        ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
        byteArrayOutputStream.write(102);
        byteArrayOutputStream.write(76);
        byteArrayOutputStream.write(97);
        byteArrayOutputStream.write(67);
        int i = BLOCK_STREAMINFO;
        while (i < list.size()) {
            Block block = list.get(i);
            byteArrayOutputStream.write((i == list.size() + (-1) ? 128 : BLOCK_STREAMINFO) | (block.type & 127));
            int length = block.data.length;
            byteArrayOutputStream.write((length >> 16) & 255);
            byteArrayOutputStream.write((length >> 8) & 255);
            byteArrayOutputStream.write(length & 255);
            byteArrayOutputStream.write(block.data);
            i += BLOCK_PADDING;
        }
        return byteArrayOutputStream.toByteArray();
    }

    private static byte[] buildVorbisComment(String str, List<Comment> list, Id3.Tag tag) throws IOException {
        ArrayList<Comment> arrayList = new ArrayList();
        for (Comment comment : list) {
            if (!isManaged(comment.key)) {
                arrayList.add(comment);
            }
        }
        addC(arrayList, "TITLE", tag.title);
        addC(arrayList, "ARTIST", tag.artist);
        addC(arrayList, "ALBUM", tag.album);
        addC(arrayList, "ALBUMARTIST", tag.albumArtist);
        addC(arrayList, "DATE", tag.year);
        addC(arrayList, "TRACKNUMBER", tag.track);
        addC(arrayList, "DISCNUMBER", tag.disc);
        addC(arrayList, "GENRE", tag.genre);
        addC(arrayList, "LYRICIST", tag.lyricist);
        addC(arrayList, "COMPOSER", tag.composer);
        addC(arrayList, "COMMENT", tag.comment);
        if (tag.lyrics != null && tag.lyrics.trim().length() > 0) {
            addC(arrayList, "LYRICS", tag.lyrics);
        }
        ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
        if (str == null || str.isEmpty()) {
            str = "MusicTag Glass";
        }
        byte[] bytes = str.getBytes("UTF-8");
        writeLe32(byteArrayOutputStream, bytes.length);
        byteArrayOutputStream.write(bytes);
        writeLe32(byteArrayOutputStream, arrayList.size());
        for (Comment comment2 : arrayList) {
            StringBuilder sb = new StringBuilder();
            sb.append(comment2.key);
            sb.append("=");
            sb.append(comment2.value == null ? "" : comment2.value);
            byte[] bytes2 = sb.toString().getBytes("UTF-8");
            writeLe32(byteArrayOutputStream, bytes2.length);
            byteArrayOutputStream.write(bytes2);
        }
        return byteArrayOutputStream.toByteArray();
    }

    private static void addC(List<Comment> list, String str, String str2) {
        if (str2 == null || str2.trim().length() == 0) {
            return;
        }
        Comment comment = new Comment();
        comment.key = str;
        comment.value = str2;
        list.add(comment);
    }

    private static byte[] buildPicture(byte[] bArr) throws IOException {
        boolean z;
        if (bArr.length > BLOCK_VORBIS_COMMENT && (bArr[BLOCK_STREAMINFO] & 255) == 137) {
            z = true;
            if (bArr[BLOCK_PADDING] == 80) {
                if (bArr[2] == 78) {
                }
            }
        }
        z = false;
        ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
        writeBe32(byteArrayOutputStream, 3);
        byte[] bytes = (z ? "image/png" : "image/jpeg").getBytes("ISO-8859-1");
        writeBe32(byteArrayOutputStream, bytes.length);
        byteArrayOutputStream.write(bytes);
        writeBe32(byteArrayOutputStream, BLOCK_STREAMINFO);
        writeBe32(byteArrayOutputStream, BLOCK_STREAMINFO);
        writeBe32(byteArrayOutputStream, BLOCK_STREAMINFO);
        writeBe32(byteArrayOutputStream, BLOCK_STREAMINFO);
        writeBe32(byteArrayOutputStream, BLOCK_STREAMINFO);
        writeBe32(byteArrayOutputStream, bArr.length);
        byteArrayOutputStream.write(bArr);
        return byteArrayOutputStream.toByteArray();
    }

    private static void writeLe32(ByteArrayOutputStream byteArrayOutputStream, int i) {
        byteArrayOutputStream.write(i & 255);
        byteArrayOutputStream.write((i >> 8) & 255);
        byteArrayOutputStream.write((i >> 16) & 255);
        byteArrayOutputStream.write((i >> 24) & 255);
    }

    private static void writeBe32(ByteArrayOutputStream byteArrayOutputStream, int i) {
        byteArrayOutputStream.write((i >> 24) & 255);
        byteArrayOutputStream.write((i >> 16) & 255);
        byteArrayOutputStream.write((i >> 8) & 255);
        byteArrayOutputStream.write(i & 255);
    }

    private static int le32(byte[] bArr, int i) {
        return ((bArr[i + 3] & 255) << 24) | (bArr[i] & 255) | ((bArr[i + BLOCK_PADDING] & 255) << 8) | ((bArr[i + 2] & 255) << 16);
    }

    private static int be32(byte[] bArr, int i) {
        return (bArr[i + 3] & 255) | ((bArr[i] & 255) << 24) | ((bArr[i + BLOCK_PADDING] & 255) << 16) | ((bArr[i + 2] & 255) << 8);
    }
}
