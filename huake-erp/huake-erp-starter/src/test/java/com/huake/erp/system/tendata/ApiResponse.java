package com.huake.erp.system.tendata;

import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;

/**
 * @author heyangyang
 * @since 2025-11-04
 */

@Getter
@Setter
public class ApiResponse implements Serializable {

    private Object data;
    private boolean success;
    private String code;
    private String msg;
    private String traceId;

    // 构造函数、getter、setter
    public ApiResponse() {}

    public ApiResponse(Object data, boolean success, String code, String msg, String traceId) {
        this.data = data;
        this.success = success;
        this.code = code;
        this.msg = msg;
        this.traceId = traceId;
    }

    // getter 和 setter 方法
    public Object getData() { return data; }
    public void setData(Object data) { this.data = data; }

    public boolean isSuccess() { return success; }
    public void setSuccess(boolean success) { this.success = success; }

    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }

    public String getMsg() { return msg; }
    public void setMsg(String msg) { this.msg = msg; }

    public String getTraceId() { return traceId; }
    public void setTraceId(String traceId) { this.traceId = traceId; }

    @Override
    public String toString() {
        return String.format(
                "{\n" +
                        "  \"data\": %s,\n" +
                        "  \"success\": %s,\n" +
                        "  \"code\": \"%s\",\n" +
                        "  \"msg\": \"%s\",\n" +
                        "  \"traceId\": \"%s\"\n" +
                        "}",
                data, success, code, msg, traceId
        );
    }

}
