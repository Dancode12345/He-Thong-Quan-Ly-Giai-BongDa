package vn.goalazo.filter;
import jakarta.servlet.*;
import jakarta.servlet.annotation.WebFilter;
import jakarta.servlet.http.*;
import java.io.IOException;

@WebFilter("/*")
public final class FoundationFilter implements Filter {
    @Override public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain) throws IOException, ServletException {
        request.setCharacterEncoding("UTF-8");
        response.setCharacterEncoding("UTF-8");
        HttpServletRequest req=(HttpServletRequest)request;
        HttpServletResponse res=(HttpServletResponse)response;
        res.setHeader("X-Content-Type-Options","nosniff");
        res.setHeader("X-Frame-Options","DENY");
        res.setHeader("Referrer-Policy","same-origin");
        res.setHeader("Content-Security-Policy","default-src 'self'; style-src 'self'; img-src 'self'; frame-ancestors 'none'; base-uri 'self'; form-action 'self'");
        // Read-only starter. Do not remove until authentication, scoped authorization and CSRF protection are integrated.
        String method=req.getMethod();
        if (!"GET".equals(method) && !"HEAD".equals(method)) { res.sendError(405); return; }
        String path=req.getRequestURI().substring(req.getContextPath().length());
        if (path.equals("/manage") || path.startsWith("/manage/")) { res.sendError(403); return; }
        chain.doFilter(request,response);
    }
}
