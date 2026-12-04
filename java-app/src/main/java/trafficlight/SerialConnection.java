package trafficlight;

import com.fazecast.jSerialComm.SerialPort;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.function.Consumer;

/** Opens a COM port, sends text lines and passes every received line to a listener. */
public class SerialConnection {
    private SerialPort port;
    private Thread reader;
    private volatile boolean running;

    public static String[] listPorts() {
        SerialPort[] ports = SerialPort.getCommPorts();
        String[] names = new String[ports.length];
        for (int i = 0; i < ports.length; i++) names[i] = ports[i].getSystemPortName();
        return names;
    }

    public boolean open(String portName, Consumer<String> onLine, Runnable onLost) {
        port = SerialPort.getCommPort(portName);
        port.setComPortParameters(9600, 8, SerialPort.ONE_STOP_BIT, SerialPort.NO_PARITY);
        port.setComPortTimeouts(SerialPort.TIMEOUT_READ_SEMI_BLOCKING, 0, 0);
        if (!port.openPort()) return false;

        running = true;
        reader = new Thread(() -> {
            try (BufferedReader in = new BufferedReader(
                    new InputStreamReader(port.getInputStream(), StandardCharsets.US_ASCII))) {
                String line;
                while (running && (line = in.readLine()) != null) {
                    line = line.trim();
                    if (!line.isEmpty()) onLine.accept(line);
                }
            } catch (Exception e) {
                // stream closed or cable unplugged
            }
            if (running) { running = false; onLost.run(); }
        }, "serial-reader");
        reader.setDaemon(true);
        reader.start();
        return true;
    }

    public void send(String command) {
        if (!isOpen()) return;
        try {
            OutputStream out = port.getOutputStream();
            out.write((command + "\n").getBytes(StandardCharsets.US_ASCII));
            out.flush();
        } catch (Exception e) {
            close();
        }
    }

    public boolean isOpen() {
        return port != null && port.isOpen();
    }

    public void close() {
        running = false;
        if (port != null) port.closePort();
    }
}
