package com.huake.erp.workflow.util;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.ClassUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.extra.spring.SpringUtil;
import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONUtil;
import com.aliyun.oss.common.utils.StringUtils;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.common.collect.Sets;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.i18n.util.CommonI18nParamUtil;
import com.huake.erp.message.utils.MessagePushUtil;
import com.huake.erp.message.vo.MessageBodyParam;
import com.huake.erp.message.vo.MessagePushParam;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.MessageKeyEnum;
import com.huake.erp.model.workflow.entity.PcsDeVariable;
import com.huake.erp.model.workflow.entity.PcsHiExecution;
import com.huake.erp.model.workflow.entity.PcsHiFormData;
import com.huake.erp.model.workflow.enums.PcsVariableSymbolEnum;
import com.huake.erp.user.entity.SysDept;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.user.entity.SysUserRole;
import com.huake.erp.user.service.SysDeptService;
import com.huake.erp.user.service.SysUserRoleService;
import com.huake.erp.user.service.SysUserService;
import com.huake.erp.user.vo.resp.SysUserOrgDetailVo;
import lombok.extern.slf4j.Slf4j;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.StreamSupport;

/**
 * @author wangkai
 * @since 2023-03-06
 */
@Slf4j
public final class ProcessUtil {

    private ProcessUtil() {
    }

    /**
     * 推送待办
     *
     * @param execution      流程执行实例
     * @param toIdUserIdList 待办用户集合
     * @param isUrgingMsg    待办用户集合
     */
    public static void pushTodo(MessageKeyEnum keyEnum, PcsHiExecution execution, List<Long> toIdUserIdList, Boolean isUrgingMsg) {
        if (Objects.isNull(keyEnum) || Objects.isNull(execution) || CollUtil.isEmpty(toIdUserIdList)) {
            return;
        }
        Object billNameParam = getBillNameParam(execution);
        Object[] contentParams;
        if (Boolean.TRUE.equals(isUrgingMsg)) {
            contentParams = new Object[]{execution.getFormCode(), billNameParam};
        } else {
            contentParams = new Object[]{billNameParam, execution.getFormCode()};
        }
        MessagePushParam pushParam = new MessagePushParam(toIdUserIdList);
        pushParam.setBodyParam(new MessageBodyParam(contentParams));
        // 非跳转单 不添加跳转参数
        if (!BizSourceBillTypeEnum.NOT_JUMP_ENUM_MAP.containsKey(execution.getBillType())) {
            if (Objects.isNull(execution.getSourceBillType())) {
                pushParam.setMessageJumpParamVos(pushParam.addMessageJump(execution.getFormId(),
                        BizSourceBillTypeEnum.getByValue(execution.getBillType()), execution.getFormCode(), execution.getUserId()));
            } else {
                pushParam.setMessageJumpParamVos(pushParam.addMessageJump(execution.getFormId(),
                        BizSourceBillTypeEnum.getByValue(execution.getBillType()),
                        BizSourceBillTypeEnum.getByValue(execution.getSourceBillType()), execution.getFormCode(), execution.getUserId()));
            }
        }
        MessagePushUtil.syncPushMessage(keyEnum, pushParam);
    }


    public static void pushTodo(MessageKeyEnum keyEnum, PcsHiExecution execution, List<Long> toIdUserIdList) {
        pushTodo(keyEnum, execution, toIdUserIdList, false);
    }


    /**
     * 审核拒绝后 给流程发起者发送审核被拒原因消息
     *
     * @param execution      流程执行实例
     * @param toIdUserIdList 待办用户集合
     */
    public static void pushRejectMsg(MessageKeyEnum keyEnum, PcsHiExecution execution,
                                     List<Long> toIdUserIdList, String comment) {
        if (Objects.isNull(keyEnum) || Objects.isNull(execution) || CollUtil.isEmpty(toIdUserIdList)) {
            return;
        }
        Object[] contentParams = new Object[]{getBillNameParam(execution), execution.getFormCode(), comment};
        MessagePushParam pushParam = new MessagePushParam(toIdUserIdList);
        pushParam.setBodyParam(new MessageBodyParam(contentParams));
        // 非跳转单 不添加跳转参数
        if (!BizSourceBillTypeEnum.NOT_JUMP_ENUM_MAP.containsKey(execution.getBillType())) {
            if (Objects.isNull(execution.getSourceBillType())) {
                pushParam.setMessageJumpParamVos(pushParam.addMessageJump(execution.getFormId(),
                        BizSourceBillTypeEnum.getByValue(execution.getBillType()), execution.getFormCode(), execution.getUserId()));
            } else {
                pushParam.setMessageJumpParamVos(pushParam.addMessageJump(execution.getFormId(),
                        BizSourceBillTypeEnum.getByValue(execution.getBillType()),
                        BizSourceBillTypeEnum.getByValue(execution.getSourceBillType()), execution.getFormCode(), execution.getUserId()));
            }
        }
        MessagePushUtil.syncPushMessage(keyEnum, pushParam);
    }

    private static Object getBillNameParam(PcsHiExecution execution) {
        if (execution == null) {
            return "";
        }
        if (Objects.equals(execution.getBillType(), BizSourceBillTypeEnum.CUSTOM_FORM_APPLY.getValue())) {
            return Objects.toString(execution.getBillName(), "");
        }
        return CommonI18nParamUtil.getCurlyBracesParam(execution.getBillType());
    }


    /**
     * 获取参与人ID集合
     *
     * @param userJson  参与人JSON字符串
     * @param startUser 发起人用户对象
     * @return 参与人用户对象ID列表
     */
    public static List<Long> getAssigneeIds(String userJson, SysUser startUser) {
        if (userJson == null || userJson.trim().isEmpty()) {
            handleEmptyAssignees();
            return new ArrayList<>();
        }

        ObjectMapper mapper = new ObjectMapper();
        try {
            JsonNode rootNode = mapper.readTree(userJson);
            JsonNode typeNode = rootNode.path("type");
            JsonNode valueNode = rootNode.path("value");
            List<Long> userIdList = new ArrayList<>();
            Long orgId = SecurityUtil.getUser().getOrgId();

            switch (typeNode.asText("")) {
                case "author":
                    userIdList.add(startUser.getUserId());
                    break;
                case "user":
                    userIdList.addAll(parseIds(valueNode));
                    break;
                case "role":
                    userIdList.addAll(getUserIdsByRole(parseIds(valueNode)));
                    break;
                case "direct_leader":
                    userIdList.addAll(parseIds(valueNode).stream()
                            .map(level -> getDeptLeader(startUser, orgId, level))
                            .collect(Collectors.toList()));
                    break;
                case "branch_leader":
                    userIdList.addAll(parseIds(valueNode).stream()
                            .map(level -> getBranchLeader(startUser, orgId, level))
                            .collect(Collectors.toList()));
                    break;
                default:
                    handleEmptyAssignees();
                    return new ArrayList<>();
            }

            if (userIdList.isEmpty()) {
                handleEmptyAssignees();
            }
            return userIdList;
        } catch (JsonProcessingException e) {
            e.printStackTrace();
            handleEmptyAssignees();
            return new ArrayList<>();
        }
    }

    private static void handleEmptyAssignees() {
//        System.out.println("No assignees found or an error occurred. Handling empty assignees logic.");
        log.info("No assignees found or an error occurred. Handling empty assignees logic.");
    }

    public static List<Long> parseIds(JsonNode valueNode) {
        return valueNode.isArray() ?
                StreamSupport.stream(valueNode.spliterator(), false)
                        .map(JsonNode::asLong)
                        .collect(Collectors.toList()) :
                new ArrayList<>();
    }


    private static List<Long> getUserIdsByRole(List<Long> roleIds) {
        SysUserRoleService userRoleService = SpringUtil.getBean("sysUserRoleService");
        List<SysUserRole> generalManagerRoleUser =
                userRoleService.getListByRole(roleIds, null);
        return generalManagerRoleUser.stream()
                .map(SysUserRole::getUserId)
                .collect(Collectors.toList());
    }


    /**
     * 查询指定级别的分管领导
     *
     * @param startUser 发起人用户对象
     * @param orgId     当前审批人的组织id
     * @param level     分管领导级别（1，2，3，4，5）
     * @return 指定级别的分管领导ID
     */
    public static Long getBranchLeader(SysUser startUser, Long orgId, long level) {
        if (level < 1 || level > 5) {
            throw new IllegalArgumentException("分管领导级别必须在1到5之间");
        }

        // 递归查询分管领导
        return getBranchLeaderByLevel(startUser, orgId, level);
    }

    /**
     * 根据用户和组织ID以及级别获取对应的分管领导
     *
     * @param startUser 发起人用户对象
     * @param orgId     组织ID
     * @param level     分管领导级别
     * @return 分管领导ID
     */
    private static Long getBranchLeaderByLevel(SysUser startUser, Long orgId, long level) {
        if (level == 1) {
            // 查询一级分管领导
            SysUserOrgDetailVo orgDetail = getLeader(startUser, orgId);
            return orgDetail != null ? orgDetail.getBranchLeader() : null;
        } else {
            // 递归查询上一级分管领导
            SysUser previousLevelUser = new SysUser(); // 假设这里通过某种方式获取上一级用户对象
            previousLevelUser.setUserId(getBranchLeaderByLevel(startUser, orgId, level - 1));
            return getBranchLeaderByLevel(previousLevelUser, orgId, 1);
        }
    }

    /**
     * 查询指定级别的直属领导
     *
     * @param startUser 发起人用户对象
     * @param orgId     组织ID
     * @param level     领导级别（1，2，3，4，5）
     * @return 指定级别的领导ID
     */
    public static Long getDeptLeader(SysUser startUser, Long orgId, long level) {
        if (level < 1 || level > 5) {
            throw new IllegalArgumentException("领导级别必须在1到5之间");
        }

        // 递归查询领导
        Long leaderId = getLeaderByLevel(startUser, orgId, level);

//        if (Objects.isNull(leaderId)) {
//            throw new ServiceException("指定级别的直属领导找不到，请检查组织配置");
//        }

        return leaderId;
    }

    /**
     * 根据用户和组织ID以及级别获取对应的领导
     *
     * @param startUser 发起人用户对象
     * @param orgId     组织ID
     * @param level     领导级别
     * @return 领导ID
     */
    private static Long getLeaderByLevel(SysUser startUser, Long orgId, long level) {
        if (level == 1) {
            // 查询一级领导
            SysUserOrgDetailVo orgDetail = getLeader(startUser, orgId);
            return orgDetail != null ? orgDetail.getImmediateLeader() : null;
        } else {
            // 递归查询下一级领导
            SysUser nextLevelUser = new SysUser(); // 假设这里通过某种方式获取下一级用户对象
            nextLevelUser.setUserId(getLeaderByLevel(startUser, orgId, level - 1));
            return getLeaderByLevel(nextLevelUser, orgId, 1);
        }
    }

    /**
     * 排他网关条件检查
     *
     * @param formDataList 表单数据
     * @param variables    流转变量
     * @return 是否通过
     */
    public static boolean checkOut(List<PcsHiFormData> formDataList, List<PcsDeVariable> variables) {
        // 需要特殊处理的部门ID字段集合
        Set<String> specialDeptFields = Sets.newHashSet("quotationDeptId", "saleDepartmentId", "deptId");
        // 需要按角色ID集合精确匹配的字段，避免 "101" 被 "10" 误判为包含
        Set<String> specialRoleFields = Sets.newHashSet("roleIds");

        for (PcsDeVariable variable : variables) {
            PcsHiFormData fdVar = formDataList.stream()
                    .filter(c -> c.getFCol().equals(variable.getVariable()))
                    .findFirst().orElse(null);

            if (fdVar == null) {
                // 表单中不存在该变量对应的字段，不满足条件
                return false;
            }

            // 检查是否为需要特殊处理的部门ID字段
            if (specialRoleFields.contains(fdVar.getFCol())) {
                // 处理申请人角色ID集合的匹配逻辑
                if (!checkRole(fdVar, variable)) {
                    return false;
                }
            } else if (specialDeptFields.contains(fdVar.getFCol())) {
                // 处理部门ID及其上级部门的比较逻辑
                if (!checkDeptWithAncestors(fdVar, variable)) {
                    return false;
                }
            } else {
                // 普通字段直接比较
                if (!compare(fdVar, variable)) {
                    return false;
                }
            }
        }
        return true;
    }

    /**
     * 检查角色ID集合是否与变量值匹配。
     *
     * <p>业务表单快照的是逗号分隔的角色ID集合（如 {@code "1001,1002"}），条件值按单个角色ID
     * 精确比对成员关系：{@code =}/{@code 包含} 表示拥有该角色，{@code 不包含} 表示没有该角色，
     * {@code 为空}/{@code 不为空} 判断角色集合整体是否为空。大小比较对集合无意义，返回不匹配。</p>
     *
     * @param fdVar    表单数据（角色ID集合字段）
     * @param variable 流转变量
     * @return 是否匹配
     */
    private static boolean checkRole(PcsHiFormData fdVar, PcsDeVariable variable) {
        PcsVariableSymbolEnum symbolEnum = PcsVariableSymbolEnum.getByCode(variable.getSymbol());
        if (symbolEnum == null) {
            return false;
        }
        List<String> roleIds = StrUtil.splitTrim(fdVar.getFVal(), ',');
        String targetRoleId = String.valueOf(variable.getValue()).trim();
        return switch (symbolEnum) {
            case EMPTY -> CollUtil.isEmpty(roleIds);
            case NOT_EMPTY -> CollUtil.isNotEmpty(roleIds);
            case EQ, CONTAIN -> roleIds.contains(targetRoleId);
            case NOT_CONTAIN -> !roleIds.contains(targetRoleId);
            default -> {
                log.warn("流程角色条件比较失败,字段={},运算符={},表单值={},条件值={},原因=角色集合不支持大小比较",
                        fdVar.getFCol(), symbolEnum.getDesc(), fdVar.getFVal(), variable.getValue());
                yield false;
            }
        };
    }

    /**
     * 检查部门ID及其所有上级部门是否与变量值匹配
     *
     * @param fdVar    表单数据（部门ID字段）
     * @param variable 流转变量
     * @return 是否匹配
     */
    private static boolean checkDeptWithAncestors(PcsHiFormData fdVar, PcsDeVariable variable) {
        try {
            if (PcsVariableSymbolEnum.getByCode(variable.getSymbol()).equals(PcsVariableSymbolEnum.EMPTY)) {
                return StringUtils.isNullOrEmpty(fdVar.getFVal());
            }
            // 获取表单字段的部门ID
            Long deptId = Long.valueOf(fdVar.getFVal());
            // 获取变量值对应的部门ID
            Long targetDeptId = Long.valueOf(variable.getValue());

            // 获取该部门的所有上级部门ID（包括自身）
            List<SysDept> allDeptIds = getAllAncestorDeptIds(deptId);

            // 检查是否存在匹配的部门ID
            return allDeptIds.stream()
                    .anyMatch(dept -> targetDeptId.equals(dept.getDeptId()));
        } catch (NumberFormatException e) {
            // 部门ID格式错误，视为不匹配
            return false;
        }
    }

    /**
     * 获取部门ID及其所有上级部门ID
     *
     * @param deptId 部门ID
     * @return 包含自身和所有上级的部门ID列表
     */
    private static List<SysDept> getAllAncestorDeptIds(Long deptId) {
        List<SysDept> deptIds = new ArrayList<>();
        if (deptId == null) {
            return deptIds;
        }
        SysDeptService deptService = SpringUtil.getBean(SysDeptService.class);
        deptIds = deptService.getParentDepts(Arrays.asList(deptId));
        return deptIds;
    }

    /**
     * 条件判断
     *
     * @param fdVar    表单数据
     * @param variable 流转变量
     * @return 是否满足 true-满足，false-不满足
     */
    private static boolean compare(PcsHiFormData fdVar, PcsDeVariable variable) {
        Class<?> type = ClassUtil.loadClass(fdVar.getFType());
        if (isDateType(type)) {
            try {
                String d1 = String.valueOf(DateUtil.parse(fdVar.getFVal()).getTime());
                String d2 = String.valueOf(DateUtil.parse(variable.getValue()).getTime());
                return compare(d1, variable.getSymbol(), d2);
            } catch (Exception ex) {
                log.warn("流程日期条件比较失败,字段={},表单值={},条件值={}",
                        fdVar.getFCol(), fdVar.getFVal(), variable.getValue());
                return false;
            }
        }
        List<String> arrayValues = parseJsonArrayValue(fdVar.getFVal());
        if (arrayValues != null) {
            return compareArray(fdVar, arrayValues, variable);
        }
        return compare(fdVar.getFVal(), variable.getSymbol(), variable.getValue());
    }

    /**
     * 自定义表单多选框会以 JSON 数组字符串落库，这里按成员精确匹配，避免 [10] 误判为包含 1。
     */
    private static boolean compareArray(PcsHiFormData fdVar, List<String> arrayValues, PcsDeVariable variable) {
        PcsVariableSymbolEnum symbolEnum = PcsVariableSymbolEnum.getByCode(variable.getSymbol());
        if (symbolEnum == null) {
            return false;
        }
        return switch (symbolEnum) {
            case EQ, CONTAIN -> arrayValues.contains(variable.getValue());
            case NOT_CONTAIN -> !arrayValues.contains(variable.getValue());
            case EMPTY -> CollUtil.isEmpty(arrayValues);
            case NOT_EMPTY -> CollUtil.isNotEmpty(arrayValues);
            case GTE, GT, LT, LTE -> {
                log.warn("流程数组条件比较失败,字段={},运算符={},表单值={},条件值={},原因=多选数组字段不支持大小比较",
                        fdVar.getFCol(), symbolEnum.getDesc(), fdVar.getFVal(), variable.getValue());
                yield false;
            }
            default -> false;
        };
    }

    /**
     * 仅识别 JSON 数组字符串，解析失败时回退到普通字符串比较逻辑。
     */
    private static List<String> parseJsonArrayValue(String val) {
        if (StringUtils.isNullOrEmpty(val)) {
            return null;
        }
        String trimVal = val.trim();
        if (!trimVal.startsWith("[") || !trimVal.endsWith("]")) {
            return null;
        }
        try {
            JSONArray jsonArray = JSONUtil.parseArray(trimVal);
            List<String> arrayValues = new ArrayList<>(jsonArray.size());
            for (int i = 0; i < jsonArray.size(); i++) {
                arrayValues.add(Objects.toString(jsonArray.get(i), StrUtil.EMPTY));
            }
            return arrayValues;
        } catch (Exception ex) {
            return null;
        }
    }

    /**
     * 条件运算
     *
     * @param val    表单字段值
     * @param symbol 运算符
     * @param value  目标设定值
     * @return 是否满足 true-满足，false-不满足
     */
    private static boolean compare(String val, Integer symbol, String value) {
        return switch (PcsVariableSymbolEnum.getByCode(symbol)) {
            case GTE -> compareDecimal(val, value, PcsVariableSymbolEnum.GTE);
            case GT -> compareDecimal(val, value, PcsVariableSymbolEnum.GT);
            case EQ -> {
                // 如果两者都是数字则使用decimalCompare比较，否则使用字符串比较
                if (isNumber(val) && isNumber(value)) {
                    yield decimalCompare(val, value) == 0;
                } else {
                    yield val.equals(value);
                }
            }
            case LT -> compareDecimal(val, value, PcsVariableSymbolEnum.LT);
            case LTE -> compareDecimal(val, value, PcsVariableSymbolEnum.LTE);
            case CONTAIN -> val.contains(value);
            case NOT_CONTAIN -> !val.contains(value);
            case EMPTY -> StringUtils.isNullOrEmpty(val);
            case NOT_EMPTY -> !StringUtils.isNullOrEmpty(val);
            default -> false;
        };
    }

    /**
     * Hutool DateTime 也是 Date 的子类，日期字段不能再使用 equals(Date.class) 判断。
     */
    private static boolean isDateType(Class<?> type) {
        return type != null && Date.class.isAssignableFrom(type);
    }

    /**
     * 排序类比较保留原有数值语义，仅在误配置时返回 false，避免流程直接抛服务异常。
     */
    private static boolean compareDecimal(String val, String value, PcsVariableSymbolEnum symbolEnum) {
        try {
            int compareResult = decimalCompare(val, value);
            return switch (symbolEnum) {
                case GTE -> compareResult >= 0;
                case GT -> compareResult > 0;
                case LT -> compareResult < 0;
                case LTE -> compareResult <= 0;
                default -> false;
            };
        } catch (Exception ex) {
            log.warn("流程数值条件比较失败,运算符={},表单值={},条件值={}",
                    symbolEnum.getDesc(), val, value);
            return false;
        }
    }

    /**
     * 判断字符串是否为数字
     */
    private static boolean isNumber(String str) {
        if (str == null || str.isEmpty()) {
            return false;
        }
        // 简单的数字正则匹配（支持整数和小数）
        return str.matches("-?\\d+(\\.\\d+)?");
    }

    /**
     * 两个数字比较
     *
     * @param val   表单字段值
     * @param value 目标设定值
     * @return 是否满足 true-满足，false-不满足
     */
    private static int decimalCompare(String val, String value) {
        return new BigDecimal(val).compareTo(new BigDecimal(value));
    }


    /**
     * 获取发起人领导信息
     *
     * @param startUser 发起人用户对象
     * @param orgId
     * @return 发起人以及部门领导信息
     */
    public static SysUserOrgDetailVo getLeader(SysUser startUser, Long orgId) {
        SysUserService userService = SpringUtil.getBean("sysUserService");
        List<SysUserOrgDetailVo> orgDetails =
                userService.getUserOrgDetails(Sets.newHashSet(startUser.getUserId()), orgId);
        return orgDetails.stream().findFirst().orElse(null);
    }

}
