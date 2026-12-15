package com.huake.erp.system.service.logistics;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.http.HttpStatus;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.common.redis.util.RedisUtil;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.msg.AdminErrorCode;
import com.huake.erp.model.base.vo.PageVO;
import com.huake.erp.model.system.entity.SysLogisticsTrackRecord;
import com.huake.erp.model.system.entity.TenantQuota;
import com.huake.erp.model.system.entity.buildin.MLogisticsCompanyInfo;
import com.huake.erp.model.system.enums.ExpressageQueryStatusEnum;
import com.huake.erp.model.system.enums.LogostocsTrackApiCallCompanyEnum;
import com.huake.erp.model.system.vo.req.SysLogisticsTrackRecordReqVo;
import com.huake.erp.model.system.vo.resp.ExpressageCompanyCourierResponse;
import com.huake.erp.model.system.vo.resp.ExpressageCompanyResponse;
import com.huake.erp.model.system.vo.resp.SysLogisticsTrackRecordRespVo;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.dao.MLogisticsCompanyMapper;
import com.huake.erp.system.service.TenantQuotaService;
import com.huake.erp.system.util.ExpressageUtil;
import com.kuaidi100.sdk.contant.CompanyConstant;
import com.kuaidi100.sdk.response.QueryTrackResp;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

/**
 * 快递查询服务层
 *
 * @author yuan.y
 * @version 1.0
 * @since 2025-05-15
 */
@Slf4j
@Service
public class SysLogisticsQueryService {

    @Resource
    private TenantQuotaService tenantQuotaService;

    @Resource
    private MLogisticsCompanyMapper logisticsCompanyMapper;

    @Resource
    private SysLogisticsTrackRecordService sysLogisticsTrackRecordService;

    public List<ExpressageCompanyCourierResponse> queryExpressage(List<SysLogisticsTrackRecordReqVo> reqVOs) {
        if (CollUtil.isEmpty(reqVOs)) {
            return new ArrayList<>();
        }
        List<ExpressageCompanyCourierResponse> courierResponses = new ArrayList<>();
        SecurityUserInfo user = SecurityUtil.getUser();

        // 判断是否是单个运单号
        Boolean isSingleRequest = reqVOs.size() == 1;
        List<SysLogisticsTrackRecord> records = new ArrayList<>();
        for (SysLogisticsTrackRecordReqVo i : reqVOs) {

            // 记录查询记录
            SysLogisticsTrackRecord trackRecord = new SysLogisticsTrackRecord();
            trackRecord.setId(IdWorker.getId());
            trackRecord.setLogisticsNo(i.getNumbers());
            trackRecord.setSysLogisticsCompanyName(i.getName());
            trackRecord.setSysLogisticsCompanyCode(i.getSysLogisticsCompanyCode());
            trackRecord.setApiCallCompanyCode(LogostocsTrackApiCallCompanyEnum.KUAIDI100.getCode());
            trackRecord.setApiCallRelationCode(i.getComCode());
            trackRecord.setLogisticsPhone(i.getPhone());
            trackRecord.setQueryTime(new Date());

            if (CharSequenceUtil.isNotBlank(i.getComCode())
                    && i.getComCode().toLowerCase().contains(CompanyConstant.SF)
                    && CharSequenceUtil.isBlank(i.getPhone())) {
                ExpressageCompanyCourierResponse courierResponse = new ExpressageCompanyCourierResponse();
                courierResponse.setMessage("顺丰快递需要手机号");
                courierResponse.setNu(i.getNumbers().trim());
                courierResponse.setCompanyCnName(i.getName());
                courierResponses.add(courierResponse);
                trackRecord.setApiQueryStatus(ExpressageQueryStatusEnum.FAILED_PARAMETER.getCode());
                trackRecord.setQueryResult(Boolean.FALSE);
                records.add(trackRecord);
                continue;
            }

            if (CharSequenceUtil.isBlank(i.getComCode())) {
                ExpressageCompanyCourierResponse courierResponse = new ExpressageCompanyCourierResponse();
                courierResponse.setMessage("缺少物流公司对应的 快递100编码");
                courierResponse.setNu(i.getNumbers().trim());
                courierResponse.setCompanyCnName(i.getName());
                courierResponses.add(courierResponse);
                trackRecord.setApiQueryStatus(ExpressageQueryStatusEnum.FAILED_PARAMETER.getCode());
                trackRecord.setQueryResult(Boolean.FALSE);
                records.add(trackRecord);
                continue;
            }

            String nu = i.getNumbers().trim();
            String kuaidi100code = i.getComCode().trim();
            String redisKey = "query_log:" + user.getTenantId() + ":" + kuaidi100code + ":" + nu;

            boolean shouldDeduct = false;
            Boolean exists = RedisUtil.hasKey(redisKey);
            if (exists == null || !exists) {
                // key不存在，需要扣减次数，并且添加 key
                Boolean setResult = RedisUtil.strSetIfAbsent(redisKey, 1, TimeUnit.DAYS.toSeconds(40));
                if (Boolean.TRUE.equals(setResult)) {
                    shouldDeduct = true;
                }
            }

            // 扣减配额
            if (shouldDeduct) {
                try {
                    boolean success = deductQuotaWithDBUpdate(user);
                    if (!success) {
                        trackRecord.setApiQueryStatus(ExpressageQueryStatusEnum.FAILED_QUOTA_EXCEEDED.getCode());
                        trackRecord.setQueryResult(Boolean.FALSE);
                        records.add(trackRecord);
                        if (isSingleRequest) {
                            // 特殊处理，如果是单个请求，余额不足则抛出异常
                            throw new ServiceException(AdminErrorCode.E16692);
                        } else {
                            ExpressageCompanyCourierResponse courierResponse = new ExpressageCompanyCourierResponse();
                            courierResponse.setNu(nu);
                            courierResponse.setMessage("当前租户可用余量不足，请充值");
                            courierResponses.add(courierResponse);
                            log.warn("租户【{}】配额不足，无法查询单号：{}", user.getTenantId(), nu);

                            // 首次添加，扣除失败则 删除redisKey
                            RedisUtil.delete(redisKey);
                            continue;
                        }
                    }
                } catch (ServiceException e) {
                    RedisUtil.delete(redisKey);
                    throw e;
                } catch (Exception e) {
                    log.error("配额扣减失败，单号：{}", nu, e);
                    // 首次添加，扣除失败则 删除redisKey
                    RedisUtil.delete(redisKey);
                    continue;
                }
            }

            // 查询物流信息
            if (CharSequenceUtil.isNotBlank(i.getComCode())) {
                doQueryTrack(i, courierResponses, trackRecord, nu);
            }
            records.add(trackRecord);
        }
        sysLogisticsTrackRecordService.saveBatch(records);

        return courierResponses;
    }

    private static void doQueryTrack(SysLogisticsTrackRecordReqVo i,
                                     List<ExpressageCompanyCourierResponse> courierResponses,
                                     SysLogisticsTrackRecord trackRecord,
                                     String nu) {
        try {
            QueryTrackResp queryTrackResp = ExpressageUtil.testQueryTrack(i.getComCode(), i.getNumbers(), i.getPhone());
            if (ObjectUtil.isNotNull(queryTrackResp) && CollUtil.isNotEmpty(queryTrackResp.getData())) {
                ExpressageCompanyCourierResponse expressageCourierInfo = ExpressageUtil.getExpressageCourierInfo(queryTrackResp);
                courierResponses.add(expressageCourierInfo);
                trackRecord.setApiQueryStatus(ExpressageQueryStatusEnum.SUCCESS_HAS_TRACE.getCode());
                trackRecord.setQueryResult(Boolean.TRUE);
            } else {
                ExpressageCompanyCourierResponse courierResponse = new ExpressageCompanyCourierResponse();
                courierResponse.setMessage(queryTrackResp != null ? queryTrackResp.getMessage() : "暂无物流信息");
                courierResponse.setNu(nu);
                courierResponse.setCompanyCnName(i.getName());
                courierResponses.add(courierResponse);
                trackRecord.setApiQueryStatus(ExpressageQueryStatusEnum.SUCCESS_NO_TRACE.getCode());
                trackRecord.setQueryResult(Boolean.FALSE);
            }
        } catch (Exception e) {
            ExpressageCompanyCourierResponse courierResponse = new ExpressageCompanyCourierResponse();
            courierResponse.setNu(nu);
            courierResponse.setCompanyCnName(i.getName());
            courierResponse.setMessage("查询失败：" + e.getMessage());
            courierResponses.add(courierResponse);
            trackRecord.setApiQueryStatus(ExpressageQueryStatusEnum.FAILED_UNKNOWN.getCode());
            trackRecord.setQueryResult(Boolean.FALSE);
        }
    }

    private boolean deductQuotaWithDBUpdate(SecurityUserInfo userInfo) {
        Long tenantId = userInfo.getTenantId();
        String quotaKey = "quota:tenant:" + tenantId;
        String lockKey = "lock:quota:deduct:" + tenantId;

        Boolean tryLock = false;
        try {
            // 尝试获取分布式锁，防止并发扣减配额
            tryLock = RedisUtil.tryLock(lockKey, 1, NumberConstants.TEN, TimeUnit.SECONDS);
            // 如果未能成功获取锁，说明可能有其他线程正在处理该租户的配额扣减
            if (Boolean.FALSE.equals(tryLock)) {
                log.warn("租户【{}】获取分布式锁失败，可能正在执行中", tenantId);
                return false;
            }

            // 尝试从 Redis 中扣减配额
            // 如果 Redis 中没有配额记录（可能是初次使用或缓存失效），则从数据库中加载当前配额
            if (Boolean.FALSE.equals(RedisUtil.hasKey(quotaKey))) {
                Long dbQuota = getQuotaFromDatabase(tenantId);
                // 如果数据库中也没有可用配额（为 null 或负数），则无法继续操作
                if (dbQuota == null || dbQuota < 0) {
                    return false;
                }
                // 将数据库中的配额写入 Redis，设置初始值
                RedisUtil.strSet(quotaKey, dbQuota);
            }
            // 再次尝试扣减 Redis 中的配额
            Long remaining = RedisUtil.strDecrement(quotaKey);

            if (remaining == null) {
                // Redis 扣减失败（如网络异常等），此时不能确定是否真的发生了扣减
                log.warn("租户【{}】配额扣减失败，Redis 操作异常或超时，无法安全回滚", tenantId);
                return false;
            }

            if (remaining < 0) {
                // 只有当确实发生了有效扣减，并且配额不足时才回滚
                RedisUtil.strIncrement(quotaKey); // 回滚
                return false;
            }

            // 更新数据库配额
            if (Boolean.FALSE.equals(tenantQuotaService.expend(tenantId))) {
                RedisUtil.strIncrement(quotaKey); // 回滚
                return false;
            }
            return true;

        } catch (Exception e) {
            log.error("配额扣减异常，租户ID：{}", tenantId, e);
            return false;
        } finally {
            if (Boolean.TRUE.equals(tryLock)) {
                RedisUtil.unlock(lockKey, 1);
            }
        }
    }

    private Long getQuotaFromDatabase(Long tenantId) {
        TenantQuota tenantQuota = tenantQuotaService.getBaseMapper().selectById(tenantId);
        if (ObjectUtil.isNotNull(tenantQuota)) {
            return tenantQuota.getAvailableCount();
        }
        return 0L;
    }

    public List<ExpressageCompanyResponse> query100CompanyName(List<String> numbers) {
        List<ExpressageCompanyResponse> courierResponses = new ArrayList<>();
        if (CollUtil.isNotEmpty(numbers)) {
            numbers.stream().distinct().forEach(i -> {
                ExpressageCompanyResponse expressageCompanyResponse = ExpressageUtil.queryExpressCompany(i.trim());
                if (StrUtil.toString(HttpStatus.HTTP_OK).equals(expressageCompanyResponse.getReturnCode())
                        && CollUtil.isNotEmpty(expressageCompanyResponse.getExpressCompanies())) {
                    courierResponses.add(expressageCompanyResponse);
                }
            });
        }
        return courierResponses;
    }

    public Page<MLogisticsCompanyInfo> queryBuiltInCompanyName(PageVO reqVo) {
        Page<MLogisticsCompanyInfo> reqPage = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        return logisticsCompanyMapper.queryBuiltInCompanyName(reqVo, reqPage);
    }

    public List<SysLogisticsTrackRecordRespVo> queryTrackRecord(List<String> numbers) {
        if (CollUtil.isEmpty(numbers)) {
            return new ArrayList<>();
        }
        List<SysLogisticsTrackRecord> records = sysLogisticsTrackRecordService.queryTrackRecord(numbers);
        Map<String, SysLogisticsTrackRecord> recordMap = records.stream()
                .collect(Collectors.toMap(
                        SysLogisticsTrackRecord::getLogisticsNo,
                        record -> record,
                        (existing, replacement) -> existing
                ));

        List<SysLogisticsTrackRecordRespVo> result = new ArrayList<>(numbers.size());
        for (String no : numbers) {
            SysLogisticsTrackRecordRespVo vo = new SysLogisticsTrackRecordRespVo();
            vo.setNumbers(no);
            vo.setLengthPre(no != null ? no.length() : 0);

            // 判断是否有记录
            SysLogisticsTrackRecord record = recordMap.get(no);
            if (ObjectUtil.isNotNull(record)) {
                vo.setHasRecord(true);
                vo.setName(record.getSysLogisticsCompanyName());
                vo.setApiCallCompanyCode(record.getSysLogisticsCompanyCode());
                vo.setComCode(record.getApiCallRelationCode());
                vo.setPhone(record.getLogisticsPhone());
            } else {
                vo.setHasRecord(false);
                vo.setName(null);
                vo.setApiCallCompanyCode(null);
                vo.setApiCallCompanyCode(null);
                vo.setComCode(null);
            }
            result.add(vo);
        }
        return result;
    }
}
