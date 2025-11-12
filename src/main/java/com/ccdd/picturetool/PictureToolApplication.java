package com.ccdd.picturetool;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.EnableAspectJAutoProxy;

@SpringBootApplication
@EnableAspectJAutoProxy(exposeProxy = true)
public class PictureToolApplication {

    public static void main(String[] args) {
        SpringApplication.run(PictureToolApplication.class, args);
    }

}
