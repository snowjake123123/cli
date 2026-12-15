package com.huake.erp.hr.service.attendance;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.extra.spring.SpringUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.bo.dto.BoClueBasePageReqDto;
import com.huake.erp.bo.vo.BoClueBaseVo;
import com.huake.erp.bp.service.BpCarrierArchivesService;
import com.huake.erp.bp.service.BpDealingsArchivesService;
import com.huake.erp.bp.service.BpSupplierArchivesService;
import com.huake.erp.bp.vo.req.BpCarrierArchivesReqVo;
import com.huake.erp.bp.vo.req.BpDealingsArchivesReqVo;
import com.huake.erp.bp.vo.req.BpSupplierArchivesReqVo;
import com.huake.erp.bp.vo.resp.BpCarrierArchivesListPageVo;
import com.huake.erp.bp.vo.resp.BpDealingsArchivesListPageVo;
import com.huake.erp.bp.vo.resp.BpSupplierArchivesListPageVo;
import com.huake.erp.common.context.TenantIgnoreContext;
import com.huake.erp.common.redis.util.RedissonUtil;
import com.huake.erp.hr.util.attendance.HrAttSignInDurationUtil;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.crm.service.CrmCustomerBaseService;
import com.huake.erp.crm.vo.req.CrmPrivateOpenCustomerPageReqVo;
import com.huake.erp.crm.vo.resp.CrmCustomerListVo;
import com.huake.erp.file.service.SysFileRelatedService;
import com.huake.erp.file.service.SysFileService;
import com.huake.erp.hr.dao.attendance.HrAttApplyMapper;
import com.huake.erp.hr.dao.attendance.HrAttOutMapper;
import com.huake.erp.hr.dao.attendance.HrAttOutVisitMapper;
import com.huake.erp.hr.dao.attendance.HrAttSignInMapper;
import com.huake.erp.hr.entity.attendance.HrAttApply;
import com.huake.erp.hr.entity.attendance.HrAttOutVisit;
import com.huake.erp.hr.entity.attendance.HrAttSignIn;
import com.huake.erp.hr.entity.attendance.HrAttSignInSetting;
import com.huake.erp.hr.enums.attendance.HrAttApplyTypeEnum;
import com.huake.erp.hr.enums.attendance.HrAttBusinessStatusEnum;
import com.huake.erp.hr.enums.attendance.HrAttLocationResultEnum;
import com.huake.erp.hr.enums.attendance.HrAttSignInAbnormalReasonEnum;
import com.huake.erp.hr.enums.attendance.HrAttSignInStatusEnum;
import com.huake.erp.hr.vo.req.attendance.HrAttSignInPageReqVo;
import com.huake.erp.hr.vo.req.attendance.HrAttSignInScopeReqVo;
import com.huake.erp.hr.vo.req.attendance.HrAttSignInSignOutReqVo;
import com.huake.erp.hr.vo.req.attendance.HrAttSignInSubmitReqVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttScopeOwnerVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttSignInByOutApplyRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttSignInCurrentRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttSignInDetailRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttSignInOutApplyRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttSignInPageRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttSignInPcDetailRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttSignInSignOutRespVo;
import com.huake.erp.i18n.convert.I18nConverter;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.FileObjTypeEnum;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.msg.HrErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.response.ResultCode;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.model.system.entity.SysFile;
import com.huake.erp.model.system.entity.SysFileRelated;
import com.huake.erp.model.system.vo.req.BizFileReq;
import com.huake.erp.model.workflow.enums.PcsFlowStateEnum;
import com.huake.erp.security.model.SimpleUserInfo;
import com.huake.erp.user.service.SysAccountService;
import com.huake.erp.user.vo.resp.SysUserAvatarVo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 行政考勤-工作签到记录服务（列表默认最近 7 天、数据权限作用域；详情返回记录全字段 + 照片列表）。
 *
 * @author lwk
 * @since 2026-09-09
 */
@Slf4j
@Service
public class HrAttSignInService extends ServiceImpl<HrAttSignInMapper, HrAttSignIn> {

    private static final ZoneId BUSINESS_ZONE = ZoneId.of("Asia/Shanghai");

    @Resource
    private I18nConverter i18nConverter;

    @Resource
    private HrAttSignInPermissionService signInPermissionService;
    @Resource
    private SysFileRelatedService sysFileRelatedService;

    @Resource
    private SysFileService sysFileService;

    @Resource
    private HrAttSignInSettingService hrAttSignInSettingService;

    @Resource
    private HrAttApplyMapper hrAttApplyMapper;

    @Resource
    private HrAttOutVisitMapper hrAttOutVisitMapper;
    @Resource
    private HrAttOutMapper hrAttOutMapper;


    @Resource
    private HrAttScopeResolver hrAttScopeResolver;

    @Resource
    private SysAccountService sysAccountService;

    @Resource
    private CrmCustomerBaseService customerBaseService;
    @Resource
    private BpSupplierArchivesService supplierArchivesService;
    @Resource
    private BpCarrierArchivesService carrierArchivesService;
    @Resource
    private BpDealingsArchivesService dealingsArchivesService;
    @Resource
    private HrAttSignInCluePageQuery cluePageQuery;
    @Resource
    private HrAttSignInFollowUpService followUpService;

    /**
     * 提交 APP 工作签到。
     *
     * <p>Redisson 锁在事务外获取和释放，事务提交完成后才允许下一个请求进入，避免锁先于提交释放。</p>
     *
     * @param reqVo 签到参数
     * @return 新建签到记录ID
     */
    public BaseResult<Long> submit(HrAttSignInSubmitReqVo reqVo) {
        // 切换账号仅允许查看，禁止以他人身份写入签到事实
        if (SecurityUtil.isCheckLoginUser()) {
            throw new ServiceException(CommonErrorCode.USER_NO_ROLE_PERMISSIONS);
        }
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        String lockKey = "hr_att:sign_in:" + user.getTenantId() + ":" + user.getOrgId() + ":" + user.getUserId();
        if (!RedissonUtil.tryLock(lockKey, 2, TimeUnit.SECONDS)) {
            throw new ServiceException(HrErrorCode.HR_ATT_PUNCH_CONCURRENT);
        }
        try {
            return SpringUtil.getBean(HrAttSignInService.class).doSubmit(reqVo, user);
        } finally {
            RedissonUtil.unlock(lockKey);
        }
    }

    /**
     * 在员工签到锁内执行事务写入，由入口方法持锁调用。
     *
     * @param reqVo 签到参数
     * @param user  当前操作人
     * @return 新建签到记录ID
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Long> doSubmit(HrAttSignInSubmitReqVo reqVo, SimpleUserInfo user) {
        HrAttSignInSetting setting = hrAttSignInSettingService.getBaseMapper().selectCurrentByOrg(user.getOrgId());
        if (setting == null) {
            throw new ServiceException(HrErrorCode.HR_ATT_SIGN_IN_SETTING_THRESHOLD_REQUIRED);
        }
        HrAttSignIn active = baseMapper.selectOne(new LambdaQueryWrapper<HrAttSignIn>()
                .eq(HrAttSignIn::getOrgId, user.getOrgId())
                .eq(HrAttSignIn::getUserId, user.getUserId())
                .eq(HrAttSignIn::getStatus, HrAttSignInStatusEnum.SIGNING.getCode())
                .orderByDesc(HrAttSignIn::getSignInTime)
                .last("LIMIT 1 FOR UPDATE"));
        if (active != null) {
            Date activeDeadline = currentDeadline(active, setting);
            if (activeDeadline == null || new Date().before(activeDeadline)) {
                throw new ServiceException(HrErrorCode.HR_ATT_SIGN_IN_ACTIVE_EXISTS);
            }
            if (baseMapper.update(null, new LambdaUpdateWrapper<HrAttSignIn>()
                    .eq(HrAttSignIn::getId, active.getId()).eq(HrAttSignIn::getStatus, 1)
                    .isNull(HrAttSignIn::getSignOutTime)
                    .set(HrAttSignIn::getSignOutDeadline, activeDeadline)
                    .set(HrAttSignIn::getStatus, HrAttSignInStatusEnum.ABNORMAL.getCode())
                    .set(HrAttSignIn::getAbnormalReason, HrAttSignInAbnormalReasonEnum.NOT_SIGNED_OUT.getName())) != 1) {
                throw new ServiceException(HrErrorCode.HR_ATT_PUNCH_CONCURRENT);
            }
        }
        validateLocation(reqVo.getSignInLongitude(), reqVo.getSignInLatitude());
        if (StrUtil.isBlank(reqVo.getSignInAddress())) {
            throw new ServiceException(HrErrorCode.HR_ATT_PUNCH_LOCATION_INVALID);
        }
        validatePhotos(setting, reqVo);
        HrAttScopeOwnerVo owner = hrAttScopeResolver.resolveOne(user.getOrgId(), user.getUserId());
        HrAttApply apply = findOutApply(reqVo, user);
        validateVisitObject(setting, reqVo);
        HrAttOutVisit visit = findOutVisit(reqVo, apply, user);
        Date now = new Date();
        HrAttSignIn record = new HrAttSignIn();
        record.setUserId(user.getUserId());
        record.setUserName(owner.getEmployeeName() == null ? user.getRealName() : owner.getEmployeeName());
        record.setDeptId(owner.getDeptId());
        record.setDeptName(owner.getDeptName());
        record.setSignInTime(now);
        record.setSignInAddress(reqVo.getSignInAddress());
        record.setSignInLongitude(reqVo.getSignInLongitude());
        record.setSignInLatitude(reqVo.getSignInLatitude());
        record.setSignInAccuracy(reqVo.getSignInAccuracy());
        record.setSignOutDeadline(setting.getSignOutLimitFlag() == 1
                ? DateUtil.offsetHour(now, setting.getSignOutLimitHours()) : null);
        record.setStatus(HrAttSignInStatusEnum.SIGNING.getCode());
        record.setFollowUpFlag(0);
        fillApplySnapshot(record, apply, visit, setting, reqVo);
        record.setCreateBy(user.getUserId());
        record.setCreateTime(now);
        record.setUpdateBy(user.getUserId());
        record.setUpdateTime(now);
        record.setOrgId(user.getOrgId());
        record.setTenantId(user.getTenantId());
        baseMapper.insert(record);
        relatePhotos(record.getId(), reqVo.getFileReq(), FileObjTypeEnum.HR_ATT_SIGN_IN_PHOTO);
        return BaseResult.ofSuccess(record.getId());
    }

    /**
     * APP 工作签到签退：跟进字段（可选）与签退事实同事务原子提交，共同成功或共同失败。
     *
     * <p>规则（PRD 工作签到-APP §3.2/§3.3、TDD-05 §3.3/§3.4）：
     * ① 仅本人「签到中」记录可签退，按当前设置计算截止时间，截止时刻即关闭；
     * ② 同一 signInId 重复提交返回与首次相同的结果（幂等），CAS 防并发双写；
     * ③ 设置要求跟进时按对象类型矩阵校验跟进参数（前四类可带附件，线索/无对象/通用跟进仅内容）；
     * ④ 一次判定三项异常（拜访地点偏差、签到与签退位置偏差、持续时长过短），未签退仅由超时关单产生。</p>
     *
     * <p>Redisson 锁在事务外获取和释放，事务提交完成后才允许下一个请求进入，避免锁先于提交释放。</p>
     *
     * @param reqVo 签退参数
     * @return 签退结果（幂等重放返回既有结果）
     */
    public BaseResult<HrAttSignInSignOutRespVo> signOut(HrAttSignInSignOutReqVo reqVo) {
        // 切换账号时连幂等签退也不允许代操作，在加锁和查询前统一拒绝
        if (SecurityUtil.isCheckLoginUser()) {
            throw new ServiceException(CommonErrorCode.USER_NO_ROLE_PERMISSIONS);
        }
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        if (reqVo == null || reqVo.getSignInId() == null) {
            throw new ServiceException(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
        String lockKey = "hr_att:sign_in:" + user.getTenantId() + ":" + user.getOrgId() + ":" + user.getUserId();
        if (!RedissonUtil.tryLock(lockKey, 2, TimeUnit.SECONDS)) {
            throw new ServiceException(HrErrorCode.HR_ATT_PUNCH_CONCURRENT);
        }
        try {
            return SpringUtil.getBean(HrAttSignInService.class).doSignOut(reqVo, user);
        } finally {
            RedissonUtil.unlock(lockKey);
        }
    }

    /**
     * 在员工签到锁内执行签退事务，由入口方法持锁调用。
     *
     * @param reqVo 签退参数
     * @param user  当前操作人
     * @return 签退结果（幂等重放返回既有结果）
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<HrAttSignInSignOutRespVo> doSignOut(HrAttSignInSignOutReqVo reqVo, SimpleUserInfo user) {
        HrAttSignIn record = baseMapper.selectOne(new LambdaQueryWrapper<HrAttSignIn>()
                .eq(HrAttSignIn::getId, reqVo.getSignInId())
                .eq(HrAttSignIn::getOrgId, user.getOrgId())
                .eq(HrAttSignIn::getUserId, user.getUserId())
                .last("LIMIT 1"));
        if (record == null) {
            throw new ServiceException(HrErrorCode.HR_ATT_SIGN_IN_NOT_FOUND);
        }
        // 幂等：已签退直接返回既有结果，不重复写入
        if (record.getSignOutTime() != null) {
            return BaseResult.ofSuccess(buildSignOutResp(record));
        }
        // 状态：仅签到中可签退（被超时关单后入口关闭）
        if (!HrAttSignInStatusEnum.SIGNING.getCode().equals(record.getStatus())) {
            throw new ServiceException(HrErrorCode.HR_ATT_SIGN_OUT_WINDOW_CLOSED);
        }
        // 窗口使用组织当前设置，截止时刻及之后拒绝。
        HrAttSignInSetting setting = loadSettingForSignOut(user.getOrgId());
        Date deadline = currentDeadline(record, setting);
        if (deadline != null && !new Date().before(deadline)) {
            throw new ServiceException(HrErrorCode.HR_ATT_SIGN_OUT_WINDOW_CLOSED);
        }
        validateLocation(reqVo.getSignOutLongitude(), reqVo.getSignOutLatitude());
        if (StrUtil.isBlank(reqVo.getSignOutAddress())) {
            throw new ServiceException(HrErrorCode.HR_ATT_PUNCH_LOCATION_INVALID);
        }
        validateSignOutPhotos(setting, reqVo);
        boolean followUpWritten = validateFollowUp(setting, record, reqVo);

        Date now = new Date();
        if (deadline != null && !now.before(deadline)) {
            throw new ServiceException(HrErrorCode.HR_ATT_SIGN_OUT_WINDOW_CLOSED);
        }
        // 持续时长按分钟向上取整，签退不足一分钟也保存一分钟。
        long durationMinutes = Math.max((now.getTime() - record.getSignInTime().getTime() + 59999L) / 60000L, 1L);
        refreshVisitResult(record, setting);
        String abnormalReason = judgeSignOutAbnormal(record, setting, reqVo, (int) durationMinutes);
        Integer status = StrUtil.isBlank(abnormalReason)
                ? HrAttSignInStatusEnum.NORMAL.getCode() : HrAttSignInStatusEnum.ABNORMAL.getCode();

        // CAS：仅签到中且未签退的行可关闭，防并发双写
        LambdaUpdateWrapper<HrAttSignIn> update = new LambdaUpdateWrapper<HrAttSignIn>()
                .eq(HrAttSignIn::getId, record.getId())
                .eq(HrAttSignIn::getOrgId, user.getOrgId())
                .eq(HrAttSignIn::getUserId, user.getUserId())
                .isNull(HrAttSignIn::getSignOutTime)
                .eq(HrAttSignIn::getStatus, HrAttSignInStatusEnum.SIGNING.getCode())
                .set(HrAttSignIn::getSignOutTime, now)
                .set(HrAttSignIn::getSignOutDeadline, deadline)
                .set(HrAttSignIn::getLocationResult, record.getLocationResult())
                .set(HrAttSignIn::getVisitLocationRange, record.getVisitLocationRange())
                .set(HrAttSignIn::getSignOutAddress, reqVo.getSignOutAddress())
                .set(HrAttSignIn::getSignOutLongitude, reqVo.getSignOutLongitude())
                .set(HrAttSignIn::getSignOutLatitude, reqVo.getSignOutLatitude())
                .set(HrAttSignIn::getSignOutAccuracy, reqVo.getSignOutAccuracy())
                .set(HrAttSignIn::getDurationMinutes, (int) durationMinutes)
                .set(HrAttSignIn::getStatus, status)
                .set(HrAttSignIn::getAbnormalReason, abnormalReason)
                .set(HrAttSignIn::getUpdateBy, user.getUserId())
                .set(HrAttSignIn::getUpdateTime, now);
        if (followUpWritten) {
            boolean general = reqVo.getGeneralFollowUpFlag() != null && reqVo.getGeneralFollowUpFlag() == 1
                    || !JHLongUtil.isNotNullOrZero(record.getObjectId());
            update.set(HrAttSignIn::getFollowUpFlag, NumberConstants.INTEGER_ONE)
                    .set(HrAttSignIn::getGeneralFollowUpFlag, general ? 1 : 0)
                    .set(HrAttSignIn::getContent, general ? reqVo.getContent() : null);
        }
        int rows = baseMapper.update(null, update);
        if (rows == 0) {
            // 并发下他人先完成：已签退则幂等返回，否则并发冲突
            HrAttSignIn latest = baseMapper.selectById(record.getId());
            if (latest != null && latest.getSignOutTime() != null) {
                return BaseResult.ofSuccess(buildSignOutResp(latest));
            }
            throw new ServiceException(HrErrorCode.HR_ATT_PUNCH_CONCURRENT);
        }
        // CAS 成功后落附件（失败整体回滚，签退与附件同生共死）
        relatePhotos(record.getId(), reqVo.getSignOutFileReq(), FileObjTypeEnum.HR_ATT_SIGN_OUT_PHOTO);
        if (followUpWritten) {
            Long followUpId = followUpService.save(record, reqVo, now);
            if (JHLongUtil.isNotNullOrZero(followUpId) && baseMapper.update(null, new LambdaUpdateWrapper<HrAttSignIn>()
                    .eq(HrAttSignIn::getId, record.getId())
                    .set(HrAttSignIn::getFollowUpRecordId, followUpId)) != 1) {
                throw new ServiceException(HrErrorCode.HR_ATT_PUNCH_CONCURRENT);
            }
        }
        record.setSignOutTime(now);
        record.setSignOutAddress(reqVo.getSignOutAddress());
        record.setDurationMinutes((int) durationMinutes);
        record.setStatus(status);
        record.setAbnormalReason(abnormalReason);
        record.setFollowUpFlag(followUpWritten ? 1 : 0);
        return BaseResult.ofSuccess(buildSignOutResp(record));
    }

    /**
     * 读取签退校验使用的组织最新签到设置。
     *
     * @param orgId  组织ID
     * @return 当前设置；缺失时拒绝操作
     */
    private HrAttSignInSetting loadSettingForSignOut(Long orgId) {
        HrAttSignInSetting setting = hrAttSignInSettingService.getBaseMapper().selectCurrentByOrg(orgId);
        if (setting == null) {
            throw new ServiceException(HrErrorCode.HR_ATT_SIGN_IN_SETTING_THRESHOLD_REQUIRED);
        }
        return setting;
    }

    /**
     * 按当前设置计算仍在进行中的签到截止时间。
     *
     * @param record 签到记录
     * @param setting 组织当前设置
     * @return 当前截止时间，未限制时为空
     */
    private Date currentDeadline(HrAttSignIn record, HrAttSignInSetting setting) {
        if (!NumberConstants.INTEGER_ONE.equals(setting.getSignOutLimitFlag())) {
            return null;
        }
        if (setting.getSignOutLimitHours() == null || record.getSignInTime() == null) {
            throw new ServiceException(HrErrorCode.HR_ATT_SIGN_IN_SETTING_THRESHOLD_REQUIRED);
        }
        return DateUtil.offsetHour(record.getSignInTime(), setting.getSignOutLimitHours());
    }

    /**
     * 按签到设置校验签退照片：仅允许新增附件；设置要求且上传时机含签退时必填；每次最多 5 张。
     *
     * @param setting 签到设置，可为空
     * @param reqVo   签退参数
     */
    private void validateSignOutPhotos(HrAttSignInSetting setting, HrAttSignInSignOutReqVo reqVo) {
        BizFileReq fileReq = reqVo.getSignOutFileReq();
        List<SysFileRelated> fileList = fileReq == null || fileReq.getAddFileList() == null
                ? Collections.emptyList() : fileReq.getAddFileList();
        if (fileReq != null && (CollUtil.isNotEmpty(fileReq.getDeleteIdList())
                || CollUtil.isNotEmpty(fileReq.getUpdateFileList()))) {
            throw new ServiceException(HrErrorCode.HR_ATT_PUNCH_PARAM_INVALID);
        }
        List<Long> fileIds = fileList.stream().filter(Objects::nonNull)
                .map(SysFileRelated::getFileId).filter(Objects::nonNull).toList();
        if (fileIds.size() != fileList.size()) {
            throw new ServiceException(HrErrorCode.HR_ATT_PUNCH_PARAM_INVALID);
        }
        boolean required = setting != null && NumberConstants.INTEGER_ONE.equals(setting.getRequireImageFlag())
                && (NumberConstants.INTEGER_TWO.equals(setting.getImageUploadTiming())
                || NumberConstants.INTEGER_THREE.equals(setting.getImageUploadTiming()));
        if (fileIds.isEmpty()) {
            if (required) {
                throw new ServiceException(HrErrorCode.HR_ATT_PUNCH_PARAM_INVALID);
            }
            return;
        }
        // PRD 3.2：每次最多 5 张
        if (fileIds.size() > 5 || fileIds.size() != fileIds.stream().distinct().count()
                || sysFileService.selectUnDelFileByFileIds(fileIds).size() != fileIds.size()) {
            throw new ServiceException(HrErrorCode.HR_ATT_PUNCH_PARAM_INVALID);
        }
    }

    /**
     * 跟进参数校验（PRD 3.3 矩阵）。设置未要求跟进时忽略全部跟进字段（不落库）；
     * 要求跟进时内容必填；线索、无对象和通用跟进只使用内容，其余跟进字段忽略。
     *
     * @param setting 签到设置，可为空
     * @param record  签到记录
     * @param reqVo   签退参数
     * @return 是否需要落库跟进（true 时与签退同事务写入）
     */
    private boolean validateFollowUp(HrAttSignInSetting setting, HrAttSignIn record,
                                     HrAttSignInSignOutReqVo reqVo) {
        boolean required = setting != null && NumberConstants.INTEGER_ONE.equals(setting.getRequireFollowUpFlag());
        if (!required) {
            // 未要求跟进：直接完成签退，客户端误传的跟进字段忽略不落库
            return false;
        }
        if (StrUtil.isBlank(reqVo.getContent()) || reqVo.getContent().length() > 500
                || reqVo.getGeneralFollowUpFlag() != null
                && reqVo.getGeneralFollowUpFlag() != 0 && reqVo.getGeneralFollowUpFlag() != 1) {
            throw new ServiceException(HrErrorCode.HR_ATT_SIGN_OUT_FOLLOW_UP_PARAM_INVALID);
        }
        boolean general = NumberConstants.INTEGER_ONE.equals(reqVo.getGeneralFollowUpFlag());
        // 签退重新请求原对象分页；不可选择时必须由用户显式切换通用跟进，不静默丢弃字段。
        Integer invalid = general ? null : resolveObjectInvalidFlag(record.getObjectType(), record.getObjectId());
        if (NumberConstants.INTEGER_ONE.equals(invalid) && !general) {
            throw new ServiceException(HrErrorCode.HR_ATT_SIGN_OUT_OBJECT_UNAVAILABLE);
        }
        return true;
    }

    /**
     * 签退按当前设置判定地点、两次定位和持续时长异常。
     *
     * @param record          签到记录
     * @param setting         签到设置，可为空（降级不判定）
     * @param reqVo           签退参数
     * @param durationMinutes 持续分钟
     * @return 逗号拼接的异常原因；空串表示正常
     */
    private String judgeSignOutAbnormal(HrAttSignIn record, HrAttSignInSetting setting,
                                        HrAttSignInSignOutReqVo reqVo, int durationMinutes) {
        List<String> reasons = new ArrayList<>();
        if (HrAttLocationResultEnum.DEVIATION.getCode().equals(record.getLocationResult())) {
            reasons.add(HrAttSignInAbnormalReasonEnum.LOCATION_DEVIATION.getName());
        }
        if (setting != null && NumberConstants.INTEGER_ONE.equals(setting.getSignDeviationFlag())
                && setting.getSignDeviationMeters() != null
                && record.getSignInLongitude() != null && record.getSignInLatitude() != null
                && reqVo.getSignOutLongitude() != null && reqVo.getSignOutLatitude() != null) {
            double distance = HrAttPlaceService.distanceMeter(record.getSignInLongitude(),
                    record.getSignInLatitude(), reqVo.getSignOutLongitude(), reqVo.getSignOutLatitude());
            if (distance > setting.getSignDeviationMeters()) {
                reasons.add(HrAttSignInAbnormalReasonEnum.SIGN_IN_OUT_DEVIATION.getName());
            }
        }
        if (setting != null && NumberConstants.INTEGER_ONE.equals(setting.getDurationLimitFlag())
                && setting.getDurationLimitMinutes() != null
                && durationMinutes < setting.getDurationLimitMinutes()) {
            reasons.add(HrAttSignInAbnormalReasonEnum.DURATION_TOO_SHORT.getName());
        }
        return String.join(",", reasons);
    }

    /**
     * 已关联拜访行按当前设置校验签到位置，缺少适用地点时为不适用。
     *
     * @param record 签到记录
     * @param setting 当前设置
     */
    private void refreshVisitResult(HrAttSignIn record, HrAttSignInSetting setting) {
        record.setLocationResult(HrAttLocationResultEnum.NOT_APPLICABLE.getCode());
        record.setVisitLocationRange(setting.getLocationDeviationMeters());
        if (!Integer.valueOf(1).equals(setting.getLocationDeviationFlag())
                || !JHLongUtil.isNotNullOrZero(record.getOutTravelRowId())) {
            return;
        }
        HrAttOutVisit visit = hrAttOutVisitMapper.selectOne(new LambdaQueryWrapper<HrAttOutVisit>()
                .eq(HrAttOutVisit::getId, record.getOutTravelRowId()).eq(HrAttOutVisit::getOrgId, record.getOrgId())
                .eq(HrAttOutVisit::getApplyId, record.getOutApplyId()));
        if (visit == null || !isValidLocation(visit.getLongitude(), visit.getLatitude())
                || !isValidLocation(record.getSignInLongitude(), record.getSignInLatitude())) {
            return;
        }
        if (setting.getLocationDeviationMeters() == null) {
            throw new ServiceException(HrErrorCode.HR_ATT_SIGN_IN_SETTING_THRESHOLD_REQUIRED);
        }
        double before = HrAttPlaceService.distanceMeter(record.getSignInLongitude(), record.getSignInLatitude(),
                visit.getLongitude(), visit.getLatitude());
        record.setLocationResult(before > setting.getLocationDeviationMeters()
                ? HrAttLocationResultEnum.DEVIATION.getCode() : HrAttLocationResultEnum.MATCH.getCode());
    }

    /**
     * 由库中记录组装签退结果（幂等重放与并发落败时使用）。
     *
     * @param record 签到记录（已签退）
     * @return 签退结果
     */
    private HrAttSignInSignOutRespVo buildSignOutResp(HrAttSignIn record) {
        HrAttSignInSignOutRespVo respVo = new HrAttSignInSignOutRespVo();
        respVo.setSignInId(record.getId());
        respVo.setSignOutTime(record.getSignOutTime());
        respVo.setSignOutAddress(record.getSignOutAddress());
        respVo.setDurationMinutes(record.getDurationMinutes());
        respVo.setDurationText(formatDuration(record.getDurationMinutes(), record.getStatus()));
        respVo.setStatus(record.getStatus());
        respVo.setFollowUpFlag(record.getFollowUpFlag());
        respVo.setAbnormalReason(record.getAbnormalReason());
        return respVo;
    }

    /**
     * 关单已过签退截止时间的「签到中」记录（过期关单定时任务入口）。
     *
     * <p>规则（PRD 工作签到-APP §2.3/§3.2、TDD-05 §3.2）：
     * ① 目标：status=1 且 sign_out_time IS NULL，按当前组织设置计算的截止时间不晚于当前时间；
     * ② 动作：status → 3（异常），abnormal_reason = 「未签退」；
     * ③ <b>不补造签退事实</b>：sign_out_time/签退定位/照片/duration_minutes 一律不动；
     * ④ 分批 CAS：更新条件重复「status=1 AND sign_out_time IS NULL」，并发签退成功的行自然跳过。</p>
     *
     * @return 实际关单行数
     */
    public int closeExpiredSignIns() {
        boolean previousIgnore = TenantIgnoreContext.isIgnored();
        TenantIgnoreContext.setIgnore(true);
        try {
            int closed = 0;
            Date now = new Date();
            // 分批扫描，上限 200 批（10 万行）防异常场景死循环
            for (int batch = 0; batch < 200; batch++) {
                List<HrAttSignIn> expired = baseMapper.selectList(new LambdaQueryWrapper<HrAttSignIn>()
                        .select(HrAttSignIn::getId)
                        .eq(HrAttSignIn::getStatus, HrAttSignInStatusEnum.SIGNING.getCode())
                        .isNull(HrAttSignIn::getSignOutTime)
                        .apply("EXISTS (SELECT 1 FROM hr_att_sign_in_setting s WHERE s.org_id = hr_att_sign_in.org_id "
                                + "AND s.tenant_id = hr_att_sign_in.tenant_id AND s.sign_out_limit_flag = 1 "
                                + "AND DATE_ADD(hr_att_sign_in.sign_in_time, INTERVAL s.sign_out_limit_hours HOUR) <= {0})", now)
                        .last("LIMIT 500"));
                if (CollUtil.isEmpty(expired)) {
                    break;
                }
                List<Long> ids = expired.stream().map(HrAttSignIn::getId).toList();
                int rows = baseMapper.update(null, new LambdaUpdateWrapper<HrAttSignIn>()
                        .in(HrAttSignIn::getId, ids)
                        // CAS：期间被签退/被另一实例关单的行不重复处理
                        .eq(HrAttSignIn::getStatus, HrAttSignInStatusEnum.SIGNING.getCode())
                        .isNull(HrAttSignIn::getSignOutTime)
                        .apply("EXISTS (SELECT 1 FROM hr_att_sign_in_setting s WHERE s.org_id = hr_att_sign_in.org_id "
                                + "AND s.tenant_id = hr_att_sign_in.tenant_id AND s.sign_out_limit_flag = 1 "
                                + "AND DATE_ADD(hr_att_sign_in.sign_in_time, INTERVAL s.sign_out_limit_hours HOUR) <= {0})", now)
                        .setSql("sign_out_deadline = (SELECT DATE_ADD(hr_att_sign_in.sign_in_time, INTERVAL s.sign_out_limit_hours HOUR) "
                                + "FROM hr_att_sign_in_setting s WHERE s.org_id = hr_att_sign_in.org_id "
                                + "AND s.tenant_id = hr_att_sign_in.tenant_id LIMIT 1)")
                        .set(HrAttSignIn::getStatus, HrAttSignInStatusEnum.ABNORMAL.getCode())
                        .set(HrAttSignIn::getAbnormalReason,
                                HrAttSignInAbnormalReasonEnum.NOT_SIGNED_OUT.getName())
                        .set(HrAttSignIn::getUpdateBy, CommonConstants.SYSTEM_BY)
                        .set(HrAttSignIn::getUpdateTime, new Date()));
                if (rows == 0) {
                    break;
                }
                closed += rows;
            }
            return closed;
        } finally {
            if (previousIgnore) {
                TenantIgnoreContext.setIgnore(true);
            } else {
                TenantIgnoreContext.clear();
            }
        }
    }

    /**
     * 查询当前用户进行中的工作签到（签退页数据源，只读）。
     *
     * <p>判定顺序（PRD 工作签到-APP §2.1/§3.2）：
     * ① 无「签到中且未签退」记录 → data=null，前端进新签到页；
     * ② 有记录但已过当前设置计算的截止时间 → data=null（入口已关闭），
     * <b>本接口不改数据</b>，过期转异常「未签退」由定时任务统一执行；
     * ③ 未过期 → 返回签退页所需快照（持续时长按当前时刻实时计算）。</p>
     *
     * @return 进行中记录；data 为空表示无可签退记录
     */
    public BaseResult<HrAttSignInCurrentRespVo> current() {
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        HrAttSignIn active = baseMapper.selectOne(new LambdaQueryWrapper<HrAttSignIn>()
                .eq(HrAttSignIn::getOrgId, user.getOrgId())
                .eq(HrAttSignIn::getUserId, user.getUserId())
                .eq(HrAttSignIn::getStatus, HrAttSignInStatusEnum.SIGNING.getCode())
                .isNull(HrAttSignIn::getSignOutTime)
                .orderByDesc(HrAttSignIn::getSignInTime)
                .last("LIMIT 1"));
        if (active == null) {
            return BaseResult.ofSuccess(null);
        }
        // 已过签退截止时间：入口关闭，只读返回空（关单由定时任务处理，禁止在此改数据）
        Date deadline = currentDeadline(active, loadSettingForSignOut(user.getOrgId()));
        if (deadline != null && !new Date().before(deadline)) {
            return BaseResult.ofSuccess(null);
        }
        active.setSignOutDeadline(deadline);
        return BaseResult.ofSuccess(buildCurrentResp(active, user.getOrgId()));
    }

    /**
     * 组装进行中记录响应：实时持续时长、拜访/关联外出快照及当前设置。
     *
     * @param active 进行中签到记录
     * @param orgId  组织ID
     * @return 进行中记录响应
     */
    private HrAttSignInCurrentRespVo buildCurrentResp(HrAttSignIn active, Long orgId) {
        HrAttSignInCurrentRespVo respVo = new HrAttSignInCurrentRespVo();
        Date now = new Date();
        long liveMinutes = Math.max((now.getTime() - active.getSignInTime().getTime()) / 60000L, 0L);

        respVo.setSignInId(active.getId());
        respVo.setSignInTime(active.getSignInTime());
        respVo.setSignInAddress(active.getSignInAddress());
        respVo.setSignInAccuracy(active.getSignInAccuracy());
        respVo.setSignOutDeadline(active.getSignOutDeadline());
        respVo.setDurationMinutes((int) liveMinutes);
        // 签退页头部展示实时持续时间（与列表/详情的 durationText=进行中 口径不同）
        respVo.setDurationText(joinDuration(liveMinutes));
        respVo.setStatus(active.getStatus());

        respVo.setObjectType(active.getObjectType());
        respVo.setObjectId(active.getObjectId());
        respVo.setObjectName(active.getObjectName());
        respVo.setObjectInvalidFlag(resolveObjectInvalidFlag(active.getObjectType(), active.getObjectId()));
        respVo.setLocationResult(active.getLocationResult());

        respVo.setOutApplyId(active.getOutApplyId());
        respVo.setOutApplyBillCode(active.getOutApplyBillCode());
        respVo.setOutTravelRowId(active.getOutTravelRowId());
        if (active.getOutTravelRowId() != null) {
            // 关联拜访行快照（签退页只读展示）
            HrAttOutVisit visit = hrAttOutVisitMapper.selectOne(new LambdaQueryWrapper<HrAttOutVisit>()
                    .eq(HrAttOutVisit::getId, active.getOutTravelRowId())
                    .eq(HrAttOutVisit::getOrgId, orgId)
                    .last("LIMIT 1"));
            if (visit != null) {
                respVo.setVisitPlaceName(visit.getPlaceName());
                respVo.setVisitAddress(visit.getAddress());
            }
        }
        respVo.setSignInPhotoUrls(listFilePaths(active.getId(), FileObjTypeEnum.HR_ATT_SIGN_IN_PHOTO.getObjType()));

        HrAttSignInSetting setting = loadSettingForSignOut(orgId);
        if (setting != null) {
            respVo.setRequireFollowUpFlag(setting.getRequireFollowUpFlag());
            respVo.setRequireImageFlag(setting.getRequireImageFlag());
            respVo.setImageUploadTiming(setting.getImageUploadTiming());
            respVo.setImageUploadType(setting.getImageUploadType());
        } else {
            respVo.setRequireFollowUpFlag(NumberConstants.INTEGER_ZERO);
            respVo.setRequireImageFlag(NumberConstants.INTEGER_ZERO);
        }
        return respVo;
    }

    /**
     * 按签到设置校验签到照片。
     *
     * @param setting 签到设置
     * @param reqVo   签到参数
     */
    private void validatePhotos(HrAttSignInSetting setting, HrAttSignInSubmitReqVo reqVo) {
        BizFileReq fileReq = reqVo.getFileReq();
        List<SysFileRelated> fileList = fileReq == null || fileReq.getAddFileList() == null
                ? Collections.emptyList() : fileReq.getAddFileList();
        // 新建签到只接受新增附件，删除/修改关系必须在已有记录的专用更新接口处理。
        if (fileReq != null && (CollUtil.isNotEmpty(fileReq.getDeleteIdList())
                || CollUtil.isNotEmpty(fileReq.getUpdateFileList()))) {
            throw new ServiceException(HrErrorCode.HR_ATT_PUNCH_PARAM_INVALID);
        }
        List<Long> fileIds = fileList.stream().filter(Objects::nonNull)
                .map(SysFileRelated::getFileId).filter(Objects::nonNull).toList();
        if (fileIds.size() != fileList.size()) {
            throw new ServiceException(HrErrorCode.HR_ATT_PUNCH_PARAM_INVALID);
        }
        // 必填：设置要求上传，且上传时机覆盖签到这一步（1仅签到、3签到签退都传）
        boolean required = NumberConstants.INTEGER_ONE.equals(setting.getRequireImageFlag())
                && (NumberConstants.INTEGER_ONE.equals(setting.getImageUploadTiming())
                || NumberConstants.INTEGER_THREE.equals(setting.getImageUploadTiming()));
        if (fileIds.isEmpty()) {
            if (required) {
                throw new ServiceException(HrErrorCode.HR_ATT_PUNCH_PARAM_INVALID);
            }
            return;
        }
        // PRD 3.1：签到图片每次最多 5 张
        if (fileIds.size() > 5 || fileIds.size() != fileIds.stream().distinct().count()
                || sysFileService.selectUnDelFileByFileIds(fileIds).size() != fileIds.size()) {
            throw new ServiceException(HrErrorCode.HR_ATT_PUNCH_PARAM_INVALID);
        }
    }

    /**
     * 校验客户端提交的经纬度范围。
     *
     * @param longitude 经度
     * @param latitude  纬度
     */
    private void validateLocation(BigDecimal longitude, BigDecimal latitude) {
        if (!isValidLocation(longitude, latitude)) {
            throw new ServiceException(HrErrorCode.HR_ATT_PUNCH_LOCATION_INVALID);
        }
    }

    /**
     * 判断坐标是否完整且位于合法范围，供现场定位与申请地点共用。
     *
     * @param longitude 经度
     * @param latitude 纬度
     * @return 是否可用于距离计算
     */
    private boolean isValidLocation(BigDecimal longitude, BigDecimal latitude) {
        return longitude != null && latitude != null
                && longitude.abs().compareTo(BigDecimal.valueOf(180)) <= 0
                && latitude.abs().compareTo(BigDecimal.valueOf(90)) <= 0;
    }

    /**
     * 查询并锁定当前用户可关联的已通过外出申请，避免取消检查期间并发创建关联签到。
     *
     * <p>提交前申请已失效（不存在/未通过/已取消/时间不覆盖当前时刻）一律拒绝（72896），
     * 由前端提示后移除关联改为独立签到，禁止把失效申请固化进快照。</p>
     *
     * @param reqVo 签到参数
     * @param user  当前用户
     * @return 外出申请，可为空（未传 outApplyId 时）
     */
    private HrAttApply findOutApply(HrAttSignInSubmitReqVo reqVo, SimpleUserInfo user) {
        if (reqVo.getOutApplyId() == null) {
            return null;
        }
        HrAttApply apply = hrAttApplyMapper.selectOwnedByUserForUpdate(
                reqVo.getOutApplyId(), user.getOrgId(), user.getUserId());
        // 未通过（含已取消，CANCELLED 为独立状态）或开始>当前 或 结束<当前 均视为失效
        Date now = new Date();
        if (apply == null || !Objects.equals(apply.getApplyType(), HrAttApplyTypeEnum.OUT.getCode())
                || !HrAttBusinessStatusEnum.APPROVED.getCode().equals(apply.getBusinessStatus())
                || Objects.equals(apply.getCancelFlowStatus(), PcsFlowStateEnum.PENDING.getCode())
                || Objects.equals(apply.getCancelFlowStatus(), PcsFlowStateEnum.AGREED.getCode())
                || apply.getStartTime() == null || apply.getEndTime() == null
                || now.before(apply.getStartTime()) || now.after(apply.getEndTime())) {
            throw new ServiceException(HrErrorCode.HR_ATT_SIGN_IN_OUT_APPLY_INVALID);
        }
        return apply;
    }

    /**
     * 在已校验的外出申请中按对象类型和ID匹配拜访行，不接受客户端指定行ID。
     *
     * <p>同对象多行选择有效坐标中距离签到位置最近的行，等距按行号和ID；
     * 全部缺少有效坐标时取排序第一行。无匹配行继续作为通用对象签到。</p>
     *
     * @param reqVo 签到参数
     * @param apply 已校验的外出申请
     * @param user  当前用户
     * @return 拜访行，可为空
     */
    private HrAttOutVisit findOutVisit(HrAttSignInSubmitReqVo reqVo, HrAttApply apply, SimpleUserInfo user) {
        if (apply == null || reqVo.getObjectType() == null || !JHLongUtil.isNotNullOrZero(reqVo.getObjectId())) {
            return null;
        }
        List<HrAttOutVisit> visits = hrAttOutVisitMapper.selectList(new LambdaQueryWrapper<HrAttOutVisit>()
                .select(HrAttOutVisit::getId, HrAttOutVisit::getRowNo, HrAttOutVisit::getPlaceName,
                        HrAttOutVisit::getAddress, HrAttOutVisit::getLongitude, HrAttOutVisit::getLatitude,
                        HrAttOutVisit::getObjectType, HrAttOutVisit::getObjectId, HrAttOutVisit::getObjectName)
                .eq(HrAttOutVisit::getApplyId, apply.getId())
                .eq(HrAttOutVisit::getOrgId, user.getOrgId())
                .eq(HrAttOutVisit::getObjectType, reqVo.getObjectType())
                .eq(HrAttOutVisit::getObjectId, reqVo.getObjectId())
                .orderByAsc(HrAttOutVisit::getRowNo, HrAttOutVisit::getId));
        if (visits.isEmpty()) {
            return null;
        }
        // 不按有效范围过滤；超出范围仍应关联最近地点，并在固化时记为偏差。
        HrAttOutVisit visit = visits.stream()
                .filter(row -> isValidLocation(row.getLongitude(), row.getLatitude()))
                .min(Comparator.comparingDouble((HrAttOutVisit row) -> HrAttPlaceService.distanceMeter(
                                reqVo.getSignInLongitude(), reqVo.getSignInLatitude(), row.getLongitude(), row.getLatitude()))
                        .thenComparing(HrAttOutVisit::getRowNo).thenComparing(HrAttOutVisit::getId))
                .orElse(visits.get(0));
        log.debug("工作签到自动匹配拜访行，applyId={}, objectType={}, objectId={}, matchedCount={}, visitId={}",
                apply.getId(), reqVo.getObjectType(), reqVo.getObjectId(), visits.size(), visit.getId());
        return visit;
    }

    /**
     * 按签到设置校验对象必填和入参一致性，校验通过后才能自动匹配申请拜访行。
     *
     * <p>客户端统一提交对象类型、ID和名称，匹配拜访行后以行内对象快照固化。</p>
     *
     * @param setting 签到设置
     * @param reqVo   签到参数
     */
    private void validateVisitObject(HrAttSignInSetting setting, HrAttSignInSubmitReqVo reqVo) {
        // 选择对象时必须完整提交类型、ID与名称，不能用拜访行ID替代对象入参。
        if (reqVo.getObjectType() != null || reqVo.getObjectId() != null || StrUtil.isNotBlank(reqVo.getObjectName())) {
            if (reqVo.getObjectType() == null
                    || !List.of(58, 59, 60, 61, 82).contains(reqVo.getObjectType())
                    || !JHLongUtil.isNotNullOrZero(reqVo.getObjectId())
                    || StrUtil.isBlank(reqVo.getObjectName())) {
                throw new ServiceException(CommonErrorCode.REQUEST_PARAM_ERROR);
            }
        }
        if (NumberConstants.INTEGER_ONE.equals(setting.getRequireObjectFlag())
                && !JHLongUtil.isNotNullOrZero(reqVo.getObjectId())) {
            throw new ServiceException(HrErrorCode.HR_ATT_SIGN_IN_OBJECT_REQUIRED);
        }
    }

    /**
     * 固化外出申请、拜访行/通用拜访对象及签到地点校验结果。
     *
     * @param record  签到记录
     * @param apply   已校验的外出申请，可为空
     * @param visit   拜访行，可为空
     * @param setting 签到设置
     * @param reqVo   签到参数（无拜访行时取通用对象入参）
     */
    private void fillApplySnapshot(HrAttSignIn record, HrAttApply apply, HrAttOutVisit visit,
                                   HrAttSignInSetting setting, HrAttSignInSubmitReqVo reqVo) {
        if (apply != null) {
            record.setOutApplyId(apply.getId());
            record.setOutApplyBillCode(apply.getBillCode());
        }
        if (visit != null) {
            record.setOutTravelRowId(visit.getId());
            record.setVisitLocationRange(setting.getLocationDeviationMeters());
            record.setObjectType(visit.getObjectType());
            record.setObjectId(visit.getObjectId());
            record.setObjectName(visit.getObjectName());
            if (!NumberConstants.INTEGER_ONE.equals(setting.getLocationDeviationFlag())
                    || !isValidLocation(visit.getLongitude(), visit.getLatitude())) {
                record.setLocationResult(HrAttLocationResultEnum.NOT_APPLICABLE.getCode());
                return;
            }
            double distance = HrAttPlaceService.distanceMeter(record.getSignInLongitude(), record.getSignInLatitude(),
                    visit.getLongitude(), visit.getLatitude());
            record.setLocationResult(distance <= setting.getLocationDeviationMeters()
                    ? HrAttLocationResultEnum.MATCH.getCode() : HrAttLocationResultEnum.DEVIATION.getCode());
            return;
        }
        // 无拜访行：固化通用拜访对象快照（独立签到/申请无拜访行场景）；地点校验不适用
        record.setObjectType(reqVo.getObjectType());
        record.setObjectId(reqVo.getObjectId());
        record.setObjectName(reqVo.getObjectName());
        record.setLocationResult(HrAttLocationResultEnum.NOT_APPLICABLE.getCode());
    }

    /**
     * 将签到/签退/跟进照片关联到统一文件关系表。
     *
     * @param signInId 签到记录ID
     * @param fileReq  统一文件关联参数
     * @param objType  业务文件类型（服务端固定，客户端不可覆盖）
     */
    private void relatePhotos(Long signInId, BizFileReq fileReq, FileObjTypeEnum objType) {
        if (fileReq == null || fileReq.getAddFileList() == null || fileReq.getAddFileList().isEmpty()) {
            return;
        }
        // 业务类型由服务端固定，避免客户端把签到附件关联到其他业务对象。
        fileReq.setObjType(objType.getObjType());
        sysFileService.updateFileRelated(fileReq, signInId);
    }

    /**
     * 分页查询签到记录（默认最近 7 天、我的模式；keyword 模糊员工姓名与对象名）。
     *
     * @param reqVo 查询条件
     * @return 分页结果
     */
    public BaseResult<Page<HrAttSignInPageRespVo>> page(HrAttSignInPageReqVo reqVo) {
        signInPermissionService.checkRecordMenu();
        return queryPage(reqVo);
    }

    /**
     * 分页取数由PC与APP共用；PC菜单校验与APP本人约束分别在各自入口执行。
     */
    private BaseResult<Page<HrAttSignInPageRespVo>> queryPage(HrAttSignInPageReqVo reqVo) {
        preparePage(reqVo);
        Page<HrAttSignInPageRespVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        Page<HrAttSignInPageRespVo> result = baseMapper.selectSignInPage(page, reqVo);
        for (HrAttSignInPageRespVo r : result.getRecords()) {
            r.setDurationText(formatDuration(r.getDurationMinutes(), r.getStatus()));
        }
        return BaseResult.ofSuccess(result);
    }

    /**
     * APP 本人签到记录分页（PRD 3.6：仅本人记录，筛选只用单一状态字段）。
     *
     * <p>复用内部分页查询，由服务端强制收敛，APP不要求PC记录菜单：
     * scope=1「我的」（客户端传 2 团队无效）、清空签到人漏斗入参；
     * 默认最近 7 天、状态多选、签到时间倒序。</p>
     *
     * @param reqVo 查询条件（pageNum/pageSize/statuses/startDate/endDate/keyword）
     * @return 本人记录分页
     */
    public BaseResult<Page<HrAttSignInPageRespVo>> myPage(HrAttSignInPageReqVo reqVo) {
        reqVo.setScope(NumberConstants.INTEGER_ONE);
        reqVo.setUserIds(null);
        return queryPage(reqVo);
    }

    /**
     * 查询外出申请下的签到记录集合（APP 本人入口）。
     *
     * <p>服务端强制仅本人：非本人申请按无记录返回，不泄露他人签到信息；
     * 按签到时间倒序，最新一次在最上。申请详情请使用
     * {@link #listByOutApplyForApplicant(Long, Long)}，由申请查看权限控制。</p>
     *
     * @param outApplyId 外出申请ID（路径参数）
     * @return 签到记录列表，无记录返回空列表
     */
    public List<HrAttSignInByOutApplyRespVo> listByOutApply(Long outApplyId) {
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        return listByOutApplyForApplicant(outApplyId, user.getUserId());
    }

    /**
     * 查询指定外出申请人的签到记录，供已通过申请查看权限校验的申请详情复用。
     *
     * <p>APP 本人入口仍走 {@link #listByOutApply(Long)}，避免非申请人查看他人签到。</p>
     *
     * @param outApplyId      外出申请ID
     * @param applicantUserId 申请人用户ID
     * @return 签到记录列表，无记录返回空列表
     */
    List<HrAttSignInByOutApplyRespVo> listByOutApplyForApplicant(Long outApplyId, Long applicantUserId) {
        if (!JHLongUtil.isNotNullOrZero(outApplyId) || !JHLongUtil.isNotNullOrZero(applicantUserId)) {
            throw new ServiceException(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        List<HrAttSignIn> records = baseMapper.selectList(new LambdaQueryWrapper<HrAttSignIn>()
                .eq(HrAttSignIn::getOrgId, user.getOrgId())
                .eq(HrAttSignIn::getUserId, applicantUserId)
                .eq(HrAttSignIn::getOutApplyId, outApplyId)
                .orderByDesc(HrAttSignIn::getSignInTime));
        List<HrAttSignInByOutApplyRespVo> result = new ArrayList<>(records.size());
        for (HrAttSignIn record : records) {
            HrAttSignInByOutApplyRespVo vo = new HrAttSignInByOutApplyRespVo();
            vo.setId(record.getId());
            vo.setStatus(record.getStatus());
            vo.setSignInTime(record.getSignInTime());
            vo.setSignOutTime(record.getSignOutTime());
            vo.setSignInAddress(record.getSignInAddress());
            vo.setSignOutAddress(record.getSignOutAddress());
            vo.setObjectId(record.getObjectId());
            vo.setObjectName(record.getObjectName());
            result.add(vo);
        }
        return result;
    }

    /**
     * 动态漏斗-签到用户：按当前分页条件去重返回 user_id + user_name。
     *
     * @param reqVo 查询条件（含 funnelKeyword/funnelSorts）
     * @return 去重用户分页（id=user_id, value=user_name）
     */
    public BaseResult<Page<DownListVo>> funnelSignInUser(HrAttSignInPageReqVo reqVo) {
        signInPermissionService.checkRecordMenu();
        preparePage(reqVo);
        Page<DownListVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        return BaseResult.ofSuccess(baseMapper.funnelSignInUser(page, reqVo));
    }

    /**
     * 列表与漏斗统一缺省范围和鉴权，显式传入的时间仍保持原接口含首尾语义。
     */
    private void preparePage(HrAttSignInPageReqVo reqVo) {
        if (reqVo.getScope() == null) {
            reqVo.setScope(NumberConstants.INTEGER_ONE);
        }
        if ((reqVo.getScope() != 1 && reqVo.getScope() != 2)
                || reqVo.getPageNum() == null || reqVo.getPageNum() < 1
                || reqVo.getPageSize() == null || reqVo.getPageSize() < 1 || reqVo.getPageSize() > 200) {
            throw new ServiceException(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
        signInPermissionService.apply(reqVo, reqVo.getScope() == 1);
        if (reqVo.getEndDate() == null) {
            reqVo.setEndDate(Date.from(LocalDate.now(BUSINESS_ZONE).plusDays(1)
                    .atStartOfDay(BUSINESS_ZONE).toInstant().minusMillis(1)));
        } else {
            reqVo.setEndDate(Date.from(reqVo.getEndDate().toInstant().atZone(BUSINESS_ZONE).plusDays(1)
                    .toLocalDate().atStartOfDay(BUSINESS_ZONE).toInstant().minusMillis(1)));
        }
        if (reqVo.getStartDate() == null) {
            LocalDate endDay = reqVo.getEndDate().toInstant().atZone(BUSINESS_ZONE).toLocalDate();
            reqVo.setStartDate(Date.from(endDay.minusDays(6).atStartOfDay(BUSINESS_ZONE).toInstant()));
        } else {
            reqVo.setStartDate(DateUtil.beginOfDay(reqVo.getStartDate()));
        }
        if (reqVo.getStartDate().after(reqVo.getEndDate())) {
            throw new ServiceException(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
    }

    /**
     * 查询签到记录详情（PC 管理端，含签到/签退/跟进照片列表，不含精确经纬度）。
     *
     * @param id 签到记录ID
     * @return 详情
     */
    public BaseResult<HrAttSignInPcDetailRespVo> detail(Long id) {
        if (!JHLongUtil.isNotNullOrZero(id)) {
            throw new ServiceException(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
        signInPermissionService.checkDetailMenu();
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        HrAttSignIn record = baseMapper.selectById(id);
        if (record == null || !Objects.equals(record.getOrgId(), simpleUser.getOrgId())) {
            throw new ServiceException(HrErrorCode.HR_ATT_SIGN_IN_NOT_FOUND);
        }
        HrAttSignInScopeReqVo scope = new HrAttSignInScopeReqVo();
        signInPermissionService.apply(scope, false);
        if (!baseMapper.canView(id, scope)) {
            throw new ServiceException(CommonErrorCode.USER_NO_ROLE_PERMISSIONS);
        }
        return BaseResult.ofSuccess(buildPcDetailResp(record));
    }

    /**
     * APP 本人签到记录详情（PRD 3.6：全程只读、仅本人；越权按「不存在或无权查看」处理）。
     *
     * @param id 签到记录ID
     * @return 详情
     */
    public BaseResult<HrAttSignInDetailRespVo> myDetail(Long id) {
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        HrAttSignIn record = baseMapper.selectById(id);
        if (record == null || !Objects.equals(record.getOrgId(), user.getOrgId())
                || !Objects.equals(record.getUserId(), user.getUserId())) {
            throw new ServiceException(HrErrorCode.HR_ATT_SIGN_IN_NOT_FOUND);
        }
        return BaseResult.ofSuccess(buildDetailResp(record));
    }

    /**
     * 查询签到记录关联的外出申请详情。
     *
     * <p>未关联外出申请、申请已被删除或不存在时返回空，
     * 签到详情不因申请数据缺失而不可用。不按业务状态过滤，
     * 已取消的申请同样返回，由前端按 businessStatus 自行判断。</p>
     *
     * @param outApplyId 外出申请ID，可为空
     * @param orgId      组织ID
     * @return 外出申请详情，可为空
     */
    private HrAttSignInOutApplyRespVo fillOutApply(Long outApplyId, Long orgId) {
        if (outApplyId == null) {
            return null;
        }
        return hrAttOutMapper.selectOutApplyById(outApplyId, orgId);
    }

    /**
     * 填充签到人的员工头像。
     *
     * <p>取数口径与绩效评价一致：按账号头像（sys_account.account_avatar_id → 文件路径）填充，
     * 键为组织用户ID，故无需经归属换算员工档案ID。无头像时由账号服务返回空串，
     * 前端据此渲染默认头像。</p>
     *
     * @param userId 签到人的组织用户ID
     * @return 头像路径，无头像时返回空串
     */
    private String fillUserAvatar(Long userId) {
        if (userId == null) {
            return StrUtil.EMPTY;
        }
        List<SysUserAvatarVo> avatars = sysAccountService.getAvatarByUserIds(List.of(userId));
        if (CollUtil.isEmpty(avatars)) {
            return StrUtil.EMPTY;
        }
        return StrUtil.blankToDefault(avatars.get(0).getAccountAvatarPath(), StrUtil.EMPTY);
    }

    /**
     * 组装签到记录详情（PC 管理端）：在共用组装基础上追加员工头像。
     *
     * <p>APP 本人详情不展示头像，不经过本方法。</p>
     *
     * @param record 签到记录（已过权限校验）
     * @return PC 端详情响应
     */
    private HrAttSignInPcDetailRespVo buildPcDetailResp(HrAttSignIn record) {
        HrAttSignInPcDetailRespVo respVo = new HrAttSignInPcDetailRespVo();
        BeanUtil.copyProperties(buildDetailResp(record), respVo);
        respVo.setUserAvatarPath(fillUserAvatar(record.getUserId()));
        return respVo;
    }

    /**
     * 组装签到记录详情（PC/APP 共用）。
     *
     * @param record 签到记录（已过权限校验）
     * @return 详情响应
     */
    private HrAttSignInDetailRespVo buildDetailResp(HrAttSignIn record) {
        Long id = record.getId();
        HrAttSignInDetailRespVo respVo = new HrAttSignInDetailRespVo();
        BeanUtil.copyProperties(record, respVo);

        // 枚举名称已下线，前端按 status / objectType / locationResult / isInto 编码自行翻译
        // 拜访时长文案：签到中显示进行中；有效签退按小时/分钟显示并省略零值单位。
        respVo.setDurationText(buildDurationText(record));
        if (record.getSignOutTime() == null && Integer.valueOf(1).equals(record.getStatus())) {
            respVo.setSignOutDeadline(currentDeadline(record, loadSettingForSignOut(record.getOrgId())));
        }
        // 外出申请详情：单条记录一条 SQL 联查，无 N+1；查不到则留空不抛异常
        respVo.setOutApply(fillOutApply(record.getOutApplyId(), record.getOrgId()));
        respVo.setObjectLocation(resolveObjectLocation(record));

        // 照片列表
        respVo.setSignInPhotoUrls(listFilePaths(id, FileObjTypeEnum.HR_ATT_SIGN_IN_PHOTO.getObjType()));
        if (record.getSignOutTime() != null) {
            respVo.setSignOutPhotoUrls(listFilePaths(id, FileObjTypeEnum.HR_ATT_SIGN_OUT_PHOTO.getObjType()));
        } else {
            respVo.setSignOutPhotoUrls(Collections.emptyList());
        }
        followUpService.fillDetail(record, respVo);

        // 历史对象快照不变，可用性按当前查看人的原分页查询结果返回，忽略旧固化标记。
        respVo.setObjectInvalidFlag(resolveObjectInvalidFlag(record.getObjectType(), record.getObjectId()));
        return respVo;
    }

    /**
     * 详情只读取已固化的拜访行关联，缺少ID或明细时直接展示签到地点，不重新匹配对象。
     *
     * @param record 已通过详情权限校验的签到记录
     * @return 拜访地点名称、详细地址或签到地点，均为空时返回空
     */
    private String resolveObjectLocation(HrAttSignIn record) {
        String fallback = StrUtil.blankToDefault(record.getSignInAddress(), null);
        if (!JHLongUtil.isNotNullOrZero(record.getOutApplyId())
                || !JHLongUtil.isNotNullOrZero(record.getOutTravelRowId())) {
            return fallback;
        }
        HrAttOutVisit visit = hrAttOutVisitMapper.selectOne(new LambdaQueryWrapper<HrAttOutVisit>()
                .select(HrAttOutVisit::getPlaceName, HrAttOutVisit::getAddress)
                .eq(HrAttOutVisit::getId, record.getOutTravelRowId())
                .eq(HrAttOutVisit::getApplyId, record.getOutApplyId())
                .eq(HrAttOutVisit::getOrgId, record.getOrgId()));
        return visit == null ? fallback : StrUtil.blankToDefault(visit.getPlaceName(),
                StrUtil.blankToDefault(visit.getAddress(), fallback));
    }

    /**
     * 按原选择分页判断对象当前是否可选，沿用缓存、ES、登录人及权限上下文。
     *
     * @param objectType 对象类型：58客户 59供货商 60承运商 61服务商 82线索
     * @param objectId 原对象ID
     * @return 0可选，1不可选，未绑定对象为null；查询失败不返回失效
     */
    private Integer resolveObjectInvalidFlag(Integer objectType, Long objectId) {
        // 1. 未绑定对象不查询，历史非法类型或ID仅允许走通用跟进。
        if (objectId == null) {
            return null;
        }
        if (!JHLongUtil.isNotNullOrZero(objectId) || objectId < 0 || objectType == null) {
            return NumberConstants.INTEGER_ONE;
        }
        // 2. 每次只调用对应类型的原分页Service，不另写状态/权限SQL或强制绕过缓存。
        boolean available = switch (objectType) {
            case 58 -> {
                CrmPrivateOpenCustomerPageReqVo request = new CrmPrivateOpenCustomerPageReqVo();
                request.setCustomerIds(List.of(objectId));
                request.setRange(1);
                request.setPageNum(1);
                request.setPageSize(1);
                yield containsObject(customerBaseService.privateAndOpenPage(request), objectId, CrmCustomerListVo::getCustomerId);
            }
            case 59 -> {
                BpSupplierArchivesReqVo request = new BpSupplierArchivesReqVo();
                request.setSupplierIds(List.of(objectId));
                request.setCategoryId(NumberConstants.LONG_ZERO);
                request.setOnlyMySelf(false);
                request.setPageNum(1);
                request.setPageSize(1);
                yield containsObject(supplierArchivesService.findList(request), objectId, BpSupplierArchivesListPageVo::getSupplierId);
            }
            case 60 -> {
                BpCarrierArchivesReqVo request = new BpCarrierArchivesReqVo();
                request.setCarrierIds(List.of(objectId));
                request.setCategoryId(NumberConstants.LONG_ZERO);
                request.setOnlyMySelf(false);
                request.setPageNum(1);
                request.setPageSize(1);
                yield containsObject(carrierArchivesService.findList(request), objectId, BpCarrierArchivesListPageVo::getCarrierId);
            }
            case 61 -> {
                BpDealingsArchivesReqVo request = new BpDealingsArchivesReqVo();
                request.setDealingsIds(List.of(objectId));
                request.setCategoryId(NumberConstants.LONG_ZERO);
                request.setOnlyMySelf(false);
                request.setPageNum(1);
                request.setPageSize(1);
                yield containsObject(dealingsArchivesService.findList(request), objectId, BpDealingsArchivesListPageVo::getDealingsId);
            }
            case 82 -> {
                BoClueBasePageReqDto request = new BoClueBasePageReqDto();
                request.setClueIds(List.of(objectId));
                request.setClueType(0);
                request.setPageNum(1);
                request.setPageSize(1);
                yield containsObject(BaseResult.ofSuccess(cluePageQuery.list(request)), objectId, BoClueBaseVo::getClueId);
            }
            default -> false;
        };
        log.debug("签到拜访对象分页校验完成，objectType={}, objectId={}, available={}", objectType, objectId, available);
        return available ? NumberConstants.INTEGER_ZERO : NumberConstants.INTEGER_ONE;
    }

    /**
     * 只接受成功分页中匹配目标ID的记录；失败响应与异常不能被解释为对象失效。
     *
     * @param response 原分页Service返回值
     * @param objectId 待校验对象ID
     * @param idGetter 分页行的业务主键读取方法
     * @param <T> 原分页行类型
     * @return 是否返回目标对象
     */
    private <T> boolean containsObject(BaseResult<Page<T>> response, Long objectId, Function<T, Long> idGetter) {
        if (response == null) {
            throw new ServiceException(ResultCode.INTERNAL_SERVER_ERROR);
        }
        if (!response.isSuccess()) {
            throw new ServiceException(response.errorCode(), response.getArgs());
        }
        if (response.getData() == null || response.getData().getRecords() == null) {
            throw new ServiceException(ResultCode.INTERNAL_SERVER_ERROR);
        }
        return response.getData().getRecords().stream().filter(Objects::nonNull)
                .anyMatch(row -> Objects.equals(objectId, idGetter.apply(row)));
    }

    /**
     * 拜访时长文案：签到中显示进行中；有有效签退省略零值单位；未签退显示横线。
     *
     * @param record 签到记录
     * @return 文案
     */
    private String buildDurationText(HrAttSignIn record) {
        return formatDuration(record.getDurationMinutes(), record.getStatus());
    }

    /**
     * 格式化持续时长（PC 签到记录 PRD §3.x 字段 8 口径）：签到中显示"进行中"；
     * 正常或异常且有有效签退按小时和分钟输出，省略零值单位；未签退显示"—"。
     *
     * @param minutes 持续时长（分钟），签退成功后计算
     * @param status  状态：1签到中 2正常 3异常
     * @return 文案
     */
    private String formatDuration(Integer minutes, Integer status) {
        if (HrAttSignInStatusEnum.SIGNING.getCode().equals(status)) {
            return "进行中";
        }
        if (minutes == null) {
            return "—";
        }
        return joinDuration(minutes);
    }

    /**
     * 按小时和分钟显示持续时长，省略零值单位，零时长显示横线。
     *
     * @param minutes 分钟数
     * @return 文案
     */
    private String joinDuration(long minutes) {
        return HrAttSignInDurationUtil.format(minutes, i18nConverter);
    }

    /**
     * 按 objId + objType 查询 sys_file_related 文件路径列表（用于详情照片展示）。
     */
    private List<String> listFilePaths(Long objId, Integer objType) {
        List<SysFile> files = sysFileRelatedService.queryFilesByObjIdAndType(objId, objType);
        if (CollUtil.isEmpty(files)) {
            return Collections.emptyList();
        }
        return files.stream().map(SysFile::getFilePath).filter(Objects::nonNull).collect(Collectors.toList());
    }
}
