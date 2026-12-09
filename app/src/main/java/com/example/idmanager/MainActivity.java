package com.example.idmanager;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.provider.Settings;
import android.text.InputFilter;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;
import org.xml.sax.InputSource;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.Locale;
import java.util.regex.Pattern;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.transform.OutputKeys;
import javax.xml.transform.Transformer;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamResult;

public class MainActivity extends Activity {
    private static final int NAVY = Color.rgb(16, 36, 58);
    private static final int BLUE = Color.rgb(23, 105, 170);
    private static final int BG = Color.rgb(245, 247, 250);
    private static final Pattern ID_PATTERN = Pattern.compile("^[0-9a-fA-F]{16}$");
    private EditText idInput;
    private TextView rootStatus, currentId, filesStatus, logView;
    private final ArrayList<String> discovered = new ArrayList<>();

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        buildUi();
        currentId.setText(readOwnAndroidId());
        rootStatus.setText("Chưa kiểm tra quyền Root");
        filesStatus.setText("Nhấn Quét các tệp SSAID sau khi cấp quyền Root.");
    }

    private int dp(float n) { return (int)(n * getResources().getDisplayMetrics().density + .5f); }
    private LinearLayout vertical() { LinearLayout l = new LinearLayout(this); l.setOrientation(LinearLayout.VERTICAL); return l; }
    private TextView label(String s, int size, int color, boolean bold) {
        TextView t = new TextView(this); t.setText(s); t.setTextSize(size); t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT, Typeface.BOLD); return t;
    }
    private LinearLayout.LayoutParams lp(int w, int h) { return new LinearLayout.LayoutParams(w < 0 ? w : dp(w), h < 0 ? h : dp(h)); }
    private void pad(View v, int n) { v.setPadding(dp(n), dp(n), dp(n), dp(n)); }

    private void buildUi() {
        getWindow().setStatusBarColor(NAVY); getWindow().setNavigationBarColor(NAVY);
        ScrollView scroll = new ScrollView(this); scroll.setFillViewport(true); scroll.setBackgroundColor(BG);
        LinearLayout root = vertical(); pad(root, 18); scroll.addView(root); setContentView(scroll);
        root.addView(label("◉  ID MANAGER", 25, NAVY, true));
        root.addView(label("ROOT EDITION · ANDROID 10–13", 12, Color.DKGRAY, true), lp(-1, -2));

        LinearLayout card = vertical(); card.setBackgroundColor(NAVY); pad(card, 16);
        LinearLayout.LayoutParams cp = lp(-1, -2); cp.topMargin = dp(18); root.addView(card, cp);
        card.addView(label("ANDROID ID CỦA ID MANAGER", 12, Color.LTGRAY, true));
        currentId = label("Đang đọc…", 19, Color.WHITE, true); currentId.setPadding(0, dp(8), 0, dp(6)); card.addView(currentId);
        card.addView(label("Giá trị ứng dụng này đọc được qua Settings.Secure", 11, Color.LTGRAY, false));

        rootStatus = label("Đang kiểm tra Root…", 14, NAVY, true); rootStatus.setPadding(0, dp(16), 0, dp(8)); root.addView(rootStatus);
        Button rootBtn = button("Kiểm tra quyền Root", BLUE); root.addView(rootBtn, lp(-1, 48));
        rootBtn.setOnClickListener(v -> checkRoot());

        TextView heading = label("Nhập SSAID mới", 18, NAVY, true); heading.setPadding(0, dp(18), 0, dp(8)); root.addView(heading);
        idInput = new EditText(this); idInput.setSingleLine(true); idInput.setTextSize(17);
        idInput.setHint("Ví dụ: a1b2c3d4e5f67890"); idInput.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        idInput.setFilters(new InputFilter[]{new InputFilter.LengthFilter(16)}); idInput.setPadding(dp(12), dp(8), dp(12), dp(8));
        idInput.setBackgroundColor(Color.WHITE); root.addView(idInput, lp(-1, 54));

        Button scan = button("Quét các tệp SSAID", Color.rgb(75, 91, 108)); LinearLayout.LayoutParams sp = lp(-1, 48); sp.topMargin = dp(10); root.addView(scan, sp);
        scan.setOnClickListener(v -> scanFiles(true));
        filesStatus = label("Chưa quét tệp hệ thống", 12, Color.DKGRAY, false); filesStatus.setPadding(0, dp(8), 0, dp(8)); root.addView(filesStatus);

        Button apply = button("SAO LƯU VÀ ÁP DỤNG ID", BLUE); LinearLayout.LayoutParams ap = lp(-1, 52); ap.topMargin = dp(8); root.addView(apply, ap);
        apply.setOnClickListener(v -> confirmApply());
        Button restore = button("Khôi phục bản sao lưu gần nhất", Color.rgb(87, 104, 122)); LinearLayout.LayoutParams rp = lp(-1, 48); rp.topMargin = dp(8); root.addView(restore, rp);
        restore.setOnClickListener(v -> confirmRestore());
        Button copy = button("Sao chép Android ID hiện tại", Color.rgb(87, 104, 122)); LinearLayout.LayoutParams cop = lp(-1, 48); cop.topMargin = dp(8); root.addView(copy, cop);
        copy.setOnClickListener(v -> { String s = currentId.getText().toString(); ((ClipboardManager)getSystemService(Context.CLIPBOARD_SERVICE)).setPrimaryClip(ClipData.newPlainText("Android ID", s)); Toast.makeText(this, "Đã sao chép", Toast.LENGTH_SHORT).show(); });

        TextView warning = label("CẢNH BÁO: Đây là thao tác root không chính thức trên tệp SettingsProvider. Android/OEM có thể ghi đè hoặc bỏ qua thay đổi. SSAID được phân phạm vi theo ứng dụng/người dùng; thao tác này gán cùng giá trị vào các mục SSAID đang tồn tại, không đảm bảo mọi ứng dụng mới/cũ đều nhận cùng ID. Luôn sao lưu và khởi động lại sau khi áp dụng.", 12, Color.rgb(145, 65, 20), false);
        warning.setPadding(0, dp(16), 0, dp(12)); root.addView(warning);
        logView = label("Nhật ký: sẵn sàng.", 11, Color.DKGRAY, false); logView.setPadding(dp(10), dp(10), dp(10), dp(10)); logView.setBackgroundColor(Color.WHITE); root.addView(logView, lp(-1, -2));
    }

    private Button button(String s, int color) {
        Button b = new Button(this); b.setText(s); b.setTextColor(Color.WHITE); b.setTextSize(14); b.setAllCaps(false);
        b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(color)); return b;
    }

    private String readOwnAndroidId() {
        try { String v = Settings.Secure.getString(getContentResolver(), Settings.Secure.ANDROID_ID); return v == null ? "Không đọc được" : v; }
        catch (Exception e) { return "Không đọc được"; }
    }

    private static class ShellResult { final int code; final String out; ShellResult(int c, String o) { code=c; out=o; } }
    private ShellResult su(String command) throws Exception {
        Process p = new ProcessBuilder("su", "-c", command).redirectErrorStream(true).start();
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try (InputStream in = p.getInputStream()) { byte[] b = new byte[4096]; int n; while ((n=in.read(b))!=-1) out.write(b,0,n); }
        int code = p.waitFor(); return new ShellResult(code, out.toString(StandardCharsets.UTF_8.name()).trim());
    }

    private void checkRoot() {
        try {
            ShellResult r = su("id");
            if (r.code == 0 && r.out.contains("uid=0")) { rootStatus.setText("✓ Đã cấp quyền Root: " + r.out); rootStatus.setTextColor(Color.rgb(20, 130, 75)); }
            else { rootStatus.setText("✕ Chưa có quyền Root: " + r.out); rootStatus.setTextColor(Color.RED); }
        } catch (Exception e) { rootStatus.setText("Không gọi được su: " + e.getMessage()); rootStatus.setTextColor(Color.RED); }
    }

    private void scanFiles(boolean showToast) {
        discovered.clear();
        try {
            ShellResult r = su("find /data/system/users -maxdepth 2 -type f -name settings_ssaid.xml 2>/dev/null | sort");
            if (r.code == 0 && !r.out.isEmpty()) for (String line : r.out.split("\\r?\\n")) if (line.startsWith("/data/system/users/") && line.endsWith("/settings_ssaid.xml")) discovered.add(line);
            filesStatus.setText(discovered.isEmpty() ? "Không tìm thấy settings_ssaid.xml hoặc chưa cấp Root." : "Tìm thấy " + discovered.size() + " tệp: " + discovered.toString());
            if (showToast) Toast.makeText(this, "Đã quét " + discovered.size() + " tệp", Toast.LENGTH_SHORT).show();
        } catch (Exception e) { filesStatus.setText("Lỗi quét: " + e.getMessage()); }
    }

    private String shellQuote(String s) { return "'" + s.replace("'", "'\\''") + "'"; }

    private Document parseXml(String xml) throws Exception {
        DocumentBuilderFactory f = DocumentBuilderFactory.newInstance();
        f.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
        f.setFeature("http://xml.org/sax/features/external-general-entities", false);
        f.setFeature("http://xml.org/sax/features/external-parameter-entities", false);
        DocumentBuilder b = f.newDocumentBuilder(); return b.parse(new InputSource(new StringReader(xml)));
    }

    private String serialize(Document d) throws Exception {
        TransformerFactory tf = TransformerFactory.newInstance(); Transformer t = tf.newTransformer();
        t.setOutputProperty(OutputKeys.ENCODING, "UTF-8"); t.setOutputProperty(OutputKeys.INDENT, "yes");
        ByteArrayOutputStream out = new ByteArrayOutputStream(); t.transform(new DOMSource(d), new StreamResult(out));
        return out.toString(StandardCharsets.UTF_8.name());
    }

    private String base64(String s) { return android.util.Base64.encodeToString(s.getBytes(StandardCharsets.UTF_8), android.util.Base64.NO_WRAP); }

    private void confirmApply() {
        String id = idInput.getText().toString().trim().toLowerCase(Locale.US);
        if (!ID_PATTERN.matcher(id).matches()) { idInput.setError("Cần đúng 16 ký tự 0–9 hoặc a–f"); return; }
        if (discovered.isEmpty()) scanFiles(false);
        if (discovered.isEmpty()) { toast("Không có tệp SSAID để cập nhật"); return; }
        new AlertDialog.Builder(this).setTitle("Xác nhận thay đổi SSAID")
            .setMessage("Ứng dụng sẽ sao lưu từng tệp settings_ssaid.xml rồi thay giá trị của các mục SSAID hiện có thành " + id + ". Nên sao lưu toàn bộ thiết bị trước. Sau thao tác cần khởi động lại. Tiếp tục?")
            .setNegativeButton("Hủy", null).setPositiveButton("Sao lưu và áp dụng", (d,w) -> applyId(id)).show();
    }

    private void applyId(String id) {
        try {
            ShellResult root = su("id"); if (root.code != 0 || !root.out.contains("uid=0")) { toast("Chưa được cấp quyền Root"); return; }
            String stamp = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(new Date());
            ArrayList<String> targets = new ArrayList<>(), xmls = new ArrayList<>(), backups = new ArrayList<>();
            int totalEntries = 0;
            for (String path : discovered) {
                ShellResult read = su("cat " + shellQuote(path));
                if (read.code != 0 || read.out.isEmpty()) throw new Exception("Không đọc được " + path);
                Document doc = parseXml(read.out); NodeList nodes = doc.getElementsByTagName("setting"); int changed = 0;
                for (int i=0;i<nodes.getLength();i++) {
                    Element e = (Element) nodes.item(i);
                    if (e.hasAttribute("name") && e.hasAttribute("value")) { e.setAttribute("value", id); changed++; }
                }
                if (changed == 0) continue;
                targets.add(path); xmls.add(serialize(doc)); backups.add(path + ".idmanager.bak." + stamp); totalEntries += changed;
            }
            if (targets.isEmpty()) throw new Exception("Không có mục SSAID hợp lệ trong các tệp đã quét");
            // Create all backups before modifying any source file.
            for (int i=0;i<targets.size();i++) {
                ShellResult b = su("cp -p " + shellQuote(targets.get(i)) + " " + shellQuote(backups.get(i)));
                if (b.code != 0) throw new Exception("Không tạo được bản sao lưu: " + targets.get(i) + " " + b.out);
            }
            int written = 0;
            try {
                for (int i=0;i<targets.size();i++) {
                    String tmp = targets.get(i) + ".idmanager.tmp";
                    String cmd = "printf '%s' " + shellQuote(base64(xmls.get(i))) + " | base64 -d > " + shellQuote(tmp)
                            + " && chown system:system " + shellQuote(tmp) + " && chmod 600 " + shellQuote(tmp)
                            + " && restorecon " + shellQuote(tmp) + " >/dev/null 2>&1 && mv " + shellQuote(tmp) + " " + shellQuote(targets.get(i))
                            + " && restorecon " + shellQuote(targets.get(i)) + " >/dev/null 2>&1";
                    ShellResult wr = su(cmd);
                    if (wr.code != 0) throw new Exception("Ghi thất bại: " + targets.get(i) + " " + wr.out);
                    written++;
                }
            } catch (Exception failure) {
                for (int i=0;i<backups.size();i++) su("cp -p " + shellQuote(backups.get(i)) + " " + shellQuote(targets.get(i)) + " && restorecon " + shellQuote(targets.get(i)) + " >/dev/null 2>&1");
                throw failure;
            }
            logView.setText("Đã cập nhật " + totalEntries + " mục SSAID trong " + targets.size() + " tệp. Bản sao lưu: " + backups);
            new AlertDialog.Builder(this).setTitle("Đã ghi tệp SSAID")
                .setMessage("Đã ghi " + totalEntries + " mục trong " + targets.size() + " tệp. Đây chưa phải xác nhận rằng mọi ứng dụng đã nhận ID mới. Hãy khởi động lại thiết bị, sau đó kiểm tra lại.")
                .setPositiveButton("Đóng", null).show();
        } catch (Exception e) { logView.setText("LỖI: " + e.getMessage()); toast("Không thể áp dụng: " + e.getMessage()); }
    }

    private void confirmRestore() {
        new AlertDialog.Builder(this).setTitle("Khôi phục SSAID")
            .setMessage("Khôi phục bản sao lưu gần nhất cho từng tệp có bản sao lưu ID Manager. Sau đó cần khởi động lại.")
            .setNegativeButton("Hủy", null).setPositiveButton("Khôi phục", (d,w) -> restoreLatest()).show();
    }

    private void restoreLatest() {
        try {
            ShellResult r = su("find /data/system/users -maxdepth 2 -type f -name 'settings_ssaid.xml.idmanager.bak.*' 2>/dev/null | sort");
            if (r.code != 0 || r.out.isEmpty()) { toast("Không tìm thấy bản sao lưu"); return; }
            int restored = 0;
            for (String backup : r.out.split("\\r?\\n")) {
                if (!backup.startsWith("/data/system/users/") || !backup.contains("settings_ssaid.xml.idmanager.bak.")) continue;
                String target = backup.substring(0, backup.indexOf(".idmanager.bak."));
                ShellResult cp = su("cp -p " + shellQuote(backup) + " " + shellQuote(target) + " && restorecon " + shellQuote(target) + " >/dev/null 2>&1");
                if (cp.code == 0) restored++;
            }
            logView.setText("Đã khôi phục " + restored + " tệp. Khởi động lại thiết bị để nạp lại dữ liệu.");
            toast("Đã khôi phục " + restored + " tệp");
        } catch (Exception e) { logView.setText("Lỗi khôi phục: " + e.getMessage()); }
    }

    private void toast(String s) { Toast.makeText(this, s, Toast.LENGTH_LONG).show(); }
}
