import com.oocourse.spec3.main.UserInterface;
import com.oocourse.spec3.main.VideoInterface;
import java.util.Map;
import java.util.HashMap;
import java.util.Set;
import java.util.HashSet;
import java.util.ArrayList;
import java.util.List;
import java.util.LinkedList;

public class User implements UserInterface {
    private static final String[] TYPES = {
        "tech", "music", "sport",
        "game", "food", "travel", "comedy"
    };
    
    private int id;
    private String name;
    private int age;
    private int coins;

    private Map<Integer, UserInterface> following;
    private Map<Integer, UserInterface> followers;
    private List<Integer> receivedVideos;
    private Set<Integer> watchedVideos;
    private Set<Integer> likedVideos;
    private Set<Integer> medals;
    private Map<Integer, Integer> contributionMap;
    private int maxContribution = -1;
    private int bestContributorId = Integer.MAX_VALUE;
    private Map<String, Integer> typeCounts;
    private List<VideoInterface> uploadedVideos;

    public User(int id, String name, int age) {
        this.id = id;
        this.name = name;
        this.age = age;
        this.following = new HashMap<>();
        this.followers = new HashMap<>();
        this.receivedVideos = new LinkedList<>();
        this.coins = 0;
        this.watchedVideos = new HashSet<>();
        this.likedVideos = new HashSet<>();
        this.contributionMap = new HashMap<>();
        this.medals = new HashSet<>();
        
        this.typeCounts = new HashMap<>();
        for (String type : TYPES) {
            this.typeCounts.put(type, 0);
        }
        this.uploadedVideos = new ArrayList<>();
    }

    public int getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public int getAge() {
        return age;
    }

    public int getCoins() {
        return coins;
    }

    public boolean isFollowing(UserInterface user) {
        return following.containsKey(user.getId());
    }

    public boolean containsFollower(UserInterface user) {
        return followers.containsKey(user.getId());
    }

    public boolean hasReceivedVideo(VideoInterface video) {
        return receivedVideos.contains(video.getId());
    }

    public double[] queryAgeRatio() {
        double[] result = new double[4];
        if (followers.size() == 0) {
            return result;
        }
        int followersNum = followers.size();
        for (int userId : followers.keySet()) {
            UserInterface user = followers.get(userId);
            int age = user.getAge();
            if (age <= 16) {
                result[0] += 1;
            } else if (age <= 30) {
                result[1] += 1;
            } else if (age <= 45) {
                result[2] += 1;
            } else {
                result[3] += 1;
            }
        }
        for (int i = 0; i < 4; i++) {
            result[i] /= followersNum;
        }
        return result;
    }

    public List<Integer> queryReceivedUnwatchedVideos() {
        List<Integer> result = new ArrayList<>();
        for (Integer id : receivedVideos) {
            result.add(id);
            if (result.size() == 5) {
                break;
            }
        }
        return result;
    }

    public boolean equals(Object obj) {
        if (obj == null || !(obj instanceof UserInterface)) {
            return false;
        }
        return (((UserInterface) obj).getId() == id);
    }

    public void addFollowing(UserInterface user) {
        this.following.put(user.getId(), user);
    }

    public void removeFollowing(UserInterface user) {
        this.following.remove(user.getId());
    }

    public void addFollower(UserInterface user) {
        this.followers.put(user.getId(), user);
    }

    public void removeFollower(UserInterface user) {
        this.followers.remove(user.getId());
    }

    public void addReceivedVideo(int videoId) {
        this.receivedVideos.add(0, videoId);
    }

    public void removeReceivedVideo(int videoId) {
        this.receivedVideos.removeIf(id -> id == videoId);
    }

    public Map<Integer, UserInterface> getFollowing() {
        return following;
    }

    public Map<Integer, UserInterface> getFollowers() {
        return followers;
    }

    public boolean hasWatchedVideo(VideoInterface video) {
        return watchedVideos.contains(video.getId());
    }

    public void addWatchedVideo(int videoId) {
        this.watchedVideos.add(videoId);
    }

    public boolean hasLikedVideo(VideoInterface video) {
        return likedVideos.contains(video.getId());
    }

    public void addLikedVideo(int videoId) {
        this.likedVideos.add(videoId);
    }

    public void removeLikedVideo(int videoId) {
        this.likedVideos.remove(videoId);
    }

    public boolean hasMedal(int uploaderId) {
        return medals.contains(uploaderId);
    }

    public void addMedal(int uploaderId) {
        this.medals.add(uploaderId);
    }

    public void changeCoins(int change) {
        this.coins += change;
    }

    public void addContribution(int id, int value) {
        int newValue = contributionMap.getOrDefault(id, 0) + value;
        contributionMap.put(id, newValue);
        
        if (newValue > maxContribution) {
            maxContribution = newValue;
            bestContributorId = id;
        } else if (newValue == maxContribution) {
            if (id < bestContributorId) {
                bestContributorId = id;
            }
        }
    }

    public int getBestContributorId() {
        return bestContributorId;
    }

    public Map<Integer, Integer> getContributionMap() {
        return this.contributionMap;
    }

    public void addWatchedVideoType(String type) {
        typeCounts.put(type, typeCounts.getOrDefault(type, 0) + 1);
    }

    public void addUploadedVideo(VideoInterface video) {
        uploadedVideos.add(video);
    }

    public int getWatchedVideosSize() {
        return watchedVideos.size();
    }

    public int getInterest(String type, int totalVideos) {
        return typeCounts.getOrDefault(type, 0) * (totalVideos - watchedVideos.size() + 1);
    }

    public int getInfluence(String type) {
        int influence = 0;
        for (VideoInterface video : uploadedVideos) {
            if (video.getType().equals(type)) {
                influence += (int) ((Video) video).getHeat();
            }
        }
        return influence;
    }

    public List<Integer> getProfile(int totalVideos) {
        List<Integer> profile = new ArrayList<>();
        for (String type : TYPES) {
            profile.add(getInterest(type, totalVideos));
        }
        return profile;
    }

    public long computeUpScore(UserInterface up, int totalVideos) {
        long score = 0;
        for (String type : TYPES) {
            score += (long) getInterest(type, totalVideos) * ((User) up).getInfluence(type);
        }
        return score;
    }

    public boolean strictEquals(UserInterface user) {
        return user.getId() == this.id;
    }
}
