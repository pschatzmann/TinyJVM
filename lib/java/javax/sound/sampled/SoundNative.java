package javax.sound.sampled;

import java.io.IOException;

// Native audio sink (see src/tinyjvm/Audio.h). One line at a time.
final class SoundNative {
    private SoundNative() {}

    // Whether an audio sink is installed.
    static native boolean available();

    // Opens the sink for this PCM format; throws LineUnavailableException when the
    // hardware cannot play it, or when a line is already open.
    static native void open(float sampleRate, int bits, int channels, boolean signed, boolean bigEndian)
            throws LineUnavailableException;

    // Writes len bytes to the open sink; returns len.
    static native int write(byte[] b, int off, int len);

    static native void close();

    // Total bytes written through this VM (for tests).
    static native long bytesWritten();
}
