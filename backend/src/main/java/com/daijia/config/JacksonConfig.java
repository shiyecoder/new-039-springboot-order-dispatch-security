package com.daijia.config;

import com.fasterxml.jackson.databind.module.SimpleModule;
import com.fasterxml.jackson.datatype.jsr310.deser.LocalDateDeserializer;
import com.fasterxml.jackson.datatype.jsr310.deser.LocalDateTimeDeserializer;
import com.fasterxml.jackson.datatype.jsr310.ser.LocalDateSerializer;
import com.fasterxml.jackson.datatype.jsr310.ser.LocalDateTimeSerializer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.converter.json.Jackson2ObjectMapperBuilder;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/** 统一时间格式：yyyy-MM-dd HH:mm:ss / yyyy-MM-dd */
@Configuration
public class JacksonConfig {

    private static final DateTimeFormatter DT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final DateTimeFormatter D = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    @Bean
    public Jackson2ObjectMapperBuilder jacksonBuilder() {
        SimpleModule m = new SimpleModule();
        m.addSerializer(LocalDateTime.class, new LocalDateTimeSerializer(DT));
        m.addDeserializer(LocalDateTime.class, new LocalDateTimeDeserializer(DT));
        m.addSerializer(LocalDate.class, new LocalDateSerializer(D));
        m.addDeserializer(LocalDate.class, new LocalDateDeserializer(D));
        return new Jackson2ObjectMapperBuilder().modules(m);
    }
}
