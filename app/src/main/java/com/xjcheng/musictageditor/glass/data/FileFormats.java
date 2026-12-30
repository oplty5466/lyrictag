package com.xjcheng.musictageditor.glass.data;

import java.io.File;
import java.io.RandomAccessFile;
import java.util.Locale;

public final class FileFormats {
    public static final String KIND_AAC = "aac";
    public static final String KIND_APE = "ape";
    public static final String KIND_FLAC = "flac";
    public static final String KIND_M4A = "m4a";
    public static final String KIND_MP3 = "mp3";
    public static final String KIND_OGG = "ogg";
    public static final String KIND_OTHER = "other";
    public static final String KIND_WAV = "wav";
    public static final String KIND_WMA = "wma";

    private FileFormats() {
    }

    public static String ext(String str) {
        if (str == null) {
            return "";
        }
        int lastIndexOf = str.lastIndexOf(47);
        if (lastIndexOf >= 0) {
            str = str.substring(lastIndexOf + 1);
        }
        int lastIndexOf2 = str.lastIndexOf(46);
        if (lastIndexOf2 <= 0) {
            return "";
        }
        return str.substring(lastIndexOf2 + 1).toLowerCase(Locale.ROOT);
    }

    public static String kindOf(String str) {
        String ext = ext(str);
        if (KIND_MP3.equals(ext)) {
            return KIND_MP3;
        }
        if (KIND_FLAC.equals(ext)) {
            return KIND_FLAC;
        }
        String str2 = KIND_M4A;
        if (!KIND_M4A.equals(ext) && !"mp4".equals(ext) && !"m4b".equals(ext)) {
            str2 = KIND_OGG;
            if (!KIND_OGG.equals(ext) && !"oga".equals(ext) && !"opus".equals(ext)) {
                if (KIND_WAV.equals(ext)) {
                    return KIND_WAV;
                }
                if (KIND_APE.equals(ext)) {
                    return KIND_APE;
                }
                if (KIND_WMA.equals(ext)) {
                    return KIND_WMA;
                }
                if (KIND_AAC.equals(ext)) {
                    return KIND_AAC;
                }
                return KIND_OTHER;
            }
        }
        return str2;
    }

    public static String formatLabel(String str) {
        String kindOf = kindOf(str);
        if (KIND_MP3.equals(kindOf)) {
            return "MP3";
        }
        if (KIND_FLAC.equals(kindOf)) {
            return "FLAC";
        }
        if (KIND_M4A.equals(kindOf)) {
            return "M4A";
        }
        if (KIND_OGG.equals(kindOf)) {
            return "OGG";
        }
        if (KIND_WAV.equals(kindOf)) {
            return "WAV";
        }
        if (KIND_APE.equals(kindOf)) {
            return "APE";
        }
        if (KIND_WMA.equals(kindOf)) {
            return "WMA";
        }
        if (KIND_AAC.equals(kindOf)) {
            return "AAC";
        }
        String ext = ext(str);
        return ext.isEmpty() ? "未知格式" : ext.toUpperCase(Locale.ROOT);
    }

    public static boolean canWrite(String str) {
        if (lockType(str) != null) {
            return false;
        }
        String kindOf = kindOf(str);
        return KIND_MP3.equals(kindOf) || KIND_FLAC.equals(kindOf) || KIND_M4A.equals(kindOf);
    }

    public static String lockType(String str) {
        if (str == null) {
            return null;
        }
        String ext = ext(str);
        if ("ncm".equals(ext)) {
            return "网易云音乐加密文件（NCM）";
        }
        if ("qmc".equals(ext) || "qmc0".equals(ext) || "qmc3".equals(ext) || "qmcflac".equals(ext) || "qmcogg".equals(ext) || "mflac".equals(ext) || "mflac0".equals(ext) || "mgg".equals(ext) || "mgg1".equals(ext) || "mggl".equals(ext) || "qmcoga".equals(ext)) {
            return "QQ 音乐加密文件（QMC）";
        }
        if ("kgm".equals(ext) || "kgma".equals(ext)) {
            return "酷狗音乐加密文件（KGM）";
        }
        if ("kwm".equals(ext)) {
            return "酷我音乐加密文件（KWM）";
        }
        if ("vpr".equals(ext)) {
            return "酷狗蝰蛇加密文件（VPR）";
        }
        if ("xm".equals(ext) || "xmq".equals(ext)) {
            return "虾米音乐加密文件";
        }
        if ("tm".equals(ext) || "tm0".equals(ext) || "tm2".equals(ext) || "tm3".equals(ext) || "tm6".equals(ext)) {
            return "QQ 音乐加密文件（TM）";
        }
        try {
            String kindOf = kindOf(str);
            if (KIND_OTHER.equals(kindOf) || KIND_FLAC.equals(kindOf) || KIND_MP3.equals(kindOf)) {
                File file = new File(str);
                if (file.isFile() && file.length() >= 8) {
                    RandomAccessFile randomAccessFile = new RandomAccessFile(file, "r");
                    try {
                        byte[] bArr = new byte[8];
                        randomAccessFile.readFully(bArr);
                        if (bArr[0] == 67 && bArr[1] == 84 && bArr[2] == 69 && bArr[3] == 78 && bArr[4] == 70 && bArr[5] == 68 && bArr[6] == 65) {
                            if (bArr[7] == 77) {
                                return "网易云音乐加密文件（NCM）";
                            }
                        }
                        randomAccessFile.close();
                    } finally {
                        randomAccessFile.close();
                    }
                }
            }
        } catch (Throwable unused) {
        }
        return null;
    }
}
