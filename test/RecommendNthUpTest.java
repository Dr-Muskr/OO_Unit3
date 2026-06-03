import org.junit.Test;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;
import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.oocourse.spec3.main.UserInterface;
import com.oocourse.spec3.main.VideoInterface;
import com.oocourse.spec3.exceptions.UserIdNotFoundException;
import com.oocourse.spec3.exceptions.InvalidRankException;
import com.oocourse.spec3.exceptions.NoVideoUploadedException;
import com.oocourse.spec3.exceptions.ColdStartUserException;

public class RecommendNthUpTest {

    @Test
    public void testRecommendNthUpNormalAndOrder() throws Exception {
        Network net = new Network();

        // add users
        net.addUser(1, "u1", 20);
        net.addUser(2, "u2", 21);
        net.addUser(3, "u3", 22);
        net.addUser(4, "u4", 23);

        // upload videos by ups: 2->100(tech), 3->101(music), 4->102(tech)
        net.uploadVideo(2, 100, "tech");
        net.uploadVideo(3, 101, "music");
        net.uploadVideo(4, 102, "tech");

        // Make watches to create different heats/influences
        net.watchVideo(1, 100);
        net.watchVideo(1, 102);

        // increase uploader2's influence by more watches
        net.watchVideo(2, 100);
        net.watchVideo(2, 100);

        // Now candidates for user 1 are users 2,3,4 (not following anyone)
        // Expect order: 2 (largest tech), 4 (less tech), 3 (0 music interest)
        int first = net.recommendNthUp(1, 1);
        int second = net.recommendNthUp(1, 2);
        int third = net.recommendNthUp(1, 3);

        assertEquals(2, first);
        assertEquals(4, second);
        assertEquals(3, third);
    }

    @Test
    public void testRecommendNthUpTieBreakBySmallerId() throws Exception {
        Network net = new Network();

        net.addUser(1, "u1", 20);
        net.addUser(2, "u2", 21);
        net.addUser(3, "u3", 22);

        net.uploadVideo(2, 200, "tech");
        net.uploadVideo(3, 300, "tech");

        // Make user 1's interest on tech positive and keep two UP influences equal.
        net.watchVideo(1, 200);
        net.watchVideo(1, 300);

        // Scores for user 2 and 3 should tie here, so smaller id must win first.
        assertEquals(2, net.recommendNthUp(1, 1));
        assertEquals(3, net.recommendNthUp(1, 2));
    }

    @Test
    public void testRecommendNthUpThreeWayTieBreakOrder() throws Exception {
        Network net = new Network();

        net.addUser(1, "u1", 20);
        net.addUser(2, "u2", 21);
        net.addUser(3, "u3", 22);
        net.addUser(4, "u4", 23);

        net.uploadVideo(2, 500, "tech");
        net.uploadVideo(3, 300, "tech");
        net.uploadVideo(4, 400, "tech");

        // Give them non-zero equal influences, resulting in equal non-zero scores
        net.watchVideo(1, 300);
        net.watchVideo(1, 400);
        net.watchVideo(1, 500);

        // Keep all candidate scores equal, then verify rank order is by smaller id.
        assertEquals(2, net.recommendNthUp(1, 1));
        assertEquals(3, net.recommendNthUp(1, 2));
        assertEquals(4, net.recommendNthUp(1, 3));
    }

    @Test
    public void testRecommendNthUpExceptions() throws Exception {
        Network net = new Network();
        net.addUser(1, "u1", 20);
        net.addUser(2, "u2", 21);

        // priority #1: user not found should override invalid rank / no-video
        assertRecommendNthUpThrowsExact(net, 9999, 0, UserIdNotFoundException.class);
        assertRecommendNthUpThrowsExact(net, 9999, 1, UserIdNotFoundException.class);
        assertRecommendNthUpThrowsExact(net, 9999, -3, UserIdNotFoundException.class);

        // priority #2: invalid rank should override no-video / cold-start
        assertRecommendNthUpThrowsExact(net, 1, 0, InvalidRankException.class);
        assertRecommendNthUpThrowsExact(net, 1, -3, InvalidRankException.class);

        // priority #3: no video uploaded (rank valid, user exists)
        assertRecommendNthUpThrowsExact(net, 1, 1, NoVideoUploadedException.class);
        assertRecommendNthUpThrowsExact(net, 1, 2, NoVideoUploadedException.class);

        // ColdStartUserException: user follows everyone so no candidates
        net.uploadVideo(2, 100, "tech");
        // make user1 follow user2
        net.followUser(1, 2);
        assertRecommendNthUpThrowsExact(net, 1, 1, ColdStartUserException.class);
        assertRecommendNthUpThrowsExact(net, 1, 2, ColdStartUserException.class);

        // invalid rank still has priority even when cold-start is possible
        assertRecommendNthUpThrowsExact(net, 1, 0, InvalidRankException.class);
    }

    @Test
    public void testRecommendNthUpIsPure() throws Exception {
        Network net = new Network();

        net.addUser(1, "u1", 20);
        net.addUser(2, "u2", 21);
        net.addUser(3, "u3", 22);

        // Make mutual follows BEFORE upload so users receive the video!
        net.followUser(1, 2);
        net.followUser(2, 1);

        net.uploadVideo(2, 100, "tech");
        net.uploadVideo(3, 101, "music");

        // Forward a video so that forwardCount increases and folower receives it
        net.watchVideo(2, 100);
        net.forwardVideo(2, 100, 1);

        net.sendComment(1, 100, 10, "comment-a");
        net.sendComment(2, 100, 11, "comment-b");
        net.sendComment(3, 101, 12, "comment-c");

        // user 1 watches to alter interest / playCount
        net.watchVideo(1, 100);

        // give some coins to users so they can coin/purchase medals
        net.addUserCoins(1, 5);
        net.addUserCoins(2, 5);
        net.addUserCoins(3, 5);

        // user1 likes and coins video100
        net.likeVideo(1, 100);
        net.coinVideo(1, 100, 1);

        // user3 purchases a medal for uploader 2 via video100 (creates a medal relation)
        net.purchaseMedal(3, 100, 1);

        // Add 4 followers of different ages to user 2 for queryAgeRatio coverage
        net.addUser(10, "u10", 15);
        net.addUser(11, "u11", 25);
        net.addUser(12, "u12", 35);
        net.addUser(13, "u13", 50);
        net.followUser(10, 2);
        net.followUser(11, 2);
        net.followUser(12, 2);
        net.followUser(13, 2);

        // set up variables as final to satisfy checkstyle requirements
        Map<Integer, UserSnapshot> beforeState = captureUserState(net);
        final UserInterface[] beforeUsers = net.getUsers();
        final VideoInterface v100Before = net.getVideo(100);
        final VideoInterface v101Before = net.getVideo(101);
        final int mutualBefore = net.queryMutualFollowingSum();
        assertTrue(net.containsVideo(100));
        assertTrue(net.containsVideo(101));

        final int totalVideos = 2; // we uploaded two videos (100,101)
        
        int v100Heat = ((com.oocourse.spec3.main.VideoInterface) v100Before).getHeat();
        int v101Heat = ((com.oocourse.spec3.main.VideoInterface) v101Before).getHeat();
        int up2BestContributor = -1;
        boolean hasContributor = false;
        try {
            up2BestContributor = ((Network)net).queryBestContributor(2);
            hasContributor = true;
        } catch (Exception e) {}

        // call pure method
        int res = net.recommendNthUp(1, 1);
        assertTrue(res == 2 || res == 3);

        // capture after
        assertUserStateUnchanged(net, beforeState, totalVideos, v100Before, v101Before);

        UserInterface[] afterUsers = net.getUsers();
        VideoInterface v100After = net.getVideo(100);
        VideoInterface v101After = net.getVideo(101);

        assertUsersUnchanged(beforeUsers, afterUsers);

        // video attributes should be unchanged
        assertEquals(v100Before.getId(), v100After.getId());
        assertEquals(v100Before.getUploaderId(), v100After.getUploaderId());
        assertEquals(v100Before.getType(), v100After.getType());
        assertEquals(v100Before.getPlayCount(), v100After.getPlayCount());
        assertEquals(v100Before.getLikes(), v100After.getLikes());
        assertEquals(v100Before.getForwardCount(), v100After.getForwardCount());
        assertEquals(v100Before.getCoins(), v100After.getCoins());

        assertEquals(v101Before.getId(), v101After.getId());
        assertEquals(v101Before.getUploaderId(), v101After.getUploaderId());
        assertEquals(v101Before.getType(), v101After.getType());
        assertEquals(v101Before.getPlayCount(), v101After.getPlayCount());
        assertEquals(v101Before.getLikes(), v101After.getLikes());
        assertEquals(v101Before.getForwardCount(), v101After.getForwardCount());
        assertEquals(v101Before.getCoins(), v101After.getCoins());
        // Using interface methods: ensure known comment ids still present
        assertTrue(v100After.containsComment(10));
        assertTrue(v100After.containsComment(11));
        assertTrue(v101After.containsComment(12));
        assertEquals(mutualBefore, net.queryMutualFollowingSum());
        assertTrue(net.containsVideo(100));
        assertTrue(net.containsVideo(101));
        
        assertEquals(v100Heat, ((com.oocourse.spec3.main.VideoInterface) v100After).getHeat());
        assertEquals(v101Heat, ((com.oocourse.spec3.main.VideoInterface) v101After).getHeat());
        if (hasContributor) {
            assertEquals(up2BestContributor, ((Network)net).queryBestContributor(2));
        }
        
        // Defensive copy test: Ensure modifying the returned array doesn't affect internal state
        UserInterface[] defensiveArr = net.getUsers();
        if (defensiveArr.length > 0) {
            int originalId = defensiveArr[0].getId();
            defensiveArr[0] = null;
            assertNotNull(findUser(net.getUsers(), originalId));
        }

    }

    private static class UserSnapshot {
        final String name;
        final int age;
        final int coins;
        final double[] ageRatio;
        final List<Integer> receivedVideos;
        final boolean following2;
        final boolean containsFollower2;
        final boolean watched100;
        final boolean watched101;
        final boolean liked100;
        final boolean liked101;
        final boolean medal2;
        final boolean medal3;
        final List<Integer> profile;
        final int influenceTech;
        final int influenceMusic;
        final long score2;
        final long score3;

        UserSnapshot(UserInterface u, Network net, UserInterface up2, UserInterface up3, VideoInterface v100, VideoInterface v101, int totalVideos) {
            this.name = u.getName();
            this.age = u.getAge();
            this.coins = u.getCoins();
            this.ageRatio = u.queryAgeRatio().clone();
            this.receivedVideos = new ArrayList<>(u.queryReceivedUnwatchedVideos());
            this.following2 = up2 != null && u.isFollowing(up2);
            this.containsFollower2 = up2 != null && u.containsFollower(up2);
            this.watched100 = v100 != null && u.hasWatchedVideo(v100);
            this.watched101 = v101 != null && u.hasWatchedVideo(v101);
            this.liked100 = v100 != null && u.hasLikedVideo(v100);
            this.liked101 = v101 != null && u.hasLikedVideo(v101);
            this.medal2 = u.hasMedal(2);
            this.medal3 = u.hasMedal(3);
            this.profile = new ArrayList<>(u.getProfile(totalVideos));
            this.influenceTech = u.getInfluence("tech");
            this.influenceMusic = u.getInfluence("music");
            this.score2 = up2 != null ? u.computeUpScore(up2, totalVideos) : 0;
            this.score3 = up3 != null ? u.computeUpScore(up3, totalVideos) : 0;
        }
    }

    private Map<Integer, UserSnapshot> captureUserState(Network net) {
        Map<Integer, UserSnapshot> state = new HashMap<>();
        UserInterface[] users = net.getUsers();
        UserInterface up2 = findUser(users, 2);
        UserInterface up3 = findUser(users, 3);
        VideoInterface v100 = net.containsVideo(100) ? net.getVideo(100) : null;
        VideoInterface v101 = net.containsVideo(101) ? net.getVideo(101) : null;
        for (UserInterface u : users) {
            state.put(u.getId(), new UserSnapshot(u, net, up2, up3, v100, v101, 2));
        }
        return state;
    }

    private void assertUserStateUnchanged(Network net, Map<Integer, UserSnapshot> before, int totalVideos, VideoInterface v100Before, VideoInterface v101Before) {
        UserInterface[] all = net.getUsers();
        assertEquals(before.size(), all.length);
        UserInterface up2After = findUser(all, 2);
        UserInterface up3After = findUser(all, 3);
        VideoInterface v100After = net.containsVideo(100) ? net.getVideo(100) : null;
        VideoInterface v101After = net.containsVideo(101) ? net.getVideo(101) : null;

        for (UserInterface u : all) {
            UserSnapshot s = before.get(u.getId());
            assertNotNull("user " + u.getId() + " should exist", s);
            assertEquals("name unchanged", s.name, u.getName());
            assertEquals("age unchanged", s.age, u.getAge());
            assertEquals("coins unchanged", s.coins, u.getCoins());
            assertArrayEquals("ageRatio unchanged", s.ageRatio, u.queryAgeRatio(), 0.0);
            assertEquals("receivedVideos unchanged", s.receivedVideos,
                    u.queryReceivedUnwatchedVideos());
            assertEquals("profile unchanged", s.profile, u.getProfile(totalVideos));
            assertEquals("influenceTech unchanged", s.influenceTech, u.getInfluence("tech"));
            assertEquals("influenceMusic unchanged", s.influenceMusic, u.getInfluence("music"));
            assertEquals("medal2 unchanged", s.medal2, u.hasMedal(2));
            assertEquals("medal3 unchanged", s.medal3, u.hasMedal(3));
            if (up2After != null) {
                assertEquals("following2 unchanged", s.following2, u.isFollowing(up2After));
                assertEquals("containsFollower2 unchanged", s.containsFollower2, u.containsFollower(up2After));
                assertEquals("score2 unchanged", s.score2, u.computeUpScore(up2After, totalVideos));
            }
            if (up3After != null) {
                assertEquals("score3 unchanged", s.score3, u.computeUpScore(up3After, totalVideos));
            }
            if (v100After != null) {
                assertEquals("watched100 unchanged", s.watched100, u.hasWatchedVideo(v100After));
                assertEquals("liked100 unchanged", s.liked100, u.hasLikedVideo(v100After));
            }
            if (v101After != null) {
                assertEquals("watched101 unchanged", s.watched101, u.hasWatchedVideo(v101After));
                assertEquals("liked101 unchanged", s.liked101, u.hasLikedVideo(v101After));
            }
        }
    }

    private void assertUsersUnchanged(UserInterface[] beforeUsers, UserInterface[] afterUsers) {
        assertEquals(beforeUsers.length, afterUsers.length);
        for (UserInterface before : beforeUsers) {
            UserInterface after = findUser(afterUsers, before.getId());
            assertNotNull("User vanished after calling pure method", after);
            assertTrue("User should be concrete User in this test", before instanceof User);
            assertTrue(((User) before).strictEquals(after));
        }
    }

    private UserInterface findUser(UserInterface[] users, int id) {
        for (UserInterface user : users) {
            if (user.getId() == id) {
                return user;
            }
        }
        return null;
    }

    private void assertRecommendNthUpThrowsExact(Network net, int userId,
                                                 int rank,
                                                 Class<? extends Exception> expected)
            throws Exception {
        try {
            net.recommendNthUp(userId, rank);
            fail("Expected " + expected.getSimpleName() + " but no exception was thrown");
        } catch (Exception e) {
            assertEquals("Unexpected exception type", expected, e.getClass());
        }
    }
}
