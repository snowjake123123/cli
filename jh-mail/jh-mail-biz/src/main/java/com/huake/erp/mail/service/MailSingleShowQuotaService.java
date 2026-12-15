package com.huake.erp.mail.service;

import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.mail.constants.MassSingleShowConstants;
import com.huake.erp.mail.dao.MailSingleShowDailyQuotaMapper;
import com.huake.erp.mail.entity.MailSingleShowDailyQuota;
import com.huake.erp.mail.entity.MailSingleShowTask;
import com.huake.erp.mail.error.MailErrorCode;
import com.huake.erp.mail.util.MassSingleShowTimeUtil;
import com.huake.erp.mail.vo.send.MailSingleShowQuotaVo;
import lombok.AllArgsConstructor;
import lombok.Getter;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class MailSingleShowQuotaService {
    @Resource
    private MailSingleShowDailyQuotaMapper quotaMapper;

    public MailSingleShowQuotaVo query(Long tenantId, Long orgId, Long accountId,
                                       String quotaSubjectKey, LocalDate quotaDate) {
        MailSingleShowDailyQuota quota = quotaMapper.selectQuota(tenantId, orgId, quotaSubjectKey, quotaDate);
        if (quota == null) {
            quota = emptyQuota(tenantId, orgId, accountId, quotaSubjectKey, quotaDate);
        }
        return toVo(quota);
    }

    public MailSingleShowQuotaVo query(MailSingleShowTask task) {
        return query(task.getTenantId(), task.getOrgId(), task.getAccountId(),
                task.getQuotaSubjectKey(), task.getQuotaDate());
    }

    public MailSingleShowDailyQuota consume(MailSingleShowTask task, int count) {
        ensure(task, task.getQuotaDate());
        if (quotaMapper.consume(task.getTenantId(), task.getOrgId(), task.getQuotaSubjectKey(),
                task.getQuotaDate(), count) != 1) {
            throw new ServiceException(MailErrorCode.MASS_SINGLE_SHOW_QUOTA_INSUFFICIENT);
        }
        return queryEntity(task, task.getQuotaDate());
    }

    public MailSingleShowDailyQuota reserve(MailSingleShowTask task, int count) {
        ensure(task, task.getQuotaDate());
        if (quotaMapper.reserve(task.getTenantId(), task.getOrgId(), task.getQuotaSubjectKey(),
                task.getQuotaDate(), count) != 1) {
            throw new ServiceException(MailErrorCode.MASS_SINGLE_SHOW_QUOTA_INSUFFICIENT);
        }
        return queryEntity(task, task.getQuotaDate());
    }

    public void activate(MailSingleShowTask task) {
        if (quotaMapper.activateReserved(task.getTenantId(), task.getOrgId(), task.getQuotaSubjectKey(),
                task.getQuotaDate(), task.getRecipientCount()) != 1) {
            throw new ServiceException(MailErrorCode.MASS_SINGLE_SHOW_QUOTA_INCONSISTENT);
        }
    }

    @Transactional(rollbackFor = Exception.class)
    public QuotaMutationResult moveReservation(MailSingleShowTask task, boolean oldReserved,
                                               LocalDate newDate, int newCount) {
        LocalDate oldDate = task.getQuotaDate();
        int oldCount = task.getRecipientCount();
        List<LocalDate> dates = new ArrayList<>();
        if (oldReserved) {
            dates.add(oldDate);
        }
        if (!dates.contains(newDate)) {
            dates.add(newDate);
        }
        dates.sort(Comparator.naturalOrder());
        dates.forEach(date -> ensure(task, date));

        Map<LocalDate, MailSingleShowDailyQuota> locked = new LinkedHashMap<>();
        for (LocalDate date : dates) {
            locked.put(date, quotaMapper.selectQuotaForUpdate(task.getTenantId(), task.getOrgId(),
                    task.getQuotaSubjectKey(), date));
        }

        if (oldReserved && oldDate.equals(newDate)) {
            MailSingleShowDailyQuota quota = locked.get(oldDate);
            if (quota.getReservedCount() < oldCount) {
                throw new ServiceException(MailErrorCode.MASS_SINGLE_SHOW_QUOTA_INCONSISTENT);
            }
            int target = quota.getReservedCount() - oldCount + newCount;
            if (target < 0 || target + quota.getConsumedCount() > quota.getDailyLimit()
                    || setReserved(task, oldDate, target) != 1) {
                throw new ServiceException(MailErrorCode.MASS_SINGLE_SHOW_QUOTA_INSUFFICIENT);
            }
        } else {
            if (oldReserved) {
                MailSingleShowDailyQuota oldQuota = locked.get(oldDate);
                if (oldQuota.getReservedCount() < oldCount
                        || setReserved(task, oldDate, oldQuota.getReservedCount() - oldCount) != 1) {
                    throw new ServiceException(MailErrorCode.MASS_SINGLE_SHOW_QUOTA_INCONSISTENT);
                }
            }
            MailSingleShowDailyQuota newQuota = locked.get(newDate);
            int target = newQuota.getReservedCount() + newCount;
            if (target + newQuota.getConsumedCount() > newQuota.getDailyLimit()
                    || setReserved(task, newDate, target) != 1) {
                throw new ServiceException(MailErrorCode.MASS_SINGLE_SHOW_QUOTA_INSUFFICIENT);
            }
        }
        return new QuotaMutationResult(toVo(queryEntity(task, oldDate)), toVo(queryEntity(task, newDate)));
    }

    @Transactional(rollbackFor = Exception.class)
    public MailSingleShowQuotaVo releaseReservation(MailSingleShowTask task) {
        LocalDate quotaDate = task.getQuotaDate();
        ensure(task, quotaDate);
        MailSingleShowDailyQuota quota = quotaMapper.selectQuotaForUpdate(task.getTenantId(), task.getOrgId(),
                task.getQuotaSubjectKey(), quotaDate);
        if (quota.getReservedCount() < task.getRecipientCount()
                || setReserved(task, quotaDate, quota.getReservedCount() - task.getRecipientCount()) != 1) {
            throw new ServiceException(MailErrorCode.MASS_SINGLE_SHOW_QUOTA_INCONSISTENT);
        }
        return toVo(queryEntity(task, quotaDate));
    }

    private int setReserved(MailSingleShowTask task, LocalDate quotaDate, int count) {
        return quotaMapper.setReserved(task.getTenantId(), task.getOrgId(), task.getQuotaSubjectKey(),
                quotaDate, count);
    }

    private void ensure(MailSingleShowTask task, LocalDate quotaDate) {
        MailSingleShowDailyQuota quota = emptyQuota(task.getTenantId(), task.getOrgId(), task.getAccountId(),
                task.getQuotaSubjectKey(), quotaDate);
        quotaMapper.insertIfAbsent(quota);
    }

    private MailSingleShowDailyQuota queryEntity(MailSingleShowTask task, LocalDate date) {
        MailSingleShowDailyQuota quota = quotaMapper.selectQuota(task.getTenantId(), task.getOrgId(),
                task.getQuotaSubjectKey(), date);
        return quota == null ? emptyQuota(task.getTenantId(), task.getOrgId(), task.getAccountId(),
                task.getQuotaSubjectKey(), date) : quota;
    }

    private MailSingleShowDailyQuota emptyQuota(Long tenantId, Long orgId, Long accountId,
                                                String quotaSubjectKey, LocalDate date) {
        MailSingleShowDailyQuota quota = new MailSingleShowDailyQuota();
        quota.setTenantId(tenantId);
        quota.setOrgId(orgId);
        quota.setQuotaSubjectKey(quotaSubjectKey);
        quota.setAccountId(accountId);
        quota.setQuotaDate(date);
        quota.setDailyLimit(MassSingleShowConstants.DAILY_LIMIT);
        quota.setReservedCount(0);
        quota.setConsumedCount(0);
        return quota;
    }

    private MailSingleShowQuotaVo toVo(MailSingleShowDailyQuota quota) {
        MailSingleShowQuotaVo vo = new MailSingleShowQuotaVo();
        vo.setQuotaDate(quota.getQuotaDate());
        vo.setDailyLimit(quota.getDailyLimit());
        vo.setReservedCount(quota.getReservedCount());
        vo.setConsumedCount(quota.getConsumedCount());
        vo.setRemainingCount(quota.getDailyLimit() - quota.getReservedCount() - quota.getConsumedCount());
        vo.setResetAt(MassSingleShowTimeUtil.resetAt(quota.getQuotaDate()));
        return vo;
    }

    @Getter
    @AllArgsConstructor
    public static class QuotaMutationResult {
        private final MailSingleShowQuotaVo oldQuota;
        private final MailSingleShowQuotaVo newQuota;
    }
}
