package com.hm.batch;

import org.springframework.batch.core.configuration.annotation.EnableBatchProcessing;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.web.servlet.support.SpringBootServletInitializer;

/**
 * 메인 클래스. 실제 회사 소스도 별도 ServletInitializer 클래스로 안 빼고
 * SpringBootServletInitializer를 직접 상속해서 war 배포 설정까지 여기서 처리함.
 */
@SpringBootApplication
@EnableBatchProcessing
public class HmbatchApplication extends SpringBootServletInitializer {

    @Override
    protected SpringApplicationBuilder configure(SpringApplicationBuilder application) {
        return application.sources(HmbatchApplication.class);
    }

    public static void main(String[] args) {
        SpringApplication.run(HmbatchApplication.class, args);
    }

}
