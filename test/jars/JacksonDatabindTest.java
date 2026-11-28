import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

// Jackson databind: beans with annotations, enums, nested collections, generic types (TypeReference), tree
// model, and an error on malformed input.
public class JacksonDatabindTest {
    public enum Color { RED, GREEN }

    public static class Item {
        @JsonProperty("item_name")
        public String name;
        public int quantity;
        public double price;
        public boolean available;
        public Color color;
        @JsonIgnore
        public String secret = "hidden";
        public Item() {}
        public Item(String name, int quantity, double price, boolean available, Color color) {
            this.name = name;
            this.quantity = quantity;
            this.price = price;
            this.available = available;
            this.color = color;
        }
    }

    public static class Order {
        public long id;
        public List<Item> items = new ArrayList<Item>();
        public Map<String, Integer> counts = new LinkedHashMap<String, Integer>();
    }

    public static void main(String[] args) throws Exception {
        ObjectMapper mapper = new ObjectMapper();

        Order order = new Order();
        order.id = 42L;
        order.items.add(new Item("pen", 3, 1.5, true, Color.RED));
        order.items.add(new Item("book", 1, 12.25, false, Color.GREEN));
        order.counts.put("pen", 3);
        order.counts.put("book", 1);
        String json = mapper.writeValueAsString(order);
        System.out.println(json);

        Order back = mapper.readValue(json, Order.class);
        System.out.println("id " + back.id + " items " + back.items.size() + " first " + back.items.get(0).name
                + " color " + back.items.get(1).color + " counts " + back.counts);

        List<Item> items = mapper.readValue("[{\"item_name\":\"cup\",\"quantity\":2,\"price\":0.5,\"color\":\"GREEN\"}]",
                new TypeReference<List<Item>>() {});
        System.out.println("typed list: " + items.get(0).name + " " + items.get(0).quantity + " " + items.get(0).color);

        JsonNode tree = mapper.readTree("{\"a\":{\"b\":[10,20,{\"c\":\"deep\"}]}}");
        System.out.println("tree: " + tree.get("a").get("b").get(2).get("c").asText() + " size "
                + tree.get("a").get("b").size());

        System.out.println("pretty:");
        System.out.println(mapper.writerWithDefaultPrettyPrinter().writeValueAsString(new Item("x", 1, 2.0, true, null)));

        try {
            mapper.readValue("{\"id\": oops}", Order.class);
            System.out.println("no error");
        } catch (com.fasterxml.jackson.core.JsonProcessingException e) {
            System.out.println("error: " + e.getClass().getSimpleName());
        }
    }
}
