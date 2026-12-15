package com.huake.erp.common.handler;

import cn.hutool.core.exceptions.ExceptionUtil;
import cn.hutool.core.text.CharSequenceUtil;
import com.alibaba.excel.annotation.ExcelProperty;
import com.alibaba.excel.exception.ExcelDataConvertException;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.common.tools.util.SpringProfilesUtil;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.msg.AdminErrorCode;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.response.ResultCode;
import com.huake.erp.security.model.SecurityUserInfo;
import feign.FeignException;
import io.swagger.annotations.ApiModel;
import lombok.extern.slf4j.Slf4j;
import org.apache.ibatis.exceptions.PersistenceException;
import org.mybatis.spring.MyBatisSystemException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.jdbc.BadSqlGrammarException;
import org.springframework.security.web.firewall.RequestRejectedException;
import org.springframework.validation.BindingResult;
import org.springframework.validation.ObjectError;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.MultipartException;

import javax.servlet.http.HttpServletRequest;
import javax.validation.ConstraintViolation;
import java.io.IOException;
import java.lang.reflect.Field;
import java.sql.SQLException;
import java.sql.SQLSyntaxErrorException;
import java.util.Arrays;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 全局异常
 *
 * @author xiaokang
 * @since 2022-11-24
 */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    /**
     * 租户+组织+编码唯一约束键名
     **/
    private static final String UK_TEN_ORG_CODE = "uk_ten_org_code";
    /**
     * 主键约束键名
     **/
    private static final String PRIMARY = "primary";
    private static final String DUPLICATE = "Duplicate entry '.*?' for key '(.*?)'";
    private static final String DUPLICATE2 = "Cannot insert duplicate key row in object '.*?' with unique index '(.*?)'.";
    /**
     * Tomcat 客户端断开异常类名
     */
    private static final String CLIENT_ABORT_EXCEPTION = "org.apache.catalina.connector.ClientAbortException";
    /**
     * Undertow 写响应用的输出流类名
     */
    private static final String UNDERTOW_RESPONSE_STREAM = "io.undertow.servlet.spec.ServletOutputStreamImpl";

    /**
     * 打印错误日志
     *
     * @param request 请求对象
     * @param e       异常对象
     */
    private void printErrorLog(HttpServletRequest request, Exception e) {
        SecurityUserInfo user = null;
        try {
            user = SecurityUtil.getUser();
        } catch (Exception ignored) {

        }
        String requestURI = request.getRequestURI();
        String clientType = request.getHeader(CommonConstants.CLIENT_TYPE);
        if (null != user) {
            // 如果有用户信息，则打印包含用户信息的日志
            log.error("uri = {}, client = {}, userId = {}, orgId = {}, errMsg = {}", requestURI, clientType,
                    user.getUserId(), user.getOrgId(), e.getMessage(), e);
        } else {
            // 如果没有用户信息，则打印不包含用户信息的日志
            log.error("uri = {}, errMsg = {}", requestURI, e.getMessage(), e);
        }
    }

    /**
     * 读取原始分组校验结果，保留字段或对象错误的提示及国际化键。
     *
     * @param e 异常类型
     * @return 参数校验全局异常
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public Object handleMethodArgumentNotValidException(MethodArgumentNotValidException e) {
        BindingResult bindingResult = e.getBindingResult();
        if (!bindingResult.hasErrors()) {
            return BaseResult.ofFail(ResultCode.PARAM_MISS);
        }
        // 使用触发当前异常的同一条错误，避免重新按默认分组校验丢失原错误。
        ObjectError error = bindingResult.getAllErrors().get(0);
        String errorMsg = CharSequenceUtil.isBlank(error.getDefaultMessage())
                ? ResultCode.PARAM_MISS.getMessage() : error.getDefaultMessage();
        BaseResult<Object> baseResult = BaseResult.ofFail(ResultCode.PARAM_MISS.getCode(), errorMsg);
        if (error.contains(ConstraintViolation.class)) {
            baseResult.setI18nKey(error.unwrap(ConstraintViolation.class).getMessageTemplate());
        }
        return baseResult;
    }

    /**
     * 唯一约束异常
     *
     * @param e 异常类型
     * @return 参数校验全局异常
     */
    @ExceptionHandler(DuplicateKeyException.class)
    public Object handleDuplicateKeyException(DuplicateKeyException e, HttpServletRequest request) {
        // 判断是否包含编码唯一异常 前提要求唯一约束列名为uk_ten_org_code
        String constraintName = extractConstraintName(e.getMessage());
        if (CharSequenceUtil.isNotBlank(constraintName)) {
            if (constraintName.toLowerCase().contains(UK_TEN_ORG_CODE.toLowerCase())) {
                return BaseResult.ofFail(AdminErrorCode.BIZ_CODE_DUPLICATE);
            } else if (constraintName.toLowerCase().contains(PRIMARY.toLowerCase())) {
                return BaseResult.ofFail(AdminErrorCode.BIZ_ID_DUPLICATE);
            }
        }
        return BaseResult.ofFail(AdminErrorCode.BIZ_FIELD_DUPLICATE);
    }


    // 从错误消息中提取约束名
    private String extractConstraintName(String message) {
        // 匹配"Duplicate entry 'value' for key 'constraintName'"中的constraintName
        Pattern pattern = Pattern.compile(DUPLICATE);
        Matcher matcher = pattern.matcher(message);
        if (matcher.find()) {
            return matcher.group(1);
        }
        // 尝试其他格式
        pattern = Pattern.compile(DUPLICATE2);
        matcher = pattern.matcher(message);
        if (matcher.find()) {
            return matcher.group(1);
        }
        return "unknown_constraint";
    }

    /**
     * request method 异常
     *
     * @param e 异常类型
     * @return 参数校验全局异常
     */
    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public Object requestMethodNotSupportedException(HttpRequestMethodNotSupportedException e, HttpServletRequest request) {
        printErrorLog(request, e);
//        String message = e.getMessage();
//        return BaseResult.ofFail(ResultCode.METHOD_NOT_ALLOWED.getCode(), message);
        return BaseResult.ofFail(ResultCode.METHOD_NOT_ALLOWED);
    }


    /**
     * 捕获未分类异常
     *
     * @param e       异常类型
     * @param request 请求对象
     * @return 未分类全局异常
     */
    @ExceptionHandler(Exception.class)
    public Object exception(Exception e, HttpServletRequest request) {
        // 客户端已断开（关页面、取消请求、网关断开）：响应送不到，记一行 WARN；返回 null 不再写回，写回只会再失败一次
        Throwable disconnected = findClientDisconnected(e);
        if (disconnected != null) {
            log.warn("uri = {}, 客户端已断开连接，响应未送达: {}", request.getRequestURI(), disconnected.getMessage());
            return null;
        }
        printErrorLog(request, e);
        // 安全要求：任何环境都不得把异常类型、SQL、堆栈、内部路径回显给客户端。
        // 排查依据统一看服务端日志（printErrorLog 已带完整堆栈与 traceId）。
        return BaseResult.ofFail(ResultCode.INTERNAL_SERVER_ERROR);
    }

    /**
     * 在异常链中找出表示客户端已断开连接的那一层
     * <ul>
     *   <li>Tomcat：ClientAbortException。只能按类名识别，不能直接引用类或写进方法签名，
     *       否则使用 Undertow 的服务（BOM 已全局排除 tomcat）启动时反射内省会抛 NoClassDefFoundError；</li>
     *   <li>Undertow：没有专门的异常类。对端关闭连接时容器先关掉输出流，之后写响应抛「UT010029: Stream is closed」；
     *       写到一半连接被断则抛「Broken pipe」「Connection reset by peer」。都是写响应的输出流抛出的 IOException。</li>
     * </ul>
     * 不按消息识别：业务调用外部 HTTP、OSS 时对端断开也是同样的消息，那是真错误，不能吞掉。
     *
     * @param e 待判断异常
     * @return 表示客户端已断开的异常；不是断开时为 null
     */
    private Throwable findClientDisconnected(Throwable e) {
        for (Throwable t = e; t != null; t = t.getCause()) {
            if (CLIENT_ABORT_EXCEPTION.equals(t.getClass().getName()) || isUndertowResponseWriteFailure(t)) {
                return t;
            }
        }
        return null;
    }

    /**
     * 是否 Undertow 往客户端写响应时失败：异常栈里有写响应的输出流
     *
     * @param t 异常
     * @return 是否写响应失败
     */
    private static boolean isUndertowResponseWriteFailure(Throwable t) {
        return t instanceof IOException && Arrays.stream(t.getStackTrace())
                .anyMatch(frame -> UNDERTOW_RESPONSE_STREAM.equals(frame.getClassName()));
    }

    /**
     * 捕获 Feign 调用异常
     */
    @ExceptionHandler(FeignException.class)
    public Object handleFeignException(FeignException ex) {
        int status = ex.status();
        String serviceName = extractServiceName(ex.getMessage());
        // 非生产环境，打印详细异常信息
        if (SpringProfilesUtil.isProd()) {
            return BaseResult.ofFail(500, "服务不可用，请稍后再试");
        }
        if (status == HttpStatus.SERVICE_UNAVAILABLE.value()) {
            // 503 服务不可用
            return BaseResult.ofFail(503, String.format("远程服务【%s】不可用，请稍后再试", serviceName));
        } else if (status == HttpStatus.GATEWAY_TIMEOUT.value()) {
            // 504 超时
            return BaseResult.ofFail(504, String.format("远程服务【%s】响应超时", serviceName));
        } else if (status == HttpStatus.NOT_FOUND.value()) {
            return BaseResult.ofFail(404, String.format("远程服务【%s】接口不存在", serviceName));
        } else {
            return BaseResult.ofFail(500, String.format("调用远程服务【%s】失败: %s", serviceName, ex.getMessage()));
        }
    }

    /**
     * 提取 Feign 异常消息中的服务名（可选优化）
     */
    private String extractServiceName(String msg) {
        if (msg == null) {
            return "未知服务";
        }
        int idx = msg.indexOf("service ");
        if (idx != -1) {
            return msg.substring(idx + 8).replace("]", "").trim();
        }
        return "未知服务";
    }


    /**
     * validation异常
     *
     * @param e 异常类型
     * @return 异常
     */
//    @ExceptionHandler(BindException.class)
//    public Object exception(BindException e, HttpServletRequest request) {
//        printErrorLog(request, e);
//        String message = Objects.requireNonNull(e.getBindingResult().getFieldError()).getDefaultMessage();
//        return BaseResult.ofFail(message);
//    }

    /**
     * 数据库异常、SQL异常
     *
     * @param e 异常类型
     * @return 异常
     */
    @ExceptionHandler({SQLException.class, BadSqlGrammarException.class, SQLSyntaxErrorException.class})
    public Object sqlException(Exception e, HttpServletRequest request) {
        printErrorLog(request, e);
        // 非生产环境，打印详细异常信息
        if (SpringProfilesUtil.isProd()) {
            return BaseResult.ofFail(CommonErrorCode.SQL_ERROR);
        }
        return BaseResult.ofFail(CommonErrorCode.SQL_ERROR);
    }

    /**
     * 租户存储量超限数据库异常
     *
     * @param e 异常类型
     * @return 异常
     */
    @ExceptionHandler({PersistenceException.class, MyBatisSystemException.class, TenantCapacityException.class})
    public Object tenantCapacityException(Exception e, HttpServletRequest request) {
        printErrorLog(request, e);
        Throwable cause = e.getCause();
        // 检测租户容量异常
        if (cause instanceof PersistenceException && cause.getCause() instanceof TenantCapacityException) {
            return BaseResult.ofFail(CommonErrorCode.TENANT_SQL_CAPACITY_OVER_LIMIT);
        }
        return BaseResult.ofFail(CommonErrorCode.SQL_ERROR);
    }

    /**
     * request body param missing
     *
     * @param e 异常类型
     * @return 异常
     */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public Object exception(HttpMessageNotReadableException e, HttpServletRequest request) {
        printErrorLog(request, e);
        return BaseResult.ofFail(ResultCode.PARAM_MISS);
    }

    /**
     * 请求被 Spring Security 请求防火墙拒绝（如请求头含中文等非 ASCII 字符），属客户端请求格式问题，返回 400 并说明原因
     *
     * @param e       异常类型
     * @param request 当前请求的Servlet
     * @return 参数异常
     */
    @ExceptionHandler(RequestRejectedException.class)
    public Object requestRejected(RequestRejectedException e, HttpServletRequest request) {
        log.warn("uri = {}, 请求被拒绝: {}", request.getRequestURI(), e.getMessage());
        return BaseResult.ofFail(ResultCode.PARAM_MISS.getCode(),
                "请求头包含不支持的字符（如中文），请改为英文或升级客户端后重试；使用久火 CLI 时请检查 agent_name 配置");
    }

    /**
     * 业务异常
     *
     * @param request 当前请求的Servlet
     * @param e       异常类型
     * @return 业务异常
     */
    @ExceptionHandler(ServiceException.class)
    public Object handleException(ServiceException e, HttpServletRequest request) {
        printErrorLog(request, e);
        String message = e.getMessage();
        Throwable rootCause = ExceptionUtil.getRootCause(e);
        if (rootCause instanceof TenantCapacityException) {
            return BaseResult.ofFail(CommonErrorCode.SQL_ERROR.getCode(), rootCause.getMessage());
        }
        if (e.getResultCode() != null) {
            BaseResult<Object> result = BaseResult.ofFail(e.getResultCode().getCode(), message);
            result.setArgs(e.getArgs());
            return result;
        }
        return BaseResult.ofFail(ResultCode.INTERNAL_SERVER_ERROR.getCode(), message);
    }

    /**
     * 参数缺失异常
     *
     * @param request 当前请求的Servlet
     * @param e       异常类型
     * @return 业务异常
     */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public Object methodArgumentTypeMismatch(MethodArgumentTypeMismatchException e, HttpServletRequest request) {
        printErrorLog(request, e);
        // 不回显 "Failed to convert value of type 'java.lang.String' to required type ..." 这类
        // 含类名与内部实现的原始 message，只保留出错参数名
        return BaseResult.ofFail(ResultCode.PARAM_MISS.getCode(), "参数格式不正确: " + e.getName());
    }


    /**
     * 参数缺失异常
     *
     * @param request 当前请求的Servlet
     * @param e       异常类型
     * @return 业务异常
     */
    @ExceptionHandler(MissingServletRequestParameterException.class)
    public Object methodArgumentTypeMismatch(MissingServletRequestParameterException e, HttpServletRequest request) {
        printErrorLog(request, e);
        // 原始 message 含方法签名与参数类型，只回传缺失的参数名
        return BaseResult.ofFail(ResultCode.PARAM_MISS.getCode(), "缺少必要参数: " + e.getParameterName());
    }

    /**
     * 文件上传大小限制异常
     *
     * @param e 异常类型
     * @return 文件上传大小限制异常
     */
    @ExceptionHandler(MultipartException.class)
    public Object handleFileException(MaxUploadSizeExceededException e, HttpServletRequest request) {
        printErrorLog(request, e);
        // 上传大小受限的底层异常按类名识别，不能 instanceof Tomcat 专有类，
        // 否则使用 Undertow 的服务在执行到该分支时会抛 NoClassDefFoundError
        Throwable rootCause = e.getCause() == null ? null : e.getCause().getCause();
        String causeClassName = rootCause == null ? "" : rootCause.getClass().getName();
        String message;
        if ("org.apache.tomcat.util.http.fileupload.impl.FileSizeLimitExceededException".equals(causeClassName)) {
            log.error("上传文件过大,业务异常'{}'", e.getMessage(), e);
            message = "上传文件过大[单文件大小不得超过5M]";
        } else if ("org.apache.tomcat.util.http.fileupload.impl.SizeLimitExceededException".equals(causeClassName)) {
            log.error("总上传文件过大,业务异常'{}'", e.getMessage(), e);
            message = "上传文件过大[总上传文件大小不得超过200M]";
        } else {
            log.error("文件上传失败,业务异常'{}'", e.getMessage(), e);
            message = "上传文件失败";
        }
        return BaseResult.ofFail(ResultCode.PARAM_MISS.getCode(), message);
    }

    /**
     * 文件格式导入时数据错误
     */
    @ExceptionHandler(ExcelDataConvertException.class)
    public Object handleImportFileErrorDataException(ExcelDataConvertException e) {
        Field field = e.getExcelContentProperty().getField();
        Class<?> declaringClass = field.getDeclaringClass();
        ApiModel apiModel = declaringClass.getAnnotation(ApiModel.class);
        if (Objects.isNull(apiModel)) {
            return BaseResult.ofFail(CommonErrorCode.EXPORT_DATE_ERROR);
        }
        String className = apiModel.description();
        String[] fileName = field.getAnnotation(ExcelProperty.class).value();
        return BaseResult.ofFailWithArgs(CommonErrorCode.ABNORMAL_DATA_VALUE_PARSING, className, CharSequenceUtil.join(",", Arrays.toString(fileName)), e.getRowIndex() + 1);
    }

}
