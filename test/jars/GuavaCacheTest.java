import com.google.common.cache.CacheBuilder;
import com.google.common.cache.CacheLoader;
import com.google.common.cache.LoadingCache;

// The Guava cache (LocalCache) needs java.util.concurrent.locks.ReentrantLock, which the VM's class library
// does not provide yet: the test is WILL_FAIL until it does.
public class GuavaCacheTest {
    public static void main(String[] args) {
        LoadingCache<Integer, String> squares = CacheBuilder.newBuilder().maximumSize(10).build(
                new CacheLoader<Integer, String>() {
                    public String load(Integer key) {
                        return "sq" + (key * key);
                    }
                });
        System.out.println(squares.getUnchecked(7) + " " + squares.getUnchecked(7) + " " + squares.size());

    }
}
