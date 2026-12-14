package com.example.backend.entity;

/** ゲーム・ツールの「よくある質問」の1問（contents.faq の JSON の配列の要素） */
public record FaqItem(String question, String answer) {
}
