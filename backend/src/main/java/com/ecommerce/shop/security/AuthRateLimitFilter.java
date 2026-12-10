package com.ecommerce.shop.security;

import jakarta.servlet.*;
import jakarta.servlet.http.*;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import java.io.IOException;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicBoolean;

@Component @Order(Ordered.HIGHEST_PRECEDENCE+20)
public class AuthRateLimitFilter extends OncePerRequestFilter {
    private static final long WINDOW_MS=60_000;private static final int LIMIT=15;private static final int MAX_KEYS=10_000;
    private final ConcurrentMap<String,Window> attempts=new ConcurrentHashMap<>();
    @Override protected boolean shouldNotFilter(HttpServletRequest request){return !"POST".equalsIgnoreCase(request.getMethod())||!("/api/auth/login".equals(request.getRequestURI())||"/api/auth/register".equals(request.getRequestURI()));}
    @Override protected void doFilterInternal(HttpServletRequest request,HttpServletResponse response,FilterChain chain)throws ServletException,IOException{
        long now=System.currentTimeMillis();String ip=request.getRemoteAddr();AtomicBoolean allowed=new AtomicBoolean();
        attempts.compute(ip,(key,window)->{if(window==null||now-window.start>=WINDOW_MS)window=new Window(now);if(window.count<LIMIT){window.count++;allowed.set(true);}return window;});
        if(attempts.size()>MAX_KEYS)attempts.entrySet().removeIf(e->now-e.getValue().start>=WINDOW_MS);
        if(!allowed.get()){response.setStatus(429);response.setContentType("application/json");response.setCharacterEncoding("UTF-8");response.getWriter().write("{\"message\":\"Too many sign-in or registration attempts. Try again in a minute.\"}");return;}
        chain.doFilter(request,response);
    }
    private static final class Window {final long start;int count=0;Window(long start){this.start=start;}}
}
