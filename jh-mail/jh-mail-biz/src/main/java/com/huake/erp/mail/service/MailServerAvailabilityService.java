package com.huake.erp.mail.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.huake.erp.mail.entity.MailServerAvailability;

import java.util.List;

/**
 * 邮箱服务器可用性服务接口
 *
 * @author 杨海生
 * @since 2025-7-28
 */
public interface MailServerAvailabilityService extends IService<MailServerAvailability> {

    /**
     * 保存测试结果并维护记录数量
     *
     * @param mailBrandId  邮箱品牌ID
     * @param testType     测试类型
     * @param testDuration 测试耗时
     * @param testResult   测试结果
     * @param testId       测试ID
     */
    void saveTestResult(Long mailBrandId, String testType, Long testDuration, String testResult, Long testId);

    /**
     * 查询指定品牌和测试类型的最新记录
     *
     * @param mailBrandId 邮箱品牌ID
     * @param testType    测试类型
     * @param limit       限制条数
     * @return 可用性记录列表
     */
    List<MailServerAvailability> getLatestRecords(Long mailBrandId, String testType, Integer limit);

    /**
     * 维护邮箱服务器可用性数据
     * 执行所有邮箱品牌的可用性测试
     */
    void mailServer(Long testId);

    /**
     * 维护邮箱服务器可用性数据（支持国外测试）
     * 执行所有邮箱品牌的可用性测试，支持国内外分布式测试
     *
     * @param enableOverseasTest 是否开启国外测试
     */
    void mailServer(Boolean enableOverseasTest);
}
