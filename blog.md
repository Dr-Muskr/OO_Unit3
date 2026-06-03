# Unit 3 总结博客：JML 规格驱动开发、JUnit 测试与迭代反思

---

## 一、对 JML 和规格驱动开发的理解

### 1.1 什么是 JML？

JML（Java Modeling Language）是一种**行为接口规范语言**，它通过在 Java 代码中嵌入形式化注释来描述程序"应该做什么"而不是"怎么做"。在本单元中，JML 以 `/*@ ... @*/` 注释的形式出现在接口文件中，描述了每个方法的：

- **`requires`**：前置条件（调用方法前必须满足的约束）
- **`ensures`**：后置条件（方法执行后必须保证的结果）
- **`assignable`**：可修改的变量（方法执行后哪些变量可能被修改）
- **`signals`**：异常行为（什么条件下抛出什么异常）
- **`pure`**：纯方法声明（不修改任何状态）
- **`invariant`**：类不变量（对象在所有可见状态下必须保持的性质）

```java
// 典型的 JML 规范示例 (来自 NetworkInterface)
/*@ public normal_behavior
  @ requires containsUser(userId) && rank > 0 && videos.length > 0 &&
  @          (\num_of int i; ... users[i].getId() != userId && !getUser(userId).isFollowing(users[i])) >= rank;
  @ assignable \nothing;
  @ ensures containsUser(\result) && \result != userId && !getUser(userId).isFollowing(getUser(\result));
  @ ensures (\num_of int i; ... ) == rank - 1;   // 恰好有 rank-1 个候选者比结果更好
  @ also
  @ public exceptional_behavior
  @ signals (UserIdNotFoundException e) !containsUser(userId);
  @ signals (InvalidRankException e) containsUser(userId) && rank <= 0;
  @ signals (NoVideoUploadedException e) containsUser(userId) && rank > 0 && videos.length == 0;
  @ signals (ColdStartUserException e) ...;
  @*/
public /*@ pure @*/ int recommendNthUp(int userId, int rank) throws ...;
```

### 1.2 规格驱动开发的核心思想

规格驱动开发的核心是**契约式设计（Design by Contract）**：

1. **规格即契约**：JML 定义了一个精确的"契约"，实现者只需要保证满足契约，调用者只需要按照契约使用。
2. **分离关注点**：规格描述 **"做什么"**（What），实现关注 **"怎么做"**（How）。这让我们可以先读懂 JML 再开始写代码。
3. **错误局部化**：当程序出错时，通过检查是"前置条件未满足"还是"后置条件未达成"来快速定位是调用方还是实现方的问题。
4. **测试即验证**：JML 规格天然为测试提供了 Oracle（期望输出），我们可以直接根据 `ensures` 和 `signals` 编写测试断言。

### 1.3 三层规格体系（spec1 → spec2 → spec3）

本单元的三次作业分别基于 `spec1`、`spec2`、`spec3` 三套接口规格：

| 迭代 | 新增核心能力 | 复杂度变化 |
|------|-------------|-----------|
| spec1 | 基础社交网络：用户、关注、视频上传/观看 | `O(N)` 级别的线性遍历即可 |
| spec2 | 引入点赞、投币、评论、转发、勋章 | 增加了多次交互状态，容器增多 |
| spec3 | 引入推荐算法（视频推荐、UP主推荐）、最长递减序列 | 需要排序/堆/DFS + 记忆化搜索 |

关键观察：**JML 规格的"膨胀"直接反映了业务复杂度的增长**。spec1 的 `NetworkInterface` 可能只有 10 个方法，到 spec3 膨胀到 20+ 个方法，每个方法的 JML `ensures` 子句也越来越长。

---

## 二、JUnit 测试的经验

### 2.1 测试策略：从 JML 直接生成测试

JML 规格天然提供了测试的"参考答案"：

- **`requires` → 测试输入构造**：根据前置条件构造合法的输入数据
- **`signals` → 异常测试**：故意破坏前置条件，验证程序抛出正确的异常
- **`ensures` → 断言编写**：将后置条件翻译为 `assertEquals`/`assertTrue`
- **`assignable \nothing` → 纯性检查**：调用前后对比快照，确保没有任何状态被意外修改

### 2.2 异常优先级的测试

JML 中 `exceptional_behavior` 的 `signals` 子句是**有序的**，这意味着当多个异常条件同时满足时，只有第一个匹配的异常应该被抛出。例如对于 `recommendNthUp`：

```
优先级 1: UserIdNotFoundException  (用户不存在)
优先级 2: InvalidRankException     (rank 无效)
优先级 3: NoVideoUploadedException (没有视频)
优先级 4: ColdStartUserException   (候选者不足)
```

对应的测试必须**显式交叉验证**：
```java
// 用户不存在 + rank 无效 → 应抛出 UserIdNotFoundException（优先级更高）
assertRecommendNthUpThrowsExact(net, 9999, 0, UserIdNotFoundException.class);
// rank 无效 + 没有视频 → 应抛出 InvalidRankException
assertRecommendNthUpThrowsExact(net, 1, 0, InvalidRankException.class);
```

### 2.3 `pure` 方法的全量快照检测

纯方法测试的关键在于 **"调用前后的完整状态快照"**。浅拷贝是不够的——`getUsers()` 返回的数组如果只是复制了引用，修改内部 `UserInterface` 对象仍然会影响"快照"。

我们采用了 **`UserSnapshot` 内部类 + 逐字段克隆** 的模式：
```java
private static class UserSnapshot {
    final String name;     // 基本类型/String 天然不可变
    final int age;
    final int coins;
    final double[] ageRatio;                // clone()
    final List<Integer> receivedVideos;     // new ArrayList<>(...)
    final boolean medal2, medal3;
    final List<Integer> profile;            // new ArrayList<>(...)
    final int influenceTech, influenceMusic;
    final long score2, score3;
    // ...
}
```

**数据覆盖的关键教训**：即使快照机制写得再完美，如果测试数据中所有字段都是零值/空集合，也无法检测到"意外清零"的 bug。因此我们在 pure 测试中刻意构造了：

- 互相关注（`mutualSum > 0`）
- 双向转发（`forwardCount > 0`）
- 点赞 + 投币（贡献者映射非空）
- 购买勋章（medals 集合非空）
- 多年龄段粉丝（`ageRatio` 四个区间均有值）

### 2.4 排序正确性的严格校验

仅仅 `assertEquals(expectedId, net.recommendNthUp(1, rank))` 是不够的，因为硬编码的期望值在测试数据变更时容易过时。

从参考测试中学到的**强校验模式**——`assertBetterCountEqualsRankMinusOne`：

```java
// 验证：恰好有 rank-1 个候选者的分数严格优于结果（或分数相同但 id 更小）
long resultScore = user.computeUpScore(resultUser, totalVideos);
int betterCount = 0;
for (UserInterface u : network.getUsers()) {
    if (u.getId() == userId || user.isFollowing(u)) continue;
    long score = user.computeUpScore(u, totalVideos);
    if (score > resultScore || (score == resultScore && u.getId() < result)) {
        betterCount++;
    }
}
assertEquals(rank - 1, betterCount);
```

这种"数学证明级"的断言从根本上杜绝了排序逻辑的 bug。

---

## 三、三次作业的迭代分析

### 3.1 容器与数据结构的演进

| 数据结构 | spec1 | spec2 | spec3 |
|---------|-------|-------|-------|
| `users` | `HashMap<Integer, UserInterface>` | 同 | 同 |
| `videos` | `HashMap<Integer, VideoInterface>` | 同 | 同 |
| `User.following/followers` | `HashMap<Integer, UserInterface>` | 同 | 同 |
| `User.receivedVideos` | `LinkedList<Integer>` | 同 | 同 |
| `User.watchedVideos` | — | `HashSet<Integer>` | 同 |
| `User.likedVideos` | — | `HashSet<Integer>` | 同 |
| `User.medals` | — | `HashSet<Integer>` | 同 |
| `User.contributionMap` | — | `HashMap<Integer, Integer>` | 同 |
| `User.typeCounts` | — | `HashMap<String, Integer>` | 同 |
| `User.uploadedVideos` | — | `ArrayList<VideoInterface>` | 同 |
| `Network.mutualSum` | `int`（增量维护） | 同 | 同 |

**关键设计决策**：所有需要快速查找的集合都使用 `HashMap`/`HashSet` 实现 `O(1)` 查询，避免遍历；`mutualSum` 采用增量维护而非每次重新计算。

### 3.2 性能瓶颈的发现与优化

#### 瓶颈 1：`queryBestContributor` 的频繁调用

spec2 引入贡献者机制后，`queryGlobalBestContributor` 需要遍历所有用户，每个用户调用 `queryBestContributor`。如果每次都排序，复杂度为 $O(N \cdot M \log M)$。

**优化方案**：在每个 `User` 中维护 `bestContributorId` 和 `maxContribution` 缓存，`addContribution` 时增量更新：

```java
public void addContribution(int id, int value) {
    int newValue = contributionMap.getOrDefault(id, 0) + value;
    contributionMap.put(id, newValue);
    if (newValue > maxContribution) {
        maxContribution = newValue;
        bestContributorId = id;
    } else if (newValue == maxContribution && id < bestContributorId) {
        bestContributorId = id;
    }
}
```

#### 瓶颈 2：`recommendNthUp` 的全排序

spec3 要求找到"第 N 好的 UP 主"。朴素做法是收集所有候选者 → 排序 → 取第 N 个，复杂度 $O(M \log M)$。

**优化方案**：使用**最小堆（`PriorityQueue`）** 维护大小为 `rank` 的 Top-K，将复杂度降至 $O(M \log K)$：

```java
PriorityQueue<UserInterface> minHeap = new PriorityQueue<>(rank, (u1, u2) -> {
    long s1 = user.computeUpScore(u1, totalVideos);
    long s2 = user.computeUpScore(u2, totalVideos);
    if (s1 != s2) return Long.compare(s1, s2);
    return Integer.compare(u2.getId(), u1.getId()); // 大id是"更差"的
});
```

#### 瓶颈 3：`queryLongestDecSeq` 的重复计算

需要在关注图中找"年龄严格递减的最长路径"。朴素 DFS 会重复访问子问题。

**优化方案**：记忆化搜索（DFS + Memoization），每个节点只计算一次：

```java
private int dfs(UserInterface u, Map<Integer, Integer> memo) {
    if (memo.containsKey(u.getId())) return memo.get(u.getId());
    int max = 1;
    for (UserInterface following : ((User) u).getFollowing().values()) {
        if (u.getAge() > following.getAge()) {
            max = Math.max(max, 1 + dfs(following, memo));
        }
    }
    memo.put(u.getId(), max);
    return max;
}
```

### 3.3 如何发现迭代中的变化

1. **对比接口文件**：每次新作业发布后，第一时间 `diff` `spec1/`、`spec2/`、`spec3/` 目录下的 `NetworkInterface.java`、`UserInterface.java`、`VideoInterface.java`，快速定位新增方法和修改的方法。
2. **关注异常类目录**：`exceptions/` 下的新增文件直接提示了新的异常场景（如 spec2 新增 `DuplicateMedalException` → 说明新增了勋章功能）。
3. **关注 JML 的 `assignable` 子句**：如果某个已有方法的 `assignable` 子句变多了，说明该方法在迭代中需要维护更多状态。

---

## 四、Bug 分析

### 4.1 `strictEquals` 实现不完整

**现象**：`User.strictEquals(UserInterface)` 仅比较 `id`（返回 `user.getId() == this.id`），未比较其余字段。

**影响**：pure 测试中的 `assertUsersUnchanged` 依赖 `strictEquals`，但实际只能检测"用户 id 是否被篡改"，无法检测其他属性的意外修改。

**修复**：在测试中改用 `UserSnapshot` 逐字段快照 + 逐字段断言，不依赖 `strictEquals`。

### 4.2 缓存未及时更新

**现象**：`addContribution` 时如果 `newValue` 降到低于 `maxContribution`（虽然在当前业务逻辑中贡献值只增不减，但若未来有退款逻辑），缓存的 `bestContributorId` 不会回退。

**教训**：缓存失效策略必须和所有写入路径对齐。

### 4.3 `recommendNthUp` 未排除已关注用户

**可能 bug**：如果实现忘记跳过 `user.isFollowing(candidate)`，会将已关注但高分的 UP 主推给用户。

**防御**：`assertBetterCountEqualsRankMinusOne` 中的遍历逻辑显式跳过了 `user.isFollowing(u)`，能够捕获此类 bug。

---

## 五、大模型在规格驱动开发中的应用

### 5.1 大模型的优势

1. **JML 翻译**：大模型能快速将冗长的 JML 规格翻译为自然语言，极大降低理解门槛。例如 `(\num_of int i; ... ) == rank - 1` 可以翻译为"恰好有 rank-1 个人排名在结果之前"。
2. **测试生成**：根据 JML 的 `requires`/`ensures`/`signals` 自动生成覆盖正常路径、异常路径、pure 属性的 JUnit 测试。
3. **代码骨架生成**：根据接口的 JML 规范快速生成方法框架（异常检查 → 状态修改 → 输出打印）。

### 5.2 大模型的局限性

1. **容易忽视性能**：大模型倾向于写出"最简单正确的实现"（如 `candidates.sort(...)`），而不会主动考虑使用 PriorityQueue 做 Top-K 优化或使用缓存避免重复计算。
2. **对容器选择的意识弱**：大模型可能默认使用 `ArrayList` 做线性查找而非 `HashMap`，在 $N$ 很大时导致 TLE。
3. **需要人工审查**：大模型生成的代码需要通过 JML 规格逐条比对，特别是异常优先级、pure 方法的 `assignable \nothing` 约束。

### 5.3 如何用大模型进行单元测试

1. **将 JML 规格粘贴给大模型**，要求它"阅读 JML 并生成覆盖所有 `signals` 异常和 `ensures` 后置条件的 Junit 测试"。
2. **增量迭代**：不要要求一次生成全部测试，而是逐个方法、逐类场景地要求大模型"增量修改"已有测试文件。
3. **利用大模型做代码审查**：将自己的实现和大模型的测试一起交给它，让它找出"测试数据没有覆盖到的分支"。


---

## 六、研讨课感悟

- 不得不说，我就是那个课上一节课没写出来上家 `JML` 的人。
- 题目用自然语言描述很简单：“给一个字符串，统计其中字符出现的次数并按词频由大到小排序，出现次数相同则按字典序排序，均按小写输出。如 "Hello World!" 就输出 "lodehw"”
- 然后我发现这玩意自然语言就两行，但换成代码可能就得十几行，再变成 `JML` 好像根本不是我能写出来的。统计词频、输出排序、确定字母出现次数和大小写......
- 不过我算是明白了，很多时候自然语言虽然准确性一般，但给出的信息量真的很大，再加上如果给个普适的样例，甚至基本不会出错。那确实是效率奇高的方式。或许和大模型沟通也是一个道理？

---

## 七、总结

本单元的收获可以浓缩为三点：

1. **JML 是代码的"法律条文"**——它精确、无歧义，既是实现的指南也是测试的依据。不过说实话，虽然说 `JML` 是“属于机器的语言”，但放在大模型上，可能本质上还是用更多、复杂的提示词让它生成结果。有时我感觉很多用自然语言能简单说明、大模型也能简单理解的东西，换成 `JML` 反而让人和机器都要看上半天才能懂。
2. **测试的质量取决于数据的质量**——空集合/零值数据的"通过"是假象，必须构造非平凡状态才能暴露 bug。
3. **性能优化是迭代的必修课**——从 $O(N^2)$ 到 $O(N \log N)$ 再到 $O(N \log K)$，选择合适的数据结构（HashMap、PriorityQueue、记忆化搜索）是避免 TLE 的关键。

---

*写于 2026 年 6 月，OO 第三单元结课之际。*
