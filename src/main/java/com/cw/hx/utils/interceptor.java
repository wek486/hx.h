package com.cw.hx.utils;

import com.cw.hx.social.SocialService;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

@Component
public class interceptor implements HandlerInterceptor {
    private final jwt tokens;
    private final SocialService social;
    private final com.cw.hx.account.AccountService accounts;
    public interceptor(jwt tokens,SocialService social,com.cw.hx.account.AccountService accounts) { this.tokens=tokens; this.social=social; this.accounts=accounts; }
    @Override public boolean preHandle(HttpServletRequest request,HttpServletResponse response,Object handler) throws Exception {
        if (org.springframework.web.cors.CorsUtils.isPreFlightRequest(request)) return true;
        String path=request.getServletPath();
        boolean publicRoute=path.equals("/login") || path.equals("/register") || path.equals("/error") ||
            (request.getMethod().equals("GET") && (path.equals("/get_image_list") || path.equals("/images/search") || (path.matches("/social/images/\\d+(/comments)?") || path.matches("/account/avatars/\\d+"))));
        String auth=request.getHeader("Authorization");
//        这里实现用request.getHeader("属性名")然后获得对应的，这里前端一般是在请求拦截器里面配置config的headers实现，config.url不用
//        一般的前端authorization是加上http的标准认证请求头Bearer+token，用字符的startwith()匹配了Bearer，就体现了Bearer的作用
        if(auth!=null && auth.startsWith("Bearer ")) {
            try {
                var claims=tokens.parse(auth.substring(7).trim());
                long id=Long.parseLong(claims.getSubject());
//                为什么 getSubject() 能取到用户 ID？因为生成 JWT 时，你写了：
//.subject(userId.toString())
                Object claimVersion=claims.get("ver");
                long version=claimVersion instanceof Number ? ((Number)claimVersion).longValue() : 0;
//               version是token里面的,accounts.version是用户更改密码时的更新后的版本
                if(version!=accounts.version(id)) throw new IllegalArgumentException("登录已失效");
                social.requireUser(id);//判断账号存不存在
                request.setAttribute("userId",id);//在同一次的httpservletrequest.get就行，利用拦截器拦截的实现
                return true;
//                拦截器这里对request存入attribute可以存，也可以获取getattribute()
            } catch (JwtException | IllegalArgumentException | org.springframework.web.server.ResponseStatusException ex) {
                // Public reading remains available even if a saved token has expired.
            }
        }
        if(publicRoute) return true;
        response.setStatus(401);
        response.setContentType("application/json;charset=UTF-8");
        response.getWriter().write("{\"code\":0,\"msg\":\"登录已失效，请重新登录\"}");
        return false;
    }
}
