package com.krnl.krnlroot;

import android.app.Activity;
import android.content.Intent;
import android.database.Cursor;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.provider.OpenableColumns;
import android.system.Os;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

public class Krnlspect {

    public static final int REQ_PICK_KO        = 0x4B4F;
    public static final int COLOR_COMPATIBLE   = Color.parseColor("#64B5F6");
    public static final int COLOR_INCOMPATIBLE = Color.parseColor("#40E0D0");

    public static class Result {
        public final boolean compatible;
        public final String label;
        public final String detail;

        public Result(boolean compatible, String label, String detail) {
            this.compatible = compatible;
            this.label = label;
            this.detail = detail;
        }
    }

    public static TextView attachToInputBar(Activity activity, EditText koInput) {
        ViewGroup parent = (ViewGroup) koInput.getParent();
        int index = parent.indexOfChild(koInput);
        ViewGroup.LayoutParams origParams = koInput.getLayoutParams();

        LinearLayout bar = new LinearLayout(activity);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        if (koInput.getBackground() != null) {
            bar.setBackground(koInput.getBackground().getConstantState() != null
                    ? koInput.getBackground().getConstantState().newDrawable()
                    : koInput.getBackground());
        }

        koInput.setBackground(null); koInput.setSingleLine(true); koInput.setPadding(8,4,8,4);
        parent.removeViewAt(index);

        Button pickBtn = new Button(activity);
        pickBtn.setText("Pick .ko");
        pickBtn.setAllCaps(false);
        pickBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        pickBtn.setTypeface(Typeface.DEFAULT_BOLD);
        pickBtn.setTextColor(Color.WHITE);
        pickBtn.setMinHeight(0);
        pickBtn.setMinimumHeight(0);
        pickBtn.setMinWidth(0);
        pickBtn.setMinimumWidth(0);
        pickBtn.setPadding(dp(koInput, 10), dp(koInput, 5), dp(koInput, 10), dp(koInput, 5));

        GradientDrawable btnBg = new GradientDrawable();
        btnBg.setCornerRadius(dp(koInput, 6));
        btnBg.setColor(Color.parseColor("#2A2F3A"));
        btnBg.setStroke(dp(koInput, 1), Color.parseColor("#4A5568"));
        pickBtn.setBackground(btnBg);

        LinearLayout.LayoutParams btnParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        btnParams.setMargins(dp(koInput, 6), 0, dp(koInput, 6), 0);
        pickBtn.setOnClickListener(v -> launchFilePicker(activity));
        bar.addView(pickBtn, btnParams);

        LinearLayout.LayoutParams inputParams = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.0f);
        bar.addView(koInput, inputParams);

        TextView badge = new TextView(activity);
        badge.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        badge.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        badge.setVisibility(View.GONE);
        badge.setPadding(dp(koInput, 8), dp(koInput, 4), dp(koInput, 8), dp(koInput, 4));

        LinearLayout.LayoutParams badgeParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        badgeParams.setMargins(dp(koInput, 6), 0, dp(koInput, 8), 0);
        bar.addView(badge, badgeParams);

        parent.addView(bar, index, origParams);

        koInput.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override
            public void afterTextChanged(Editable s) {
                updateBadge(badge, s.toString());
            }
        });

        updateBadge(badge, koInput.getText().toString());
        return badge;
    }

    public static void launchFilePicker(Activity activity) {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("*/*");
        activity.startActivityForResult(intent, REQ_PICK_KO);
    }

    public static boolean handlePickerResult(Activity activity, int requestCode, int resultCode,
                                             Intent data, EditText koInput) {
        if (requestCode != REQ_PICK_KO) return false;
        if (resultCode != Activity.RESULT_OK || data == null || data.getData() == null) {
            return true;
        }
        Uri uri = data.getData();
        String name = resolveDisplayName(activity, uri);
        if (name == null || name.trim().isEmpty()) {
            name = "selected_module.ko";
        }
        File dest = new File(activity.getCacheDir(), name);
        try (InputStream in = activity.getContentResolver().openInputStream(uri);
             FileOutputStream out = new FileOutputStream(dest)) {
            if (in == null) return true;
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) {
                out.write(buf, 0, n);
            }
            koInput.setText(dest.getAbsolutePath());
        } catch (Exception ignored) {
        }
        return true;
    }

    private static String resolveDisplayName(Activity activity, Uri uri) {
        try (Cursor c = activity.getContentResolver().query(uri, null, null, null, null)) {
            if (c != null && c.moveToFirst()) {
                int idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                if (idx >= 0) return c.getString(idx);
            }
        } catch (Exception ignored) {}
        return null;
    }

    public static void updateBadge(TextView badge, String path) {
        if (path == null || path.trim().isEmpty()) {
            badge.setVisibility(View.GONE);
            return;
        }
        Result res = inspect(path);
        int accent = res.compatible ? COLOR_COMPATIBLE : COLOR_INCOMPATIBLE;

        badge.setBackground(null);
        badge.setTextColor(accent);
        badge.setText(res.label);
        badge.setVisibility(View.VISIBLE);
    }

    public static Result inspect(String koPath) {
        File file = new File(koPath.trim());
        if (!file.exists() || !file.isFile()) {
            return new Result(false, "Incompatible", "File not found");
        }
        try (FileInputStream fis = new FileInputStream(file)) {
            byte[] header = new byte[20];
            if (fis.read(header) < 20) {
                return new Result(false, "Incompatible", "Invalid ELF size");
            }
            if (header[0] != 0x7F || header[1] != 'E' || header[2] != 'L' || header[3] != 'F') {
                return new Result(false, "Incompatible", "Not an ELF module");
            }
            int eiClass = header[4] & 0xFF;
            int eMachine = (header[18] & 0xFF) | ((header[19] & 0xFF) << 8);
            if (eiClass != 2 || eMachine != 0x00B7) {
                return new Result(false, "Incompatible", "Requires arm64 ELF");
            }
        } catch (Exception e) {
            return new Result(false, "Incompatible", "Unreadable file");
        }

        String vermagic = extractVermagic(file);
        if (vermagic == null) {
            return new Result(false, "Incompatible", "Missing vermagic");
        }

        String deviceKmi = extractKmiPrefix(Os.uname().release);
        String moduleKmi = extractKmiPrefix(vermagic);

        if (deviceKmi != null && moduleKmi != null && (deviceKmi.equals(moduleKmi) || deviceKmi.split("-")[0].equals(moduleKmi.split("-")[0]))) {
            return new Result(true, "Compatible", "KMI match (" + moduleKmi + ")");
        }
        return new Result(false, "Incompatible",
                "KMI mismatch (" + (moduleKmi != null ? moduleKmi : "unknown") + ")");
    }

    private static String extractVermagic(File file) {
        try (FileInputStream fis = new FileInputStream(file)) {
            int maxRead = (int) Math.min(file.length(), 2 * 1024 * 1024);
            byte[] buf = new byte[maxRead];
            int total = 0;
            while (total < maxRead) {
                int r = fis.read(buf, total, maxRead - total);
                if (r <= 0) break;
                total += r;
            }
            String content = new String(buf, 0, total, StandardCharsets.ISO_8859_1);
            int idx = content.indexOf("vermagic=");
            if (idx < 0) return null;
            int start = idx + 9;
            int end = start;
            while (end < content.length() && content.charAt(end) != 0 && content.charAt(end) != 32) {
                end++;
            }
            return content.substring(start, end).trim();
        } catch (Exception e) {
            return null;
        }
    }

    private static String extractKmiPrefix(String release) {
        if (release == null) return null;
        String[] parts = release.split("-");
        String[] verNums = parts[0].split("\\.");
        if (verNums.length >= 2) {
            String majorMinor = verNums[0] + "." + verNums[1];
            for (String part : parts) {
                if (part.startsWith("android")) {
                    return majorMinor + "-" + part;
                }
            }
            return majorMinor;
        }
        return null;
    }

    private static int dp(View v, int dp) {
        return Math.round(dp * v.getResources().getDisplayMetrics().density);
    }
}
