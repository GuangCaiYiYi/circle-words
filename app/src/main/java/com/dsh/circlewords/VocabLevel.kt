package com.dsh.circlewords

/**
 * 词汇水平。tag 为 null 表示沿用当前“初中难度 + 自动放宽”的规则；
 * 其他水平优先挑对应考试词表中的词，不够 12 个时用相邻难度的词补齐。
 */
enum class VocabLevel(val label: String, val tag: String?) {
    JUNIOR("初中（中考）", null),
    SENIOR("高中（高考）", "gk"),
    CET4("四级（CET-4）", "cet4"),
    CET6("六级（CET-6）", "cet6")
}
