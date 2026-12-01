package com.odev.pcaaop.config;

import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.EnableAspectJAutoProxy;

@Configuration
@ComponentScan(basePackages = "com.odev.pcaaop")
@EnableAspectJAutoProxy
public class AppConfig {
}