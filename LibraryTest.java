package dev.parkview.viewer;
public class LibraryTest {
    public static void main(String[] args) {
        Library list = new Library();
        list.add("https://bad","link");
        list.add(null,"missing");
        assert list.items.isEmpty();
        list.add("Ab1234567_-","Music 🎵");
        list.add("Ab1234567_-","Music 🎵");
        Library copy = new Library();
        copy.restore(list.encode()+"12345678901:!!!\ninvalid");
        assert copy.items.equals(list.items) && copy.items.size()==1;
        for(int i=0;i<51;i++) list.add("video"+(100000+i),null);
        assert list.items.size()==50 && !list.items.containsKey("video100000");
        assert list.items.keySet().iterator().next().equals("video100001");
        System.out.println("Library tests passed");
    }
}
