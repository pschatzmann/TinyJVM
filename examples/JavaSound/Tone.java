import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.LineUnavailableException;
import javax.sound.sampled.SourceDataLine;

// Plays a square wave through javax.sound.sampled: about one second of 440 Hz tone.
public class Tone {
    public static void play() throws LineUnavailableException {
        AudioFormat format = new AudioFormat(22050f, 16, 1, true, false);
        SourceDataLine line = AudioSystem.getSourceDataLine(format);
        line.open(format, 2048);
        line.start();
        // Half a period of 440 Hz at 22050 Hz is about 25 frames.
        byte[] buffer = new byte[2 * 256];
        for (int block = 0; block < 86; block++) {
            for (int frame = 0; frame < 256; frame++) {
                int sample = ((block * 256 + frame) / 25) % 2 == 0 ? 6000 : -6000;
                buffer[2 * frame] = (byte) (sample & 0xFF);
                buffer[2 * frame + 1] = (byte) ((sample >> 8) & 0xFF);
            }
            line.write(buffer, 0, buffer.length);
        }
        line.drain();
        line.stop();
        line.close();
    }
}
