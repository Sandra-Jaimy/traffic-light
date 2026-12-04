package trafficlight;

import javax.swing.*;
import java.awt.*;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

/** Java Swing window that controls the Arduino traffic light over USB Serial. */
public class TrafficLightApp extends JFrame {
    private final SerialConnection serial = new SerialConnection();
    private final JComboBox<String> portBox = new JComboBox<>();
    private final JButton connectBtn = new JButton("Connect");
    private final JLabel statusLabel = new JLabel("Not connected");
    private final JLabel modeLabel = new JLabel("Mode: -");
    private final LightPanel lightPanel = new LightPanel();
    private final JTextArea log = new JTextArea(10, 30);
    private final JButton[] controlButtons;

    public TrafficLightApp() {
        super("Traffic Light Controller");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLayout(new BorderLayout(10, 10));

        // Top: port selection
        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JButton refreshBtn = new JButton("Refresh");
        top.add(new JLabel("COM port:"));
        top.add(portBox);
        top.add(refreshBtn);
        top.add(connectBtn);
        top.add(statusLabel);
        add(top, BorderLayout.NORTH);

        // Center: the traffic light drawing
        add(lightPanel, BorderLayout.CENTER);

        // Right: control buttons
        JButton red = new JButton("Red");
        JButton yellow = new JButton("Yellow");
        JButton green = new JButton("Green");
        JButton auto = new JButton("Auto cycle");
        JButton off = new JButton("Off");
        controlButtons = new JButton[]{red, yellow, green, auto, off};
        JPanel controls = new JPanel(new GridLayout(0, 1, 6, 6));
        controls.setBorder(BorderFactory.createTitledBorder("Control"));
        for (JButton b : controlButtons) { controls.add(b); b.setEnabled(false); }
        controls.add(modeLabel);
        add(controls, BorderLayout.EAST);

        // Bottom: serial log
        log.setEditable(false);
        log.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        JScrollPane scroll = new JScrollPane(log);
        scroll.setBorder(BorderFactory.createTitledBorder("Serial log"));
        add(scroll, BorderLayout.SOUTH);

        refreshBtn.addActionListener(e -> refreshPorts());
        connectBtn.addActionListener(e -> toggleConnection());
        red.addActionListener(e -> send("RED"));
        yellow.addActionListener(e -> send("YELLOW"));
        green.addActionListener(e -> send("GREEN"));
        auto.addActionListener(e -> send("AUTO"));
        off.addActionListener(e -> send("OFF"));

        refreshPorts();
        pack();
        setLocationRelativeTo(null);
    }

    private void refreshPorts() {
        portBox.removeAllItems();
        for (String p : SerialConnection.listPorts()) portBox.addItem(p);
    }

    private void toggleConnection() {
        if (serial.isOpen()) {
            serial.close();
            setConnected(false, "Disconnected");
            return;
        }
        String port = (String) portBox.getSelectedItem();
        if (port == null) {
            JOptionPane.showMessageDialog(this, "No COM port found. Plug in the Arduino and press Refresh.");
            return;
        }
        boolean ok = serial.open(port,
                line -> SwingUtilities.invokeLater(() -> handleLine(line)),
                () -> SwingUtilities.invokeLater(() -> setConnected(false, "Connection lost")));
        if (ok) {
            setConnected(true, "Connected to " + port);
            // Uno resets when the port opens; ask for status after it boots
            new Timer(2000, e -> { send("STATUS"); ((Timer) e.getSource()).stop(); }).start();
        } else {
            JOptionPane.showMessageDialog(this, "Could not open " + port + ". Close the Arduino IDE Serial Monitor and try again.");
        }
    }

    private void setConnected(boolean connected, String text) {
        statusLabel.setText(text);
        connectBtn.setText(connected ? "Disconnect" : "Connect");
        portBox.setEnabled(!connected);
        for (JButton b : controlButtons) b.setEnabled(connected);
        if (!connected) { lightPanel.setLight("OFF"); modeLabel.setText("Mode: -"); }
        addLog("-- " + text);
    }

    private void send(String cmd) {
        serial.send(cmd);
        addLog("-> " + cmd);
    }

    /** Messages from Arduino: READY, STATE:<light>, MODE:<mode>, ERR:<text> */
    private void handleLine(String line) {
        addLog("<- " + line);
        if (line.startsWith("STATE:")) lightPanel.setLight(line.substring(6));
        else if (line.startsWith("MODE:")) modeLabel.setText("Mode: " + line.substring(5));
        else if (line.startsWith("ERR:")) statusLabel.setText("Arduino error: " + line.substring(4));
    }

    private void addLog(String text) {
        String time = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss"));
        log.append(time + "  " + text + "\n");
        log.setCaretPosition(log.getDocument().getLength());
    }

    /** Draws a traffic light that mirrors the real LEDs. */
    static class LightPanel extends JPanel {
        private String light = "OFF";

        LightPanel() { setPreferredSize(new Dimension(180, 340)); }

        void setLight(String l) { light = l; repaint(); }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g;
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int w = 110, h = 300;
            int x = (getWidth() - w) / 2, y = (getHeight() - h) / 2;
            g2.setColor(new Color(40, 40, 40));
            g2.fillRoundRect(x, y, w, h, 30, 30);
            drawLamp(g2, x + 15, y + 15, "RED".equals(light), Color.RED);
            drawLamp(g2, x + 15, y + 105, "YELLOW".equals(light), Color.YELLOW);
            drawLamp(g2, x + 15, y + 195, "GREEN".equals(light), Color.GREEN);
        }

        private void drawLamp(Graphics2D g2, int x, int y, boolean on, Color c) {
            g2.setColor(on ? c : c.darker().darker().darker());
            g2.fillOval(x, y, 80, 80);
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new TrafficLightApp().setVisible(true));
    }
}
