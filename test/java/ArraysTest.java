public class ArraysTest {
    public static void main(String[] args) {
        int[] ints = new int[5];
        for (int i = 0; i < ints.length; i++) ints[i] = i * i;
        int total = 0;
        for (int v : ints) total += v;
        System.out.println(total);

        long[] longs = {1L, 2L, 1L << 50};
        longs[1] += longs[2];
        System.out.println(longs[1]);

        double[] ds = new double[3];
        ds[2] = 0.5;
        ds[0] = ds[2] * 4;
        System.out.println(ds[0] + ds[1] + ds[2] == 2.5 ? "dbl ok" : "dbl bad");

        float[] fs = {1.5f, 2.5f};
        System.out.println(fs[0] + fs[1]);

        byte[] bs = {1, -2, 127};
        bs[0] = (byte) (bs[2] + 1);
        System.out.println(bs[0] + " " + bs[1]);

        boolean[] flags = new boolean[4];
        flags[2] = true;
        System.out.println(flags[0] + " " + flags[2]);

        char[] chars = {'h', 'e', 'l', 'l', 'o'};
        chars[0] = 'J';
        System.out.println(new String(chars));

        short[] shorts = new short[2];
        shorts[1] = (short) 40000;
        System.out.println(shorts[1]);

        String[] names = new String[3];
        names[0] = "alpha";
        names[2] = "gamma";
        System.out.println(names[0] + names[1] + names[2]);

        int[][] grid = new int[3][4];
        grid[2][3] = 9;
        grid[1][0] = grid[2][3] + 1;
        System.out.println(grid.length + " " + grid[0].length + " " + grid[1][0]);

        int[][][] cube = new int[2][2][2];
        cube[1][1][1] = 7;
        System.out.println(cube[1][1][1] + cube[0][0][0]);

        int[] src = {1, 2, 3, 4, 5};
        int[] dst = new int[7];
        System.arraycopy(src, 1, dst, 2, 3);
        System.out.println(dst[2] + " " + dst[3] + " " + dst[4] + " " + dst[5]);

        try {
            System.out.println(ints[5]);
        } catch (ArrayIndexOutOfBoundsException e) {
            System.out.println("aioobe: " + e.getMessage());
        }
        try {
            int[] neg = new int[-1];
            System.out.println(neg.length);
        } catch (NegativeArraySizeException e) {
            System.out.println("negative size");
        }
        int[] nothing = null;
        try {
            System.out.println(nothing.length);
        } catch (NullPointerException e) {
            System.out.println("npe");
        }
    }
}
