package com.proyecto.security;

import jakarta.servlet.*;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.util.*;
import org.springframework.web.filter.OncePerRequestFilter;

public final class FiltroLimiteSolicitudes extends OncePerRequestFilter {
    private record Ventana(long vence, int cantidad) {}
    private final Map<String,Ventana> ventanas = new HashMap<>();
    private final int loginMax, apiMax;
    private final long ventanaMs;
    private final java.util.function.LongSupplier reloj;

    public FiltroLimiteSolicitudes(int loginMax, int apiMax, long ventanaMs) {
        this(loginMax, apiMax, ventanaMs, System::currentTimeMillis);
    }

    public FiltroLimiteSolicitudes(int loginMax, int apiMax, long ventanaMs, java.util.function.LongSupplier reloj) {
        if (loginMax < 1 || apiMax < 1 || ventanaMs < 1) throw new IllegalArgumentException("Limites invalidos");
        this.loginMax=loginMax; this.apiMax=apiMax; this.ventanaMs=ventanaMs; this.reloj=reloj;
    }

    public synchronized boolean admitir(String clave, int limite) {
        long ahora=reloj.getAsLong();
        ventanas.entrySet().removeIf(e -> e.getValue().vence() <= ahora);
        Ventana actual=ventanas.get(clave);
        if (actual == null) {
            if (ventanas.size() >= 10000) return false;
            ventanas.put(clave,new Ventana(ahora+ventanaMs,1)); return true;
        }
        if (actual.cantidad() >= limite) return false;
        ventanas.put(clave,new Ventana(actual.vence(),actual.cantidad()+1)); return true;
    }

    @Override protected void doFilterInternal(HttpServletRequest req,HttpServletResponse res,FilterChain chain)
            throws ServletException,IOException {
        String path=req.getRequestURI();
        if (!path.startsWith(req.getContextPath()+"/api/") || "OPTIONS".equals(req.getMethod())) {
            chain.doFilter(req,res); return;
        }
        String auth=req.getHeader("Authorization");
        boolean login=path.endsWith("/auth/login") || (auth!=null && auth.regionMatches(true,0,"Basic ",0,6));
        String ip=req.getRemoteAddr();
        if (!admitir("api:"+ip,apiMax) || (login && !admitir("login:"+ip,loginMax))) {
            res.setStatus(429); res.setHeader("Retry-After",Long.toString(Math.max(1,(ventanaMs+999)/1000)));
            res.setContentType("application/json;charset=UTF-8");
            res.getWriter().write("{\"mensaje\":\"Demasiadas solicitudes. Intente mas tarde.\",\"datos\":null}");
            return;
        }
        chain.doFilter(req,res);
    }
}