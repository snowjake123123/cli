package com.huake.erp.print.api;

import cn.hutool.core.text.CharSequenceUtil;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.HuakeTokenUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.msg.PrintErrorCode;
import com.huake.erp.print.api.vo.PrintPreviewReqVo;
import com.huake.erp.print.auth.PrintMode;
import com.huake.erp.print.auth.PrintPermissionService;
import com.huake.erp.print.client.QlPrintClient;
import com.huake.erp.print.client.QlPrintProperties;
import com.huake.erp.print.doc.PrintDocRegistry;
import com.huake.erp.print.doc.PrintLoader;
import com.huake.erp.print.payload.PrintPayloadService;
import org.springframework.stereotype.Service;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import javax.annotation.Resource;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 浏览器调的新版打印接口：打印预览 / 批量打印、进入 ql-print 页面（模板库、设计器）。
 * 换模板、切语言、选附件、打印、导出都在 ql-print 的预览页里做。
 *
 * @author kian
 * @since 2026-11-02
 */
@Service
public class PrintV2Service {

    @Resource
    private PrintPayloadService payloadService;
    @Resource
    private PrintPermissionService permissionService;
    @Resource
    private QlPrintClient client;
    @Resource
    private QlPrintProperties properties;

    /**
     * 新版打印（打印预览、批量打印）：校验这种打印方式的权限和每张单据的数据权限，建打印会话，返回带票据的地址（新标签页打开）。
     * 打印预览一次只能一张；打印方式带给久火云印，它按方式分开记用户最近用的模板。
     *
     * @param req 打印方式、单据、标题
     * @return 浏览器打开的地址
     */
    public String preview(PrintPreviewReqVo req) {
        List<Long> ids = req.getIds();
        if (ids == null || ids.isEmpty() || ids.stream().anyMatch(Objects::isNull)) {
            throw new ServiceException(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
        if (ids.size() > PrintPreviewReqVo.MAX_IDS) {
            throw new ServiceException(PrintErrorCode.PRINT_DATA_TOO_LARGE);
        }
        PrintLoader<?> loader = payloadService.requireDoc(req.getBillCode());
        PrintMode mode = PrintMode.of(req.getMode());
        if (mode == PrintMode.SINGLE && ids.size() != 1) {
            throw new ServiceException(PrintErrorCode.PRINT_SINGLE_ONLY);
        }
        if (mode == null || !permissionService.access().canPrint(req.getBillCode(), mode)) {
            throw new ServiceException(PrintErrorCode.PRINT_NO_PERMISSION);
        }
        for (Long id : ids) {
            payloadService.checkScope(loader, PrintDocRegistry.doc(loader), id);
        }
        Map<String, Object> body = userBody();
        body.put("docCode", req.getBillCode());
        body.put("mode", mode.getCode());
        body.put("orgId", String.valueOf(SecurityUtil.getUser().getOrgId()));
        body.put("ids", ids.stream().map(String::valueOf).toList());
        if (CharSequenceUtil.isNotBlank(req.getTitle())) {
            body.put("title", req.getTitle());
        }
        if (req.getParams() != null && !req.getParams().isEmpty()) {
            body.put("params", req.getParams());
        }
        return publicUrl(client.printSession(body).path("url").asText());
    }

    /**
     * 进入 ql-print 页面（模板库、设计器等）：签发一次性票据。页面权限由 ql-print 按权限快照判断。
     *
     * @param next 要去的 ql-print 页面
     * @return 浏览器打开的地址
     */
    public String ticket(String next) {
        String prefix = properties.getPublicPath().replaceAll("/+$", "") + "/";
        if (next == null || !next.startsWith(prefix) || next.startsWith("//") || CharSequenceUtil.containsAny(next, '\r', '\n', '\\')) {
            throw new ServiceException(PrintErrorCode.PRINT_NEXT_INVALID);
        }
        // 路径里带 ..（含 %2e 编码）时浏览器会跳出打印服务的路径
        String path = next.split("[?#]", 2)[0];
        if (path.contains("..") || CharSequenceUtil.containsIgnoreCase(path, "%2e")) {
            throw new ServiceException(PrintErrorCode.PRINT_NEXT_INVALID);
        }
        Map<String, Object> body = userBody();
        body.put("next", next);
        return publicUrl(client.ticket(body).path("url").asText());
    }

    /** 权限快照 + 用户的 ERP 登录凭证（服务之间传，不经过浏览器） */
    private Map<String, Object> userBody() {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("snapshot", permissionService.snapshot());
        body.put("userToken", currentToken());
        return body;
    }

    private String currentToken() {
        ServletRequestAttributes attributes = (ServletRequestAttributes) RequestContextHolder.currentRequestAttributes();
        return HuakeTokenUtil.getToken(attributes.getRequest());
    }

    private String publicUrl(String relative) {
        String origin = properties.getPublicOrigin();
        return CharSequenceUtil.isBlank(origin) ? relative : origin.replaceAll("/+$", "") + relative;
    }
}
