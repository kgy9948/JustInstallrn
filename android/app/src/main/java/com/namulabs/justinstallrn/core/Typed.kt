// 손으로 쳐야 하는 칸: 붙여 넣기 · 끌어다 놓기 · 자동 완성 · 키보드의 클립보드가 한꺼번에 넣는 글을 받지 않음
package com.namulabs.justinstallrn.core

object Typed {
    /** 한 번에 들어온 글. 한글을 짜 맞추는 동안에는 마지막 글자만 바뀌므로 한두 글자로 보임 */
    fun added(old: String, new: String): String {
        val head = old.commonPrefixWith(new).length; val tail = minOf(old.length, new.length).minus(head).let { m -> (0 until m).takeWhile { old[old.length - 1 - it] == new[new.length - 1 - it] }.size }
        return new.substring(head, new.length - tail)
    }
    /** 낱말 하나까지(키보드의 추천 낱말 · 밀어서 쓰기)만 받음. 띄어쓰기가 가운데 든 글이나 긴 글은 친 것이 아님 */
    fun ok(old: String, new: String): Boolean = added(old, new).let { it.length <= 6 && ' ' !in it.trim() }
}
