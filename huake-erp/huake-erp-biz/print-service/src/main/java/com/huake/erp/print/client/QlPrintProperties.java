package com.huake.erp.print.client;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * ql-print 接入配置（ConfigMap：QL_PRINT_BASE_URL、QL_PRINT_APP_ID、QL_PRINT_PUBLIC_PATH；Secret：QL_PRINT_APP_SECRET）。
 * 没配 base-url 时新版打印不可用，启动时也不注册字典。
 *
 * @author kian
 * @since 2026-11-02
 */
@Data
@Component
@ConfigurationProperties(prefix = "ql-print")
public class QlPrintProperties {

    /** ql-print 集群内地址，例如 http://server-print:4310 */
    private String baseUrl;

    /** 在 ql-print 登记的接入方编码 */
    private String appId = "jiufire-erp";

    /** 接入方密钥（与 ql-print 登记时的一致） */
    private String appSecret;

    /** ql-print 页面的路径前缀（与 ERP 前端同一域名），换票据时 next 只能以它开头 */
    private String publicPath = "/print";

    /** 久火云印右上角显示的所属系统名称（QL_PRINT_SYSTEM_NAME） */
    private String systemName = "久火 ERP";

    /** 浏览器打开 ql-print 的源地址；与 ERP 前端同域部署时留空（返回相对地址），本地联调时填 ql-print 的地址 */
    private String publicOrigin;

    /**
     * 是否已配置
     *
     * @return 配了地址和密钥时 true
     */
    public boolean enabled() {
        return baseUrl != null && !baseUrl.isBlank() && appSecret != null && !appSecret.isBlank();
    }
}
