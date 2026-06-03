import com.oocourse.spec3.main.VideoInterface;
import java.util.HashMap;
import java.util.Map;

public class Video implements VideoInterface {
    private int id;
    private int uploaderId;
    private String type;
    private int playCount;
    private int likes;
    private int forwardCount;
    private int coins;
    private Map<Integer, String> comments;

    public Video(int id, int uploaderId, String type) {
        this.id = id;
        this.uploaderId = uploaderId;
        this.type = type;
        this.playCount = 0;
        this.likes = 0;
        this.forwardCount = 0;
        this.coins = 0;
        this.comments = new HashMap<>();
    }

    public int getId() {
        return id;
    }

    public int getUploaderId() {
        return uploaderId;
    }

    public String getType() {
        return type;
    }

    public int getPlayCount() {
        return playCount;
    }

    public int getLikes() {
        return likes;
    }

    public int getForwardCount() {
        return forwardCount;
    }

    public int getCoins() {
        return coins;
    }

    public int getHeat() {
        return playCount * 2 + likes * 3 + forwardCount * 4 + coins * 5;
    }

    public boolean containsComment(int id) {
        return comments.containsKey(id);
    }

    public void addComment(int id, String comment) {
        this.comments.put(id, comment);
    }

    public Map<Integer, String> getComments() {
        return this.comments;
    }

    public boolean equals(Object obj) {
        if (obj == null || !(obj instanceof VideoInterface)) {
            return false;
        }
        return (((VideoInterface) obj).getId() == id);
    }

    public void beWatched() {
        playCount++;
    }

    public void addLike() {
        this.likes++;
    }

    public void unLike() {
        this.likes--;
    }

    public void addCoin(int coins) {
        this.coins += coins;
    }

    public void addForwardCount() {
        this.forwardCount++;
    }

    public int[] getCommentIds() {
        int[] ids = new int[comments.size()];
        int i = 0;
        for (Map.Entry<Integer, String> entry : comments.entrySet()) {
            ids[i++] = entry.getKey();
        }
        return ids;
    }

    public String[] getCommentContents() {
        String[] contents = new String[comments.size()];
        int i = 0;
        for (Map.Entry<Integer, String> entry : comments.entrySet()) {
            contents[i++] = entry.getValue();
        }
        return contents;
    }
}
