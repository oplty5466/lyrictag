package com.xjcheng.musictageditor.glass.data;

import android.content.Context;
import com.xjcheng.musictageditor.glass.Prefs;
import java.io.File;
import java.io.FileInputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class CoverReader {
    private static final String[] NAMES = {"cover.jpg", "cover.jpeg", "cover.png", "folder.jpg", "folder.jpeg", "folder.png", "front.jpg", "front.jpeg", "front.png", "album.jpg", "album.png", "albumart.jpg"};
    private static final String[] ALBUM_NAMES = {"front.jpg", "front.jpeg", "front.png", "album.jpg", "album.jpeg", "album.png", "albumart.jpg", "albumart.png"};
    private static final String[] FOLDER_NAMES = {"cover.jpg", "cover.jpeg", "cover.png", "folder.jpg", "folder.jpeg", "folder.png"};

    private CoverReader() {
    }

    /** 按用户在设置中选择的歌曲列表图片源依次查找封面。 */
    public static byte[] findCoverBytes(Context context, String path) {
        if (context != null) {
            boolean tagOn = Prefs.coverTag(context);
            boolean albumOn = Prefs.coverAlbum(context);
            boolean folderOn = Prefs.coverFolder(context);
            if (tagOn) {
                try {
                    byte[] embedded = TagIO.readCover(path);
                    if (embedded != null && embedded.length > 0) return embedded;
                } catch (Throwable ignored) {
                }
            }
            File dir = new File(path).getParentFile();
            if (albumOn) {
                File f = findByName(dir, ALBUM_NAMES);
                if (f != null) {
                    try {
                        byte[] bytes = readAll(f);
                        if (bytes != null && bytes.length > 0) return bytes;
                    } catch (Throwable ignored) {
                    }
                }
            }
            if (folderOn) {
                File f = findByName(dir, FOLDER_NAMES);
                if (f != null) {
                    try {
                        byte[] bytes = readAll(f);
                        if (bytes != null && bytes.length > 0) return bytes;
                    } catch (Throwable ignored) {
                    }
                }
            }
            return null;
        }
        return findCoverBytes(path);
    }

    private static File findByName(File dir, String[] names) {
        if (dir == null || !dir.isDirectory()) return null;
        File[] files = dir.listFiles();
        if (files == null) return null;
        for (String name : names) {
            for (File f : files) {
                if (f != null && f.isFile() && name.equals(f.getName().toLowerCase(Locale.ROOT))) {
                    return f;
                }
            }
        }
        return null;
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
