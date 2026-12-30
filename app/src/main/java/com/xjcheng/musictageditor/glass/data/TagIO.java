package com.xjcheng.musictageditor.glass.data;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;

/**
 * 标签读写入口。写入采用「副本写入 + 回读校验 + 原子替换」流程，
 * 避免半写入或异常中断导致用户音乐文件损坏。
 */
public final class TagIO {
    private static final int COPY_BUFFER = 128 * 1024;

    private TagIO() {
    }

    public static boolean canRead(String str) {
        return FileFormats.lockType(str) == null;
    }

    public static boolean canWrite(String str) {
        return FileFormats.canWrite(str);
    }

    public static Id3.Tag read(String str) throws IOException {
        if (str == null) {
            return new Id3.Tag();
        }
        String kindOf = FileFormats.kindOf(str);
        File file = new File(str);
        return !file.isFile() ? new Id3.Tag() : FileFormats.KIND_MP3.equals(kindOf) ? Id3.read(file) : FileFormats.KIND_FLAC.equals(kindOf) ? FlacTag.read(file) : FileFormats.KIND_M4A.equals(kindOf) ? Mp4Tag.read(file) : new Id3.Tag();
    }

    /**
     * 安全写入标签：原文件在副本写入并回读校验通过前不会被替换；
     * 任何一步失败都会保留原文件并清理临时文件。
     */
    public static void write(String str, Id3.Tag tag) throws IOException {
        write(str, tag, 3);
    }

    public static void write(String str, Id3.Tag tag, int id3Version) throws IOException {
        if (str == null) {
            throw new IOException("没有文件路径");
        }
        String lockType = FileFormats.lockType(str);
        if (lockType != null) {
            throw new IOException("这是" + lockType + "，无法修改");
        }
        String kindOf = FileFormats.kindOf(str);
        if (!FileFormats.KIND_MP3.equals(kindOf) && !FileFormats.KIND_FLAC.equals(kindOf) && !FileFormats.KIND_M4A.equals(kindOf)) {
            throw new IOException("暂不支持写回 " + FileFormats.formatLabel(str) + " 格式的标签");
        }
        File file = new File(str);
        if (!file.isFile()) {
            throw new IOException("文件不存在");
        }
        File parent = file.getParentFile() != null ? file.getParentFile() : new File(".");
        if (!file.canWrite() || !parent.canWrite()) {
            throw new IOException("文件所在目录是只读的，无法写入");
        }

        String name = file.getName();
        int dot = name.lastIndexOf(46);
        String stem = dot > 0 ? name.substring(0, dot) : name;
        String ext = dot > 0 ? name.substring(dot) : "";
        File work = new File(parent, "." + stem + ".lyrictag.tmp" + ext);
        File backup = new File(parent, "." + stem + ".lyrictag.bak" + ext);
        boolean keepBackup = false;
        try {
            deleteQuietly(work);
            copyFile(file, work, true);
            writeRaw(work, kindOf, tag, id3Version);
            verifyWritten(work, tag);
            if (!work.renameTo(file)) {
                deleteQuietly(backup);
                copyFile(file, backup, true);
                if (file.exists() && !file.delete()) {
                    throw new IOException("无法替换原文件");
                }
                if (!work.renameTo(file)) {
                    try {
                        copyFile(backup, file, true);
                    } catch (Throwable restoreError) {
                        keepBackup = true;
                        throw new IOException("替换原文件失败，且自动恢复失败；原文件备份保存在：" + backup.getAbsolutePath(), restoreError);
                    }
                    throw new IOException("替换原文件失败，已恢复原文件");
                }
            }
        } catch (IOException e) {
            throw e;
        } catch (Throwable t) {
            throw new IOException("写入标签失败：" + (t.getMessage() == null ? t.getClass().getSimpleName() : t.getMessage()), t);
        } finally {
            deleteQuietly(work);
            if (!keepBackup) {
                deleteQuietly(backup);
            }
        }
    }

    private static void writeRaw(File file, String kindOf, Id3.Tag tag, int id3Version) throws IOException {
        if (FileFormats.KIND_MP3.equals(kindOf)) {
            Id3.writeMp3(file, tag, id3Version);
        } else if (FileFormats.KIND_FLAC.equals(kindOf)) {
            FlacTag.write(file, tag);
        } else {
            Mp4Tag.write(file, tag);
        }
    }

    private static void verifyWritten(File file, Id3.Tag expected) throws IOException {
        if (!file.isFile() || file.length() < 16) {
            throw new IOException("写入后文件不完整");
        }
        Id3.Tag actual = read(file.getAbsolutePath());
        if (actual == null) {
            throw new IOException("写入后无法回读标签");
        }
        if (!sameText(expected.title, actual.title)) {
            throw new IOException("写入校验失败：标题不一致");
        }
        if (!sameText(expected.artist, actual.artist)) {
            throw new IOException("写入校验失败：艺术家不一致");
        }
        if (!sameText(expected.album, actual.album)) {
            throw new IOException("写入校验失败：专辑不一致");
        }
        if (expected.cover != null && expected.cover.length > 0) {
            if (actual.cover == null || actual.cover.length != expected.cover.length) {
                throw new IOException("写入校验失败：封面数据不完整");
            }
        }
    }

    private static boolean sameText(String a, String b) {
        String x = a == null ? "" : a.trim();
        String y = b == null ? "" : b.trim();
        return x.equals(y);
    }

    private static void copyFile(File src, File dst, boolean sync) throws IOException {
        InputStream in = new FileInputStream(src);
        FileOutputStream out = new FileOutputStream(dst);
        try {
            byte[] buf = new byte[COPY_BUFFER];
            int n;
            while ((n = in.read(buf)) > 0) {
                out.write(buf, 0, n);
            }
            out.flush();
            if (sync) {
                try {
                    out.getFD().sync();
                } catch (Throwable ignored) {
                }
            }
        } finally {
            try {
                in.close();
            } catch (Throwable ignored) {
            }
            try {
                out.close();
            } catch (Throwable ignored) {
            }
        }
    }

    private static void deleteQuietly(File file) {
        if (file != null && file.exists()) {
            try {
                file.delete();
            } catch (Throwable ignored) {
            }
        }
    }

    public static byte[] readCover(String str) {
        if (str == null) {
            return null;
        }
        try {
            String kindOf = FileFormats.kindOf(str);
            File file = new File(str);
            if (!file.isFile()) {
                return null;
            }
            if (FileFormats.KIND_MP3.equals(kindOf)) {
                return Id3.readCoverOnly(file);
            }
            if (FileFormats.KIND_FLAC.equals(kindOf)) {
                return FlacTag.readCoverOnly(file);
            }
            if (FileFormats.KIND_M4A.equals(kindOf)) {
                return Mp4Tag.readCoverOnly(file);
            }
            return null;
        } catch (Throwable unused) {
            return null;
        }
    }
}