package com.huake.erp.common.tools.util;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.ser.std.NumberSerializers;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import lombok.Getter;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;

import java.io.Serial;
import java.io.Serializable;
import java.time.Instant;

@Getter
@Slf4j
public class ResponseResult<T> implements Serializable {
    @Serial
    private static final long serialVersionUID = -6286902134741554670L;
    
    private int code;
    private String msg;
    private transient T data;
    private Boolean success;

    public ResponseResult() {
        this.code = 200;
        this.msg = "操作成功";
        this.success = true;
        this.data = null;
    }

    public static <T> ResponseResult<T> create() {
        return new ResponseResult<>();
    }

    public static <T> ResponseResult<T> ok(T data) {
        return ResponseResult.<T>create().data(data);
    }

    public static <T> ResponseResult<T> fail(String msg, int code) {
        return ResponseResult.<T>create().msg(msg).code(code).success(false);
    }

    public ResponseResult<T> data(T data) {
        this.data = data;
        return this;
    }

    public ResponseResult<T> code(int code) {
        this.code = code;
        return this;
    }

    public ResponseResult<T> success(boolean success) {
        this.success = success;
        return this;
    }

    public ResponseResult<T> msg(String msg) {
        this.msg = msg;
        return this;
    }

    @SneakyThrows
    @Override
    public String toString() {
        ObjectMapper objectMapper = new ObjectMapper();
        objectMapper.setSerializationInclusion(JsonInclude.Include.ALWAYS);
        JavaTimeModule javaTimeModule = new JavaTimeModule();
        javaTimeModule.addSerializer(Instant.class, new NumberSerializers.LongSerializer(Long.class));
        javaTimeModule.addSerializer(Long.class, ToStringSerializer.instance);
        objectMapper.registerModules(javaTimeModule);
        return objectMapper.writeValueAsString(this);
    }
}
