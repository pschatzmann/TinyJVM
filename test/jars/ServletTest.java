import java.io.*;
import java.util.*;
import javax.servlet.*;
import javax.servlet.http.*;

// javax.servlet-api 4.0.1: a servlet run with mock requests and responses. The interfaces are implemented by
// stubs (generated from the API signatures): the methods the test uses are overridden in the mocks.
public class ServletTest {
    static abstract class StubServletRequest implements ServletRequest {
    public java.lang.Object getAttribute(java.lang.String p0) { return null; }
    public java.util.Enumeration<java.lang.String> getAttributeNames() { return null; }
    public java.lang.String getCharacterEncoding() { return null; }
    public void setCharacterEncoding(java.lang.String p0) throws java.io.UnsupportedEncodingException {  }
    public int getContentLength() { return 0; }
    public long getContentLengthLong() { return 0L; }
    public java.lang.String getContentType() { return null; }
    public javax.servlet.ServletInputStream getInputStream() throws java.io.IOException { return null; }
    public java.lang.String getParameter(java.lang.String p0) { return null; }
    public java.util.Enumeration<java.lang.String> getParameterNames() { return null; }
    public java.lang.String[] getParameterValues(java.lang.String p0) { return null; }
    public java.util.Map<java.lang.String, java.lang.String[]> getParameterMap() { return null; }
    public java.lang.String getProtocol() { return null; }
    public java.lang.String getScheme() { return null; }
    public java.lang.String getServerName() { return null; }
    public int getServerPort() { return 0; }
    public java.io.BufferedReader getReader() throws java.io.IOException { return null; }
    public java.lang.String getRemoteAddr() { return null; }
    public java.lang.String getRemoteHost() { return null; }
    public void setAttribute(java.lang.String p0, java.lang.Object p1) {  }
    public void removeAttribute(java.lang.String p0) {  }
    public java.util.Locale getLocale() { return null; }
    public java.util.Enumeration<java.util.Locale> getLocales() { return null; }
    public boolean isSecure() { return false; }
    public javax.servlet.RequestDispatcher getRequestDispatcher(java.lang.String p0) { return null; }
    public java.lang.String getRealPath(java.lang.String p0) { return null; }
    public int getRemotePort() { return 0; }
    public java.lang.String getLocalName() { return null; }
    public java.lang.String getLocalAddr() { return null; }
    public int getLocalPort() { return 0; }
    public javax.servlet.ServletContext getServletContext() { return null; }
    public javax.servlet.AsyncContext startAsync() throws java.lang.IllegalStateException { return null; }
    public javax.servlet.AsyncContext startAsync(javax.servlet.ServletRequest p0, javax.servlet.ServletResponse p1) throws java.lang.IllegalStateException { return null; }
    public boolean isAsyncStarted() { return false; }
    public boolean isAsyncSupported() { return false; }
    public javax.servlet.AsyncContext getAsyncContext() { return null; }
    public javax.servlet.DispatcherType getDispatcherType() { return null; }
    }

    static abstract class StubHttpServletRequest extends StubServletRequest implements HttpServletRequest {
    public java.lang.String getAuthType() { return null; }
    public javax.servlet.http.Cookie[] getCookies() { return null; }
    public long getDateHeader(java.lang.String p0) { return 0L; }
    public java.lang.String getHeader(java.lang.String p0) { return null; }
    public java.util.Enumeration<java.lang.String> getHeaders(java.lang.String p0) { return null; }
    public java.util.Enumeration<java.lang.String> getHeaderNames() { return null; }
    public int getIntHeader(java.lang.String p0) { return 0; }
    public javax.servlet.http.HttpServletMapping getHttpServletMapping() { return null; }
    public java.lang.String getMethod() { return null; }
    public java.lang.String getPathInfo() { return null; }
    public java.lang.String getPathTranslated() { return null; }
    public javax.servlet.http.PushBuilder newPushBuilder() { return null; }
    public java.lang.String getContextPath() { return null; }
    public java.lang.String getQueryString() { return null; }
    public java.lang.String getRemoteUser() { return null; }
    public boolean isUserInRole(java.lang.String p0) { return false; }
    public java.security.Principal getUserPrincipal() { return null; }
    public java.lang.String getRequestedSessionId() { return null; }
    public java.lang.String getRequestURI() { return null; }
    public java.lang.StringBuffer getRequestURL() { return null; }
    public java.lang.String getServletPath() { return null; }
    public javax.servlet.http.HttpSession getSession(boolean p0) { return null; }
    public javax.servlet.http.HttpSession getSession() { return null; }
    public java.lang.String changeSessionId() { return null; }
    public boolean isRequestedSessionIdValid() { return false; }
    public boolean isRequestedSessionIdFromCookie() { return false; }
    public boolean isRequestedSessionIdFromURL() { return false; }
    public boolean isRequestedSessionIdFromUrl() { return false; }
    public boolean authenticate(javax.servlet.http.HttpServletResponse p0) throws java.io.IOException, javax.servlet.ServletException { return false; }
    public void login(java.lang.String p0, java.lang.String p1) throws javax.servlet.ServletException {  }
    public void logout() throws javax.servlet.ServletException {  }
    public java.util.Collection<javax.servlet.http.Part> getParts() throws java.io.IOException, javax.servlet.ServletException { return null; }
    public javax.servlet.http.Part getPart(java.lang.String p0) throws java.io.IOException, javax.servlet.ServletException { return null; }
    public <T extends javax.servlet.http.HttpUpgradeHandler> T upgrade(java.lang.Class<T> p0) throws java.io.IOException, javax.servlet.ServletException { return null; }
    public java.util.Map<java.lang.String, java.lang.String> getTrailerFields() { return null; }
    public boolean isTrailerFieldsReady() { return false; }
    }

    static abstract class StubServletResponse implements ServletResponse {
    public java.lang.String getCharacterEncoding() { return null; }
    public java.lang.String getContentType() { return null; }
    public javax.servlet.ServletOutputStream getOutputStream() throws java.io.IOException { return null; }
    public java.io.PrintWriter getWriter() throws java.io.IOException { return null; }
    public void setCharacterEncoding(java.lang.String p0) {  }
    public void setContentLength(int p0) {  }
    public void setContentLengthLong(long p0) {  }
    public void setContentType(java.lang.String p0) {  }
    public void setBufferSize(int p0) {  }
    public int getBufferSize() { return 0; }
    public void flushBuffer() throws java.io.IOException {  }
    public void resetBuffer() {  }
    public boolean isCommitted() { return false; }
    public void reset() {  }
    public void setLocale(java.util.Locale p0) {  }
    public java.util.Locale getLocale() { return null; }
    }

    static abstract class StubHttpServletResponse extends StubServletResponse implements HttpServletResponse {
    public void addCookie(javax.servlet.http.Cookie p0) {  }
    public boolean containsHeader(java.lang.String p0) { return false; }
    public java.lang.String encodeURL(java.lang.String p0) { return null; }
    public java.lang.String encodeRedirectURL(java.lang.String p0) { return null; }
    public java.lang.String encodeUrl(java.lang.String p0) { return null; }
    public java.lang.String encodeRedirectUrl(java.lang.String p0) { return null; }
    public void sendError(int p0, java.lang.String p1) throws java.io.IOException {  }
    public void sendError(int p0) throws java.io.IOException {  }
    public void sendRedirect(java.lang.String p0) throws java.io.IOException {  }
    public void setDateHeader(java.lang.String p0, long p1) {  }
    public void addDateHeader(java.lang.String p0, long p1) {  }
    public void setHeader(java.lang.String p0, java.lang.String p1) {  }
    public void addHeader(java.lang.String p0, java.lang.String p1) {  }
    public void setIntHeader(java.lang.String p0, int p1) {  }
    public void addIntHeader(java.lang.String p0, int p1) {  }
    public void setStatus(int p0) {  }
    public void setStatus(int p0, java.lang.String p1) {  }
    public int getStatus() { return 0; }
    public java.lang.String getHeader(java.lang.String p0) { return null; }
    public java.util.Collection<java.lang.String> getHeaders(java.lang.String p0) { return null; }
    public java.util.Collection<java.lang.String> getHeaderNames() { return null; }
    public void setTrailerFields(java.util.function.Supplier<java.util.Map<java.lang.String, java.lang.String>> p0) {  }
    public java.util.function.Supplier<java.util.Map<java.lang.String, java.lang.String>> getTrailerFields() { return null; }
    }

    static abstract class StubServletConfig implements ServletConfig {
    public java.lang.String getServletName() { return null; }
    public javax.servlet.ServletContext getServletContext() { return null; }
    public java.lang.String getInitParameter(java.lang.String p0) { return null; }
    public java.util.Enumeration<java.lang.String> getInitParameterNames() { return null; }
    }

    static class BodyStream extends ServletInputStream {
        private final ByteArrayInputStream in;

        BodyStream(byte[] data) {
            in = new ByteArrayInputStream(data);
        }

        public int read() throws IOException {
            return in.read();
        }

        public boolean isFinished() {
            return in.available() == 0;
        }

        public boolean isReady() {
            return true;
        }

        public void setReadListener(ReadListener listener) {
        }
    }

    static class MockRequest extends StubHttpServletRequest {
        final String method;
        final String uri;
        final String query;
        final String body;
        final Map<String, String> headers = new LinkedHashMap<String, String>();
        final Map<String, String> params = new LinkedHashMap<String, String>();
        final Map<String, Object> attributes = new HashMap<String, Object>();

        MockRequest(String method, String uri, String query, String body) {
            this.method = method;
            this.uri = uri;
            this.query = query;
            this.body = body;
            if (query != null) {
                for (String pair : query.split("&")) {
                    String[] kv = pair.split("=", 2);
                    params.put(kv[0], kv.length > 1 ? kv[1] : "");
                }
            }
            if (body != null && method.equals("POST")) {
                for (String pair : body.split("&")) {
                    String[] kv = pair.split("=", 2);
                    params.put(kv[0], kv.length > 1 ? kv[1] : "");
                }
            }
        }

        public String getMethod() { return method; }
        public String getRequestURI() { return uri; }
        public StringBuffer getRequestURL() { return new StringBuffer("http://localhost:8080" + uri); }
        public String getQueryString() { return query; }
        public String getServletPath() { return uri; }
        public String getContextPath() { return ""; }
        public String getPathInfo() { return null; }
        public String getProtocol() { return "HTTP/1.1"; }
        public String getScheme() { return "http"; }
        public String getServerName() { return "localhost"; }
        public int getServerPort() { return 8080; }
        public String getCharacterEncoding() { return "UTF-8"; }
        public String getContentType() { return body == null ? null : "application/x-www-form-urlencoded"; }
        public int getContentLength() { return body == null ? -1 : body.length(); }
        public long getContentLengthLong() { return body == null ? -1L : body.length(); }
        public String getHeader(String name) { return headers.get(name.toLowerCase()); }
        public Enumeration<String> getHeaderNames() { return Collections.enumeration(headers.keySet()); }
        public String getParameter(String name) { return params.get(name); }
        public Map<String, String[]> getParameterMap() {
            Map<String, String[]> m = new LinkedHashMap<String, String[]>();
            for (Map.Entry<String, String> e : params.entrySet()) m.put(e.getKey(), new String[] {e.getValue()});
            return m;
        }
        public DispatcherType getDispatcherType() { return DispatcherType.REQUEST; }
        public Enumeration<String> getParameterNames() { return Collections.enumeration(params.keySet()); }
        public String[] getParameterValues(String name) {
            return params.containsKey(name) ? new String[] {params.get(name)} : null;
        }
        public Object getAttribute(String name) { return attributes.get(name); }
        public void setAttribute(String name, Object value) { attributes.put(name, value); }
        public void removeAttribute(String name) { attributes.remove(name); }
        public Enumeration<String> getAttributeNames() { return Collections.enumeration(attributes.keySet()); }
        public BufferedReader getReader() {
            return new BufferedReader(new StringReader(body == null ? "" : body));
        }
        public ServletInputStream getInputStream() {
            return new BodyStream(body == null ? new byte[0] : body.getBytes());
        }
        public Locale getLocale() { return Locale.US; }
        public boolean isSecure() { return false; }
    }

    static class MockResponse extends StubHttpServletResponse {
        int status = 200;
        String message;
        String contentType;
        final Map<String, String> headers = new LinkedHashMap<String, String>();
        final StringWriter buffer = new StringWriter();
        final PrintWriter writer = new PrintWriter(buffer);
        boolean committed;

        public void setStatus(int sc) { status = sc; }
        public int getStatus() { return status; }
        public void sendError(int sc, String msg) throws IOException {
            status = sc;
            message = msg;
            committed = true;
        }
        public void sendError(int sc) throws IOException {
            sendError(sc, null);
        }
        public void setHeader(String name, String value) { headers.put(name, value); }
        public void addHeader(String name, String value) { headers.put(name, value); }
        public String getHeader(String name) { return headers.get(name); }
        public boolean containsHeader(String name) { return headers.containsKey(name); }
        public void setContentType(String type) { contentType = type; headers.put("Content-Type", type); }
        public String getContentType() { return contentType; }
        public void setCharacterEncoding(String charset) { }
        public Locale getLocale() { return Locale.US; }
        public String getCharacterEncoding() { return "UTF-8"; }
        public void setContentLength(int len) { headers.put("Content-Length", String.valueOf(len)); }
        public PrintWriter getWriter() { return writer; }
        public void flushBuffer() { writer.flush(); }
        public boolean isCommitted() { return committed; }
        public void reset() { buffer.getBuffer().setLength(0); headers.clear(); status = 200; }
        public String body() {
            writer.flush();
            return buffer.toString();
        }
    }

    static class MockConfig extends StubServletConfig {
        public String getServletName() { return "hello"; }
        public String getInitParameter(String name) { return "greeting".equals(name) ? "Hello" : null; }
        public Enumeration<String> getInitParameterNames() {
            return Collections.enumeration(Arrays.asList("greeting"));
        }
    }

    // A servlet that greets by the "name" parameter and echoes posted form data.
    static class HelloServlet extends HttpServlet {
        private String greeting;

        public void init(ServletConfig config) throws ServletException {
            super.init(config);
            greeting = config.getInitParameter("greeting");
        }

        protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
            String name = req.getParameter("name");
            resp.setStatus(200);
            resp.setContentType("text/plain");
            resp.setHeader("X-Servlet", getServletName());
            resp.getWriter().print(greeting + ", " + (name == null ? "world" : name) + "!");
        }

        protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
            resp.setStatus(201);
            resp.setContentType("text/plain");
            StringBuilder sb = new StringBuilder("posted:");
            Enumeration<String> names = req.getParameterNames();
            while (names.hasMoreElements()) {
                String n = names.nextElement();
                sb.append(' ').append(n).append('=').append(req.getParameter(n));
            }
            resp.getWriter().print(sb.toString());
        }
    }

    static void run(HelloServlet servlet, MockRequest req) throws Exception {
        MockResponse resp = new MockResponse();
        servlet.service(req, resp);
        System.out.println(req.getMethod() + " " + req.getRequestURI() + " -> " + resp.getStatus()
                + (resp.message == null ? "" : " " + resp.message));
        for (Map.Entry<String, String> h : resp.headers.entrySet()) {
            System.out.println("  " + h.getKey() + ": " + h.getValue());
        }
        System.out.println("  body " + resp.body());
    }

    public static void main(String[] args) throws Exception {
        HelloServlet servlet = new HelloServlet();
        servlet.init(new MockConfig());
        System.out.println("servlet " + servlet.getServletName() + " " + servlet.getServletInfo());
        run(servlet, new MockRequest("GET", "/hello", null, null));
        run(servlet, new MockRequest("GET", "/hello", "name=TinyJVM", null));
        run(servlet, new MockRequest("POST", "/hello", null, "a=1&b=two"));
        run(servlet, new MockRequest("PUT", "/hello", null, null));
        servlet.destroy();
        System.out.println("destroyed");
    }
}
