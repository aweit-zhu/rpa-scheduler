package com.aweit.rpa.supplier;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.util.HtmlUtils;

import com.aweit.rpa.config.RpaProperties;

/**
 * 模擬的「示範零件供應商」網站，讓機器人有一個真的可以登入、點擊、下載的對象。
 * 正式情境裡，這會是客戶的供應商、銀行、政府網站等外部系統。
 */
@RestController
@RequestMapping("/supplier")
public class SupplierPortalController {

    static final String USERNAME = "demo";
    static final String PASSWORD = "demo1234";
    private static final String SESSION_COOKIE = "SUPPLIER_SESSION";
    private static final DateTimeFormatter DATE = DateTimeFormatter.ISO_LOCAL_DATE;

    private final Set<String> sessions = ConcurrentHashMap.newKeySet();
    private final SupplierOrderGenerator generator;
    private final RpaProperties properties;

    public SupplierPortalController(SupplierOrderGenerator generator, RpaProperties properties) {
        this.generator = generator;
        this.properties = properties;
    }

    @GetMapping({ "", "/" })
    public ResponseEntity<Void> home() {
        return redirect("/supplier/login");
    }

    @GetMapping(value = "/login", produces = MediaType.TEXT_HTML_VALUE + ";charset=UTF-8")
    public String loginPage(@RequestParam(required = false) String error) {
        String alert = error == null ? "" : "<p class=\"error\" id=\"login-error\">帳號或密碼錯誤，請重新輸入。</p>";
        return page("登入", """
                <form class="card login" method="post" action="/supplier/login">
                  <h2>供應商入口網登入</h2>
                  %s
                  <label>帳號<input id="username" name="username" autocomplete="username"></label>
                  <label>密碼<input id="password" name="password" type="password" autocomplete="current-password"></label>
                  <button id="login" type="submit">登入</button>
                  <p class="hint">示範帳號：demo／demo1234</p>
                </form>
                """.formatted(alert));
    }

    @PostMapping("/login")
    public ResponseEntity<Void> login(@RequestParam String username, @RequestParam String password) {
        if (!USERNAME.equals(username) || !PASSWORD.equals(password)) {
            return redirect("/supplier/login?error");
        }
        String token = UUID.randomUUID().toString();
        sessions.add(token);
        ResponseCookie cookie = ResponseCookie.from(SESSION_COOKIE, token).path("/supplier").httpOnly(true).build();
        return ResponseEntity.status(HttpStatus.FOUND)
                .header(HttpHeaders.SET_COOKIE, cookie.toString())
                .header(HttpHeaders.LOCATION, "/supplier/orders")
                .build();
    }

    @GetMapping(value = "/orders", produces = MediaType.TEXT_HTML_VALUE + ";charset=UTF-8")
    public ResponseEntity<String> ordersPage(@CookieValue(name = SESSION_COOKIE, required = false) String token) {
        if (!isLoggedIn(token)) {
            return ResponseEntity.status(HttpStatus.FOUND).header(HttpHeaders.LOCATION, "/supplier/login").build();
        }
        LocalDate today = LocalDate.now(properties.zone());
        List<SupplierOrderGenerator.Order> orders = generator.ordersOf(today);
        String rows = orders.stream().map(o -> """
                <tr><td>%s</td><td>%s</td><td>%d</td><td class="num">%,d</td><td>%s</td></tr>"""
                .formatted(o.orderNo(), HtmlUtils.htmlEscape(o.item()), o.quantity(), o.amount().longValue(),
                        o.dueDate().format(DATE)))
                .collect(Collectors.joining("\n"));
        return ResponseEntity.ok(page("今日訂單", """
                <div class="card">
                  <div class="bar">
                    <h2>今日訂單（%s）<small>共 <span id="order-count">%d</span> 筆</small></h2>
                    <a id="download-csv" class="button" href="/supplier/orders.csv">下載 CSV</a>
                  </div>
                  <table id="orders">
                    <thead><tr><th>訂單編號</th><th>品項</th><th>數量</th><th>金額</th><th>交期</th></tr></thead>
                    <tbody>%s</tbody>
                  </table>
                </div>
                """.formatted(today.format(DATE), orders.size(), rows)));
    }

    @GetMapping("/orders.csv")
    public ResponseEntity<byte[]> ordersCsv(@CookieValue(name = SESSION_COOKIE, required = false) String token) {
        if (!isLoggedIn(token)) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        LocalDate today = LocalDate.now(properties.zone());
        StringBuilder csv = new StringBuilder("﻿訂單編號,訂單日期,品項,數量,金額,交期\n");
        for (SupplierOrderGenerator.Order o : generator.ordersOf(today)) {
            csv.append(String.join(",", o.orderNo(), o.orderDate().format(DATE), o.item(),
                    String.valueOf(o.quantity()), o.amount().toPlainString(), o.dueDate().format(DATE)))
                    .append('\n');
        }
        String filename = "orders-%s.csv".formatted(today.format(DateTimeFormatter.BASIC_ISO_DATE));
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                .contentType(new MediaType("text", "csv", StandardCharsets.UTF_8))
                .body(csv.toString().getBytes(StandardCharsets.UTF_8));
    }

    private boolean isLoggedIn(String token) {
        return token != null && sessions.contains(token);
    }

    private static ResponseEntity<Void> redirect(String location) {
        return ResponseEntity.status(HttpStatus.FOUND).header(HttpHeaders.LOCATION, location).build();
    }

    private static String page(String title, String body) {
        return """
                <!doctype html>
                <html lang="zh-Hant"><head><meta charset="utf-8">
                <meta name="viewport" content="width=device-width, initial-scale=1">
                <title>%s｜示範零件供應商入口網</title>
                <style>
                  body{margin:0;font-family:"Noto Sans TC","Microsoft JhengHei",sans-serif;background:#eef1f5;color:#1d2733}
                  header{background:#1f3b5c;color:#fff;padding:14px 24px;font-weight:700;letter-spacing:.05em}
                  header small{font-weight:400;opacity:.7;margin-left:8px}
                  main{max-width:880px;margin:32px auto;padding:0 16px}
                  .card{background:#fff;border-radius:10px;padding:24px;box-shadow:0 2px 10px rgba(0,0,0,.06)}
                  .login{max-width:360px;margin:40px auto;display:grid;gap:14px}
                  h2{margin:0 0 4px;font-size:20px} h2 small{font-size:14px;font-weight:400;color:#5b6775;margin-left:8px}
                  label{display:grid;gap:4px;font-size:14px}
                  input{font:inherit;padding:9px 10px;border:1px solid #c5ccd6;border-radius:6px}
                  button,.button{font:inherit;background:#e0702b;color:#fff;border:0;border-radius:6px;padding:10px 16px;cursor:pointer;text-decoration:none;display:inline-block}
                  .error{color:#b42318;background:#fdecea;padding:8px 10px;border-radius:6px;margin:0}
                  .hint{color:#5b6775;font-size:13px;margin:0}
                  .bar{display:flex;justify-content:space-between;align-items:center;gap:12px;margin-bottom:16px;flex-wrap:wrap}
                  table{width:100%%;border-collapse:collapse;font-size:14px}
                  th,td{text-align:left;padding:9px 8px;border-bottom:1px solid #e3e7ec} th{background:#f5f7fa}
                  .num{text-align:right}
                </style></head>
                <body><header>示範零件供應商入口網<small>DEMO SUPPLIER PORTAL｜虛構網站</small></header>
                <main>%s</main></body></html>
                """.formatted(title, body);
    }
}
