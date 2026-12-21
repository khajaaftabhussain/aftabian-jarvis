package com.example.feature.devmode.data

import com.example.feature.devmode.model.DsaDifficulty
import com.example.feature.devmode.model.DsaProblem
import com.example.feature.devmode.model.DsaTestCase
import com.example.feature.devmode.model.DsaTopic

object DsaProblemBank {

    val allProblems: List<DsaProblem> = listOf(
        // Arrays & Strings
        DsaProblem(
            id = "arr_two_sum",
            title = "Two Sum",
            topic = DsaTopic.ARRAYS_STRINGS,
            difficulty = DsaDifficulty.BEGINNER,
            statement = "Given an array of integers nums and an integer target, return indices of the two numbers such that they add up to target. Assume one valid solution exists and you cannot use the same element twice.",
            constraints = listOf("2 <= nums.length <= 10^4", "-10^9 <= nums[i], target <= 10^9", "Exactly one valid pair"),
            testCases = listOf(
                DsaTestCase("nums = [2, 7, 11, 15], target = 9", "[0, 1]", "2 + 7 = 9"),
                DsaTestCase("nums = [3, 2, 4], target = 6", "[1, 2]", "2 + 4 = 6")
            ),
            hints = listOf(
                "Brute force checks every pair in O(n^2).",
                "Store each seen number's index in a hash map so you can look up (target - current) in O(1)."
            ),
            timeComplexity = "O(n)",
            spaceComplexity = "O(n)",
            approachSummary = "Single-pass hash map lookup comparing complement values before inserting current value.",
            javaSolution = """
                import java.util.HashMap;
                import java.util.Map;

                class Solution {
                    public int[] twoSum(int[] nums, int target) {
                        Map<Integer, Integer> seen = new HashMap<>();
                        for (int i = 0; i < nums.length; i++) {
                            int need = target - nums[i];
                            if (seen.containsKey(need)) {
                                return new int[] { seen.get(need), i };
                            }
                            seen.put(nums[i], i);
                        }
                        return new int[0];
                    }
                }
            """.trimIndent(),
            pythonSolution = """
                def two_sum(nums: list[int], target: int) -> list[int]:
                    seen = {}
                    for i, n in enumerate(nums):
                        need = target - n
                        if need in seen:
                            return [seen[need], i]
                        seen[n] = i
                    return []
            """.trimIndent()
        ),
        DsaProblem(
            id = "arr_longest_substring",
            title = "Longest Substring Without Repeating Characters",
            topic = DsaTopic.ARRAYS_STRINGS,
            difficulty = DsaDifficulty.INTERMEDIATE,
            statement = "Given a string s, find the length of the longest substring without duplicate characters.",
            constraints = listOf("0 <= s.length <= 5 * 10^4", "s consists of English letters, digits, symbols and spaces"),
            testCases = listOf(
                DsaTestCase("s = \"abcabcbb\"", "3", "\"abc\" has length 3"),
                DsaTestCase("s = \"bbbbb\"", "1", "\"b\" has length 1")
            ),
            hints = listOf(
                "Use a sliding window [left, right].",
                "Track each character's last seen index so left jumps directly past duplicates."
            ),
            timeComplexity = "O(n)",
            spaceComplexity = "O(min(n, alphabet))",
            approachSummary = "Sliding window with a hash map of last seen character indices.",
            javaSolution = """
                import java.util.HashMap;
                import java.util.Map;

                class Solution {
                    public int lengthOfLongestSubstring(String s) {
                        Map<Character, Integer> last = new HashMap<>();
                        int left = 0, best = 0;
                        for (int right = 0; right < s.length(); right++) {
                            char c = s.charAt(right);
                            if (last.containsKey(c)) {
                                left = Math.max(left, last.get(c) + 1);
                            }
                            last.put(c, right);
                            best = Math.max(best, right - left + 1);
                        }
                        return best;
                    }
                }
            """.trimIndent(),
            pythonSolution = """
                def length_of_longest_substring(s: str) -> int:
                    last = {}
                    left = best = 0
                    for right, ch in enumerate(s):
                        if ch in last:
                            left = max(left, last[ch] + 1)
                        last[ch] = right
                        best = max(best, right - left + 1)
                    return best
            """.trimIndent()
        ),
        DsaProblem(
            id = "arr_min_window",
            title = "Minimum Window Substring",
            topic = DsaTopic.ARRAYS_STRINGS,
            difficulty = DsaDifficulty.ADVANCED,
            statement = "Given strings s and t, return the minimum window substring of s such that every character in t (including duplicates) is included in the window. Return empty string if none exists.",
            constraints = listOf("1 <= s.length, t.length <= 10^5"),
            testCases = listOf(
                DsaTestCase("s = \"ADOBECODEBANC\", t = \"ABC\"", "\"BANC\""),
                DsaTestCase("s = \"a\", t = \"aa\"", "\"\"")
            ),
            hints = listOf(
                "Count required character frequencies from t.",
                "Expand right until all required counts are satisfied, then contract left greedily."
            ),
            timeComplexity = "O(|s| + |t|)",
            spaceComplexity = "O(|alphabet|)",
            approachSummary = "Frequency-tracked sliding window counting how many distinct required chars are satisfied.",
            javaSolution = """
                import java.util.HashMap;
                import java.util.Map;

                class Solution {
                    public String minWindow(String s, String t) {
                        if (t.isEmpty() || s.length() < t.length()) return "";
                        Map<Character, Integer> need = new HashMap<>();
                        for (char c : t.toCharArray()) need.merge(c, 1, Integer::sum);
                        int formed = 0, required = need.size();
                        Map<Character, Integer> win = new HashMap<>();
                        int l = 0, bestLen = Integer.MAX_VALUE, bestStart = 0;
                        for (int r = 0; r < s.length(); r++) {
                            char c = s.charAt(r);
                            win.merge(c, 1, Integer::sum);
                            if (need.containsKey(c) && win.get(c).intValue() == need.get(c).intValue()) formed++;
                            while (l <= r && formed == required) {
                                if (r - l + 1 < bestLen) {
                                    bestLen = r - l + 1;
                                    bestStart = l;
                                }
                                char lc = s.charAt(l++);
                                win.put(lc, win.get(lc) - 1);
                                if (need.containsKey(lc) && win.get(lc) < need.get(lc)) formed--;
                            }
                        }
                        return bestLen == Integer.MAX_VALUE ? "" : s.substring(bestStart, bestStart + bestLen);
                    }
                }
            """.trimIndent(),
            pythonSolution = """
                from collections import Counter

                def min_window(s: str, t: str) -> str:
                    if not t or len(s) < len(t):
                        return ""
                    need = Counter(t)
                    win = {}
                    formed, required = 0, len(need)
                    l = 0
                    best = (float("inf"), 0)
                    for r, c in enumerate(s):
                        win[c] = win.get(c, 0) + 1
                        if c in need and win[c] == need[c]:
                            formed += 1
                        while l <= r and formed == required:
                            if r - l + 1 < best[0]:
                                best = (r - l + 1, l)
                            lc = s[l]
                            win[lc] -= 1
                            if lc in need and win[lc] < need[lc]:
                                formed -= 1
                            l += 1
                    return "" if best[0] == float("inf") else s[best[1]:best[1] + best[0]]
            """.trimIndent()
        ),
        // Linked Lists
        DsaProblem(
            id = "ll_reverse",
            title = "Reverse Linked List",
            topic = DsaTopic.LINKED_LISTS,
            difficulty = DsaDifficulty.BEGINNER,
            statement = "Given the head of a singly linked list, reverse the list iteratively and return the new head.",
            constraints = listOf("0 <= nodes <= 5000"),
            testCases = listOf(
                DsaTestCase("head = [1, 2, 3, 4, 5]", "[5, 4, 3, 2, 1]"),
                DsaTestCase("head = []", "[]")
            ),
            hints = listOf("Maintain three pointers: prev, curr, and next."),
            timeComplexity = "O(n)",
            spaceComplexity = "O(1)",
            approachSummary = "Rewire curr.next to prev while saving curr.next before advancing.",
            javaSolution = """
                class Solution {
                    public ListNode reverseList(ListNode head) {
                        ListNode prev = null, curr = head;
                        while (curr != null) {
                            ListNode next = curr.next;
                            curr.next = prev;
                            prev = curr;
                            curr = next;
                        }
                        return prev;
                    }
                }
            """.trimIndent(),
            pythonSolution = """
                def reverse_list(head):
                    prev, curr = None, head
                    while curr:
                        nxt = curr.next
                        curr.next = prev
                        prev = curr
                        curr = nxt
                    return prev
            """.trimIndent()
        ),
        // Stacks & Queues
        DsaProblem(
            id = "sq_valid_parens",
            title = "Valid Parentheses",
            topic = DsaTopic.STACKS_QUEUES,
            difficulty = DsaDifficulty.BEGINNER,
            statement = "Given a string containing '(', ')', '{', '}', '[' and ']', determine if the brackets are closed in the correct matching order.",
            constraints = listOf("1 <= s.length <= 10^4"),
            testCases = listOf(
                DsaTestCase("s = \"()[]{}\"", "true"),
                DsaTestCase("s = \"(]\"", "false")
            ),
            hints = listOf("Push expected closing brackets (or opening brackets) onto a stack."),
            timeComplexity = "O(n)",
            spaceComplexity = "O(n)",
            approachSummary = "LIFO stack matching every closing bracket against the most recent unclosed opening bracket.",
            javaSolution = """
                import java.util.ArrayDeque;
                import java.util.Deque;

                class Solution {
                    public boolean isValid(String s) {
                        Deque<Character> stack = new ArrayDeque<>();
                        for (char c : s.toCharArray()) {
                            if (c == '(') stack.push(')');
                            else if (c == '{') stack.push('}');
                            else if (c == '[') stack.push(']');
                            else if (stack.isEmpty() || stack.pop() != c) return false;
                        }
                        return stack.isEmpty();
                    }
                }
            """.trimIndent(),
            pythonSolution = """
                def is_valid(s: str) -> bool:
                    pairs = {')': '(', ']': '[', '}': '{'}
                    stack = []
                    for ch in s:
                        if ch in pairs:
                            if not stack or stack.pop() != pairs[ch]:
                                return False
                        else:
                            stack.append(ch)
                    return not stack
            """.trimIndent()
        ),
        // Trees & Graphs
        DsaProblem(
            id = "tg_num_islands",
            title = "Number of Islands",
            topic = DsaTopic.TREES_GRAPHS,
            difficulty = DsaDifficulty.INTERMEDIATE,
            statement = "Given an m x n 2D grid of '1's (land) and '0's (water), return the number of connected islands (4-directional).",
            constraints = listOf("1 <= m, n <= 300"),
            testCases = listOf(
                DsaTestCase("grid = 4x5 land cluster", "1"),
                DsaTestCase("grid = 3 separated land cells", "3")
            ),
            hints = listOf("Whenever you hit unvisited '1', increment count and flood-fill via DFS/BFS."),
            timeComplexity = "O(m * n)",
            spaceComplexity = "O(m * n) worst-case recursion/queue",
            approachSummary = "Grid graph traversal marking each visited land cell as water.",
            javaSolution = """
                class Solution {
                    public int numIslands(char[][] grid) {
                        int count = 0;
                        for (int r = 0; r < grid.length; r++) {
                            for (int c = 0; c < grid[0].length; c++) {
                                if (grid[r][c] == '1') {
                                    count++;
                                    dfs(grid, r, c);
                                }
                            }
                        }
                        return count;
                    }
                    private void dfs(char[][] g, int r, int c) {
                        if (r < 0 || c < 0 || r >= g.length || c >= g[0].length || g[r][c] != '1') return;
                        g[r][c] = '0';
                        dfs(g, r + 1, c); dfs(g, r - 1, c);
                        dfs(g, r, c + 1); dfs(g, r, c - 1);
                    }
                }
            """.trimIndent(),
            pythonSolution = """
                def num_islands(grid: list[list[str]]) -> int:
                    rows, cols = len(grid), len(grid[0])
                    def dfs(r, c):
                        if r < 0 or c < 0 or r >= rows or c >= cols or grid[r][c] != '1':
                            return
                        grid[r][c] = '0'
                        dfs(r + 1, c); dfs(r - 1, c)
                        dfs(r, c + 1); dfs(r, c - 1)
                    count = 0
                    for r in range(rows):
                        for c in range(cols):
                            if grid[r][c] == '1':
                                count += 1
                                dfs(r, c)
                    return count
            """.trimIndent()
        ),
        // Sorting & Searching
        DsaProblem(
            id = "ss_binary_search",
            title = "Search in Rotated Sorted Array",
            topic = DsaTopic.SORTING_SEARCHING,
            difficulty = DsaDifficulty.INTERMEDIATE,
            statement = "An ascending array of distinct integers was rotated at an unknown pivot. Find target's index in O(log n) time, or return -1.",
            constraints = listOf("1 <= nums.length <= 5000", "All values unique"),
            testCases = listOf(
                DsaTestCase("nums = [4,5,6,7,0,1,2], target = 0", "4"),
                DsaTestCase("nums = [4,5,6,7,0,1,2], target = 3", "-1")
            ),
            hints = listOf("At least one half [lo..mid] or [mid..hi] is strictly sorted."),
            timeComplexity = "O(log n)",
            spaceComplexity = "O(1)",
            approachSummary = "Modified binary search checking which half is sorted before narrowing bounds.",
            javaSolution = """
                class Solution {
                    public int search(int[] nums, int target) {
                        int lo = 0, hi = nums.length - 1;
                        while (lo <= hi) {
                            int mid = lo + (hi - lo) / 2;
                            if (nums[mid] == target) return mid;
                            if (nums[lo] <= nums[mid]) {
                                if (nums[lo] <= target && target < nums[mid]) hi = mid - 1;
                                else lo = mid + 1;
                            } else {
                                if (nums[mid] < target && target <= nums[hi]) lo = mid + 1;
                                else hi = mid - 1;
                            }
                        }
                        return -1;
                    }
                }
            """.trimIndent(),
            pythonSolution = """
                def search(nums: list[int], target: int) -> int:
                    lo, hi = 0, len(nums) - 1
                    while lo <= hi:
                        mid = (lo + hi) // 2
                        if nums[mid] == target:
                            return mid
                        if nums[lo] <= nums[mid]:
                            if nums[lo] <= target < nums[mid]:
                                hi = mid - 1
                            else:
                                lo = mid + 1
                        else:
                            if nums[mid] < target <= nums[hi]:
                                lo = mid + 1
                            else:
                                hi = mid - 1
                    return -1
            """.trimIndent()
        ),
        // Recursion & Backtracking
        DsaProblem(
            id = "rb_subsets",
            title = "Subsets (Power Set)",
            topic = DsaTopic.RECURSION_BACKTRACKING,
            difficulty = DsaDifficulty.INTERMEDIATE,
            statement = "Given an integer array nums of unique elements, return all possible subsets (the power set) without duplicates.",
            constraints = listOf("1 <= nums.length <= 10"),
            testCases = listOf(
                DsaTestCase("nums = [1, 2, 3]", "[[], [1], [2], [3], [1,2], [1,3], [2,3], [1,2,3]]")
            ),
            hints = listOf("At each index, choose either to include nums[i] or skip it, backtracking after exploring."),
            timeComplexity = "O(n * 2^n)",
            spaceComplexity = "O(n) recursion stack (excluding output)",
            approachSummary = "Backtracking DFS building subsets incrementally and copying on each visit.",
            javaSolution = """
                import java.util.ArrayList;
                import java.util.List;

                class Solution {
                    public List<List<Integer>> subsets(int[] nums) {
                        List<List<Integer>> res = new ArrayList<>();
                        backtrack(nums, 0, new ArrayList<>(), res);
                        return res;
                    }
                    private void backtrack(int[] nums, int idx, List<Integer> path, List<List<Integer>> res) {
                        res.add(new ArrayList<>(path));
                        for (int i = idx; i < nums.length; i++) {
                            path.add(nums[i]);
                            backtrack(nums, i + 1, path, res);
                            path.remove(path.size() - 1);
                        }
                    }
                }
            """.trimIndent(),
            pythonSolution = """
                def subsets(nums: list[int]) -> list[list[int]]:
                    res, path = [], []
                    def backtrack(idx):
                        res.append(path.copy())
                        for i in range(idx, len(nums)):
                            path.append(nums[i])
                            backtrack(i + 1)
                            path.pop()
                    backtrack(0)
                    return res
            """.trimIndent()
        ),
        // Dynamic Programming
        DsaProblem(
            id = "dp_coin_change",
            title = "Coin Change",
            topic = DsaTopic.DYNAMIC_PROGRAMMING,
            difficulty = DsaDifficulty.INTERMEDIATE,
            statement = "Given coins of different denominations and a total amount, return the fewest number of coins needed to make up that amount, or -1 if impossible.",
            constraints = listOf("1 <= coins.length <= 12", "0 <= amount <= 10^4"),
            testCases = listOf(
                DsaTestCase("coins = [1, 2, 5], amount = 11", "3", "5 + 5 + 1"),
                DsaTestCase("coins = [2], amount = 3", "-1")
            ),
            hints = listOf("Define dp[a] = min coins to reach amount a, initialized to amount + 1."),
            timeComplexity = "O(amount * coins.length)",
            spaceComplexity = "O(amount)",
            approachSummary = "Bottom-up 1D unbounded knapsack DP relaxing each reachable sum.",
            javaSolution = """
                import java.util.Arrays;

                class Solution {
                    public int coinChange(int[] coins, int amount) {
                        int max = amount + 1;
                        int[] dp = new int[amount + 1];
                        Arrays.fill(dp, max);
                        dp[0] = 0;
                        for (int a = 1; a <= amount; a++) {
                            for (int c : coins) {
                                if (a - c >= 0) dp[a] = Math.min(dp[a], dp[a - c] + 1);
                            }
                        }
                        return dp[amount] > amount ? -1 : dp[amount];
                    }
                }
            """.trimIndent(),
            pythonSolution = """
                def coin_change(coins: list[int], amount: int) -> int:
                    dp = [amount + 1] * (amount + 1)
                    dp[0] = 0
                    for a in range(1, amount + 1):
                        for c in coins:
                            if a - c >= 0:
                                dp[a] = min(dp[a], dp[a - c] + 1)
                    return -1 if dp[amount] > amount else dp[amount]
            """.trimIndent()
        ),
        // Complexity
        DsaProblem(
            id = "cmp_amortized",
            title = "Analyze Dynamic Array Resize Cost",
            topic = DsaTopic.COMPLEXITY,
            difficulty = DsaDifficulty.ADVANCED,
            statement = "Explain why appending n elements to a dynamic array (ArrayList / Python list) that doubles capacity on overflow achieves O(1) amortized time per append.",
            constraints = listOf("Capacity starts at 1 and doubles (1, 2, 4, 8, ...)"),
            testCases = listOf(
                DsaTestCase("n = 16 appends", "Total copies <= 15", "Geometric sum 1 + 2 + 4 + 8 = 15 < n")
            ),
            hints = listOf("Sum the geometric series of copy costs across all doublings up to n."),
            timeComplexity = "O(1) amortized, O(n) worst-case single append",
            spaceComplexity = "O(n)",
            approachSummary = "Aggregate analysis: total work for n appends is n inserts + <= n copies = O(n), so average per append is O(1).",
            javaSolution = """
                // ArrayList grows capacity by ~1.5x to keep amortized append O(1).
                import java.util.ArrayList;

                class Demo {
                    public static int totalCopyWork(int n) {
                        int cap = 1, copies = 0;
                        for (int i = 0; i < n; i++) {
                            if (i == cap) {
                                copies += cap; // elements copied on resize
                                cap *= 2;
                            }
                        }
                        return copies;
                    }
                }
            """.trimIndent(),
            pythonSolution = """
                def total_copy_work(n: int) -> int:
                    cap, copies = 1, 0
                    for i in range(n):
                        if i == cap:
                            copies += cap
                            cap *= 2
                    return copies  # Always < n -> O(1) amortized append
            """.trimIndent()
        )
    )

    fun filter(topic: DsaTopic?, difficulty: DsaDifficulty?): List<DsaProblem> =
        allProblems.filter { p ->
            (topic == null || p.topic == topic) &&
                (difficulty == null || p.difficulty == difficulty)
        }
}
