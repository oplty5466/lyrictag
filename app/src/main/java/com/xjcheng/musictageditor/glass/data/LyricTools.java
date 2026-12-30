package com.xjcheng.musictageditor.glass.data;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.Charset;
import java.nio.charset.CodingErrorAction;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class LyricTools {
    private static final Pattern TIME_TAG = Pattern.compile("\\[(\\d{1,3}):(\\d{2})(?:[.:](\\d{1,3}))?\\]");
    private static final Pattern HEADER_LINE = Pattern.compile("^\\s*\\[(ti|ar|al|by|offset|length|re|ve|au|tool|encoding|kana|uncol|language):[^\\]]*\\]\\s*$", 2);

    private LyricTools() {
    }

    public static String formatTimestamps(String str) {
        String group;
        if (str == null) {
            return "";
        }
        Matcher matcher = TIME_TAG.matcher(str);
        StringBuffer stringBuffer = new StringBuffer();
        while (matcher.find()) {
            String group2 = matcher.group(3);
            if (group2 != null && group2.length() == 3) {
                group = "[" + matcher.group(1) + ":" + matcher.group(2) + "." + group2.substring(0, 2) + "]";
            } else {
                group = matcher.group(0);
            }
            matcher.appendReplacement(stringBuffer, Matcher.quoteReplacement(group));
        }
        matcher.appendTail(stringBuffer);
        return stringBuffer.toString();
    }

    public static String removeTimestamps(String str) {
        if (str == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        String[] split = str.split("\n", -1);
        for (int i = 0; i < split.length; i++) {
            sb.append(split[i].replaceFirst("^(\\s*\\[\\d{1,3}:\\d{2}(?:[.:]\\d{1,3})?\\])+\\s*", ""));
            if (i < split.length - 1) {
                sb.append('\n');
            }
        }
        return sb.toString();
    }

    public static String removeEmptyLines(String str) {
        if (str == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        boolean z = true;
        for (String str2 : str.split("\n", -1)) {
            if (!str2.replaceAll("\\[\\d{1,3}:\\d{2}(?:[.:]\\d{1,3})?\\]", "").trim().isEmpty()) {
                if (!z) {
                    sb.append('\n');
                }
                sb.append(str2);
                z = false;
            }
        }
        return sb.toString();
    }

    public static String removeHeaderTags(String str) {
        if (str == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        boolean z = true;
        for (String str2 : str.split("\n", -1)) {
            if (!HEADER_LINE.matcher(str2).matches()) {
                if (!z) {
                    sb.append('\n');
                }
                sb.append(str2);
                z = false;
            }
        }
        return sb.toString();
    }

    public static String shiftTimestamps(String str, long j) {
        long j2;
        if (str == null) {
            return "";
        }
        Matcher matcher = TIME_TAG.matcher(str);
        StringBuffer stringBuffer = new StringBuffer();
        while (matcher.find()) {
            long parseLongSafe = parseLongSafe(matcher.group(1));
            long parseLongSafe2 = parseLongSafe(matcher.group(2));
            String group = matcher.group(3);
            int length = group == null ? 0 : group.length();
            if (group != null) {
                j2 = parseLongSafe(group);
                if (length == 1) {
                    j2 *= 100;
                } else if (length == 2) {
                    j2 *= 10;
                }
            } else {
                j2 = 0;
            }
            long j3 = (parseLongSafe * 60000) + (parseLongSafe2 * 1000) + j2 + j;
            long j4 = j3 >= 0 ? j3 : 0L;
            long j5 = j4 / 60000;
            long j6 = (j4 / 1000) % 60;
            long j7 = j4 % 1000;
            StringBuilder sb = new StringBuilder("[");
            sb.append(String.format(Locale.ROOT, "%02d:%02d", Long.valueOf(j5), Long.valueOf(j6)));
            if (length == 1) {
                sb.append(String.format(Locale.ROOT, ".%01d", Long.valueOf(j7 / 100)));
            } else if (length == 2) {
                sb.append(String.format(Locale.ROOT, ".%02d", Long.valueOf(j7 / 10)));
            } else if (length == 3) {
                sb.append(String.format(Locale.ROOT, ".%03d", Long.valueOf(j7)));
            }
            sb.append(']');
            matcher.appendReplacement(stringBuffer, Matcher.quoteReplacement(sb.toString()));
        }
        matcher.appendTail(stringBuffer);
        return stringBuffer.toString();
    }

    private static long parseLongSafe(String str) {
        try {
            return Long.parseLong(str);
        } catch (Throwable unused) {
            return 0L;
        }
    }

    public static void writeText(File file, String str, String str2) throws Exception {
        Charset cs;
        if (str2 == null || str2.length() == 0) {
            cs = Charset.forName("UTF-8");
        } else {
            try {
                cs = Charset.forName(str2);
            } catch (Throwable unused) {
                cs = Charset.forName("UTF-8");
            }
        }
        FileOutputStream fileOutputStream = new FileOutputStream(file);
        try {
            if ("UTF-16".equalsIgnoreCase(cs.name())) {
                fileOutputStream.write(255);
                fileOutputStream.write(254);
                fileOutputStream.write(str.getBytes("UTF-16LE"));
            } else {
                fileOutputStream.write(str.getBytes(cs));
            }
        } finally {
            try {
                fileOutputStream.close();
            } catch (Exception unused2) {
            }
        }
    }

    public static String readText(File file) throws Exception {
        FileInputStream fileInputStream = new FileInputStream(file);
        try {
            ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
            byte[] bArr = new byte[8192];
            int read;
            while ((read = fileInputStream.read(bArr)) > 0) {
                byteArrayOutputStream.write(bArr, 0, read);
            }
            byte[] byteArray = byteArrayOutputStream.toByteArray();
            if (byteArray.length >= 3 && (byteArray[0] & 255) == 239 && (byteArray[1] & 255) == 187 && (byteArray[2] & 255) == 191) {
                return new String(byteArray, 3, byteArray.length - 3, "UTF-8");
            }
            if (byteArray.length >= 2 && (byteArray[0] & 255) == 255 && (byteArray[1] & 255) == 254) {
                return new String(byteArray, 2, byteArray.length - 2, "UTF-16LE");
            }
            if (byteArray.length >= 2 && (byteArray[0] & 255) == 254 && (byteArray[1] & 255) == 255) {
                return new String(byteArray, 2, byteArray.length - 2, "UTF-16BE");
            }
            try {
                return Charset.forName("UTF-8").newDecoder().onMalformedInput(CodingErrorAction.REPORT).onUnmappableCharacter(CodingErrorAction.REPORT).decode(ByteBuffer.wrap(byteArray)).toString();
            } catch (CharacterCodingException unused2) {
                return new String(byteArray, "GB18030");
            } catch (Throwable unused3) {
                return new String(byteArray, "UTF-8");
            }
        } finally {
            try {
                fileInputStream.close();
            } catch (Exception unused4) {
            }
        }
    }
}
