import javax.swing.*;
import java.util.Set;

public class DefaultValue {
    public static final String TITLE = "JarPackage 快捷打包";
    public static final Set<String> DEL_BAN = Set.of("input", "dest", "name");
    public static final Set<String> MDF_BAN = Set.of("input", "dest");
    public static final String help = """

            ︱--> help =====================================================================︱
            ︱ Usage:                                                                       ︱
            ︱   --parameter value        Add or replace a parameter.                       ︱
            ︱   #remove parameter        Remove the parameter.                             ︱
            ︱                                                                              ︱
            ︱ Common jpackage parameters:                                                  ︱
            ︱   --name                       Application name (default: JarPackage)        ︱
            ︱   --app-version                Application version (default: 1.0.0.0)        ︱
            ︱   --type                       Package type (default: exe)                   ︱
            ︱   --main-jar                   Main JAR file                                 ︱
            ︱   --main-class                 Main class name                               ︱
            ︱   --vendor                     Vendor name                                   ︱
            ︱   --dest                       Output directory                              ︱
            ︱   --icon                       Path to icon file                             ︱
            ︱   --input                      Input directory containing JARs               ︱
            ︱   --runtime-image              Custom runtime image directory                ︱
            ︱   --java-options               JVM options                                   ︱
            ︱   --arguments                  Command-line arguments for the app            ︱
            ︱   --license-file               Path to license file                          ︱
            ︱   --resource-dir               Directory with override resources             ︱
            ︱   --file-associations          File associations description file            ︱
            ︱   --install-dir                Installation directory                        ︱
            ︱   --win-dir-chooser            Enable Windows directory chooser              ︱
            ︱   --win-menu                   Create Windows Start-menu shortcut            ︱
            ︱   --win-shortcut               Create Windows desktop shortcut               ︱
            ︱   --win-per-user-install       Install for current user only                 ︱
            ︱                                                                              ︱
            ︱ Tips:                                                                        ︱
            ︱   You can find the full, up-to-date list of jpackage options                 ︱
            ︱   in Oracle's official documentation.                                        ︱
            ︱==============================================================================︱

            >> Waiting.""";

    public static final double RIG_RATIO = 0.3;
    public static final String[] types = {"app-image", "exe", "msi", "deb", "rpm", "dmg", "pkg"};
    public static final JComboBox<String> typeBox = new JComboBox<>(types);
    public static final JTextField jarField = new JTextField(20);
    public static final JTextField outField = new JTextField(20);
    public static final JTextField jdkField = new JTextField(20);
    public static final JTextArea bashArea = new JTextArea(12, 30);
    public static final JTextArea logArea = new JTextArea(6, 30);
    public static final JTextField cmdField = new JTextField(40);
    public static final JButton buildBtn = new JButton("开始打包");
    public static final JButton cancelBtn = new JButton("取消");
    public static final JButton clearBtn = new JButton("清空日志");

    public static final String def_msg = """
            未设置启动类，打包后的文件
            将无法直接启动，是否确定？
            """;

    public static void addTypeBoxListener(Runnable onChange) {
        typeBox.addActionListener(_ -> onChange.run());
    }
}