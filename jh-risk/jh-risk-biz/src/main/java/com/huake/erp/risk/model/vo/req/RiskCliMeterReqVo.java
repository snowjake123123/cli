package com.huake.erp.risk.model.vo.req;

import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * CLI 风控计量请求（GGXM-7458）
 *
 * <p>由主服务 Agent/CLI 渠道在已认证用户上下文中服务端调用，租户、组织、用户以网关注入/
 * Token 解析结果为准，本对象不接受调用方自行声明租户身份，也不接收客户名称、电话等原始敏感值，
 * 仅允许传递业务档案 ID/归一键。</p>
 *
 * @author 苗朝府
 * @since 2026-12-15
 */
@Data
public class RiskCliMeterReqVo implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 计量类型：FREQUENCY / DETAIL / LIST，见 {@code RiskCliMetricEnum}。
     */
    private String metricType;

    /**
     * 受控模块ID（risk_module.module_id），DETAIL/LIST 优先使用；与 requestUri 二选一。
     */
    private Long moduleId;

    /**
     * 业务请求路径/逻辑资源路径，moduleId 为空时复用网页模块路径匹配规则。
     */
    private String requestUri;

    /**
     * 档案归一键，DETAIL 必填。
     * <p>同一业务档案的详情、全景、联系人、跟进等子资源应归并为同一键，
     * 例如 {@code customer:10001}、邮件详情 {@code mail:20002}。</p>
     */
    private String archiveKey;

    /**
     * 本次列表/搜索实际返回的档案 ID 集合，LIST 使用；重复 ID 不重复计量，空列表不增加。
     */
    private List<String> archiveIds;

    /**
     * 批量查询规模权重，默认 1；批量命令按实际查询规模传入（服务端限制 1-100）。
     */
    private Integer weight;
}
