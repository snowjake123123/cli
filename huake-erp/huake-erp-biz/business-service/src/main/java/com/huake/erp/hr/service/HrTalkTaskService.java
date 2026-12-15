package com.huake.erp.hr.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.common.annotation.PanoramaTemplateData;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.service.AbstractOrderQueryService;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.FuzzyMatcherUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.file.annotation.FileObjTypeData;
import com.huake.erp.file.api.vo.FileTypeModel;
import com.huake.erp.file.service.IFileObjService;
import com.huake.erp.hr.dao.HrEmployeeFileMapper;
import com.huake.erp.hr.dao.HrEmployeeFileJobMapper;
import com.huake.erp.hr.dao.HrEmployeeJobHistoryMapper;
import com.huake.erp.hr.entity.HrEmployeeFileBase;
import com.huake.erp.hr.entity.HrEmployeeFileJob;
import com.huake.erp.hr.entity.HrEmployeeJobHistory;
import com.huake.erp.hr.entity.HrTalkAttendee;
import com.huake.erp.hr.entity.HrTalkRelation;
import com.huake.erp.hr.entity.HrTalkSignRecord;
import com.huake.erp.hr.entity.HrTalkTask;
import com.huake.erp.hr.enums.HrEmploymentStatusEnum;
import com.huake.erp.hr.enums.HrJobNatureEnum;
import com.huake.erp.hr.enums.HrTalkSceneEnum;
import com.huake.erp.hr.enums.HrTalkSignActionEnum;
import com.huake.erp.hr.enums.HrTalkSignRoleEnum;
import com.huake.erp.hr.enums.HrTalkStatusEnum;
import com.huake.erp.hr.dao.HrTalkAttendeeMapper;
import com.huake.erp.hr.dao.HrTalkRelationMapper;
import com.huake.erp.hr.dao.HrTalkSignRecordMapper;
import com.huake.erp.hr.dao.HrTalkTaskMapper;
import com.huake.erp.hr.util.WorkAgeCalcUtil;
import com.huake.erp.hr.vo.req.HrTalkDuplicateCheckReqVo;
import com.huake.erp.hr.vo.req.HrTalkFunnelReqVo;
import com.huake.erp.hr.vo.req.HrTalkTaskPageReqVo;
import com.huake.erp.hr.vo.resp.HrParamSettingRespVo;
import com.huake.erp.hr.vo.resp.HrTalkAttendeeVo;
import com.huake.erp.hr.vo.resp.HrTalkIntervieweeFileVo;
import com.huake.erp.hr.vo.resp.HrTalkMySealRespVo;
import com.huake.erp.hr.vo.resp.HrTalkSignRecordListRespVo;
import com.huake.erp.hr.vo.resp.HrTalkSignRecordRespVo;
import com.huake.erp.hr.vo.resp.HrTalkTaskDetailRespVo;
import com.huake.erp.hr.vo.resp.HrTalkTaskPageRespVo;
import com.huake.erp.i18n.convert.I18nConverter;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.constants.NullDefaultConstants;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.FileObjTypeEnum;
import com.huake.erp.model.base.msg.HrErrorCode;
import com.huake.erp.model.base.response.ErrorCodeModel;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.model.base.vo.SortVO;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.security.model.SimpleUserInfo;
import com.huake.erp.user.dao.SysUserMapper;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.user.service.SysAccountService;
import com.huake.erp.user.service.SysUserService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 面谈任务查询 服务实现类（列表/漏斗/详情组装/风险裁剪/防重检查/签章查询/附件接入）
 *
 * @author 杨海生
 * @since 2026-09-14
 */
@Slf4j
@Service
@FileObjTypeData(objType = {FileObjTypeEnum.HR_TALK_FILE})
@PanoramaTemplateData(billType = BizSourceBillTypeEnum.HR_TALK)
public class HrTalkTaskService extends AbstractOrderQueryService<HrTalkTaskMapper, HrTalkTask> implements IFileObjService {

    /**
     * 无签字角色（前端按钮判断用：0 无 1 被面谈人 2 主谈人）
     */
    private static final int SIGN_ROLE_NONE = 0;

    /**
     * 已开启签字确认
     */
    private static final Integer NEED_SIGN_YES = 1;

    @Resource
    private HrTalkTaskMapper hrTalkTaskMapper;

    @Resource
    private I18nConverter i18nConverter;

    @Resource
    private HrTalkTaskPermissionQueryService permissionQueryService;

    @Resource
    private HrTalkAttendeeMapper hrTalkAttendeeMapper;

    @Resource
    private HrTalkRelationMapper hrTalkRelationMapper;

    @Resource
    private HrTalkSignRecordMapper hrTalkSignRecordMapper;

    @Resource
    private HrEmployeeFileMapper hrEmployeeFileMapper;

    @Resource
    private HrEmployeeFileJobMapper hrEmployeeFileJobMapper;

    @Resource
    private HrEmployeeJobHistoryMapper hrEmployeeJobHistoryMapper;

    @Resource
    private HrEmployeeParamSettingService paramSettingService;

    @Resource
    private HrTalkRelationLoadService hrTalkRelationLoadService;

    @Resource
    private SysUserService sysUserService;

    @Resource
    private SysAccountService sysAccountService;

    @Resource
    private SysUserMapper sysUserMapper;

    /**
     * 附件编码查询（附件四步接入之 getObjCode，返回任务编码）
     *
     * @param ids 任务id集合
     * @return 任务编码集合
     */
    @Override
    public Set<FileTypeModel> getObjCode(List<Long> ids) {
        Set<FileTypeModel> codes = new HashSet<>();
        List<HrTalkTask> tasks = this.listByIds(ids);
        for (HrTalkTask task : tasks) {
            FileTypeModel model = new FileTypeModel();
            model.setCode(task.getCode());
            model.setObjId(task.getId());
            codes.add(model);
        }
        return codes;
    }

    /**
     * 分页查询面谈任务（身份与数据权限可见性 + 状态升序计划时间倒序 + 风险裁剪；全量例外权限跳过可见性条件）
     *
     * @param reqVo 查询条件
     * @return 任务分页数据
     */
    public Page<HrTalkTaskPageRespVo> page(HrTalkTaskPageReqVo reqVo) {
        // 1. 组装当前用户与可见性条件（含全量例外标志）
        SecurityUserInfo user = SecurityUtil.getUser();
        reqVo.setOrgId(user.getOrgId());
        permissionQueryService.fillVisibleCondition(reqVo, user);
        // 2. 排序键保持前端传来的驼峰，由 XML 白名单映射真实列；时长列为计算字段，不能转下划线
        List<SortVO> sorts = reqVo.getSorts();
        if (CollUtil.isNotEmpty(sorts)) {
            // 仅接受普通列标识符，防止动态排序拼入 SQL 表达式；不限制业务字段白名单
            sorts.removeIf(sort -> sort == null || StrUtil.isBlank(sort.getSortKey())
                    || !sort.getSortKey().matches("[A-Za-z_][A-Za-z0-9_]*"));
            for (SortVO sort : sorts) {
                // 排序方向仅 asc/desc 有效（前端传 descending/ascending 时为空，走默认 else），非法值回退 desc
                if (!"asc".equalsIgnoreCase(sort.getSortValue()) && !"desc".equalsIgnoreCase(sort.getSortValue())) {
                    sort.setSortValue("desc");
                }
            }
        }
        // 3. 数据库分页查询
        Page<HrTalkTaskPageRespVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        Page<HrTalkTaskPageRespVo> result = hrTalkTaskMapper.page(page, reqVo);
        // 4. 批量装载旁听与待确认签字状态，供列表隐藏非法的取消目标。
        List<Long> pageIds = result.getRecords().stream().map(HrTalkTaskPageRespVo::getId).collect(Collectors.toList());
        Set<Long> myAttendTalkIds = listMyAttendTalkIds(pageIds, user.getUserId());
        Set<Long> waitConfirmIds = result.getRecords().stream()
                .filter(record -> Objects.equals(record.getStatus(), HrTalkStatusEnum.WAIT_CONFIRM.getVal()))
                .map(HrTalkTaskPageRespVo::getId).collect(Collectors.toSet());
        Set<Long> intervieweeSignedIds = new HashSet<>();
        if (CollUtil.isNotEmpty(waitConfirmIds)) {
            intervieweeSignedIds = hrTalkSignRecordMapper.selectList(new LambdaQueryWrapper<HrTalkSignRecord>()
                            .select(HrTalkSignRecord::getTalkId)
                            .in(HrTalkSignRecord::getTalkId, waitConfirmIds)
                            .eq(HrTalkSignRecord::getSignRole, HrTalkSignRoleEnum.INTERVIEWEE.getVal())
                            .eq(HrTalkSignRecord::getActionType, HrTalkSignActionEnum.SIGN.getVal()))
                    .stream().map(HrTalkSignRecord::getTalkId).collect(Collectors.toSet());
        }
        // 5. 风险字段裁剪与当前用户业务操作资格
        // 创建人=-1（规则自动生成）统一按 i18n"系统创建"展示，与创建人漏斗口径一致（存量快照"系统生成"一并覆盖）
        String systemCreatorName = i18nConverter.convertConstant(
                CommonConstants.SYSTEM_CREATOR, UserLocaleContextHolder.getLocale());
        Set<Long> editSubordinateUserIds = permissionQueryService.listEditSubordinateUserIds(user.getOrgId(), user.getUserId());
        for (HrTalkTaskPageRespVo record : result.getRecords()) {
            if (Objects.equals(record.getCreateBy(), CommonConstants.SYSTEM_BY)) {
                record.setCreateName(systemCreatorName);
            }
            boolean intervieweeSigned = intervieweeSignedIds.contains(record.getId());
            // 操作资格=创建人本人 ∪ 主谈人及其直属/分属上级链 ∪ 组织总经理
            // 编辑、状态切换、取消及删除均额外包含创建人直属/分属上级链。
            boolean operatePermission = permissionQueryService.hasOperatePermission(
                    record.getInterviewerId(), record.getCreateBy(), user.getOrgId(), user.getUserId());
            // 编辑资格额外包含创建人上级，参与人身份不得覆盖较高的编辑权限。
            boolean editPermission = operatePermission || permissionQueryService.hasCreatorSuperiorEditPermission(
                    record.getCreateBy(), editSubordinateUserIds);
            boolean attendee = myAttendTalkIds.contains(record.getId()) && !editPermission;
            record.setAttendeeReadOnly(attendee);
            record.setEditPermission(editPermission);
            record.setCancelPermission(!attendee && !intervieweeSigned && editPermission);
            // 删除前置拦截供前端按行过滤，口径与后端删除校验一致（纯旁听人无权限）
            record.setDeletePermission(!attendee && editPermission);
            record.setIntervieweeSigned(intervieweeSigned);
            // 风险仅向具备业务操作身份的非被面谈人开放，不因任务查看范围扩大而开放。
            if (!editPermission || Objects.equals(record.getIntervieweeUserId(), user.getUserId())) {
                record.setHighRisk(null);
            }
            if (attendee
                    || Objects.equals(record.getIntervieweeUserId(), user.getUserId())) {
                record.setNeedSign(null);
            }
            fillPageEnumName(record);
        }
        return result;
    }

    /**
     * 左侧状态计数（可见性口径：0 全部 + 各状态数量）
     *
     * @param reqVo 查询条件
     * @return 数量列表
     */
    public List<DownListVo> leftCount(HrTalkFunnelReqVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        reqVo.setOrgId(user.getOrgId());
        permissionQueryService.fillVisibleCondition(reqVo, user);
        return hrTalkTaskMapper.leftCount(reqVo);
    }

    /**
     * 查询面谈状态候选（固定枚举数量可控，保留全量列表契约）
     *
     * @param reqVo 查询条件
     * @return 状态候选列表
     */
    public List<DownListVo> funnelStatus(HrTalkFunnelReqVo reqVo) {
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        reqVo.setOrgId(simpleUser.getOrgId());
        permissionQueryService.fillVisibleCondition(reqVo, SecurityUtil.getUser());
        List<DownListVo> list = hrTalkTaskMapper.funnelStatus(reqVo);
        if (list.isEmpty()) {
            // 无任何可见数据时补"空"占位，避免空下拉（原 SQL UNION FROM DUAL 分支被租户拦截器追加 tenant_id 报 90030，改为服务层补齐）
            DownListVo empty = new DownListVo();
            empty.setValue("空");
            list.add(empty);
        }
        return list;
    }

    /**
     * 查询面谈场景候选（固定枚举数量可控，保留全量列表契约）
     *
     * @param reqVo 查询条件
     * @return 场景候选列表
     */
    public List<DownListVo> funnelScene(HrTalkFunnelReqVo reqVo) {
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        reqVo.setOrgId(simpleUser.getOrgId());
        permissionQueryService.fillVisibleCondition(reqVo, SecurityUtil.getUser());
        return hrTalkTaskMapper.funnelScene(reqVo);
    }

    /**
     * 分页查询所属部门候选，保持列表普通查询与可见性口径
     *
     * @param reqVo 列表查询条件
     * @return 部门候选分页
     */
    public Page<DownListVo> funnelDept(HrTalkTaskPageReqVo reqVo) {
        HrTalkTaskPageReqVo queryVo = buildFunnelQuery(reqVo);
        Page<DownListVo> page = new Page<>(queryVo.getPageNum(), queryVo.getPageSize());
        Page<DownListVo> result = hrTalkTaskMapper.funnelDept(page, queryVo);
        fillFunnelEmptyName(result);
        return result;
    }

    /**
     * 分页查询主谈人候选，保持列表普通查询与可见性口径
     *
     * @param reqVo 列表查询条件
     * @return 主谈人候选分页
     */
    public Page<DownListVo> funnelInterviewer(HrTalkTaskPageReqVo reqVo) {
        HrTalkTaskPageReqVo queryVo = buildFunnelQuery(reqVo);
        Page<DownListVo> page = new Page<>(queryVo.getPageNum(), queryVo.getPageSize());
        Page<DownListVo> result = hrTalkTaskMapper.funnelInterviewer(page, queryVo);
        fillFunnelEmptyName(result);
        return result;
    }

    /**
     * 分页查询被面谈人候选，保持列表普通查询与可见性口径
     *
     * @param reqVo 列表查询条件
     * @return 被面谈人候选分页（名称取当前员工档案维度表，改名实时生效）
     */
    public Page<DownListVo> funnelInterviewee(HrTalkTaskPageReqVo reqVo) {
        HrTalkTaskPageReqVo queryVo = buildFunnelQuery(reqVo);
        Page<DownListVo> page = new Page<>(queryVo.getPageNum(), queryVo.getPageSize());
        Page<DownListVo> result = hrTalkTaskMapper.funnelInterviewee(page, queryVo);
        fillFunnelEmptyName(result);
        return result;
    }

    /**
     * 分页查询创建人候选，保持列表普通查询与可见性口径
     *
     * @param reqVo 列表查询条件
     * @return 创建人候选分页（名称取当前 sys_user，改名实时生效；-1 规则自动生成转系统创建文案）
     */
    public Page<DownListVo> funnelCreator(HrTalkTaskPageReqVo reqVo) {
        HrTalkTaskPageReqVo queryVo = buildFunnelQuery(reqVo);
        Page<DownListVo> page = new Page<>(queryVo.getPageNum(), queryVo.getPageSize());
        Page<DownListVo> result = hrTalkTaskMapper.funnelCreator(page, queryVo);
        fillSystemCreatorName(result);
        return result;
    }

    /**
     * 复制普通查询上下文，剥离全部漏斗条件并重新计算权限、空桶搜索与系统创建搜索标志
     *
     * @param reqVo 原始列表查询条件
     * @return 不污染原始入参的漏斗查询条件
     */
    private HrTalkTaskPageReqVo buildFunnelQuery(HrTalkTaskPageReqVo reqVo) {
        HrTalkTaskPageReqVo queryVo = new HrTalkTaskPageReqVo();
        BeanUtils.copyProperties(reqVo, queryVo);
        // 候选不受本列及其它漏斗筛选联动影响，已选置顶参数仍保留。
        queryVo.setStatuses(null);
        queryVo.setScenes(null);
        queryVo.setDeptIds(null);
        queryVo.setInterviewerIds(null);
        queryVo.setIntervieweeIds(null);
        queryVo.setCreateBys(null);
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        queryVo.setOrgId(simpleUser.getOrgId());
        queryVo.setUserIdsPermission(null);
        permissionQueryService.fillVisibleCondition(queryVo, SecurityUtil.getUser());
        String emptyName = i18nConverter.convertConstant(NullDefaultConstants.NULL, UserLocaleContextHolder.getLocale());
        queryVo.setFunnelKeywordHitsEmpty(StrUtil.isBlank(queryVo.getFunnelKeyword())
                || StrUtil.containsIgnoreCase(emptyName, queryVo.getFunnelKeyword()));
        // 创建人漏斗关键字命中"系统创建"文案时，-1 系统生成候选参与搜索（与面谈模板漏斗同口径）
        String systemCreator = i18nConverter.convertConstant(CommonConstants.SYSTEM_CREATOR, UserLocaleContextHolder.getLocale());
        queryVo.setFuzzyQuerySystemCreate(StrUtil.isNotBlank(queryVo.getFunnelKeyword())
                && FuzzyMatcherUtil.isMatchIgnoreSpaces(queryVo.getFunnelKeyword(), systemCreator));
        return queryVo;
    }

    /**
     * 将漏斗空值哨兵转换为当前语言文案
     *
     * @param result 数据库分页结果
     */
    private void fillFunnelEmptyName(Page<DownListVo> result) {
        String emptyName = i18nConverter.convertConstant(NullDefaultConstants.NULL, UserLocaleContextHolder.getLocale());
        for (DownListVo candidate : result.getRecords()) {
            if (Objects.equals(candidate.getId(), NullDefaultConstants.NULL_LONG)) {
                candidate.setValue(emptyName);
            }
        }
    }

    /**
     * 将系统创建哨兵(-1,规则自动生成)转换为当前语言文案
     *
     * @param result 创建人候选分页
     */
    private void fillSystemCreatorName(Page<DownListVo> result) {
        String systemCreator = i18nConverter.convertConstant(CommonConstants.SYSTEM_CREATOR, UserLocaleContextHolder.getLocale());
        for (DownListVo candidate : result.getRecords()) {
            if (Objects.equals(candidate.getId(), CommonConstants.SYSTEM_BY)) {
                candidate.setValue(systemCreator);
            }
        }
    }

    /**
     * 查询面谈任务详情（越权校验 + 风险裁剪 + 实际起止 + 员工档案卡片 + 旁听/关联子表组装）
     *
     * @param id 任务id
     * @return 任务详情
     */
    public HrTalkTaskDetailRespVo detail(Long id) {
        // 1. 校验存在与可见性
        SecurityUserInfo user = SecurityUtil.getUser();
        HrTalkTask task = requireVisibleTask(id, user);
        // 2. 组装详情基础字段与子表
        HrTalkTaskDetailRespVo respVo = buildDetail(task);
        // 2.5 仅主谈人和参与人账号取实时名与状态；被面谈人、部门沿用任务快照。
        fillRefLiveStatus(respVo, task);
        // 3. 被面谈人不可见风险与内部设置，任务查看权限不作为风险查看资格。
        boolean isInterviewee = Objects.equals(task.getIntervieweeUserId(), user.getUserId());
        // 4. 编辑、状态切换及取消统一包含创建人、创建人上级、主谈人链及总经理。
        // 被面谈人已签字的取消拦截由前端结合 intervieweeSigned 判定。
        boolean operatePermission = permissionQueryService.hasOperatePermission(
                task.getInterviewerId(), task.getCreateBy(), user.getOrgId(), user.getUserId());
        boolean editPermission = operatePermission || permissionQueryService.hasCreatorSuperiorEditPermission(
                task.getCreateBy(),
                permissionQueryService.listEditSubordinateUserIds(user.getOrgId(), user.getUserId()));
        // 参与人兼任有权限身份时取较高资格。
        boolean isAttendee = isMyAttendee(id, user.getUserId()) && !editPermission;
        respVo.setAttendeeReadOnly(isAttendee);
        boolean cancelPermission = editPermission;
        // 与列表共用业务操作资格；不叠加修改按钮权限或任务状态限制。
        if (!editPermission || isInterviewee) {
            respVo.setHighRisk(null);
        }
        if (isInterviewee || isAttendee) {
            respVo.setNeedSign(null);
            respVo.setHideMoreSetting(Boolean.TRUE);
        } else {
            // "更多设置"跟随编辑资格展示。
            respVo.setHideMoreSetting(!editPermission);
        }
        respVo.setMySignRole(isAttendee ? SIGN_ROLE_NONE : buildMySignRole(isInterviewee, task, user));
        respVo.setEditPermission(editPermission);
        respVo.setCancelPermission(cancelPermission);
        // 5. 被面谈人是否已签字（待确认阶段取消按钮依据，A2）
        respVo.setIntervieweeSigned(intervieweeSigned(task.getId()));
        // 6. 员工档案卡片（员工档案 tab 只读展示，R-04）
        respVo.setIntervieweeFile(buildIntervieweeFile(task.getIntervieweeId()));
        return respVo;
    }

    /**
     * 查询确认记录（确认记录弹窗，任务可见即可查；双方节点姓名/头像 + 动作记录含签章快照，4h）
     *
     * @param talkId 任务id
     * @return 确认记录整体响应（记录按操作时间正序，未签方节点身份取任务冗余）
     */
    public HrTalkSignRecordListRespVo signRecordList(Long talkId) {
        SecurityUserInfo user = SecurityUtil.getUser();
        HrTalkTask task = requireVisibleTask(talkId, user);
        List<HrTalkSignRecord> records = hrTalkSignRecordMapper.selectList(new LambdaQueryWrapper<HrTalkSignRecord>()
                .eq(HrTalkSignRecord::getTalkId, talkId)
                .orderByAsc(HrTalkSignRecord::getSignTime));
        // 1. 动作记录转 VO（提交确认/签字/驳回留痕全量返回）
        List<HrTalkSignRecordRespVo> respList = new ArrayList<>();
        for (HrTalkSignRecord record : records) {
            HrTalkSignRecordRespVo respVo = new HrTalkSignRecordRespVo();
            respVo.setId(record.getId());
            respVo.setSignUserId(record.getSignUserId());
            respVo.setSignUserName(record.getSignUserName());
            respVo.setSignRole(record.getSignRole());
            HrTalkSignRoleEnum role = HrTalkSignRoleEnum.getByVal(record.getSignRole());
            respVo.setSignRoleName(role != null ? role.getDesc() : null);
            respVo.setActionType(record.getActionType());
            HrTalkSignActionEnum action = HrTalkSignActionEnum.getByVal(record.getActionType());
            respVo.setActionTypeName(action != null ? action.getDesc() : null);
            respVo.setRejectReason(record.getRejectReason());
            respVo.setSealUrl(record.getSealUrl());
            respVo.setSignTime(record.getSignTime());
            respList.add(respVo);
        }
        // 2. 批量补头像：签字/驳回人 + 双方节点账号一次查，未设置头像留空由前端回落默认头像
        List<Long> userIds = respList.stream().map(HrTalkSignRecordRespVo::getSignUserId)
                .filter(Objects::nonNull).collect(Collectors.toList());
        if (task.getIntervieweeUserId() != null) {
            userIds.add(task.getIntervieweeUserId());
        }
        if (task.getInterviewerId() != null) {
            userIds.add(task.getInterviewerId());
        }
        Map<Long, String> avatarMap = sysAccountService.getAvatarMapByUserIds(
                userIds.stream().distinct().collect(Collectors.toList()));
        respList.forEach(respVo -> respVo.setSignUserAvatar(avatarMap.get(respVo.getSignUserId())));
        // 3. 双方节点姓名/头像（未签方节点无动作记录，身份取任务冗余字段）；任务状态随带，前端据终态切换提示与节点文案
        HrTalkSignRecordListRespVo resp = new HrTalkSignRecordListRespVo();
        resp.setRecords(respList);
        resp.setTalkStatus(task.getStatus());
        resp.setIntervieweeName(task.getIntervieweeName());
        resp.setInterviewerName(task.getInterviewerName());
        resp.setIntervieweeAvatar(task.getIntervieweeUserId() != null ? avatarMap.get(task.getIntervieweeUserId()) : null);
        resp.setInterviewerAvatar(task.getInterviewerId() != null ? avatarMap.get(task.getInterviewerId()) : null);
        return resp;
    }

    /**
     * 防重检查（R-03）：查同员工同场景未完成（待面谈/进行中/待确认）任务编号列表，新增保存前调用
     *
     * @param reqVo 防重条件
     * @return 未完成任务编号集合（无重复返回空集合）
     */
    public List<String> duplicateCheck(HrTalkDuplicateCheckReqVo reqVo) {
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        List<HrTalkTask> tasks = this.list(new LambdaQueryWrapper<HrTalkTask>()
                .eq(HrTalkTask::getIntervieweeId, reqVo.getIntervieweeId())
                .eq(HrTalkTask::getScene, reqVo.getScene())
                .in(HrTalkTask::getStatus, HrTalkStatusEnum.WAIT_TALK.getVal(),
                        HrTalkStatusEnum.TALKING.getVal(), HrTalkStatusEnum.WAIT_CONFIRM.getVal())
                .eq(HrTalkTask::getOrgId, simpleUser.getOrgId())
                .orderByDesc(HrTalkTask::getCreateTime));
        return tasks.stream().map(HrTalkTask::getCode).collect(Collectors.toList());
    }

    /**
     * 当前用户电子签章查询（B10：实时取章，无签章返回空供前端展示引导，签字接口另行校验）
     *
     * @return 签章路径
     */
    public HrTalkMySealRespVo mySeal() {
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        HrTalkMySealRespVo respVo = new HrTalkMySealRespVo();
        respVo.setSealUrl(sysUserService.getElectronicSignature(simpleUser.getUserId()));
        return respVo;
    }

    /**
     * 被面谈人是否已签字（存在 role=被面谈人 action=签字 记录）
     *
     * @param talkId 任务id
     * @return 已签字返回 true
     */
    public boolean intervieweeSigned(Long talkId) {
        Long signed = hrTalkSignRecordMapper.selectCount(new LambdaQueryWrapper<HrTalkSignRecord>()
                .eq(HrTalkSignRecord::getTalkId, talkId)
                .eq(HrTalkSignRecord::getSignRole, HrTalkSignRoleEnum.INTERVIEWEE.getVal())
                .eq(HrTalkSignRecord::getActionType, HrTalkSignActionEnum.SIGN.getVal()));
        return signed != null && signed > 0;
    }

    /**
     * 校验任务存在且当前用户可见（详情/确认记录统一入口）
     *
     * @param id   任务id
     * @param user 当前用户
     * @return 任务实体
     */
    public HrTalkTask requireVisibleTask(Long id, SecurityUserInfo user) {
        HrTalkTask task = this.getById(id);
        if (task == null) {
            throw new ServiceException(HrErrorCode.HR_TALK_NOT_EXISTS);
        }
        // 可见性 SQL 等价校验（含全量例外标志；旁听人 exists 子表由 SQL 处理）
        HrTalkFunnelReqVo visibleReqVo = new HrTalkFunnelReqVo();
        visibleReqVo.setOrgId(user.getOrgId());
        permissionQueryService.fillVisibleCondition(visibleReqVo, user);
        Integer visible = hrTalkTaskMapper.countVisible(visibleReqVo, id);
        if (visible == null || visible == 0) {
            throw new ServiceException(HrErrorCode.HR_TALK_VIEW_PERMISSION_DENIED);
        }
        return task;
    }

    /**
     * 根据员工档案id查实体（冗余换算数据源：姓名/userId）
     *
     * @param employeeId 员工档案id
     * @return 员工档案，不存在返回 null
     */
    public HrEmployeeFileBase getEmployeeById(Long employeeId) {
        return employeeId == null ? null : hrEmployeeFileMapper.selectById(employeeId);
    }

    /**
     * 员工类型枚举名（HrJobNatureEnum 无按值查询方法，本地遍历）
     *
     * @param val 员工类型值
     * @return 枚举名，未匹配返回 null
     */
    private String jobNatureName(Integer val) {
        for (HrJobNatureEnum type : HrJobNatureEnum.values()) {
            if (Objects.equals(type.getVal(), val)) {
                return type.getDesc();
            }
        }
        return null;
    }

    /**
     * 组装被面谈人员工档案卡片（编号/工号/姓名/状态/入职/离职/司龄/类型/电话，R-04）
     *
     * @param employeeId 员工档案id
     * @return 档案卡片（档案不存在返回 null）
     */
    private HrTalkIntervieweeFileVo buildIntervieweeFile(Long employeeId) {
        HrEmployeeFileBase employee = getEmployeeById(employeeId);
        if (employee == null) {
            return null;
        }
        HrTalkIntervieweeFileVo fileVo = new HrTalkIntervieweeFileVo();
        fileVo.setEmployeeId(employee.getId());
        fileVo.setEmployeeCode(employee.getEmployeeCode());
        fileVo.setEmployeeJobNumber(employee.getEmployeeJobNumber());
        fileVo.setEmployeeName(employee.getEmployeeName());
        fileVo.setPhone(employee.getPhone());
        // 工作信息：状态/入职/类型
        HrEmployeeFileJob job = hrEmployeeFileJobMapper.selectOne(new LambdaQueryWrapper<HrEmployeeFileJob>()
                .eq(HrEmployeeFileJob::getEmployeeId, employeeId).last("LIMIT 1"));
        if (job != null) {
            fileVo.setEntryDate(job.getEntryDate());
            HrEmploymentStatusEnum status = HrEmploymentStatusEnum.getByVal(job.getEmployeeStatus());
            fileVo.setEmployeeStatusName(status != null ? status.getDesc() : null);
            fileVo.setEmployeeTypeName(jobNatureName(job.getEmployeeType()));
        }
        // 离职日期：工作经历最新一条 leave_date
        HrEmployeeJobHistory history = hrEmployeeJobHistoryMapper.selectOne(
                new LambdaQueryWrapper<HrEmployeeJobHistory>()
                        .eq(HrEmployeeJobHistory::getEmployeeId, employeeId)
                        .isNotNull(HrEmployeeJobHistory::getLeaveDate)
                        .orderByDesc(HrEmployeeJobHistory::getLeaveDate)
                        .last("LIMIT 1"));
        if (history != null) {
            fileVo.setLeaveDate(history.getLeaveDate());
        }
        // 司龄：与员工档案模块同口径计算（参数规则 + 任职履历 + WorkAgeCalcUtil）
        fileVo.setServiceYears(calcServiceYears(employeeId));
        return fileVo;
    }

    /**
     * 计算司龄展示文案，与员工档案模块同口径：
     * 取员工档案参数设置的司龄规则 + 员工任职履历，统一走 WorkAgeCalcUtil 计算
     *
     * @param employeeId 员工档案id
     * @return 司龄文案（未配置规则或无履历时返回 null，与档案口径一致）
     */
    private String calcServiceYears(Long employeeId) {
        // 获取计算司龄规则（与 HrEmployeeFileService 同源：员工档案模块参数设置）
        List<HrParamSettingRespVo> settingsResp = paramSettingService
                .getSettingsRespVoByModuleIds(Collections.singletonList(BizSourceBillTypeEnum.EMPLOYEE_FILE.getValue()));
        if (CollUtil.isEmpty(settingsResp)) {
            return null;
        }
        // 查询员工的任职履历
        List<HrEmployeeJobHistory> jobHistories = hrEmployeeJobHistoryMapper.selectList(
                new LambdaQueryWrapper<HrEmployeeJobHistory>()
                        .eq(HrEmployeeJobHistory::getEmployeeId, employeeId));
        if (CollUtil.isEmpty(jobHistories)) {
            return null;
        }
        return WorkAgeCalcUtil.calcWorkAge(new Date(), Integer.valueOf(settingsResp.get(0).getParamValue()), jobHistories);
    }

    /**
     * 未完成任务的主谈人、参与人账号取实时名与状态；被面谈人及部门固定使用创建快照。
     */
    private void fillRefLiveStatus(HrTalkTaskDetailRespVo respVo, HrTalkTask task) {
        if (!HrTalkStatusEnum.WAIT_TALK.getVal().equals(task.getStatus())
                && !HrTalkStatusEnum.TALKING.getVal().equals(task.getStatus())
                && !HrTalkStatusEnum.WAIT_CONFIRM.getVal().equals(task.getStatus())) {
            return;
        }
        // 1. 主谈人账号（删除置 2，禁用置 1，正常换实时名）
        if (task.getInterviewerId() != null) {
            SysUser interviewer = sysUserMapper.selectById(task.getInterviewerId());
            if (interviewer == null) {
                respVo.setInterviewerStatus(2);
            } else {
                respVo.setInterviewerName(interviewer.getRealName());
                respVo.setInterviewerStatus(Integer.valueOf(1).equals(interviewer.getUserStatus()) ? 1 : 0);
            }
        }
        // 2. 参与人账号（批量预载：删除置 2，禁用置 1，正常换实时名）
        if (CollUtil.isNotEmpty(respVo.getAttendees())) {
            List<Long> attendeeUserIds = respVo.getAttendees().stream()
                    .map(HrTalkAttendeeVo::getUserId).filter(Objects::nonNull).distinct().collect(Collectors.toList());
            Map<Long, SysUser> userMap = attendeeUserIds.isEmpty() ? Map.of()
                    : sysUserMapper.selectBatchIds(attendeeUserIds).stream()
                            .collect(Collectors.toMap(SysUser::getUserId, user -> user, (a, b) -> a));
            for (HrTalkAttendeeVo attendee : respVo.getAttendees()) {
                if (attendee.getUserId() == null) {
                    continue;
                }
                SysUser user = userMap.get(attendee.getUserId());
                if (user == null) {
                    attendee.setStatus(2);
                } else {
                    attendee.setUserName(user.getRealName());
                    attendee.setStatus(Integer.valueOf(1).equals(user.getUserStatus()) ? 1 : 0);
                }
            }
        }
    }

    /**
     * 组装详情实体转 VO（不包含裁剪逻辑，由 detail 调用方处理）
     */
    private HrTalkTaskDetailRespVo buildDetail(HrTalkTask task) {
        HrTalkTaskDetailRespVo respVo = new HrTalkTaskDetailRespVo();
        respVo.setId(task.getId());
        respVo.setCode(task.getCode());
        respVo.setStatus(task.getStatus());
        HrTalkStatusEnum status = HrTalkStatusEnum.getByVal(task.getStatus());
        respVo.setStatusName(status != null ? status.getDesc() : null);
        respVo.setScene(task.getScene());
        HrTalkSceneEnum scene = HrTalkSceneEnum.getByVal(task.getScene());
        respVo.setSceneName(scene != null ? scene.getDesc() : null);
        respVo.setIntervieweeId(task.getIntervieweeId());
        respVo.setIntervieweeStatus(0);
        respVo.setDeptStatus(0);
        respVo.setIntervieweeName(task.getIntervieweeName());
        respVo.setIntervieweeUserId(task.getIntervieweeUserId());
        respVo.setDeptId(task.getDeptId());
        respVo.setDeptName(task.getDeptName());
        respVo.setInterviewerId(task.getInterviewerId());
        respVo.setInterviewerName(task.getInterviewerName());
        respVo.setPlanStartTime(task.getPlanStartTime());
        respVo.setPlanEndTime(task.getPlanEndTime());
        respVo.setActualStartTime(task.getActualStartTime());
        respVo.setActualEndTime(task.getActualEndTime());
        respVo.setPlace(task.getPlace());
        respVo.setRecordContent(task.getRecordContent());
        respVo.setHighRisk(task.getHighRisk());
        respVo.setNeedSign(task.getNeedSign());
        respVo.setCancelReason(task.getCancelReason());
        respVo.setCancelBy(task.getCancelBy());
        respVo.setTriggerRuleId(task.getTriggerRuleId());
        respVo.setTriggerApply(task.getTriggerApply());
        respVo.setTriggerApplyId(task.getTriggerApplyId());
        respVo.setBaseDate(task.getBaseDate());
        respVo.setCreateBy(task.getCreateBy());
        respVo.setCreateName(task.getCreateName());
        // 创建人=-1（规则自动生成）统一按 i18n"系统创建"展示，与列表/漏斗口径一致（存量快照"系统生成"一并覆盖）
        if (Objects.equals(task.getCreateBy(), CommonConstants.SYSTEM_BY)) {
            respVo.setCreateName(i18nConverter.convertConstant(
                    CommonConstants.SYSTEM_CREATOR, UserLocaleContextHolder.getLocale()));
        }
        respVo.setCreateTime(task.getCreateTime());
        // 旁听人子表
        List<HrTalkAttendee> attendees = hrTalkAttendeeMapper.selectList(new LambdaQueryWrapper<HrTalkAttendee>()
                .eq(HrTalkAttendee::getTalkId, task.getId()));
        respVo.setAttendees(attendees.stream().map(attendee -> {
            HrTalkAttendeeVo vo = new HrTalkAttendeeVo();
            vo.setUserId(attendee.getUserId());
            vo.setUserName(attendee.getUserName());
            return vo;
        }).collect(Collectors.toList()));
        // 关联对象子表（编码+标题+状态列+负责人，三表分别换算）
        List<HrTalkRelation> relations = hrTalkRelationMapper.selectList(new LambdaQueryWrapper<HrTalkRelation>()
                .eq(HrTalkRelation::getTalkId, task.getId()));
        respVo.setRelations(hrTalkRelationLoadService.buildRelationRespVos(relations, task.getOrgId()));
        return respVo;
    }

    /**
     * 当前用户签字角色：1 被面谈人 2 主谈人 0 无
     * 未开启签字（needSign=0）的任务不存在签字流程，恒返回 0：
     * 详情确认记录入口前端按 needSign===1 || mySignRole>0 判定，被面谈人视角 needSign 被裁剪为 null，
     * 若此处不按 needSign 门控，未开启签字的任务被面谈人/主谈人在任意状态都会看到"确认记录"入口
     */
    private Integer buildMySignRole(boolean isInterviewee, HrTalkTask task, SecurityUserInfo user) {
        // 未开启签字不产生确认记录，也不存在签字角色
        if (!Objects.equals(task.getNeedSign(), NEED_SIGN_YES)) {
            return SIGN_ROLE_NONE;
        }
        if (isInterviewee) {
            return HrTalkSignRoleEnum.INTERVIEWEE.getVal();
        }
        if (Objects.equals(task.getInterviewerId(), user.getUserId())) {
            return HrTalkSignRoleEnum.INTERVIEWER.getVal();
        }
        return SIGN_ROLE_NONE;
    }

    /**
     * 校验当前用户不是任务旁听人；创建人身份优先，创建人同时为旁听人时按创建人口径放行。
     * 2026-10-27 权限取大后编辑/取消/删除操作链路不再经过此校验（有操作权限即放行），当前仅签字链路使用。
     *
     * @param talkId 面谈任务 ID
     * @param createBy 任务创建人账号 ID
     * @param userId 当前用户账号 ID
     * @throws ServiceException 当前用户为旁听人且非创建人时拒绝修改
     */
    public void checkNotAttendee(Long talkId, Long createBy, Long userId) {
        checkNotAttendee(talkId, createBy, userId, HrErrorCode.HR_TALK_NO_OPERATE_PERMISSION);
    }

    /**
     * 校验当前用户不是任务旁听人，并返回指定的权限错误提示；创建人身份优先，创建人同时为旁听人时按创建人口径放行。
     * 2026-10-27 权限取大后编辑/取消/删除操作链路不再经过此校验（有操作权限即放行），当前仅签字链路使用。
     *
     * @param talkId 面谈任务 ID
     * @param createBy 任务创建人账号 ID
     * @param userId 当前用户账号 ID
     * @param errorCode 权限不足时返回的错误码
     */
    public void checkNotAttendee(Long talkId, Long createBy, Long userId, ErrorCodeModel errorCode) {
        if (isMyAttendee(talkId, userId) && !Objects.equals(createBy, userId)) {
            throw new ServiceException(errorCode);
        }
    }

    /**
     * 判断当前用户是否为指定任务的旁听人
     */
    private boolean isMyAttendee(Long talkId, Long userId) {
        return hrTalkAttendeeMapper.selectCount(new LambdaQueryWrapper<HrTalkAttendee>()
                .eq(HrTalkAttendee::getTalkId, talkId)
                .eq(HrTalkAttendee::getUserId, userId)) > 0;
    }

    /**
     * 查询当前用户旁听的任务id集合（列表风险裁剪用）
     */
    private Set<Long> listMyAttendTalkIds(List<Long> talkIds, Long userId) {
        if (CollUtil.isEmpty(talkIds)) {
            return new HashSet<>();
        }
        List<HrTalkAttendee> attendees = hrTalkAttendeeMapper.selectList(new LambdaQueryWrapper<HrTalkAttendee>()
                .in(HrTalkAttendee::getTalkId, talkIds)
                .eq(HrTalkAttendee::getUserId, userId));
        return attendees.stream().map(HrTalkAttendee::getTalkId).collect(Collectors.toSet());
    }

    /**
     * 填充列表行枚举名（状态/场景）
     */
    private void fillPageEnumName(HrTalkTaskPageRespVo record) {
        HrTalkStatusEnum status = HrTalkStatusEnum.getByVal(record.getStatus());
        record.setStatusName(status != null ? status.getDesc() : null);
        HrTalkSceneEnum scene = HrTalkSceneEnum.getByVal(record.getScene());
        record.setSceneName(scene != null ? scene.getDesc() : null);
    }
}
