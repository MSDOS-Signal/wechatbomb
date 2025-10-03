import java.awt.*;
import java.awt.datatransfer.Clipboard;
import java.awt.datatransfer.StringSelection;
import java.awt.event.*;
import java.util.Random;
import javax.swing.*;
import javax.swing.border.*;

public class DelayedPasteSimulator {
    private static volatile boolean isTerminated = false;
    private static Point initialMousePos;
    private static final int MOUSE_MOVE_THRESHOLD = 5;

    // 配色方案
    private static final Color PRIMARY_BLUE = new Color(49, 130, 246);
    private static final Color LIGHT_GRAY_BG = new Color(245, 247, 250);
    private static final Color WARNING_BG = new Color(255, 245, 245);
    private static final Color WARNING_BORDER = new Color(239, 68, 68);
    private static final Color FIELD_BORDER = new Color(209, 213, 219);

    // UI 组件
    private static JTextArea messageArea;
    private static JTextField countField;
    private static JTextField delayField;
    private static JTextField jitterField;
    private static JCheckBox sendEnterCheck;
    private static JCheckBox dryRunCheck;
    private static JTextField countdownField;
    private static JButton startButton;
    private static JButton stopButton;
    private static JProgressBar progressBar;
    private static JLabel statusLabel;
    private static JTextArea logArea;

    public static void main(String[] args) {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            Font defaultFont = new Font("Microsoft YaHei", Font.PLAIN, 13);
            UIManager.put("Label.font", defaultFont);
            UIManager.put("TextField.font", defaultFont);
            UIManager.put("TextArea.font", defaultFont);
            UIManager.put("Button.font", defaultFont);
        } catch (Exception e) {
        }
        SwingUtilities.invokeLater(DelayedPasteSimulator::showMainWindow);
    }

    private static void showMainWindow() {
        JFrame frame = new JFrame("自动发送助手（安全版）");
        frame.setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
        JPanel root = new JPanel(new BorderLayout(12, 12));
        root.setBorder(new EmptyBorder(12, 12, 12, 12));
        root.setBackground(LIGHT_GRAY_BG);

        // 顶部标题
        JLabel title = new JLabel("自动发送助手（仅对已聚焦输入框执行）");
        title.setForeground(PRIMARY_BLUE);
        title.setFont(new Font("Microsoft YaHei", Font.BOLD, 16));
        root.add(title, BorderLayout.NORTH);

        // 中部：表单+日志
        JPanel center = new JPanel(new GridBagLayout());
        center.setBackground(LIGHT_GRAY_BG);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(8, 0, 8, 10);
        gbc.anchor = GridBagConstraints.NORTHWEST;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.gridx = 0;
        gbc.gridy = 0;

        // 消息文本
        JLabel msgLabel = new JLabel("发送内容（会复制到剪贴板并粘贴）:");
        center.add(msgLabel, gbc);
        gbc.gridy++;
        messageArea = new JTextArea(4, 40);
        messageArea.setLineWrap(true);
        messageArea.setWrapStyleWord(true);
        messageArea.setBorder(new LineBorder(FIELD_BORDER, 1));
        JScrollPane msgScroll = new JScrollPane(messageArea);
        center.add(msgScroll, gbc);

        // 参数行1：次数、间隔、抖动
        gbc.gridy++;
        JPanel row1 = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        row1.setBackground(LIGHT_GRAY_BG);
        row1.add(new JLabel("次数:"));
        countField = new JTextField("10", 6);
        countField.setBorder(new LineBorder(FIELD_BORDER, 1));
        row1.add(countField);
        row1.add(new JLabel("间隔(ms):"));
        delayField = new JTextField("1000", 8);
        delayField.setBorder(new LineBorder(FIELD_BORDER, 1));
        row1.add(delayField);
        row1.add(new JLabel("抖动±(ms):"));
        jitterField = new JTextField("200", 6);
        jitterField.setBorder(new LineBorder(FIELD_BORDER, 1));
        row1.add(jitterField);
        center.add(row1, gbc);

        // 参数行2：选项
        gbc.gridy++;
        JPanel row2 = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        row2.setBackground(LIGHT_GRAY_BG);
        sendEnterCheck = new JCheckBox("粘贴后按Enter", true);
        dryRunCheck = new JCheckBox("干跑（不发送，仅预演）", false);
        row2.add(sendEnterCheck);
        row2.add(dryRunCheck);
        row2.add(new JLabel("倒计时(s):"));
        countdownField = new JTextField("5", 4);
        countdownField.setBorder(new LineBorder(FIELD_BORDER, 1));
        row2.add(countdownField);
        center.add(row2, gbc);

        // 提示
        gbc.gridy++;
        JPanel warn = new JPanel(new BorderLayout());
        warn.setBackground(WARNING_BG);
        warn.setBorder(new CompoundBorder(new LineBorder(WARNING_BORDER, 1, true), new EmptyBorder(10, 10, 10, 10)));
        JLabel warnText = new JLabel("执行前请切换到目标输入框；执行中移动鼠标将立即停止。");
        warn.add(warnText, BorderLayout.CENTER);
        center.add(warn, gbc);

        // 日志
        gbc.gridy++;
        logArea = new JTextArea(8, 40);
        logArea.setEditable(false);
        logArea.setLineWrap(true);
        JScrollPane logScroll = new JScrollPane(logArea);
        center.add(logScroll, gbc);

        root.add(center, BorderLayout.CENTER);

        // 底部：控制与状态
        JPanel bottom = new JPanel(new BorderLayout(10, 0));
        bottom.setBackground(LIGHT_GRAY_BG);
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        buttons.setBackground(LIGHT_GRAY_BG);
        startButton = createPrimaryButton("开始");
        stopButton = new JButton("停止");
        stopButton.setEnabled(false);
        buttons.add(startButton);
        buttons.add(stopButton);
        bottom.add(buttons, BorderLayout.WEST);

        JPanel statusPanel = new JPanel(new BorderLayout(8, 0));
        statusPanel.setBackground(LIGHT_GRAY_BG);
        progressBar = new JProgressBar(0, 100);
        statusLabel = new JLabel("待命");
        statusPanel.add(progressBar, BorderLayout.CENTER);
        statusPanel.add(statusLabel, BorderLayout.EAST);
        bottom.add(statusPanel, BorderLayout.CENTER);

        root.add(bottom, BorderLayout.SOUTH);

        frame.setContentPane(root);
        frame.pack();
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);

        // 事件
        startButton.addActionListener(e -> onStart());
        stopButton.addActionListener(e -> onStop());
    }

    private static JButton createPrimaryButton(String text) {
        JButton b = new JButton(text);
        b.setBackground(LIGHT_GRAY_BG);
        b.setForeground(Color.BLACK);
        b.setFocusPainted(false);
        b.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(PRIMARY_BLUE, 1),
                BorderFactory.createEmptyBorder(5, 15, 5, 15)
        ));
        b.addMouseListener(new MouseAdapter() {
            @Override public void mouseEntered(MouseEvent e) { b.setBackground(new Color(230, 240, 255)); }
            @Override public void mouseExited(MouseEvent e) { b.setBackground(LIGHT_GRAY_BG); }
        });
        return b;
    }

    private static void onStart() {
        String text = messageArea.getText();
        int count;
        int delayMs;
        int jitterMs;
        int countdownSec;
        try {
            count = Integer.parseInt(countField.getText().trim());
            delayMs = Integer.parseInt(delayField.getText().trim());
            jitterMs = Integer.parseInt(jitterField.getText().trim());
            countdownSec = Integer.parseInt(countdownField.getText().trim());
            if (count <= 0 || delayMs < 0 || jitterMs < 0 || countdownSec < 0) throw new NumberFormatException();
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(null, "请输入有效的数字（次数>0，时间≥0）", "输入错误", JOptionPane.ERROR_MESSAGE);
            return;
        }
        boolean sendEnter = sendEnterCheck.isSelected();
        boolean dryRun = dryRunCheck.isSelected();

        isTerminated = false;
        startButton.setEnabled(false);
        stopButton.setEnabled(true);
        appendLog("准备开始：" + count + " 次，间隔 " + delayMs + "ms ±" + jitterMs + (sendEnter ? ", 回车" : ", 不回车") + (dryRun ? ", 干跑" : ""));

        // 倒计时
        new Thread(() -> {
            try {
                for (int s = countdownSec; s > 0; s--) {
                    if (isTerminated) return;
                    setStatus("倒计时 " + s + "s，切换到目标输入框…");
                    Thread.sleep(1000);
                }
                executeOperations(text, count, delayMs, jitterMs, sendEnter, dryRun);
            } catch (InterruptedException ignored) {
            }
        }, "countdown").start();
    }

    private static void onStop() {
        isTerminated = true;
        appendLog("收到停止指令");
        setStatus("已停止");
        startButton.setEnabled(true);
        stopButton.setEnabled(false);
    }

    private static void executeOperations(String text, int count, int delayMs, int jitterMs, boolean sendEnter, boolean dryRun) {
        try {
            Robot robot = new Robot();
            Random random = new Random();

            initialMousePos = MouseInfo.getPointerInfo().getLocation();
            startMouseMoveListener();

            progressBar.setValue(0);
            for (int i = 0; i < count; i++) {
                if (isTerminated) {
                    appendLog("已终止（鼠标移动或停止指令）");
                    break;
                }

                setStatus("执行第 " + (i + 1) + "/" + count + " 次");
                if (dryRun) {
                    appendLog("[DRY] → " + text);
                } else {
                    // 设置剪贴板内容
                    Clipboard cb = Toolkit.getDefaultToolkit().getSystemClipboard();
                    cb.setContents(new StringSelection(text), null);
                    // 粘贴
                    robot.keyPress(KeyEvent.VK_CONTROL);
                    robot.keyPress(KeyEvent.VK_V);
                    robot.keyRelease(KeyEvent.VK_V);
                    robot.keyRelease(KeyEvent.VK_CONTROL);
                    robot.delay(80);
                    if (sendEnter) {
                        robot.keyPress(KeyEvent.VK_ENTER);
                        robot.keyRelease(KeyEvent.VK_ENTER);
                    }
                }

                appendLog("完成第 " + (i + 1) + " 次");
                progressBar.setValue((int) (((i + 1) * 100.0) / count));

                if (i < count - 1) {
                    int jitter = jitterMs == 0 ? 0 : (random.nextInt(jitterMs * 2 + 1) - jitterMs);
                    int wait = Math.max(0, delayMs + jitter);
                    int remaining = wait;
                    while (remaining > 0 && !isTerminated) {
                        int step = Math.min(remaining, 50);
                        robot.delay(step);
                        remaining -= step;
                    }
                }
            }

            if (!isTerminated) {
                setStatus("完成");
                appendLog("所有操作执行完毕");
            }
        } catch (AWTException e) {
            JOptionPane.showMessageDialog(null, "无法创建Robot，模拟发送失败", "错误", JOptionPane.ERROR_MESSAGE);
            appendLog("错误：" + e.getMessage());
        } finally {
            SwingUtilities.invokeLater(() -> {
                startButton.setEnabled(true);
                stopButton.setEnabled(false);
            });
        }
    }

    private static void startMouseMoveListener() {
        Thread t = new Thread(() -> {
            while (!isTerminated) {
                try {
                    Point current = MouseInfo.getPointerInfo().getLocation();
                    int dx = Math.abs(current.x - initialMousePos.x);
                    int dy = Math.abs(current.y - initialMousePos.y);
                    if (dx > MOUSE_MOVE_THRESHOLD || dy > MOUSE_MOVE_THRESHOLD) {
                        isTerminated = true;
                        appendLog("检测到鼠标移动，已停止");
                        setStatus("已停止（鼠标移动）");
                        SwingUtilities.invokeLater(() -> {
                            startButton.setEnabled(true);
                            stopButton.setEnabled(false);
                        });
                        break;
                    }
                    Thread.sleep(30);
                } catch (InterruptedException | HeadlessException ignored) {
                }
            }
        }, "mouse-guard");
        t.setDaemon(true);
        t.start();
    }

    private static void setStatus(String s) {
        SwingUtilities.invokeLater(() -> statusLabel.setText(s));
    }

    private static void appendLog(String s) {
        SwingUtilities.invokeLater(() -> {
            logArea.append(s + "\n");
            logArea.setCaretPosition(logArea.getDocument().getLength());
        });
    }

    static class RoundedBorder implements Border {
        private int radius;
        RoundedBorder(int radius) { this.radius = radius; }
        public Insets getBorderInsets(Component c) { return new Insets(radius + 1, radius + 1, radius + 2, radius); }
        public boolean isBorderOpaque() { return true; }
        public void paintBorder(Component c, Graphics g, int x, int y, int width, int height) {
            g.setColor(c.getBackground());
            g.drawRoundRect(x, y, width - 1, height - 1, radius, radius);
        }
    }
}