import javax.swing.*;
import java.awt.*;

public class Launcher extends JFrame {
    private static final Command cmd = new Command();
    private static final ParamAndLog pl = new ParamAndLog(cmd);

    public static void main(String[] args) {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignore) {
        }
        SwingUtilities.invokeLater(() -> new Launcher().setVisible(true));
    }

    public Launcher() {
        super(DefaultValue.TITLE);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setContentPane(rootConf());
        setSize(800, 500);
        setLocationRelativeTo(null);
        setResizable(false);

        DefaultValue.addTypeBoxListener(() -> {
            String selected = (String) DefaultValue.typeBox.getSelectedItem();
            Command.setType(selected);
        });
    }

    private JPanel rootConf() {
        JPanel root = new JPanel();
        root.setLayout(new BoxLayout(root, BoxLayout.Y_AXIS));
        root.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));

        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, pl.pal(), cmd.bashView());
        split.setResizeWeight(1.0 - DefaultValue.RIG_RATIO);
        split.setAlignmentX(Component.CENTER_ALIGNMENT);
        split.setMaximumSize(new Dimension(Integer.MAX_VALUE, Integer.MAX_VALUE));

        JPanel cmdPanel = new JPanel(new BorderLayout());
        cmdPanel.setBorder(BorderFactory.createTitledBorder("Command - 输入 help 以获得帮助"));
        cmdPanel.add(DefaultValue.cmdField, BorderLayout.CENTER);
        cmdPanel.setAlignmentX(Component.CENTER_ALIGNMENT);
        cmdPanel.setMaximumSize(new Dimension(Integer.MAX_VALUE, DefaultValue.cmdField.getPreferredSize().height + 30));

        JPanel buttonPanel = buildButtonBar();
        buttonPanel.setAlignmentX(Component.CENTER_ALIGNMENT);

        root.add(split);
        root.add(Box.createRigidArea(new Dimension(0, 8)));
        root.add(cmdPanel);
        root.add(Box.createRigidArea(new Dimension(0, 8)));
        root.add(buttonPanel);

        cmd.setupCommandListener();
        return root;
    }

    private JPanel buildButtonBar() {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        DefaultValue.buildBtn.addActionListener(_ -> Command.run());
        DefaultValue.cancelBtn.setEnabled(false);
        DefaultValue.cancelBtn.addActionListener(_ -> Command.cancel());
        DefaultValue.clearBtn.addActionListener(_ -> {
            DefaultValue.logArea.setText("[-LOG-] Logs has cleared.\n");
            ParamAndLog.log("[-SYS-] Waiting...");
            DefaultValue.logArea.setCaretPosition(DefaultValue.logArea.getDocument().getLength());
        });
        p.add(DefaultValue.clearBtn);
        p.add(DefaultValue.cancelBtn);
        p.add(DefaultValue.buildBtn);
        return p;
    }
}