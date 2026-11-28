import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.SourceDataLine;

// A SourceDataLine on the null audio sink of the host build. Expected output is
// written by hand: a JDK without an audio device has no line to compare with.
public class SoundLineTest {
    public static void main(String[] args) throws Exception {
        AudioFormat format = new AudioFormat(22050f, 16, 1, true, false);
        SourceDataLine line = AudioSystem.getSourceDataLine(format);
        System.out.println(line.isOpen());

        line.open(format, 4096);
        System.out.println(line.isOpen() + " " + line.getBufferSize() + " " + line.getFormat().getSampleRate());
        line.start();
        System.out.println(line.isRunning());

        byte[] samples = new byte[1000];
        for (int i = 0; i < samples.length; i++) samples[i] = (byte) i;
        System.out.println("wrote " + line.write(samples, 0, 600));
        System.out.println("wrote " + line.write(samples, 600, 400));
        line.drain();

        line.stop();
        System.out.println(line.isRunning());
        line.close();
        System.out.println(line.isOpen());

        try {
            AudioSystem.getSourceDataLine(format).write(samples, 0, 1);
        } catch (IllegalStateException e) {
            System.out.println("not open");
        }

        line.open(format);
        System.out.println(line.getBufferSize());
        line.close();

        try {
            AudioSystem.getSourceDataLine(new AudioFormat(AudioFormat.Encoding.ULAW, 8000f, 8, 1, 1, 8000f, false));
        } catch (IllegalArgumentException e) {
            System.out.println("format refused");
        }
    }
}
