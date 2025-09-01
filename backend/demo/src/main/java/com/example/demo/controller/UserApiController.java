package com.example.demo.controller;

//匯入 HttpStatus，它定義了所有常見的 HTTP 狀態碼
//（例如 200 OK、401 Unauthorized、404 Not Found…），讓你在回應時不需要寫死數字，而是用語意化的表示方式。
import org.springframework.http.HttpStatus;

//匯入 ResponseEntity 類別，用來包裝 HTTP 回應，你可以在裡面設定狀態碼、回傳的資料、header 等。
import org.springframework.http.ResponseEntity;

//匯入 @GetMapping 註解，讓你標示某個方法是處理 HTTP GET 請求的。
import org.springframework.web.bind.annotation.GetMapping;

//匯入 @RestController 註解，代表這個類別是 REST API 控制器
//（回傳 JSON 資料，而不是畫面 HTML）。
import org.springframework.web.bind.annotation.RestController;

//匯入 HttpServletRequest 類別，這是每個來自前端的請求物件，裡面包含：
//請求的路徑、參數、header…
//也可以在裡面設定或讀取自訂屬性（像是你傳進去的 claims）
import jakarta.servlet.http.HttpServletRequest;


//匯入 URLEncoder，可以把中文字（例如使用者名稱）轉換為網址安全的格式，例如：
//"小明" ➝ "小明"（原始） ➝ %E5%B0%8F%E6%98%8E（編碼後）
import java.net.URLEncoder;
//匯入 Java 內建的標準編碼格式（如 UTF-8），這裡用在 URLEncoder.encode() 時指定要用哪種編碼方式。
import java.nio.charset.StandardCharsets;

//匯入 Map 與 HashMap：
//Map 是介面，用來儲存鍵值對。
//HashMap 是一種實作類別，支援快速查找、插入、刪除。
//這裡用來組裝一個回傳給前端的使用者資訊物件。
import java.util.HashMap;
import java.util.Map;

@RestController
public class UserApiController {

    @GetMapping("/api/user-info")
    //從 HttpServletRequest 取得登入者的資訊（通常是 JWT claim）
    public ResponseEntity<?> getUserInfo(HttpServletRequest request) {
        //claimsAttr 是在登入驗證後，你的後端（例如 JWT filter）放進來的使用者資料
        Object claimsAttr = request.getAttribute("claims");
        if (!(claimsAttr instanceof Map)) {
            //如果找不到合法的使用者資訊，回傳 401 Unauthorized
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        //從 claims 中取出登入使用者資訊
        Map<String, Object> claims = (Map<String, Object>) claimsAttr;

        String name = (String) claims.getOrDefault("name", "使用者");
        String email = (String) claims.get("email");
        String picture = (String) claims.get("picture");

        // 如果 picture 為空，使用 UI Avatars 建立預設頭像(自動產生頭像)
        if (picture == null || picture.trim().isEmpty()) {
            String encodedName = URLEncoder.encode(name, StandardCharsets.UTF_8);
            picture = "https://ui-avatars.com/api/?name=" + encodedName + "&background=0D8ABC&color=fff";
        }

        //建立使用者資訊的回應物件
        Map<String, Object> userInfo = new HashMap<>();
        userInfo.put("name", name);
        userInfo.put("email", email);
        userInfo.put("picture", picture);

        return ResponseEntity.ok(userInfo);
    }
}
