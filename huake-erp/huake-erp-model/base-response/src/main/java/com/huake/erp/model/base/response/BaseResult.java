package com.huake.erp.model.base.response;


import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.swagger.annotations.ApiModel;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 全局返回结果
 *
 * @param <R> data
 * @author xiaokang
 * @since 2022-11-01
 */
@Data
@ApiModel("全局返回结果")
public class BaseResult<R> implements Serializable {

    @Serial
    private static final long serialVersionUID = 818868154675898950L;

    private boolean success;
    private int code;
    private String i18nKey;
    private String msg;
    private R data;
    @JsonIgnore
    private Object[] args;

    private static final int SUCCESS_CODE = ResultCode.SUCCESS.getCode();
    private static final String SUCCESS_MSG = ResultCode.SUCCESS.getMessage();

    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();


    public static <R> BaseResult<R> ofSuccess() {
        return ofSuccess(null);
    }

    public static <R> BaseResult<R> ofSuccess(R data) {
        return ofSuccess(SUCCESS_CODE, SUCCESS_MSG, data);
    }

    public static <R> BaseResult<R> ofSuccess(int code, String msg, R data) {
        return ofSuccess(code, msg, data, null);
    }

    public static <R> BaseResult<R> ofSuccess(int code, String msg, R data, Object... args) {
        return new BaseResult<R>().setSuccess(true).setCode(code).setMsg(msg).setData(data).setArgs(args);
    }

    /**
     * 根据错误码进行国际化数据调整
     *
     * @param resultCode 错误码
     * @param <R>        resultCode
     * @return BaseResult
     */
    public static <R> BaseResult<R> ofSuccessWithErrorCodeI18nKey(IResultCode resultCode) {
        return ofSuccessWithErrorCodeI18nKey(resultCode, null);
    }

    /**
     * 根据错误码进行国际化数据调整(直接返回success时,部分业务不能兼容 (考核方案提示已存在被考核人))
     *
     * @param resultCode 错误码
     * @param data       要设置的数据
     * @param <R>        错误码
     * @return BaseResult
     */
    public static <R> BaseResult<R> ofSuccessWithErrorCodeI18nKey(IResultCode resultCode, R data) {
        BaseResult<R> result = ofSuccess(data);
        return result.setI18nKey(String.valueOf(resultCode.getCode()));
    }

    public static <R> BaseResult<R> ofFail(String msg) {
        return ofFail(ResultCode.INTERNAL_SERVER_ERROR.getCode(), msg);
    }

    public static <R> BaseResult<R> importFail(String msg) {
        return ofFail(ResultCode.INTERNAL_SERVER_ERROR.getCode(), msg);
    }

    public static <R> BaseResult<R> ofFail(int code, String msg) {
        return ofFail(code, msg, null);
    }

    public static <R> BaseResult<R> ofFail(int code, String msg, R data) {
        return ofFail(code, msg, data, null);
    }

    public static <R> BaseResult<R> ofFailWithArgs(IResultCode resultCode, Object... args) {
        return ofFail(resultCode.getCode(), resultCode.getMessage(), null, args);
    }

    public static <R> BaseResult<R> ofFail(int code, String msg, R data, Object... args) {
        return new BaseResult<R>().setSuccess(false).setCode(code).setMsg(msg).setData(data).setArgs(args);
    }

    public static <R> BaseResult<R> ofFail(IResultCode resultCode) {
        return ofFail(resultCode, null);
    }

    public static <R> BaseResult<R> ofFail(IResultCode resultCode, R data) {
        return ofFail(resultCode.getCode(), resultCode.getMessage(), data, null);
    }

    public ErrorCodeModel errorCode() {
        return new ErrorCodeModel(this.code, this.msg);
    }

    public boolean isSuccess() {
        return success;
    }

    public BaseResult<R> setSuccess(boolean success) {
        this.success = success;
        return this;
    }


    public BaseResult<R> setCode(int code) {
        this.code = code;
        return this;
    }


    public BaseResult<R> setMsg(String msg) {
        this.msg = msg;
        return this;
    }


    public BaseResult<R> setI18nKey(String i18nKey) {
        this.i18nKey = i18nKey;
        return this;
    }


    public BaseResult<R> setData(R data) {
        this.data = data;
        return this;
    }

    public BaseResult<R> setArgs(Object... args) {
        this.args = args;
        return this;
    }


    @Override
    public String toString() {
        try {
            return OBJECT_MAPPER.writeValueAsString(this);
        } catch (JsonProcessingException e) {
            return super.toString();
        }
    }
}

