package com.huake.erp.asset.ops.controller;

import com.huake.erp.asset.ops.model.AssetTestDataCleanReport;
import com.huake.erp.asset.ops.model.AssetTestDataCleanRequest;
import com.huake.erp.asset.ops.service.AssetTestDataCleanService;
import com.huake.erp.model.base.annotation.IgnoreAuth;
import com.huake.erp.model.base.response.BaseResult;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import java.net.Inet6Address;
import java.net.InetAddress;
import java.net.UnknownHostException;

/**
 * 资产测试数据清理入口（仅限集群内部调用）。
 *
 * <p>面向生产环境组织（如西安盖文电子科技有限公司）造数测试后的清理：按组织 ID 删除资产六大菜单
 * （资产档案/采购/入库/领用/归还/处置）在指定日期之前的数据。先 preview 预览，
 * 再带二次确认 execute 物理删除。</p>
 *
 * <p><b>内外网隔离</b>：路径 {@code /internal/**} 不匹配 jh-gateway 的任何路由规则
 * （网关仅转发 /api/** 等），外网经网关无法到达；同时强制校验 TCP 来源地址必须是
 * 集群内网段（RFC1918 / 回环 / 链路本地），只信 {@code getRemoteAddr()}、不解析可被
 * 伪造的 X-Forwarded-For，纵深防御绕过网关直连服务端口的外部请求。集群内通过
 * 服务名/Pod IP/port-forward 直接调用，无需登录态与密钥。</p>
 *
 * @author mcf
 * @since 2026-12-10
 */
@Slf4j
@RestController
@IgnoreAuth
@Api(tags = "资产测试数据清理（集群内部运维）")
@RequestMapping("/internal/asset-test-data-clean")
public class AssetTestDataCleanController {

    @Resource
    private AssetTestDataCleanService assetTestDataCleanService;

    @PostMapping("/preview")
    @ApiOperation("预览将删除的资产测试数据范围，不删除任何数据（仅集群内可调用）")
    public BaseResult<AssetTestDataCleanReport> preview(@RequestBody AssetTestDataCleanRequest request,
                                                        HttpServletRequest httpRequest) {
        requireClusterSource(httpRequest);
        return respond(() -> assetTestDataCleanService.preview(request));
    }

    @PostMapping("/execute")
    @ApiOperation("物理删除资产测试数据：confirmOrgId 必须与 orgId 完全一致（仅集群内可调用）")
    public BaseResult<AssetTestDataCleanReport> execute(@RequestBody AssetTestDataCleanRequest request,
                                                        HttpServletRequest httpRequest) {
        requireClusterSource(httpRequest);
        if (request != null) {
            log.warn("收到资产测试数据物理删除请求 组织={} 截止={} 来源={}",
                    request.getOrgId(), request.getBeforeDate(), httpRequest.getRemoteAddr());
        }
        return respond(() -> assetTestDataCleanService.execute(request));
    }

    /**
     * 业务侧用 ResponseStatusException 携带可读原因（参数错误、存在阻断项等）。全局异常处理会把它
     * 兜底成固定 500「服务异常」从而吞掉真实原因，这里统一转换为带原始消息的 BaseResult 返回调用方。
     */
    private BaseResult<AssetTestDataCleanReport> respond(java.util.function.Supplier<AssetTestDataCleanReport> action) {
        try {
            return BaseResult.ofSuccess(action.get());
        } catch (ResponseStatusException exception) {
            log.warn("资产测试数据清理请求被拒绝: {}", exception.getReason());
            return BaseResult.ofFail(exception.getStatus().value(), exception.getReason());
        }
    }

    /**
     * 仅允许集群内网段来源调用。只取 TCP 对端地址，不信任 X-Forwarded-For（外部可伪造）。
     */
    private void requireClusterSource(HttpServletRequest request) {
        String remoteAddr = request.getRemoteAddr();
        if (!isClusterAddress(remoteAddr)) {
            log.warn("拒绝非集群内网来源访问资产清理接口：{}", remoteAddr);
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "资源不存在");
        }
    }

    /**
     * 判断是否为集群内网地址：IPv4 回环/站点私有(RFC1918)/链路本地，IPv6 回环/链路本地/唯一本地地址。
     */
    private boolean isClusterAddress(String remoteAddr) {
        if (remoteAddr == null || remoteAddr.isEmpty()) {
            return false;
        }
        try {
            InetAddress address = InetAddress.getByName(remoteAddr);
            if (address.isLoopbackAddress() || address.isAnyLocalAddress()
                    || address.isSiteLocalAddress() || address.isLinkLocalAddress()) {
                return true;
            }
            // IPv6 唯一本地地址 fc00::/7
            return address instanceof Inet6Address
                    && (remoteAddr.startsWith("fc") || remoteAddr.startsWith("fd"));
        } catch (UnknownHostException exception) {
            return false;
        }
    }
}
