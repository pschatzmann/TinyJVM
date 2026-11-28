import java.nio.ByteBuffer;
import org.jcodec.codecs.h264.H264Decoder;
import org.jcodec.codecs.h264.H264Encoder;
import org.jcodec.common.model.ColorSpace;
import org.jcodec.common.model.Picture;

// jcodec 0.2.5 (H.264 encoder and decoder, pictures) on in-memory data.
public class JcodecTest {
    static int checksum(byte[] data) {
        int h = 17;
        for (byte b : data) h = h * 31 + b;
        return h;
    }

    static Picture pattern(int w, int h, int seed) {
        Picture pic = Picture.create(w, h, ColorSpace.YUV420J);
        for (int plane = 0; plane < 3; plane++) {
            byte[] data = pic.getPlaneData(plane);
            int pw = pic.getPlaneWidth(plane);
            int ph = pic.getPlaneHeight(plane);
            for (int y = 0; y < ph; y++) {
                for (int x = 0; x < pw; x++) {
                    data[y * pw + x] = (byte) ((x * 3 + y * 5 + plane * 40 + seed * 7) & 0xFF);
                }
            }
        }
        return pic;
    }

    static int planeSum(Picture pic) {
        int sum = 0;
        for (int plane = 0; plane < 3; plane++) {
            byte[] data = pic.getPlaneData(plane);
            for (int i = 0; i < pic.getPlaneWidth(plane) * pic.getPlaneHeight(plane); i++) {
                sum += data[i] & 0xFF;
            }
        }
        return sum;
    }

    public static void main(String[] args) {
        int w = 64, h = 48;
        Picture pic = pattern(w, h, 0);
        System.out.println("picture " + pic.getWidth() + "x" + pic.getHeight() + " " + pic.getColor()
                + " planes " + pic.getPlaneWidth(0) + "x" + pic.getPlaneHeight(0) + " sum " + planeSum(pic));

        H264Encoder enc = H264Encoder.createH264Encoder();
        ByteBuffer idr = enc.encodeIDRFrame(pic, ByteBuffer.allocate(enc.estimateBufferSize(pic)));
        byte[] idrBytes = new byte[idr.remaining()];
        idr.duplicate().get(idrBytes);
        System.out.println("idr bytes " + idrBytes.length + " checksum " + checksum(idrBytes));

        Picture next = pattern(w, h, 1);
        ByteBuffer p = enc.encodePFrame(next, ByteBuffer.allocate(enc.estimateBufferSize(next)));
        byte[] pBytes = new byte[p.remaining()];
        p.duplicate().get(pBytes);
        System.out.println("p bytes " + pBytes.length + " checksum " + checksum(pBytes));

        Picture copy = Picture.copyPicture(pic);
        System.out.println("copy equals " + copy.equals(pic) + " compatible " + copy.compatible(next));
        copy.fill(128);
        System.out.println("filled sum " + planeSum(copy));
    }
}
