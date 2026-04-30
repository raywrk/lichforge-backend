//package wrathbrasil.infra.security;
//
//import jakarta.servlet.FilterChain;
//import jakarta.servlet.ServletException;
//import jakarta.servlet.http.HttpServletRequest;
//import jakarta.servlet.http.HttpServletResponse;
//import org.springframework.stereotype.Component;
//import org.springframework.web.filter.OncePerRequestFilter;
//
//import java.io.IOException;
//import java.util.Map;
//import java.util.concurrent.ConcurrentHashMap;
//import java.util.concurrent.locks.ReentrantLock;
//
//@Component
//public class ConcurrentRequestFilter extends OncePerRequestFilter {
//
//    private final Map<String, ReentrantLock> locks = new ConcurrentHashMap<>();
//
//    @Override
//    protected void doFilterInternal(HttpServletRequest request,
//                                    HttpServletResponse response,
//                                    FilterChain filterChain)
//            throws ServletException, IOException {
//
//        String token = recoverToken(request);
//
//        if (token == null) {
//            filterChain.doFilter(request, response);
//            return;
//        }
//
//        String key = token + ":" + request.getMethod() + ":" + request.getRequestURI();
//
//        ReentrantLock lock = locks.computeIfAbsent(key, t -> new ReentrantLock());
//
//        if (!lock.tryLock()) {
//            response.setStatus(429);
//            response.getWriter().write("Já existe uma requisição em andamento para este endpoint.");
//            return;
//        }
//
//        try {
//            filterChain.doFilter(request, response);
//        } finally {
//            lock.unlock();
//
//            // remove só se ninguém mais estiver usando
//            if (!lock.isLocked() && !lock.hasQueuedThreads()) {
//                locks.remove(key, lock);
//            }
//        }
//    }
//
//    private String recoverToken(HttpServletRequest request){
//        var authHeader = request.getHeader("Authorization");
//        if(authHeader == null) return null;
//        return authHeader.replace("Bearer ", "");
//    }
//}
//
////@Component
////public class ConcurrentRequestFilter extends OncePerRequestFilter {
////
////    private final Map<String, ReentrantLock> locks = new ConcurrentHashMap<>();
////
////    @Override
////    protected void doFilterInternal(HttpServletRequest request,
////                                    HttpServletResponse response,
////                                    FilterChain filterChain)
////            throws ServletException, IOException {
////
////        String token = recoverToken(request);
////
////        if (token == null) {
////            filterChain.doFilter(request, response);
////            return;
////        }
////
////        ReentrantLock lock = locks.computeIfAbsent(token, t -> new ReentrantLock());
////
////        if (!lock.tryLock()) {
////            response.setStatus(429);
////            response.getWriter().write("Já existe uma requisição em andamento.");
////            return;
////        }
////
////        try {
////            filterChain.doFilter(request, response);
////        } finally {
////            lock.unlock();
////            locks.remove(token);
////        }
////    }
////
////    private String recoverToken(HttpServletRequest request){
////        var authHeader = request.getHeader("Authorization");
////        if(authHeader == null) return null;
////        return authHeader.replace("Bearer ", "");
////    }
////}