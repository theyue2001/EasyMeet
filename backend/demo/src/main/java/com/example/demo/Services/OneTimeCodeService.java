// src/main/java/com/example/demo/OneTimeCodeService.java
package com.example.demo.Services;

import org.springframework.stereotype.Service;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class OneTimeCodeService {

    private static class Item { String jwt; Instant exp; }
    private final Map<String, Item> store = new ConcurrentHashMap<>();

    /** 發一次性 code（ttlSec 秒有效） */
    public String issue(String jwt, int ttlSec) {
        String code = UUID.randomUUID().toString().replace("-", "");
        Item it = new Item();
        it.jwt = jwt;
        it.exp = Instant.now().plusSeconds(ttlSec);
        store.put(code, it);
        return code;
    }

    /** 兌換並刪除（一次性） */
    public String consume(String code) {
        Item it = store.remove(code);
        if (it == null) return null;
        if (Instant.now().isAfter(it.exp)) return null;
        return it.jwt;
    }
}
