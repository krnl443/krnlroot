package com.krnl.krnlroot;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.system.Os;
import android.system.StructUtsname;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.TextView;
import java.io.BufferedReader;
import java.io.File;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.List;

public class MainActivity extends Activity {
    private EditText etKoPath;
    private CheckBox cbForceGuard;
    private TextView tvConsole;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        etKoPath = findViewById(R.id.etKoPath);
        cbForceGuard = findViewById(R.id.cbForceGuard);
        tvConsole = findViewById(R.id.tvConsole);
        TextView tvEngine = findViewById(R.id.tvEngineStatus);
        if (tvEngine != null) {
            tvEngine.setText("READY (v0.2.0-guarded)");
            tvEngine.setTextColor(Color.parseColor("#4CAF50"));
        }
        TextView tvKmi = findViewById(R.id.tvKernelInfo);
        if (tvKmi != null) {
            StructUtsname u = Os.uname();
            tvKmi.setText(u.release + " (" + u.machine + ")");
            tvKmi.setTextColor(Color.parseColor("#64B5F6"));
        }


        // Attach Pick .ko button + right-aligned Krnlspect compatibility badge
        Krnlspect.attachToInputBar(this, etKoPath);

        Button btnProbe = findViewById(R.id.btnProbe);
        Button btnRunRoot = findViewById(R.id.btnRunRoot);
        Button btnDisarm = findViewById(R.id.btnDisarm);

        btnProbe.setOnClickListener(v -> runCliBinary(true, false));
        btnRunRoot.setOnClickListener(v -> runCliBinary(false, false));
        btnDisarm.setOnClickListener(v -> runCliBinary(false, true));
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        Krnlspect.handlePickerResult(this, requestCode, resultCode, data, etKoPath);
    }

    private void appendLog(final String line) {
        runOnUiThread(() -> {
            tvConsole.append(line + "\n");
            int scrollAmount = tvConsole.getLayout() != null
                    ? tvConsole.getLayout().getLineTop(tvConsole.getLineCount()) - tvConsole.getHeight()
                    : 0;
            if (scrollAmount > 0) tvConsole.scrollTo(0, scrollAmount);
        });
    }

    private void runCliBinary(final boolean probeOnly, final boolean disarmOnly) {
        final String ko = etKoPath.getText().toString().trim();
        final boolean force = cbForceGuard.isChecked();

        if (!probeOnly && !disarmOnly) {
            Krnlspect.Result check = Krnlspect.inspect(ko);
            if (!check.compatible && !force) {
                appendLog("[!] KRNLSPECT BLOCKED: " + check.detail + " (check --force to override)");
                return;
            }
        }

        new Thread(() -> {
            try {
                String binPath = getApplicationInfo().nativeLibraryDir + "/libkrnlroot.so";
                File bin = new File(binPath);
                if (!bin.exists()) {
                    appendLog("[-] Native binary not found: " + binPath);
                    return;
                }

                if (disarmOnly) {
                    new File("/data/local/tmp/.krnlroot_armed").delete();
                    new File(getFilesDir(), ".krnlroot_armed").delete();
                    appendLog("[+] Panic-Guard lockfile disarmed.");
                    return;
                }

                List<String> cmd = new ArrayList<>();
                cmd.add(binPath);
                if (probeOnly) {
                    cmd.add("--probe");
                } else {
                    if (force) {
                        cmd.add("--force");
                    }
                    if (!ko.isEmpty()) {
                        cmd.add("--ko");
                        cmd.add(ko);
                    }
                }

                appendLog("$ " + String.join(" ", cmd));
                ProcessBuilder pb = new ProcessBuilder(cmd);
                pb.directory(getFilesDir());
                pb.redirectErrorStream(true);
                Process proc = pb.start();

                BufferedReader reader = new BufferedReader(new InputStreamReader(proc.getInputStream()));
                String line;
                while ((line = reader.readLine()) != null) {
                    appendLog(line);
                }
                int code = proc.waitFor();
                appendLog("[exit code: " + code + "]\n");
            } catch (Exception e) {
                appendLog("[!] Error: " + e.getMessage());
            }
        }).start();
    }
}
