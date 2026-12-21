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
        for(float invalid : new float[]{0.2f,1f,-1f,Float.NaN,Float.POSITIVE_INFINITY}) {
            m.reset();
            for(int i=0;i<=5000;i+=1000) m.sample(i,0,15);
            assert m.stationary(7000) && !m.stationary(7001);
            m.sample(6000,invalid,10);
            assert !m.stationary(6000);
        }
        for(float bad : new float[]{0,16,Float.NaN}) {
            m.reset();
            for(int i=0;i<=5000;i+=1000) m.sample(i,0,10);
            m.sample(6000,0,bad);
            assert !m.stationary(6000);
        }
        m.reset();
        for(int i=0;i<=5000;i+=1000) m.sample(i,0,10);
        m.sample(4999,0,10);
        assert !m.stationary(5000);
        m.reset();
        m.sample(0,5,10);
        assert m.moving(0) && !m.moving(2001);
        for(int i=3000;i<=7000;i+=1000) m.sample(i,0,10);
        assert m.checking(7000);
        m.sample(8000,0,10);
        assert m.stationary(8000);
        m.sample(9000,1,10);
        assert m.moving(9000);
        m.sample(10000,0,10);
        assert m.checking(10000) && !m.stationary(10000);
        System.out.println("Motion tests passed");
    }
}
