import java.util.ArrayList;
import java.util.List;

public class TimeLapse {
    private List<Long> laps = new ArrayList<>();

    public void addLap(long time) {
        laps.add(time);
    }

    public List<Long> getLaps() {
        return laps;
    }
}
