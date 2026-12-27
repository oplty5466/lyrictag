package com.xjcheng.musictageditor.glass.data;

import java.io.File;
import java.io.FileInputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class CoverReader {
    private static final String[] NAMES = {"cover.jpg", "cover.jpeg", "cover.png", "folder.jpg", "folder.jpeg", "folder.png", "front.jpg", "front.jpeg", "front.png", "album.jpg", "album.png", "albumart.jpg"};

    private CoverReader() {
    }

    public static byte[] findCoverBytes(String str) {
        try {
            byte[] readCover = TagIO.readCover(str);
            if (readCover != null) {
                if (readCover.length > 0) {
                    return readCover;
                }
            }
        } catch (Throwable unused) {
        }
        try {
            File findDirImage = findDirImage(new File(str).getParentFile());
            if (findDirImage != null) {
                return readAll(findDirImage);
            }
            return null;
        } catch (Throwable unused2) {
            return null;
        }
    }

    public static File findDirImage(File file) {
        if (file != null && file.isDirectory()) {
            for (String str : NAMES) {
                File file2 = new File(file, str);
                if (file2.isFile()) {
                    return file2;
                }
            }
            File[] listFiles = file.listFiles();
            if (listFiles != null) {
                for (File file3 : listFiles) {
                    if (file3.isFile()) {
                        String lowerCase = file3.getName().toLowerCase(Locale.ROOT);
                        for (String str2 : NAMES) {
                            if (str2.equals(lowerCase)) {
                                return file3;
                            }
                        }
                    }
                }
            }
        }
        return null;
    }

    public static List<File> listDirImages(File file) {
        ArrayList arrayList = new ArrayList();
        File[] listFiles = file == null ? null : file.listFiles();
        if (listFiles != null) {
            for (File file2 : listFiles) {
                if (file2.isFile()) {
                    String lowerCase = file2.getName().toLowerCase(Locale.ROOT);
                    if (lowerCase.endsWith(".jpg") || lowerCase.endsWith(".jpeg") || lowerCase.endsWith(".png") || lowerCase.endsWith(".webp") || lowerCase.endsWith(".bmp")) {
                        arrayList.add(file2);
                    }
                }
            }
        }
        return arrayList;
    }

    public static byte[] readAll(File file) throws Exception {
        FileInputStream fileInputStream = new FileInputStream(file);
        try {
            long length = file.length();
            if (length > 0 && length <= 31457280) {
                int i = (int) length;
                byte[] bArr = new byte[i];
                int i2 = 0;
                while (i2 < i) {
                    int read = fileInputStream.read(bArr, i2, i - i2);
                    if (read > 0) {
                        i2 += read;
                    }
                }
                return bArr;
            }
            try {
                fileInputStream.close();
                return null;
            } catch (Exception unused) {
                return null;
            }
        } finally {
            try {
                fileInputStream.close();
            } catch (Exception unused2) {
            }
        }
    }
}
