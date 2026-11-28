import arduino.Arduino;
import arduino.SPI;
import arduino.Wire;

// Reads a potentiometer (analog input), dims an LED with it (PWM), reads a temperature
// sensor over I2C and pokes an SPI device, once a second.
public class Sensors {
    static final int POTENTIOMETER = 0;   // analog pin
    static final int LED = 9;             // PWM pin
    static final int TEMPERATURE = 0x48;  // I2C address

    public static void setup() {
        Arduino.analogReadResolution(12);
        Arduino.pinMode(LED, Arduino.OUTPUT);
        Wire.begin();
        SPI.begin();
        System.out.println("sensors ready");
    }

    public static void loop() {
        int raw = Arduino.analogRead(POTENTIOMETER);            // 0..4095
        Arduino.analogWrite(LED, (int) Arduino.map(raw, 0, 4095, 0, 255));

        Wire.beginTransmission(TEMPERATURE);                    // select register 0
        Wire.write(0x00);
        Wire.endTransmission();
        Wire.requestFrom(TEMPERATURE, 2);
        int high = Wire.read();
        int low = Wire.read();
        int temperature = (high << 8) | (low & 0xFF);

        int reply = SPI.transfer(0xA5);                         // an SPI device's answer
        System.out.println("pot=" + raw + " temp=" + temperature + " spi=" + reply
                + " t=" + Arduino.millis());
        Arduino.delay(1000);
    }
}
