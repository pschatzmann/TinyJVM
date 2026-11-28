import com.fasterxml.jackson.core.JsonFactory;
import com.fasterxml.jackson.core.JsonGenerator;
import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.core.JsonToken;
import java.io.StringWriter;

// jackson-core: the streaming API, which generates and parses JSON token by token.
public class JacksonTest {
    public static void main(String[] args) throws Exception {
        JsonFactory factory = new JsonFactory();
        StringWriter out = new StringWriter();
        JsonGenerator gen = factory.createGenerator(out);
        gen.writeStartObject();
        gen.writeStringField("name", "TinyJVM");
        gen.writeNumberField("version", 1);
        gen.writeBooleanField("ok", true);
        gen.writeArrayFieldStart("tags");
        gen.writeString("a");
        gen.writeString("b\"q");
        gen.writeEndArray();
        gen.writeEndObject();
        gen.close();
        System.out.println(out.toString());

        JsonParser parser = factory.createParser("{\"x\":[1,2.5,\"s\",null,true]}");
        JsonToken token;
        StringBuilder tokens = new StringBuilder();
        while ((token = parser.nextToken()) != null) {
            tokens.append(token.name()).append(' ');
        }
        parser.close();
        System.out.println(tokens.toString().trim());
    }
}
