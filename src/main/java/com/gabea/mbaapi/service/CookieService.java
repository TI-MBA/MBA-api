//package com.gabea.mbaapi.service;
//
//import javax.servlet.http.Cookie;
//import javax.servlet.http.HttpServletRequest;
//import javax.servlet.http.HttpServletResponse;
//import java.util.Arrays;
//import java.util.Optional;
//
//public class CookieService {
//    public static void setCookie(String key, String value, HttpServletResponse response) {
//        Cookie cookie = new Cookie(key, value);
//        cookie.setMaxAge(60*60);
//        response.addCookie(cookie);
//    }
//
//    public static String getCookie(HttpServletRequest request, String key) {
//        return Optional.ofNullable(request.getCookies())
//                .flatMap(cookies -> Arrays.stream(cookies)
//                        .filter(cookie -> key.equals(cookie.getName()))
//                        .findAny())
//                        .map(Cookie::getValue)
//                        .orElse(null);
//    }
//}
