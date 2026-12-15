package com.huake.erp.mail.service.impl;

import cn.hutool.core.date.DateUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.mail.dao.MailServerAvailabilityMapper;
import com.huake.erp.mail.entity.MailBrand;
import com.huake.erp.mail.entity.MailServerAvailability;
import com.huake.erp.mail.enums.MailServerRegionEnum;
import com.huake.erp.mail.service.MailBrandService;
import com.huake.erp.mail.service.MailServerAvailabilityService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.net.ConnectException;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.net.SocketTimeoutException;
import java.net.UnknownHostException;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 邮箱服务器可用性服务实现类
 *
 * @author 杨海生
 * @since 2025-7-28
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MailServerAvailabilityServiceImpl extends ServiceImpl<MailServerAvailabilityMapper, MailServerAvailability>
        implements MailServerAvailabilityService {

    private static final Integer MAX_RECORDS_PER_TYPE = 3;
    private static final Long TIMEOUT_DURATION = -1L;
    private static final String TEST_RESULT_SUCCESS = "success";
    private static final String TEST_RESULT_UNREACHABLE = "unreachable";

    private final MailBrandService mailBrandService;

    @Resource
    private MailServerAvailabilityMapper mailServerAvailabilityMapper;

    private String region;

    @Override
    public void saveTestResult(Long mailBrandId, String testType, Long testDuration, String testResult, Long testId) {
        // 获取下一个测试序号
        Integer nextTestSequence = baseMapper.getNextTestSequence(mailBrandId, testType);

        // 保存测试结果
        MailServerAvailability availability = MailServerAvailability.builder()
                .id(IdWorker.getId())
                .mailBrandId(mailBrandId)
                .testType(testType)
                .testDuration(testDuration)
                .testResult(testResult)
                .testId(testId)
                .testSequence(nextTestSequence)
                .createTime(new Date())
                .build();
        save(availability);
    }

    @Override
    public List<MailServerAvailability> getLatestRecords(Long mailBrandId, String testType, Integer limit) {
        return baseMapper.selectLatestRecords(mailBrandId, testType, limit);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void mailServer(Long testId) {
        log.info("开始维护邮箱服务器可用性数据,开始时间：{}", DateUtil.now());
        long startTime = System.currentTimeMillis();

        try {
            // 查询重试次数大于1的邮箱品牌
            List<MailBrand> brands = mailBrandService.getListByRetryCountGreaterThan(1);
            if (brands.isEmpty()) {
                log.info("没有找到邮箱品牌数据，跳过维护任务");
                return;
            }

            // 收集所有唯一的服务器信息并去重
            Map<String, Map<String, Long>> serverTestResults = new HashMap<>();
            Set<String> uniqueServers = new HashSet<>();

            for (MailBrand brand : brands) {
                if (brand.getSmtpHost() != null && brand.getSmtpPort() != null) {
                    uniqueServers.add(brand.getSmtpHost() + ":" + brand.getSmtpPort());
                }
                if (brand.getImapHost() != null && brand.getImapPort() != null) {
                    uniqueServers.add(brand.getImapHost() + ":" + brand.getImapPort());
                }
            }

            // 对每个唯一服务器进行测试
            for (String server : uniqueServers) {
                String[] hostPort = server.split(":");
                if (hostPort.length == 2) {
                    String host = hostPort[0];
                    Integer port = Integer.parseInt(hostPort[1]);
                    // 进行测试
                    Map<String, Long> results = new HashMap<>();
                    //开始国内测试
                    Long domesticResult = testSingleServer(host, port);
                    results.put(MailServerRegionEnum.DOMESTIC.getCode(), domesticResult);
                    //开启代理进行测试 todo
                    Long overseasResult = testSingleServer(host, port);
                    results.put(MailServerRegionEnum.OVERSEAS.getCode(), overseasResult);
                    serverTestResults.put(server, results);
                }
            }

            // 根据测试结果更新每个品牌的信息
            for (MailBrand brand : brands) {
                updateBrandBasedOnServerResults(brand, serverTestResults, testId);
            }

            log.info("邮箱服务器可用性数据维护完成，共处理 {} 个品牌，{} 个唯一服务器，耗时：{} 毫秒",
                    brands.size(), uniqueServers.size(), System.currentTimeMillis() - startTime);

        } catch (Exception e) {
            log.error("维护邮箱服务器可用性数据失败", e);
            throw e;
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void mailServer(Boolean enableOverseasTest) {
        Long testId = IdWorker.getId();
        log.info("开始维护邮箱服务器可用性数据，是否开启国外测试：{}，测试id：{}", enableOverseasTest, testId);
        // 进行测试
        mailServer(testId);

    }

    /**
     * 根据服务器测试结果更新品牌信息
     *
     * @param brand             邮箱品牌
     * @param serverTestResults 服务器测试结果（只包含国内测试结果）
     * @param testId            测试id
     */
    private void updateBrandBasedOnServerResults(MailBrand brand, Map<String, Map<String, Long>> serverTestResults, Long testId) {
        log.info("开始更新邮箱品牌：{}", brand.getBrandName());

        Long domesticDuration = null;
        Long overseasDuration = null;

        // 收集该品牌相关的所有服务器
        Set<String> brandServers = new HashSet<>();
        if (brand.getSmtpHost() != null && brand.getSmtpPort() != null) {
            brandServers.add(brand.getSmtpHost() + ":" + brand.getSmtpPort());
        }
        if (brand.getImapHost() != null && brand.getImapPort() != null) {
            brandServers.add(brand.getImapHost() + ":" + brand.getImapPort());
        }

        // 计算测试结果（取最高延迟，如果有服务器不可用则为-1）
        for (String server : brandServers) {
            Map<String, Long> serverResults = serverTestResults.get(server);
            if (serverResults != null) {
                Long domesticResult = serverResults.get(region);

                // 如果有任何服务器不可用，则整体不可用
                if (domesticResult != null && domesticResult <= 0) {
                    domesticDuration = TIMEOUT_DURATION;
                } else if (domesticDuration == null || (domesticResult != null && domesticResult > domesticDuration)) {
                    domesticDuration = domesticResult;
                }
            }
        }

        // 保存测试结果
        String domesticResult = (domesticDuration != null && domesticDuration > 0) ? TEST_RESULT_SUCCESS : TEST_RESULT_UNREACHABLE;
        saveTestResult(brand.getId(), region,
                domesticDuration != null ? domesticDuration : TIMEOUT_DURATION, domesticResult, testId);

        // 清理旧记录，保留最新3条
        baseMapper.deleteOldestRecords(brand.getId(), region, MAX_RECORDS_PER_TYPE);
        //查询是否有今天的测试记录
        if (MailServerRegionEnum.DOMESTIC.getCode().equals(region)) {
            overseasDuration = getTestDuration(testId, MailServerRegionEnum.OVERSEAS.getCode());
        } else {
            domesticDuration = getTestDuration(testId, MailServerRegionEnum.DOMESTIC.getCode());
        }
        // 更新品牌表的相关字段
        updateBrandServerRegion(brand, domesticDuration, overseasDuration);

        log.info("邮箱品牌：{} 更新完成", brand.getBrandName());
    }

    private Long getTestDuration(Long testId, String region) {
        return mailServerAvailabilityMapper.selectObjs(
                        new LambdaQueryWrapper<MailServerAvailability>()
                                .select(MailServerAvailability::getTestDuration)
                                .eq(MailServerAvailability::getTestId, testId)
                                .eq(MailServerAvailability::getTestType, region)
                                .last("LIMIT 1")
                )
                .stream()
                .findFirst()
                .map(obj -> obj instanceof Number ? ((Number) obj).longValue() : null)
                .orElse(null);
    }

    /**
     * 测试单个服务器连通性
     *
     * @param host 服务器地址
     * @param port 服务器端口
     * @return 连接耗时（毫秒），失败返回-1
     */
    private Long testSingleServer(String host, Integer port) {
        long startTime = System.currentTimeMillis();

        try (Socket socket = new Socket()) {
            // 设置连接超时时间为3秒
            socket.connect(new InetSocketAddress(host, port), 3000);
            long connectTime = System.currentTimeMillis() - startTime;

            log.info("服务器连通性测试成功: {}:{}, 耗时: {}ms", host, port, connectTime);
            return connectTime;

        } catch (SocketTimeoutException e) {
            log.warn("服务器连接超时: {}:{}", host, port);
            return -1L;
        } catch (ConnectException e) {
            log.warn("服务器连接被拒绝: {}:{}", host, port);
            return -1L;
        } catch (UnknownHostException e) {
            log.warn("服务器地址无法解析: {}", host);
            return -1L;
        } catch (Exception e) {
            log.warn("服务器连接失败: {}:{}, 错误: {}", host, port, e.getMessage());
            return -1L;
        }
    }

    /**
     * 更新品牌表的服务器区域和重试相关字段
     * 对比国内外测试结果，保留延迟更小的记录
     *
     * @param brand            邮箱品牌
     * @param domesticDuration 国内测试耗时
     * @param overseasDuration 国外测试耗时
     */
    private void updateBrandServerRegion(MailBrand brand, Long domesticDuration, Long overseasDuration) {
        String newRegion = MailServerRegionEnum.DOMESTIC.getCode(); //都不可达时默认国内
        Integer newRetryCount = brand.getRetryCount();
        int newOverseasRetryEnabled;
        Long bestDuration = domesticDuration;
        // 确定服务器区域并保留延迟更小的记录
        if (domesticDuration != null && overseasDuration != null) {
            if (domesticDuration > 0 && overseasDuration > 0) {
                // 两个区域都可用，选择延迟更小的
                if (domesticDuration <= overseasDuration) {
                    newRegion = MailServerRegionEnum.DOMESTIC.getCode();
                } else {
                    newRegion = MailServerRegionEnum.OVERSEAS.getCode();
                    bestDuration = overseasDuration;
                }
            } else if (domesticDuration > 0) {
                // 只有国内可用
                newRegion = MailServerRegionEnum.DOMESTIC.getCode();
            } else if (overseasDuration > 0) {
                // 只有国外可用
                newRegion = MailServerRegionEnum.OVERSEAS.getCode();
                bestDuration = overseasDuration;
            } else {
                // 都不可达时默认国内
                newRegion = MailServerRegionEnum.DOMESTIC.getCode();
            }
        } else if (domesticDuration != null && domesticDuration > 0) {
            newRegion = MailServerRegionEnum.DOMESTIC.getCode();
        } else if (overseasDuration != null && overseasDuration > 0) {
            newRegion = MailServerRegionEnum.OVERSEAS.getCode();
            bestDuration = overseasDuration;
        }
        List<MailServerAvailability> latestRecords = getLatestRecords(brand.getId(), region, MAX_RECORDS_PER_TYPE);
        // 检查是否稳定，如果稳定且重试次数大于1，则降低重试次数
        if (isStable(brand.getId(), latestRecords, newRegion) && newRetryCount > 1) {
            newRetryCount--;
        } else {
            // 如果最近三次记录全部为 unreachable，则将重试次数设置为 0
            boolean allUnreachable = latestRecords != null
                    && latestRecords.size() >= MAX_RECORDS_PER_TYPE
                    && latestRecords.stream().allMatch(r -> TEST_RESULT_UNREACHABLE.equals(r.getTestResult()));
            if (allUnreachable) {
                newRetryCount = 0;
            }
        }

        // 更新是否国外重试字段
        if (MailServerRegionEnum.DOMESTIC.getCode().equals(newRegion) && newRetryCount > 1) {
            newOverseasRetryEnabled = 0; // 重试
        } else {
            newOverseasRetryEnabled = 1; // 不重试
        }
        // 更新品牌信息
        mailBrandService.updateMailServerRegion(brand.getId(), newRegion, newRetryCount, newOverseasRetryEnabled);

        log.info("更新邮箱品牌：{} 品牌id:{} 服务器区域：{} 重试次数：{} 是否国外重试：{} 最佳延迟：{}ms",
                brand.getBrandName(), brand.getId(), newRegion, newRetryCount, newOverseasRetryEnabled, bestDuration);
    }

    /**
     * 获取指定品牌和区域的最新测试记录
     *
     * @param brandId 品牌ID
     * @param region  区域代码
     * @param limit   限制数量
     * @return 最新测试记录列表
     */
    private List<MailServerAvailability> getLatestRecords(Long brandId, String region, int limit) {
        try {
            LambdaQueryWrapper<MailServerAvailability> queryWrapper = new LambdaQueryWrapper<>();

            queryWrapper.select(MailServerAvailability::getTestResult, MailServerAvailability::getTestDuration)
                    .eq(MailServerAvailability::getMailBrandId, brandId)
                    .eq(MailServerAvailability::getTestType, region)
                    .orderByDesc(MailServerAvailability::getCreateTime)
                    .last("LIMIT " + limit);
            return baseMapper.selectList(queryWrapper);
        } catch (Exception e) {
            log.error("获取最新测试记录失败，品牌ID：{}，区域：{}", brandId, region, e);
            return new ArrayList<>();
        }
    }

    /**
     * 判断指定品牌在指定区域是否稳定
     * 稳定的定义：最近3次测试都成功
     *
     * @param brandId       品牌ID
     * @param latestRecords 最新测试记录列表
     * @param region        区域代码
     * @return 是否稳定
     */
    private boolean isStable(Long brandId, List<MailServerAvailability> latestRecords, String region) {
        try {
            if (latestRecords.size() < MAX_RECORDS_PER_TYPE) {
                return false;
            }

            // 检查最近3次测试是否都成功
            for (MailServerAvailability record : latestRecords) {
                if (!TEST_RESULT_SUCCESS.equals(record.getTestResult()) ||
                        record.getTestDuration() == null ||
                        record.getTestDuration() <= 0) {
                    return false;
                }
            }

            return true;
        } catch (Exception e) {
            log.error("判断品牌ID：{} 区域：{} 稳定性失败", brandId, region, e);
            return false;
        }
    }
}
