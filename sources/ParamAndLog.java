import javax.swing.*;
import javax.swing.filechooser.FileSystemView;
import java.awt.*;
import java.io.File;
import java.io.IOException;
import java.util.jar.Attributes;
import java.util.jar.JarFile;
import java.util.jar.Manifest;

public record ParamAndLog(Command cmd) {
    private static JTextArea TARGET;

    public static void install(JTextArea area) {
        TARGET = area;
    }

    public static void log(String msg) {
        log(msg, false);
    }

    public static void log(String msg, boolean wrn) {
        if (TARGET == null) return;
        TARGET.setForeground(wrn ? Color.RED : Color.BLACK);
        TARGET.append(msg + "\n");
        TARGET.setCaretPosition(TARGET.getDocument().getLength());
    }

    public JPanel pal() {
        JPanel p = new JPanel(new GridBagLayout());
        p.setBorder(BorderFactory.createTitledBorder("参数"));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(4, 4, 4, 4);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        addRow(p, gbc, 0, "JDK根路径", DefaultValue.jdkField, JFileChooser.DIRECTORIES_ONLY, this::jdk);
        addRow(p, gbc, 1, "JAR路径", DefaultValue.jarField, JFileChooser.FILES_ONLY, this::jar);
        addRow(p, gbc, 2, "输出目录", DefaultValue.outField, JFileChooser.DIRECTORIES_ONLY, this::output);

        gbc.gridy = 3;
        gbc.gridx = 0;
        gbc.gridwidth = 1;
        gbc.weightx = 0;
        p.add(new JLabel("类型"), gbc);
        gbc.gridx = 1;
        DefaultValue.typeBox.setSelectedItem("exe");
        p.add(DefaultValue.typeBox, gbc);

        gbc.gridy = 4;
        gbc.gridx = 0;
        gbc.gridwidth = 4;
        gbc.weighty = 1;
        gbc.fill = GridBagConstraints.BOTH;
        DefaultValue.logArea.setEditable(false);
        DefaultValue.logArea.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        JScrollPane logScroll = new JScrollPane(DefaultValue.logArea);
        logScroll.setBorder(BorderFactory.createTitledBorder("日志区"));
        p.add(logScroll, gbc);
        DefaultValue.logArea.setText("[-SYS-] Waiting...\n");

        install(DefaultValue.logArea);
        return p;
    }

    private void addRow(JPanel parent, GridBagConstraints gbc, int y, String label, JTextField tf, int fileMode, FileSelectCallback callback) {
        gbc.gridy = y;
        gbc.gridx = 0;
        gbc.gridwidth = 1;
        gbc.weightx = 0;
        parent.add(new JLabel(label), gbc);

        JPanel line = new JPanel(new GridBagLayout());
        GridBagConstraints sub = new GridBagConstraints();
        sub.insets = new Insets(0, 0, 0, 0);
        sub.fill = GridBagConstraints.HORIZONTAL;

        tf.setEditable(false);
        JTextField template = new JTextField();
        template.setColumns(40);
        tf.setPreferredSize(template.getPreferredSize());

        sub.weightx = 1.0;
        sub.gridx = 0;
        line.add(tf, sub);

        JButton btn = new JButton("选择浏览");
        btn.setMargin(new Insets(2, 4, 2, 4));
        JPanel btnPanel = new JPanel(new BorderLayout());
        btnPanel.setBorder(BorderFactory.createEmptyBorder(0, 4, 0, 0));
        btnPanel.add(btn, BorderLayout.CENTER);
        sub.weightx = 0;
        sub.gridx = 1;
        line.add(btnPanel, sub);

        btn.addActionListener(_ -> {
            JFileChooser fc = new JFileChooser(FileSystemView.getFileSystemView().getHomeDirectory());
            fc.setFileSelectionMode(fileMode);
            if (fc.showOpenDialog(line) == JFileChooser.APPROVE_OPTION) {
                File f = fc.getSelectedFile();
                callback.onSelected(f, tf);
            }
        });

        gbc.gridx = 1;
        gbc.gridwidth = 3;
        gbc.weightx = 1.0;
        parent.add(line, gbc);
    }

    private void jdk(File f, JTextField tf) {
        tf.setText(f.getAbsolutePath());
        boolean ok = cmd.jdk_root(f);
        if (!ok) tf.setText("");
    }

    private void jar(File f, JTextField tf) {
        if (!f.getName().toLowerCase().endsWith(".jar")) {
            log("[-WRN-] Not a jar package" + f.getName(), true);
            tf.setText("");
            return;
        }
        tf.setText(f.getAbsolutePath());
        cmd.input("--name", f.getName());
        cmd.input("--input", f.getParent());
        cmd.input("--main-jar", f.getName());
        String mainClass = scanMainClass(f);
        if (mainClass != null) {
            log("[-SYS-] Loaded main class class: '" + mainClass + "', has inserted.");
            cmd.input("--main-class", mainClass);
        } else log("[-ATT-] Main class not found, default value will be used");
        Command.refreshBashArea();
    }

    private void output(File f, JTextField tf) {
        tf.setText(f.getAbsolutePath());
        cmd.input("--dest", f.getAbsolutePath());
        log("[-SYS-] Output set to:" + f.getAbsolutePath());
        Command.refreshBashArea();
    }

    private static String scanMainClass(File jar) {
        try (JarFile jf = new JarFile(jar)) {
            Manifest mf = jf.getManifest();
            if (mf == null) return null;
            Attributes attr = mf.getMainAttributes();
            return attr.getValue(Attributes.Name.MAIN_CLASS);
        } catch (IOException e) {
            return null;
        }
    }

    @FunctionalInterface
    interface FileSelectCallback {
        void onSelected(File file, JTextField targetField);
    }
}