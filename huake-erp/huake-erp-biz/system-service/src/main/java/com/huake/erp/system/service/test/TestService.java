package com.huake.erp.system.service.test;

import com.huake.erp.file.api.feign.RemoteFileService;
import com.huake.erp.model.base.response.BaseResult;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 测试服务类
 *
 * @author xiaokang
 * @since 2025-12-15
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class TestService {

    private final RemoteFileService remoteFileService;

    private final RemoteMailLoadBalancerTestService remoteMailLoadBalancerTestService;

    public BaseResult<Object> test(List<String> keys) {
        try {
            log.info("keys:{}", keys);
            return BaseResult.ofSuccess(keys);
        } catch (Exception e) {
            log.error(e.getMessage(), e);
            throw new RuntimeException(e);
        }
    }

    public BaseResult<Object> testFeign(List<String> keys) {
        List<String> strings = null;
        try {
            log.info("keys:{}", keys);
            strings = remoteFileService.testFeign();
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
        return BaseResult.ofSuccess(strings);
    }

    /**
     * 调用邮件服务负载均衡测试接口
     *
     * @return 当前处理请求的邮件服务实例信息
     */
    public BaseResult<Object> testMailLoadBalancer() {
        log.info("调用邮件服务负载均衡测试接口");
        return remoteMailLoadBalancerTestService.getCurrentInstance();
    }

}
