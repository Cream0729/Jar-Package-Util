import javax.swing.*;
import java.awt.*;
import java.io.File;
import java.nio.file.*;
import java.util.*;
import java.util.List;
import java.util.Map;

public class Command {
    private static File jdk_jpackage;
    private static String type = "exe";
    private static Map<String, String> map;
    
    public Command() {
        map = new LinkedHashMap<>();
        defaultKv();
    }
    
    public JPanel bashView() {
        JPanel p = new JPanel(new BorderLayout());
        p.setBorder(BorderFactory.createTitledBorder("bash view"));
        DefaultValue.bashArea.setEditable(false);
        DefaultValue.bashArea.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 13));
        DefaultValue.bashArea.setBackground(UIManager.getColor("TextField.background"));
        p.add(new JScrollPane(DefaultValue.bashArea), BorderLayout.CENTER);
        refreshBashArea();
        return p;
    }
    
    public void input(String key, String value) {
        map.put(key, value);
    }
    
    public void input(String input) {
        if (input == null || input.isBlank()) return;
        input = input.trim();
        
        if (input.equals("help")) {
            ParamAndLog.log(DefaultValue.help);
            return;
        }
        
        if (input.startsWith("--name")) {
            String value = input.substring("--name".length()).trim();
            if (value.isEmpty()) ParamAndLog.log("[-ATT-] Name must include value.");
            else {
                map.put("--name", value);
                ParamAndLog.log("[-MDF-] Modify name to: " + value);
                refreshBashArea();
            }
            return;
        }
        
        if (input.startsWith("#remove ")) {
            for (String key : input.substring(8).trim().split("\\s+")) {
                String bare = key.startsWith("--") ? key.substring(2) : key;
                if (DefaultValue.DEL_BAN.contains(bare)) {
                    ParamAndLog.log("[-WRN-] Parameter protected from deletion: " + bare, true);
                    continue;
                }
                if (map.remove("--" + bare) != null) ParamAndLog.log("[RMO] Removed: " + bare);
                else ParamAndLog.log("[-WRN-] Parameter does not exist: " + bare, true);
            }
            refreshBashArea();
            return;
        }
        
        String[] args = input.split("\\s+");
        int index = 0;
        while (index < args.length) {
            String key = args[index];
            if (!key.startsWith("--")) {
                ParamAndLog.log("[-SYS-] Unknown operation: " + key);
                index++;
                continue;
            }
            
            if (key.equals("--type")) {
                if (index + 1 < args.length && !args[index + 1].startsWith("--")) {
                    String otpType = args[++index];
                    map.put("--type", otpType);
                    boolean exists = Arrays.asList(DefaultValue.types).contains(otpType);
                    if (!exists) ParamAndLog.log("[-ATT-] Custom output type is in use.");
                    DefaultValue.typeBox.setSelectedItem(otpType);
                    ParamAndLog.log("[-MDF-] Output type has been changed to: " + otpType);
                }
                index++;
                continue;
            }
            
            if (index + 1 < args.length && !args[index + 1].startsWith("--")) {
                String value = args[++index];
                if (DefaultValue.MDF_BAN.contains(key.substring(2))) {
                    ParamAndLog.log("[-WRN-] Parameter protected from modification: " + key, true);
                    index++;
                    continue;
                }
                map.put(key, value);
                ParamAndLog.log("[-MDF-] Parameters modified: " + key.substring(2));
            } else ParamAndLog.log("[-WRN-] No value set: " + key.substring(2), true);
            index++;
        }
        refreshBashArea();
    }
    
    @SuppressWarnings("UnusedReturnValue")
    public static int run() {
        if (jdk_jpackage == null) {
            ParamAndLog.log("[-ERO-] JDK root path not selected.", true);
            return -1;
        }
        if (!map.containsKey("--main-class")) {
            int ans = JOptionPane.showConfirmDialog(null, DefaultValue.def_msg, "提示", JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
            if (ans != JOptionPane.YES_OPTION) return -2;
        }
        
        // 使用新的Execute类执行命令
        return Execute.run(new ArrayList<>(), jdk_jpackage, map);
    }
    
    public static void cancel() {
        // 使用新的Execute类取消执行
        Execute.cancel();
    }
    
    public static void resetButtonState() {
        DefaultValue.buildBtn.setEnabled(true);
        DefaultValue.cancelBtn.setEnabled(false);
    }
    
    private void defaultKv() {
        map.clear();
        map.put("--name", "JarPackage");
        map.put("--app-version", "1.0.0.0");
        map.put("--type", type);
    }
    
    public static void setType(String t) {
        type = (t == null || t.isBlank()) ? "exe" : t;
        map.put("--type", type);
        refreshBashArea();
    }
    
    public static void refreshBashArea() {
        StringBuilder sb = new StringBuilder();
        map.forEach((k, v) -> sb.append(k).append(" ").append(v).append("\n"));
        DefaultValue.bashArea.setText(sb.toString());
    }
    
    public boolean jdk_root(File jdkRoot) {
        jdk_jpackage = new File(jdkRoot, "bin" + File.separator + "jpackage");
        ParamAndLog.log("[-SYS-] JDK root path: " + jdkRoot);
        refreshBashArea();
        return true;
    }
    
    public void setupCommandListener() {
        DefaultValue.cmdField.addActionListener(_ -> {
            String txt = DefaultValue.cmdField.getText().trim();
            if (!txt.isEmpty()) {
                input(txt);
                DefaultValue.cmdField.setText("");
            }
        });
    }
}