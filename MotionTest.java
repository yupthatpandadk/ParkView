package dev.parkview.viewer;
public class MotionTest {
    public static void main(String[] args) {
        Motion m = new Motion();
        assert !m.stationary(0);
        for (int i=0; i<=5000; i+=1000) {
            m.sample(i,0,10);
            assert m.stationary(i) == (i==5000);
        }
        assert !m.stationary(8001);
        m.sample(9000,0,10);
        assert !m.stationary(9000);
        for(int i=10000;i<=15000;i+=1000) m.sample(i,0,10);
        assert m.stationary(15000);
        m.sample(16000,0.5f,10);
        assert !m.stationary(16000);
        m.sample(17000,0,26);
        m.sample(18000,-1,10);
        m.sample(19000,0,10);
        assert !m.stationary(19000);
        System.out.println("Motion tests passed");
    }
}
