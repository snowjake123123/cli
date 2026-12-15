package com.huake.erp.print.api;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.model.base.msg.PrintErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.response.IResultCode;
import com.huake.erp.print.api.vo.QpJobDoneReqVo;
import com.huake.erp.print.api.vo.QpPayloadReqVo;
import com.huake.erp.print.api.vo.QpRecordsReqVo;
import com.huake.erp.print.api.vo.QpRecordsRespVo;
import com.huake.erp.print.auth.PrintPermissionService;
import com.huake.erp.print.auth.QpSignature;
import com.huake.erp.print.payload.PrintPayloadService;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.print.doc.PrintRecordItem;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import java.io.IOException;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;

/**
 * ql-print 代用户调 ERP 的接口：同时要求 ql-print 的接入方签名和用户的 ERP 登录 Token（只有其一都拒绝）。
 * 用户凭证保证数据权限、组织、登录有效期与用户在 ERP 里完全一致。
 * 例外说明：/qp/auth 是 GET、请求体按原始字节接收，都是为了与 ql-print 的签名约定一致（签名包含方法和请求体摘要）。
 * 失败时返回对应的 HTTP 状态（403 无权限、404 不存在、413 过大），ql-print 按状态码给用户提示。
 *
 * @author kian
 * @since 2026-11-02
 */
@Slf4j
@Api(tags = "新版打印：ql-print 回调")
@RestController
@RequestMapping("/biz/print-v2/qp")
public class QpController {

    private static final Set<Integer> FORBIDDEN = Set.of(PrintErrorCode.PRINT_NO_PERMISSION.getCode(),
            PrintErrorCode.PRINT_TEMPLATE_NO_PERMISSION.getCode(), PrintErrorCode.PRINT_DOC_NO_DATA_PERMISSION.getCode());

    /** 不认识的字段忽略：ql-print 加字段时不要求 ERP 同时升级 */
    private final ObjectMapper mapper = new ObjectMapper().configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);

    @Resource
    private QpSignature signature;
    @Resource
    private PrintPermissionService permissionService;
    @Resource
    private PrintPayloadService payloadService;
    @Resource
    private PrintJobNoticeService jobNoticeService;

    /**
     * 刷新权限快照
     *
     * @param request 请求
     * @return 权限快照
     */
    @ApiOperation("ql-print：刷新权限快照")
    @GetMapping("/auth")
    public ResponseEntity<?> auth(HttpServletRequest request) {
        return handle(request, new byte[0], () -> ResponseEntity.ok(BaseResult.ofSuccess(permissionService.snapshot())));
    }

    /**
     * 取一张单据的打印数据（原始 JSON，不包 BaseResult）
     *
     * @param request 请求
     * @param body    { docCode, id, fields, lang }
     * @return 打印数据
     */
    @ApiOperation("ql-print：取一张单据的打印数据")
    @PostMapping("/payload")
    public ResponseEntity<?> payload(HttpServletRequest request, @RequestBody byte[] body) {
        return handle(request, body, () -> {
            QpPayloadReqVo req = read(body, QpPayloadReqVo.class);
            Long id = parseId(req.getId());
            byte[] json = payloadService.payload(req.getDocCode(), id, req.getFields(), req.getParams());
            return ResponseEntity.ok().contentType(MediaType.APPLICATION_JSON).body(json);
        });
    }

    /**
     * 设计器搜索真实单据
     *
     * @param request 请求
     * @param body    { docCode, keyword, page, size }
     * @return { total, items }
     */
    @ApiOperation("ql-print：设计器搜索真实单据")
    @PostMapping("/records")
    public ResponseEntity<?> records(HttpServletRequest request, @RequestBody byte[] body) {
        return handle(request, body, () -> {
            QpRecordsReqVo req = read(body, QpRecordsReqVo.class);
            Page<PrintRecordItem> page = payloadService.records(req.getDocCode(), req.getKeyword(),
                    req.getPage() == null ? 1 : req.getPage(), req.getSize() == null ? 20 : req.getSize());
            QpRecordsRespVo vo = new QpRecordsRespVo();
            vo.setTotal(page.getTotal());
            vo.setItems(page.getRecords());
            return ResponseEntity.ok(BaseResult.ofSuccess(vo));
        });
    }

    /**
     * 后台导出完成或失败：给导出的人发站内消息
     *
     * @param request 请求
     * @param body    { jobId, status, docCode, count, format, error }（下载地址由 ERP 按任务号自己拼）
     * @return 结果
     */
    @ApiOperation("ql-print：后台导出完成通知")
    @PostMapping("/job-done")
    public ResponseEntity<?> jobDone(HttpServletRequest request, @RequestBody byte[] body) {
        return handle(request, body, () -> {
            jobNoticeService.notify(read(body, QpJobDoneReqVo.class));
            return ResponseEntity.ok(BaseResult.ofSuccess(Map.of("ok", true)));
        });
    }

    /** 先验签，再执行；业务错误转成对应的 HTTP 状态 */
    private ResponseEntity<?> handle(HttpServletRequest request, byte[] body, Supplier<ResponseEntity<?>> action) {
        if (!signature.verify(request, body)) {
            return fail(HttpStatus.FORBIDDEN, PrintErrorCode.PRINT_SIGNATURE_INVALID);
        }
        try {
            return action.get();
        } catch (ServiceException e) {
            IResultCode code = e.getResultCode();
            if (code == null) {
                throw e;
            }
            HttpStatus status = HttpStatus.BAD_REQUEST;
            if (FORBIDDEN.contains(code.getCode())) {
                status = HttpStatus.FORBIDDEN;
            } else if (code.getCode() == PrintErrorCode.PRINT_DOC_NOT_FOUND.getCode()) {
                status = HttpStatus.NOT_FOUND;
            } else if (code.getCode() == PrintErrorCode.PRINT_DATA_TOO_LARGE.getCode()) {
                status = HttpStatus.PAYLOAD_TOO_LARGE;
            }
            return fail(status, code);
        }
    }

    /** 解析正整数单据 ID；非法格式或超 Long 范围返回 null（交由下游按不存在处理，不抛 500） */
    private static Long parseId(String raw) {
        if (raw == null || raw.isEmpty() || raw.charAt(0) == '+') {
            return null;
        }
        try {
            long id = Long.parseLong(raw);
            return id > 0 ? id : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static ResponseEntity<?> fail(HttpStatus status, IResultCode code) {
        return ResponseEntity.status(status).body(BaseResult.ofFail(code));
    }

    private <T> T read(byte[] body, Class<T> type) {
        try {
            return mapper.readValue(body, type);
        } catch (IOException e) {
            log.warn("ql-print 请求体格式不对：{}", e.getMessage());
            throw new ServiceException(PrintErrorCode.QL_PRINT_ERROR, "bad request");
        }
    }
}
