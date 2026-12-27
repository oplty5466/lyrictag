package com.xjcheng.musictageditor.glass.data;

import com.xjcheng.musictageditor.glass.data.Id3;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.charset.Charset;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public final class Mp4Tag {
    private static final String T_ALBUM = "©alb";
    private static final String T_ALBUM_ARTIST = "aART";
    private static final String T_ARTIST = "©ART";
    private static final String T_COMMENT = "©cmt";
    private static final String T_COMPOSER = "©wrt";
    private static final String T_GENRE = "©gen";
    private static final String T_LYRICS = "©lyr";
    private static final String T_TITLE = "©nam";
    private static final String T_YEAR = "©day";

    private Mp4Tag() {
    }

    private static class Box {
        List<Box> children;
        boolean full;
        byte[] payload;
        String type;

        private Box() {
        }
    }

    private static class TopBox {
        int headerSize;
        long offset;
        long totalSize;
        String type;

        private TopBox() {
        }
    }

    private static List<TopBox> scanTop(File file) throws IOException {
        ArrayList arrayList = new ArrayList();
        RandomAccessFile randomAccessFile = new RandomAccessFile(file, "r");
        try {
            long length = randomAccessFile.length();
            long j = 0;
            while (8 + j <= length) {
                randomAccessFile.seek(j);
                int i = 8;
                byte[] bArr = new byte[8];
                randomAccessFile.readFully(bArr);
                long be32 = be32(bArr, 0) & 4294967295L;
                String str = new String(bArr, 4, 4, Charset.forName("ISO-8859-1"));
                if (be32 == 1) {
                    if (16 + j > length) {
                        break;
                    }
                    byte[] bArr2 = new byte[8];
                    randomAccessFile.readFully(bArr2);
                    be32 = be64(bArr2, 0);
                    i = 16;
                } else if (be32 == 0) {
                    be32 = length - j;
                }
                if (be32 < i) {
                    break;
                }
                long j2 = j + be32;
                if (j2 > length) {
                    break;
                }
                TopBox topBox = new TopBox();
                topBox.type = str;
                topBox.offset = j;
                topBox.totalSize = be32;
                topBox.headerSize = i;
                arrayList.add(topBox);
                j = j2;
            }
            return arrayList;
        } finally {
            randomAccessFile.close();
        }
    }

    private static byte[] readMoovPayload(File file, TopBox topBox) throws IOException {
        RandomAccessFile randomAccessFile = new RandomAccessFile(file, "r");
        try {
            long j = topBox.totalSize - topBox.headerSize;
            if (j <= 0 || j > 67108864) {
                throw new IOException("moov 大小异常");
            }
            byte[] bArr = new byte[(int) j];
            randomAccessFile.seek(topBox.offset + topBox.headerSize);
            randomAccessFile.readFully(bArr);
            return bArr;
        } finally {
            randomAccessFile.close();
        }
    }

    public static Id3.Tag read(File file) throws IOException {
        TopBox topBox;
        Id3.Tag tag = new Id3.Tag();
        Iterator<TopBox> it = scanTop(file).iterator();
        while (true) {
            if (!it.hasNext()) {
                topBox = null;
                break;
            }
            topBox = it.next();
            if ("moov".equals(topBox.type)) {
                break;
            }
        }
        if (topBox == null) {
            return tag;
        }
        byte[] readMoovPayload = readMoovPayload(file, topBox);
        List<Box> findIlst = findIlst(parseChildren(readMoovPayload, 0, readMoovPayload.length, false));
        if (findIlst == null) {
            return tag;
        }
        Iterator<Box> it2 = findIlst.iterator();
        while (it2.hasNext()) {
            try {
                applyItem(it2.next(), tag);
            } catch (Throwable unused) {
            }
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

    private static List<Box> findIlst(List<Box> list) {
        Box find;
        Box find2;
        Box find3 = find(list, "udta");
        if (find3 == null || find3.children == null || (find = find(find3.children, "meta")) == null || find.children == null || (find2 = find(find.children, "ilst")) == null || find2.children == null) {
            return null;
        }
        return find2.children;
    }

    private static void applyItem(Box box, Id3.Tag tag) {
        int i;
        int i2;
        String valueOf;
        String valueOf2;
        String str = box.type;
        if (box.payload == null) {
            return;
        }
        byte[] bArr = box.payload;
        int i3 = 0;
        while (true) {
            int i4 = i3 + 8;
            if (i4 > bArr.length) {
                return;
            }
            int be32 = be32(bArr, i3);
            String str2 = new String(bArr, i3 + 4, 4, Charset.forName("ISO-8859-1"));
            if (be32 < 8 || (i = i3 + be32) > bArr.length) {
                return;
            }
            if (!"data".equals(str2) || be32 < 16) {
                i3 = i;
            } else {
                int be322 = be32(bArr, i4);
                int i5 = i3 + 16;
                int i6 = i - i5;
                byte[] bArr2 = new byte[i6];
                System.arraycopy(bArr, i5, bArr2, 0, i6);
                if ("trkn".equals(str)) {
                    if (i6 >= 4) {
                        int i7 = ((bArr2[2] & 255) << 8) | (bArr2[3] & 255);
                        i2 = i6 >= 6 ? (bArr2[5] & 255) | ((bArr2[4] & 255) << 8) : 0;
                        if (i7 > 0) {
                            if (i2 > 0) {
                                valueOf = i7 + "/" + i2;
                            } else {
                                valueOf = String.valueOf(i7);
                            }
                            tag.track = valueOf;
                            return;
                        }
                        return;
                    }
                    return;
                }
                if ("disk".equals(str)) {
                    if (i6 >= 4) {
                        int i8 = ((bArr2[2] & 255) << 8) | (bArr2[3] & 255);
                        i2 = i6 >= 6 ? (bArr2[5] & 255) | ((bArr2[4] & 255) << 8) : 0;
                        if (i8 > 0) {
                            if (i2 > 0) {
                                valueOf2 = i8 + "/" + i2;
                            } else {
                                valueOf2 = String.valueOf(i8);
                            }
                            tag.disc = valueOf2;
                            return;
                        }
                        return;
                    }
                    return;
                }
                if ("covr".equals(str)) {
                    if (tag.cover != null || i6 <= 0) {
                        return;
                    }
                    tag.cover = bArr2;
                    return;
                }
                if (be322 != 1 && be322 != 0) {
                    return;
                }
                String trim = new String(bArr2, Charset.forName("UTF-8")).trim();
                if (!trim.isEmpty()) {
                    if (T_TITLE.equals(str)) {
                        tag.title = trim;
                        return;
                    }
                    if (T_ARTIST.equals(str)) {
                        tag.artist = trim;
                        return;
                    }
                    if (T_ALBUM.equals(str)) {
                        tag.album = trim;
                        return;
                    }
                    if (T_ALBUM_ARTIST.equals(str)) {
                        tag.albumArtist = trim;
                        return;
                    }
                    if (T_YEAR.equals(str)) {
                        if (trim.length() >= 4) {
                            trim = trim.substring(0, 4);
                        }
                        tag.year = trim;
                        return;
                    } else {
                        if (T_GENRE.equals(str)) {
                            tag.genre = trim;
                            return;
                        }
                        if (T_COMPOSER.equals(str)) {
                            tag.composer = trim;
                            return;
                        } else if (T_COMMENT.equals(str)) {
                            tag.comment = trim;
                            return;
                        } else {
                            if (T_LYRICS.equals(str)) {
                                tag.lyrics = trim;
                                return;
                            }
                            return;
                        }
                    }
                }
            }
        }
    }

    public static void write(File file, Id3.Tag tag) throws IOException {
        FileOutputStream fileOutputStream;
        long j;
        if (file == null || !file.isFile()) {
            throw new IOException("文件不存在");
        }
        if (!file.canWrite() || (file.getParentFile() != null && !file.getParentFile().canWrite())) {
            throw new IOException("文件所在目录是只读的，无法写入");
        }
        List<TopBox> scanTop = scanTop(file);
        TopBox topBox = null;
        for (TopBox topBox2 : scanTop) {
            if ("moov".equals(topBox2.type)) {
                topBox = topBox2;
            }
        }
        if (topBox == null) {
            throw new IOException("不是有效的 M4A / MP4 文件");
        }
        boolean z = false;
        for (TopBox topBox3 : scanTop) {
            if ("mdat".equals(topBox3.type) && topBox3.offset > topBox.offset) {
                z = true;
            }
        }
        byte[] readMoovPayload = readMoovPayload(file, topBox);
        List<Box> parseChildren = parseChildren(readMoovPayload, 0, readMoovPayload.length, false);
        Box find = find(parseChildren, "udta");
        if (find == null) {
            find = new Box();
            find.type = "udta";
            find.children = new ArrayList();
            parseChildren.add(find);
        }
        if (find.children == null) {
            find.children = new ArrayList();
        }
        Box find2 = find(find.children, "meta");
        if (find2 == null) {
            find2 = new Box();
            find2.type = "meta";
            find2.full = true;
            find2.children = new ArrayList();
            find2.children.add(buildHdlr());
            find.children.add(find2);
        }
        if (find2.children == null) {
            find2.children = new ArrayList();
        }
        Box find3 = find(find2.children, "ilst");
        if (find3 == null) {
            find3 = new Box();
            find3.type = "ilst";
            find3.children = new ArrayList();
            find2.children.add(find3);
        }
        if (find3.children == null) {
            find3.children = new ArrayList();
        }
        reconcileIlst(find3.children, tag);
        byte[] serializeChildren = serializeChildren(parseChildren, false);
        int length = serializeChildren.length + 8;
        byte[] bArr = new byte[length];
        writeBe32(bArr, 0, length);
        System.arraycopy("moov".getBytes(Charset.forName("ISO-8859-1")), 0, bArr, 4, 4);
        System.arraycopy(serializeChildren, 0, bArr, 8, serializeChildren.length);
        long j2 = length - topBox.totalSize;
        long j3 = 0;
        if (j2 != 0 && z) {
            shiftChunkOffsets(bArr, 8, length, j2);
        }
        if (j2 == 0) {
            RandomAccessFile randomAccessFile = new RandomAccessFile(file, "rw");
            try {
                randomAccessFile.seek(topBox.offset);
                randomAccessFile.write(bArr);
                return;
            } finally {
                randomAccessFile.close();
            }
        }
        File file2 = new File(file.getParentFile() != null ? file.getParentFile() : new File("."), ".mtg_" + System.nanoTime() + ".tmp");
        FileInputStream in = new FileInputStream(file);
        FileOutputStream out = new FileOutputStream(file2);
        try {
            FileChannel chIn = in.getChannel();
            FileChannel chOut = out.getChannel();
            for (TopBox tb : scanTop) {
                if (tb.offset == topBox.offset) {
                    chOut.write(ByteBuffer.wrap(bArr));
                } else {
                    long pos = tb.offset;
                    long endPos = tb.offset + tb.totalSize;
                    while (pos < endPos) {
                        long n = chIn.transferTo(pos, Math.min(8388608L, endPos - pos), chOut);
                        if (n <= 0) {
                            break;
                        }
                        pos += n;
                    }
                }
            }
        } finally {
            try { out.close(); } catch (Throwable ignored) {}
            try { in.close(); } catch (Throwable ignored) {}
        }
        if (file2.renameTo(file)) {
            return;
        }
        FileInputStream in2 = new FileInputStream(file2);
        try {
            FileOutputStream out2 = new FileOutputStream(file);
            try {
                byte[] buf = new byte[65536];
                while (true) {
                    int n = in2.read(buf);
                    if (n <= 0) {
                        break;
                    }
                    out2.write(buf, 0, n);
                }
            } finally {
                out2.close();
            }
        } finally {
            in2.close();
            file2.delete();
        }
    }

    private static void reconcileIlst(List<Box> list, Id3.Tag tag) {
        ArrayList arrayList = new ArrayList();
        for (Box box : list) {
            if (!isManagedType(box.type)) {
                arrayList.add(box);
            }
        }
        list.clear();
        list.addAll(arrayList);
        addText(list, T_TITLE, tag.title);
        addText(list, T_ARTIST, tag.artist);
        addText(list, T_ALBUM, tag.album);
        addText(list, T_ALBUM_ARTIST, tag.albumArtist);
        addText(list, T_YEAR, tag.year);
        addNumber(list, "trkn", tag.track);
        addNumber(list, "disk", tag.disc);
        addText(list, T_GENRE, tag.genre);
        addText(list, T_COMPOSER, tag.composer);
        addText(list, T_COMMENT, tag.comment);
        addText(list, T_LYRICS, tag.lyrics);
        if (tag.cover == null || tag.cover.length <= 0) {
            return;
        }
        list.add(makeItem("covr", makeData(isPng(tag.cover) ? 14 : 13, tag.cover)));
    }

    private static boolean isManagedType(String str) {
        return T_TITLE.equals(str) || T_ARTIST.equals(str) || T_ALBUM.equals(str) || T_ALBUM_ARTIST.equals(str) || T_YEAR.equals(str) || T_GENRE.equals(str) || T_COMPOSER.equals(str) || T_COMMENT.equals(str) || T_LYRICS.equals(str) || "trkn".equals(str) || "disk".equals(str) || "covr".equals(str) || "gnre".equals(str);
    }

    private static boolean isPng(byte[] bArr) {
        return bArr.length > 4 && (bArr[0] & 255) == 137 && bArr[1] == 80 && bArr[2] == 78 && bArr[3] == 71;
    }

    private static void addText(List<Box> list, String str, String str2) {
        if (str2 == null || str2.trim().length() == 0) {
            return;
        }
        try {
            list.add(makeItem(str, makeData(1, str2.getBytes("UTF-8"))));
        } catch (Throwable unused) {
        }
    }

    private static void addNumber(List<Box> list, String str, String str2) {
        String substring;
        byte[] bArr;
        if (str2 == null || str2.trim().length() == 0) {
            return;
        }
        String trim = str2.trim();
        int indexOf = trim.indexOf(47);
        if (indexOf > 0) {
            try {
                substring = trim.substring(0, indexOf);
            } catch (Throwable unused) {
                return;
            }
        } else {
            substring = trim;
        }
        int parseInt = Integer.parseInt(substring.trim());
        int parseInt2 = indexOf > 0 ? Integer.parseInt(trim.substring(indexOf + 1).trim()) : 0;
        if (parseInt <= 0) {
            return;
        }
        if ("trkn".equals(str)) {
            bArr = new byte[]{0, 0, (byte) ((parseInt >> 8) & 255), (byte) (parseInt & 255), (byte) ((parseInt2 >> 8) & 255), (byte) (parseInt2 & 255), 0, 0};
        } else {
            bArr = new byte[]{0, 0, (byte) ((parseInt >> 8) & 255), (byte) (parseInt & 255), (byte) ((parseInt2 >> 8) & 255), (byte) (parseInt2 & 255)};
        }
        list.add(makeItem(str, makeData(0, bArr)));
    }

    private static byte[] makeData(int i, byte[] bArr) {
        byte[] bArr2 = new byte[bArr.length + 16];
        writeBe32(bArr2, 0, bArr.length + 16);
        System.arraycopy("data".getBytes(Charset.forName("ISO-8859-1")), 0, bArr2, 4, 4);
        writeBe32(bArr2, 8, i);
        System.arraycopy(bArr, 0, bArr2, 16, bArr.length);
        return bArr2;
    }

    private static Box makeItem(String str, byte[] bArr) {
        Box box = new Box();
        box.type = str;
        box.payload = bArr;
        return box;
    }

    private static Box buildHdlr() {
        Box box = new Box();
        box.type = "hdlr";
        byte[] bArr = new byte[25];
        System.arraycopy("mdir".getBytes(Charset.forName("ISO-8859-1")), 0, bArr, 8, 4);
        box.payload = bArr;
        return box;
    }

    private static boolean isContainer(String str) {
        return "moov".equals(str) || "udta".equals(str) || "meta".equals(str) || "trak".equals(str) || "mdia".equals(str) || "minf".equals(str) || "stbl".equals(str) || "edts".equals(str) || "ilst".equals(str);
    }

    private static List<Box> parseChildren(byte[] bArr, int i, int i2, boolean z) {
        int i3;
        int i4;
        int be32;
        int i5;
        ArrayList arrayList = new ArrayList();
        int i6 = i + (z ? 4 : 0);
        while (true) {
            int i7 = i6 + 8;
            if (i7 > i2) {
                break;
            }
            int be322 = be32(bArr, i6);
            String str = new String(bArr, i6 + 4, 4, Charset.forName("ISO-8859-1"));
            int i8 = 8;
            if (be322 != 1) {
                if (be322 == 0) {
                    be322 = i2 - i6;
                }
                i3 = 8;
            } else if (i6 + 16 <= i2) {
                long be64 = be64(bArr, i7);
                if (be64 <= 0 || be64 > i2 - i6) {
                    break;
                }
                be322 = (int) be64;
                i3 = 16;
            } else {
                break;
            }
            if (be322 < i3 || (i4 = i6 + be322) > i2) {
                break;
            }
            Box box = new Box();
            box.type = str;
            if (isContainer(str) && !"ilst".equals(str)) {
                box.full = "meta".equals(str);
                box.children = parseChildren(bArr, i6 + i3, i4, box.full);
            } else if ("ilst".equals(str)) {
                box.children = new ArrayList();
                int i9 = i6 + i3;
                while (true) {
                    int i10 = i9 + 8;
                    if (i10 > i4) {
                        break;
                    }
                    int itemSize = be32(bArr, i9);
                    if (itemSize < 8) {
                        break;
                    }
                    int nextPos = i9 + itemSize;
                    if (nextPos > i4) {
                        break;
                    }
                    Box box2 = new Box();
                    box2.type = new String(bArr, i9 + 4, 4, Charset.forName("ISO-8859-1"));
                    int i11 = itemSize - 8;
                    box2.payload = new byte[i11];
                    System.arraycopy(bArr, i10, box2.payload, 0, i11);
                    box.children.add(box2);
                    i9 = nextPos;
                }
            } else {
                int i12 = be322 - i3;
                box.payload = new byte[i12];
                System.arraycopy(bArr, i6 + i3, box.payload, 0, i12);
            }
            arrayList.add(box);
            i6 = i4;
        }
        return arrayList;
    }

    private static byte[] serializeChildren(List<Box> list, boolean z) {
        byte[] bArr;
        ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
        if (z) {
            byteArrayOutputStream.write(0);
            byteArrayOutputStream.write(0);
            byteArrayOutputStream.write(0);
            byteArrayOutputStream.write(0);
        }
        for (Box box : list) {
            if (box.children != null) {
                bArr = serializeChildren(box.children, box.full);
            } else {
                bArr = box.payload == null ? new byte[0] : box.payload;
            }
            byte[] bArr2 = new byte[8];
            writeBe32(bArr2, 0, bArr.length + 8);
            System.arraycopy(box.type.getBytes(Charset.forName("ISO-8859-1")), 0, bArr2, 4, 4);
            byteArrayOutputStream.write(bArr2, 0, 8);
            byteArrayOutputStream.write(bArr, 0, bArr.length);
        }
        return byteArrayOutputStream.toByteArray();
    }

    private static Box find(List<Box> list, String str) {
        if (list == null) {
            return null;
        }
        for (Box box : list) {
            if (str.equals(box.type)) {
                return box;
            }
        }
        return null;
    }

    private static void shiftChunkOffsets(byte[] bArr, int i, int i2, long j) {
        int i3;
        int i4 = i;
        while (true) {
            int i5 = i4 + 8;
            if (i5 > i2) {
                return;
            }
            int be32 = be32(bArr, i4);
            String str = new String(bArr, i4 + 4, 4, Charset.forName("ISO-8859-1"));
            int i6 = 8;
            if (be32 < 8 || (i3 = be32 + i4) > i2) {
                return;
            }
            int i7 = 0;
            if ("stco".equals(str)) {
                int be322 = be32(bArr, i4 + 12);
                int i8 = i4 + 16;
                while (i7 < be322) {
                    int i9 = i8 + 4;
                    if (i9 <= i3) {
                        long be323 = (be32(bArr, i8) & 4294967295L) + j;
                        if (be323 < 0) {
                            be323 = 0;
                        }
                        writeBe32(bArr, i8, (int) be323);
                        i7++;
                        i8 = i9;
                    }
                }
            } else if ("co64".equals(str)) {
                int be324 = be32(bArr, i4 + 12);
                int i10 = i4 + 16;
                int i11 = 0;
                while (i11 < be324) {
                    int i12 = i10 + 8;
                    if (i12 <= i3) {
                        long be64 = be64(bArr, i10) + j;
                        if (be64 < 0) {
                            be64 = 0;
                        }
                        int i13 = 0;
                        while (i13 < i6) {
                            bArr[i10 + i13] = (byte) ((be64 >> (56 - (i13 * 8))) & 255);
                            i13++;
                            i12 = i12;
                            i6 = 8;
                        }
                        i11++;
                        i10 = i12;
                        i6 = 8;
                    }
                }
            } else if (isContainer(str) && !"ilst".equals(str)) {
                shiftChunkOffsets(bArr, i5 + ("meta".equals(str) ? 4 : 0), i3, j);
            }
            i4 = i3;
        }
    }

    private static void writeBe32(byte[] bArr, int i, int i2) {
        bArr[i] = (byte) ((i2 >> 24) & 255);
        bArr[i + 1] = (byte) ((i2 >> 16) & 255);
        bArr[i + 2] = (byte) ((i2 >> 8) & 255);
        bArr[i + 3] = (byte) (i2 & 255);
    }

    private static int be32(byte[] bArr, int i) {
        return (bArr[i + 3] & 255) | ((bArr[i] & 255) << 24) | ((bArr[i + 1] & 255) << 16) | ((bArr[i + 2] & 255) << 8);
    }

    private static long be64(byte[] bArr, int i) {
        long j = 0;
        for (int i2 = 0; i2 < 8; i2++) {
            j = (j << 8) | (bArr[i + i2] & 255);
        }
        return j;
    }
}
