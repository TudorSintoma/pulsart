package com.pulsart.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.http.CacheControl;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.ViewControllerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.time.Duration;

/** Online, the backend also serves the React app (see Dockerfile). In development, Vite does that. */
@Configuration
class FrontendConfig implements WebMvcConfigurer {

    /** Everything a browser needs to show the app. None of it is secret. */
    static final String[] PUBLIC_PAGES = {"/", "/index.html", "/favicon.svg", "/assets/*", "/s/*"};

    /** A private link is not a file. React reads the secret from the address. */
    @Override
    public void addViewControllers(ViewControllerRegistry registry) {
        registry.addViewController("/s/{token}").setViewName("forward:/index.html");
    }

    /** Vite gives these a new name whenever they change, so browsers can keep them. */
    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        registry.addResourceHandler("/assets/*")
                .addResourceLocations("classpath:/static/assets/")
                .setCacheControl(CacheControl.maxAge(Duration.ofDays(365)).immutable());
    }
}
