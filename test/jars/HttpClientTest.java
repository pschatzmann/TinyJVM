import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.ServerSocket;
import java.net.Socket;
import org.apache.http.HttpEntity;
import org.apache.http.HttpResponse;
import org.apache.http.client.methods.HttpGet;
import org.apache.http.client.methods.HttpPost;
import org.apache.http.entity.StringEntity;
import org.apache.http.impl.client.CloseableHttpClient;
import org.apache.http.impl.client.HttpClients;
import org.apache.http.util.EntityUtils;

// httpclient 4.5.14 (with httpcore 4.4.16 and commons-logging) against a local server on a ServerSocket.
public class HttpClientTest {
    // Serves two requests: a GET (fixed body) and a POST (echoes its body).
    static void serve(ServerSocket server) throws IOException {
        for (int i = 0; i < 2; i++) {
            Socket s = server.accept();
            BufferedReader in = new BufferedReader(new InputStreamReader(s.getInputStream(), "US-ASCII"));
            String requestLine = in.readLine();
            int contentLength = 0;
            String line;
            while ((line = in.readLine()) != null && !line.isEmpty()) {
                if (line.toLowerCase().startsWith("content-length:")) {
                    contentLength = Integer.parseInt(line.substring(15).trim());
                }
            }
            String body;
            if (requestLine.startsWith("POST")) {
                char[] buf = new char[contentLength];
                int n = 0;
                while (n < contentLength) {
                    int r = in.read(buf, n, contentLength - n);
                    if (r < 0) break;
                    n += r;
                }
                body = "echo:" + new String(buf, 0, n);
            } else {
                body = "hello from " + requestLine.split(" ")[1];
            }
            OutputStream out = s.getOutputStream();
            String response = "HTTP/1.1 200 OK\r\nContent-Type: text/plain\r\nX-Served-By: tjvm\r\n"
                    + "Content-Length: " + body.length() + "\r\nConnection: close\r\n\r\n" + body;
            out.write(response.getBytes("US-ASCII"));
            out.flush();
            s.close();
        }
    }

    public static void main(String[] args) throws Exception {
        final ServerSocket server = new ServerSocket(0, 5, java.net.InetAddress.getByName("127.0.0.1"));
        final int port = server.getLocalPort();
        Thread serverThread = new Thread(new Runnable() {
            public void run() {
                try {
                    serve(server);
                } catch (IOException e) {
                    System.out.println("server error " + e);
                }
            }
        });
        serverThread.start();

        CloseableHttpClient client = HttpClients.createDefault();
        try {
            HttpResponse get = client.execute(new HttpGet("http://127.0.0.1:" + port + "/hello?x=1"));
            System.out.println("GET " + get.getStatusLine().getStatusCode() + " " + get.getStatusLine().getReasonPhrase());
            System.out.println("header " + get.getFirstHeader("X-Served-By").getValue());
            System.out.println("body " + EntityUtils.toString(get.getEntity()));

            HttpPost post = new HttpPost("http://127.0.0.1:" + port + "/submit");
            post.setEntity(new StringEntity("name=tiny&lang=java", "UTF-8"));
            HttpResponse resp = client.execute(post);
            HttpEntity entity = resp.getEntity();
            System.out.println("POST " + resp.getStatusLine().getStatusCode() + " " + entity.getContentLength());
            System.out.println("body " + EntityUtils.toString(entity));
        } finally {
            client.close();
        }
        serverThread.join();
        server.close();
        System.out.println("done");
    }
}
