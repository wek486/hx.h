package com.cw.hx.utils;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.*;
@Configuration
public class registerInterceptor implements WebMvcConfigurer {
 private final interceptor auth;
 public registerInterceptor(interceptor auth) { this.auth=auth; }
 @Override public void addInterceptors(InterceptorRegistry registry) { registry.addInterceptor(auth).addPathPatterns("/**"); }
}
