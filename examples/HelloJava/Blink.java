import arduino.Arduino;

// Blinks the on-board LED: one second on, one second off.
public class Blink {
    public static void setup() {
        Arduino.pinMode(Arduino.ledBuiltin(), Arduino.OUTPUT);
        System.out.println("Blink ready");
    }

    public static void loop() {
        Arduino.digitalWrite(Arduino.ledBuiltin(), Arduino.HIGH);
        Arduino.delay(1000);
        Arduino.digitalWrite(Arduino.ledBuiltin(), Arduino.LOW);
        Arduino.delay(1000);
    }
}
