# Traffic Light Controller (Wokwi Arduino + Java Swing)

A Java Swing desktop app controls an Arduino traffic light over **USB Serial (COM port)**.
The Arduino can run an automatic cycle or be switched manually from the app, and it reports
every light change back, so the window always mirrors the real LEDs.

**Report:** https://sandra-jaimy.github.io/traffic-light/

## Folder structure
```
arduino/traffic_light/traffic_light.ino   Arduino sketch
arduino/traffic_light/diagram.json        Wokwi wiring
java-app/                                 Java Swing app (Maven)
docs/index.html                           GitHub Pages report
```

## Hardware
| Part | Arduino pin |
|---|---|
| Red LED + 220 Ω | D13 |
| Yellow LED + 220 Ω | D12 |
| Green LED + 220 Ω | D11 |
| All LED cathodes | GND |

## Serial protocol (9600 baud, one message per line)
| Java → Arduino | Meaning |
|---|---|
| `RED` / `YELLOW` / `GREEN` | Manual mode, show that light |
| `AUTO` | Automatic cycle: green 5 s → yellow 2 s → red 5 s |
| `OFF` | All lights off |
| `STATUS` | Ask for current mode and light |

| Arduino → Java | Meaning |
|---|---|
| `READY` | Board started |
| `STATE:RED` etc. | Light changed |
| `MODE:AUTO` / `MODE:MANUAL` | Current mode |
| `ERR:...` | Unknown command |

## Run it
1. **Wokwi:** create a new Arduino Uno project at wokwi.com, paste `traffic_light.ino` and `diagram.json`, press Play. Type `RED`, `AUTO` etc. in the Serial Monitor to test.
2. **Real board:** upload the same sketch to an Arduino Uno with the Arduino IDE. Close the Serial Monitor afterwards (only one program can use the COM port).
3. **Java app:** needs JDK 17 and Maven.
   ```
   cd java-app
   mvn package
   java -jar target/traffic-light-1.0.jar
   ```
4. Choose the COM port, press **Connect**, then use the buttons.
