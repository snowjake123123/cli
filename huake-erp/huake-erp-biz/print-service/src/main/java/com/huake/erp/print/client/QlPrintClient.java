package com.huake.erp.print.client;

import com.fasterxml.jackson.databind.JsonNode;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.model.base.msg.PrintErrorCode;
import com.huake.erp.print.auth.QpSignature;
import com.huake.erp.qlprint.QlPrintException;
import com.huake.erp.qlprint.QlPrintSigner;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.util.function.Function;

/**
 * 调久火云印的服务间接口：协议和 HTTP 在共用包 common-qlprint（{@link com.huake.erp.qlprint.QlPrintClient}），
 * 这里接上 ERP 的配置，把失败转成 ERP 的业务异常（久火云印 4xx 的提示带给用户，其余提示「打印服务暂时不可用」）。
 *
 * @author kian
 * @since 2026-11-02
 */
@Slf4j
@Component
public class QlPrintClient {

    @Resource
    private QlPrintProperties properties;
    @Resource
    private QpSignature signature;

    /** 共用包的客户端（内含 HttpClient）：配置不变就一直复用 */
    private volatile com.huake.erp.qlprint.QlPrintClient client;

    /**
     * 注册单据目录、字段字典（内容没变的久火云印会跳过）
     *
     * @param catalog { catalogVersion, modules: [...] }
     * @return { docs, schemasChanged }
     */
    public JsonNode putCatalog(Object catalog) {
        return call(c -> c.putCatalog(catalog));
    }

    /**
     * 签发进入久火云印页面的一次性票据
     *
     * @param body { snapshot, userToken, next }
     * @return { ticket, url }
     */
    public JsonNode ticket(Object body) {
        return call(c -> c.ticket(body));
    }

    /**
     * 建打印会话
     *
     * @param body { snapshot, userToken, docCode, orgId, ids, title?, params? }
     * @return { id, url }
     */
    public JsonNode printSession(Object body) {
        return call(c -> c.printSession(body));
    }

    private com.huake.erp.qlprint.QlPrintClient client() {
        com.huake.erp.qlprint.QlPrintClient c = client;
        if (c == null) {
            QlPrintSigner signer = signature.signer();
            if (signer == null) {
                throw new ServiceException(PrintErrorCode.QL_PRINT_NOT_CONFIGURED);
            }
            c = new com.huake.erp.qlprint.QlPrintClient(properties.getBaseUrl(), signer);
            client = c;
        }
        return c;
    }

    private JsonNode call(Function<com.huake.erp.qlprint.QlPrintClient, JsonNode> action) {
        com.huake.erp.qlprint.QlPrintClient c = client();
        try {
            return action.apply(c);
        } catch (QlPrintException e) {
            log.warn("调用久火云印失败：{}", e.getMessage());
            if (e.userMessage() == null) {
                throw new ServiceException(PrintErrorCode.QL_PRINT_UNAVAILABLE, e);
            }
            throw new ServiceException(PrintErrorCode.QL_PRINT_ERROR, e.userMessage());
        }
    }
}
