package com.huake.erp.mail.service;

import com.alibaba.cloud.nacos.NacosDiscoveryProperties;
import com.huake.erp.mail.vo.MailLoadBalancerInstanceRespVo;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.lang.management.ManagementFactory;

/**
 * 邮件负载均衡测试服务
 *
 * @author 杨海生
 * @since 2026-07-21
 */
@Service
@RequiredArgsConstructor
public class MailLoadBalancerTestService {

    private static final String NODE_NAME_METADATA_KEY = "node-name";

    private final NacosDiscoveryProperties nacosDiscoveryProperties;

    /**
     * 获取当前邮件服务实例信息
     *
     * @return 当前邮件服务实例信息
     */
    public MailLoadBalancerInstanceRespVo getCurrentInstance() {
        MailLoadBalancerInstanceRespVo instanceInfo = new MailLoadBalancerInstanceRespVo();
        instanceInfo.setServiceName(nacosDiscoveryProperties.getService());
        instanceInfo.setNodeName(nacosDiscoveryProperties.getMetadata().get(NODE_NAME_METADATA_KEY));
        instanceInfo.setIp(nacosDiscoveryProperties.getIp());
        instanceInfo.setPort(nacosDiscoveryProperties.getPort());
        // PID和启动时间用于区分同一IP、端口重启前后的不同进程。
        instanceInfo.setProcessId(ProcessHandle.current().pid());
        instanceInfo.setProcessStartTime(ManagementFactory.getRuntimeMXBean().getStartTime());
        instanceInfo.setResponseTime(System.currentTimeMillis());
        return instanceInfo;
    }
}
