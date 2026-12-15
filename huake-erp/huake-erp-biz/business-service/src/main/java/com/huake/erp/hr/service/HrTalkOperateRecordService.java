package com.huake.erp.hr.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.hr.entity.HrTalkOperateRecord;
import com.huake.erp.hr.entity.HrTalkTask;
import com.huake.erp.hr.enums.HrTalkOperateTypeEnum;
import com.huake.erp.hr.enums.HrTalkSceneEnum;
import com.huake.erp.hr.dao.HrTalkOperateRecordMapper;
import com.huake.erp.hr.vo.req.HrTalkOperateRecordPageReqVo;
import com.huake.erp.hr.vo.resp.HrTalkOperateRecordPageRespVo;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.security.model.SimpleUserInfo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.MessageSource;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * 面谈任务操作记录 服务实现类（GGXM-2771 重构 R-08：新增/修改/删除留痕，字段级变更明细）
 *
 * <p>记录时机：手动新增/自动生成（新增）、编辑与全部状态流转（修改，取消/驳回原因入操作原因）、
 * 物理删除（删除）。任务物理删除后记录保留（A3 编号置灰依据），留存清理时一并删除。
 *
 * @author 杨海生
 * @since 2026-09-14
 */
@Slf4j
@Service
public class HrTalkOperateRecordService extends ServiceImpl<HrTalkOperateRecordMapper, HrTalkOperateRecord> {

    /**
     * 系统操作人账号id（自动生成任务）
     */
    private static final Long SYSTEM_OPERATOR_ID = -1L;

    /**
     * 系统操作人姓名（自动生成任务展示）
     */
    private static final String SYSTEM_OPERATOR_NAME = "系统创建";

    @Resource
    private HrTalkOperateRecordMapper hrTalkOperateRecordMapper;

    @Resource
    private HrTalkTaskPermissionQueryService permissionQueryService;

    @Resource
    private MessageSource messageSource;

    /**
     * 记录一条操作日志（当前登录人操作；操作详情/原因由调用方组装）
     *
     * @param task      面谈任务（取编号/被面谈人/场景冗余）
     * @param type      操作类型
     * @param detail    操作详情（字段级多行，可为空）
     * @param reason    操作原因（取消/驳回原因，可为空）
     */
    public void record(HrTalkTask task, HrTalkOperateTypeEnum type, String detail, String reason) {
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        saveRecord(task, simpleUser.getUserId(), simpleUser.getRealName(), type, detail, reason);
    }

    /**
     * 记录手动新增留痕（R-08：详情"{被面谈人}-{面谈场景}-{面谈编号}"）
     *
     * @param task 新增的任务
     */
    public void recordCreate(HrTalkTask task) {
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        HrTalkOperateRecord record = buildBaseRecord(task, simpleUser.getUserId(), simpleUser.getRealName(),
                HrTalkOperateTypeEnum.ADD);
        record.setOperateDetail(buildCreateDetail(task));
        this.save(record);
    }

    /**
     * 记录修改操作（R-08：每个变化字段单独一条记录，多字段多行展示）
     *
     * @param task    修改后的任务
     * @param details 字段级变更行集合（每行"字段名：前值 → 后值"）
     */
    public void recordUpdate(HrTalkTask task, List<String> details) {
        if (CollUtil.isEmpty(details)) {
            return;
        }
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        // 同一次操作共用操作时间，保证多条记录时间一致
        Date operateTime = new Date();
        List<HrTalkOperateRecord> records = new ArrayList<>(details.size());
        for (String detail : details) {
            HrTalkOperateRecord record = buildBaseRecord(task, simpleUser.getUserId(), simpleUser.getRealName(),
                    HrTalkOperateTypeEnum.UPDATE);
            record.setOperateDetail(detail);
            record.setOperateTime(operateTime);
            records.add(record);
        }
        this.saveBatch(records);
        log.info("修改面谈任务写操作记录完成, talkId={}, 字段变更行数={}", task.getId(), records.size());
    }

    /**
     * 记录系统操作（自动生成任务的新增留痕，无登录上下文跑批场景）
     *
     * @param task   生成的任务
     * @param type   操作类型
     * @param detail 操作详情
     */
    public void recordSystem(HrTalkTask task, HrTalkOperateTypeEnum type, String detail) {
        saveRecord(task, SYSTEM_OPERATOR_ID, SYSTEM_OPERATOR_NAME, type, detail, null);
    }

    /**
     * 批量记录系统新增（跑批生成任务，详情"{被面谈人}-{场景}-{编号}"）
     *
     * @param tasks 生成的任务集合
     */
    public void recordSystemCreate(List<HrTalkTask> tasks) {
        if (CollUtil.isEmpty(tasks)) {
            return;
        }
        List<HrTalkOperateRecord> records = new ArrayList<>(tasks.size());
        for (HrTalkTask task : tasks) {
            HrTalkOperateRecord record = buildBaseRecord(task, SYSTEM_OPERATOR_ID, SYSTEM_OPERATOR_NAME,
                    HrTalkOperateTypeEnum.ADD);
            record.setOperateDetail(buildCreateDetail(task));
            records.add(record);
        }
        this.saveBatch(records);
    }

    /**
     * 批量记录删除留痕（物理删除后编号置灰的数据支撑）
     *
     * @param tasks 被删除的任务集合
     * @param simpleUser 操作人
     */
    public void recordDelete(List<HrTalkTask> tasks, SimpleUserInfo simpleUser) {
        if (CollUtil.isEmpty(tasks)) {
            return;
        }
        List<HrTalkOperateRecord> records = new ArrayList<>(tasks.size());
        for (HrTalkTask task : tasks) {
            HrTalkOperateRecord record = buildBaseRecord(task, simpleUser.getUserId(), simpleUser.getRealName(),
                    HrTalkOperateTypeEnum.DELETE);
            record.setOperateDetail(buildCreateDetail(task));
            records.add(record);
        }
        this.saveBatch(records);
    }

    /**
     * 分页查询操作记录（TD-12 可见性：任务可见 OR 操作人=本人 OR 已删任务仅全量例外可见）
     *
     * @param reqVo 查询条件（Service 组装权限集合与全量例外标志）
     * @return 操作记录分页数据
     */
    public Page<HrTalkOperateRecordPageRespVo> page(HrTalkOperateRecordPageReqVo reqVo) {
        // 1. 校验权限并补齐查询上下文
        HrTalkPermissionUtil.check("hr:talk:task:operateRecord", CommonErrorCode.USER_NO_ROLE_PERMISSIONS);
        SecurityUserInfo user = SecurityUtil.getUser();
        reqVo.setOrgId(user.getOrgId());
        permissionQueryService.fillVisibleCondition(reqVo, user);
        Locale locale = UserLocaleContextHolder.getLocale();
        // 按系统账号统一新旧姓名快照，展示与关键字搜索共用当前语言文案。
        reqVo.setSystemOperatorName(messageSource.getMessage(
                CommonConstants.SYSTEM_CREATOR, null, SYSTEM_OPERATOR_NAME, locale));
        // 2. 查询操作记录并转换操作类型
        Page<HrTalkOperateRecordPageRespVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        Page<HrTalkOperateRecordPageRespVo> result = hrTalkOperateRecordMapper.page(page, reqVo);
        // 操作类型走 i18n（复用通用操作类型资源键，取不到回退枚举中文描述）
        for (HrTalkOperateRecordPageRespVo row : result.getRecords()) {
            HrTalkOperateTypeEnum type = HrTalkOperateTypeEnum.getByVal(row.getOperateType());
            if (type == null) {
                continue;
            }
            row.setOperateTypeName(messageSource.getMessage(type.getI18nKey(), null, type.getDesc(), locale));
        }
        return result;
    }

    /**
     * 组装新增/删除类操作详情："{被面谈人}-{面谈场景}-{面谈编号}"
     */
    private String buildCreateDetail(HrTalkTask task) {
        HrTalkSceneEnum scene = HrTalkSceneEnum.getByVal(task.getScene());
        return task.getIntervieweeName() + "-" + (scene != null ? scene.getDesc() : "") + "-" + task.getCode();
    }

    /**
     * 落库一条操作记录
     */
    private void saveRecord(HrTalkTask task, Long operatorId, String operatorName,
                            HrTalkOperateTypeEnum type, String detail, String reason) {
        HrTalkOperateRecord record = buildBaseRecord(task, operatorId, operatorName, type);
        record.setOperateDetail(detail);
        record.setOperateReason(reason);
        this.save(record);
    }

    /**
     * 组装操作记录基础字段（冗余编号/被面谈人/场景名，任务删除后仍可展示）
     */
    private HrTalkOperateRecord buildBaseRecord(HrTalkTask task, Long operatorId, String operatorName,
                                                HrTalkOperateTypeEnum type) {
        HrTalkOperateRecord record = new HrTalkOperateRecord();
        record.setTalkId(task.getId());
        record.setCode(task.getCode());
        record.setIntervieweeName(task.getIntervieweeName());
        HrTalkSceneEnum scene = HrTalkSceneEnum.getByVal(task.getScene());
        record.setSceneName(scene != null ? scene.getDesc() : null);
        record.setOperatorId(operatorId);
        record.setOperatorName(operatorName);
        record.setOperateType(type.getVal());
        record.setOperateTime(new Date());
        record.setOrgId(task.getOrgId());
        // 自动生成无登录上下文，操作记录与任务保持同一租户。
        record.setTenantId(task.getTenantId());
        return record;
    }
}
