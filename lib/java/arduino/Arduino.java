package arduino;

// The Arduino API for Java: pins, analog input and PWM output, time and delays. The
// names and constants follow the Arduino core. The pins are numbered as on the board
// (analog pins by their number too: 0 is A0 on most boards).
public final class Arduino {
    private Arduino() {}

    public static final int INPUT = 0;
    public static final int OUTPUT = 1;
    public static final int INPUT_PULLUP = 2;
    public static final int LOW = 0;
    public static final int HIGH = 1;

    // Digital pins.
    public static native void pinMode(int pin, int mode);

    public static native void digitalWrite(int pin, int value);

    public static native int digitalRead(int pin);

    // The pin of the on-board LED.
    public static native int ledBuiltin();

    // Analog input (0..2^bits-1) and PWM output (0..255 by default).
    public static native int analogRead(int pin);

    public static native void analogWrite(int pin, int value);

    public static native void analogReadResolution(int bits);

    public static native void analogWriteResolution(int bits);

    // Time. delay() lets the other Java threads run.
    public static native void delay(long millis);

    public static native void delayMicroseconds(int micros);

    public static native long millis();

    public static native long micros();

    // Scales x from [inMin, inMax] to [outMin, outMax].
    public static long map(long x, long inMin, long inMax, long outMin, long outMax) {
        return (x - inMin) * (outMax - outMin) / (inMax - inMin) + outMin;
    }

    public static long constrain(long x, long low, long high) {
        return x < low ? low : (x > high ? high : x);
    }
}
