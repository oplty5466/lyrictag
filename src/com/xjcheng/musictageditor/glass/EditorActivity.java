package com.xjcheng.musictageditor.glass;

import android.content.ContentUris;
import android.content.Intent;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.media.MediaScannerConnection;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
import android.provider.MediaStore;
import android.view.View;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import com.xjcheng.musictageditor.glass.data.CoverReader;
import com.xjcheng.musictageditor.glass.data.ErrorLog;
import com.xjcheng.musictageditor.glass.data.FileFormats;
import com.xjcheng.musictageditor.glass.data.Id3;
import com.xjcheng.musictageditor.glass.data.LyricTools;
import com.xjcheng.musictageditor.glass.data.MusicApi;
import com.xjcheng.musictageditor.glass.data.TagHistory;
import com.xjcheng.musictageditor.glass.data.TagIO;
import com.xjcheng.musictageditor.glass.data.TsConvert;
import com.xjcheng.musictageditor.glass.ui.Ui;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class EditorActivity extends BaseActivity {
    public static final String EXTRA_ALBUM = "album";
    public static final String EXTRA_ARTIST = "artist";
    public static final String EXTRA_FORMAT = "format";
    public static final String EXTRA_LOCKED = "locked";
    public static final String EXTRA_LOCK_TYPE = "lock_type";
    public static final String EXTRA_PATH = "path";
    public static final String EXTRA_READONLY = "readonly";
    public static final String EXTRA_TITLE = "title";
    private static final int MATCH = -1;
    private static final int REQ_COVER = 33;
    private static final int REQ_FIELD = 34;
    private static final int REQ_INFO = 31;
    private static final int REQ_LYRICS = 32;
    private static final int WRAP = -2;
    private byte[] coverBytes;
    private ImageView coverIv;
    private EditText etAlbum;
    private EditText etAlbumArtist;
    private EditText etArtist;
    private EditText etComment;
    private EditText etComposer;
    private EditText etDisc;
    private EditText etGenre;
    private EditText etLyricist;
    private EditText etLyrics;
    private EditText etTitle;
    private EditText etTrack;
    private EditText etYear;
    private String path;
    private int autoFillSeq = 0;
    private boolean locked = false;
    private String lockType = "";
    private boolean readonly = false;
    private boolean coverTouched = false;
    private String pendingField = null;
    private boolean saving = false;

    @Override
    protected void onCreate(Bundle bundle) {
        String str;
        String lockType;
        super.onCreate(bundle);
        this.path = getIntent().getStringExtra(EXTRA_PATH);
        this.locked = getIntent().getBooleanExtra(EXTRA_LOCKED, false);
        String stringExtra = getIntent().getStringExtra(EXTRA_LOCK_TYPE);
        this.lockType = stringExtra;
        if (stringExtra == null) {
            this.lockType = "";
        }
        this.readonly = getIntent().getBooleanExtra(EXTRA_READONLY, false);
        if (!this.locked && (str = this.path) != null && (lockType = FileFormats.lockType(str)) != null) {
            this.locked = true;
            this.lockType = lockType;
        }
        if (this.locked) {
            buildLockedUi();
            return;
        }
        if (this.path == null || !new File(this.path).isFile() || !new File(this.path).canRead()) {
            buildUnreadableUi();
        } else {
            buildUi();
            loadTagsAsync(true);
        }
    }

    private void buildLockedUi() {
        FrameLayout frameLayout = new FrameLayout(this);
        frameLayout.setBackgroundColor(Theme.bg(this));
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(1);
        linearLayout.setPadding(0, Ui.statusBarHeight(this), 0, 0);
        linearLayout.addView(Ui.navBar(this, "加密文件", "音乐", new Runnable() {
            @Override
            public void run() {
                EditorActivity.this.finish();
            }
        }, null, null), new LinearLayout.LayoutParams(-1, -2));
        LinearLayout linearLayout2 = new LinearLayout(this);
        linearLayout2.setOrientation(1);
        linearLayout2.setGravity(1);
        linearLayout2.setPadding(Ui.dp(this, 32.0f), Ui.dp(this, 64.0f), Ui.dp(this, 32.0f), Ui.dp(this, 32.0f));
        FrameLayout frameLayout2 = new FrameLayout(this);
        frameLayout2.setBackground(Ui.roundBg(this, Theme.fill(this), 36.0f));
        frameLayout2.addView(Ui.icon(this, R.drawable.ic_lock, Theme.label2(this), 30), new FrameLayout.LayoutParams(Ui.dp(this, 30.0f), Ui.dp(this, 30.0f), 17));
        linearLayout2.addView(frameLayout2, new LinearLayout.LayoutParams(Ui.dp(this, 72.0f), Ui.dp(this, 72.0f)));
        TextView text = Ui.text(this, this.lockType.isEmpty() ? "加密文件" : this.lockType, 18.0f, true, Theme.label(this));
        text.setGravity(17);
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-1, -2);
        layoutParams.topMargin = Ui.dp(this, 24.0f);
        linearLayout2.addView(text, layoutParams);
        TextView text2 = Ui.text(this, "这是音乐平台加密后的文件，无法直接读取或修改标签。\n请先在对应客户端里解密或导出为普通 MP3 / FLAC / M4A 文件，再来编辑。", 14.0f, false, Theme.label2(this));
        text2.setGravity(17);
        text2.setLineSpacing(Ui.dp(this, 4.0f), 1.25f);
        LinearLayout.LayoutParams layoutParams2 = new LinearLayout.LayoutParams(-1, -2);
        layoutParams2.topMargin = Ui.dp(this, 12.0f);
        linearLayout2.addView(text2, layoutParams2);
        File file = this.path == null ? new File("") : new File(this.path);
        StringBuilder sb = new StringBuilder("文件：");
        sb.append(file.getName());
        sb.append("\n位置：");
        sb.append(file.getParent() != null ? file.getParent() : "");
        TextView text3 = Ui.text(this, sb.toString(), 12.5f, false, Theme.label3(this));
        text3.setGravity(17);
        text3.setLineSpacing(Ui.dp(this, 2.0f), 1.2f);
        LinearLayout.LayoutParams layoutParams3 = new LinearLayout.LayoutParams(-1, -2);
        layoutParams3.topMargin = Ui.dp(this, 24.0f);
        linearLayout2.addView(text3, layoutParams3);
        TextView tintButton = Ui.tintButton(this, "返回音乐库");
        tintButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                EditorActivity.this.finish();
            }
        });
        LinearLayout.LayoutParams layoutParams4 = new LinearLayout.LayoutParams(Ui.dp(this, 180.0f), -2);
        layoutParams4.topMargin = Ui.dp(this, 24.0f);
        linearLayout2.addView(tintButton, layoutParams4);
        linearLayout.addView(linearLayout2, new LinearLayout.LayoutParams(-1, -2));
        frameLayout.addView(linearLayout, new FrameLayout.LayoutParams(-1, -1));
        setContentView(frameLayout);
    }

    private void buildUnreadableUi() {
        FrameLayout frameLayout = new FrameLayout(this);
        frameLayout.setBackgroundColor(Theme.bg(this));
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(1);
        linearLayout.setPadding(0, Ui.statusBarHeight(this), 0, 0);
        linearLayout.addView(Ui.navBar(this, "无法读取", "音乐", new Runnable() {
            @Override
            public void run() {
                EditorActivity.this.finish();
            }
        }, null, null), new LinearLayout.LayoutParams(-1, -2));
        LinearLayout linearLayout2 = new LinearLayout(this);
        linearLayout2.setOrientation(1);
        linearLayout2.setGravity(1);
        linearLayout2.setPadding(Ui.dp(this, 32.0f), Ui.dp(this, 64.0f), Ui.dp(this, 32.0f), Ui.dp(this, 32.0f));
        FrameLayout frameLayout2 = new FrameLayout(this);
        frameLayout2.setBackground(Ui.roundBg(this, Theme.fill(this), 36.0f));
        frameLayout2.addView(Ui.icon(this, R.drawable.ic_info, Theme.label2(this), 30), new FrameLayout.LayoutParams(Ui.dp(this, 30.0f), Ui.dp(this, 30.0f), 17));
        linearLayout2.addView(frameLayout2, new LinearLayout.LayoutParams(Ui.dp(this, 72.0f), Ui.dp(this, 72.0f)));
        TextView text = Ui.text(this, "无法读取该文件", 18.0f, true, Theme.label(this));
        text.setGravity(17);
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-1, -2);
        layoutParams.topMargin = Ui.dp(this, 24.0f);
        linearLayout2.addView(text, layoutParams);
        TextView text2 = Ui.text(this, "该文件不存在、已被移动，或应用当前没有读取它的权限，因此无法进入编辑页面。\n请确认文件可正常访问并授予文件访问权限后，返回列表刷新重试。", 14.0f, false, Theme.label2(this));
        text2.setGravity(17);
        text2.setLineSpacing(Ui.dp(this, 4.0f), 1.25f);
        LinearLayout.LayoutParams layoutParams2 = new LinearLayout.LayoutParams(-1, -2);
        layoutParams2.topMargin = Ui.dp(this, 12.0f);
        linearLayout2.addView(text2, layoutParams2);
        TextView tintButton = Ui.tintButton(this, "返回音乐库");
        tintButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                EditorActivity.this.finish();
            }
        });
        LinearLayout.LayoutParams layoutParams3 = new LinearLayout.LayoutParams(Ui.dp(this, 180.0f), -2);
        layoutParams3.topMargin = Ui.dp(this, 24.0f);
        linearLayout2.addView(tintButton, layoutParams3);
        linearLayout.addView(linearLayout2, new LinearLayout.LayoutParams(-1, -2));
        frameLayout.addView(linearLayout, new FrameLayout.LayoutParams(-1, -1));
        setContentView(frameLayout);
    }

    private boolean isFlac() {
        String str = this.path;
        return str != null && FileFormats.KIND_FLAC.equals(FileFormats.kindOf(str));
    }

    private boolean isM4a() {
        String str = this.path;
        return str != null && FileFormats.KIND_M4A.equals(FileFormats.kindOf(str));
    }

    private boolean canWriteFormat() {
        String str = this.path;
        return str != null && FileFormats.canWrite(str);
    }

    private void buildUi() {
        String str;
        String str2;
        String str3;
        FrameLayout frameLayout = new FrameLayout(this);
        frameLayout.setBackgroundColor(Theme.bg(this));
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(1);
        linearLayout.setPadding(0, Ui.statusBarHeight(this), 0, 0);
        linearLayout.addView(Ui.navBarMore(this, "编辑标签", "音乐", new Runnable() {
            @Override
            public void run() {
                EditorActivity.this.finish();
            }
        }, "保存", new Runnable() {
            @Override
            public void run() {
                EditorActivity.this.doSave();
            }
        }, new Runnable() {
            @Override
            public void run() {
                EditorActivity.this.openMoreSheet();
            }
        }), new LinearLayout.LayoutParams(-1, -2));
        ScrollView scrollView = new ScrollView(this);
        scrollView.setVerticalScrollBarEnabled(false);
        LinearLayout linearLayout2 = new LinearLayout(this);
        linearLayout2.setOrientation(1);
        linearLayout2.setPadding(Ui.dp(this, 16.0f), Ui.dp(this, 8.0f), Ui.dp(this, 16.0f), Ui.dp(this, 40.0f));
        LinearLayout linearLayout3 = new LinearLayout(this);
        linearLayout3.setGravity(1);
        FrameLayout frameLayout2 = new FrameLayout(this);
        frameLayout2.setBackground(Ui.roundBg(this, Theme.fill(this), 16.0f));
        frameLayout2.addView(Ui.icon(this, R.drawable.ic_music, Theme.label3(this), 44), new FrameLayout.LayoutParams(Ui.dp(this, 44.0f), Ui.dp(this, 44.0f), 17));
        ImageView imageView = new ImageView(this);
        this.coverIv = imageView;
        imageView.setScaleType(ImageView.ScaleType.CENTER_CROP);
        Ui.roundedImage(this.coverIv, Ui.dp(this, 16.0f));
        frameLayout2.addView(this.coverIv, new FrameLayout.LayoutParams(-1, -1));
        linearLayout3.addView(frameLayout2, new LinearLayout.LayoutParams(Ui.dp(this, 160.0f), Ui.dp(this, 160.0f)));
        frameLayout2.setClickable(true);
        frameLayout2.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                EditorActivity.this.openCoverSheet();
            }
        });
        Ui.touchScale(frameLayout2);
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-1, -2);
        layoutParams.topMargin = Ui.dp(this, 8.0f);
        linearLayout2.addView(linearLayout3, layoutParams);
        TextView text = Ui.text(this, "点按封面可搜索封面、用本文件夹图片或不显示封面", 12.5f, false, Theme.label2(this));
        text.setGravity(17);
        LinearLayout.LayoutParams layoutParams2 = new LinearLayout.LayoutParams(-1, -2);
        layoutParams2.topMargin = Ui.dp(this, 8.0f);
        linearLayout2.addView(text, layoutParams2);
        LinearLayout linearLayout4 = new LinearLayout(this);
        linearLayout4.setOrientation(0);
        LinearLayout quickBtn = quickBtn(R.drawable.ic_search, "搜歌名", new Runnable() {
            @Override
            public void run() {
                EditorActivity.this.openPicker(PickerActivity.MODE_INFO, EditorActivity.REQ_INFO);
            }
        });
        LinearLayout quickBtn2 = quickBtn(R.drawable.ic_lyrics, "搜歌词", new Runnable() {
            @Override
            public void run() {
                EditorActivity.this.openPicker(PickerActivity.MODE_LYRICS, EditorActivity.REQ_LYRICS);
            }
        });
        LinearLayout quickBtn3 = quickBtn(R.drawable.ic_image, "搜封面", new Runnable() {
            @Override
            public void run() {
                EditorActivity.this.openPicker(PickerActivity.MODE_COVER, EditorActivity.REQ_COVER);
            }
        });
        LinearLayout.LayoutParams layoutParams3 = new LinearLayout.LayoutParams(0, -2, 1.0f);
        LinearLayout.LayoutParams layoutParams4 = new LinearLayout.LayoutParams(0, -2, 1.0f);
        layoutParams4.leftMargin = Ui.dp(this, 8.0f);
        LinearLayout.LayoutParams layoutParams5 = new LinearLayout.LayoutParams(0, -2, 1.0f);
        layoutParams5.leftMargin = Ui.dp(this, 8.0f);
        linearLayout4.addView(quickBtn, layoutParams3);
        linearLayout4.addView(quickBtn2, layoutParams4);
        linearLayout4.addView(quickBtn3, layoutParams5);
        LinearLayout.LayoutParams layoutParams6 = new LinearLayout.LayoutParams(-1, -2);
        layoutParams6.topMargin = Ui.dp(this, 12.0f);
        linearLayout2.addView(linearLayout4, layoutParams6);
        boolean z = this.readonly || !((str3 = this.path) == null || str3.length() <= 0 || new File(this.path).canWrite());
        if (z || !canWriteFormat()) {
            LinearLayout card = Ui.card(this);
            card.setPadding(Ui.dp(this, 16.0f), Ui.dp(this, 12.0f), Ui.dp(this, 16.0f), Ui.dp(this, 12.0f));
            LinearLayout linearLayout5 = new LinearLayout(this);
            linearLayout5.setOrientation(0);
            linearLayout5.setGravity(16);
            linearLayout5.addView(Ui.icon(this, R.drawable.ic_info, Theme.label2(this), 18));
            if (!z) {
                str = FileFormats.formatLabel(this.path) + " 格式暂不支持写回标签，仅可查看信息和另存歌词、封面。";
            } else {
                str = "文件在系统只读分区里（如预置音乐），无法直接保存。可以复制一份到可写目录后再编辑。";
            }
            TextView text2 = Ui.text(this, str, 13.0f, false, Theme.label2(this));
            text2.setLineSpacing(Ui.dp(this, 2.0f), 1.2f);
            LinearLayout.LayoutParams layoutParams7 = new LinearLayout.LayoutParams(0, -2, 1.0f);
            layoutParams7.leftMargin = Ui.dp(this, 8.0f);
            linearLayout5.addView(text2, layoutParams7);
            card.addView(linearLayout5, new LinearLayout.LayoutParams(-1, -2));
            if (z) {
                TextView tintButton = Ui.tintButton(this, "复制到可写目录");
                tintButton.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View view) {
                        EditorActivity.this.copyToWritable();
                    }
                });
                LinearLayout.LayoutParams layoutParams8 = new LinearLayout.LayoutParams(-2, -2);
                layoutParams8.topMargin = Ui.dp(this, 12.0f);
                card.addView(tintButton, layoutParams8);
            }
            LinearLayout.LayoutParams layoutParams9 = new LinearLayout.LayoutParams(-1, -2);
            layoutParams9.topMargin = Ui.dp(this, 12.0f);
            linearLayout2.addView(card, layoutParams9);
        }
        this.etTitle = Ui.plainEdit(this, "标题");
        this.etArtist = Ui.plainEdit(this, "艺术家");
        this.etAlbum = Ui.plainEdit(this, "专辑");
        this.etAlbumArtist = Ui.plainEdit(this, "专辑艺术家");
        this.etYear = Ui.plainEdit(this, "如 2024");
        this.etTrack = Ui.plainEdit(this, "如 1");
        this.etDisc = Ui.plainEdit(this, "如 1");
        this.etGenre = Ui.plainEdit(this, "如 Pop");
        this.etTitle.setText(safe(getIntent().getStringExtra("title")));
        this.etArtist.setText(safe(getIntent().getStringExtra("artist")));
        this.etAlbum.setText(safe(getIntent().getStringExtra(EXTRA_ALBUM)));
        LinearLayout card2 = Ui.card(this);
        card2.addView(fieldRow("标题", this.etTitle, "title"));
        card2.addView(Ui.divider(this, 16));
        card2.addView(fieldRow("艺术家", this.etArtist, "artist"));
        card2.addView(Ui.divider(this, 16));
        card2.addView(fieldRow("专辑", this.etAlbum, EXTRA_ALBUM));
        card2.addView(Ui.divider(this, 16));
        card2.addView(fieldRow("专辑艺术家", this.etAlbumArtist, "albumArtist"));
        card2.addView(Ui.divider(this, 16));
        card2.addView(fieldRow("年份", this.etYear, null));
        card2.addView(Ui.divider(this, 16));
        card2.addView(fieldRow("音轨号", this.etTrack, null));
        card2.addView(Ui.divider(this, 16));
        card2.addView(fieldRow("碟号", this.etDisc, null));
        card2.addView(Ui.divider(this, 16));
        card2.addView(fieldRow("风格", this.etGenre, null));
        LinearLayout.LayoutParams layoutParams10 = new LinearLayout.LayoutParams(-1, -2);
        layoutParams10.topMargin = Ui.dp(this, 16.0f);
        linearLayout2.addView(card2, layoutParams10);
        this.etLyricist = Ui.plainEdit(this, "作词人");
        this.etComposer = Ui.plainEdit(this, "作曲人");
        this.etComment = Ui.plainEdit(this, "备注（选填）");
        LinearLayout card3 = Ui.card(this);
        card3.addView(fieldRow("作词", this.etLyricist, null));
        card3.addView(Ui.divider(this, 16));
        card3.addView(fieldRow("作曲", this.etComposer, null));
        card3.addView(Ui.divider(this, 16));
        card3.addView(fieldRow("注释", this.etComment, null));
        LinearLayout.LayoutParams layoutParams11 = new LinearLayout.LayoutParams(-1, -2);
        layoutParams11.topMargin = Ui.dp(this, 12.0f);
        linearLayout2.addView(card3, layoutParams11);
        LinearLayout card4 = Ui.card(this);
        card4.setPadding(Ui.dp(this, 16.0f), Ui.dp(this, 12.0f), Ui.dp(this, 16.0f), Ui.dp(this, 12.0f));
        card4.addView(Ui.text(this, "歌词", 13.0f, false, Theme.label2(this)));
        EditText plainEdit = Ui.plainEdit(this, "可点「搜歌词」在线匹配，也可直接粘贴");
        this.etLyrics = plainEdit;
        plainEdit.setSingleLine(false);
        this.etLyrics.setGravity(8388659);
        this.etLyrics.setInputType(131073);
        this.etLyrics.setMinLines(5);
        LinearLayout.LayoutParams layoutParams12 = new LinearLayout.LayoutParams(-1, -2);
        layoutParams12.topMargin = Ui.dp(this, 4.0f);
        card4.addView(this.etLyrics, layoutParams12);
        LinearLayout quickBtn4 = quickBtn(R.drawable.ic_lyrics, "歌词工具（时间轴 / 导入导出）", new Runnable() {
            @Override
            public void run() {
                EditorActivity.this.openLyricTools();
            }
        });
        LinearLayout.LayoutParams layoutParams13 = new LinearLayout.LayoutParams(-1, -2);
        layoutParams13.topMargin = Ui.dp(this, 8.0f);
        card4.addView(quickBtn4, layoutParams13);
        LinearLayout.LayoutParams layoutParams14 = new LinearLayout.LayoutParams(-1, -2);
        layoutParams14.topMargin = Ui.dp(this, 12.0f);
        linearLayout2.addView(card4, layoutParams14);
        LinearLayout card5 = Ui.card(this);
        card5.addView(iconRow(R.drawable.ic_lyrics, "另存歌词（.lrc）", new Runnable() {
            @Override
            public void run() {
                EditorActivity.this.doSaveLrc();
            }
        }));
        card5.addView(Ui.divider(this, 16));
        card5.addView(iconRow(R.drawable.ic_image, "另存封面（cover.jpg）", new Runnable() {
            @Override
            public void run() {
                EditorActivity.this.doSaveCover();
            }
        }));
        card5.addView(Ui.divider(this, 16));
        card5.addView(iconRow(R.drawable.ic_edit, "重命名文件", new Runnable() {
            @Override
            public void run() {
                EditorActivity.this.askRename();
            }
        }));
        card5.addView(Ui.divider(this, 16));
        card5.addView(iconRow(R.drawable.ic_history, "标签历史", new Runnable() {
            @Override
            public void run() {
                EditorActivity.this.showHistory();
            }
        }));
        LinearLayout.LayoutParams layoutParams15 = new LinearLayout.LayoutParams(-1, -2);
        layoutParams15.topMargin = Ui.dp(this, 12.0f);
        linearLayout2.addView(card5, layoutParams15);
        File file = this.path == null ? new File("") : new File(this.path);
        String formatLabel = FileFormats.formatLabel(this.path);
        if (!canWriteFormat()) {
            str2 = "暂不支持写回";
        } else if (isFlac()) {
            str2 = "支持写回（VORBIS_COMMENT / PICTURE）";
        } else {
            str2 = isM4a() ? "支持写回（iTunes atoms）" : "支持写回（ID3v2.3）";
        }
        StringBuilder sb = new StringBuilder("文件：");
        sb.append(file.getName());
        sb.append("\n位置：");
        sb.append(file.getParent() == null ? "" : file.getParent());
        sb.append("\n格式：");
        sb.append(formatLabel);
        sb.append(" · ");
        sb.append(str2);
        sb.append("\n\n支持写回：MP3、FLAC、M4A；其他格式可另存歌词与封面。");
        TextView text3 = Ui.text(this, sb.toString(), 12.5f, false, Theme.label3(this));
        text3.setLineSpacing(Ui.dp(this, 2.0f), 1.2f);
        LinearLayout.LayoutParams layoutParams16 = new LinearLayout.LayoutParams(-1, -2);
        layoutParams16.topMargin = Ui.dp(this, 16.0f);
        linearLayout2.addView(text3, layoutParams16);
        scrollView.addView(linearLayout2, new FrameLayout.LayoutParams(-1, -2));
        linearLayout.addView(scrollView, new LinearLayout.LayoutParams(-1, 0, 1.0f));
        frameLayout.addView(linearLayout, new FrameLayout.LayoutParams(-1, -1));
        setContentView(frameLayout);
    }

    private static String safe(String str) {
        return str == null ? "" : str;
    }

    private LinearLayout quickBtn(int i, String str, final Runnable runnable) {
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(0);
        linearLayout.setGravity(17);
        linearLayout.setBackground(Ui.roundBg(this, Theme.fill(this), 10.0f));
        linearLayout.setPadding(Ui.dp(this, 8.0f), Ui.dp(this, 12.0f), Ui.dp(this, 8.0f), Ui.dp(this, 12.0f));
        linearLayout.addView(Ui.icon(this, i, Theme.accent(this), 18));
        TextView text = Ui.text(this, str, 14.0f, true, Theme.accent(this));
        text.setSingleLine(true);
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-2, -2);
        layoutParams.leftMargin = Ui.dp(this, 6.0f);
        linearLayout.addView(text, layoutParams);
        linearLayout.setClickable(true);
        Ui.touchScale(linearLayout);
        linearLayout.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                runnable.run();
            }
        });
        return linearLayout;
    }

    private View fieldRow(String str, EditText editText, final String str2) {
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(0);
        linearLayout.setGravity(16);
        linearLayout.setPadding(Ui.dp(this, 16.0f), Ui.dp(this, 4.0f), Ui.dp(this, 12.0f), Ui.dp(this, 4.0f));
        linearLayout.addView(Ui.text(this, str, 14.0f, false, Theme.label2(this)), new LinearLayout.LayoutParams(Ui.dp(this, 76.0f), -2));
        linearLayout.addView(editText, new LinearLayout.LayoutParams(0, -2, 1.0f));
        if (str2 != null) {
            TextView text = Ui.text(this, "检索", 13.0f, true, Theme.accent(this));
            text.setGravity(17);
            text.setPadding(Ui.dp(this, 10.0f), Ui.dp(this, 6.0f), Ui.dp(this, 10.0f), Ui.dp(this, 6.0f));
            text.setBackground(Ui.roundBg(this, Theme.fill(this), 6.0f));
            text.setClickable(true);
            Ui.touchAlpha(text);
            text.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View view) {
                    EditorActivity.this.openFieldSearch(str2);
                }
            });
            linearLayout.addView(text);
        }
        return linearLayout;
    }

    private View iconRow(int i, String str, final Runnable runnable) {
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(0);
        linearLayout.setGravity(16);
        linearLayout.setPadding(Ui.dp(this, 16.0f), Ui.dp(this, 14.0f), Ui.dp(this, 16.0f), Ui.dp(this, 14.0f));
        linearLayout.addView(Ui.icon(this, i, Theme.accent(this), 18));
        TextView text = Ui.text(this, str, 15.0f, false, Theme.accent(this));
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(0, -2, 1.0f);
        layoutParams.leftMargin = Ui.dp(this, 12.0f);
        linearLayout.addView(text, layoutParams);
        linearLayout.setClickable(true);
        Ui.touchAlpha(linearLayout);
        linearLayout.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                runnable.run();
            }
        });
        return linearLayout;
    }

    public void openMoreSheet() {
        Ui.actionSheet(this, "更多操作", new String[]{"重置（重新读取文件）", "播放音乐", "分享", "属性", "复制到可写目录", "清除所有标签", "歌词工具", "简繁转换", "标签历史", "删除文件"}, new Runnable[]{new Runnable() {
            @Override
            public void run() {
                EditorActivity.this.resetFromFile();
            }
        }, new Runnable() {
            @Override
            public void run() {
                EditorActivity.this.playMusic();
            }
        }, new Runnable() {
            @Override
            public void run() {
                EditorActivity.this.shareMusic();
            }
        }, new Runnable() {
            @Override
            public void run() {
                EditorActivity.this.showProperties();
            }
        }, new Runnable() {
            @Override
            public void run() {
                EditorActivity.this.copyToWritable();
            }
        }, new Runnable() {
            @Override
            public void run() {
                EditorActivity.this.confirmClearTags();
            }
        }, new Runnable() {
            @Override
            public void run() {
                EditorActivity.this.openLyricTools();
            }
        }, new Runnable() {
            @Override
            public void run() {
                EditorActivity.this.openConvertSheet();
            }
        }, new Runnable() {
            @Override
            public void run() {
                EditorActivity.this.showHistory();
            }
        }, new Runnable() {
            @Override
            public void run() {
                EditorActivity.this.confirmDelete();
            }
        }}).show();
    }

    public void resetFromFile() {
        this.etTitle.setText("");
        this.etArtist.setText("");
        this.etAlbum.setText("");
        this.etAlbumArtist.setText("");
        this.etYear.setText("");
        this.etTrack.setText("");
        this.etDisc.setText("");
        this.etGenre.setText("");
        this.etLyricist.setText("");
        this.etComposer.setText("");
        this.etComment.setText("");
        this.etLyrics.setText("");
        this.coverTouched = false;
        this.coverBytes = null;
        this.coverIv.setImageDrawable(null);
        loadTagsAsync(false);
        Ui.toast(this, "已重置为文件里的标签");
    }

    public void playMusic() {
        Uri mediaContentUri = mediaContentUri();
        if (mediaContentUri == null) {
            Ui.toast(this, "系统媒体库还没收录这个文件，无法直接播放");
            return;
        }
        try {
            Intent intent = new Intent("android.intent.action.VIEW");
            intent.setDataAndType(mediaContentUri, "audio/*");
            intent.addFlags(1);
            startActivity(intent);
        } catch (Throwable th) {
            Ui.toast(this, "无法调用系统播放器");
        }
    }

    public void shareMusic() {
        Uri mediaContentUri = mediaContentUri();
        if (mediaContentUri == null) {
            Ui.toast(this, "系统媒体库还没收录这个文件，暂时无法分享");
            return;
        }
        try {
            Intent intent = new Intent("android.intent.action.SEND");
            intent.setType("audio/*");
            intent.putExtra("android.intent.extra.STREAM", mediaContentUri);
            intent.addFlags(1);
            startActivity(Intent.createChooser(intent, "分享音乐"));
        } catch (Throwable th) {
            Ui.toast(this, "无法打开分享面板");
        }
    }

    private Uri mediaContentUri() {
        if (this.path == null) {
            return null;
        }
        try {
            Cursor query = getContentResolver().query(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, new String[]{"_id"}, "_data=?", new String[]{this.path}, null);
            if (query != null) {
                try {
                    if (query.moveToFirst()) {
                        Uri withAppendedId = ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, query.getLong(0));
                        if (query != null) {
                            try {
                                query.close();
                            } catch (Throwable th) {
                            }
                        }
                        return withAppendedId;
                    }
                } catch (Throwable th2) {
                }
            }
        } catch (Throwable th3) {
        }
        return null;
    }

    public void showProperties() {
        String str;
        File file = this.path == null ? new File("") : new File(this.path);
        long length = file.exists() ? file.length() : 0L;
        StringBuilder sb = new StringBuilder("标题：");
        sb.append((CharSequence) this.etTitle.getText());
        sb.append("\n艺术家：");
        sb.append((CharSequence) this.etArtist.getText());
        sb.append("\n专辑：");
        sb.append((CharSequence) this.etAlbum.getText());
        sb.append("\n专辑艺术家：");
        sb.append((CharSequence) this.etAlbumArtist.getText());
        sb.append("\n年份：");
        sb.append((CharSequence) this.etYear.getText());
        sb.append("\n音轨号：");
        sb.append((CharSequence) this.etTrack.getText());
        sb.append("\n碟号：");
        sb.append((CharSequence) this.etDisc.getText());
        sb.append("\n风格：");
        sb.append((CharSequence) this.etGenre.getText());
        sb.append("\n作词：");
        sb.append((CharSequence) this.etLyricist.getText());
        sb.append("\n作曲：");
        sb.append((CharSequence) this.etComposer.getText());
        sb.append("\n注释：");
        sb.append((CharSequence) this.etComment.getText());
        sb.append("\n歌词：");
        String str2 = "无";
        if (this.etLyrics.length() > 0) {
            str = "有（" + this.etLyrics.length() + " 字）";
        } else {
            str = "无";
        }
        sb.append(str);
        sb.append("\n封面：");
        byte[] bArr = this.coverBytes;
        if (bArr != null && bArr.length > 0) {
            str2 = "有";
        }
        sb.append(str2);
        sb.append("\n格式：");
        sb.append(FileFormats.formatLabel(this.path));
        sb.append(canWriteFormat() ? "（支持写回）" : "（暂不支持写回）");
        sb.append("\n文件大小：");
        sb.append(formatSize(length));
        sb.append("\n位置：");
        String str3 = this.path;
        sb.append(str3 != null ? str3 : "");
        Ui.dialog(this, "属性", sb.toString(), "好", null, null).show();
    }

    private static String formatSize(long j) {
        if (j <= 0) {
            return "未知";
        }
        if (j < 1024) {
            return j + " B";
        }
        Locale locale = Locale.ROOT;
        double d = j / 1024.0d;
        return j < 1048576 ? String.format(locale, "%.1f KB", Double.valueOf(d)) : String.format(locale, "%.2f MB", Double.valueOf(d / 1024.0d));
    }

    public void confirmDelete() {
        if (this.path == null) {
            return;
        }
        final File file = new File(this.path);
        Ui.dangerDialog(this, "删除文件", "确定要删除「" + file.getName() + "」吗？删除后无法恢复。", "删除", new Runnable() {
            @Override
            public void run() {
                if (file.delete()) {
                    Ui.toast(EditorActivity.this, "已删除");
                    EditorActivity.this.setResult(-1);
                    EditorActivity.this.finish();
                } else {
                    IOException iOException = new IOException("delete failed: EACCES (Permission denied)");
                    EditorActivity editorActivity = EditorActivity.this;
                    ErrorLog.add(editorActivity, "删除文件", editorActivity.path, iOException);
                    ErrorDialog.showFailure(EditorActivity.this, "删除失败", iOException);
                }
            }
        }, "取消").show();
    }

    public void confirmClearTags() {
        if (!canWriteFormat()) {
            Ui.toast(this, "当前格式暂不支持写回标签");
        } else {
            Ui.dangerDialog(this, "清除所有标签", "会清空标题、艺术家、专辑、歌词、封面等全部标签，且无法撤销。", "清除", new RunnableC0015AnonymousClass30(this.path), "取消").show();
        }
    }

    /* renamed from: com.xjcheng.musictageditor.glass.EditorActivity$AnonymousClass30, reason: case insensitive filesystem */
    class RunnableC0015AnonymousClass30 implements Runnable {
        final String val$p;

        RunnableC0015AnonymousClass30(String str) {
            this.val$p = str;
        }

        @Override
        public void run() {
            new Thread(new Runnable() {
                @Override
                public void run() {
                    try {
                        TagIO.write(RunnableC0015AnonymousClass30.this.val$p, new Id3.Tag());
                        TagHistory.add(EditorActivity.this, RunnableC0015AnonymousClass30.this.val$p, "清除所有标签");
                        EditorActivity.this.runOnUiThread(new Runnable() {
                            @Override
                            public void run() {
                                EditorActivity.this.etTitle.setText("");
                                EditorActivity.this.etArtist.setText("");
                                EditorActivity.this.etAlbum.setText("");
                                EditorActivity.this.etAlbumArtist.setText("");
                                EditorActivity.this.etYear.setText("");
                                EditorActivity.this.etTrack.setText("");
                                EditorActivity.this.etDisc.setText("");
                                EditorActivity.this.etGenre.setText("");
                                EditorActivity.this.etLyricist.setText("");
                                EditorActivity.this.etComposer.setText("");
                                EditorActivity.this.etComment.setText("");
                                EditorActivity.this.etLyrics.setText("");
                                EditorActivity.this.coverBytes = null;
                                EditorActivity.this.coverTouched = true;
                                EditorActivity.this.coverIv.setImageDrawable(null);
                                Ui.toast(EditorActivity.this, "已清除所有标签");
                                EditorActivity.this.setResult(-1);
                            }
                        });
                    } catch (Throwable th) {
                        ErrorLog.add(EditorActivity.this, "清除所有标签", RunnableC0015AnonymousClass30.this.val$p, th);
                        EditorActivity.this.runOnUiThread(new Runnable() {
                            @Override
                            public void run() {
                                ErrorDialog.showFailure(EditorActivity.this, "清除失败", th);
                            }
                        });
                    }
                }
            }).start();
        }
    }

    public void copyToWritable() {
        if (this.path == null) {
            return;
        }
        final File file = new File(this.path);
        if (!file.isFile()) {
            Ui.toast(this, "源文件不存在");
        } else {
            new Thread(new Runnable() {
                @Override
                public void run() {
                    try {
                        File file2 = new File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MUSIC), "MusicTagGlass");
                        if (!file2.exists() && !file2.mkdirs()) {
                            throw new IOException("无法创建目录: EACCES (Permission denied)");
                        }
                        String name = file.getName();
                        int lastIndexOf = name.lastIndexOf(46);
                        String substring = lastIndexOf > 0 ? name.substring(0, lastIndexOf) : name;
                        String substring2 = lastIndexOf > 0 ? name.substring(lastIndexOf) : "";
                        File file3 = new File(file2, name);
                        int i = 1;
                        while (file3.exists()) {
                            file3 = new File(file2, substring + "_" + i + substring2);
                            i++;
                        }
                        FileInputStream fileInputStream = new FileInputStream(file);
                        try {
                            FileOutputStream fileOutputStream = new FileOutputStream(file3);
                            try {
                                byte[] bArr = new byte[65536];
                                while (true) {
                                    int read = fileInputStream.read(bArr);
                                    if (read <= 0) {
                                        fileInputStream.close();
                                        MediaScannerConnection.scanFile(EditorActivity.this, new String[]{file3.getAbsolutePath()}, null, null);
                                        final String absolutePath = file3.getAbsolutePath();
                                        EditorActivity.this.runOnUiThread(new Runnable() {
                                            @Override
                                            public void run() {
                                                Ui.toast(EditorActivity.this, "已复制到：" + absolutePath);
                                                EditorActivity.this.setResult(-1);
                                                Intent intent = new Intent(EditorActivity.this, (Class<?>) EditorActivity.class);
                                                intent.putExtra(EditorActivity.EXTRA_PATH, absolutePath);
                                                intent.putExtra("title", EditorActivity.this.etTitle.getText().toString());
                                                intent.putExtra("artist", EditorActivity.this.etArtist.getText().toString());
                                                intent.putExtra(EditorActivity.EXTRA_ALBUM, EditorActivity.this.etAlbum.getText().toString());
                                                EditorActivity.this.startActivity(intent);
                                                EditorActivity.this.finish();
                                            }
                                        });
                                        return;
                                    }
                                    fileOutputStream.write(bArr, 0, read);
                                }
                            } finally {
                                fileOutputStream.close();
                            }
                        } catch (Throwable th) {
                            fileInputStream.close();
                            throw th;
                        }
                    } catch (Throwable th2) {
                        EditorActivity editorActivity = EditorActivity.this;
                        ErrorLog.add(editorActivity, "复制到可写目录", editorActivity.path, th2);
                        EditorActivity.this.runOnUiThread(new Runnable() {
                            @Override
                            public void run() {
                                ErrorDialog.showFailure(EditorActivity.this, "复制失败", th2);
                            }
                        });
                    }
                }
            }).start();
        }
    }

    public void openLyricTools() {
        Ui.actionSheet(this, "歌词工具", new String[]{"格式化时间轴（三位转两位毫秒）", "删除时间轴", "删除空白文字的行", "删除头部标签（[ti:][ar:] 等）", "调整时间轴", "歌词另存为 .lrc 文件", "从 .lrc 文件导入歌词"}, new Runnable[]{new Runnable() {
            @Override
            public void run() {
                EditorActivity editorActivity = EditorActivity.this;
                editorActivity.applyLyrics(LyricTools.formatTimestamps(editorActivity.lyrics()));
                EditorActivity.this.toastL("已格式化时间轴");
            }
        }, new Runnable() {
            @Override
            public void run() {
                EditorActivity editorActivity = EditorActivity.this;
                editorActivity.applyLyrics(LyricTools.removeTimestamps(editorActivity.lyrics()));
                EditorActivity.this.toastL("已删除时间轴");
            }
        }, new Runnable() {
            @Override
            public void run() {
                EditorActivity editorActivity = EditorActivity.this;
                editorActivity.applyLyrics(LyricTools.removeEmptyLines(editorActivity.lyrics()));
                EditorActivity.this.toastL("已删除空白文字的行");
            }
        }, new Runnable() {
            @Override
            public void run() {
                EditorActivity editorActivity = EditorActivity.this;
                editorActivity.applyLyrics(LyricTools.removeHeaderTags(editorActivity.lyrics()));
                EditorActivity.this.toastL("已删除头部标签");
            }
        }, new Runnable() {
            @Override
            public void run() {
                EditorActivity.this.askShiftTimeline();
            }
        }, new Runnable() {
            @Override
            public void run() {
                EditorActivity.this.doSaveLrc();
            }
        }, new Runnable() {
            @Override
            public void run() {
                EditorActivity.this.importLrc();
            }
        }}).show();
    }

    public String lyrics() {
        return this.etLyrics.getText() == null ? "" : this.etLyrics.getText().toString();
    }

    public void applyLyrics(String str) {
        EditText editText = this.etLyrics;
        if (str == null) {
            str = "";
        }
        editText.setText(str);
    }

    public void toastL(String str) {
        Ui.toast(this, str);
    }

    public void askShiftTimeline() {
        Ui.inputDialog(this, "调整时间轴", "例如 +500 或 -300（毫秒）", "", "确定", new Ui.TextCallback() {
            @Override
            public void onText(String str) {
                if (str == null) {
                    str = "";
                }
                try {
                    long parseLong = Long.parseLong(str.trim());
                    EditorActivity editorActivity = EditorActivity.this;
                    editorActivity.applyLyrics(LyricTools.shiftTimestamps(editorActivity.lyrics(), parseLong));
                    EditorActivity editorActivity2 = EditorActivity.this;
                    StringBuilder sb = new StringBuilder("时间轴已整体调整 ");
                    sb.append(parseLong >= 0 ? "+" : "");
                    sb.append(parseLong);
                    sb.append(" ms");
                    Ui.toast(editorActivity2, sb.toString());
                } catch (Throwable th) {
                    Ui.toast(EditorActivity.this, "请输入整数毫秒，例如 500 或 -300");
                }
            }
        }).show();
    }

    public void importLrc() {
        if (this.path == null) {
            return;
        }
        File parentFile = new File(this.path).getParentFile();
        ArrayList arrayList = new ArrayList();
        File[] listFiles = parentFile == null ? null : parentFile.listFiles();
        if (listFiles != null) {
            for (File file : listFiles) {
                if (file.isFile() && file.getName().toLowerCase(Locale.ROOT).endsWith(".lrc")) {
                    arrayList.add(file);
                }
            }
        }
        if (arrayList.isEmpty()) {
            Ui.toast(this, "当前文件夹里没有 .lrc 文件");
            return;
        }
        String[] strArr = new String[arrayList.size()];
        for (int i = 0; i < arrayList.size(); i++) {
            strArr[i] = ((File) arrayList.get(i)).getName();
        }
        Runnable[] runnableArr = new Runnable[arrayList.size()];
        for (int i2 = 0; i2 < arrayList.size(); i2++) {
            runnableArr[i2] = new RunnableC0016AnonymousClass40((File) arrayList.get(i2));
        }
        Ui.actionSheet(this, "从 .lrc 文件导入（当前文件夹）", strArr, runnableArr).show();
    }

    /* renamed from: com.xjcheng.musictageditor.glass.EditorActivity$AnonymousClass40, reason: case insensitive filesystem */
    class RunnableC0016AnonymousClass40 implements Runnable {
        final File val$lf;

        RunnableC0016AnonymousClass40(File file) {
            this.val$lf = file;
        }

        @Override
        public void run() {
            new Thread(new Runnable() {
                @Override
                public void run() {
                    try {
                        final String readText = LyricTools.readText(RunnableC0016AnonymousClass40.this.val$lf);
                        EditorActivity.this.runOnUiThread(new Runnable() {
                            @Override
                            public void run() {
                                EditorActivity.this.applyLyrics(readText);
                                Ui.toast(EditorActivity.this, "已导入歌词：" + RunnableC0016AnonymousClass40.this.val$lf.getName() + "（保存标签后生效）");
                            }
                        });
                    } catch (Throwable th) {
                        ErrorLog.add(EditorActivity.this, "导入 .lrc", RunnableC0016AnonymousClass40.this.val$lf.getAbsolutePath(), th);
                        ErrorDialog.showFailure(EditorActivity.this, "读取失败", th);
                    }
                }
            }).start();
        }
    }

    public void openConvertSheet() {
        Ui.actionSheet(this, "转换（标题 / 艺术家 / 专辑 / 歌词等文字）", new String[]{"繁体转简体", "简体转繁体"}, new Runnable[]{new Runnable() {
            @Override
            public void run() {
                EditorActivity.this.convertAll(true);
            }
        }, new Runnable() {
            @Override
            public void run() {
                EditorActivity.this.convertAll(false);
            }
        }}).show();
    }

    public void convertAll(boolean z) {
        String[] strArr = {this.etTitle.getText().toString(), this.etArtist.getText().toString(), this.etAlbum.getText().toString(), this.etAlbumArtist.getText().toString(), this.etLyricist.getText().toString(), this.etComposer.getText().toString(), this.etComment.getText().toString(), lyrics()};
        for (int i = 0; i < 8; i++) {
            String simplified = z ? TsConvert.toSimplified(strArr[i]) : TsConvert.toTraditional(strArr[i]);
            if (i == 0) {
                this.etTitle.setText(simplified);
            } else if (i == 1) {
                this.etArtist.setText(simplified);
            } else if (i == 2) {
                this.etAlbum.setText(simplified);
            } else if (i == 3) {
                this.etAlbumArtist.setText(simplified);
            } else if (i == 4) {
                this.etLyricist.setText(simplified);
            } else if (i == 5) {
                this.etComposer.setText(simplified);
            } else if (i == 6) {
                this.etComment.setText(simplified);
            } else {
                this.etLyrics.setText(simplified);
            }
        }
        Ui.toast(this, z ? "已转为简体（保存后生效）" : "已转为繁体（保存后生效）");
    }

    public void showHistory() {
        String sb;
        List<String> list = TagHistory.list(this, this.path);
        if (list.isEmpty()) {
            sb = "暂无标签历史。\n每次在本软件里保存标签、批量修改或清除标签后，都会在这里记一笔（只存本机）。";
        } else {
            StringBuilder sb2 = new StringBuilder();
            int min = Math.min(list.size(), 12);
            int i = 0;
            while (i < min) {
                if (i > 0) {
                    sb2.append('\n');
                }
                int i2 = i + 1;
                sb2.append(i2);
                sb2.append(". ");
                sb2.append(list.get(i));
                i = i2;
            }
            sb = sb2.toString();
        }
        Ui.dialog(this, "标签历史", sb, "好", null, null).show();
    }

    public void openCoverSheet() {
        String[] strArr;
        byte[] bArr = this.coverBytes;
        if (bArr != null && bArr.length > 0) {
            strArr = new String[]{"搜索封面", "使用本文件夹里的图片", "移除封面（不显示）"};
        } else {
            strArr = new String[]{"搜索封面", "使用本文件夹里的图片", "不显示封面"};
        }
        Ui.actionSheet(this, "", strArr, new Runnable[]{new Runnable() {
            @Override
            public void run() {
                EditorActivity.this.openPicker(PickerActivity.MODE_COVER, EditorActivity.REQ_COVER);
            }
        }, new Runnable() {
            @Override
            public void run() {
                EditorActivity.this.chooseDirImage();
            }
        }, new Runnable() {
            @Override
            public void run() {
                EditorActivity.this.coverBytes = null;
                EditorActivity.this.coverTouched = true;
                EditorActivity.this.coverIv.setImageDrawable(null);
                Ui.toast(EditorActivity.this, "已设为不显示封面（保存后生效）");
            }
        }}).show();
    }

    public void chooseDirImage() {
        if (this.path == null) {
            return;
        }
        List<File> listDirImages = CoverReader.listDirImages(new File(this.path).getParentFile());
        if (listDirImages.isEmpty()) {
            Ui.toast(this, "这个文件夹里没有图片");
            return;
        }
        String[] strArr = new String[listDirImages.size()];
        for (int i = 0; i < listDirImages.size(); i++) {
            strArr[i] = listDirImages.get(i).getName();
        }
        Runnable[] runnableArr = new Runnable[listDirImages.size()];
        for (int i2 = 0; i2 < listDirImages.size(); i2++) {
            final File file = listDirImages.get(i2);
            runnableArr[i2] = new Runnable() {
                @Override
                public void run() {
                    try {
                        byte[] readAll = CoverReader.readAll(file);
                        if (readAll != null && readAll.length > 0) {
                            EditorActivity.this.setCoverBytes(readAll);
                            EditorActivity.this.autoFillBasicInfo(null, null, null, null, false);
                            Ui.toast(EditorActivity.this, "已选用：" + file.getName() + "（保存后写入标签）");
                        }
                    } catch (Throwable th) {
                        Ui.toast(EditorActivity.this, "读取图片失败");
                    }
                }
            };
        }
        Ui.actionSheet(this, "用本文件夹里的图片作为封面", strArr, runnableArr).show();
    }

    public void setCoverBytes(byte[] bArr) {
        if (bArr == null || bArr.length == 0) {
            return;
        }
        this.coverBytes = bArr;
        this.coverTouched = true;
        try {
            Bitmap decodeByteArray = BitmapFactory.decodeByteArray(bArr, 0, bArr.length);
            if (decodeByteArray != null) {
                this.coverIv.setAlpha(0.0f);
                this.coverIv.setImageBitmap(decodeByteArray);
                this.coverIv.animate().alpha(1.0f).setDuration(220L).start();
            }
        } catch (Throwable th) {
        }
    }

    private void loadTagsAsync(final boolean z) {
        final String str = this.path;
        if (str == null) {
            return;
        }
        new Thread(new Runnable() {
            @Override
            public void run() {
                Id3.Tag loadedTag = new Id3.Tag();
                try {
                    loadedTag = TagIO.read(str);
                } catch (Throwable th) {
                    ErrorLog.add(EditorActivity.this, "读取标签", str, th);
                }
                final Id3.Tag tag = loadedTag;
                final byte[] findCoverBytes = CoverReader.findCoverBytes(str);
                EditorActivity.this.runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        if (!z) {
                            EditorActivity.this.etTitle.setText(tag.title);
                            EditorActivity.this.etArtist.setText(tag.artist);
                            EditorActivity.this.etAlbum.setText(tag.album);
                        } else {
                            if (tag.title != null && tag.title.length() > 0) {
                                EditorActivity.this.etTitle.setText(tag.title);
                            }
                            if (tag.artist != null && tag.artist.length() > 0) {
                                EditorActivity.this.etArtist.setText(tag.artist);
                            }
                            if (tag.album != null && tag.album.length() > 0) {
                                EditorActivity.this.etAlbum.setText(tag.album);
                            }
                        }
                        EditorActivity.this.etAlbumArtist.setText(tag.albumArtist);
                        EditorActivity.this.etYear.setText(tag.year);
                        EditorActivity.this.etTrack.setText(tag.track);
                        EditorActivity.this.etDisc.setText(tag.disc);
                        EditorActivity.this.etGenre.setText(tag.genre);
                        EditorActivity.this.etLyricist.setText(tag.lyricist);
                        EditorActivity.this.etComposer.setText(tag.composer);
                        EditorActivity.this.etComment.setText(tag.comment);
                        if (tag.lyrics != null && tag.lyrics.length() > 0) {
                            EditorActivity.this.etLyrics.setText(tag.lyrics);
                        }
                        byte[] bArr = findCoverBytes;
                        if (bArr == null || bArr.length <= 0 || EditorActivity.this.coverTouched) {
                            return;
                        }
                        EditorActivity.this.coverBytes = findCoverBytes;
                        try {
                            byte[] bArr2 = findCoverBytes;
                            Bitmap decodeByteArray = BitmapFactory.decodeByteArray(bArr2, 0, bArr2.length);
                            if (decodeByteArray != null) {
                                EditorActivity.this.coverIv.setImageBitmap(decodeByteArray);
                            }
                        } catch (Throwable unused) {
                        }
                    }
                });
            }
        }).start();
    }

    public void openPicker(String str, int i) {
        int lastIndexOf;
        Intent intent = new Intent(this, (Class<?>) PickerActivity.class);
        intent.putExtra(PickerActivity.EXTRA_MODE, str);
        String trim = this.etTitle.getText().toString().trim();
        String trim2 = this.etArtist.getText().toString().trim();
        intent.putExtra("title", trim);
        intent.putExtra("artist", trim2);
        String trim3 = (trim + " " + trim2).trim();
        if (trim3.isEmpty() && this.path != null && (lastIndexOf = (trim3 = new File(this.path).getName()).lastIndexOf(46)) > 0) {
            trim3 = trim3.substring(0, lastIndexOf);
        }
        intent.putExtra(PickerActivity.EXTRA_QUERY, trim3);
        startActivityForResult(intent, i);
    }

    public void openFieldSearch(String str) {
        String obj;
        int lastIndexOf;
        this.pendingField = str;
        if ("title".equals(str)) {
            obj = this.etTitle.getText().toString();
        } else if ("artist".equals(str)) {
            obj = this.etArtist.getText().toString();
        } else {
            obj = (EXTRA_ALBUM.equals(str) ? this.etAlbum : this.etAlbumArtist).getText().toString();
        }
        if (obj == null || obj.trim().isEmpty()) {
            obj = (((Object) this.etTitle.getText()) + " " + ((Object) this.etArtist.getText())).trim();
        }
        if (obj.trim().isEmpty() && this.path != null && (lastIndexOf = (obj = new File(this.path).getName()).lastIndexOf(46)) > 0) {
            obj = obj.substring(0, lastIndexOf);
        }
        Intent intent = new Intent(this, (Class<?>) PickerActivity.class);
        intent.putExtra(PickerActivity.EXTRA_MODE, "field");
        intent.putExtra("field", str);
        intent.putExtra(PickerActivity.EXTRA_QUERY, obj.trim());
        startActivityForResult(intent, REQ_FIELD);
    }
    public boolean isBlank(EditText editText) {
        return editText == null || editText.getText().toString().trim().length() == 0;
    }

    private boolean hasMissingBasicInfo() {
        return isBlank(this.etTitle) || isBlank(this.etArtist) || isBlank(this.etAlbum) || isBlank(this.etYear);
    }

    private String fileNameQuery() {
        if (this.path == null) {
            return "";
        }
        String name = new File(this.path).getName();
        int lastIndexOf = name.lastIndexOf(46);
        if (lastIndexOf > 0) {
            name = name.substring(0, lastIndexOf);
        }
        return name.replaceFirst("^\\d+[\\s._-]+", "").trim();
    }

    private static String normMatch(String str) {
        return str == null ? "" : str.toLowerCase(Locale.ROOT).replaceAll("[\\s\\(\\)\\[\\]【】《》<>·•\\-_/\\\\,，.。!！?？:：;；'\"“”‘’]+", "");
    }

    private static boolean looseMatch(String str, String str2) {
        String normMatch = normMatch(str);
        String normMatch2 = normMatch(str2);
        if (normMatch.length() == 0 || normMatch2.length() == 0) {
            return false;
        }
        if (normMatch.equals(normMatch2)) {
            return true;
        }
        return Math.min(normMatch.length(), normMatch2.length()) >= 2 && (normMatch.contains(normMatch2) || normMatch2.contains(normMatch));
    }

    private static boolean matchesTitleArtist(MusicApi.Result result, String str, String str2) {
        if (result == null) {
            return false;
        }
        boolean z = str != null && str.trim().length() > 0;
        boolean z2 = str2 != null && str2.trim().length() > 0;
        if (z || z2) {
            return (!z || looseMatch(result.title, str)) && (!z2 || looseMatch(result.artist, str2));
        }
        return false;
    }
    private void autoFillBasicInfo(String title, String artist, String album, String year, final boolean applyMatchedCover) {
        fillIfBlank(this.etTitle, title);
        fillIfBlank(this.etArtist, artist);
        fillIfBlank(this.etAlbum, album);
        fillIfBlank(this.etYear, year);
        if (isBlank(this.etAlbumArtist) && !isBlank(this.etArtist)) {
            fillIfBlank(this.etAlbumArtist, this.etArtist.getText().toString().trim());
        }
        if (!hasMissingBasicInfo() && !applyMatchedCover) {
            return;
        }
        String titleNow = this.etTitle.getText().toString().trim();
        String query = titleNow.length() > 0 ? titleNow : fileNameQuery();
        if (query.length() == 0) {
            return;
        }
        final String finalQuery = query;
        final boolean fromScratch = isBlank(this.etTitle) && isBlank(this.etArtist);
        final int seq = ++this.autoFillSeq;
        new Thread(new Runnable() {
            @Override
            public void run() {
                List<MusicApi.Result> list = null;
                try {
                    list = MusicApi.searchAllForCover(EditorActivity.this, finalQuery, 0, 8);
                } catch (Throwable unused) {
                }
                if (list == null || list.isEmpty()) {
                    try {
                        list = MusicApi.searchAll(EditorActivity.this, finalQuery, 0, 8);
                    } catch (Throwable unused2) {
                    }
                }
                final MusicApi.Result best = chooseBestMatch(list, finalQuery, fromScratch);
                String coverPath = null;
                if (best != null && applyMatchedCover) {
                    try {
                        coverPath = MusicApi.downloadCoverToCache(EditorActivity.this.getCacheDir(), best);
                    } catch (Throwable unused3) {
                    }
                }
                final String finalCoverPath = coverPath;
                EditorActivity.this.runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        if (seq != EditorActivity.this.autoFillSeq || EditorActivity.this.isFinishing()) {
                            return;
                        }
                        if (best == null) {
                            if (applyMatchedCover) {
                                Ui.toast(EditorActivity.this, "未匹配到同名同歌手歌曲，保留原信息与封面");
                            }
                            return;
                        }
                        if (best.title != null && best.title.trim().length() > 0) {
                            EditorActivity.this.etTitle.setText(best.title.trim());
                        }
                        if (best.artist != null && best.artist.trim().length() > 0) {
                            EditorActivity.this.etArtist.setText(best.artist.trim());
                        }
                        if (EditorActivity.this.isBlank(EditorActivity.this.etAlbumArtist) && !EditorActivity.this.isBlank(EditorActivity.this.etArtist)) {
                            EditorActivity.this.etAlbumArtist.setText(EditorActivity.this.etArtist.getText().toString().trim());
                        }
                        if (best.album != null && best.album.trim().length() > 0) {
                            EditorActivity.this.etAlbum.setText(best.album.trim());
                        }
                        if (best.year != null && best.year.trim().length() > 0) {
                            EditorActivity.this.etYear.setText(best.year.trim());
                        }
                        boolean coverApplied = false;
                        if (applyMatchedCover && finalCoverPath != null) {
                            byte[] bytes = readFile(finalCoverPath);
                            if (bytes != null && bytes.length > 0) {
                                EditorActivity.this.setCoverBytes(bytes);
                                coverApplied = true;
                            }
                        }
                        if (coverApplied) {
                            Ui.toast(EditorActivity.this, "已匹配歌曲信息并自动更新封面（保存后生效）");
                        } else {
                            Ui.toast(EditorActivity.this, "已自动补全歌曲信息（保存后生效）");
                        }
                    }
                });
            }
        }, "mtg-auto-fill").start();
    }
    public MusicApi.Result chooseBestMatch(List<MusicApi.Result> list, String str, boolean z) {
        boolean z2;
        MusicApi.Result result = null;
        if (list == null || list.isEmpty()) {
            return null;
        }
        String trim = this.etTitle == null ? "" : this.etTitle.getText().toString().trim();
        String trim2 = this.etArtist != null ? this.etArtist.getText().toString().trim() : "";
        int i = Integer.MIN_VALUE;
        for (MusicApi.Result result2 : list) {
            if (result2 != null && result2.title != null && result2.title.trim().length() != 0) {
                if (z || (trim.length() == 0 && trim2.length() == 0)) {
                    String normMatch = normMatch(str);
                    String normMatch2 = normMatch(result2.title);
                    String normMatch3 = normMatch(result2.artist);
                    z2 = MusicApi.relevance(result2, str) >= 45 || (normMatch.length() > 0 && normMatch2.length() >= 2 && (normMatch.contains(normMatch2) || normMatch2.contains(normMatch))) || (normMatch.length() > 0 && normMatch3.length() >= 2 && normMatch.contains(normMatch3));
                } else {
                    z2 = matchesTitleArtist(result2, trim, trim2);
                }
                if (z2) {
                    int relevance = MusicApi.relevance(result2, str);
                    if (result2.coverUrl != null && result2.coverUrl.length() > 0) {
                        relevance += 5;
                    }
                    if (relevance > i) {
                        result = result2;
                        i = relevance;
                    }
                }
            }
        }
        return result;
    }

    private void fillIfBlank(EditText editText, String str) {
        if (editText != null && str != null && str.trim().length() > 0 && editText.getText().toString().trim().length() == 0) {
            editText.setText(str.trim());
        }
    }

    @Override
    protected void onActivityResult(int i, int i2, Intent intent) {
        String stringExtra;
        byte[] readFile;
        byte[] readFile2;
        super.onActivityResult(i, i2, intent);
        if (i2 != -1 || intent == null) {
            return;
        }
        if (i == REQ_INFO) {
            String stringExtra2 = intent.getStringExtra(PickerActivity.RES_TITLE);
            String stringExtra3 = intent.getStringExtra(PickerActivity.RES_ARTIST);
            String stringExtra4 = intent.getStringExtra(PickerActivity.RES_ALBUM);
            String stringExtra5 = intent.getStringExtra(PickerActivity.RES_YEAR);
            if (stringExtra2 != null && stringExtra2.length() > 0) {
                this.etTitle.setText(stringExtra2);
            }
            if (stringExtra3 != null && stringExtra3.length() > 0) {
                this.etArtist.setText(stringExtra3);
            }
            if (stringExtra4 != null && stringExtra4.length() > 0) {
                this.etAlbum.setText(stringExtra4);
            }
            if (stringExtra5 != null && stringExtra5.length() > 0) {
                this.etYear.setText(stringExtra5);
            }
            String stringExtra6 = intent.getStringExtra(PickerActivity.RES_COVER_PATH);
            if (stringExtra6 == null || (readFile2 = readFile(stringExtra6)) == null) {
                return;
            }
            setCoverBytes(readFile2);
            return;
        }
        if (i == REQ_LYRICS) {
            String stringExtra7 = intent.getStringExtra(PickerActivity.RES_LYRICS);
            if (stringExtra7 == null || stringExtra7.length() <= 0) {
                return;
            }
            this.etLyrics.setText(stringExtra7);
            autoFillBasicInfo(intent.getStringExtra(PickerActivity.RES_TITLE), intent.getStringExtra(PickerActivity.RES_ARTIST), intent.getStringExtra(PickerActivity.RES_ALBUM), intent.getStringExtra(PickerActivity.RES_YEAR), true);
            return;
        }
        if (i == REQ_COVER) {
            String stringExtra8 = intent.getStringExtra(PickerActivity.RES_COVER_PATH);
            if (stringExtra8 == null || (readFile = readFile(stringExtra8)) == null) {
                return;
            }
            setCoverBytes(readFile);
            autoFillBasicInfo(intent.getStringExtra(PickerActivity.RES_TITLE), intent.getStringExtra(PickerActivity.RES_ARTIST), intent.getStringExtra(PickerActivity.RES_ALBUM), intent.getStringExtra(PickerActivity.RES_YEAR), false);
            return;
        }
        if (i == REQ_FIELD) {
            String str = this.pendingField;
            this.pendingField = null;
            if ("title".equals(str)) {
                String stringExtra9 = intent.getStringExtra(PickerActivity.RES_TITLE);
                if (stringExtra9 == null || stringExtra9.length() <= 0) {
                    return;
                }
                this.etTitle.setText(stringExtra9);
                return;
            }
            if ("artist".equals(str)) {
                String stringExtra10 = intent.getStringExtra(PickerActivity.RES_ARTIST);
                if (stringExtra10 == null || stringExtra10.length() <= 0) {
                    return;
                }
                this.etArtist.setText(stringExtra10);
                return;
            }
            if (EXTRA_ALBUM.equals(str)) {
                String stringExtra11 = intent.getStringExtra(PickerActivity.RES_ALBUM);
                if (stringExtra11 == null || stringExtra11.length() <= 0) {
                    return;
                }
                this.etAlbum.setText(stringExtra11);
                return;
            }
            if (!"albumArtist".equals(str) || (stringExtra = intent.getStringExtra(PickerActivity.RES_ARTIST)) == null || stringExtra.length() <= 0) {
                return;
            }
            this.etAlbumArtist.setText(stringExtra);
        }
    }
    public static byte[] readFile(String str) {
        try {
            FileInputStream fileInputStream = new FileInputStream(str);
            ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
            byte[] bArr = new byte[8192];
            while (true) {
                int read = fileInputStream.read(bArr);
                if (read <= 0) {
                    fileInputStream.close();
                    return byteArrayOutputStream.toByteArray();
                }
                byteArrayOutputStream.write(bArr, 0, read);
            }
        } catch (Throwable th) {
            return null;
        }
    }

    private Id3.Tag collectTag() {
        Id3.Tag tag = new Id3.Tag();
        tag.title = this.etTitle.getText().toString().trim();
        tag.artist = this.etArtist.getText().toString().trim();
        tag.album = this.etAlbum.getText().toString().trim();
        tag.albumArtist = this.etAlbumArtist.getText().toString().trim();
        tag.year = this.etYear.getText().toString().trim();
        tag.track = this.etTrack.getText().toString().trim();
        tag.disc = this.etDisc.getText().toString().trim();
        tag.genre = this.etGenre.getText().toString().trim();
        tag.lyricist = this.etLyricist.getText().toString().trim();
        tag.composer = this.etComposer.getText().toString().trim();
        tag.comment = this.etComment.getText().toString().trim();
        tag.lyrics = this.etLyrics.getText().toString();
        tag.cover = this.coverBytes;
        return tag;
    }

    public void doSave() {
        String str = this.path;
        if (str == null || str.length() == 0) {
            Ui.toast(this, "没有文件路径");
            return;
        }
        if (this.saving) {
            return;
        }
        if (!canWriteFormat()) {
            Ui.toast(this, FileFormats.formatLabel(this.path) + " 格式暂不支持写回标签，可另存歌词与封面");
            return;
        }
        File file = new File(this.path);
        if (this.readonly || !file.canWrite()) {
            Ui.dialog(this, "文件只读，无法保存", "这个文件位于系统只读分区（例如 /hw_product 预置音乐），不能直接改写。\n可以复制一份到可写的 Music/MusicTagGlass 目录后再编辑。", "复制到可写目录", new Runnable() {
                @Override
                public void run() {
                    EditorActivity.this.copyToWritable();
                }
            }, "取消").show();
            return;
        }
        this.saving = true;
        final String str2 = this.path;
        final Id3.Tag collectTag = collectTag();
        System.currentTimeMillis();
        Ui.toast(this, "正在保存");
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    TagIO.write(str2, collectTag);
                    TagHistory.add(EditorActivity.this, str2, "手动保存标签");
                    try {
                        MediaScannerConnection.scanFile(EditorActivity.this.getApplicationContext(), new String[]{str2}, null, null);
                    } catch (Throwable th) {
                    }
                    EditorActivity.this.runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            EditorActivity.this.saving = false;
                            Ui.toast(EditorActivity.this, "保存成功");
                            Intent intent = new Intent();
                            intent.putExtra(EditorActivity.EXTRA_PATH, str2);
                            EditorActivity.this.setResult(-1, intent);
                        }
                    });
                } catch (Throwable th2) {
                    ErrorLog.add(EditorActivity.this, "保存标签", str2, th2);
                    EditorActivity.this.runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            EditorActivity.this.saving = false;
                            ErrorDialog.showFailure(EditorActivity.this, "保存失败", th2);
                        }
                    });
                }
            }
        }).start();
    }

    public void doSaveLrc() {
        if (this.path == null) {
            return;
        }
        final String lyrics = lyrics();
        if (lyrics.trim().isEmpty()) {
            Ui.toast(this, "歌词为空");
        } else {
            new Thread(new Runnable() {
                @Override
                public void run() {
                    try {
                        File file = new File(EditorActivity.this.path);
                        String name = file.getName();
                        int lastIndexOf = name.lastIndexOf(46);
                        if (lastIndexOf > 0) {
                            name = name.substring(0, lastIndexOf);
                        }
                        File file2 = new File(file.getParentFile(), name + ".lrc");
                        LyricTools.writeText(file2, lyrics, Prefs.lrcEncoding(EditorActivity.this));
                        Ui.toast(EditorActivity.this, "已保存：" + file2.getAbsolutePath());
                    } catch (Throwable th) {
                        EditorActivity editorActivity = EditorActivity.this;
                        ErrorLog.add(editorActivity, "另存歌词", editorActivity.path, th);
                        ErrorDialog.showFailure(EditorActivity.this, "保存失败", th);
                    }
                }
            }).start();
        }
    }

    public void doSaveCover() {
        if (this.path == null) {
            return;
        }
        final byte[] bArr = this.coverBytes;
        if (bArr == null || bArr.length == 0) {
            Ui.toast(this, "还没有封面，先「搜封面」或从本文件夹选一张图片");
        } else {
            new Thread(new Runnable() {
                @Override
                public void run() {
                    try {
                        File file = new File(new File(EditorActivity.this.path).getParentFile(), "cover.jpg");
                        FileOutputStream fileOutputStream = new FileOutputStream(file);
                        fileOutputStream.write(bArr);
                        fileOutputStream.close();
                        Ui.toast(EditorActivity.this, "已保存：" + file.getAbsolutePath());
                    } catch (Throwable th) {
                        EditorActivity editorActivity = EditorActivity.this;
                        ErrorLog.add(editorActivity, "另存封面", editorActivity.path, th);
                        ErrorDialog.showFailure(EditorActivity.this, "保存失败", th);
                    }
                }
            }).start();
        }
    }

    public void askRename() {
        if (this.path == null) {
            return;
        }
        final File file = new File(this.path);
        Ui.inputDialog(this, "重命名文件", "新文件名", file.getName(), "重命名", new Ui.TextCallback() {
            @Override
            public void onText(String str) {
                String str2 = "";
                String trim = str == null ? "" : str.trim();
                if (trim.isEmpty() || trim.equals(file.getName())) {
                    return;
                }
                String name = file.getName();
                int lastIndexOf = name.lastIndexOf(46);
                if (lastIndexOf > 0) {
                    str2 = name.substring(lastIndexOf);
                }
                if (!trim.toLowerCase(Locale.ROOT).endsWith(str2.toLowerCase(Locale.ROOT))) {
                    trim = trim + str2;
                }
                File file2 = new File(file.getParentFile(), trim);
                if (file2.exists()) {
                    Ui.toast(EditorActivity.this, "同名文件已存在");
                    return;
                }
                if (file.renameTo(file2)) {
                    EditorActivity.this.path = file2.getAbsolutePath();
                    Ui.toast(EditorActivity.this, "已重命名为：" + trim);
                    EditorActivity.this.setResult(-1);
                } else {
                    IOException iOException = new IOException("rename failed: EACCES (Permission denied)");
                    EditorActivity editorActivity = EditorActivity.this;
                    ErrorLog.add(editorActivity, "重命名文件", editorActivity.path, iOException);
                    ErrorDialog.showFailure(EditorActivity.this, "重命名失败", iOException);
                }
            }
        }).show();
    }
}
