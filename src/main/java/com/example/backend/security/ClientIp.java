package com.example.backend.security;

import jakarta.servlet.http.HttpServletRequest;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * 利用者の IP アドレス。front-end（proxy.ts）が CloudFront-Viewer-Address から取り出して X-Client-IP に入れて送る。
 * back-end には秘密ヘッダーを付けた front-end からしか届かないため、このヘッダーを信用できる
 * （doc-repo/02-architecture/system-architecture.md「利用者の IP アドレスの伝え方」）。
 */
public final class ClientIp {

    public static final String HEADER = "X-Client-IP";

    // IPv4・IPv6 に使われる文字だけ（DNS の名前解決をしないよう、形だけを確かめる）
    private static final Pattern IP_ADDRESS = Pattern.compile("[0-9A-Fa-f:.]{2,45}");

    private ClientIp() {
    }

    /**
     * ヘッダーがない・形がおかしいときは空。そのときは IP アドレスを使う処理を行わない
     * （送信元の front-end の IP を使うと、全員を同じ送信元として扱ってしまうため）
     */
    public static Optional<String> from(HttpServletRequest request) {
        String value = request.getHeader(HEADER);
        if (value == null) {
            return Optional.empty();
        }
        String ip = value.strip();
        return IP_ADDRESS.matcher(ip).matches() ? Optional.of(ip) : Optional.empty();
    }
}
