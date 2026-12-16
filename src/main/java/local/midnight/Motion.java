package local.midnight;

public interface Motion {
    int midnight$action();
    float midnight$elapsed(float partial);
    void midnight$cue(int action);
    float midnight$yaw(float dt);
    void midnight$fit(float dt);
    int BITE=1, ROAR=2, SCALES=3, ROLL=4, BEAM=5;
}


