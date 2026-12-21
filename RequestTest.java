package dev.parkview.viewer;
public class RequestTest {
    public static void main(String[] args) {
        String id="Ab1234567_-";
        for(String link:new String[]{"https://youtu.be/"+id+"?si=private","youtube.com/watch?v="+id,
            "Shared video https://www.youtube.com/shorts/"+id,"https://music.youtube.com/watch?list=X&v="+id})
            assert ("https://m.youtube.com/watch?v="+id).equals(Request.target(link)):link;
        for(String bad:new String[]{"","https://youtube.com.example.org/watch?v="+id,
            "javascript:alert(1)","https://evil@youtube.com/watch?v="+id,"https://youtu.be/123","file:///tmp/x"})
            assert Request.target(bad)==null:bad;
        assert Request.target("rock & roll").endsWith("rock+%26+roll");
        System.out.println("Request tests passed");
    }
}
