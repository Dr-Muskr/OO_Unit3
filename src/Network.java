import com.oocourse.spec3.main.NetworkInterface;
import com.oocourse.spec3.main.UserInterface;
import com.oocourse.spec3.main.VideoInterface;
import com.oocourse.spec3.exceptions.DuplicateSubscriptionException;
import com.oocourse.spec3.exceptions.EqualUserIdException;
import com.oocourse.spec3.exceptions.EqualVideoIdException;
import com.oocourse.spec3.exceptions.FollowLinkNotFoundException;
import com.oocourse.spec3.exceptions.InvalidAgeException;
import com.oocourse.spec3.exceptions.SelfSubscriptionException;
import com.oocourse.spec3.exceptions.UncessException;
import com.oocourse.spec3.exceptions.UserIdNotFoundException;
import com.oocourse.spec3.exceptions.VideoIdNotFoundException;
import com.oocourse.spec3.exceptions.InvalidTypeException;
import com.oocourse.spec3.exceptions.InvalidCoinsException;
import com.oocourse.spec3.exceptions.DuplicateMedalException;
import com.oocourse.spec3.exceptions.InvalidCommentException;
import com.oocourse.spec3.exceptions.InsufficientCoinsException;
import com.oocourse.spec3.exceptions.VideoUnwatchedException;
import com.oocourse.spec3.exceptions.NoContributorsException;
import com.oocourse.spec3.exceptions.EqualCommentIdException;
import com.oocourse.spec3.exceptions.NoVideoUploadedException;
import com.oocourse.spec3.exceptions.ColdStartVideoException;
import com.oocourse.spec3.exceptions.InvalidRankException;
import com.oocourse.spec3.exceptions.ColdStartUserException;
import com.oocourse.spec3.exceptions.NoUserException;

import java.util.LinkedList;
import java.util.Queue;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class Network implements NetworkInterface {
    private final Map<Integer, UserInterface> users;
    private final Map<Integer, VideoInterface> videos;
    private int mutualSum = 0;
    
    public Network() {
        this.users = new HashMap<>();
        this.videos = new HashMap<>();
    }

    public UserInterface[] getUsers() {
        return users.values().toArray(new UserInterface[0]);
    }
    
    public boolean containsUser(int id) {
        return users.containsKey(id);
    }

    public UserInterface getUser(int id) {
        return users.get(id);
    }

    public boolean containsVideo(int id) {
        return videos.containsKey(id);
    }

    public VideoInterface getVideo(int id) {
        return videos.get(id);
    }

    public void addUser(int id, String name, int age) 
            throws EqualUserIdException, InvalidAgeException {
        if (containsUser(id)) {
            throw new EqualUserIdException(id);
        }
        if (age < 0 || age > 110) {
            throw new InvalidAgeException(age);
        }
        User user = new User(id, name, age);
        users.put(id, user);
        System.out.println("add_user succeeded");
    }

    public void uploadVideo(int uploaderId, int videoId, String type) 
            throws UserIdNotFoundException, EqualVideoIdException, InvalidTypeException {
        if (!containsUser(uploaderId)) {
            throw new UserIdNotFoundException(uploaderId);
        }
        if (containsVideo(videoId)) {
            throw new EqualVideoIdException(videoId);
        }
        if (!isValidType(type)) {
            throw new InvalidTypeException(type);
        }
        Video video = new Video(videoId, uploaderId, type);
        videos.put(videoId, video);
        
        User uploader = (User) getUser(uploaderId);
        uploader.addUploadedVideo(video);
        
        for (UserInterface follower : uploader.getFollowers().values()) {
            ((User) follower).addReceivedVideo(videoId);
        }
        System.out.println("upload_video succeeded");
    }

    public boolean isValidType(String type) {
        return (type.equals("tech") || 
                type.equals("music") || 
                type.equals("sport") || 
                type.equals("game") || 
                type.equals("food") || 
                type.equals("travel") || 
                type.equals("comedy"));
    }

    public void followUser(int id1, int id2) 
            throws UserIdNotFoundException, SelfSubscriptionException, 
            DuplicateSubscriptionException {
        if (!containsUser(id1)) {
            throw new UserIdNotFoundException(id1);
        }
        if (!containsUser(id2)) {
            throw new UserIdNotFoundException(id2);
        }
        if (id1 == id2) {
            throw new SelfSubscriptionException(id1);
        }
        if (getUser(id1).isFollowing(getUser(id2))) {
            throw new DuplicateSubscriptionException(id1, id2);
        }
        User user1 = (User) getUser(id1);
        User user2 = (User) getUser(id2);
        user1.addFollowing(user2);
        user2.addFollower(user1);
        if (user1.containsFollower(user2)) {
            mutualSum++;
        }
        System.out.println("follow_user succeeded");
    }

    public void unfollowUser(int id1, int id2) 
            throws UserIdNotFoundException, FollowLinkNotFoundException {
        if (!containsUser(id1)) {
            throw new UserIdNotFoundException(id1);
        }
        if (!containsUser(id2)) {
            throw new UserIdNotFoundException(id2);
        }
        if (!getUser(id1).isFollowing(getUser(id2))) {
            throw new FollowLinkNotFoundException(id1, id2);
        }
        User user1 = (User) getUser(id1);
        User user2 = (User) getUser(id2);
        if (user1.containsFollower(user2)) {
            mutualSum--;
        }
        user1.removeFollowing(user2);
        user2.removeFollower(user1);
        System.out.println("unfollow_user succeeded");
    }

    public void watchVideo(int userId, int videoId) 
            throws UserIdNotFoundException, VideoIdNotFoundException {
        if (!containsUser(userId)) {
            throw new UserIdNotFoundException(userId);
        }
        if (!containsVideo(videoId)) {
            throw new VideoIdNotFoundException(videoId);
        }

        Video video = (Video) getVideo(videoId);
        User user = (User) getUser(userId);

        video.beWatched();
        user.removeReceivedVideo(videoId);
        user.addWatchedVideo(videoId);
        user.addWatchedVideoType(video.getType());
        
        System.out.println("watch_video succeeded");
    }

    public List<Integer> queryReceivedUnwatchedVideos(int userId) 
            throws UserIdNotFoundException {
        if (!containsUser(userId)) {
            throw new UserIdNotFoundException(userId);
        }
        return getUser(userId).queryReceivedUnwatchedVideos();
    }

    public double[] queryUpFollowersAgeRatio(int upId) 
            throws UserIdNotFoundException {
        if (!containsUser(upId)) {
            throw new UserIdNotFoundException(upId);
        }
        return getUser(upId).queryAgeRatio();
    }

    public int queryMutualFollowingSum() {
        return mutualSum;
    }

    public int queryShortestPath(int id1, int id2) 
            throws UserIdNotFoundException, UncessException {
        if (!containsUser(id1)) {
            throw new UserIdNotFoundException(id1);
        }
        if (!containsUser(id2)) {
            throw new UserIdNotFoundException(id2);
        }
        if (id1 == id2) {
            return 0;
        }

        Queue<Integer> queue = new LinkedList<>();
        Map<Integer, Integer> distance = new HashMap<>();

        queue.offer(id1);
        distance.put(id1, 0);

        while (!queue.isEmpty()) {
            int currId = queue.poll();
            int currDist = distance.get(currId);
            
            User currUser = (User) getUser(currId);
            for (Integer neighborId : currUser.getFollowing().keySet()) {
                if (neighborId == id2) {
                    return currDist + 1;
                }
                if (!distance.containsKey(neighborId)) {
                    distance.put(neighborId, currDist + 1);
                    queue.offer(neighborId);
                }
            }
        }
        throw new UncessException(id1, id2);
    }

    public void addUserCoins(int userId, int coins) 
            throws UserIdNotFoundException {
        if (!containsUser(userId)) {
            throw new UserIdNotFoundException(userId);
        }

        ((User)getUser(userId)).changeCoins(coins);
        System.out.println("add_user_coins succeeded");
    }

    public void likeVideo(int userId, int videoId) 
            throws UserIdNotFoundException, VideoIdNotFoundException, 
            VideoUnwatchedException, EqualUserIdException {
        if (!containsUser(userId)) {
            throw new UserIdNotFoundException(userId);
        }
        if (!containsVideo(videoId)) {
            throw new VideoIdNotFoundException(videoId);
        }
        if (userId == getVideo(videoId).getUploaderId()) {
            throw new EqualUserIdException(userId);
        }
        if (!getUser(userId).hasWatchedVideo(getVideo(videoId))) {
            throw new VideoUnwatchedException(userId, videoId);
        }

        Video video = (Video)getVideo(videoId);
        User user = (User)getUser(userId);
        
        if (!user.hasLikedVideo(video)) {
            user.addLikedVideo(videoId);
            video.addLike();
            System.out.println("like_video succeeded");
        } else {
            user.removeLikedVideo(videoId);
            video.unLike();
            System.out.println("unlike_video succeeded");
        }
    }

    public void coinVideo(int userId, int videoId, int amount) 
            throws UserIdNotFoundException, VideoIdNotFoundException, 
            InsufficientCoinsException, VideoUnwatchedException, 
            InvalidCoinsException, EqualUserIdException {
        if (!containsUser(userId)) {
            throw new UserIdNotFoundException(userId);
        }
        if (!containsVideo(videoId)) {
            throw new VideoIdNotFoundException(videoId);
        }
        if (userId == getVideo(videoId).getUploaderId()) {
            throw new EqualUserIdException(userId);
        }
        if (!getUser(userId).hasWatchedVideo(getVideo(videoId))) {
            throw new VideoUnwatchedException(userId, videoId);
        }
        if (amount != 1 && amount != 2) {
            throw new InvalidCoinsException(amount);
        }
        if (getUser(userId).getCoins() < amount) {
            throw new InsufficientCoinsException(userId); 
        }

        Video video = (Video)getVideo(videoId);
        User user = (User)getUser(userId);
        User uploader = (User)getUser(video.getUploaderId());

        user.changeCoins(-amount);
        video.addCoin(amount);
        uploader.changeCoins(amount);
        uploader.addContribution(userId, amount);

        System.out.println("coin_video succeeded");
    }

    public int queryBestContributor(int id) 
            throws UserIdNotFoundException, NoContributorsException {
        if (!containsUser(id)) {
            throw new UserIdNotFoundException(id);
        }
        if (((User)getUser(id)).getContributionMap().isEmpty()) {
            throw new NoContributorsException(id);
        }

        return ((User)getUser(id)).getBestContributorId();
    }

    public void forwardVideo(int userId, int videoId, int followerId) 
            throws UserIdNotFoundException, VideoIdNotFoundException, 
            FollowLinkNotFoundException, VideoUnwatchedException {
        if (!containsUser(userId)) {
            throw new UserIdNotFoundException(userId);
        }
        if (!containsUser(followerId)) {
            throw new UserIdNotFoundException(followerId);
        }
        if (!containsVideo(videoId)) {
            throw new VideoIdNotFoundException(videoId);
        }
        if (!getUser(userId).hasWatchedVideo(getVideo(videoId))) {
            throw new VideoUnwatchedException(userId, videoId);
        }
        if (!getUser(userId).containsFollower(getUser(followerId))) {
            throw new FollowLinkNotFoundException(userId, followerId);
        }

        Video video = (Video)getVideo(videoId);
        User follower = (User)getUser(followerId);

        video.addForwardCount();
        follower.addReceivedVideo(videoId);

        System.out.println("forward_video succeeded");
    }

    public void sendComment(int userId, int videoId, int commentId, String comment) 
            throws UserIdNotFoundException, VideoIdNotFoundException, 
            EqualCommentIdException, InvalidCommentException {
        if (!containsUser(userId)) {
            throw new UserIdNotFoundException(userId);
        }
        if (!containsVideo(videoId)) {
            throw new VideoIdNotFoundException(videoId);
        }
        if (getVideo(videoId).containsComment(commentId)) {
            throw new EqualCommentIdException(commentId);
        }
        if (comment == null || comment.equals("")) {
            throw new InvalidCommentException();
        }

        Video video = (Video)getVideo(videoId);

        video.addComment(commentId, comment);

        System.out.println("send_comment succeeded");
    }

    public int[] cleanSpamComments(int videoId, String keyword) 
            throws VideoIdNotFoundException {
        if (!containsVideo(videoId)) {
            throw new VideoIdNotFoundException(videoId);
        }

        Video video = (Video) getVideo(videoId);
        Map<Integer, String> comments = video.getComments();
        int deletedCount = 0;
        int maxMatchCount = 0;
        
        java.util.Iterator<Map.Entry<Integer, String>> it = comments.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<Integer, String> entry = it.next();
            String content = entry.getValue();
            if (content.contains(keyword)) {
                int matchCount = 0;
                if (keyword.equals("")) {
                    matchCount = content.length() + 1;
                } else {
                    int pos = 0;
                    while ((pos = content.indexOf(keyword, pos)) != -1) {
                        matchCount++;
                        pos++;
                    }
                }
                
                if (matchCount > maxMatchCount) {
                    maxMatchCount = matchCount;
                }
                it.remove();
                deletedCount++;
            }
        }
        
        return new int[]{deletedCount, maxMatchCount};
    }

    public VideoInterface queryMostPopularVideo(String type) 
            throws InvalidTypeException {
        if (!isValidType(type)) {
            throw new InvalidTypeException(type);
        }

        VideoInterface bestVideo = null;
        double maxHeat = -1.0;
        int minId = Integer.MAX_VALUE;

        for (VideoInterface video : videos.values()) {
            if (video.getType().equals(type)) {
                double heat = ((Video) video).getHeat();
                int id = video.getId();
                if (heat > maxHeat) {
                    maxHeat = heat;
                    bestVideo = video;
                    minId = id;
                } else if (heat == maxHeat) {
                    if (id < minId) {
                        minId = id;
                        bestVideo = video;
                    }
                }
            }
        }
        return bestVideo;
    }

    public void purchaseMedal(int userId, int videoId, int amount) 
            throws UserIdNotFoundException, VideoIdNotFoundException, 
            EqualUserIdException, InsufficientCoinsException, DuplicateMedalException {
        if (!containsUser(userId)) {
            throw new UserIdNotFoundException(userId);
        }
        if (!containsVideo(videoId)) {
            throw new VideoIdNotFoundException(videoId);
        }
        if (userId == getVideo(videoId).getUploaderId()) {
            throw new EqualUserIdException(userId);
        }
        User user = (User)getUser(userId);
        int uploaderId = getVideo(videoId).getUploaderId();
        
        if (user.getCoins() < amount) {
            throw new InsufficientCoinsException(userId); 
        }
        if (user.hasMedal(uploaderId)) {
            throw new DuplicateMedalException(userId, uploaderId);
        }

        user.changeCoins(-amount);
        user.addMedal(uploaderId);
        ((User)getUser(uploaderId)).changeCoins(amount);
        System.out.println("purchase_medal succeeded");
    }

    public int[] queryGlobalBestContributor() throws NoUserException {
        if (users.isEmpty()) {
            throw new NoUserException(); // Wait, let's assume Exception exists
        }

        Map<Integer, Integer> bestCountMap = new HashMap<>();
        boolean hasContributor = false;

        for (UserInterface u : users.values()) {
            if (((User) u).getContributionMap().isEmpty()) {
                continue;
            }
            try {
                int bestId = queryBestContributor(u.getId());
                hasContributor = true;
                bestCountMap.put(bestId, bestCountMap.getOrDefault(bestId, 0) + 1);
            } catch (NoContributorsException | UserIdNotFoundException e) {
                // Ignore
            }
        }

        if (!hasContributor) {
            return new int[]{0, 0};
        }

        int maxCount = -1;
        int globalBestId = Integer.MAX_VALUE;

        for (Map.Entry<Integer, Integer> entry : bestCountMap.entrySet()) {
            int currentId = entry.getKey();
            int currentCount = entry.getValue();

            if (currentCount > maxCount) {
                maxCount = currentCount;
                globalBestId = currentId;
            } else if (currentCount == maxCount) {
                if (currentId < globalBestId) {
                    globalBestId = currentId;
                }
            }
        }

        return new int[]{globalBestId, maxCount};
    }

    public int recommendVideo(int userId) 
            throws UserIdNotFoundException, NoVideoUploadedException, ColdStartVideoException {
        if (!containsUser(userId)) {
            throw new UserIdNotFoundException(userId);
        }
        if (videos.isEmpty()) {
            throw new NoVideoUploadedException();
        }
        User user = (User) getUser(userId);
        if (user.getWatchedVideosSize() == 0) {
            throw new ColdStartVideoException(userId);
        }

        long maxScore = -1L;
        int bestId = Integer.MAX_VALUE;

        for (VideoInterface v : videos.values()) {
            long score = computeVideoScore(user, v);
            if (score > maxScore) {
                maxScore = score;
                bestId = v.getId();
            } else if (score == maxScore) {
                if (v.getId() < bestId) {
                    bestId = v.getId();
                }
            }
        }
        return bestId;
    }

    public long computeVideoScore(UserInterface user, VideoInterface video) {
        int heat = ((Video)video).getHeat();
        int interest = ((User)user).getInterest(video.getType(), videos.size());
        return (long) heat * interest;
    }

    public int recommendNthUp(int userId, int rank) 
            throws UserIdNotFoundException, InvalidRankException, 
            NoVideoUploadedException, ColdStartUserException {
        if (!containsUser(userId)) {
            throw new UserIdNotFoundException(userId);
        }
        if (rank <= 0) {
            throw new InvalidRankException(rank);
        }
        if (videos.isEmpty()) {
            throw new NoVideoUploadedException();
        }
        
        User user = (User) getUser(userId);
        List<UserInterface> candidates = new java.util.ArrayList<>();
        
        for (UserInterface u : users.values()) {
            if (u.getId() != userId && !user.isFollowing(u)) {
                candidates.add(u);
            }
        }
        
        if (candidates.size() < rank) {
            throw new ColdStartUserException(userId);
        }

        candidates.sort((u1, u2) -> {
            long score1 = user.computeUpScore(u1, videos.size());
            long score2 = user.computeUpScore(u2, videos.size());
            if (score1 != score2) {
                return Long.compare(score2, score1);
            }
            return Integer.compare(u1.getId(), u2.getId());
        });

        return candidates.get(rank - 1).getId();
    }

    public int queryMostInfluentialUp(String type) 
            throws InvalidTypeException, NoUserException {
        if (!isValidType(type)) {
            throw new InvalidTypeException(type);
        }
        if (users.isEmpty()) {
            throw new NoUserException(); 
        }

        int maxInfluence = -1;
        int bestId = Integer.MAX_VALUE;

        for (UserInterface u : users.values()) {
            int influence = ((User)u).getInfluence(type);
            if (influence > maxInfluence) {
                maxInfluence = influence;
                bestId = u.getId();
            } else if (influence == maxInfluence) {
                if (u.getId() < bestId) {
                    bestId = u.getId();
                }
            }
        }
        return bestId;
    }

    public List<Integer> queryUserProfile(int userId) 
            throws UserIdNotFoundException, ColdStartVideoException {
        if (!containsUser(userId)) {
            throw new UserIdNotFoundException(userId);
        }
        
        User user = (User) getUser(userId);
        if (user.getWatchedVideosSize() == 0) {
            throw new ColdStartVideoException(userId);
        }

        return user.getProfile(videos.size());
    }

    public int queryLongestDecSeq() {
        if (users.isEmpty()) {
            return 0;
        }

        Map<Integer, Integer> memo = new HashMap<>();
        int maxLen = 0;
        for (UserInterface u : users.values()) {
            maxLen = Math.max(maxLen, dfs(u, memo));
        }
        return maxLen;
    }

    private int dfs(UserInterface u, Map<Integer, Integer> memo) {
        if (memo.containsKey(u.getId())) {
            return memo.get(u.getId());
        }
        int max = 1;
        for (UserInterface following : ((User) u).getFollowing().values()) {
            if (u.getAge() > following.getAge()) {
                max = Math.max(max, 1 + dfs(following, memo));
            }
        }
        memo.put(u.getId(), max);
        return max;
    }
}
