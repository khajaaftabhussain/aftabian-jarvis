package com.example.feature.devmode.model

import androidx.compose.runtime.Immutable

enum class CodeLanguage(
    val id: String,
    val displayName: String,
    val shortLabel: String,
    val extension: String,
    val starterTemplate: String
) {
    JAVA(
        id = "java",
        displayName = "Java",
        shortLabel = "Java",
        extension = ".java",
        starterTemplate = """
            public class Main {
                public static void main(String[] args) {
                    int[] nums = {2, 7, 11, 15};
                    int target = 9;
                    System.out.println("Pair sum target: " + target);
                }
            }
        """.trimIndent()
    ),
    PYTHON(
        id = "python",
        displayName = "Python",
        shortLabel = "Py",
        extension = ".py",
        starterTemplate = """
            def two_sum(nums, target):
                seen = {}
                for i, n in enumerate(nums):
                    diff = target - n
                    if diff in seen:
                        return [seen[diff], i]
                    seen[n] = i
                return []

            print(two_sum([2, 7, 11, 15], 9))
        """.trimIndent()
    ),
    CPP(
        id = "cpp",
        displayName = "C++",
        shortLabel = "C++",
        extension = ".cpp",
        starterTemplate = """
            #include <iostream>
            #include <vector>
            using namespace std;

            int main() {
                vector<int> nums = {2, 7, 11, 15};
                cout << "Size: " << nums.size() << endl;
                return 0;
            }
        """.trimIndent()
    ),
    KOTLIN(
        id = "kotlin",
        displayName = "Kotlin",
        shortLabel = "Kt",
        extension = ".kt",
        starterTemplate = """
            fun twoSum(nums: IntArray, target: Int): IntArray {
                val seen = mutableMapOf<Int, Int>()
                nums.forEachIndexed { index, value ->
                    val need = target - value
                    seen[need]?.let { return intArrayOf(it, index) }
                    seen[value] = index
                }
                return intArrayOf()
            }

            fun main() {
                println(twoSum(intArrayOf(2, 7, 11, 15), 9).contentToString())
            }
        """.trimIndent()
    ),
    JAVASCRIPT(
        id = "javascript",
        displayName = "JavaScript",
        shortLabel = "JS",
        extension = ".js",
        starterTemplate = """
            function twoSum(nums, target) {
              const seen = new Map();
              for (let i = 0; i < nums.length; i++) {
                const need = target - nums[i];
                if (seen.has(need)) return [seen.get(need), i];
                seen.set(nums[i], i);
              }
              return [];
            }

            console.log(twoSum([2, 7, 11, 15], 9));
        """.trimIndent()
    );

    companion object {
        fun fromId(raw: String?): CodeLanguage =
            entries.firstOrNull { it.id == raw } ?: KOTLIN
    }
}

enum class DevToolTab(val id: String, val label: String, val shortLabel: String) {
    ASSISTANT("assistant", "Code Assistant", "Assist"),
    EXPLAINER("explainer", "Code Explainer", "Explain"),
    DEBUGGER("debugger", "Debugging", "Debug"),
    CONVERTER("converter", "Converter", "Convert"),
    DSA("dsa", "DSA Practice", "DSA"),
    RESEARCH("research", "Tech Research", "Research")
}

enum class DsaTopic(val label: String) {
    ARRAYS_STRINGS("Arrays & Strings"),
    LINKED_LISTS("Linked Lists"),
    STACKS_QUEUES("Stacks & Queues"),
    TREES_GRAPHS("Trees & Graphs"),
    SORTING_SEARCHING("Sorting & Searching"),
    RECURSION_BACKTRACKING("Recursion & Backtracking"),
    DYNAMIC_PROGRAMMING("Dynamic Programming"),
    COMPLEXITY("Time & Space Complexity")
}

enum class DsaDifficulty(val label: String) {
    BEGINNER("Beginner"),
    INTERMEDIATE("Intermediate"),
    ADVANCED("Advanced")
}

@Immutable
data class DsaTestCase(
    val input: String,
    val expectedOutput: String,
    val explanation: String = ""
)

@Immutable
data class DsaProblem(
    val id: String,
    val title: String,
    val topic: DsaTopic,
    val difficulty: DsaDifficulty,
    val statement: String,
    val constraints: List<String>,
    val testCases: List<DsaTestCase>,
    val hints: List<String>,
    val timeComplexity: String,
    val spaceComplexity: String,
    val javaSolution: String,
    val pythonSolution: String,
    val approachSummary: String
)

enum class EditorPanelTab(val label: String) {
    OUTPUT("Output"),
    INPUT("Input"),
    ERROR("Errors")
}

sealed interface DevAiState {
    data object Idle : DevAiState
    data object Loading : DevAiState
    data class Streaming(val text: String, val label: String = "Generating...") : DevAiState
    data class Success(
        val text: String,
        val modelUsed: String,
        val isSimulatedTrace: Boolean = false
    ) : DevAiState
    data class Error(val message: String) : DevAiState
}
