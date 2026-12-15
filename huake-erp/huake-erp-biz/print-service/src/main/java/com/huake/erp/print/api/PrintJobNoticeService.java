package com.huake.erp.print.api;

import cn.hutool.core.text.CharSequenceUtil;
import com.alibaba.fastjson2.JSON;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.message.utils.MessagePushUtil;
import com.huake.erp.message.vo.MessageBodyParam;
import com.huake.erp.message.vo.MessagePushParam;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.MessageKeyEnum;
import com.huake.erp.model.base.msg.PrintErrorCode;
import com.huake.erp.print.api.vo.QpJobDoneReqVo;
import com.huake.erp.print.client.QlPrintProperties;
import com.huake.erp.print.doc.PrintDocRegistry;
import com.huake.erp.print.doc.PrintLoader;
import com.huake.erp.print.payload.PrintBillInfo;
import com.huake.erp.print.payload.PrintBillService;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * 后台导出完成或失败：给导出的人发站内消息。下载地址写在消息正文里（消息中心随时能看到），
 * 同时放在 mailExtJson.printDownloadUrl 给实时弹窗用；地址要登录且只有导出的人能下，下载一次后失效
 *
 * @author kian
 * @since 2026-11-02
 */
@Service
public class PrintJobNoticeService {

    private static final String DONE = "done";
    private static final Pattern JOB_ID = Pattern.compile("[A-Za-z0-9_-]{1,64}");

    @Resource
    private PrintDocRegistry registry;
    @Resource
    private QlPrintProperties properties;
    @Resource
    private PrintBillService billService;

    /**
     * 发通知（当前用户就是导出的人：ql-print 带着他的登录凭证调过来）
     *
     * @param req 任务结果
     */
    public void notify(QpJobDoneReqVo req) {
        PrintLoader<?> loader = registry.get(req.getDocCode());
        String docName = docName(req.getDocCode(), loader);
        boolean done = DONE.equals(req.getStatus());
        MessagePushParam param = new MessagePushParam(List.of(SecurityUtil.getSimpleUser().getUserId()));
        String format = "xlsx".equals(req.getFormat()) ? "Excel" : "PDF";
        String url = done ? downloadUrl(req.getJobId()) : null;
        param.setBodyParam(done
                ? new MessageBodyParam(new Object[]{docName, req.getCount(), format, url})
                : new MessageBodyParam(new Object[]{docName, format, plain(req.getError())}));
        if (done) {
            param.setMailExtJson(JSON.toJSONString(Map.of("printJobId", req.getJobId(), "printDownloadUrl", url)));
        }
        MessagePushUtil.syncPushMessage(done ? MessageKeyEnum.PRINT_JOB_DONE_MSG : MessageKeyEnum.PRINT_JOB_FAILED_MSG, param);
    }

    /** 下载地址按任务号自己拼（不用回调里的地址）：浏览器访问的打印服务地址 + /jobs/{任务号}/download */
    private String downloadUrl(String jobId) {
        if (jobId == null || !JOB_ID.matcher(jobId).matches()) {
            throw new ServiceException(PrintErrorCode.QL_PRINT_UNAVAILABLE);
        }
        String origin = CharSequenceUtil.blankToDefault(properties.getPublicOrigin(), "").replaceAll("/+$", "");
        String path = properties.getPublicPath().replaceAll("/+$", "");
        return origin + path + "/jobs/" + jobId + "/download?app=" + URLEncoder.encode(properties.getAppId(), StandardCharsets.UTF_8);
    }

    /** 消息参数里的 {xxx} 会被当成多语言 key 翻译，错误原文里的大括号换成小括号 */
    private static String plain(String text) {
        return text == null ? "" : text.replace('{', '(').replace('}', ')');
    }

    /** 单据名：写成 {多语言 key}，中英文消息各自翻译；没有 key 的用单据登记里的中文名 */
    private String docName(String docCode, PrintLoader<?> loader) {
        if (loader == null) {
            return docCode;
        }
        BizSourceBillTypeEnum type = BizSourceBillTypeEnum.getByValue(loader.billType());
        if (type != null && type.getI18nKey() != null) {
            return "{" + type.getI18nKey() + "}";
        }
        PrintBillInfo bill = billService.info(docCode);
        return bill == null ? docCode : bill.name();
    }
}
