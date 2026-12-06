package com.smartedcation.config;

import com.smartedcation.interceptor.AdminInterceptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * 配置类
 */
@Configuration
public class WebConfig implements WebMvcConfigurer {

    /**
     * 本地文件存储目录(与 UploadController 保持一致)
     */
    @Value("${se.upload.dir:./upload}")
    private String uploadDir;

    @Autowired
    private AdminInterceptor adminInterceptor;

    /**
     * 管理员权限拦截：班级学员管理 / 系统信息管理 / 数据统计管理
     * 学习助手、登录注册、个人中心不受限制
     */
    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(adminInterceptor)
                .addPathPatterns("/clazzs/**", "/students/**", "/depts/**", "/emps/**", "/empExprs/**", "/report/**", "/log/**");
    }

//    @Autowired
//    private DemoInterceptor demoInterceptor ;

    //@Autowired
    //private TokenInterceptor tokenInterceptor;

//    @Override
//    public void addInterceptors(InterceptorRegistry registry) {
//        registry.addInterceptor(demoInterceptor).addPathPatterns("/**");

//        registry.addInterceptor(tokenInterceptor)
//                .addPathPatterns("/**") // 拦截所有请求
//                .excludePathPatterns("/login"); // 不拦截哪些请求
//    }

    /**
     * 静态资源映射: 将本地上传目录暴露为 /files/** 访问路径
     */
    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        Path dir = Paths.get(uploadDir).toAbsolutePath().normalize();
        String location = dir.toUri().toString();
        registry.addResourceHandler("/files/**").addResourceLocations(location);
    }
}
