/*
 * Traffic Light Controller - Arduino Uno
 * Communicates with a Java Swing app over USB Serial (9600 baud).
 *
 * Commands (one per line, from Java):
 *   RED / YELLOW / GREEN  -> manual mode, show that light
 *   AUTO                  -> automatic cycle (green 5s, yellow 2s, red 5s)
 *   OFF                   -> all lights off
 *   STATUS                -> reply with current state
 * Replies (to Java):
 *   READY                 -> board started
 *   STATE:<RED|YELLOW|GREEN|OFF>  -> sent every time the light changes
 *   MODE:<AUTO|MANUAL>
 *   ERR:<text>            -> unknown command
 */

const int RED_PIN = 13;
const int YELLOW_PIN = 12;
const int GREEN_PIN = 11;

const unsigned long GREEN_MS = 5000;
const unsigned long YELLOW_MS = 2000;
const unsigned long RED_MS = 5000;

enum Light { OFF, RED, YELLOW, GREEN };
Light current = OFF;
bool autoMode = true;
unsigned long lastChange = 0;
String input = "";

const char* lightName(Light l) {
  switch (l) {
    case RED: return "RED";
    case YELLOW: return "YELLOW";
    case GREEN: return "GREEN";
    default: return "OFF";
  }
}

void setLight(Light l) {
  current = l;
  digitalWrite(RED_PIN, l == RED);
  digitalWrite(YELLOW_PIN, l == YELLOW);
  digitalWrite(GREEN_PIN, l == GREEN);
  lastChange = millis();
  Serial.print("STATE:");
  Serial.println(lightName(l));
}

void sendMode() {
  Serial.print("MODE:");
  Serial.println(autoMode ? "AUTO" : "MANUAL");
}

void handleCommand(String cmd) {
  cmd.trim();
  cmd.toUpperCase();
  if (cmd.length() == 0) return;

  if (cmd == "RED")         { autoMode = false; sendMode(); setLight(RED); }
  else if (cmd == "YELLOW") { autoMode = false; sendMode(); setLight(YELLOW); }
  else if (cmd == "GREEN")  { autoMode = false; sendMode(); setLight(GREEN); }
  else if (cmd == "OFF")    { autoMode = false; sendMode(); setLight(OFF); }
  else if (cmd == "AUTO")   { autoMode = true;  sendMode(); setLight(GREEN); }
  else if (cmd == "STATUS") { sendMode(); Serial.print("STATE:"); Serial.println(lightName(current)); }
  else { Serial.print("ERR:Unknown command "); Serial.println(cmd); }
}

void setup() {
  pinMode(RED_PIN, OUTPUT);
  pinMode(YELLOW_PIN, OUTPUT);
  pinMode(GREEN_PIN, OUTPUT);
  Serial.begin(9600);
  Serial.println("READY");
  sendMode();
  setLight(GREEN);
}

void loop() {
  // 1. Read serial commands without blocking
  while (Serial.available() > 0) {
    char c = Serial.read();
    if (c == '\n') { handleCommand(input); input = ""; }
    else if (c != '\r') input += c;
  }

  // 2. Automatic cycle using millis() (no delay)
  if (autoMode) {
    unsigned long elapsed = millis() - lastChange;
    if (current == GREEN && elapsed >= GREEN_MS) setLight(YELLOW);
    else if (current == YELLOW && elapsed >= YELLOW_MS) setLight(RED);
    else if (current == RED && elapsed >= RED_MS) setLight(GREEN);
    else if (current == OFF) setLight(GREEN);
  }
}
