package com.xjcheng.musictageditor.glass;

import android.app.Activity;
import android.app.Dialog;
import android.content.DialogInterface;
import android.content.Intent;
import com.xjcheng.musictageditor.glass.data.ErrorLog;
import com.xjcheng.musictageditor.glass.ui.Ui;
import java.util.List;

public final class ErrorDialog {
    private ErrorDialog() {
    }

    public static void showBatchResult(final Activity activity, String str, int i, int i2, long j, final Runnable runnable) {
        List<ErrorLog.Entry> filterSince = ErrorLog.filterSince(activity, j);
        if (i2 <= 0) {
            Ui.toast(activity, "完成：成功 " + i + " 首");
            if (runnable != null) {
                runnable.run();
                return;
            }
            return;
        }
        Dialog dialog = Ui.dialog(activity, str, "成功 " + i + " 首，失败 " + i2 + " 首\n\n失败原因：" + (filterSince.isEmpty() ? "其他错误" : ErrorLog.summarize(filterSince)) + "\n\n可以查看完整错误日志，或发送邮件到 3193995466@qq.com 反馈。", "查看日志", new Runnable() {
            @Override
            public void run() {
                activity.startActivity(new Intent(activity, (Class<?>) ErrorLogActivity.class));
            }
        }, "关闭");
        dialog.setOnDismissListener(new DialogInterface.OnDismissListener() {
            @Override
            public void onDismiss(DialogInterface dialogInterface) {
                Runnable runnable2 = runnable;
                if (runnable2 != null) {
                    runnable2.run();
                }
            }
        });
        dialog.show();
    }

    public static void showFailure(final Activity activity, String str, Throwable th) {
        Ui.dialog(activity, str, ErrorLog.classify(th) + "\n\n如果问题无法解决，可以在「错误日志」里复制或发邮件到 3193995466@qq.com 反馈。", "查看日志", new Runnable() {
            @Override
            public void run() {
                activity.startActivity(new Intent(activity, (Class<?>) ErrorLogActivity.class));
            }
        }, "知道了").show();
    }
}
