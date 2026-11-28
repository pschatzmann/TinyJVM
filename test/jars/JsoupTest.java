import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;

public class JsoupTest {
    public static void main(String[] args) {
        Document doc = Jsoup.parse("<html><head><title>Demo</title></head><body><p class=\"lead\">Hi <b>there</b>!</p><a href=\"/x?y=1\">link</a></body></html>");
        System.out.println(doc.title());
        System.out.println(doc.select("p.lead").text());
        Element a = doc.selectFirst("a");
        System.out.println(a.attr("href") + " " + a.text());
        System.out.println(doc.body().children().size());
        System.out.println(Jsoup.clean("<script>x</script><b>ok</b>", org.jsoup.safety.Safelist.basic()));
    }
}
