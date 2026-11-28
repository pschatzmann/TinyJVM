import com.google.gson.*;
import com.google.gson.annotations.SerializedName;
import com.google.gson.reflect.TypeToken;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonWriter;
import java.io.StringReader;
import java.io.StringWriter;
import java.lang.reflect.Type;
import java.util.*;

// Gson beyond POJOs: generic collections through TypeToken, maps, enums, @SerializedName, nulls, pretty printing,
// the tree model, a custom TypeAdapter, and the streaming reader and writer.
public class GsonFullTest {
    enum Size { SMALL, LARGE }

    static class Shop {
        @SerializedName("shop_name") String name;
        Size size;
        List<Item> items = new ArrayList<Item>();
        Map<String, Double> prices = new TreeMap<String, Double>();
        String note;
    }

    static class Item {
        int id;
        boolean taxed;
        long[] codes;
        Item() {}
        Item(int id, boolean taxed, long... codes) {
            this.id = id;
            this.taxed = taxed;
            this.codes = codes;
        }
    }

    static class Money {
        final long cents;
        Money(long cents) { this.cents = cents; }
    }

    public static void main(String[] args) throws Exception {
        Shop shop = new Shop();
        shop.name = "corner";
        shop.size = Size.LARGE;
        shop.items.add(new Item(1, true, 10L, 20L));
        shop.items.add(new Item(2, false));
        shop.prices.put("tea", 2.5);
        shop.prices.put("cake", 4.0);
        Gson gson = new Gson();
        String json = gson.toJson(shop);
        System.out.println(json);
        Shop back = gson.fromJson(json, Shop.class);
        System.out.println(back.name + " " + back.size + " " + back.items.size() + " " + back.items.get(0).codes[1]
                + " " + back.prices);

        Type listType = new TypeToken<List<Map<String, Integer>>>() {}.getType();
        List<Map<String, Integer>> parsed = gson.fromJson("[{\"a\":1},{\"b\":2,\"c\":3}]", listType);
        System.out.println("typed " + parsed + " " + parsed.get(1).get("c"));

        System.out.println(gson.toJson(null) + " " + gson.toJson(Arrays.asList(1, null, 3)));
        Gson nulls = new GsonBuilder().serializeNulls().create();
        System.out.println(nulls.toJson(new Item(5, false)));

        System.out.println(new GsonBuilder().setPrettyPrinting().create().toJson(new Item(7, true, 1L)));

        JsonObject tree = JsonParser.parseString("{\"x\":[1,2.5,\"s\",true,null],\"y\":{\"z\":-4}}").getAsJsonObject();
        System.out.println(tree.get("x").getAsJsonArray().size() + " " + tree.getAsJsonObject("y").get("z").getAsInt()
                + " " + tree.get("x").getAsJsonArray().get(1).getAsDouble());

        Gson custom = new GsonBuilder().registerTypeAdapter(Money.class, new TypeAdapter<Money>() {
            public void write(com.google.gson.stream.JsonWriter out, Money m) throws java.io.IOException {
                out.value(m.cents / 100 + "." + String.format("%02d", m.cents % 100));
            }
            public Money read(JsonReader in) throws java.io.IOException {
                String s = in.nextString();
                return new Money(Math.round(Double.parseDouble(s) * 100));
            }
        }).create();
        System.out.println(custom.toJson(new Money(1205)) + " " + custom.fromJson("\"3.07\"", Money.class).cents);

        StringWriter sw = new StringWriter();
        JsonWriter w = new JsonWriter(sw);
        w.beginObject().name("k").value(3L).name("list").beginArray().value("a").value(false).endArray().endObject();
        w.close();
        System.out.println(sw);
        JsonReader r = new JsonReader(new StringReader("{\"n\": 12, \"s\": \"txt\"}"));
        r.beginObject();
        while (r.hasNext()) {
            String name = r.nextName();
            System.out.println(name + " " + (r.peek() == com.google.gson.stream.JsonToken.NUMBER ? r.nextInt() : r.nextString()));
        }
        r.endObject();

        try {
            gson.fromJson("{bad", Shop.class);
        } catch (JsonSyntaxException e) {
            System.out.println("syntax error");
        }
    }
}
