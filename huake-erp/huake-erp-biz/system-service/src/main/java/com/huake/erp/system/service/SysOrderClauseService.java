package com.huake.erp.system.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.QuickSqlUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.EnableDisableEnum;
import com.huake.erp.model.base.enums.NormalDeleteEnum;
import com.huake.erp.model.base.msg.AdminErrorCode;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.EnableOrDisableReqVo;
import com.huake.erp.model.system.entity.SysOrderClause;
import com.huake.erp.model.system.enums.SysRuleBillCodeEnum;
import com.huake.erp.model.system.vo.req.GeneratorCodeParamVo;
import com.huake.erp.model.system.vo.req.SysOrderClauseReqVo;
import com.huake.erp.model.system.vo.resp.SysOrderClausePageVo;
import com.huake.erp.model.workflow.enums.PcsApproveResultEnum;
import com.huake.erp.model.workflow.vo.dto.PcsSubmitParam;
import com.huake.erp.system.dao.SysOrderClauseMapper;
import com.huake.erp.system.service.rule.SysCodeRuleBillService;
import com.huake.erp.user.enums.DictDataEnum;
import com.huake.erp.user.service.SysDictTypeService;
import com.huake.erp.workflow.util.process.ProcessOperation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 订单条款信息表(SysOrderClause)表服务实现类
 *
 * @author kimi
 * @since 2022-11-24
 */
@Service
@Slf4j
public class SysOrderClauseService extends ServiceImpl<SysOrderClauseMapper, SysOrderClause> {
    /**
     * 编码规则服务
     */
    @Resource
    private SysCodeRuleBillService sysCodeRuleBillService;

    @Resource
    private ProcessOperation processOperation;
    @Resource
    private SysDictTypeService sysDictTypeService;

    /**
     * @param clause 审核入参对象
     * @return 提交审核的个数
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> submit(SysOrderClause clause) {
        log.info("order clause submit for review：{}", clause);
        // 提交审核
        if (Objects.isNull(clause.getInstanceId())) {
            return BaseResult.ofFail(CommonErrorCode.PROCESS_NOT_EXIST);
        }
        SysOrderClause orderClause;
        if (clause.getClauseId() == null || clause.getClauseId() == 0) {
            orderClause = (SysOrderClause) insert(clause).getData();
        } else {
            // 查询订单条款
            orderClause = getById(clause.getClauseId());
            //校验已删除数据
            if (Objects.isNull(orderClause)) {
                return BaseResult.ofFail(AdminErrorCode.ORDER_CLAUSE_NOT_EXIST);
            }
            //校验流程中的和结束流程的不可重复提交
            if (!processOperation.checkIsSubmit(clause.getClauseId())) {
                return BaseResult.ofFail(CommonErrorCode.CANNOT_SUBMIT);
            }
            if (checkOrderClauseName(clause)) {
                return BaseResult.ofFail(AdminErrorCode.ORDER_CLAUSE_EXIST);
            }
            BeanUtil.copyProperties(clause, orderClause);
            orderClause.setClauseType(clause.getClauseType());
            baseMapper.updateById(orderClause);
        }
        // 提交审核
        // 创建流程参数 流程ID, 单据ID, 单据编码, 单据类型, 单据数据
        processOperation.createProcess(getPcsSubmitParam(clause, orderClause)).start();
        return BaseResult.ofSuccess();
    }

    /**
     * 分页查询
     *
     * @param orderClauseReqVo 筛选条件
     * @return 查询结果
     */
    public BaseResult<Page<SysOrderClausePageVo>> queryPage(SysOrderClauseReqVo orderClauseReqVo) {
        log.info("order clause query page,filter:{}", orderClauseReqVo);
        orderClauseReqVo.setOrgId(SecurityUtil.getUser().getOrgId());
        //PageUtil的静态方法getPage（待分页集合，页码，页面大小），组装page，分页
        Page<SysOrderClausePageVo> clauseList = baseMapper.getClauseList(
                new Page<>(orderClauseReqVo.getPageNum(), orderClauseReqVo.getPageSize()), orderClauseReqVo);
        if (CollUtil.isNotEmpty(clauseList.getRecords())) {
            Map<String, String> typeValueMap = sysDictTypeService.dictDataI18nKeyMap(DictDataEnum.SYS_ORDER_CLAUSE_TYPE.getDictType(), UserLocaleContextHolder.getLocale());
            for (SysOrderClausePageVo clause : clauseList.getRecords()) {
                clause.setClauseTypeValue(typeValueMap.getOrDefault(clause.getClauseType().toString(), clause.getClauseTypeValue()));
            }
        }
        return BaseResult.ofSuccess(clauseList);
    }

    /**
     * 列表查询
     *
     * @param orderClauseReqVo 筛选条件
     * @return 查询结果
     */
    public BaseResult<List<SysOrderClausePageVo>> getOrderClauseList(SysOrderClauseReqVo orderClauseReqVo) {
        log.info("order clause query list,filter:{}", orderClauseReqVo);
        orderClauseReqVo.setOrgId(SecurityUtil.getUser().getOrgId());
        orderClauseReqVo.setClauseStatus(EnableDisableEnum.ENABLE.getValue());
        orderClauseReqVo.setApprovalStatus(PcsApproveResultEnum.AGREED.getCode());
        List<SysOrderClausePageVo> orderClausePageVos = baseMapper.getClauseList(orderClauseReqVo);
        // 筛选出已启用的和审核通过的
        if (CollUtil.isEmpty(orderClausePageVos)) {
            return BaseResult.ofSuccess();
        }
        if (CollUtil.isNotEmpty(orderClausePageVos)) {
            Map<String, String> typeValueMap = sysDictTypeService.dictDataI18nKeyMap(DictDataEnum.SYS_ORDER_CLAUSE_TYPE.getDictType(), UserLocaleContextHolder.getLocale());
            for (SysOrderClausePageVo clause : orderClausePageVos) {
                clause.setClauseTypeValue(typeValueMap.getOrDefault(clause.getClauseType().toString(), clause.getClauseTypeValue()));
            }
        }
        return BaseResult.ofSuccess(orderClausePageVos);
    }

    /**
     * 单条列表查询
     *
     * @param clauseId 条款id
     * @return 查询结果
     */
    public BaseResult<SysOrderClausePageVo> selectById(Long clauseId) {
        log.info("order clause query list,id:{}", clauseId);
        // 组织参与查询条件，其它组织的条款查不到即按无数据处理
        SysOrderClausePageVo clauseOne = baseMapper.getClauseOne(clauseId, SecurityUtil.getUser().getOrgId());
        if (Objects.nonNull(clauseOne)) {
            Map<String, String> typeValueMap = sysDictTypeService.dictDataI18nKeyMap(DictDataEnum.SYS_ORDER_CLAUSE_TYPE.getDictType(), UserLocaleContextHolder.getLocale());
            clauseOne.setClauseTypeValue(typeValueMap.getOrDefault(clauseOne.getClauseType().toString(), clauseOne.getClauseTypeValue()));
        }
        return BaseResult.ofSuccess(clauseOne);
    }

    /**
     * 新增数据
     *
     * @param orderClauseVo 实例对象
     * @return 实例对象
     */
    public BaseResult<Object> insert(SysOrderClause orderClauseVo) {
        log.info("order clause insert,vo:{}", orderClauseVo);
        if (checkOrderClauseName(orderClauseVo)) {
            throw new ServiceException(AdminErrorCode.ORDER_CLAUSE_EXIST);
        }
        SysOrderClause orderClause = new SysOrderClause();
        BeanUtil.copyProperties(orderClauseVo, orderClause);
        orderClause.setClauseType(orderClauseVo.getClauseType());

        // 先生成主键及组织、租户信息，供编码规则生成使用
        orderClause.setClauseId(IdWorker.getId());
        orderClause.setOrgId(SecurityUtil.getUser().getOrgId());
        orderClause.setTenantId(SecurityUtil.getUser().getTenantId());

        GeneratorCodeParamVo paramVo = new GeneratorCodeParamVo(
                SysRuleBillCodeEnum.ORDER_CLAUSE,
                BizSourceBillTypeEnum.ORDER_CLAUSE,
                orderClause.getClauseId(),
                orderClause.getClauseCode(),
                orderClause.getOrgId(),
                orderClause.getTenantId());

        orderClause.setClauseCode(sysCodeRuleBillService.getCodeAndValidRepeatSimple(paramVo));
        orderClause.setClauseStatus(EnableDisableEnum.ENABLE.getValue());
        baseMapper.insert(orderClause);
        return BaseResult.ofSuccess(orderClause);
    }

    /**
     * 校验条款唯一性
     *
     * @param clause 条款
     * @return 是否成功
     */
    private boolean checkOrderClauseName(SysOrderClause clause) {
        log.info("order clause check name,clause:{}", clause);
        return baseMapper.selectCount(new LambdaUpdateWrapper<SysOrderClause>()
                .eq(SysOrderClause::getClauseName, clause.getClauseName())
                .eq(SysOrderClause::getClauseType, clause.getClauseType())
                .eq(SysOrderClause::getOrgId, SecurityUtil.getUser().getOrgId())
                .ne(!Objects.isNull(clause.getClauseId()), SysOrderClause::getClauseId, clause.getClauseId())) > 0;
    }

    /**
     * 修改数据
     *
     * @param sysOrderClause 实例对象
     * @return 实例对象
     */
    public BaseResult<Object> update(SysOrderClause sysOrderClause) {
        log.info("order clause update,vo:{}", sysOrderClause);
        BaseResult<Object> checkProcessResult = processOperation
                .checkProcessStatusIsCanBeEdit(sysOrderClause.getClauseId());
        if (!checkProcessResult.isSuccess()) {
            return checkProcessResult;
        }
        if (checkOrderClauseName(sysOrderClause)) {
            return BaseResult.ofFail(AdminErrorCode.ORDER_CLAUSE_EXIST);
        }
        SysOrderClause orderClause = super.getById(sysOrderClause.getClauseId());
        if (Objects.isNull(orderClause) || Objects.equals(orderClause.getDeleteFlag(),
                NormalDeleteEnum.DELETED.getKey())) {
            return BaseResult.ofFail(AdminErrorCode.ORDER_CLAUSE_NOT_EXIST);
        }
        BeanUtil.copyProperties(sysOrderClause, orderClause);
        orderClause.setClauseType(sysOrderClause.getClauseType());
        return BaseResult.ofSuccess(baseMapper.updateById(orderClause));
    }


    /**
     * 通过主键删除数据
     *
     * @param idList 主键集合
     * @return 是否成功
     */
    public BaseResult<Object> delete(List<Long> idList) {
        log.info("order clause delete,idList:{}", idList);
        if (CollUtil.isEmpty(idList)) {
            return BaseResult.ofFail(CommonErrorCode.DELETE_IS_EMPTY_INVALID);
        }
        BaseResult<Object> checkProcessResult = processOperation
                .checkProcessStatusIsCanBeDel(idList);
        if (!checkProcessResult.isSuccess()) {
            return checkProcessResult;
        }
        return BaseResult.ofSuccess(baseMapper.delete(idList));
    }


    /**
     * 通过主键禁用和启用
     *
     * @param reqVo 启用禁用视图
     * @return 是否成功
     */
    public BaseResult<Integer> enableOrDisable(EnableOrDisableReqVo reqVo) {
        log.info("order clause enableOrDisable,reqVo:{}", reqVo);
        return QuickSqlUtil.enableOrDisable(reqVo, getBaseMapper(), "clause_status");
    }

    /**
     * 取消提交审核
     *
     * @param id 审核入参对象
     * @return 是否取消提交审核
     */
    public BaseResult<Object> countermandSubmit(Long id) {
        log.info("order clause countermandSubmit,id:{}", id);
        processOperation.cancel(id);
        return BaseResult.ofSuccess();
    }

    /**
     * 获取提交参数
     *
     * @param clause      订单条款
     * @param orderClause 订单条款
     * @return pcs提交参数
     */
    private PcsSubmitParam getPcsSubmitParam(SysOrderClause clause, SysOrderClause orderClause) {
        PcsSubmitParam p = new PcsSubmitParam();
        p.setModelId(clause.getInstanceId());
        p.setFormId(orderClause.getClauseId());
        p.setFormCode(orderClause.getClauseCode());
        p.setPreparedBy(clause.getCreateBy());
        p.setPreparedName(clause.getCreateName());
        p.setBillType(BizSourceBillTypeEnum.ORDER_CLAUSE.getValue());
        p.setBizFormData(orderClause);
        return p;
    }

}
