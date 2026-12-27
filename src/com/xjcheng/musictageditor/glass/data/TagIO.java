package com.xjcheng.musictageditor.glass.data;

import com.xjcheng.musictageditor.glass.data.Id3;
import java.io.File;
import java.io.IOException;

public final class TagIO {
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

    public static void write(String str, Id3.Tag tag) throws IOException {
        if (str == null) {
            throw new IOException("没有文件路径");
        }
        String lockType = FileFormats.lockType(str);
        if (lockType != null) {
            throw new IOException("这是" + lockType + "，无法修改");
        }
        String kindOf = FileFormats.kindOf(str);
        File file = new File(str);
        if (FileFormats.KIND_MP3.equals(kindOf)) {
            Id3.writeMp3(file, tag);
            return;
        }
        if (FileFormats.KIND_FLAC.equals(kindOf)) {
            FlacTag.write(file, tag);
        } else {
            if (FileFormats.KIND_M4A.equals(kindOf)) {
                Mp4Tag.write(file, tag);
                return;
            }
            throw new IOException("暂不支持写回 " + FileFormats.formatLabel(str) + " 格式的标签");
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
