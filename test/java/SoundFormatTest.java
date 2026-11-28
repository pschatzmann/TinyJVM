import javax.sound.sampled.AudioFormat;

// AudioFormat: the fields and the text form, as in the JDK.
public class SoundFormatTest {
    public static void main(String[] args) {
        AudioFormat cd = new AudioFormat(44100f, 16, 2, true, false);
        System.out.println(cd);
        System.out.println(cd.getEncoding() + " " + cd.getFrameSize() + " " + cd.getFrameRate());
        System.out.println(cd.getSampleRate() + " " + cd.getSampleSizeInBits() + " " + cd.getChannels());

        AudioFormat voice = new AudioFormat(8000f, 8, 1, false, true);
        System.out.println(voice);
        System.out.println(voice.getEncoding() + " " + voice.isBigEndian() + " " + voice.getFrameSize());

        AudioFormat wide = new AudioFormat(AudioFormat.Encoding.PCM_SIGNED, 16000f, 24, 3, 9, 16000f, true);
        System.out.println(wide);
        System.out.println(cd.equals(new AudioFormat(44100f, 16, 2, true, false)) + " " + cd.equals(voice));
        System.out.println(AudioFormat.Encoding.ULAW + " " + AudioFormat.Encoding.PCM_SIGNED.equals(cd.getEncoding()));
    }
}
