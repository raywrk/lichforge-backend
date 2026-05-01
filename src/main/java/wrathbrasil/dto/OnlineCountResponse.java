package wrathbrasil.dto;

public class OnlineCountResponse {

    private long online;

    public OnlineCountResponse(long online) {
        this.online = online;
    }

    public long getOnline() {
        return online;
    }

    public void setOnline(long online) {
        this.online = online;
    }
}