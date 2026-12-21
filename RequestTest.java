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
        assert Request.passengerVideo("rock & roll")==null;
        assert Request.passengerVideo("https://evil.example/watch?v="+id)==null;
        assert Request.passengerVideo(null)==null;
        assert ("https://m.youtube.com/watch?v="+id).equals(
            Request.passengerVideo("https://youtu.be/"+id+"?si=private&t=20"));
        System.out.println("Request tests passed");
    }
}
