import arduino.Arduino;
import arduino.SPI;
import arduino.Wire;

// The Arduino API on the host: the simulated pins, bus and clock.
public class ArduinoTest {
    public static void main(String[] args) {
        Arduino.pinMode(13, Arduino.OUTPUT);
        Arduino.digitalWrite(13, Arduino.HIGH);
        System.out.println(Arduino.digitalRead(13));
        Arduino.digitalWrite(13, Arduino.LOW);
        System.out.println(Arduino.digitalRead(13));
        Arduino.pinMode(2, Arduino.INPUT);
        System.out.println(Arduino.digitalRead(2));

        System.out.println(Arduino.analogRead(0));
        Arduino.analogReadResolution(12);
        Arduino.analogWrite(9, 128);

        SPI.begin();
        System.out.println(SPI.transfer(0x5A));
        byte[] buffer = {1, 2, 3};
        SPI.transfer(buffer, 0, buffer.length);
        System.out.println(buffer[0] + " " + buffer[1] + " " + buffer[2]);
        SPI.end();

        Wire.begin();
        Wire.beginTransmission(0x3C);
        Wire.write(7);
        Wire.write(8);
        System.out.println(Wire.endTransmission());
        System.out.println(Wire.requestFrom(0x3C, 3));
        System.out.println(Wire.available());
        System.out.println(Wire.read() + " " + Wire.read() + " " + Wire.read());
        System.out.println(Wire.read());
        Wire.end();

        long start = Arduino.millis();
        Arduino.delay(30);
        System.out.println(Arduino.millis() - start >= 30);
        System.out.println(Arduino.map(50, 0, 100, 0, 1000));
        System.out.println(Arduino.constrain(5, 10, 20));
    }
}
